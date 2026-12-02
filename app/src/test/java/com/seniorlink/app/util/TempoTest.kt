package com.seniorlink.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TempoTest {

    private val agora = 1_000_000_000L

    @Test
    fun `descreve o tempo decorrido em linguagem simples`() {
        assertEquals("agora mesmo", descreverTempoDecorrido(agora - 30_000, agora))
        assertEquals("há 5 min", descreverTempoDecorrido(agora - 5 * 60_000, agora))
        assertEquals("há 2 h", descreverTempoDecorrido(agora - 2 * 3_600_000, agora))
        assertEquals("há 3 dia(s)", descreverTempoDecorrido(agora - 3 * 86_400_000L, agora))
    }

    @Test
    fun `timestamp ausente ou no futuro nao quebra`() {
        assertEquals("horário desconhecido", descreverTempoDecorrido(null, agora))
        assertEquals("horário desconhecido", descreverTempoDecorrido(0L, agora))
        assertEquals("agora mesmo", descreverTempoDecorrido(agora + 60_000, agora))
    }
}
