package com.seniorlink.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.seniorlink.app.model.SeniorLinkPrefs

private val LocalPaleta = staticCompositionLocalOf { PaletaPadrao }

/** Acesso curto à paleta atual: `Cores.atual.acao`. */
object Cores {
    val atual: Paleta
        @Composable
        @ReadOnlyComposable
        get() = LocalPaleta.current
}

/**
 * Tema do aplicativo. O tamanho de letra escolhido em Ajustes é somado ao do sistema
 * por meio da densidade, então nenhuma tela precisa multiplicar tamanhos na mão.
 */
@Composable
fun SeniorLinkTheme(
    altoContraste: Boolean = SeniorLinkPrefs.altoContraste,
    escalaFonte: Float = SeniorLinkPrefs.escalaFonte,
    content: @Composable () -> Unit
) {
    val paleta = if (altoContraste) PaletaAltoContraste else PaletaPadrao
    val esquema = if (altoContraste) {
        darkColorScheme(
            primary = paleta.acao, onPrimary = paleta.sobreAcao,
            background = paleta.fundo, onBackground = paleta.texto,
            surface = paleta.superficie, onSurface = paleta.texto,
            error = paleta.alerta, onError = paleta.sobreAlerta
        )
    } else {
        lightColorScheme(
            primary = paleta.acao, onPrimary = paleta.sobreAcao,
            background = paleta.fundo, onBackground = paleta.texto,
            surface = paleta.superficie, onSurface = paleta.texto,
            error = paleta.alerta, onError = paleta.sobreAlerta
        )
    }
    val densidade = LocalDensity.current

    CompositionLocalProvider(
        LocalPaleta provides paleta,
        LocalDensity provides Density(densidade.density, densidade.fontScale * escalaFonte)
    ) {
        MaterialTheme(colorScheme = esquema, typography = Typography, content = content)
    }
}
