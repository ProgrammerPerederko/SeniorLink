package com.seniorlink.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.ui.theme.Cores

/** Texto com o espaçamento de linha do layout (1,3x o tamanho). */
@Composable
fun Texto(
    texto: String,
    modifier: Modifier = Modifier,
    tamanho: TextUnit = 18.sp,
    cor: Color = Cores.atual.texto,
    negrito: Boolean = false,
    alinhar: TextAlign? = null,
    maxLinhas: Int = Int.MAX_VALUE
) {
    Text(
        text = texto,
        modifier = modifier,
        color = cor,
        fontSize = tamanho,
        lineHeight = tamanho * 1.3f,
        fontWeight = if (negrito) FontWeight.Bold else FontWeight.Normal,
        textAlign = alinhar,
        maxLines = maxLinhas,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun Titulo(texto: String, modifier: Modifier = Modifier, tamanho: TextUnit = 30.sp, cor: Color = Cores.atual.titulo, alinhar: TextAlign? = null) {
    Texto(texto, modifier.semantics { heading() }, tamanho, cor, negrito = true, alinhar = alinhar)
}

/** Título de uma seção, com ação opcional à direita. */
@Composable
fun Secao(texto: String, acao: String? = null, onAcao: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Titulo(texto, Modifier.weight(1f), 20.sp)
        if (acao != null) {
            Box(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onAcao).padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) { Texto(acao, tamanho = 17.sp, cor = Cores.atual.acao, negrito = true) }
        }
    }
}

@Composable
fun Icone(@DrawableRes id: Int, modifier: Modifier = Modifier, tamanho: Dp = 24.dp, cor: Color = Cores.atual.titulo, descricao: String? = null) {
    Icon(painterResource(id), descricao, modifier.size(tamanho), tint = cor)
}

/** Pouco espaço para a letra escolhida: as telas trocam colunas lado a lado por uma só. */
@Composable
fun letraApertada(): Boolean = LocalConfiguration.current.screenWidthDp / LocalDensity.current.fontScale < 300f

/** Para rótulos em espaço fixo (abas e dias): crescem só até [limite] para não serem cortados. */
@Composable
fun tamanhoLimitado(base: Float, limite: Float = 1.1f): TextUnit {
    val escala = LocalDensity.current.fontScale
    return (base * minOf(escala, limite) / escala).sp
}

/**
 * Estrutura comum das telas: botão de voltar com texto, título, conteúdo rolável e
 * rodapé fixo (barra de ajuda do idoso ou abas do responsável e do cuidador).
 */
@Composable
fun Tela(
    titulo: String? = null,
    subtitulo: String? = null,
    voltar: String = "Voltar",
    onVoltar: (() -> Unit)? = null,
    rodape: (@Composable () -> Unit)? = null,
    rolavel: Boolean = true,
    conteudo: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize().background(Cores.atual.fundo).imePadding()) {
        var travada by remember { mutableStateOf(false) }
        val rolagem = if (rolavel) Modifier.verticalScroll(rememberScrollState(), enabled = !travada) else Modifier
        CompositionLocalProvider(LocalTravaRolagem provides { travada = it }) {
        Column(Modifier.weight(1f).fillMaxWidth().then(rolagem).entradaSuave().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(8.dp))
            if (onVoltar != null) {
                BotaoVoltar(voltar, onVoltar)
                Spacer(Modifier.height(14.dp))
            } else if (titulo != null) {
                Spacer(Modifier.height(8.dp))
            }
            if (titulo != null) Titulo(titulo)
            if (subtitulo != null) {
                Spacer(Modifier.height(4.dp))
                Texto(subtitulo, cor = Cores.atual.textoSuave)
            }
            if (titulo != null) Spacer(Modifier.height(18.dp))
            conteudo()
            Spacer(Modifier.height(24.dp))
        }
        }
        rodape?.invoke()
    }
}

@Composable
fun BotaoVoltar(texto: String, onClick: () -> Unit) {
    Row(
        Modifier.heightIn(min = 48.dp).clip(CircleShape).background(Cores.atual.superficie)
            .border(1.5.dp, Cores.atual.linha, CircleShape).clickable(role = Role.Button, onClick = onClick).padding(start = 8.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icone(R.drawable.il_chevron_left)
        Spacer(Modifier.width(4.dp))
        Texto(texto, cor = Cores.atual.titulo, negrito = true)
    }
}
