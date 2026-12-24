package com.seniorlink.app.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.seniorlink.app.R
import com.seniorlink.app.alarm.QuedaActivity
import com.seniorlink.app.data.MotivoAlerta
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.location.LocationRepository
import com.seniorlink.app.ui.screens.temPermissaoDeLocalizacao
import com.seniorlink.app.util.DetectorDeQueda
import com.seniorlink.app.util.Sirene
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Observa o acelerômetro e conduz a pergunta "Você está bem?". A contagem roda aqui, e não
 * na tela, para o aviso sair mesmo que o Android não consiga abrir a tela.
 */
class VigiaDeQueda(private val context: Context, private val escopo: CoroutineScope) : SensorEventListener {

    companion object {
        const val SEGUNDOS_PARA_RESPONDER = 45
        const val ACAO_ESTOU_BEM = "com.seniorlink.app.ESTOU_BEM"
        const val ACAO_AJUDA = "com.seniorlink.app.QUEDA_AJUDA"
        private const val CANAL = "canal_possivel_queda"
        private const val ID = 22

        private val _prazo = MutableStateFlow<Long?>(null)

        /** Instante em que a família será avisada; null quando não há pergunta aberta. */
        val prazo: StateFlow<Long?> = _prazo.asStateFlow()

        fun responder(context: Context, acao: String) {
            context.startService(Intent(context, CompanhiaService::class.java).setAction(acao))
        }
    }

    private val sensores = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sirene = Sirene(context, volumeMaximo = true)
    private var detector = DetectorDeQueda()
    private var energia: PowerManager.WakeLock? = null
    private var contagem: Job? = null

    /** Retorna false se o aparelho não tiver acelerômetro. */
    fun ligar(): Boolean {
        if (energia != null) return true
        val sensor = sensores.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return false
        detector = DetectorDeQueda()
        // Sem isto o processador dorme com a tela apagada e as leituras param.
        energia = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "seniorlink:queda").apply { acquire() }
        sensores.registerListener(this, sensor, 20_000, 1_000_000)
        return true
    }

    fun desligar() {
        sensores.unregisterListener(this)
        energia?.let { if (it.isHeld) it.release() }
        energia = null
        fecharPergunta()
    }

    override fun onSensorChanged(evento: SensorEvent) {
        val (x, y, z) = evento.values
        if (detector.amostra(sqrt(x * x + y * y + z * z), evento.timestamp / 1_000_000)) perguntar()
    }

    override fun onAccuracyChanged(sensor: Sensor?, precisao: Int) = Unit

    fun perguntar() {
        if (_prazo.value != null) return
        _prazo.value = System.currentTimeMillis() + SEGUNDOS_PARA_RESPONDER * 1000L
        mostrarNotificacao()
        sirene.tocar()
        contagem = escopo.launch {
            delay(SEGUNDOS_PARA_RESPONDER * 1000L)
            avisarFamilia()
        }
    }

    fun estouBem() = fecharPergunta()

    fun avisarFamilia() {
        if (_prazo.value == null) return
        val idosoId = Sessao.idosoId(context)
        val repositorio = SeniorLinkRepository()
        repositorio.dispararEmergencia(idosoId, Sessao.nomeIdoso(context).ifBlank { "Idoso" }, null, null, MotivoAlerta.QUEDA)
        if (temPermissaoDeLocalizacao(context)) {
            LocationRepository(context, idosoId).ultimaPosicao {
                if (it != null) repositorio.atualizarLocalizacaoEmergencia(idosoId, it.latitude, it.longitude)
            }
        }
        fecharPergunta()
    }

    private fun fecharPergunta() {
        contagem?.cancel()
        contagem = null
        sirene.parar()
        _prazo.value = null
        context.getSystemService(NotificationManager::class.java)?.cancel(ID)
    }

    private fun mostrarNotificacao() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CANAL, "Possível queda", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Pergunta se você está bem antes de avisar a família"
                    setSound(null, null)
                    enableVibration(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
            )
        }
        val opcoes = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        fun acao(nome: String, codigo: Int) =
            PendingIntent.getService(context, codigo, Intent(context, CompanhiaService::class.java).setAction(nome), opcoes)
        val tela = PendingIntent.getActivity(
            context, 30, Intent(context, QuedaActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), opcoes
        )
        manager.notify(
            ID,
            NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(R.drawable.il_siren).setContentTitle("Você está bem?")
                .setContentText("Se não responder, a família será avisada em $SEGUNDOS_PARA_RESPONDER segundos.")
                .setPriority(NotificationCompat.PRIORITY_MAX).setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC).setOngoing(true)
                .setContentIntent(tela).setFullScreenIntent(tela, true)
                .addAction(0, "Estou bem", acao(ACAO_ESTOU_BEM, 31)).addAction(0, "Pedir ajuda", acao(ACAO_AJUDA, 32))
                .build()
        )
    }
}
