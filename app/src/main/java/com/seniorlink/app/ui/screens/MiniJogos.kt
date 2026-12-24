package com.seniorlink.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.util.Rodada
import kotlinx.coroutines.delay

private const val PERGUNTAS = 6

/** Avanço da rodada, sempre no alto. */
@Composable
private fun Andamento(rodada: Rodada) {
    BarraProgresso((rodada.numero + if (rodada.acertou) 1f else 0f) / rodada.total, 10.dp)
    Spacer(Modifier.height(8.dp))
    Texto("${rodada.numero + 1} de ${rodada.total}", Modifier.padding(bottom = 12.dp), 17.sp, Cores.atual.textoSuave, negrito = true)
}

@Composable
private fun Pergunta(texto: String) {
    Cartao(Modifier.padding(bottom = 18.dp), fundo = Cores.atual.menta, borda = null, respiro = 24.dp) {
        Texto(texto, tamanho = 26.sp, cor = Cores.atual.titulo, negrito = true)
    }
}

/** Resultado do acerto e botão para seguir. */
@Composable
private fun Acerto(texto: String, rodada: Rodada, onProxima: () -> Unit) {
    Box(Modifier.surgir()) { Aviso(texto, R.drawable.il_star, atencao = true) }
    Botao(if (rodada.numero + 1 == rodada.total) "Ver resultado" else "Próxima", onProxima, altura = 68.dp)
}

@Composable
internal fun FimDaRodada(rodada: Rodada, onDeNovo: () -> Unit, onSair: () -> Unit) {
    val c = Cores.atual
    Tela(voltar = "Jogos", onVoltar = onSair) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(20.dp))
            Box(Modifier.surgir().size(140.dp).clip(RoundedCornerShape(70.dp)).background(c.ambarSuave), contentAlignment = Alignment.Center) {
                Icone(R.drawable.il_trophy, tamanho = 76.dp, cor = c.ambar)
            }
            Spacer(Modifier.height(20.dp))
            Titulo("Muito bem!", alinhar = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Texto("Você ganhou ${rodada.estrelas} estrelas.", tamanho = 24.sp, cor = c.acao, negrito = true, alinhar = TextAlign.Center)
            Texto("${rodada.dePrimeira} de ${rodada.total} acertos na primeira tentativa.", tamanho = 19.sp, alinhar = TextAlign.Center)
        }
        Spacer(Modifier.height(28.dp))
        Botao("Jogar de novo", onDeNovo, icone = R.drawable.il_repeat, altura = 68.dp)
        Spacer(Modifier.height(12.dp))
        Botao("Escolher outro jogo", onSair, tipo = TipoBotao.Secundario, altura = 64.dp)
    }
}

// ============================================================
// MEMÓRIA
// ============================================================

private data class Carta(val figura: String, val virada: Boolean = false, val combinada: Boolean = false)

private val figuras = listOf("🌻", "🍎", "🐶", "☕", "🏡", "🐦", "🎸", "🐟", "🍰", "🚲", "🌙", "👒")

/** Pares, colunas e estrelas de cada nível. */
private enum class Nivel(val nome: String, val pares: Int, val colunas: Int, val estrelas: Int) {
    Facil("Fácil", 3, 3, 50), Medio("Médio", 6, 3, 100), Dificil("Difícil", 8, 4, 150)
}

