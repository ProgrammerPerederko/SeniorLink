package com.seniorlink.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class CodigoAcessoTest {

    @Test
    fun `codigo gerado tem tamanho fixo e so usa o alfabeto permitido`() {
        val random = Random(42)
        repeat(500) {
            val codigo = CodigoAcesso.gerar(random)
            assertEquals(CodigoAcesso.TAMANHO, codigo.length)
            assertTrue(codigo, CodigoAcesso.valido(codigo))
        }
    }

    @Test
    fun `alfabeto nao tem caracteres que se confundem`() {
        listOf('0', 'O', '1', 'I', 'L').forEach {
            assertFalse("$it não deveria estar no alfabeto", it in CodigoAcesso.ALFABETO)
        }
    }

    @Test
    fun `codigos gerados raramente se repetem`() {
        val codigos = (1..2_000).map { CodigoAcesso.gerar() }.toSet()
        assertEquals(2_000, codigos.size)
    }

    @Test
    fun `normalizar remove espacos e hifen e coloca em maiusculas`() {
        assertEquals("ABCD2345", CodigoAcesso.normalizar(" abcd-2345 "))
        assertEquals("ABCD2345", CodigoAcesso.normalizar("AB CD 23 45"))
    }

    @Test
    fun `valido rejeita tamanho errado e caracteres fora do alfabeto`() {
        assertFalse(CodigoAcesso.valido("ABC2345"))
        assertFalse(CodigoAcesso.valido("ABCD23456"))
        assertFalse(CodigoAcesso.valido("ABCD2340"))
        assertFalse(CodigoAcesso.valido("abcd2345"))
        assertTrue(CodigoAcesso.valido("ABCD2345"))
    }

    @Test
    fun `formatar separa em dois blocos de quatro`() {
        assertEquals("ABCD-2345", CodigoAcesso.formatar("ABCD2345"))
        assertEquals("ABC", CodigoAcesso.formatar("ABC"))
    }

    @Test
    fun `alfabeto do app e o mesmo das security rules`() {
        val regras = java.io.File("../database.rules.json").takeIf { it.exists() }
            ?: java.io.File("database.rules.json")
        val conteudo = regras.readText()
        assertTrue(
            "database.rules.json deve validar o mesmo alfabeto do app",
            conteudo.contains("[${CodigoAcesso.ALFABETO}]{${CodigoAcesso.TAMANHO}}")
        )
    }
}
