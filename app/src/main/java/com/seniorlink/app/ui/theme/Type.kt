package com.seniorlink.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.seniorlink.app.R

/** Atkinson Hyperlegible: criada pelo Braille Institute para leitores com baixa visão. */
val Atkinson = FontFamily(
    Font(R.font.atkinson_regular, FontWeight.Normal),
    Font(R.font.atkinson_bold, FontWeight.Bold)
)

private val base = Typography()

val Typography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Atkinson),
    displayMedium = base.displayMedium.copy(fontFamily = Atkinson),
    displaySmall = base.displaySmall.copy(fontFamily = Atkinson),
    headlineLarge = base.headlineLarge.copy(fontFamily = Atkinson),
    headlineMedium = base.headlineMedium.copy(fontFamily = Atkinson),
    headlineSmall = base.headlineSmall.copy(fontFamily = Atkinson),
    titleLarge = base.titleLarge.copy(fontFamily = Atkinson),
    titleMedium = base.titleMedium.copy(fontFamily = Atkinson),
    titleSmall = base.titleSmall.copy(fontFamily = Atkinson),
    bodyLarge = base.bodyLarge.copy(fontFamily = Atkinson),
    bodyMedium = base.bodyMedium.copy(fontFamily = Atkinson),
    bodySmall = base.bodySmall.copy(fontFamily = Atkinson),
    labelLarge = base.labelLarge.copy(fontFamily = Atkinson),
    labelMedium = base.labelMedium.copy(fontFamily = Atkinson),
    labelSmall = base.labelSmall.copy(fontFamily = Atkinson)
)
