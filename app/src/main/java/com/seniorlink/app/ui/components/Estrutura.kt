package com.seniorlink.app.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.ui.theme.Cores

/** Pedido de ajuda sempre visível no rodapé das telas principais do idoso. */
@Composable
fun BarraAjuda(onAjuda: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Cores.atual.superficie)) {
        HorizontalDivider(color = Cores.atual.linha, thickness = 1.5.dp)
        Botao(
            "Preciso de ajuda", onAjuda, Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            TipoBotao.Ajuda, R.drawable.il_siren, altura = 68.dp, tamanho = 23.sp
        )
    }
}

data class Aba(val rotulo: String, @DrawableRes val icone: Int)

@Composable
fun BarraAbas(abas: List<Aba>, atual: Int, onAba: (Int) -> Unit) {
    val c = Cores.atual
    Column(Modifier.fillMaxWidth().background(c.superficie)) {
        HorizontalDivider(color = c.linha, thickness = 1.5.dp)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            abas.forEachIndexed { indice, aba ->
                val ativa = indice == atual
                Column(
                    Modifier.weight(1f).heightIn(min = 64.dp)
                        .selectable(selected = ativa, role = Role.Tab, onClick = { onAba(indice) }),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.size(width = 60.dp, height = 34.dp).clip(CircleShape)
                            .background(if (ativa) (if (c.altoContraste) c.selecao else Color(0xFFCDE9E4)) else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icone(aba.icone, tamanho = 26.dp, cor = if (ativa) (if (c.altoContraste) c.sobreSelecao else c.titulo) else c.textoSuave)
                    }
                    Texto(
                        aba.rotulo, tamanho = tamanhoLimitado(15f), cor = if (ativa) c.titulo else c.textoSuave,
                        negrito = ativa, alinhar = TextAlign.Center, maxLinhas = 1
                    )
                }
            }
        }
    }
}

/** Painel que sobe da parte de baixo da tela para confirmar ou detalhar algo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Painel(titulo: String, onFechar: () -> Unit, conteudo: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onFechar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Cores.atual.fundo
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Titulo(titulo, tamanho = 26.sp)
            Spacer(Modifier.height(12.dp))
            conteudo()
        }
    }
}

@DrawableRes
fun iconeDaCategoria(categoria: String): Int = when (categoria) {
    "Remédio" -> R.drawable.il_pill
    "Consulta" -> R.drawable.il_stethoscope
    "Rotina", "Água / Rotina" -> R.drawable.il_glass_water
    else -> R.drawable.il_bell
}

/** Um lembrete da lista: tocar no cartão edita, tocar no círculo marca como feito. */
@Composable
fun CartaoLembrete(
    lembrete: Lembrete,
    detalhe: String,
    podeMarcar: Boolean,
    onMarcar: () -> Unit,
    onEditar: (() -> Unit)?
) {
    val c = Cores.atual
    val feito = lembrete.concluido
    val forma = RoundedCornerShape(20.dp)
    val fundo by animateColorAsState(if (feito) c.menta else c.superficie, label = "feito")
    val marca by animateFloatAsState(if (feito) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "marca")
    Row(
        Modifier.padding(bottom = 10.dp).fillMaxWidth().heightIn(min = 100.dp).clip(forma)
            .background(fundo)
            .border(1.5.dp, if (feito) c.menta else c.linha, forma)
            .then(if (onEditar != null) Modifier.clickable(role = Role.Button, onClickLabel = "Editar lembrete", onClick = onEditar) else Modifier)
            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.widthIn(min = 66.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Texto(lembrete.horario, tamanho = 21.sp, cor = if (feito) c.textoSuave else c.titulo, negrito = true, maxLinhas = 1)
            Spacer(Modifier.height(4.dp))
            Icone(iconeDaCategoria(lembrete.categoria), tamanho = 28.dp, cor = if (feito) c.acao else c.titulo)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Texto(lembrete.titulo, tamanho = 20.sp, cor = if (feito) c.textoSuave else c.titulo, negrito = true)
            Texto(detalhe, tamanho = 17.sp, cor = c.textoSuave)
        }
        if (podeMarcar) {
            Box(
                Modifier.size(60.dp).clip(CircleShape)
                    .clickable(role = Role.Checkbox, onClickLabel = if (feito) "Desmarcar" else "Marcar como feito", onClick = onMarcar),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape)
                        .background(if (feito) c.acao else c.superficie)
                        .border(2.5.dp, if (feito) c.acao else c.bordaCampo, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (feito) Icone(R.drawable.il_check, Modifier.scale(marca), 26.dp, cor = c.sobreAcao, descricao = "Feito")
                }
            }
        }
    }
}

/** Abre o discador com o número pronto; a pessoa ainda confirma a ligação. */
fun ligarPara(context: Context, telefone: String) {
    val numero = telefone.filter { it.isDigit() || it == '+' }
    if (numero.isBlank()) {
        Toast.makeText(context, "Este contato não tem telefone salvo.", Toast.LENGTH_LONG).show()
        return
    }
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", numero, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Este aparelho não faz ligações.", Toast.LENGTH_LONG).show()
    }
}
