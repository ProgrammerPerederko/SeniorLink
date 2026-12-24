package com.seniorlink.app.ui

import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.Repeticao
import com.seniorlink.app.ui.screens.comDataAcertada
import com.seniorlink.app.ui.screens.juntarNomes
import com.seniorlink.app.ui.screens.lembreteEmDestaque
import com.seniorlink.app.ui.screens.letrasParaMontar
import com.seniorlink.app.ui.screens.opcoesDaConta
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegrasDasTelasTest {

    private fun em(dia: Int, hora: Int): Long = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.DECEMBER, dia, hora, 0, 0)
    }.timeInMillis

    @Test
    fun `uma vez vale para hoje ou amanha conforme a hora`() {
        val novo = Lembrete(horario = "14:00", repeticao = Repeticao.UMA_VEZ)
        assertEquals("2026-12-23", comDataAcertada(novo, novo, em(23, 8)).data)
        assertEquals("2026-12-24", comDataAcertada(novo, novo, em(23, 15)).data)
    }

    @Test
    fun `editar so o texto mantem a data marcada`() {
        val salvo = Lembrete(id = "1", titulo = "A", horario = "14:00", repeticao = Repeticao.UMA_VEZ, data = "2026-12-24")
        assertEquals("2026-12-24", comDataAcertada(salvo.copy(titulo = "B"), salvo, em(23, 8)).data)
    }

    @Test
    fun `destaque ignora o que ja foi feito`() {
        val feito = Lembrete(id = "1", horario = "08:00", concluido = true)
        val pendente = Lembrete(id = "2", horario = "12:30")
        assertEquals(pendente, lembreteEmDestaque(listOf(pendente, feito), em(23, 9)))
        assertNull(lembreteEmDestaque(listOf(feito), em(23, 9)))
    }

    @Test
    fun `nomes em portugues`() {
        assertEquals("Ana", juntarNomes(listOf("Ana")))
        assertEquals("Ana, Júlia e Carlos", juntarNomes(listOf("Ana", "Júlia", "Carlos")))
    }

    @Test
    fun `contas sempre tem quatro respostas diferentes com a certa`() {
        (5..33).forEach { certa ->
            val opcoes = opcoesDaConta(certa)
            assertEquals(4, opcoes.toSet().size)
            assertTrue(certa in opcoes && opcoes.all { it > 0 })
        }
    }

    @Test
    fun `letras permitem montar a palavra inteira`() {
        listOf("CAFE", "FAMILIA").forEach { palavra ->
            val letras = letrasParaMontar(palavra)
            assertEquals(8, letras.size)
            assertTrue(palavra.toSet().all { l -> letras.count { it == l } >= palavra.count { it == l } })
        }
    }
}
