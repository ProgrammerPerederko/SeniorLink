package com.seniorlink.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp

/**
 * Animações curtas e discretas. O Compose respeita a opção "Remover animações" do
 * Android, então quem se incomoda com movimento não vê nenhuma delas.
 */

/** Trava a rolagem da [Tela] enquanto o dedo está em algo que também se arrasta, como o mapa. */
val LocalTravaRolagem = compositionLocalOf<(Boolean) -> Unit> { {} }

/** O conteúdo aparece subindo um pouco, uma vez, quando a tela abre. */
@Composable
fun Modifier.entradaSuave(): Modifier {
    if (LocalInspectionMode.current) return this
    val avanco = remember { Animatable(0f) }
    LaunchedEffect(Unit) { avanco.animateTo(1f, tween(260)) }
    return graphicsLayer {
        alpha = avanco.value
        translationY = (1f - avanco.value) * 14.dp.toPx()
    }
}

/** O elemento encolhe de leve enquanto está pressionado. */
@Composable
fun Modifier.afundaAoTocar(origem: InteractionSource): Modifier {
    val pressionado by origem.collectIsPressedAsState()
    val escala by animateFloatAsState(if (pressionado) 0.97f else 1f, tween(90), label = "toque")
    return graphicsLayer {
        scaleX = escala
        scaleY = escala
    }
}

/** Surge crescendo até o tamanho normal: usado em acertos e vitórias. */
@Composable
fun Modifier.surgir(): Modifier {
    if (LocalInspectionMode.current) return this
    val escala = remember { Animatable(0.7f) }
    LaunchedEffect(Unit) { escala.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 380f)) }
    return graphicsLayer {
        scaleX = escala.value
        scaleY = escala.value
        alpha = ((escala.value - 0.7f) / 0.3f).coerceIn(0f, 1f)
    }
}

/** Balança para os lados a cada mudança de [vezes]; em zero, fica parado. */
@Composable
fun Modifier.balancar(vezes: Int): Modifier {
    val desvio = remember { Animatable(0f) }
    LaunchedEffect(vezes) {
        if (vezes > 0) desvio.animateTo(0f, keyframes {
            durationMillis = 320
            -8f at 60
            8f at 140
            -5f at 220
            0f at 320
        })
    }
    return graphicsLayer { translationX = desvio.value.dp.toPx() }
}
