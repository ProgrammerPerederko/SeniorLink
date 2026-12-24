package com.seniorlink.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores

/** Orientações para quem acompanha: aba do cuidador e item do início do responsável. */
@Composable
fun GuiaScreen(titulo: String, onVoltar: (() -> Unit)? = null, rodape: (@Composable () -> Unit)? = null) {
    val passos = listOf(
        "Confirme os contatos" to "Veja quem pode ajudar em uma emergência.",
        "Verifique a localização" to "A permissão precisa estar ligada no celular do idoso, e o SeniorLink aberto.",
        "Ensine o básico" to "Mostre os lembretes e o botão de ajuda.",
        "Se algo falhar" to "Confira primeiro as permissões e a internet."
    )
    Tela(titulo, "Quatro passos para acompanhar com segurança.", onVoltar = onVoltar, rodape = rodape) {
        passos.forEachIndexed { i, (nome, texto) ->
            Cartao(Modifier.padding(bottom = 12.dp)) {
                Row {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(Cores.atual.acao), contentAlignment = Alignment.Center) {
                        Texto("${i + 1}", tamanho = 20.sp, cor = Cores.atual.sobreAcao, negrito = true)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Texto(nome, tamanho = 20.sp, cor = Cores.atual.titulo, negrito = true)
                        Spacer(Modifier.height(4.dp))
                        Texto(texto, cor = Cores.atual.textoSuave)
                    }
                }
            }
        }
    }
}
