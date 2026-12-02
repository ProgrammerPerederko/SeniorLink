package com.seniorlink.app.navigation

import com.seniorlink.app.data.Papel
import org.junit.Assert.assertEquals
import org.junit.Test

class NavegacaoTest {

    @Test
    fun `primeiro acesso mostra o onboarding`() {
        assertEquals("onboarding", Navegacao.rotaInicial(false, true, Papel.RESPONSAVEL, ""))
    }

    @Test
    fun `sem sessao vai para o login`() {
        assertEquals("login", Navegacao.rotaInicial(true, false, Papel.RESPONSAVEL, "abc"))
    }

    @Test
    fun `cada perfil reabre na sua area`() {
        assertEquals("responsavel", Navegacao.rotaInicial(true, true, Papel.RESPONSAVEL, ""))
        assertEquals("cuidador", Navegacao.rotaInicial(true, true, Papel.CUIDADOR, ""))
        assertEquals("inicio", Navegacao.rotaInicial(true, true, Papel.IDOSO, "idoso-1"))
    }

    @Test
    fun `idoso sem idoso vinculado ou sessao antiga sem papel voltam ao login`() {
        assertEquals("login", Navegacao.rotaInicial(true, true, Papel.IDOSO, ""))
        assertEquals("login", Navegacao.rotaInicial(true, true, null, "idoso-1"))
    }

    @Test
    fun `rotulos da home sao convertidos em rotas`() {
        assertEquals("localizacao", Navegacao.normalizarDestino("Localização"))
        assertEquals("contatos", Navegacao.normalizarDestino("Contatos de confiança"))
        assertEquals("configuracoes", Navegacao.normalizarDestino("Configurações"))
        assertEquals("lembretes", Navegacao.normalizarDestino("Novo lembrete"))
        assertEquals("jogos", Navegacao.normalizarDestino("Caça-palavras".replace("-", "")))
        assertEquals("inicio", Navegacao.normalizarDestino("qualquer coisa"))
    }
}
