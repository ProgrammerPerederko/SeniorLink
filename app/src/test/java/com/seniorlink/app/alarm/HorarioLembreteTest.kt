package com.seniorlink.app.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class HorarioLembreteTest {

    private val fuso = TimeZone.getTimeZone("America/Sao_Paulo")

    private fun instante(hora: Int, minuto: Int, dia: Int = 10): Long =
        Calendar.getInstance(fuso).apply {
            clear()
            set(2026, Calendar.DECEMBER, dia, hora, minuto, 0)
        }.timeInMillis

    @Test
    fun `interpreta horarios validos e rejeita invalidos`() {
        assertEquals(8 to 30, HorarioLembrete.interpretar("08:30"))
        assertEquals(23 to 59, HorarioLembrete.interpretar(" 23:59 "))
        assertNull(HorarioLembrete.interpretar("24:00"))
        assertNull(HorarioLembrete.interpretar("12:60"))
        assertNull(HorarioLembrete.interpretar("1230"))
        assertNull(HorarioLembrete.interpretar("Horário selecionado"))
    }

    @Test
    fun `horario ainda nao passado dispara hoje`() {
        val agora = instante(7, 0)
        assertEquals(instante(8, 30), HorarioLembrete.proximoDisparo("08:30", agora, fuso))
    }

    @Test
    fun `horario que ja passou dispara amanha`() {
        val agora = instante(9, 0)
        assertEquals(instante(8, 30, dia = 11), HorarioLembrete.proximoDisparo("08:30", agora, fuso))
    }

    @Test
    fun `exatamente no horario agenda para o dia seguinte`() {
        val agora = instante(8, 30)
        val proximo = HorarioLembrete.proximoDisparo("08:30", agora, fuso)!!
        assertTrue(proximo > agora)
        assertEquals(instante(8, 30, dia = 11), proximo)
    }
}
