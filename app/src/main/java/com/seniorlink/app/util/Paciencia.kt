package com.seniorlink.app.util

import kotlin.random.Random

/** Naipes na ordem ♠ ♥ ♦ ♣; 1 e 2 são vermelhos. */
data class CartaBaralho(val naipe: Int, val valor: Int) {
    val vermelha: Boolean get() = naipe == 1 || naipe == 2
    val rotulo: String get() = when (valor) { 1 -> "A"; 11 -> "J"; 12 -> "Q"; 13 -> "K"; else -> "$valor" }
    val simbolo: String get() = listOf("♠", "♥", "♦", "♣")[naipe]
    val nome: String get() {
        val v = when (valor) { 1 -> "Ás"; 11 -> "Valete"; 12 -> "Dama"; 13 -> "Rei"; else -> "$valor" }
        return "$v de ${listOf("espadas", "copas", "ouros", "paus")[naipe]}"
    }
}

data class Coluna(val fechadas: List<CartaBaralho> = emptyList(), val abertas: List<CartaBaralho> = emptyList()) {
    val vazia: Boolean get() = fechadas.isEmpty() && abertas.isEmpty()
}

sealed interface Dica {
    data class Coluna(val coluna: Int, val indice: Int) : Dica
    data object Descarte : Dica
    data object Monte : Dica
}

/**
 * Paciência clássica com um toque só: quem joga escolhe a carta e o jogo acha o lugar.
 * Arrastar cartas pequenas é difícil para quem tem tremor ou baixa visão.
 */
data class Paciencia(
    val monte: List<CartaBaralho>,
    val descarte: List<CartaBaralho> = emptyList(),
    /** Maior valor já guardado de cada naipe. */
    val guardadas: List<Int> = listOf(0, 0, 0, 0),
    val colunas: List<Coluna>
) {
    val venceu: Boolean get() = guardadas.all { it == 13 }

    /** Vira uma carta do monte; quando acaba, o descarte volta para o monte. */
    fun virarMonte(): Paciencia? = when {
        monte.isNotEmpty() -> copy(monte = monte.dropLast(1), descarte = descarte + monte.last())
        descarte.isNotEmpty() -> copy(monte = descarte.reversed(), descarte = emptyList())
        else -> null
    }

    fun jogarDescarte(): Paciencia? {
        val carta = descarte.lastOrNull() ?: return null
        val sem = copy(descarte = descarte.dropLast(1))
        return sem.guardar(carta) ?: sem.encaixar(listOf(carta), -1)
    }

    /** Joga a carta aberta [indice] da coluna, levando junto as que estão em cima dela. */
    fun jogarColuna(coluna: Int, indice: Int): Paciencia? {
        val origem = colunas[coluna]
        if (indice !in origem.abertas.indices) return null
        val grupo = origem.abertas.drop(indice)
        // Um rei que já ocupa o começo de uma coluna não ganha nada mudando de lugar.
        val reiParado = grupo.first().valor == 13 && indice == 0 && origem.fechadas.isEmpty()
        val sem = copy(colunas = colunas.mapIndexed { i, c -> if (i == coluna) c.retirar(indice) else c })
        if (grupo.size == 1) sem.guardar(grupo.first())?.let { return it }
        return if (reiParado) null else sem.encaixar(grupo, coluna)
    }

    /** Só faltam as cartas viradas para cima: dá para guardar todas em sequência. */
    val podeTerminar: Boolean get() = !venceu && monte.isEmpty() && descarte.isEmpty() && colunas.all { it.fechadas.isEmpty() }

    /** Próxima carta de alguma coluna que pode ser guardada no alto. */
    fun guardarUma(): Paciencia? = colunas.indices.firstNotNullOfOrNull { i ->
        colunas[i].abertas.lastIndex.takeIf { it >= 0 }?.let { jogarColuna(i, it) }?.takeIf { it.guardadas != guardadas }
    }

    /** Uma jogada que ajuda, ou null quando não há nenhuma à vista. */
    fun dica(): Dica? {
        colunas.forEachIndexed { i, coluna ->
            if (coluna.abertas.isNotEmpty() && jogarColuna(i, coluna.abertas.lastIndex)?.let { it.guardadas != guardadas } == true) return Dica.Coluna(i, coluna.abertas.lastIndex)
        }
        colunas.forEachIndexed { i, coluna ->
            if (coluna.fechadas.isNotEmpty() && jogarColuna(i, 0) != null) return Dica.Coluna(i, 0)
        }
        if (jogarDescarte() != null) return Dica.Descarte
        // Vira-se uma carta por vez, então todas as do monte podem chegar à mesa.
        if ((monte + descarte).any { copy(descarte = listOf(it)).jogarDescarte() != null }) return Dica.Monte
        return null
    }

    private fun Coluna.retirar(indice: Int): Coluna {
        val restantes = abertas.take(indice)
        return if (restantes.isEmpty() && fechadas.isNotEmpty()) Coluna(fechadas.dropLast(1), listOf(fechadas.last())) else copy(abertas = restantes)
    }

    private fun guardar(carta: CartaBaralho): Paciencia? =
        if (guardadas[carta.naipe] != carta.valor - 1) null
        else copy(guardadas = guardadas.mapIndexed { i, v -> if (i == carta.naipe) carta.valor else v })

    private fun encaixar(grupo: List<CartaBaralho>, origem: Int): Paciencia? {
        val primeira = grupo.first()
        val destino = colunas.indices.firstOrNull { i ->
            val topo = colunas[i].abertas.lastOrNull()
            i != origem && if (topo == null) primeira.valor == 13 && colunas[i].vazia
            else topo.valor == primeira.valor + 1 && topo.vermelha != primeira.vermelha
        } ?: return null
        return copy(colunas = colunas.mapIndexed { i, c -> if (i == destino) c.copy(abertas = c.abertas + grupo) else c })
    }

    companion object {
        fun nova(sorteio: Random = Random.Default): Paciencia {
            val baralho = (0..3).flatMap { n -> (1..13).map { CartaBaralho(n, it) } }.shuffled(sorteio).toMutableList()
            val colunas = (1..7).map { tamanho ->
                val cartas = List(tamanho) { baralho.removeAt(baralho.lastIndex) }
                Coluna(cartas.dropLast(1), cartas.takeLast(1))
            }
            return Paciencia(monte = baralho.toList(), colunas = colunas)
        }
    }
}
