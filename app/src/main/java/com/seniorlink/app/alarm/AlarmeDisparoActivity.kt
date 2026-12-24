package com.seniorlink.app.alarm

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.seniorlink.app.R
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.model.SeniorLinkPrefs
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.ui.theme.SeniorLinkTheme
import com.seniorlink.app.util.Voz
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tela cheia do lembrete, inclusive com o celular bloqueado.
 *
 * Só "Já tomei/Já fiz" marca como feito. Sair da tela adia, e se ninguém responder o som
 * para, a notificação continua e o lembrete segue pendente para a família ver.
 */
class AlarmeDisparoActivity : ComponentActivity() {

    /** Dois lembretes no mesmo horário aparecem um depois do outro. */
    private val fila = mutableStateListOf<Pair<Lembrete, String>>()
    private var som: MediaPlayer? = null
    private var voz: Voz? = null
    private var limite: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SeniorLinkPrefs.inicializar(applicationContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = adiar()
        })

        if (!receber(intent)) {
            finishAndRemoveTask()
            return
        }
        setContent {
            SeniorLinkTheme {
                fila.firstOrNull()?.let { (lembrete, _) -> AlarmeConteudo(lembrete, ::concluir, ::adiar) }
            }
        }
        tocar()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (receber(intent)) tocar()
    }

    private fun receber(intent: Intent): Boolean {
        val item = LembreteExtras.deJson(intent.getStringExtra(LembreteExtras.JSON)) ?: return false
        if (fila.none { it.first.id == item.first.id }) fila.add(item)
        return true
    }

    private fun tocar() {
        iniciarSom()
        falarLembrete()
        limite?.cancel()
        limite = lifecycleScope.launch {
            delay(3 * 60 * 1000L)
            finishAndRemoveTask()
        }
    }

    private fun iniciarSom() {
        if (som != null) return
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            som = MediaPlayer().apply {
                setDataSource(applicationContext, uri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                setOnPreparedListener { it.start() }
                prepareAsync()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** O toque abaixa enquanto a voz lê o lembrete e volta ao normal depois. */
    private fun falarLembrete() {
        val lembrete = fila.firstOrNull()?.first ?: return
        if (!lembrete.falar || !SeniorLinkPrefs.leituraVozAtiva) return
        lifecycleScope.launch {
            delay(2_500)
            volume(0.15f)
            val fala = voz ?: Voz(this@AlarmeDisparoActivity, comoAlarme = true).also { voz = it }
            fala.falar("${chamada(lembrete)}. ${lembrete.titulo}.") { runOnUiThread { volume(1f) } }
            // Se o aparelho não tiver voz em português, o toque volta sozinho.
            delay(8_000)
            volume(1f)
        }
    }

    private fun volume(nivel: Float) {
        try {
            som?.setVolume(nivel, nivel)
        } catch (_: IllegalStateException) {
        }
    }

    private fun adiar() {
        val (lembrete, idosoId) = fila.firstOrNull() ?: return finishAndRemoveTask()
        LembreteScheduler.adiar(this, lembrete, idosoId)
        Toast.makeText(this, "Vai tocar de novo em 5 minutos.", Toast.LENGTH_LONG).show()
        proximo()
    }

    private fun concluir() {
        val (lembrete, idosoId) = fila.firstOrNull() ?: return finishAndRemoveTask()
        val nome = Sessao.nomeIdoso(this).substringBefore(" ")
        lifecycleScope.launch {
            // Sem internet o Firebase guarda a marcação e envia depois; não vale prender a tela.
            val gravacao = launch {
                runCatching { SeniorLinkRepository().marcarLembrete(idosoId, lembrete.id, feito = true, por = nome) }
            }
            kotlinx.coroutines.withTimeoutOrNull(2_000) { gravacao.join() }
            proximo()
        }
    }

    private fun proximo() {
        val atual = fila.firstOrNull()?.first ?: return finishAndRemoveTask()
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(atual.id.hashCode())
        fila.removeAt(0)
        voz?.parar()
        if (fila.isEmpty()) finishAndRemoveTask() else tocar()
    }

    override fun onDestroy() {
        limite?.cancel()
        voz?.encerrar()
        try {
            som?.release()
        } catch (_: Exception) {
        }
        som = null
        super.onDestroy()
    }
}

internal fun chamada(lembrete: Lembrete): String = when (lembrete.categoria) {
    "Remédio" -> "Hora do remédio"
    "Consulta" -> "Hora da consulta"
    else -> "Está na hora"
}

@Composable
internal fun AlarmeConteudo(lembrete: Lembrete, onFeito: () -> Unit, onAdiar: () -> Unit) {
    val c = Cores.atual
    val fundo = if (c.altoContraste) c.fundo else Color(0xFF073B5C)
    val destaque = if (c.altoContraste) c.titulo else Color.White
    Column(
        Modifier.fillMaxSize().background(fundo).systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))
        Texto(lembrete.horario, tamanho = 80.sp, cor = destaque, negrito = true, maxLinhas = 1)
        Texto(chamada(lembrete), tamanho = 24.sp, cor = if (c.altoContraste) Color.White else Color(0xFFBFE5DF), negrito = true)
        Spacer(Modifier.height(26.dp))
        Box(Modifier.size(150.dp).clip(CircleShape).background(if (c.altoContraste) c.superficie else Color.White), contentAlignment = Alignment.Center) {
            Icone(iconeDaCategoria(lembrete.categoria), tamanho = 80.dp, cor = c.acao)
        }
        Spacer(Modifier.height(24.dp))
        Titulo(lembrete.titulo, tamanho = 34.sp, cor = destaque, alinhar = TextAlign.Center)
        Spacer(Modifier.height(36.dp))
        val fundoBotao = if (c.altoContraste) c.acao else Color.White
        val frenteBotao = if (c.altoContraste) c.sobreAcao else c.acao
        Row(
            Modifier.fillMaxWidth().heightIn(min = 92.dp).clip(RoundedCornerShape(22.dp)).background(fundoBotao)
                .clickable(role = Role.Button, onClick = onFeito).padding(14.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
        ) {
            Icone(R.drawable.il_check, tamanho = 36.dp, cor = frenteBotao)
            Spacer(Modifier.width(12.dp))
            Texto(if (lembrete.categoria == "Remédio") "Já tomei" else "Já fiz", tamanho = 28.sp, cor = frenteBotao, negrito = true)
        }
        Spacer(Modifier.height(16.dp))
        Botao("Lembrar em 5 minutos", onAdiar, tipo = TipoBotao.ContornoClaro, icone = R.drawable.il_clock, altura = 72.dp)
    }
}
