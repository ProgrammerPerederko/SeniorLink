package com.seniorlink.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import kotlin.random.Random

internal const val LADO = 8

private val temas = listOf(
    "Na cozinha" to listOf("PANELA", "COPO", "GARFO", "PRATO"),
    "No jardim" to listOf("FLOR", "ROSA", "TERRA", "FOLHA"),
    "Na família" to listOf("NETO", "FILHA", "TIO", "PRIMA"),
    "Na feira" to listOf("BANANA", "UVA", "ALFACE", "TOMATE"),
    "No quarto" to listOf("CAMA", "COBERTA", "ABAJUR", "GAVETA"),
    "Os bichos" to listOf("GATO", "CAVALO", "PATO", "TATU"),
    "Na praia" to listOf("AREIA", "ONDA", "CONCHA", "BARCO"),
    "Na festa" to listOf("BOLO", "CONVITE", "VELA", "AMIGOS")
)

/** Grade de [LADO] x [LADO]; [posicoes] guarda as casas de cada palavra, da primeira à última letra. */
internal class Grade(val letras: List<Char>, val posicoes: Map<String, List<Int>>)

/** Palavras só na horizontal ou na vertical, sempre no sentido de leitura. */
internal fun montarGrade(palavras: List<String>, sorteio: Random = Random.Default): Grade {
    while (true) {
        val casas = arrayOfNulls<Char>(LADO * LADO)
        val posicoes = linkedMapOf<String, List<Int>>()
        for (palavra in palavras.sortedByDescending { it.length }) {
            val opcoes = (0 until LADO * LADO).flatMap { inicio ->
                val linha = inicio / LADO
                val coluna = inicio % LADO
                listOfNotNull(
                    palavra.indices.map { inicio + it }.takeIf { coluna + palavra.length <= LADO },
                    palavra.indices.map { inicio + it * LADO }.takeIf { linha + palavra.length <= LADO }
                )
            }.filter { lugar -> lugar.all { casas[it] == null } }
            val lugar = opcoes.randomOrNull(sorteio) ?: break
            lugar.forEachIndexed { i, casa -> casas[casa] = palavra[i] }
            posicoes[palavra] = lugar
        }
        if (posicoes.size == palavras.size) {
            return Grade(casas.map { it ?: ('A'..'Z').random(sorteio) }, palavras.associateWith { posicoes.getValue(it) })
        }
    }
}

/** Palavra marcada por suas pontas, em qualquer ordem. */
internal fun Grade.palavraEntre(a: Int, b: Int): String? =
    posicoes.entries.firstOrNull { (_, casas) -> (casas.first() == a && casas.last() == b) || (casas.first() == b && casas.last() == a) }?.key

@Composable
internal fun JogoCacaPalavras(onSair: () -> Unit, onPontos: (Int) -> Unit, semente: Int? = null) {
    val c = Cores.atual
    var rodada by remember { mutableIntStateOf(0) }
    val ordem = remember { if (semente == null) temas.shuffled() else temas }
    val (tema, palavras) = ordem[rodada % ordem.size]
    val grade = remember(rodada) { montarGrade(palavras, semente?.let { Random(it) } ?: Random.Default) }
    var achadas by remember(rodada) { mutableStateOf(setOf<String>()) }
    var primeira by remember(rodada) { mutableStateOf<Int?>(null) }
    var errou by remember(rodada) { mutableStateOf(false) }
    val marcadas = achadas.flatMap { grade.posicoes.getValue(it) }.toSet()
    val venceu = achadas.size == palavras.size
    LaunchedEffect(venceu, rodada) { if (venceu) onPontos(80) }

    Tela("Caça-palavras", "Toque na primeira e na última letra da palavra.", voltar = "Jogos", onVoltar = onSair) {
        Texto(tema, cor = c.acao, negrito = true)
        Texto(palavras.joinToString("   ") { if (it in achadas) "✓ $it" else it }, Modifier.padding(bottom = 14.dp), 19.sp, c.titulo, negrito = true)
        repeat(LADO) { linha ->
            Row(Modifier.fillMaxWidth().padding(bottom = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(LADO) { coluna ->
                    val casa = linha * LADO + coluna
                    val achada = casa in marcadas
                    val escolhida = casa == primeira
                    val forma = RoundedCornerShape(8.dp)
                    Box(
                        Modifier.weight(1f).aspectRatio(0.88f).clip(forma)
                            .background(if (escolhida) c.selecao else if (achada) c.menta else c.superficie)
                            .border(if (achada) 2.dp else 1.dp, if (achada) c.acao else c.linha, forma)
                            .clickable(enabled = !venceu, role = Role.Button) {
                                val inicio = primeira
                                errou = false
                                if (inicio == null) primeira = casa else {
                                    val palavra = if (inicio == casa) null else grade.palavraEntre(inicio, casa)
                                    if (palavra != null) achadas = achadas + palavra else errou = inicio != casa
                                    primeira = null
                                }
                            }
                            .semantics { contentDescription = "${grade.letras[casa]}, linha ${linha + 1}, coluna ${coluna + 1}" },
                        contentAlignment = Alignment.Center
                    ) {
                        Texto(grade.letras[casa].toString(), tamanho = tamanhoLimitado(23f), cor = if (escolhida) c.sobreSelecao else c.titulo, negrito = true, maxLinhas = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (venceu) {
            Box(Modifier.surgir()) { Aviso("Parabéns! Você achou todas e ganhou 80 estrelas.", R.drawable.il_star, atencao = true) }
        } else if (errou) Aviso("Não formou uma palavra da lista. Tente de novo.")
        if (!venceu) {
            Botao("Mostrar onde começa", {
                errou = false
                primeira = palavras.firstOrNull { it !in achadas }?.let { grade.posicoes.getValue(it).first() }
            }, tipo = TipoBotao.Secundario, icone = R.drawable.il_lightbulb)
            Spacer(Modifier.height(12.dp))
        }
        Botao(if (venceu) "Próximo jogo" else "Trocar de jogo", { rodada++ }, tipo = if (venceu) TipoBotao.Principal else TipoBotao.Secundario, altura = 64.dp)
    }
}
