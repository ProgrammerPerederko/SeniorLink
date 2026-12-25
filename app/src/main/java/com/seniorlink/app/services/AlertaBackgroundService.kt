package com.seniorlink.app.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.seniorlink.app.MainActivity
import com.seniorlink.app.R
import com.seniorlink.app.alarm.AlarmeDisparoEmergenciaActivity
import com.seniorlink.app.alarm.AvisosDaFamilia
import com.seniorlink.app.alarm.VerificadorDeEsquecimento
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.Posicao
import com.seniorlink.app.data.descreverRaio
import com.seniorlink.app.data.foraDaArea
import com.seniorlink.app.data.semSinalRecente
import com.seniorlink.app.data.tituloDoAlerta
import com.seniorlink.app.data.SeniorLinkRepository
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** Inicia o monitoramento de emergências (responsável e cuidador). */
fun iniciarMonitoramentoDeEmergencias(context: Context) {
    val intent = Intent(context, AlertaBackgroundService::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
    } else {
        context.startService(intent)
    }
}

/**
 * Mantém o responsável ou cuidador avisado de emergências mesmo com o app fechado.
 *
 * Observa `emergencias/{idosoId}` de cada idoso vinculado à conta. Quando um alerta
 * passa de inativo para ativo, publica uma notificação de tela cheia: no Android 10+
 * um serviço em segundo plano não pode abrir uma Activity diretamente.
 */
class AlertaBackgroundService : Service() {

    companion object {
        private const val CANAL_MONITORAMENTO = "canal_monitoramento_seniorlink"
        private const val CANAL_EMERGENCIA = "canal_emergencia_seniorlink_v2"
        private const val ID_NOTIFICACAO_SERVICO = 1
    }

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val db = FirebaseDatabase.getInstance()
    private val listeners = mutableMapOf<String, Pair<DatabaseReference, ValueEventListener>>()
    private val rotinas = mutableMapOf<String, Job>()
    private val perfis = mutableMapOf<String, PerfilIdosoVinculado>()
    private var monitoramentoIniciado = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        criarCanais()

