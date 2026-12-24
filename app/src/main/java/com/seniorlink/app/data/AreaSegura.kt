package com.seniorlink.app.data

/** Círculo combinado com a família; sair dele gera um aviso. */
data class AreaSegura(val latitude: Double, val longitude: Double, val raioMetros: Int)

/**
 * A posição está fora da área? Retorna null quando a margem de erro do GPS não deixa
 * decidir: perto da borda, é melhor manter o estado anterior do que alarmar à toa.
 */
fun foraDaArea(area: AreaSegura, posicao: Posicao): Boolean? {
    val distancia = distanciaEmMetros(area.latitude, area.longitude, posicao.latitude, posicao.longitude)
    val erro = posicao.precisao ?: 0.0
    return when {
        distancia - erro > area.raioMetros -> true
        distancia <= area.raioMetros -> false
        else -> null
    }
}

fun descreverRaio(metros: Int): String = if (metros < 1000) "$metros metros" else "${metros / 1000} km"

/** Algo que o idoso esqueceu: notado pelo app (lembrete sem confirmação) ou anotado por alguém. */
data class Esquecimento(
    val id: String = "",
    val tipo: String = "Outro",
    val texto: String = "",
    val em: Long = 0L,
    val por: String = "",
    val automatico: Boolean = false
)
