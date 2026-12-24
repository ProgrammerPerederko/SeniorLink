package com.seniorlink.app.util

import kotlin.math.abs

/**
 * Reconhece o padrão comum de uma queda na força medida pelo acelerômetro (m/s²; parado ≈ 9,8):
 * um instante quase sem peso, um impacto forte e, depois, o aparelho parado.
 *
 * É uma ajuda, não um equipamento médico: quedas lentas podem passar e derrubar o celular
 * pode disparar. Por isso o app sempre pergunta antes de avisar a família.
 */
class DetectorDeQueda {
    private var inicioSemPeso = 0L
    private var fimSemPeso = 0L
    private var impacto = 0L
    private var amostras = 0
    private var emMovimento = 0

    /** Recebe uma leitura e devolve true quando o padrão se completa. */
    fun amostra(forca: Float, tempoMs: Long): Boolean {
        if (impacto != 0L) return observarDepoisDoImpacto(forca, tempoMs)

        if (forca < SEM_PESO) {
            if (inicioSemPeso == 0L) inicioSemPeso = tempoMs
            if (tempoMs - inicioSemPeso >= DURACAO_SEM_PESO_MS) fimSemPeso = tempoMs
        } else {
            inicioSemPeso = 0L
        }
        if (forca > IMPACTO && fimSemPeso != 0L && tempoMs - fimSemPeso <= JANELA_IMPACTO_MS) {
            impacto = tempoMs
            amostras = 0
            emMovimento = 0
        }
        return false
    }

    private fun observarDepoisDoImpacto(forca: Float, tempoMs: Long): Boolean {
        val passado = tempoMs - impacto
        if (passado < ACOMODAR_MS) return false
        amostras++
        if (abs(forca - GRAVIDADE) > FOLGA_PARADO) emMovimento++
        if (passado < ACOMODAR_MS + OBSERVAR_MS) return false
        val parado = amostras > 0 && emMovimento.toFloat() / amostras < 0.15f
        reiniciar()
        return parado
    }

    private fun reiniciar() {
        inicioSemPeso = 0L
        fimSemPeso = 0L
        impacto = 0L
    }

    private companion object {
        const val GRAVIDADE = 9.8f
        const val SEM_PESO = 4f
        const val DURACAO_SEM_PESO_MS = 120L
        const val IMPACTO = 25f
        const val JANELA_IMPACTO_MS = 1_000L
        const val ACOMODAR_MS = 2_000L
        const val OBSERVAR_MS = 5_000L
        const val FOLGA_PARADO = 2.5f
    }
}
