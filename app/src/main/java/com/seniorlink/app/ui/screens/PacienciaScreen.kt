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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.seniorlink.app.R
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.util.CartaBaralho
import com.seniorlink.app.util.Dica
import com.seniorlink.app.util.Paciencia
import kotlin.random.Random
import kotlinx.coroutines.delay

private val alturaCarta = 78.dp
private val faixaAberta = 36.dp
private val faixaFechada = 12.dp
private val formaCarta = RoundedCornerShape(8.dp)

/** A mesa usa quase toda a largura da tela para as cartas ficarem maiores. */
private fun Modifier.larguraExtra(sobra: Dp) = layout { medivel, limites ->
    val extra = sobra.roundToPx()
    val largura = limites.maxWidth + 2 * extra
    val item = medivel.measure(limites.copy(minWidth = largura, maxWidth = largura))
    layout(limites.maxWidth, item.height) { item.place(-extra, 0) }
}

@Composable
internal fun JogoPaciencia(onSair: () -> Unit, onPontos: (Int) -> Unit, semente: Int? = null) {
    val c = Cores.atual
    fun nova() = Paciencia.nova(semente?.let { Random(it) } ?: Random.Default)
    var jogo by remember { mutableStateOf(nova()) }
    var anteriores by remember { mutableStateOf<List<Paciencia>>(emptyList()) }
    var recado by remember { mutableStateOf<String?>(null) }
    var dica by remember { mutableStateOf<Dica?>(null) }
    var recomecar by remember { mutableStateOf(false) }
    var terminando by remember { mutableStateOf(false) }
    LaunchedEffect(jogo.venceu) { if (jogo.venceu) onPontos(150) }
    LaunchedEffect(terminando) {
        while (terminando) {
            delay(140)
            jogo = jogo.guardarUma() ?: break
        }
        terminando = false
    }

    fun jogar(proximo: Paciencia?) {
        if (terminando) return
        dica = null
        recomecar = false
        recado = if (proximo == null) "Essa carta não tem lugar agora. Toque em Dica se precisar." else null
        if (proximo != null) {
            anteriores = (anteriores + jogo).takeLast(100)
            jogo = proximo
        }
    }

    Tela("Paciência", "Toque na carta e ela vai para o lugar certo.", voltar = "Jogos", onVoltar = onSair) {
        Column(Modifier.larguraExtra(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.weight(1f)) {
                    if (jogo.monte.isNotEmpty()) Verso(alturaCarta, "Virar carta do monte", dica == Dica.Monte) { jogar(jogo.virarMonte()) }
                    else Vaga("↻", "Recomeçar o monte", dica == Dica.Monte) { jogar(jogo.virarMonte()) }
                }
                Box(Modifier.weight(1f)) {
                    val carta = jogo.descarte.lastOrNull()
                    if (carta == null) Vaga("") else key(carta) { Carta(carta, alturaCarta, dica == Dica.Descarte) { jogar(jogo.jogarDescarte()) } }
                }
                Spacer(Modifier.weight(1f))
                repeat(4) { naipe ->
                    Box(Modifier.weight(1f)) {
                        val valor = jogo.guardadas[naipe]
                        if (valor == 0) Vaga(CartaBaralho(naipe, 1).simbolo) else key(valor) { Carta(CartaBaralho(naipe, valor), alturaCarta) }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().heightIn(min = 250.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                jogo.colunas.forEachIndexed { i, coluna ->
                    Column(Modifier.weight(1f)) {
                        if (coluna.vazia) Vaga("")
                        coluna.fechadas.forEach { _ -> Verso(faixaFechada) }
                        coluna.abertas.forEachIndexed { j, carta ->
                            val marcada = (dica as? Dica.Coluna)?.let { it.coluna == i && j >= it.indice } == true
                            key(carta) {
                                Carta(carta, if (j == coluna.abertas.lastIndex) alturaCarta else faixaAberta, marcada) { jogar(jogo.jogarColuna(i, j)) }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (jogo.venceu) Box(Modifier.surgir()) { Aviso("Parabéns! Você completou a paciência e ganhou 150 estrelas.", R.drawable.il_trophy, atencao = true) }
        else recado?.let { Aviso(it) }
        if (jogo.podeTerminar) {
            Botao("Guardar o resto", { terminando = true }, icone = R.drawable.il_check, carregando = terminando)
            Spacer(Modifier.height(12.dp))
        } else if (!jogo.venceu) {
            Botao("Dica", {
                val achada = jogo.dica()
                dica = achada
                recado = when (achada) {
                    null -> "Não achei outra jogada. Desfaça ou comece um novo jogo."
                    Dica.Monte -> "Toque no monte, no alto à esquerda."
                    else -> "Toque na carta com a borda laranja."
                }
            }, tipo = TipoBotao.Secundario, icone = R.drawable.il_lightbulb)
            Spacer(Modifier.height(12.dp))
            Botao("Desfazer", {
                jogo = anteriores.last()
                anteriores = anteriores.dropLast(1)
                recado = null
                dica = null
            }, tipo = TipoBotao.Secundario, icone = R.drawable.il_undo_2, habilitado = anteriores.isNotEmpty())
            Spacer(Modifier.height(12.dp))
        }
        Botao(if (recomecar && !jogo.venceu) "Toque de novo para recomeçar" else "Novo jogo", {
            if (jogo.venceu || recomecar || anteriores.isEmpty()) {
                jogo = nova()
                anteriores = emptyList()
                recomecar = false
                recado = null
                dica = null
            } else recomecar = true
        }, tipo = if (jogo.venceu) TipoBotao.Principal else TipoBotao.SoTexto)
        Texto("Forme colunas do rei ao ás, alternando preto e vermelho. No alto, guarde cada naipe do ás ao rei.", cor = c.textoSuave)
    }
}

private val bordaDaDica = Color(0xFFE07A00)

@Composable
private fun Carta(carta: CartaBaralho, altura: Dp, marcada: Boolean = false, onClick: (() -> Unit)? = null) {
    // Cartas mantêm fundo branco no alto contraste: o vermelho e o preto fazem parte do jogo.
    val cor = if (carta.vermelha) Color(0xFFB83232) else Color(0xFF0A1418)
    Column(
        Modifier.surgir().fillMaxWidth().height(altura).clip(formaCarta).background(Color.White)
            .border(if (marcada) 3.dp else 1.dp, if (marcada) bordaDaDica else Color(0xFF7D949D), formaCarta)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics { contentDescription = carta.nome }.padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Texto(carta.rotulo + carta.simbolo + "\uFE0E", tamanho = tamanhoLimitado(if (carta.valor == 10) 15f else 18f, 1f), cor = cor, negrito = true, maxLinhas = 1)
        if (altura == alturaCarta) Texto(carta.simbolo + "\uFE0E", tamanho = tamanhoLimitado(27f, 1f), cor = cor, maxLinhas = 1)
    }
}

@Composable
private fun Verso(altura: Dp, descricao: String? = null, marcada: Boolean = false, onClick: (() -> Unit)? = null) {
    Box(
        Modifier.fillMaxWidth().height(altura).clip(formaCarta).background(Color(0xFF00766C))
            .border(if (marcada) 3.dp else 1.dp, if (marcada) bordaDaDica else Color.White, formaCarta)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .then(if (descricao != null) Modifier.semantics { contentDescription = descricao } else Modifier)
    )
}

@Composable
private fun Vaga(simbolo: String, descricao: String? = null, marcada: Boolean = false, onClick: (() -> Unit)? = null) {
    Box(
        Modifier.fillMaxWidth().height(alturaCarta).clip(formaCarta)
            .border(if (marcada) 3.dp else 1.5.dp, if (marcada) bordaDaDica else Cores.atual.bordaCampo, formaCarta)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .then(if (descricao != null) Modifier.semantics { contentDescription = descricao } else Modifier),
        contentAlignment = Alignment.Center
    ) { if (simbolo.isNotEmpty()) Texto(simbolo + "\uFE0E", tamanho = tamanhoLimitado(20f), cor = Cores.atual.textoSuave, maxLinhas = 1) }
}
