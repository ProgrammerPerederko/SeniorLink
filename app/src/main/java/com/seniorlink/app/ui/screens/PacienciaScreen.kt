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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.seniorlink.app.R
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.util.CartaBaralho
import com.seniorlink.app.util.Paciencia
import kotlin.random.Random

private val alturaCarta = 62.dp
private val faixaAberta = 34.dp
private val faixaFechada = 12.dp
private val formaCarta = RoundedCornerShape(7.dp)

@Composable
internal fun JogoPaciencia(onSair: () -> Unit, onPontos: (Int) -> Unit, semente: Int? = null) {
    val c = Cores.atual
    fun nova() = Paciencia.nova(semente?.let { Random(it) } ?: Random.Default)
    var jogo by remember { mutableStateOf(nova()) }
    var anteriores by remember { mutableStateOf<List<Paciencia>>(emptyList()) }
    var semLugar by remember { mutableStateOf(false) }
    var recomecar by remember { mutableStateOf(false) }
    LaunchedEffect(jogo.venceu) { if (jogo.venceu) onPontos(150) }

    fun jogar(proximo: Paciencia?) {
        semLugar = proximo == null
        if (proximo != null) {
            anteriores = (anteriores + jogo).takeLast(60)
            jogo = proximo
        }
    }

    Tela("Paciência", "Toque na carta e ela vai para o lugar certo.", voltar = "Jogos", onVoltar = onSair) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.weight(1f)) {
                if (jogo.monte.isNotEmpty()) Verso(alturaCarta, "Virar carta do monte") { jogar(jogo.virarMonte()) }
                else Vaga("↻", "Recomeçar o monte") { jogar(jogo.virarMonte()) }
            }
            Box(Modifier.weight(1f)) {
                jogo.descarte.lastOrNull()?.let { Carta(it, alturaCarta) { jogar(jogo.jogarDescarte()) } } ?: Vaga("", null, null)
            }
            Spacer(Modifier.weight(1f))
            repeat(4) { naipe ->
                Box(Modifier.weight(1f)) {
                    val valor = jogo.guardadas[naipe]
                    if (valor == 0) Vaga(CartaBaralho(naipe, 1).simbolo, null, null) else Carta(CartaBaralho(naipe, valor), alturaCarta, null)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().heightIn(min = 230.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            jogo.colunas.forEachIndexed { i, coluna ->
                Column(Modifier.weight(1f)) {
                    if (coluna.vazia) Vaga("", null, null)
                    coluna.fechadas.forEach { _ -> Verso(faixaFechada, null, null) }
                    coluna.abertas.forEachIndexed { j, carta ->
                        Carta(carta, if (j == coluna.abertas.lastIndex) alturaCarta else faixaAberta) { jogar(jogo.jogarColuna(i, j)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (jogo.venceu) {
            Aviso("Parabéns! Você completou a paciência e ganhou 150 estrelas.", R.drawable.il_star, atencao = true)
        } else if (semLugar) Aviso("Essa carta não tem lugar agora. Tente outra ou vire o monte.")
        if (!jogo.venceu) {
            Botao("Desfazer", {
                jogo = anteriores.last()
                anteriores = anteriores.dropLast(1)
                semLugar = false
            }, tipo = TipoBotao.Secundario, icone = R.drawable.il_undo_2, habilitado = anteriores.isNotEmpty())
            Spacer(Modifier.height(12.dp))
        }
        Botao(if (recomecar && !jogo.venceu) "Toque de novo para recomeçar" else "Novo jogo", {
            if (jogo.venceu || recomecar || anteriores.isEmpty()) {
                jogo = nova()
                anteriores = emptyList()
                recomecar = false
                semLugar = false
            } else recomecar = true
        }, tipo = if (jogo.venceu) TipoBotao.Principal else TipoBotao.SoTexto)
        Texto("Forme colunas do rei ao ás, alternando preto e vermelho. No alto, guarde cada naipe do ás ao rei.", cor = c.textoSuave)
    }
}

@Composable
private fun Carta(carta: CartaBaralho, altura: Dp, onClick: (() -> Unit)?) {
    // Cartas mantêm fundo branco no alto contraste: o vermelho e o preto fazem parte do jogo.
    Box(
        Modifier.fillMaxWidth().height(altura).clip(formaCarta).background(Color.White).border(1.dp, Color(0xFF7D949D), formaCarta)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics { contentDescription = carta.nome }.padding(horizontal = 2.dp, vertical = 3.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Texto(carta.rotulo + carta.simbolo + "\uFE0E", tamanho = tamanhoLimitado(if (carta.valor == 10) 14f else 17f, 1f), cor = if (carta.vermelha) Color(0xFFB83232) else Color(0xFF0A1418), negrito = true, maxLinhas = 1)
    }
}

@Composable
private fun Verso(altura: Dp, descricao: String?, onClick: (() -> Unit)?) {
    Box(
        Modifier.fillMaxWidth().height(altura).clip(formaCarta).background(Color(0xFF00766C)).border(1.dp, Color.White, formaCarta)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .then(if (descricao != null) Modifier.semantics { contentDescription = descricao } else Modifier)
    )
}

@Composable
private fun Vaga(simbolo: String, descricao: String?, onClick: (() -> Unit)?) {
    Box(
        Modifier.fillMaxWidth().height(alturaCarta).clip(formaCarta).border(1.5.dp, Cores.atual.bordaCampo, formaCarta)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .then(if (descricao != null) Modifier.semantics { contentDescription = descricao } else Modifier),
        contentAlignment = Alignment.Center
    ) { if (simbolo.isNotEmpty()) Texto(simbolo + "\uFE0E", tamanho = tamanhoLimitado(20f), cor = Cores.atual.textoSuave, maxLinhas = 1) }
}
