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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import kotlinx.coroutines.delay

private const val QUASE = "Quase lá. Tente outra opção."

@Composable
private fun Pergunta(texto: String) {
    Cartao(Modifier.padding(bottom = 18.dp), fundo = Cores.atual.menta, borda = null, respiro = 24.dp) {
        Texto(texto, tamanho = 27.sp, cor = Cores.atual.titulo, negrito = true)
    }
}

// ============================================================
// MEMÓRIA
// ============================================================

private data class Carta(val figura: String, val virada: Boolean = false, val combinada: Boolean = false)

private val figuras = listOf("🌻", "🍎", "🐶", "☕", "🏡", "🐦")

@Composable
internal fun JogoDaMemoria(onSair: () -> Unit, onPontos: (Int) -> Unit) {
    fun baralho() = (figuras + figuras).shuffled().map { Carta(it) }
    var cartas by remember { mutableStateOf(baralho()) }
    var abertas by remember { mutableStateOf<List<Int>>(emptyList()) }
    var tentativas by remember { mutableIntStateOf(0) }
    val venceu = cartas.all { it.combinada }

    LaunchedEffect(venceu) { if (venceu) onPontos(100) }
    LaunchedEffect(abertas) {
        if (abertas.size == 2) {
            delay(900)
            val iguais = cartas[abertas[0]].figura == cartas[abertas[1]].figura
            cartas = cartas.mapIndexed { i, carta -> if (i !in abertas) carta else carta.copy(virada = iguais, combinada = iguais) }
            abertas = emptyList()
        }
    }

    val c = Cores.atual
    Tela("Memória", "Toque em duas cartas para achar os pares.", voltar = "Jogos", onVoltar = onSair) {
        cartas.chunked(3).forEachIndexed { linha, trio ->
            Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                trio.forEachIndexed { coluna, carta ->
                    val i = linha * 3 + coluna
                    val visivel = carta.virada || carta.combinada
                    val forma = RoundedCornerShape(20.dp)
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(forma)
                            .background(if (carta.combinada) c.menta else if (visivel) c.superficie else c.selecao)
                            .border(3.dp, if (visivel) c.acao else c.selecao, forma)
                            .clickable(enabled = !visivel && abertas.size < 2, role = Role.Button) {
                                cartas = cartas.mapIndexed { j, outra -> if (j == i) outra.copy(virada = true) else outra }
                                abertas = abertas + i
                                if (abertas.size == 2) tentativas++
                            }
                            .semantics { contentDescription = if (visivel) "Carta ${i + 1}, ${carta.figura}" else "Carta ${i + 1}, fechada" },
                        contentAlignment = Alignment.Center
                    ) {
                        if (visivel) Texto(carta.figura, tamanho = 42.sp, maxLinhas = 1)
                        else Icone(R.drawable.il_star, tamanho = 34.dp, cor = c.sobreSelecao.copy(alpha = 0.45f))
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        if (venceu) {
            Aviso("Parabéns! Você achou todos os pares em $tentativas tentativas e ganhou 100 estrelas.", R.drawable.il_star, atencao = true)
            Botao("Jogar de novo", {
                cartas = baralho()
                abertas = emptyList()
                tentativas = 0
            }, altura = 68.dp)
        } else {
            Texto("Tentativas: $tentativas", Modifier.fillMaxWidth(), 20.sp, c.titulo, negrito = true, alinhar = TextAlign.Center)
        }
    }
}

// ============================================================
// DITADOS
// ============================================================

private data class Ditado(val inicio: String, val fim: String, val opcoes: List<String>)

private val ditados = listOf(
    Ditado("Água mole em pedra dura, tanto bate até que…", "Fura", listOf("Seca", "Fura", "Quebra")),
    Ditado("De grão em grão, a galinha…", "Enche o papo", listOf("Enche o papo", "Aprende a voar", "Canta cedo")),
    Ditado("Quem canta seus males…", "Espanta", listOf("Esquece", "Acalma", "Espanta")),
    Ditado("Mais vale um pássaro na mão do que…", "Dois voando", listOf("Dois voando", "Um na gaiola", "Três cantando")),
    Ditado("Em terra de cego, quem tem um olho é…", "Rei", listOf("Guia", "Rei", "Mestre"))
)

@Composable
internal fun JogoDitados(onSair: () -> Unit, onPontos: (Int) -> Unit, acertouInicial: Boolean = false) {
    var indice by remember { mutableIntStateOf(0) }
    var acertou by remember { mutableStateOf(acertouInicial) }
    var errou by remember { mutableStateOf(false) }
    val atual = ditados[indice]
    Tela("Complete o ditado", voltar = "Jogos", onVoltar = onSair) {
        Pergunta(atual.inicio)
        atual.opcoes.forEach { opcao ->
            val certa = acertou && opcao == atual.fim
            Botao(opcao, {
                if (!acertou) {
                    if (opcao == atual.fim) {
                        acertou = true
                        errou = false
                        onPontos(40)
                    } else errou = true
                }
            }, Modifier.padding(bottom = 12.dp), if (certa) TipoBotao.Principal else TipoBotao.Secundario, if (certa) R.drawable.il_check else null, 72.dp)
        }
        if (acertou) {
            Aviso("Acertou! Você ganhou 40 estrelas.", R.drawable.il_star, atencao = true)
            Botao("Próximo ditado", {
                indice = (indice + 1) % ditados.size
                acertou = false
            }, altura = 68.dp)
        } else if (errou) Aviso(QUASE)
    }
}

// ============================================================
// INTRUSO
// ============================================================

private data class Intruso(val pergunta: String, val itens: List<Pair<String, String>>, val resposta: String)

private val intrusos = listOf(
    Intruso("Três são frutas e um não é.", listOf("🍌" to "Banana", "🍎" to "Maçã", "🚗" to "Carro", "🍇" to "Uva"), "Carro"),
    Intruso("Três são animais e um não é.", listOf("🐶" to "Cachorro", "🌻" to "Girassol", "🐱" to "Gato", "🐦" to "Pássaro"), "Girassol"),
    Intruso("Três são da cozinha e um não é.", listOf("☕" to "Xícara", "🥄" to "Colher", "👟" to "Tênis", "🍳" to "Panela"), "Tênis")
)

@Composable
internal fun JogoIntruso(onSair: () -> Unit, onPontos: (Int) -> Unit) {
    val c = Cores.atual
    var indice by remember { mutableIntStateOf(0) }
    var acertou by remember { mutableStateOf(false) }
    var errou by remember { mutableStateOf(false) }
    val atual = intrusos[indice]
    Tela("Qual não combina?", atual.pergunta, voltar = "Jogos", onVoltar = onSair) {
        atual.itens.chunked(2).forEach { dupla ->
            Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                dupla.forEach { (figura, nome) ->
                    val certa = acertou && nome == atual.resposta
                    val forma = RoundedCornerShape(24.dp)
                    Column(
                        Modifier.weight(1f).heightIn(min = 164.dp).clip(forma).background(if (certa) c.menta else c.superficie)
                            .border(if (certa) 3.dp else 1.5.dp, if (certa) c.acao else c.linha, forma)
                            .clickable(enabled = !acertou, role = Role.Button) {
                                if (nome == atual.resposta) {
                                    acertou = true
                                    errou = false
                                    onPontos(35)
                                } else errou = true
                            }.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        Texto(figura, tamanho = 56.sp, maxLinhas = 1)
                        Texto(nome, tamanho = 22.sp, cor = c.titulo, negrito = true)
                    }
                }
            }
        }
        if (acertou) {
            Aviso("Muito bem! Você ganhou 35 estrelas.", R.drawable.il_star, atencao = true)
            Botao("Próximo", {
                indice = (indice + 1) % intrusos.size
                acertou = false
            }, altura = 68.dp)
        } else if (errou) Aviso("Esse faz parte do grupo. Procure o diferente.")
    }
}

// ============================================================
// PALAVRAS
// ============================================================

private data class Palavra(val texto: String, val dica: String)

private val palavras = listOf(
    Palavra("CAFE", "Bebida quente do café da manhã"),
    Palavra("JARDIM", "Lugar com flores, plantas e árvores"),
    Palavra("FAMILIA", "Pessoas que amamos e cuidam de nós"),
    Palavra("MUSICA", "Som bom de ouvir e de cantar")
)

/** Letras da palavra mais algumas de distração, em um múltiplo de quatro para fechar as linhas. */
internal fun letrasParaMontar(palavra: String, sorteio: kotlin.random.Random = kotlin.random.Random.Default): List<Char> {
    val total = if (palavra.length < 8) 8 else 12
    val extras = ('A'..'Z').filter { it !in palavra }.shuffled(sorteio).take(total - palavra.length)
    return (palavra.toList() + extras).shuffled(sorteio)
}

@Composable
internal fun JogoDePalavras(onSair: () -> Unit, onPontos: (Int) -> Unit) {
    val c = Cores.atual
    var indice by remember { mutableIntStateOf(0) }
    val atual = palavras[indice]
    val letras = remember(indice) { letrasParaMontar(atual.texto) }
    var usadas by remember(indice) { mutableStateOf<List<Int>>(emptyList()) }
    val montada = usadas.map { letras[it] }.joinToString("")
    val completa = montada.length == atual.texto.length
    val acertou = montada == atual.texto
    LaunchedEffect(acertou, indice) { if (acertou) onPontos(50) }

    Tela("Monte a palavra", voltar = "Jogos", onVoltar = onSair) {
        Cartao(Modifier.padding(bottom = 18.dp), fundo = c.menta, borda = null) {
            Texto("Dica", cor = c.acao, negrito = true)
            Texto(atual.dica, tamanho = 24.sp, cor = c.titulo, negrito = true)
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            repeat(atual.texto.length) { i ->
                val forma = RoundedCornerShape(14.dp)
                Box(
                    Modifier.weight(1f, fill = false).widthIn(max = 68.dp).fillMaxWidth().height(72.dp).clip(forma).background(c.superficie)
                        .border(2.5.dp, if (i < montada.length) c.acao else c.bordaCampo, forma),
                    contentAlignment = Alignment.Center
                ) { Texto(montada.getOrNull(i)?.toString().orEmpty(), tamanho = 30.sp, cor = c.titulo, negrito = true, maxLinhas = 1) }
            }
        }
        if (acertou) {
            Aviso("Muito bem! Você ganhou 50 estrelas.", R.drawable.il_star, atencao = true)
            Botao("Próxima palavra", { indice = (indice + 1) % palavras.size }, altura = 68.dp)
            return@Tela
        }
        if (completa) Aviso("Quase lá. Apague e tente outra ordem.")
        Texto("Toque nas letras", Modifier.fillMaxWidth().padding(bottom = 12.dp), 19.sp, c.textoSuave, alinhar = TextAlign.Center)
        letras.indices.chunked(4).forEach { linha ->
            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                linha.forEach { i ->
                    val usada = i in usadas
                    Box(
                        Modifier.weight(1f).height(76.dp).clip(RoundedCornerShape(18.dp)).background(if (usada) c.linha.copy(alpha = 0.4f) else c.selecao)
                            .clickable(enabled = !usada && !completa, role = Role.Button) { usadas = usadas + i },
                        contentAlignment = Alignment.Center
                    ) { Texto(letras[i].toString(), tamanho = 30.sp, cor = if (usada) c.textoSuave else c.sobreSelecao, negrito = true, maxLinhas = 1) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Botao("Apagar última letra", { usadas = usadas.dropLast(1) }, tipo = TipoBotao.Secundario, altura = 64.dp, habilitado = usadas.isNotEmpty())
    }
}

// ============================================================
// CONTINHAS
// ============================================================

/** Quatro respostas diferentes e positivas, incluindo a certa. */
internal fun opcoesDaConta(resposta: Int, sorteio: kotlin.random.Random = kotlin.random.Random.Default): List<Int> =
    ((resposta - 3..resposta + 3).filter { it > 0 && it != resposta }.shuffled(sorteio).take(3) + resposta).sorted()

@Composable
internal fun JogoDeContas(onSair: () -> Unit, onPontos: (Int) -> Unit) {
    val c = Cores.atual
    var a by remember { mutableIntStateOf((3..15).random()) }
    var b by remember { mutableIntStateOf((2..12).random()) }
    var seguidos by remember { mutableIntStateOf(0) }
    var recado by remember { mutableStateOf<String?>(null) }
    val opcoes = remember(a, b) { opcoesDaConta(a + b) }
    Tela("Continhas do dia", voltar = "Jogos", onVoltar = onSair) {
        Cartao(Modifier.padding(bottom = 18.dp), fundo = c.menta, borda = null, respiro = 28.dp) {
            Texto("$a + $b = ?", Modifier.fillMaxWidth(), tamanhoLimitado(44f), c.titulo, negrito = true, alinhar = TextAlign.Center, maxLinhas = 1)
        }
        Texto("Toque na resposta certa", Modifier.fillMaxWidth().padding(bottom = 14.dp), 20.sp, c.textoSuave, alinhar = TextAlign.Center)
        opcoes.chunked(2).forEach { dupla ->
            Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                dupla.forEach { opcao ->
                    Botao("$opcao", {
                        if (opcao == a + b) {
                            seguidos++
                            onPontos(30)
                            recado = "Isso mesmo! $a + $b = $opcao. Você ganhou 30 estrelas."
                            a = (3..18).random()
                            b = (2..15).random()
                        } else {
                            seguidos = 0
                            recado = "Quase lá. Tente somar de novo."
                        }
                    }, Modifier.weight(1f), TipoBotao.Secundario, altura = 96.dp, tamanho = 34.sp)
                }
            }
        }
        recado?.let { Aviso(it, if (it.startsWith("Isso")) R.drawable.il_star else R.drawable.il_info, atencao = it.startsWith("Isso")) }
        if (seguidos > 1) Texto("$seguidos acertos seguidos", Modifier.fillMaxWidth(), 20.sp, c.acao, negrito = true, alinhar = TextAlign.Center)
    }
}
