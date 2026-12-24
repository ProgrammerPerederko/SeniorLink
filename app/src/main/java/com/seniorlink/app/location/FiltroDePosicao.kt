package com.seniorlink.app.location

import com.seniorlink.app.data.Posicao
import com.seniorlink.app.data.distanciaEmMetros

/** Decide se uma leitura nova merece mover o ponto no mapa. */
object FiltroDePosicao {
    private const val VALIDADE_MS = 2 * 60_000L

    /**
     * Recusa leituras mais velhas que a atual e leituras bem menos precisas enquanto a
     * atual ainda é recente. Sem isso, o ponto pula entre o GPS e a posição aproximada
     * da antena de celular.
     */
    fun aceitar(atual: Posicao?, nova: Posicao): Boolean {
        if (atual == null) return true
        if (nova.timestamp < atual.timestamp) return false
        val erroAtual = atual.precisao ?: return true
        val erroNovo = nova.precisao ?: return true
        val recente = nova.timestamp - atual.timestamp < VALIDADE_MS
        return !(recente && erroNovo > 40.0 && erroNovo > erroAtual * 2)
    }

    /** Oscilação do GPS com a pessoa parada: o mapa não precisa se mexer. */
    fun mexeu(atual: Posicao?, nova: Posicao): Boolean {
        if (atual == null) return true
        return distanciaEmMetros(atual.latitude, atual.longitude, nova.latitude, nova.longitude) > 8.0 ||
            (nova.precisao ?: 0.0) < (atual.precisao ?: 0.0) * 0.6
    }

    fun recente(posicao: Posicao, agora: Long): Boolean = agora - posicao.timestamp < VALIDADE_MS
}
