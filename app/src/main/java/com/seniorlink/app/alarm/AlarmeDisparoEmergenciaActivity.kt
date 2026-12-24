package com.seniorlink.app.alarm

import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.MainActivity
import com.seniorlink.app.R
import com.seniorlink.app.data.EstadoEmergencia
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.tituloDoAlerta
import com.seniorlink.app.location.enderecoDe
import com.seniorlink.app.model.SeniorLinkPrefs
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.screens.Mapa
import com.seniorlink.app.ui.theme.SeniorLinkTheme
import com.seniorlink.app.util.Sirene

/**
 * Pedido de ajuda no celular de quem acompanha. O alarme toca sem limite de tempo e só
 * para quando alguém atende, silencia ou o alerta é encerrado.
 */
class AlarmeDisparoEmergenciaActivity : ComponentActivity() {
    private var sirene: Sirene? = null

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

        val idosoId = intent.getStringExtra("IDOSO_ID").orEmpty()
        val nomeIdoso = intent.getStringExtra("NOME_IDOSO") ?: "Idoso"
        if (idosoId.isBlank()) {
            finishAndRemoveTask()
            return
        }
        // Daqui em diante o som é desta tela; os dois juntos se atropelariam.
        getSystemService(NotificationManager::class.java)?.cancel(idosoId.hashCode())
        val alarme = Sirene(this).also { sirene = it }
        alarme.tocar()

        val repositorio = SeniorLinkRepository()
        setContent {
            SeniorLinkTheme {
                // null até a primeira resposta: "sem dados ainda" não pode fechar o alarme.
                val lido by remember { repositorio.observarEmergencia(idosoId) }.collectAsState(null as EstadoEmergencia?)
                val estado = lido ?: EstadoEmergencia(ativo = true, nomeIdoso = nomeIdoso)
                val idoso by remember { repositorio.observarIdoso(idosoId) }.collectAsState(null)
                var comSom by remember { mutableStateOf(true) }
                fun silenciar() {
                    alarme.parar()
                    comSom = false
                }
                val outros = estado.atendentes.values.firstOrNull()

                LaunchedEffect(lido) { if (lido?.ativo == false) fechar() }
                LaunchedEffect(outros) { if (outros != null) silenciar() }
                // Voltar não fecha o alerta sem querer.
                BackHandler { }

                AlarmeEmergenciaConteudo(
                    nome = nomeIdoso.substringBefore(" "),
                    endereco = enderecoDe(estado.latitude, estado.longitude),
                    latitude = estado.latitude,
                    longitude = estado.longitude,
                    atendendo = outros,
                    motivo = estado.motivo,
                    comSom = comSom,
                    onAtender = {
                        // Avisa quem pediu ajuda e abre o painel; o alerta só termina em "Encerrar".
                        repositorio.atenderEmergencia(idosoId)
                        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        fechar()
                    },
                    onLigar = {
                        silenciar()
                        ligarPara(this, idoso?.telefone.orEmpty())
                    },
                    onSilenciar = ::silenciar,
                    onFechar = ::fechar
                )
            }
        }
    }

    private fun fechar() {
        sirene?.parar()
        finishAndRemoveTask()
    }

    override fun onDestroy() {
        sirene?.parar()
        super.onDestroy()
    }
}

@Composable
internal fun AlarmeEmergenciaConteudo(
    nome: String,
    endereco: String?,
    latitude: Double?,
    longitude: Double?,
    atendendo: String?,
    motivo: String,
    comSom: Boolean,
    onAtender: () -> Unit,
    onLigar: () -> Unit,
    onSilenciar: () -> Unit,
    onFechar: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFFB83232)).systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(160.dp).clip(CircleShape).background(Color(0xFFC95454)), contentAlignment = Alignment.Center) {
            Box(Modifier.size(122.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icone(R.drawable.il_siren, tamanho = 74.dp, cor = Color(0xFFB83232))
            }
        }
        Spacer(Modifier.height(20.dp))
        Titulo(tituloDoAlerta(nome, motivo), tamanho = 36.sp, cor = Color.White, alinhar = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Texto(
            endereco ?: if (latitude == null) "Localização a caminho" else "Veja o ponto no mapa",
            tamanho = 20.sp, cor = Color.White, alinhar = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        if (latitude != null && longitude != null) {
            Mapa(latitude, longitude, nome, false, Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(20.dp)))
        }
        Spacer(Modifier.height(24.dp))
        if (atendendo != null) {
            Texto("$atendendo já está atendendo.", Modifier.fillMaxWidth(), 20.sp, Color.White, negrito = true, alinhar = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
        }
        Botao("Estou atendendo", onAtender, tipo = TipoBotao.SobreAlerta, icone = R.drawable.il_check, altura = 84.dp, tamanho = 23.sp)
        Spacer(Modifier.height(14.dp))
        Botao("Ligar para $nome", onLigar, tipo = TipoBotao.ContornoClaro, icone = R.drawable.il_phone, altura = 68.dp)
        Spacer(Modifier.height(10.dp))
        if (comSom) Botao("Só parar o som", onSilenciar, tipo = TipoBotao.ContornoClaro, altura = 56.dp, tamanho = 18.sp)
        else Botao("Fechar esta tela", onFechar, tipo = TipoBotao.ContornoClaro, altura = 56.dp, tamanho = 18.sp)
    }
}
