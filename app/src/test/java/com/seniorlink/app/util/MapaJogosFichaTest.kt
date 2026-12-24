package com.seniorlink.app.util

import com.seniorlink.app.data.EscolhaDaFicha
import com.seniorlink.app.data.OpcoesDaFicha
import com.seniorlink.app.data.Posicao
import com.seniorlink.app.location.FiltroDePosicao
import com.seniorlink.app.ui.screens.LADO
import com.seniorlink.app.ui.screens.ajudarNaPalavra
import com.seniorlink.app.ui.screens.chaveDoMapaValida
import com.seniorlink.app.ui.screens.ditados
import com.seniorlink.app.ui.screens.intrusos
import com.seniorlink.app.ui.screens.letrasParaMontar
import com.seniorlink.app.ui.screens.palavras
import com.seniorlink.app.ui.screens.sortearConta
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapaJogosFichaTest {

    private val boa = Posicao(-23.5600, -46.5400, 10.0, 1_000_000)

    @Test
    fun `leitura aproximada nao tira o ponto do lugar`() {
        val antena = Posicao(-23.5700, -46.5500, 900.0, boa.timestamp + 10_000)
        assertTrue(FiltroDePosicao.aceitar(null, antena))
        assertFalse(FiltroDePosicao.aceitar(boa, antena))
        assertTrue("depois de 2 minutos vale o que houver", FiltroDePosicao.aceitar(boa, antena.copy(timestamp = boa.timestamp + 130_000)))
        assertTrue(FiltroDePosicao.aceitar(antena, boa.copy(timestamp = antena.timestamp + 1)))
        assertFalse("mais antiga", FiltroDePosicao.aceitar(boa, boa.copy(timestamp = boa.timestamp - 1)))
    }

    @Test
    fun `parado nao mexe e andando mexe`() {
        assertFalse(FiltroDePosicao.mexeu(boa, boa.copy(latitude = boa.latitude + 0.00003)))
        assertTrue(FiltroDePosicao.mexeu(boa, boa.copy(latitude = boa.latitude + 0.0005)))
        assertFalse(FiltroDePosicao.recente(boa, boa.timestamp + 3_600_000))
    }

    @Test
    fun `chave de exemplo nao conta como chave do mapa`() {
        listOf(null, "", "SEM_CHAVE", "DEFAULT_API_KEY").forEach { assertFalse(chaveDoMapaValida(it)) }
        assertTrue(chaveDoMapaValida("AIzaExemplo"))
    }

    @Test
    fun `ficha antiga nao perde nada ao abrir e salvar`() {
        val lido = OpcoesDaFicha.remedios.ler("Losartana 50mg (manhã), aas, Rivotril 0,5 mg; Metformina")
        assertEquals(listOf("AAS", "Metformina"), lido.marcadas)
        assertEquals("Losartana 50mg (manhã), Rivotril 0,5 mg", lido.outros)
        assertEquals("AAS, Metformina, Losartana 50mg (manhã), Rivotril 0,5 mg", lido.texto)
        assertEquals(lido, OpcoesDaFicha.remedios.ler(lido.texto))
        assertEquals("", OpcoesDaFicha.alergias.ler("").texto)
    }

    @Test
    fun `nenhuma e as outras opcoes se excluem`() {
        val lista = OpcoesDaFicha.alergias
        val com = lista.alternar(lista.alternar(EscolhaDaFicha(), "Dipirona"), "Leite")
        assertEquals("Dipirona, Leite", com.texto)
        val nenhuma = lista.alternar(com, lista.nenhuma)
        assertEquals(lista.nenhuma, nenhuma.texto)
        assertEquals("Leite", lista.alternar(nenhuma, "Leite").texto)
        assertEquals("Mel", lista.escrever(nenhuma, "Mel").texto)
        assertEquals("Leite", lista.alternar(com, "Dipirona").texto)
    }

    @Test
    fun `sangue antigo vira opcao`() {
        assertEquals("O+", OpcoesDaFicha.sangueDe("o +"))
        assertEquals("AB-", OpcoesDaFicha.sangueDe("AB negativo"))
        assertEquals("Não sei", OpcoesDaFicha.sangueDe("não sei"))
        assertEquals("", OpcoesDaFicha.sangueDe(""))
    }

    @Test
    fun `rodada premia mais quem acerta de primeira`() {
        val inicio = Rodada(2)
        val direto = inicio.acertar(40)
        assertEquals(40, direto.estrelas)
        assertEquals("acertar duas vezes não soma", 40, direto.acertar(40).estrelas)
        val fim = direto.proxima().errar("a").acertar(40).proxima()
        assertEquals(60, fim.estrelas)
        assertEquals(1, fim.dePrimeira)
        assertTrue(fim.terminou)
    }

    @Test
    fun `conteudo dos jogos esta coerente`() {
        ditados.forEach { assertFalse(it.inicio, it.fim in it.outras) }
        assertEquals(ditados.size, ditados.map { it.inicio }.toSet().size)
        intrusos.forEach { i -> assertEquals(4, i.itens.toMap().size); assertTrue(i.itens.any { it.second == i.resposta }) }
        palavras.forEach { assertTrue(it.texto, it.texto.length <= LADO && it.texto.all { l -> l in 'A'..'Z' }) }
        assertEquals(palavras.size, palavras.map { it.texto }.toSet().size)
    }

    @Test
    fun `ajuda sempre leva a palavra certa`() {
        palavras.forEach { palavra ->
            val letras = letrasParaMontar(palavra.texto, Random(1))
            var usadas = listOf(letras.indices.first { letras[it] != palavra.texto[0] })
            repeat(palavra.texto.length) { usadas = ajudarNaPalavra(palavra.texto, letras, usadas) }
            assertEquals(palavra.texto, usadas.map { letras[it] }.joinToString(""))
        }
    }

    @Test
    fun `contas tem resultado positivo`() {
        repeat(300) { i -> listOf("Somar", "Diminuir", "Misturar").forEach { assertTrue(sortearConta(it, Random(i)).resposta >= 1) } }
    }

    @Test
    fun `dica da paciencia sempre aponta uma jogada possivel`() {
        repeat(200) { semente ->
            var jogo = Paciencia.nova(Random(semente))
            repeat(400) {
                val proximo = when (val dica = jogo.dica()) {
                    null -> return@repeat
                    is Dica.Coluna -> jogo.jogarColuna(dica.coluna, dica.indice)
                    Dica.Descarte -> jogo.jogarDescarte()
                    Dica.Monte -> jogo.virarMonte()
                }
                assertNotNull(proximo)
                jogo = proximo!!
            }
            while (jogo.podeTerminar) jogo = jogo.guardarUma()!!
        }
    }
}
