package com.seniorlink.app.util

/** Andamento de uma rodada curta de perguntas. Errar nunca tira estrelas; só reduz o prêmio. */
data class Rodada(
    val total: Int,
    val numero: Int = 0,
    val erradas: Set<String> = emptySet(),
    val acertou: Boolean = false,
    val dePrimeira: Int = 0,
    val estrelas: Int = 0
) {
    val terminou: Boolean get() = numero >= total

    fun premio(valor: Int): Int = if (erradas.isEmpty()) valor else valor / 2

    fun acertar(valor: Int): Rodada =
        if (acertou) this else copy(acertou = true, dePrimeira = dePrimeira + if (erradas.isEmpty()) 1 else 0, estrelas = estrelas + premio(valor))

    fun errar(opcao: String): Rodada = if (acertou) this else copy(erradas = erradas + opcao)

    fun proxima(): Rodada = copy(numero = numero + 1, erradas = emptySet(), acertou = false)
}