        val abrirApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, CANAL_MONITORAMENTO)
            .setContentTitle("SeniorLink monitorando")
            .setContentText("Você será avisado se alguém pedir ajuda.")
            .setSmallIcon(R.drawable.il_shield_check)
            .setContentIntent(abrirApp)
            .setOngoing(true)
            .build()

        startForeground(ID_NOTIFICACAO_SERVICO, notification)

        if (FirebaseAuth.getInstance().currentUser == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!monitoramentoIniciado) {
            monitoramentoIniciado = true
            escopo.launch {
                SeniorLinkRepository().observarIdososVinculados()
                    .filterNotNull() // null é só "carregando": o monitoramento atual continua
                    .catch { /* sem permissão ou sem sessão: nada a monitorar */ }
                    .collect { idosos -> atualizarMonitoramento(idosos) }
            }
        }

        return START_STICKY
    }

    private fun atualizarMonitoramento(idosos: List<PerfilIdosoVinculado>) {
        val ids = idosos.map { it.id }.toSet()

        (listeners.keys - ids).forEach { id ->
            listeners.remove(id)?.let { (ref, listener) -> ref.removeEventListener(listener) }
            rotinas.remove(id)?.cancel()
            perfis.remove(id)
        }

        idosos.forEach { idoso ->
            val anterior = perfis.put(idoso.id, idoso)
            if (idoso.id !in rotinas) rotinas[idoso.id] = acompanharRotina(idoso.id)
            // Área nova ou alterada: a próxima posição define de que lado o idoso está.
            if (anterior != null && anterior.area != idoso.area) estadosDaArea.edit { remove(idoso.id) }
        }

        idosos.filter { it.id !in listeners }.forEach { idoso ->
            val ref = db.getReference("emergencias").child(idoso.id)
            var estavaAtivo: Boolean? = null

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val estado = SeniorLinkRepository.lerEmergencia(snapshot)
                    // Na primeira leitura só registra o estado, para não tocar por um
                    // alerta antigo; depois, toca na transição inativo -> ativo.
                    val anterior = estavaAtivo
                    if (estado.ativo && anterior == false) {
                        avisarEmergencia(idoso.id, estado.nomeIdoso.ifBlank { idoso.nome }, estado.motivo)
                    } else if (estado.ativo && anterior == null && recente(estado.timestamp)) {
                        avisarEmergencia(idoso.id, estado.nomeIdoso.ifBlank { idoso.nome }, estado.motivo)
                    }
                    if (!estado.ativo || estado.atendentes.containsKey(FirebaseAuth.getInstance().currentUser?.uid.orEmpty())) {
                        getSystemService(NotificationManager::class.java)?.cancel(idoso.id.hashCode())
                    }
                    estavaAtivo = estado.ativo
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            ref.addValueEventListener(listener)
            listeners[idoso.id] = ref to listener
        }
    }

    private val estadosDaArea by lazy { getSharedPreferences("estado_area", Context.MODE_PRIVATE) }

    /** Lembretes sem confirmação e saída da área combinada. */
    private fun acompanharRotina(idosoId: String): Job = escopo.launch {
        val repositorio = SeniorLinkRepository()
        launch {
            repositorio.observarLembretesPorIdoso(idosoId).collect { lista ->
                val nome = perfis[idosoId]?.nome.orEmpty()
                lista.forEach { VerificadorDeEsquecimento.agendar(this@AlertaBackgroundService, idosoId, nome, it) }
            }
        }
        launch {
            repositorio.observarPosicao(idosoId).collect { posicao ->
                if (posicao != null && !semSinalRecente(posicao.timestamp)) conferirArea(idosoId, posicao)
            }
        }
    }

    private fun conferirArea(idosoId: String, posicao: Posicao) {
        val idoso = perfis[idosoId] ?: return
        val area = idoso.area ?: return
        val fora = foraDaArea(area, posicao) ?: return
        val estavaFora = if (estadosDaArea.contains(idosoId)) estadosDaArea.getBoolean(idosoId, false) else null
        estadosDaArea.edit { putBoolean(idosoId, fora) }
        val nome = idoso.nome.substringBefore(" ")
        if (fora && estavaFora != true) {
            AvisosDaFamilia.mostrar(this, "area_$idosoId".hashCode(), "$nome saiu da área combinada", "Está a mais de ${descreverRaio(area.raioMetros)} do ponto marcado. Toque para ver o mapa.")
        } else if (!fora && estavaFora == true) {
            AvisosDaFamilia.mostrar(this, "area_$idosoId".hashCode(), "$nome voltou para a área combinada", "A localização mais recente está dentro do limite.")
        }
    }

    private fun recente(timestamp: Long): Boolean =
        timestamp > 0 && System.currentTimeMillis() - timestamp < 10 * 60 * 1000

    private fun avisarEmergencia(idosoId: String, nomeIdoso: String, motivo: String) {
        val intent = Intent(this, AlarmeDisparoEmergenciaActivity::class.java).apply {
            putExtra("IDOSO_ID", idosoId)
            putExtra("NOME_IDOSO", nomeIdoso)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val telaCheia = PendingIntent.getActivity(
            this, idosoId.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notificacao = NotificationCompat.Builder(this, CANAL_EMERGENCIA)
            .setSmallIcon(R.drawable.il_siren)
            .setContentTitle("🚨 ${tituloDoAlerta(nomeIdoso, motivo)}")
            .setContentText("Toque para ver a localização e atender.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(telaCheia)
            .setFullScreenIntent(telaCheia, true)
            .setOngoing(true)
            .build()
            // Repete o som até alguém atender ou o alerta ser encerrado.
            .apply { this.flags = this.flags or Notification.FLAG_INSISTENT }

        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(idosoId.hashCode(), notificacao)
    }

    private fun criarCanais() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            // O Android não deixa mudar o som de um canal existente; o antigo sai de cena.
            manager.deleteNotificationChannel("canal_emergencia_seniorlink")
            manager.createNotificationChannel(
                NotificationChannel(
                    CANAL_MONITORAMENTO,
                    "Monitoramento em segundo plano",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Mantém o SeniorLink atento a pedidos de ajuda" }
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    CANAL_EMERGENCIA,
                    "Alertas de emergência",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Pedidos de ajuda dos idosos que você acompanha"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 800, 400, 800)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setSound(
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
                    )
                }
            )
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        listeners.values.forEach { (ref, listener) -> ref.removeEventListener(listener) }
        listeners.clear()
        escopo.cancel()
        monitoramentoIniciado = false
        super.onDestroy()
    }
}