@Composable
internal fun JogoDaMemoria(onSair: () -> Unit, onPontos: (Int) -> Unit) {
    fun baralho(nivel: Nivel) = figuras.shuffled().take(nivel.pares).let { it + it }.shuffled().map { Carta(it) }
    var nivel by remember { mutableStateOf(Nivel.Facil) }
    var cartas by remember { mutableStateOf(baralho(nivel)) }
    var abertas by remember { mutableStateOf<List<Int>>(emptyList()) }
    var tentativas by remember { mutableIntStateOf(0) }
    // Cartas novas a cada partida: sem isso, a figura nova apareceria enquanto a antiga fecha.
    var partida by remember { mutableIntStateOf(0) }
    val venceu = cartas.all { it.combinada }
    fun recomecar(novo: Nivel) {
        nivel = novo
        cartas = baralho(novo)
        partida++
        abertas = emptyList()
        tentativas = 0
    }

    LaunchedEffect(venceu) { if (venceu) onPontos(nivel.estrelas) }
    LaunchedEffect(abertas) {
        if (abertas.size == 2) {
            val iguais = cartas[abertas[0]].figura == cartas[abertas[1]].figura
            // Tempo para olhar com calma as duas figuras quando não são iguais.
            delay(if (iguais) 450 else 1500)
            cartas = cartas.mapIndexed { i, carta -> if (i !in abertas) carta else carta.copy(virada = iguais, combinada = iguais) }
            abertas = emptyList()
        }
    }

    val c = Cores.atual
    Tela("Memória", "Toque em duas cartas para achar os pares.", voltar = "Jogos", onVoltar = onSair) {
        Opcoes(Nivel.entries.map { it.nome }, nivel.nome, { nome -> recomecar(Nivel.entries.first { it.nome == nome }) })
        cartas.indices.chunked(nivel.colunas).forEach { linha ->
            Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                linha.forEach { i ->
                    key(partida, i) {
                        CartaDaMemoria(cartas[i], i, nivel.colunas > 3, abertas.size < 2, Modifier.weight(1f)) {
                            cartas = cartas.mapIndexed { j, outra -> if (j == i) outra.copy(virada = true) else outra }
                            abertas = abertas + i
                            if (abertas.size == 2) tentativas++
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        if (venceu) {
            Box(Modifier.surgir()) { Aviso("Parabéns! Você achou todos os pares em $tentativas tentativas e ganhou ${nivel.estrelas} estrelas.", R.drawable.il_star, atencao = true) }
            Botao("Jogar de novo", { recomecar(nivel) }, altura = 68.dp)
        } else {
            Texto("Pares: ${cartas.count { it.combinada } / 2} de ${nivel.pares}", Modifier.fillMaxWidth(), 20.sp, c.titulo, negrito = true, alinhar = TextAlign.Center)
        }
    }
}

@Composable
private fun CartaDaMemoria(carta: Carta, i: Int, pequena: Boolean, podeVirar: Boolean, modifier: Modifier, onVirar: () -> Unit) {
    val c = Cores.atual
    val aberta = carta.virada || carta.combinada
    val giro by animateFloatAsState(if (aberta) 180f else 0f, tween(320), label = "carta")
    val frente = giro > 90f
    val forma = RoundedCornerShape(20.dp)
    Box(
        modifier.aspectRatio(1f)
            .graphicsLayer {
                rotationY = giro
                cameraDistance = 14f * density
            }
            .clip(forma)
            .background(if (carta.combinada) c.menta else if (frente) c.superficie else c.selecao)
            .border(3.dp, if (frente) c.acao else c.selecao, forma)
            .clickable(enabled = !aberta && podeVirar, role = Role.Button, onClick = onVirar)
            .semantics { contentDescription = if (aberta) "Carta ${i + 1}, ${carta.figura}" else "Carta ${i + 1}, fechada" },
        contentAlignment = Alignment.Center
    ) {
        // A figura gira junto com a carta; virar de volta evita que apareça espelhada.
        if (frente) Texto(carta.figura, Modifier.graphicsLayer { rotationY = 180f }, tamanhoLimitado(if (pequena) 32f else 46f), maxLinhas = 1)
        else Icone(R.drawable.il_star, tamanho = 34.dp, cor = c.sobreSelecao.copy(alpha = 0.45f))
    }
}

// ============================================================
// DITADOS
// ============================================================

@Composable
internal fun JogoDitados(onSair: () -> Unit, onPontos: (Int) -> Unit, acertouInicial: Boolean = false) {
    var sorteados by remember { mutableStateOf(if (acertouInicial) ditados.take(PERGUNTAS) else ditados.shuffled().take(PERGUNTAS)) }
    var rodada by remember { mutableStateOf(Rodada(PERGUNTAS, acertou = acertouInicial)) }
    if (rodada.terminou) {
        FimDaRodada(rodada, {
            sorteados = ditados.shuffled().take(PERGUNTAS)
            rodada = Rodada(PERGUNTAS)
        }, onSair)
        return
    }
    val atual = sorteados[rodada.numero]
    val opcoes = remember(atual) { (atual.outras + atual.fim).shuffled() }
    Tela("Complete o ditado", voltar = "Jogos", onVoltar = onSair) {
        Andamento(rodada)
        Pergunta(atual.inicio)
        opcoes.forEach { opcao ->
            key(atual, opcao) {
                val certa = rodada.acertou && opcao == atual.fim
                val errada = opcao in rodada.erradas
                Box(Modifier.balancar(if (errada) 1 else 0)) {
                    Botao(opcao, {
                        if (opcao == atual.fim) {
                            onPontos(rodada.premio(40))
                            rodada = rodada.acertar(40)
                        } else rodada = rodada.errar(opcao)
                    }, Modifier.padding(bottom = 12.dp), if (certa) TipoBotao.Principal else TipoBotao.Secundario, if (certa) R.drawable.il_check else null,
                        72.dp, habilitado = !errada && (!rodada.acertou || certa))
                }
            }
        }
        if (rodada.acertou) Acerto("Isso mesmo! Você ganhou ${rodada.premio(40)} estrelas.", rodada) { rodada = rodada.proxima() }
        else if (rodada.erradas.isNotEmpty()) Aviso("Quase lá. Tente outra opção.")
    }
}

// ============================================================
// INTRUSO
// ============================================================

@Composable
internal fun JogoIntruso(onSair: () -> Unit, onPontos: (Int) -> Unit) {
    var sorteados by remember { mutableStateOf(intrusos.shuffled().take(PERGUNTAS)) }
    var rodada by remember { mutableStateOf(Rodada(PERGUNTAS)) }
    if (rodada.terminou) {
        FimDaRodada(rodada, {
            sorteados = intrusos.shuffled().take(PERGUNTAS)
            rodada = Rodada(PERGUNTAS)
        }, onSair)
        return
    }
    val atual = sorteados[rodada.numero]
    val itens = remember(atual) { atual.itens.shuffled() }
    Tela("Qual não combina?", "${atual.pergunta} Toque no diferente.", voltar = "Jogos", onVoltar = onSair) {
        Andamento(rodada)
        itens.chunked(2).forEach { dupla ->
            Row(Modifier.padding(bottom = 12.dp).height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                dupla.forEach { (figura, nome) ->
                    key(atual, nome) {
                        CartaoFigura(figura, nome, rodada.acertou && nome == atual.resposta, nome in rodada.erradas, !rodada.acertou, Modifier.weight(1f)) {
                            if (nome == atual.resposta) {
                                onPontos(rodada.premio(35))
                                rodada = rodada.acertar(35)
                            } else rodada = rodada.errar(nome)
                        }
                    }
                }
            }
        }
        if (rodada.acertou) Acerto("${atual.porque} Você ganhou ${rodada.premio(35)} estrelas.", rodada) { rodada = rodada.proxima() }
        else if (rodada.erradas.isNotEmpty()) Aviso("Esse faz parte do grupo. Procure o diferente.")
    }
}

@Composable
private fun CartaoFigura(figura: String, nome: String, certa: Boolean, errada: Boolean, ativa: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Cores.atual
    val forma = RoundedCornerShape(24.dp)
    Column(
        modifier.fillMaxHeight().heightIn(min = 156.dp).balancar(if (errada) 1 else 0).alpha(if (errada) 0.45f else 1f)
            .clip(forma).background(if (certa) c.menta else c.superficie)
            .border(if (certa) 3.dp else 1.5.dp, if (certa) c.acao else c.linha, forma)
            .clickable(enabled = ativa && !errada, role = Role.Button, onClick = onClick).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Texto(figura, tamanho = tamanhoLimitado(56f), maxLinhas = 1)
        Texto(nome, tamanho = tamanhoLimitado(21f, 1.2f), cor = c.titulo, negrito = true, alinhar = TextAlign.Center)
    }
}

// ============================================================
// PALAVRAS
// ============================================================

/** Letras da palavra mais algumas de distração, em um múltiplo de quatro para fechar as linhas. */
internal fun letrasParaMontar(palavra: String, sorteio: kotlin.random.Random = kotlin.random.Random.Default): List<Char> {
    val total = if (palavra.length < 8) 8 else 12
    val extras = ('A'..'Z').filter { it !in palavra }.shuffled(sorteio).take(total - palavra.length)
    return (palavra.toList() + extras).shuffled(sorteio)
}

/** Mantém o começo já certo e acrescenta a próxima letra correta. */
internal fun ajudarNaPalavra(palavra: String, letras: List<Char>, usadas: List<Int>): List<Int> {
    val certas = usadas.withIndex().takeWhile { (i, casa) -> letras[casa] == palavra.getOrNull(i) }.map { it.value }
    val proxima = palavra.getOrNull(certas.size) ?: return certas
    return certas + letras.indices.first { it !in certas && letras[it] == proxima }
}

@Composable
internal fun JogoDePalavras(onSair: () -> Unit, onPontos: (Int) -> Unit) {
    val c = Cores.atual
    var sorteadas by remember { mutableStateOf(palavras.shuffled().take(PERGUNTAS)) }
    var rodada by remember { mutableStateOf(Rodada(PERGUNTAS)) }
    if (rodada.terminou) {
        FimDaRodada(rodada, {
            sorteadas = palavras.shuffled().take(PERGUNTAS)
            rodada = Rodada(PERGUNTAS)
        }, onSair)
        return
    }
    val atual = sorteadas[rodada.numero]
    val letras = remember(atual) { letrasParaMontar(atual.texto) }
    var usadas by remember(atual) { mutableStateOf<List<Int>>(emptyList()) }
    var tentativas by remember(atual) { mutableIntStateOf(0) }
    val montada = usadas.map { letras[it] }.joinToString("")
    val completa = montada.length == atual.texto.length

    fun usar(novas: List<Int>) {
        usadas = novas
        val palavra = novas.map { letras[it] }.joinToString("")
        if (palavra == atual.texto) {
            onPontos(rodada.premio(50))
            rodada = rodada.acertar(50)
        } else if (palavra.length == atual.texto.length) {
            tentativas++
            rodada = rodada.errar(palavra)
        }
    }

    Tela("Monte a palavra", voltar = "Jogos", onVoltar = onSair) {
        Andamento(rodada)
        Cartao(Modifier.padding(bottom = 18.dp), fundo = c.menta, borda = null) {
            Texto(atual.dica, tamanho = 23.sp, cor = c.titulo, negrito = true)
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 18.dp).balancar(tentativas), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            repeat(atual.texto.length) { i ->
                val forma = RoundedCornerShape(14.dp)
                Box(
                    Modifier.weight(1f, fill = false).widthIn(max = 68.dp).fillMaxWidth().height(68.dp).clip(forma)
                        .background(if (rodada.acertou) c.menta else c.superficie)
                        .border(2.5.dp, if (i < montada.length) c.acao else c.bordaCampo, forma),
                    contentAlignment = Alignment.Center
                ) { Texto(montada.getOrNull(i)?.toString().orEmpty(), tamanho = tamanhoLimitado(28f), cor = c.titulo, negrito = true, maxLinhas = 1) }
            }
        }
        if (rodada.acertou) {
            Acerto("Muito bem! Você ganhou ${rodada.premio(50)} estrelas.", rodada) { rodada = rodada.proxima() }
            return@Tela
        }
        if (completa) Aviso("Quase lá. Apague e tente outra ordem.")
        letras.indices.chunked(4).forEach { linha ->
            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                linha.forEach { i ->
                    val usada = i in usadas
                    Box(
                        Modifier.weight(1f).height(68.dp).clip(RoundedCornerShape(18.dp)).background(if (usada) c.linha.copy(alpha = 0.4f) else c.selecao)
                            .clickable(enabled = !usada && !completa, role = Role.Button) { usar(usadas + i) },
                        contentAlignment = Alignment.Center
                    ) { Texto(letras[i].toString(), tamanho = tamanhoLimitado(30f), cor = if (usada) c.textoSuave else c.sobreSelecao, negrito = true, maxLinhas = 1) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Botao("Apagar última letra", { usadas = usadas.dropLast(1) }, tipo = TipoBotao.Secundario, habilitado = usadas.isNotEmpty())
        Spacer(Modifier.height(12.dp))
        Botao("Mostrar uma letra", {
            rodada = rodada.errar("dica")
            usar(ajudarNaPalavra(atual.texto, letras, usadas))
        }, tipo = TipoBotao.Secundario, icone = R.drawable.il_lightbulb)
    }
}

// ============================================================
// CONTINHAS
// ============================================================

/** Quatro respostas diferentes e positivas, incluindo a certa. */
internal fun opcoesDaConta(resposta: Int, sorteio: kotlin.random.Random = kotlin.random.Random.Default): List<Int> =
    ((resposta - 3..resposta + 3).filter { it > 0 && it != resposta }.shuffled(sorteio).take(3) + resposta).sorted()

internal data class Conta(val a: Int, val b: Int, val menos: Boolean) {
    val resposta: Int get() = if (menos) a - b else a + b
    val texto: String get() = "$a ${if (menos) "−" else "+"} $b"
}

private val tiposDeConta = listOf("Somar", "Diminuir", "Misturar")

/** Resultado sempre positivo, com números que cabem em contas de cabeça. */
internal fun sortearConta(tipo: String, sorteio: kotlin.random.Random = kotlin.random.Random.Default): Conta {
    val menos = tipo == "Diminuir" || (tipo == "Misturar" && sorteio.nextBoolean())
    val b = sorteio.nextInt(2, 10)
    return if (menos) Conta(b + sorteio.nextInt(1, 12), b, true) else Conta(sorteio.nextInt(3, 16), b, false)
}

@Composable
internal fun JogoDeContas(onSair: () -> Unit, onPontos: (Int) -> Unit) {
    val c = Cores.atual
    var tipo by remember { mutableStateOf(tiposDeConta.first()) }
    var contas by remember { mutableStateOf(List(PERGUNTAS) { sortearConta(tipo) }) }
    var rodada by remember { mutableStateOf(Rodada(PERGUNTAS)) }
    fun recomecar(novo: String) {
        tipo = novo
        contas = List(PERGUNTAS) { sortearConta(novo) }
        rodada = Rodada(PERGUNTAS)
    }
    if (rodada.terminou) {
        FimDaRodada(rodada, { recomecar(tipo) }, onSair)
        return
    }
    val conta = contas[rodada.numero]
    val opcoes = remember(rodada.numero, contas) { opcoesDaConta(conta.resposta) }
    Tela("Continhas", voltar = "Jogos", onVoltar = onSair) {
        if (rodada.numero == 0 && !rodada.acertou) Opcoes(tiposDeConta, tipo, ::recomecar)
        Andamento(rodada)
        Cartao(Modifier.padding(bottom = 18.dp), fundo = c.menta, borda = null, respiro = 26.dp) {
            Texto("${conta.texto} = ${if (rodada.acertou) conta.resposta else "?"}", Modifier.fillMaxWidth(), tamanhoLimitado(42f), c.titulo, negrito = true, alinhar = TextAlign.Center, maxLinhas = 1)
        }
        opcoes.chunked(2).forEach { dupla ->
            Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                dupla.forEach { opcao ->
                    key(rodada.numero, opcao) {
                        val certa = rodada.acertou && opcao == conta.resposta
                        val errada = "$opcao" in rodada.erradas
                        Box(Modifier.weight(1f).balancar(if (errada) 1 else 0)) {
                            Botao("$opcao", {
                                if (opcao == conta.resposta) {
                                    onPontos(rodada.premio(30))
                                    rodada = rodada.acertar(30)
                                } else rodada = rodada.errar("$opcao")
                            }, tipo = if (certa) TipoBotao.Principal else TipoBotao.Secundario, altura = 88.dp, tamanho = 34.sp, habilitado = !errada && (!rodada.acertou || certa))
                        }
                    }
                }
            }
        }
        if (rodada.acertou) Acerto("Isso mesmo! Você ganhou ${rodada.premio(30)} estrelas.", rodada) { rodada = rodada.proxima() }
        else if (rodada.erradas.isNotEmpty()) Aviso("Quase lá. Tente fazer a conta de novo.")
    }
}
