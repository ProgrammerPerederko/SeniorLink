package com.seniorlink.app.data

import com.seniorlink.app.ui.viewmodel.escolherIdoso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EscolherIdosoTest {
    private val ana = PerfilIdosoVinculado(id = "a", nome = "Ana")
    private val novo = PerfilIdosoVinculado(id = "n", nome = "José")

    @Test
    fun `quem acabou de ser cadastrado aparece antes de a lista chegar`() {
        assertEquals(novo, escolherIdoso(emptyList(), "n", novo))
        assertEquals("não mostra a ficha de outra pessoa", novo, escolherIdoso(listOf(ana), "n", novo))
    }

    @Test
    fun `os dados do servidor valem mais que os do cadastro`() {
        val completo = novo.copy(idade = "80")
        assertEquals(completo, escolherIdoso(listOf(ana, completo), "n", novo))
    }

    @Test
    fun `sem escolha usa o primeiro e ignora o recente de outra escolha`() {
        assertEquals(ana, escolherIdoso(listOf(ana), "", novo))
        assertNull(escolherIdoso(emptyList(), "", novo))
        assertNull(escolherIdoso(emptyList(), "", null))
    }
}
