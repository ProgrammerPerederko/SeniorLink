package com.seniorlink.app.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.seniorlink.app.MainActivity
import com.seniorlink.app.R
import com.seniorlink.app.alarm.AlarmeDisparoEmergenciaActivity
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
        private const val CANAL_EMERGENCIA = "canal_emergencia_seniorlink"
        private const val ID_NOTIFICACAO_SERVICO = 1
    }

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val db = FirebaseDatabase.getInstance()
    private val listeners = mutableMapOf<String, Pair<DatabaseReference, ValueEventListener>>()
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
            .setSmallIcon(R.drawable.icon_idoso)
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
                        avisarEmergencia(idoso.id, estado.nomeIdoso.ifBlank { idoso.nome })
                    } else if (estado.ativo && anterior == null && recente(estado.timestamp)) {
                        avisarEmergencia(idoso.id, estado.nomeIdoso.ifBlank { idoso.nome })
                    }
                    estavaAtivo = estado.ativo
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            ref.addValueEventListener(listener)
            listeners[idoso.id] = ref to listener
        }
    }

    private fun recente(timestamp: Long): Boolean =
        timestamp > 0 && System.currentTimeMillis() - timestamp < 10 * 60 * 1000

    private fun avisarEmergencia(idosoId: String, nomeIdoso: String) {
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
            .setSmallIcon(R.drawable.ic_emergencia)
            .setContentTitle("🚨 $nomeIdoso pediu ajuda!")
            .setContentText("Toque para ver a localização e atender.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(telaCheia)
            .setFullScreenIntent(telaCheia, true)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(idosoId.hashCode(), notificacao)
    }

    private fun criarCanais() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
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
                ).apply { description = "Pedidos de ajuda dos idosos que você acompanha" }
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
