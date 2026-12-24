package com.seniorlink.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.seniorlink.app.R
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import kotlinx.coroutines.launch

internal data class JogadorRanking(val nome: String, val pontos: Int, val ehVoce: Boolean = false)

private data class Jogo(val id: String, val nome: String, val apoio: String, val icone: Int)

private val jogos = listOf(
    Jogo("memoria", "Memória", "Encontre os pares iguais", R.drawable.il_layers),
    Jogo("paciencia", "Paciência", "O jogo de cartas clássico", R.drawable.il_spade),
    Jogo("caca", "Caça-palavras", "Ache as palavras na grade", R.drawable.il_type),
    Jogo("ditados", "Ditados populares", "Complete a frase", R.drawable.il_quote),
    Jogo("intruso", "Achar o intruso", "Qual não combina?", R.drawable.il_search_x),
    Jogo("palavras", "Palavras", "Leia a dica e monte", R.drawable.il_puzzle),
    Jogo("contas", "Continhas", "Contas de cabeça", R.drawable.il_calculator)
)

@Composable
fun JogosScreen(onVoltar: () -> Unit, rodape: @Composable () -> Unit) {
    val context = LocalContext.current
    val repositorio = remember { SeniorLinkRepository() }
    val escopo = rememberCoroutineScope()
    val nuvem by remember { repositorio.observarRanking() }.collectAsState(initial = emptyList())
    val uid = remember { FirebaseAuth.getInstance().currentUser?.uid }
    var aberto by remember { mutableStateOf<String?>(null) }

    val ranking = remember(nuvem, uid) {
        val reais = nuvem.map { JogadorRanking(if (it.uid == uid) "Você" else it.nome, it.pontos, it.uid == uid) }
        (if (reais.any { it.ehVoce }) reais else reais + JogadorRanking("Você", 0, true)).sortedByDescending { it.pontos }
    }
    val pontuar: (Int) -> Unit = { pontos -> escopo.launch { repositorio.adicionarPontos(pontos, Sessao.nomeIdoso(context).substringBefore(" ")) } }
    val sair = { aberto = null }
    BackHandler(enabled = aberto != null, onBack = sair)

    if (!controlesDoAparelho().jogos) {
        Tela("Jogos", onVoltar = onVoltar, rodape = rodape) { Aviso("Quem acompanha você deixou os jogos desligados por enquanto.") }
        return
    }

    when (aberto) {
        null -> MenuDeJogos(ranking, onVoltar, { aberto = "placar" }, { aberto = it }, rodape)
        "placar" -> PlacarConteudo(ranking, sair)
        "memoria" -> JogoDaMemoria(sair, pontuar)
        "paciencia" -> JogoPaciencia(sair, pontuar)
        "caca" -> JogoCacaPalavras(sair, pontuar)
        "ditados" -> JogoDitados(sair, pontuar)
        "intruso" -> JogoIntruso(sair, pontuar)
        "palavras" -> JogoDePalavras(sair, pontuar)
        else -> JogoDeContas(sair, pontuar)
    }
}

@Composable
internal fun MenuDeJogos(ranking: List<JogadorRanking>, onVoltar: () -> Unit, onPlacar: () -> Unit, onJogo: (String) -> Unit, rodape: @Composable () -> Unit) {
    val c = Cores.atual
    val posicao = ranking.indexOfFirst { it.ehVoce }
    val pontos = ranking.getOrNull(posicao)?.pontos ?: 0
    val forma = RoundedCornerShape(22.dp)
    Tela("Jogos", onVoltar = onVoltar, rodape = rodape) {
        Row(
            Modifier.padding(bottom = 16.dp).fillMaxWidth().heightIn(min = 92.dp).clip(forma).background(c.destaque)
                .then(if (c.altoContraste) Modifier.border(1.5.dp, c.linha, forma) else Modifier)
                .clickable(role = Role.Button, onClick = onPlacar).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icone(R.drawable.il_star, tamanho = 36.dp, cor = Color(0xFFFFD84D))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Texto("$pontos estrelas", tamanho = 23.sp, cor = c.sobreDestaque, negrito = true)
                if (pontos > 0) Texto("${posicao + 1}º lugar no placar", cor = c.sobreDestaque)
            }
            Texto("Ver placar", cor = c.sobreDestaque, negrito = true)
        }
        if (letraApertada()) {
            jogos.forEach { Linha(it.nome, it.apoio, it.icone, onClick = { onJogo(it.id) }, fundoIcone = c.menta) }
        } else jogos.chunked(2).forEach { dupla ->
            Row(Modifier.padding(bottom = 12.dp).height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                dupla.forEach { Atalho(it.nome, it.apoio, it.icone, Modifier.weight(1f)) { onJogo(it.id) } }
                if (dupla.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun PlacarConteudo(ranking: List<JogadorRanking>, onVoltar: () -> Unit) {
    val c = Cores.atual
    Tela("Placar", voltar = "Jogos", onVoltar = onVoltar) {
        ranking.forEachIndexed { i, jogador ->
            val forma = RoundedCornerShape(20.dp)
            val frente = if (jogador.ehVoce) c.sobreSelecao else c.titulo
            Row(
                Modifier.padding(bottom = 10.dp).fillMaxWidth().heightIn(min = 80.dp).clip(forma).background(if (jogador.ehVoce) c.selecao else c.superficie)
                    .border(1.5.dp, if (jogador.ehVoce) c.selecao else c.linha, forma).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Texto("${i + 1}º", Modifier.widthIn(min = 40.dp), 21.sp, frente, negrito = true)
                Texto(jogador.nome, Modifier.weight(1f), 21.sp, frente, negrito = true)
                Texto("${jogador.pontos}", tamanho = 21.sp, cor = frente, negrito = true)
                Spacer(Modifier.width(6.dp))
                Icone(R.drawable.il_star, cor = frente, descricao = "estrelas")
            }
        }
        Spacer(Modifier.height(8.dp))
        Botao("Jogar mais", onVoltar, icone = R.drawable.il_gamepad_2, altura = 68.dp)
    }
}
