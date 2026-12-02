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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.google.firebase.auth.FirebaseAuth
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.model.SeniorLinkPrefs
import com.seniorlink.app.navigation.Navegacao
import com.seniorlink.app.services.AlertaBackgroundService
import com.seniorlink.app.ui.screens.AprenderScreen
import com.seniorlink.app.ui.screens.CadastroSeniorLinkScreen
import com.seniorlink.app.ui.screens.ConfiguracoesSeniorLinkScreen
import com.seniorlink.app.ui.screens.ContatosConfiancaScreen
import com.seniorlink.app.ui.screens.CuidadorScreen
import com.seniorlink.app.ui.screens.EmergenciaScreen
import com.seniorlink.app.ui.screens.HomeScreen
import com.seniorlink.app.ui.screens.JogosScreen
import com.seniorlink.app.ui.screens.LembretesScreen
import com.seniorlink.app.ui.screens.LocalizacaoScreen
import com.seniorlink.app.ui.screens.LoginSeniorLinkScreen
import com.seniorlink.app.ui.screens.PainelResponsavelScreen
import com.seniorlink.app.ui.screens.PerfilIdosoScreen
import com.seniorlink.app.ui.screens.SplashScreen
import com.seniorlink.app.ui.screens.TreinamentoResponsavelScreen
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
                Surface(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                    SeniorLinkApp()
                }
            }
        }
    }
}

/** Encerra a sessão: para o monitoramento, limpa os dados locais e sai do Firebase. */
fun encerrarSessao(context: Context) {
    context.stopService(Intent(context, AlertaBackgroundService::class.java))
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

    // Idoso escolhido no painel do responsável para as telas de detalhe.
    var idosoSelecionadoResp by rememberSaveable { mutableStateOf("") }

    val sair: () -> Unit = {
        encerrarSessao(context)
        idosoSelecionadoResp = ""
        telaAtual = "login"
    }

    val telasRaiz = setOf("onboarding", "login", "inicio", "responsavel", "cuidador")

    BackHandler(enabled = telaAtual !in telasRaiz) {
        telaAtual = when {
            telaAtual == "cadastro" -> "login"
            telaAtual.startsWith("responsavel_") -> "responsavel"
            telaAtual.startsWith("cuidador_") -> "cuidador"
            telaAtual == "configuracoes_contatos" || telaAtual == "treinamento_responsavel" -> "configuracoes"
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

        // ------------------------------------------------------------
        // RESPONSÁVEL
        // ------------------------------------------------------------
        "responsavel" -> PainelResponsavelScreen(
            onSair = sair,
            onIrParaLocalizacao = { id ->
                idosoSelecionadoResp = id
                telaAtual = "responsavel_localizacao"
            },
            onIrParaAgenda = { id ->
                idosoSelecionadoResp = id
                telaAtual = "responsavel_lembretes"
            },
            onIrParaContatos = { id ->
                idosoSelecionadoResp = id
                telaAtual = "responsavel_contatos"
            },
            onIrParaTreinamento = { telaAtual = "responsavel_treinamento" }
        )

        "responsavel_localizacao" -> LocalizacaoScreen(
            idosoId = idosoSelecionadoResp,
            onVoltar = { telaAtual = "responsavel" }
        )

        "responsavel_lembretes" -> LembretesScreen(
            idosoId = idosoSelecionadoResp,
            onVoltar = { telaAtual = "responsavel" }
        )

        "responsavel_contatos" -> ContatosConfiancaScreen(
            idosoId = idosoSelecionadoResp,
            onVoltar = { telaAtual = "responsavel" }
        )

        "responsavel_treinamento" -> TreinamentoResponsavelScreen { telaAtual = "responsavel" }

        // ------------------------------------------------------------
        // CUIDADOR (o idoso acompanhado fica salvo na Sessao)
        // ------------------------------------------------------------
        "cuidador" -> CuidadorScreen(
            onSair = sair,
            onAgenda = { telaAtual = "cuidador_agenda" },
            onLocalizacao = { telaAtual = "cuidador_localizacao" },
            onEmergencia = { telaAtual = "cuidador_emergencia" },
            onOrientacoes = { telaAtual = "cuidador_orientacoes" }
        )

        "cuidador_agenda" -> LembretesScreen(
            idosoId = Sessao.idosoId(context),
            onVoltar = { telaAtual = "cuidador" }
        )

        "cuidador_localizacao" -> LocalizacaoScreen(
            idosoId = Sessao.idosoId(context),
            onVoltar = { telaAtual = "cuidador" }
        )

        "cuidador_emergencia" -> EmergenciaScreen(
            idosoId = Sessao.idosoId(context),
            onVoltar = { telaAtual = "cuidador" }
        )

        "cuidador_orientacoes" -> TreinamentoResponsavelScreen { telaAtual = "cuidador" }

        // ------------------------------------------------------------
        // IDOSO
        // ------------------------------------------------------------
        "inicio" -> HomeScreen(
            onNavigate = { destino -> telaAtual = Navegacao.normalizarDestino(destino) },
            onAcessoRemovido = sair
        )

        "perfil" -> PerfilIdosoScreen(onVoltar = { telaAtual = "inicio" })
        "localizacao" -> LocalizacaoScreen(onVoltar = { telaAtual = "inicio" })
        "lembretes" -> LembretesScreen(onVoltar = { telaAtual = "inicio" })
        "emergencia" -> EmergenciaScreen(onVoltar = { telaAtual = "inicio" })
        "aprender" -> AprenderScreen(onVoltar = { telaAtual = "inicio" })
        "jogos" -> JogosScreen(onVoltar = { telaAtual = "inicio" })
        "contatos" -> ContatosConfiancaScreen(onVoltar = { telaAtual = "inicio" })
        "configuracoes_contatos" -> ContatosConfiancaScreen(onVoltar = { telaAtual = "configuracoes" })

        "configuracoes" -> ConfiguracoesSeniorLinkScreen(
            onVoltar = { telaAtual = "inicio" },
            onPerfil = { telaAtual = "perfil" },
            onContatos = { telaAtual = "configuracoes_contatos" },
            onTreinamentoResponsavel = { telaAtual = "treinamento_responsavel" },
            onLogout = sair
        )

        "treinamento_responsavel" -> TreinamentoResponsavelScreen { telaAtual = "configuracoes" }

        else -> telaAtual = "inicio"
    }
}
