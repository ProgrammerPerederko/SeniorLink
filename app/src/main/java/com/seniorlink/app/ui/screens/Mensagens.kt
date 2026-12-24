package com.seniorlink.app.ui.screens

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.SharedFlow

/** Mostra os avisos curtos emitidos por um ViewModel. */
@Composable
internal fun MostrarMensagens(mensagens: SharedFlow<String>) {
    val context = LocalContext.current
    LaunchedEffect(mensagens) {
        mensagens.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }
}
