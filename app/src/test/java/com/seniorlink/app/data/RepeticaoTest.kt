package com.seniorlink.app.data

import com.seniorlink.app.alarm.HorarioLembrete
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepeticaoTest {

    private val fuso = TimeZone.getTimeZone("America/Sao_Paulo")

    /** 23/12/2026 é uma quarta-feira. */
    private fun em(dia: Int, hora: Int, minuto: Int = 0): Long = Calendar.getInstance(fuso).apply {
        clear()
        set(2026, Calendar.DECEMBER, dia, hora, minuto, 0)
    }.timeInMillis

    private val segQuaSex = Lembrete(horario = "20:00", repeticao = Repeticao.ALGUNS_DIAS, dias = "2,4,6")

    @Test
    fun `alguns dias toca so nos dias escolhidos`() {
        assertEquals(em(23, 20), HorarioLembrete.proximoDisparo(segQuaSex, em(23, 8), fuso))
        assertEquals(em(25, 20), HorarioLembrete.proximoDisparo(segQuaSex, em(23, 20), fuso))
        assertEquals(em(28, 20), HorarioLembrete.proximoDisparo(segQuaSex, em(26, 9), fuso))
    }

    @Test
    fun `mesmo dia da semana seguinte quando so ha um dia`() {
        val quarta = segQuaSex.copy(dias = "4")
        assertEquals(em(30, 20), HorarioLembrete.proximoDisparo(quarta, em(23, 21), fuso))
    }

    @Test
    fun `uma vez toca na data marcada e nunca mais`() {
        val consulta = Lembrete(horario = "14:30", repeticao = Repeticao.UMA_VEZ, data = "2026-12-24")
        assertEquals(em(24, 14, 30), HorarioLembrete.proximoDisparo(consulta, em(23, 8), fuso))
        assertNull(HorarioLembrete.proximoDisparo(consulta, em(24, 15), fuso))
    }

    @Test
    fun `sem dia escolhido nao agenda nada`() {
        assertNull(HorarioLembrete.proximoDisparo(segQuaSex.copy(dias = ""), em(23, 8), fuso))
    }

    @Test
    fun `lembrete antigo sem repeticao continua diario`() {
        val antigo = Lembrete(horario = "08:00")
        assertTrue(Repeticao.valeNoDia(antigo, em(27, 12), fuso))
        assertEquals("Todos os dias", Repeticao.descrever(antigo))
    }

    @Test
    fun `feito hoje so volta a tocar na proxima data`() {
        val fim = HorarioLembrete.fimDoDia(em(23, 7), fuso)
        assertEquals(em(24, 8), HorarioLembrete.proximoDisparo(Lembrete(horario = "08:00"), fim, fuso))
    }

    @Test
    fun `descricoes ficam claras`() {
        assertEquals("Seg, qua e sex", Repeticao.descrever(segQuaSex))
        assertEquals("Toda semana, ter", Repeticao.descrever(segQuaSex.copy(dias = "3")))
        val consulta = Lembrete(repeticao = Repeticao.UMA_VEZ, data = "2026-12-24")
        assertEquals("Só hoje", Repeticao.descrever(consulta, hoje = "2026-12-24"))
        assertEquals("Só em 24/12", Repeticao.descrever(consulta, hoje = "2026-12-23"))
    }

    @Test
    fun `valores estranhos no campo de dias sao ignorados`() {
        assertEquals(setOf(2, 6), Repeticao.lerDias("6, 2,9,x,"))
        assertEquals("2,6", Repeticao.gravarDias(setOf(6, 2)))
        assertFalse(Repeticao.valeNoDia(segQuaSex.copy(dias = "x"), em(23, 8), fuso))
    }

    @Test
    fun `distancia e sinal`() {
        assertEquals(0.0, distanciaEmMetros(-23.55, -46.55, -23.55, -46.55), 0.01)
        assertEquals(111.2, distanciaEmMetros(-23.55, -46.55, -23.551, -46.55), 0.5)
        assertFalse(semSinalRecente(1_000_000, 1_000_000 + 5 * 60_000))
        assertTrue(semSinalRecente(1_000_000, 1_000_000 + 40 * 60_000))
        assertTrue(semSinalRecente(0))
    }
}
