package com.seniorlink.app.alarm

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
import com.seniorlink.app.model.SeniorLinkPrefs
import com.seniorlink.app.services.VigiaDeQueda
import com.seniorlink.app.R
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.SeniorLinkTheme
import kotlinx.coroutines.delay

/** "Você está bem?" depois de uma possível queda. A contagem é do [VigiaDeQueda]. */
class QuedaActivity : ComponentActivity() {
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
        setContent {
            SeniorLinkTheme {
                val prazo by VigiaDeQueda.prazo.collectAsState()
                var restante by remember { mutableIntStateOf(VigiaDeQueda.SEGUNDOS_PARA_RESPONDER) }
                var respondeuBem by remember { mutableStateOf(false) }
                LaunchedEffect(prazo) {
                    val fim = prazo
                    if (fim == null) {
                        // Aviso enviado: abre o app, que mostra o pedido de ajuda em andamento.
                        if (!respondeuBem) startActivity(Intent(this@QuedaActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        finishAndRemoveTask()
                        return@LaunchedEffect
                    }
                    while (true) {
                        restante = ((fim - System.currentTimeMillis()) / 1000).toInt().coerceAtLeast(0)
                        delay(500)
                    }
                }
                BackHandler { }
                QuedaConteudo(
                    restante,
                    onBem = {
                        respondeuBem = true
                        VigiaDeQueda.responder(this, VigiaDeQueda.ACAO_ESTOU_BEM)
                    },
                    onAjuda = { VigiaDeQueda.responder(this, VigiaDeQueda.ACAO_AJUDA) }
                )
            }
        }
    }
}

@Composable
internal fun QuedaConteudo(restante: Int, onBem: () -> Unit, onAjuda: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFF073B5C)).systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Titulo("Você está bem?", tamanho = 38.sp, cor = Color.White, alinhar = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Texto("O celular sentiu um impacto forte.", tamanho = 21.sp, cor = Color.White, alinhar = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(150.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            Texto("$restante", tamanho = 58.sp, cor = Color(0xFFB83232), negrito = true, maxLinhas = 1)
        }
        Spacer(Modifier.height(14.dp))
        Texto("Sem resposta, a família será avisada.", tamanho = 20.sp, cor = Color.White, alinhar = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        Botao("Estou bem", onBem, tipo = TipoBotao.Principal, icone = R.drawable.il_check, altura = 96.dp, tamanho = 28.sp)
        Spacer(Modifier.height(16.dp))
        Botao("Preciso de ajuda", onAjuda, tipo = TipoBotao.SobreAlerta, icone = R.drawable.il_siren, altura = 84.dp, tamanho = 24.sp)
    }
}
