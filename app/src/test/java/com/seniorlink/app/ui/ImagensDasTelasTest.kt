package com.seniorlink.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import com.seniorlink.app.R
import com.seniorlink.app.alarm.AlarmeConteudo
import com.seniorlink.app.alarm.AlarmeEmergenciaConteudo
import com.seniorlink.app.alarm.FichaEmergenciaConteudo
import com.seniorlink.app.alarm.QuedaConteudo
import com.seniorlink.app.data.AreaSegura
import com.seniorlink.app.data.Contato
import com.seniorlink.app.data.Controles
import com.seniorlink.app.data.CuidadoFeito
import com.seniorlink.app.data.DiaDeCuidados
import com.seniorlink.app.data.Documento
import com.seniorlink.app.data.EstadoEmergencia
import com.seniorlink.app.data.Esquecimento
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.Membro
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.Posicao
import com.seniorlink.app.data.Repeticao
import com.seniorlink.app.ui.components.BarraAbas
import com.seniorlink.app.ui.components.BarraAjuda
import com.seniorlink.app.ui.screens.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.ui.theme.SeniorLinkTheme
import com.seniorlink.app.util.Rodada
import java.io.File
import java.util.Calendar
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * Desenha as telas com dados fictícios e salva PNGs em `app/build/telas`.
 * Falha se alguma tela quebrar ao compor; as imagens servem para comparar com o layout.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w412dp-h892dp-xhdpi")
class ImagensDasTelasTest {

