package com.seniorlink.app.util

import com.seniorlink.app.data.Contato
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.tituloDoAlerta
import com.seniorlink.app.ui.screens.horaFalada
import com.seniorlink.app.ui.screens.resumoDoDia
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MelhoriasFinaisTest {

    // ---------- queda ----------

    private class Simulacao {
        val detector = DetectorDeQueda()
        var tempo = 1_000L
        var disparou = false
        fun por(ms: Long, forca: (Long) -> Float) = apply {
            val fim = tempo + ms
            while (tempo < fim) {
                if (detector.amostra(forca(tempo), tempo)) disparou = true
                tempo += 20
            }
        }
    }

    private fun andando(t: Long) = 9.8f + 4f * kotlin.math.sin(t / 80.0).toFloat()

    @Test
    fun `queda com a pessoa parada depois dispara`() {
        assertTrue(Simulacao().por(3000) { andando(it) }.por(300) { 1.5f }.por(60) { 38f }.por(8000) { 9.8f }.disparou)
    }

    @Test
    fun `levantar e seguir andando nao dispara`() {
        assertFalse(Simulacao().por(300) { 1.5f }.por(60) { 38f }.por(12_000) { andando(it) }.disparou)
    }

    @Test
    fun `andar sentar e bater o celular na mesa nao dispara`() {
        assertFalse(Simulacao().por(20_000) { andando(it) }.disparou)
        assertFalse(Simulacao().por(2000) { 9.8f }.por(60) { 40f }.por(9000) { 9.8f }.disparou)
    }

    @Test
    fun `volta a vigiar depois de um movimento descartado`() {
        val s = Simulacao().por(300) { 1.5f }.por(60) { 38f }.por(9000) { andando(it) }
        assertFalse(s.disparou)
        assertTrue(s.por(300) { 1f }.por(60) { 35f }.por(8000) { 9.8f }.disparou)
    }

    @Test
    fun `titulo do alerta diferencia queda`() {
        assertEquals("Possível queda de Maria", tituloDoAlerta("Maria", "queda"))
        assertEquals("Maria pediu ajuda", tituloDoAlerta("Maria", ""))
    }

    // ---------- voz ----------

    private val ana = Contato("1", "Ana Silva", "Família", "11")
    private val joao = Contato("2", "João", "Vizinho", "12")
    private fun ouvir(frase: String) = InterpreteDeVoz.interpretar(frase, listOf(ana, joao))

    @Test
    fun `entende ligacoes por nome e por relacao`() {
        assertEquals(ComandoVoz.Ligar(ana), ouvir("Liga para a Ana"))
        assertEquals(ComandoVoz.Ligar(joao), ouvir("quero ligar pro joao"))
        assertEquals(ComandoVoz.Ligar(joao), ouvir("ligar para o meu vizinho"))
        assertEquals(ComandoVoz.Ligar(ana), ouvir("me ajuda a ligar para Ana"))
        assertEquals(ComandoVoz.LigarParaQuem, ouvir("ligar para o Pedro"))
        assertEquals(ComandoVoz.Ligar(InterpreteDeVoz.SAMU), ouvir("chama a ambulância"))
    }

    @Test
    fun `entende socorro rotina e telas`() {
        listOf("socorro", "Eu caí", "preciso de ajuda", "é uma emergência").forEach { assertEquals(it, ComandoVoz.Ajuda, ouvir(it)) }
        listOf("O que eu tenho hoje?", "quais remédios", "como está meu dia").forEach { assertEquals(it, ComandoVoz.MeuDia, ouvir(it)) }
        assertEquals(ComandoVoz.Horas, ouvir("que horas são"))
        assertEquals("localizacao", (ouvir("Onde estou?") as ComandoVoz.Abrir).tela)
        assertEquals("golpes", (ouvir("me pediram um pix") as ComandoVoz.Abrir).tela)
        assertEquals(ComandoVoz.NaoEntendi, ouvir("banana azul"))
        assertEquals(ComandoVoz.NaoEntendi, ouvir(""))
    }

    @Test
    fun `resumo do dia e facil de ouvir`() {
        val agora = System.currentTimeMillis()
        val a = Lembrete("a", "Losartana", "08:00")
        assertEquals("Falta uma coisa hoje. Losartana, às 8 horas.", resumoDoDia(listOf(a), agora))
        assertTrue(resumoDoDia(listOf(a.copy(concluido = true)), agora).startsWith("Você já fez tudo"))
        assertEquals("Você não tem nada marcado para hoje.", resumoDoDia(emptyList(), agora))
        assertEquals("12 e 30", horaFalada("12:30"))
    }

    // ---------- paciência ----------

    private fun Paciencia.todas(): List<CartaBaralho> =
        monte + descarte + colunas.flatMap { it.fechadas + it.abertas } + guardadas.flatMapIndexed { n, v -> (1..v).map { CartaBaralho(n, it) } }

    @Test
    fun `nenhuma jogada perde ou duplica cartas`() {
        repeat(60) { semente ->
            val sorteio = Random(semente)
            var jogo = Paciencia.nova(sorteio)
            assertEquals(24, jogo.monte.size)
            repeat(250) {
                val opcoes = listOfNotNull(jogo.virarMonte(), jogo.jogarDescarte()) +
                    jogo.colunas.indices.flatMap { c -> jogo.colunas[c].abertas.indices.mapNotNull { i -> jogo.jogarColuna(c, i) } }
                jogo = opcoes.randomOrNull(sorteio) ?: return@repeat
                assertEquals(52, jogo.todas().toSet().size)
                assertEquals(52, jogo.todas().size)
                jogo.colunas.forEach { coluna ->
                    assertTrue(coluna.fechadas.isEmpty() || coluna.abertas.isNotEmpty())
                    coluna.abertas.zipWithNext().forEach { (a, b) -> assertTrue(a.valor == b.valor + 1 && a.vermelha != b.vermelha) }
                }
            }
        }
    }

    @Test
    fun `algum jogo pode ser vencido`() {
        val venceu = (0 until 400).any { semente ->
            var jogo = Paciencia.nova(Random(semente))
            var semAvanco = 0
            while (!jogo.venceu && semAvanco < 60) {
                val jogada = jogo.colunas.indices.firstNotNullOfOrNull { c ->
                    val coluna = jogo.colunas[c]
                    jogo.jogarColuna(c, coluna.abertas.lastIndex)?.takeIf { it.guardadas != jogo.guardadas }
                        ?: coluna.takeIf { it.fechadas.isNotEmpty() }?.let { jogo.jogarColuna(c, 0) }
                } ?: jogo.jogarDescarte()
                if (jogada != null) semAvanco = 0 else semAvanco++
                jogo = jogada ?: jogo.virarMonte() ?: break
            }
            jogo.venceu
        }
        assertTrue(venceu)
    }

    @Test
    fun `rei parado no comeco da coluna nao muda de lugar`() {
        val rei = CartaBaralho(0, 13)
        val jogo = Paciencia(monte = emptyList(), colunas = listOf(Coluna(abertas = listOf(rei)), Coluna()) + List(5) { Coluna() })
        assertNull(jogo.jogarColuna(0, 0))
    }
}
