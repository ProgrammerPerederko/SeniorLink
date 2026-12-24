package com.seniorlink.app.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.seniorlink.app.MainActivity
import com.seniorlink.app.R
import com.seniorlink.app.alarm.FichaBloqueioActivity
import com.seniorlink.app.alarm.LembreteScheduler
import com.seniorlink.app.data.Papel
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.location.LocationRepository
import com.seniorlink.app.ui.screens.temPermissaoDeLocalizacao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Mantém o celular do idoso em dia com o app fechado: recebe lembretes criados pela
 * família, envia a localização (se ele permitir) e mostra a ficha na tela bloqueada.
 *
 * A notificação fixa é exigida pelo Android e também deixa claro que o app está ativo.
 */
class CompanhiaService : Service() {

    companion object {
        private const val CANAL = "canal_companhia"
        private const val CANAL_FICHA = "canal_ficha_emergencia"
        private const val ID_SERVICO = 20
        private const val ID_FICHA = 21
        private const val SEM_LOCALIZACAO = "SEM_LOCALIZACAO"
        private const val INTERVALO_MS = 2 * 60 * 1000L

        /**
         * [appAberto] = false quando o sistema acabou de ligar: o Android só deixa começar a
         * localização com o app visível, então ela volta quando o idoso abrir o SeniorLink.
         */
        fun iniciar(context: Context, appAberto: Boolean = true) {
            if (Sessao.papel(context) != Papel.IDOSO || Sessao.idosoId(context).isBlank()) return
            try {
                ContextCompat.startForegroundService(
                    context, Intent(context, CompanhiaService::class.java).putExtra(SEM_LOCALIZACAO, !appAberto)
                )
            } catch (e: IllegalStateException) {
                // O sistema recusou começar em segundo plano; a próxima abertura do app resolve.
                e.printStackTrace()
            }
        }

        fun parar(context: Context) {
            context.stopService(Intent(context, CompanhiaService::class.java))
            context.getSystemService(NotificationManager::class.java)?.cancel(ID_FICHA)
        }
    }

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val vigia by lazy { VigiaDeQueda(this, escopo) }
    private var idosoId = ""
    private var localizacao: LocationRepository? = null
    private var perfil: PerfilIdosoVinculado? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        criarCanais()
        val podeLocalizar = temPermissaoDeLocalizacao(this) && intent?.getBooleanExtra(SEM_LOCALIZACAO, false) == false
        val comLocalizacao = ficarEmPrimeiroPlano(podeLocalizar || localizacao != null)

        val alvo = Sessao.idosoId(this)
        if (FirebaseAuth.getInstance().currentUser == null || Sessao.papel(this) != Papel.IDOSO || alvo.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (comLocalizacao && localizacao == null) {
            localizacao = LocationRepository(this, alvo, Priority.PRIORITY_BALANCED_POWER_ACCURACY, INTERVALO_MS).also { it.iniciarAtualizacao { } }
        }
        when (intent?.action) {
            VigiaDeQueda.ACAO_ESTOU_BEM -> vigia.estouBem()
            VigiaDeQueda.ACAO_AJUDA -> vigia.avisarFamilia()
        }
        if (Sessao.detectaQueda(this)) vigia.ligar() else vigia.desligar()
        if (idosoId.isBlank()) {
            idosoId = alvo
            observar(alvo)
        }
        atualizarFicha()
        return START_STICKY
    }

    private fun observar(id: String) {
        val repositorio = SeniorLinkRepository()
        escopo.launch { repositorio.observarLembretesPorIdoso(id).collect { LembreteScheduler.sincronizar(this@CompanhiaService, id, it) } }
        escopo.launch {
            repositorio.observarIdoso(id).collect {
                // null pode ser só falta de internet: mantém a última ficha conhecida.
                if (it != null) {
                    perfil = it
                    FichaBloqueio.guardar(this@CompanhiaService, it)
                    atualizarFicha()
                }
            }
        }
    }

    /** Retorna se o serviço ficou autorizado a usar a localização. */
    private fun ficarEmPrimeiroPlano(querLocalizacao: Boolean): Boolean {
        val abrir = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        fun aviso(texto: String) = NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(R.drawable.il_shield_check).setContentTitle("SeniorLink ativo").setContentText(texto)
            .setContentIntent(abrir).setOngoing(true).build()

        if (querLocalizacao) {
            try {
                val texto = if (Sessao.compartilhaLocalizacao(this)) "Cuidando dos lembretes e enviando a localização." else "Cuidando dos lembretes."
                ServiceCompat.startForeground(this, ID_SERVICO, aviso(texto), if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0)
                return true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        ServiceCompat.startForeground(
            this, ID_SERVICO, aviso("Cuidando dos lembretes."),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        )
        return false
    }

    private fun atualizarFicha() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val ficha = perfil ?: FichaBloqueio.ler(this)
        if (!Sessao.fichaNoBloqueio(this) || ficha == null) {
            manager.cancel(ID_FICHA)
            return
        }
        val abrir = PendingIntent.getActivity(
            this, 1, Intent(this, FichaBloqueioActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        manager.notify(
            ID_FICHA,
            NotificationCompat.Builder(this, CANAL_FICHA)
                .setSmallIcon(R.drawable.il_heart_pulse).setContentTitle("Ficha de emergência")
                .setContentText("Em uma emergência, toque para ver alergias e contato.")
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC).setContentIntent(abrir).setOngoing(true).build()
        )
    }

    private fun criarCanais() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(NotificationChannel(CANAL, "SeniorLink ativo", NotificationManager.IMPORTANCE_LOW))
        manager.createNotificationChannel(
            NotificationChannel(CANAL_FICHA, "Ficha na tela bloqueada", NotificationManager.IMPORTANCE_LOW)
                .apply { lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC }
        )
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        localizacao?.pararAtualizacao()
        vigia.desligar()
        escopo.cancel()
        super.onDestroy()
    }
}
