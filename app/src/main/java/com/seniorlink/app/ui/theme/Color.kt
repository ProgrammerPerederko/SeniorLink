package com.seniorlink.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Cores do SeniorLink por função, não por nome de cor. As telas usam só esta paleta,
 * então o modo alto contraste vale para o aplicativo inteiro.
 */
@Immutable
data class Paleta(
    val fundo: Color,
    val superficie: Color,
    val titulo: Color,
    val texto: Color,
    val textoSuave: Color,
    val linha: Color,
    val bordaCampo: Color,
    val acao: Color,
    val sobreAcao: Color,
    val destaque: Color,
    val sobreDestaque: Color,
    val selecao: Color,
    val sobreSelecao: Color,
    val menta: Color,
    val ceu: Color,
    val alerta: Color,
    val sobreAlerta: Color,
    val alertaTexto: Color,
    val alertaSuave: Color,
    val ambar: Color,
    val ambarSuave: Color,
    val altoContraste: Boolean
)

val PaletaPadrao = Paleta(
    fundo = Color(0xFFF6FAF9),
    superficie = Color(0xFFFFFFFF),
    titulo = Color(0xFF073B5C),
    texto = Color(0xFF173B4D),
    textoSuave = Color(0xFF47626F),
    linha = Color(0xFFCFDEDF),
    bordaCampo = Color(0xFF7D949D),
    acao = Color(0xFF00766C),
    sobreAcao = Color(0xFFFFFFFF),
    destaque = Color(0xFF073B5C),
    sobreDestaque = Color(0xFFFFFFFF),
    selecao = Color(0xFF073B5C),
    sobreSelecao = Color(0xFFFFFFFF),
    menta = Color(0xFFE1F2EF),
    ceu = Color(0xFFE6F0F8),
    alerta = Color(0xFFB83232),
    sobreAlerta = Color(0xFFFFFFFF),
    alertaTexto = Color(0xFFB83232),
    alertaSuave = Color(0xFFFCECEB),
    ambar = Color(0xFF8A4B00),
    ambarSuave = Color(0xFFFFF1D9),
    altoContraste = false
)

private val Amarelo = Color(0xFFFFD84D)
private val Preto = Color(0xFF0A1418)
private val Grafite = Color(0xFF17262D)

val PaletaAltoContraste = Paleta(
    fundo = Preto,
    superficie = Grafite,
    titulo = Amarelo,
    texto = Color.White,
    textoSuave = Color.White,
    linha = Amarelo,
    bordaCampo = Amarelo,
    acao = Amarelo,
    sobreAcao = Preto,
    destaque = Grafite,
    sobreDestaque = Color.White,
    selecao = Amarelo,
    sobreSelecao = Preto,
    menta = Preto,
    ceu = Preto,
    alerta = Amarelo,
    sobreAlerta = Preto,
    alertaTexto = Amarelo,
    alertaSuave = Preto,
    ambar = Amarelo,
    ambarSuave = Preto,
    altoContraste = true
)
