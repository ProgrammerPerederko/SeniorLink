package com.seniorlink.app.alarm

import com.seniorlink.app.data.AreaSegura
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.Posicao
import com.seniorlink.app.data.descreverRaio
import com.seniorlink.app.data.foraDaArea
import com.seniorlink.app.ui.screens.LADO
import com.seniorlink.app.ui.screens.montarGrade
import com.seniorlink.app.ui.screens.palavraEntre
import java.util.Calendar
import java.util.TimeZone
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MelhoriasTest {

    private val fuso = TimeZone.getTimeZone("America/Sao_Paulo")
    private fun em(dia: Int, hora: Int, minuto: Int = 0): Long = Calendar.getInstance(fuso).apply {
        clear()
        set(2026, Calendar.DECEMBER, dia, hora, minuto, 0)
    }.timeInMillis

    private val remedio = Lembrete(id = "a", titulo = "Losartana", horario = "08:00")

    @Test
    fun `confere o horario de hoje mesmo se a tela abrir na meia hora de tolerancia`() {
        assertEquals(em(23, 8), VerificadorDeEsquecimento.proximoHorario(remedio, em(23, 8, 20), fuso))
        assertEquals(em(24, 8), VerificadorDeEsquecimento.proximoHorario(remedio, em(23, 8, 31), fuso))
    }

    @Test
    fun `feito hoje passa a conferencia para o dia seguinte`() {
        assertEquals(em(24, 8), VerificadorDeEsquecimento.proximoHorario(remedio.copy(concluido = true), em(23, 7, 50), fuso))
    }

    @Test
    fun `so o feito do mesmo dia evita o aviso`() {
        assertTrue(VerificadorDeEsquecimento.foiEsquecido(remedio, em(23, 8), fuso))
        assertTrue(VerificadorDeEsquecimento.foiEsquecido(remedio.copy(concluido = true, concluidoEm = "2026-12-22"), em(23, 8), fuso))
        assertFalse(VerificadorDeEsquecimento.foiEsquecido(remedio.copy(concluido = true, concluidoEm = "2026-12-23"), em(23, 8), fuso))
    }

    @Test
    fun `lembrete perto da meia-noite usa o dia do horario`() {
        val tarde = remedio.copy(horario = "23:45", concluido = true, concluidoEm = "2026-12-23")
        assertFalse(VerificadorDeEsquecimento.foiEsquecido(tarde, em(23, 23, 45), fuso))
    }

    @Test
    fun `lembrete criado depois do horario nao conta como esquecido`() {
        val novo = remedio.copy(alteradoEm = em(23, 8, 10))
        assertEquals(em(24, 8), VerificadorDeEsquecimento.proximoHorario(novo, em(23, 8, 10), fuso))
        assertFalse(VerificadorDeEsquecimento.foiEsquecido(novo, em(23, 8), fuso))
    }

    @Test
    fun `area considera a margem de erro do gps`() {
        val area = AreaSegura(-23.55, -46.55, 1000)
        fun a(graus: Double, erro: Double) = Posicao(-23.55 + graus, -46.55, erro)
        assertEquals(false, foraDaArea(area, a(0.005, 20.0)))
        assertEquals(true, foraDaArea(area, a(0.012, 20.0)))
        assertNull(foraDaArea(area, a(0.0095, 200.0)))
        assertEquals("500 metros", descreverRaio(500))
        assertEquals("2 km", descreverRaio(2000))
    }

    @Test
    fun `caca-palavras sempre cabe e pode ser resolvido`() {
        val palavras = listOf("BANANA", "UVA", "ALFACE", "LIMAO")
        repeat(200) { semente ->
            val grade = montarGrade(palavras, Random(semente))
            assertEquals(LADO * LADO, grade.letras.size)
            palavras.forEach { p ->
                val casas = grade.posicoes.getValue(p)
                assertEquals(p, casas.map { grade.letras[it] }.joinToString(""))
                assertEquals(p, grade.palavraEntre(casas.last(), casas.first()))
            }
        }
    }
}