    private val agora = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.DECEMBER, 23, 8, 5, 0)
    }.timeInMillis
    private val maria = PerfilIdosoVinculado(
        id = "1", nome = "Maria Aparecida", telefone = "(11) 90000-0001", idade = "78", tipoSanguineo = "O+",
        condicoesMedicas = "Pressão alta", alergias = "Dipirona", medicamentos = "Losartana 50mg, AAS, Sinvastatina",
        endereco = "Rua das Acácias, 120, Vila Formosa", cadastroCompleto = true
    )
    private val lembretes = listOf(
        Lembrete("a", "Copo de água", "07:00", "Rotina", true, concluidoPor = "Maria", concluidoHora = "07:02"),
        Lembrete("b", "Losartana 50mg", "08:00", "Remédio"),
        Lembrete("c", "AAS no almoço", "12:30", "Remédio"),
        Lembrete("d", "Cardiologista", "14:30", "Consulta", repeticao = Repeticao.UMA_VEZ, data = "2026-12-23"),
        Lembrete("e", "Sinvastatina", "20:00", "Remédio", repeticao = Repeticao.ALGUNS_DIAS, dias = "2,4,6")
    )
    private val membros = listOf(
        Membro("r", "responsavel", "Ana Silva", ehVoce = true), Membro("c", "cuidador", "Júlia Moreira"), Membro("i", "idoso", "")
    )
    private val contatos = listOf(Contato("1", "Ana Silva", "Família", "11"), Contato("2", "Dra. Renata", "Médico", "11"))
    private val posicao = Posicao(-23.56, -46.54, 12.0, agora - 3 * 60_000)
    private val ajuda: @Composable () -> Unit = { BarraAjuda {} }
    private fun abas(i: Int): @Composable () -> Unit = { BarraAbas(abasResponsavel, i) {} }

    private val problemas = mutableListOf<String>()

    @After
    fun semProblemasDeLayout() {
        assertTrue("Problemas de layout:\n" + problemas.distinct().joinToString("\n"), problemas.isEmpty())
    }

    /** Salva a imagem no celular comum e confere o layout também no pequeno com letra extra. */
    private fun salvar(nome: String, contraste: Boolean = false, escala: Float = 1f, tela: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers("w412dp-h892dp-xhdpi")
        desenhar(nome, contraste, escala, true, tela)
        RuntimeEnvironment.setQualifiers("w360dp-h720dp-xhdpi")
        desenhar("$nome (360dp, letra extra)", contraste, 1.3f, false, tela)
    }

    private fun desenhar(nome: String, contraste: Boolean, escala: Float, guardar: Boolean, tela: @Composable () -> Unit) {
        val controle = Robolectric.buildActivity(ComponentActivity::class.java)
        val activity = controle.get()
        activity.setTheme(R.style.Theme_SeniorLink)
        controle.setup()
        activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                SeniorLinkTheme(contraste, escala) { Box(Modifier.fillMaxSize().background(Cores.atual.fundo)) { tela() } }
            }
        }
        ShadowLooper.idleMainLooper()
        val raiz = activity.window.decorView
        conferir(nome, raiz)
        if (!guardar) {
            controle.pause().stop().destroy()
            return
        }
        val imagem = Bitmap.createBitmap(raiz.width, raiz.height, Bitmap.Config.ARGB_8888)
        raiz.draw(Canvas(imagem))
        File("build/telas").apply { mkdirs() }.resolve("$nome.png").outputStream().use { imagem.compress(Bitmap.CompressFormat.PNG, 90, it) }
        controle.pause().stop().destroy()
    }

    private fun conferir(nome: String, raiz: View) {
        val compose = raiz.comFilhas().filterIsInstance<RootForTest>().first()
        val largura = raiz.width.toFloat()
        fun visitar(no: SemanticsNode, rolavel: Boolean) {
            val textos = mutableListOf<TextLayoutResult>()
            no.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(textos)
            textos.forEach { medida ->
                val texto = medida.layoutInput.text.text
                // `hasVisualOverflow` acusa qualquer texto mais estreito que o espaço; aqui importa o corte real.
                val reticencias = medida.lineCount > 0 && medida.isLineEllipsized(medida.lineCount - 1)
                val alturaCortada = medida.multiParagraph.height > medida.size.height + 1.5f
                if (reticencias || alturaCortada) problemas += "$nome: texto cortado \"$texto\""
                for (linha in 0 until medida.lineCount - 1) {
                    val fim = medida.getLineEnd(linha)
                    if (fim in 1 until texto.length && texto[fim - 1].isLetterOrDigit() && texto[fim].isLetterOrDigit()) {
                        problemas += "$nome: palavra partida em \"$texto\""
                    }
                }
            }
            val limites = no.positionInRoot.x to no.positionInRoot.x + no.size.width
            if (!rolavel && no.size.width > 0 && (limites.first < -1f || limites.second > largura + 1f)) {
                problemas += "$nome: elemento fora da tela em ${limites.first.toInt()}..${limites.second.toInt()} de ${largura.toInt()}"
            }
            val rola = rolavel || no.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) != null
            no.children.forEach { visitar(it, rola) }
        }
        visitar(compose.semanticsOwner.unmergedRootSemanticsNode, false)
    }

    private fun View.comFilhas(): List<View> =
        listOf(this) + ((this as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { g.getChildAt(it).comFilhas() } } ?: emptyList())

    @Composable
    private fun Inicio(gps: Boolean = true) = InicioIdosoConteudo("Maria Aparecida", lembretes, 320, gps, agora, {}, {}, {})

    @Test
    fun entrada() {
        salvar("1-1-boas-vindas") { SplashScreen({}) }
        salvar("1-3-boas-vindas") { SplashScreen({}, 2) }
        salvar("1-5-perfil") { EscolherPerfil({}, {}) }
        salvar("1-6-codigo") { CodigoDoIdosoConteudo("ABCD23", {}, false, {}, {}) }
    }

    @Test
    fun idoso() {
        salvar("2-1-inicio") { Inicio() }
        salvar("2-2-inicio-contraste", contraste = true) { Inicio() }
        salvar("2-2b-inicio-letra-extra", escala = 1.3f) { Inicio(false) }
        salvar("2-3-lembretes") { ListaDeLembretes("Meus lembretes", lembretes, agora, false, {}, {}, {}, {}, ajuda) }
        salvar("2-4-lembretes-vazio") { ListaDeLembretes("Meus lembretes", emptyList(), agora, false, {}, {}, {}, {}, ajuda) }
        salvar("2-6-editar") { FormularioLembrete(lembretes[4], false, {}, {}, {}) }
        salvar("2-7-alarme") { AlarmeConteudo(lembretes[1], {}, {}) }
        salvar("2-8-ajuda") { PedirAjudaConteudo(membros.take(2), false, contatos[0], {}, {}, {}) }
        salvar("2-10-enviado") {
            PedidoEnviadoConteudo(EstadoEmergencia(true, atendentes = mapOf("r" to "Ana")), false, membros.take(2), contatos[0], false, {}, {}, {})
        }
        salvar("2-11-contatos") { ContatosConteudo("Para quem ligar?", contatos, null, {}, {}, {}, {}, ajuda) }
        salvar("2-14-perfil") { PerfilConteudo(maria, {}) {} }
        salvar("2-15-editar-ficha") { FormularioFicha(maria, "Editar perfil", null, true, {}, {}) }
        salvar("2-20-intruso") { JogoIntruso({}, {}) }
        salvar("2-25-fim-da-rodada") { FimDaRodada(Rodada(6, numero = 6, dePrimeira = 4, estrelas = 200), {}, {}) }
        salvar("2-16-licao") { LicaoConteudo(licoes[1], 1, {}, {}, {}) }
        salvar("2-17-jogos") { MenuDeJogos(listOf(JogadorRanking("Helena", 480), JogadorRanking("Você", 320, true)), {}, {}, {}, ajuda) }
        salvar("2-18-memoria") { JogoDaMemoria({}, {}) }
        salvar("2-19-ditados") { JogoDitados({}, {}, true) }
        salvar("2-21-palavras") { JogoDePalavras({}, {}) }
        salvar("2-22-contas") { JogoDeContas({}, {}) }
        salvar("2-23-caca-palavras") { JogoCacaPalavras({}, {}, semente = 7) }
        salvar("2-27-ficha-bloqueio") { FichaEmergenciaConteudo(maria, contatos, {}, {}) }
        salvar("2-28-paciencia") { JogoPaciencia({}, {}, semente = 3) }
        salvar("2-29-queda") { QuedaConteudo(38, {}, {}) }
        salvar("2-30-falar") { FalarConteudo("o que eu tenho hoje", resumoDoDia(lembretes, agora), {}, {}, {}, ajuda) }
        salvar("2-31-aprender") { AprenderConteudo({}, {}, {}, ajuda) }
        salvar("2-32-problema") { LicaoConteudo(solucoes[0], 1, {}, {}, {}) }
        salvar("2-33-golpe-pergunta") { GolpesConteudo(contatos[0], {}, {}, listOf(false)) }
        salvar("2-34-golpe-resultado") { GolpesConteudo(contatos[0], {}, {}, List(5) { it == 0 }) }
        (golpes + solucoes + licoes).forEachIndexed { i, licao -> if (i % 4 == 0) salvar("2-35-licao-$i") { LicaoConteudo(licao, 0, {}, {}, {}) } }
        salvar("2-24-ajustes") { ConfiguracoesScreen({}, {}, {}, {}, {}) }
    }

    @Test
    fun acompanhantes() {
        @Composable
        fun painel(alerta: EstadoEmergencia?) = InicioResponsavelConteudo(
            "Ana", listOf(maria, maria.copy(id = "2", nome = "José Silva")), maria, posicao, "Rua das Acácias, 120", true, lembretes,
            maria.takeIf { alerta != null }, alerta, "Rua das Acácias, 120", agora, AcoesInicio(), abas(0)
        )
        salvar("3-1-inicio") { painel(null) }
        salvar("3-2-ajuda") { painel(EstadoEmergencia(true, "Maria", -23.5, -46.5, agora - 60_000, mapOf("c" to "Júlia"))) }
        salvar("3-3-sem-idoso") { InicioSemIdoso("Ana", {}, {}, {}) }
        salvar("3-6-agenda") { ListaDeLembretes("Agenda de Maria", lembretes, agora, true, null, {}, {}, {}, abas(1)) }
        salvar("3-7-mapa") { MapaDoIdosoConteudo(maria.nome, posicao, "Rua das Acácias, 120", agora, {}, {}, abas(2)) }
        salvar("3-8-sem-sinal") { MapaDoIdosoConteudo(maria.nome, posicao.copy(timestamp = agora - 7_200_000), null, agora, {}, {}, abas(2)) }
        salvar("3-10-acessos") { AcessosConteudo(maria, membros, false, {}, {}, abas(4)) }
        salvar("3-13-alarme") { AlarmeEmergenciaConteudo("Maria", "Rua das Acácias, 120", -23.5, -46.5, "Júlia", "queda", true, {}, {}, {}, {}) }
        val guia = modulosDoGuia("responsavel")
        salvar("3-14-guia") { GuiaConteudo("Guia do responsável", guia, setOf("rotina"), {}, {}, null) }
        salvar("3-14b-guia-etapa") { ModuloConteudo(guia[2], {}, {}) }
        salvar("3-18-controles") { ControlesConteudo("Maria", Controles(jogos = false), {}, {}) }
        val feitos = listOf(CuidadoFeito("Losartana 50mg", "08:00", "08:04", "Júlia"), CuidadoFeito("AAS no almoço", "12:30", "12:41", "Maria"))
        salvar("3-19-historico") { HistoricoConteudo(listOf(DiaDeCuidados("2026-12-23", feitos), DiaDeCuidados("2026-12-22", feitos)), agora, {}) }
        val documento = Documento("1", "Exame de sangue de dezembro", "Exame", agora, "Ana", 2)
        salvar("3-20-documentos") { DocumentosConteudo("Maria", listOf(documento, documento.copy(tipo = "Receita", nome = "Receita da Losartana")), agora, {}, {}, {}) }
        salvar("3-21-novo-documento") { NovoDocumentoConteudo("Exame de sangue", "Exame", 2, false, {}, {}, {}, {}, {}, {}, {}) }
        salvar("3-22-ver-documento") { VerDocumentoConteudo(documento, listOf(Bitmap.createBitmap(300, 420, Bitmap.Config.ARGB_8888)), false, {}, {}) }
        val esquecidos = listOf(
            Esquecimento("1", "Remédio", "Losartana 50mg, das 08:00", agora, automatico = true),
            Esquecimento("2", "Refeição", "Não almoçou", agora - 70_000_000, "Júlia")
        )
        salvar("3-15-esquecimentos") { EsquecimentosConteudo("Maria", esquecidos, agora, {}, {}, {}) }
        salvar("3-16-anotar") { AnotarEsquecimentoConteudo({}, { _, _ -> }) }
        salvar("3-17-area") { AreaSeguraConteudo("Maria", AreaSegura(-23.5, -46.5, 2000), posicao, "Rua das Acácias, 120", null, {}, {}) }
        salvar("4-1-vincular") { VincularIdosoConteudo("Júlia", false, null, {}, {}) }
        salvar("4-2-cuidador") {
            InicioCuidadorConteudo("Júlia", maria, posicao, "Rua das Acácias, 120", lembretes, agora, {}, {}, {}, {}, {}, {}, {}, { BarraAbas(abasCuidador, 0) {} })
        }
        salvar("4-4-emergencia") { EmergenciaCuidadorConteudo(maria, EstadoEmergencia(), contatos, {}, {}, {}, {}, {}) }
    }
}
