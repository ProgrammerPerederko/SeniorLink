package com.seniorlink.app

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import com.google.firebase.auth.FirebaseAuth
import com.seniorlink.app.alarm.LembreteScheduler
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.model.SeniorLinkPrefs
import com.seniorlink.app.navigation.Navegacao
import com.seniorlink.app.services.AlertaBackgroundService
import com.seniorlink.app.services.CompanhiaService
import com.seniorlink.app.services.FichaBloqueio
import com.seniorlink.app.ui.components.BarraAjuda
import com.seniorlink.app.ui.screens.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.ui.theme.SeniorLinkTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        SeniorLinkPrefs.inicializar(applicationContext)

        setContent {
            SeniorLinkTheme {
                val altoContraste = SeniorLinkPrefs.altoContraste
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !altoContraste
                        isAppearanceLightNavigationBars = !altoContraste
                    }
                }
                Surface(Modifier.fillMaxSize(), color = Cores.atual.fundo) {
                    Box(Modifier.safeDrawingPadding()) { SeniorLinkApp() }
                }
            }
        }
    }
}

/** Encerra a sessão: para o monitoramento, limpa os dados locais e sai do Firebase. */
fun encerrarSessao(context: Context) {
    context.stopService(Intent(context, AlertaBackgroundService::class.java))
    CompanhiaService.parar(context)
    FichaBloqueio.apagar(context)
    // Sem sessão, os lembretes deste aparelho não têm mais dono.
    LembreteScheduler.cancelarTodos(context)
    Sessao.limpar(context)
    FirebaseAuth.getInstance().signOut()
}

@Composable
fun SeniorLinkApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("seniorlink_prefs", Context.MODE_PRIVATE) }

    var telaAtual by rememberSaveable {
        mutableStateOf(
            Navegacao.rotaInicial(
                onboardingConcluido = prefs.getBoolean("onboarding_concluido", false),
                usuarioAutenticado = FirebaseAuth.getInstance().currentUser != null,
                papel = Sessao.papel(context),
                idosoId = Sessao.idosoId(context)
            )
        )
    }

    val sair: () -> Unit = {
        encerrarSessao(context)
        telaAtual = "login"
    }

    val telasRaiz = setOf("onboarding", "login", "inicio", "responsavel", "cuidador")

    val rodapeIdoso: @Composable () -> Unit = { BarraAjuda { telaAtual = "emergencia" } }
    val irParaInicio = { telaAtual = "inicio" }

    BackHandler(enabled = telaAtual !in telasRaiz) {
        telaAtual = when (telaAtual) {
            "cadastro" -> "login"
            "responsavel_ajustes" -> "responsavel"
            "cuidador_ajustes" -> "cuidador"
            "golpes" -> "aprender"
            "documentos" -> "configuracoes"
            else -> "inicio"
        }
    }

    when (telaAtual) {
        "onboarding" -> SplashScreen(
            onContinuar = {
                prefs.edit { putBoolean("onboarding_concluido", true) }
                telaAtual = "login"
            }
        )

        "login" -> LoginSeniorLinkScreen(
            onEntrar = { telaAtual = "inicio" },
            onEntrarResponsavel = { telaAtual = "responsavel" },
            onEntrarCuidador = { telaAtual = "cuidador" },
            onCriarConta = { telaAtual = "cadastro" }
        )

        "cadastro" -> CadastroSeniorLinkScreen(
            onVoltar = { telaAtual = "login" },
            onEntrarIdoso = { telaAtual = "inicio" },
            onEntrarResponsavel = { telaAtual = "responsavel" },
            onEntrarCuidador = { telaAtual = "cuidador" }
        )

        // Responsável e cuidador navegam por abas dentro das próprias telas.
        "responsavel" -> PainelResponsavelScreen(onAjustes = { telaAtual = "responsavel_ajustes" })
        "responsavel_ajustes" -> ConfiguracoesScreen(onVoltar = { telaAtual = "responsavel" }, onSair = sair)
        "cuidador" -> CuidadorScreen(onAjustes = { telaAtual = "cuidador_ajustes" })
        "cuidador_ajustes" -> ConfiguracoesScreen(onVoltar = { telaAtual = "cuidador" }, onSair = sair)

        // Idoso
        "inicio" -> HomeScreen(
            onNavigate = { destino -> telaAtual = Navegacao.normalizarDestino(destino) },
            onAcessoRemovido = sair
        )
        "perfil" -> PerfilIdosoScreen(onVoltar = irParaInicio)
        "localizacao" -> MinhaLocalizacaoScreen(irParaInicio, rodapeIdoso)
        "lembretes" -> LembretesScreen("Meus lembretes", Sessao.nomeIdoso(context).substringBefore(" "), irParaInicio, rodape = rodapeIdoso)
        "emergencia" -> EmergenciaScreen(onVoltar = irParaInicio)
        "aprender" -> AprenderScreen(irParaInicio, { telaAtual = "golpes" }, rodapeIdoso)
        "golpes" -> GolpesScreen(onVoltar = { telaAtual = "aprender" })
        "falar" -> FalarScreen(irParaInicio, { telaAtual = Navegacao.normalizarDestino(it) }, rodapeIdoso)
        "documentos" -> Sessao.nomeIdoso(context).substringBefore(" ").let { nome -> DocumentosScreen(Sessao.idosoId(context), nome, nome) { telaAtual = "configuracoes" } }
        "jogos" -> JogosScreen(irParaInicio, rodapeIdoso)
        "contatos" -> ContatosScreen("Para quem ligar?", irParaInicio, rodape = rodapeIdoso)
        "configuracoes" -> ConfiguracoesScreen(
            onVoltar = irParaInicio,
            onSair = sair,
            onPerfil = { telaAtual = "perfil" },
            onContatos = { telaAtual = "contatos" },
            onLocalizacao = { telaAtual = "localizacao" },
            onDocumentos = { telaAtual = "documentos" }
        )

        else -> telaAtual = "inicio"
    }
}
