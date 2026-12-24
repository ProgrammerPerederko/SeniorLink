package com.seniorlink.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.ui.theme.Atkinson
import com.seniorlink.app.ui.theme.Cores

enum class TipoBotao { Principal, Secundario, Ajuda, Remover, SoTexto, SobreAlerta, ContornoClaro }

@Composable
fun Botao(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tipo: TipoBotao = TipoBotao.Principal,
    @DrawableRes icone: Int? = null,
    altura: Dp = 60.dp,
    tamanho: TextUnit = 20.sp,
    habilitado: Boolean = true,
    carregando: Boolean = false
) {
    val c = Cores.atual
    val branco = Color.White
    val (fundo, frente, borda) = when (tipo) {
        TipoBotao.Principal -> Triple(c.acao, c.sobreAcao, null)
        TipoBotao.Secundario -> Triple(c.superficie, c.titulo, c.titulo)
        TipoBotao.Ajuda -> Triple(c.alerta, c.sobreAlerta, null)
        TipoBotao.Remover -> Triple(c.superficie, c.alertaTexto, c.alertaTexto)
        TipoBotao.SoTexto -> Triple(Color.Transparent, c.titulo, null)
        // Usados sobre fundo vermelho ou marinho nas telas de alarme.
        TipoBotao.SobreAlerta -> Triple(branco, Color(0xFFB83232), null)
        TipoBotao.ContornoClaro -> Triple(Color.Transparent, branco, branco)
    }
    val forma = RoundedCornerShape(16.dp)
    val ativo = habilitado && !carregando
    val toque = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .afundaAoTocar(toque)
            .heightIn(min = altura)
            .alpha(if (habilitado) 1f else 0.5f)
            .clip(forma)
            .background(fundo)
            .then(if (borda != null) Modifier.border(2.dp, borda, forma) else Modifier)
            .clickable(toque, LocalIndication.current, enabled = ativo, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (carregando) {
            CircularProgressIndicator(Modifier.size(28.dp).semantics { contentDescription = "Aguarde" }, color = frente, strokeWidth = 3.dp)
        } else {
            if (icone != null) {
                Icone(icone, tamanho = (tamanho.value + 5).dp, cor = frente)
                Spacer(Modifier.width(10.dp))
            }
            Texto(texto, tamanho = tamanho, cor = frente, negrito = true, alinhar = TextAlign.Center)
        }
    }
}

@Composable
fun Campo(
    rotulo: String,
    valor: String,
    onValor: (String) -> Unit,
    modifier: Modifier = Modifier,
    exemplo: String = "",
    teclado: KeyboardType = KeyboardType.Text,
    maiusculas: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    acaoTeclado: ImeAction = ImeAction.Next,
    senha: Boolean = false,
    umaLinha: Boolean = true
) {
    val c = Cores.atual
    var visivel by remember { mutableStateOf(false) }
    Column(modifier.padding(bottom = 18.dp)) {
        Texto(rotulo, tamanho = 17.sp, cor = c.titulo, negrito = true)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = valor,
            onValueChange = onValor,
            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).semantics { contentDescription = rotulo },
            singleLine = umaLinha,
            textStyle = TextStyle(fontFamily = Atkinson, fontSize = 18.sp, color = c.texto),
            placeholder = { Texto(exemplo, cor = c.textoSuave) },
            keyboardOptions = KeyboardOptions(capitalization = maiusculas, keyboardType = teclado, imeAction = acaoTeclado),
            visualTransformation = if (senha && !visivel) PasswordVisualTransformation() else VisualTransformation.None,
            trailingIcon = if (!senha) null else {
                {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { visivel = !visivel },
                        contentAlignment = Alignment.Center
                    ) {
                        Icone(
                            if (visivel) R.drawable.il_eye_off else R.drawable.il_eye,
                            descricao = if (visivel) "Esconder a senha" else "Mostrar a senha"
                        )
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = c.texto, unfocusedTextColor = c.texto,
                focusedBorderColor = c.acao, unfocusedBorderColor = c.bordaCampo,
                focusedContainerColor = c.superficie, unfocusedContainerColor = c.superficie,
                cursorColor = c.acao
            )
        )
    }
}

/** Escolha única em botões arredondados; quebra de linha quando a letra está grande. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Opcoes(opcoes: List<String>, escolhida: String, onEscolher: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = Cores.atual
    FlowRow(
        modifier.fillMaxWidth().padding(bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        opcoes.forEach { opcao ->
            val ativa = opcao == escolhida
            Box(
                Modifier.heightIn(min = 50.dp).clip(CircleShape)
                    .background(if (ativa) c.selecao else c.superficie)
                    .then(if (ativa) Modifier else Modifier.border(1.5.dp, c.bordaCampo, CircleShape))
                    .selectable(selected = ativa, role = Role.RadioButton, onClick = { onEscolher(opcao) })
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) { Texto(opcao, tamanho = 17.sp, cor = if (ativa) c.sobreSelecao else c.titulo, negrito = true, maxLinhas = 1) }
        }
    }
}

/** Várias escolhas ao mesmo tempo, com um "certo" nas marcadas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpcoesMultiplas(opcoes: List<String>, escolhidas: Collection<String>, onAlternar: (String) -> Unit) {
    val c = Cores.atual
    FlowRow(
        Modifier.fillMaxWidth().padding(bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        opcoes.forEach { opcao ->
            val ativa = opcao in escolhidas
            Row(
                Modifier.heightIn(min = 50.dp).clip(CircleShape)
                    .background(if (ativa) c.selecao else c.superficie)
                    .border(1.5.dp, if (ativa) c.selecao else c.bordaCampo, CircleShape)
                    .toggleable(value = ativa, role = Role.Checkbox, onValueChange = { onAlternar(opcao) })
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (ativa) {
                    Icone(R.drawable.il_check, tamanho = 20.dp, cor = c.sobreSelecao)
                    Spacer(Modifier.width(6.dp))
                }
                Texto(opcao, tamanho = 17.sp, cor = if (ativa) c.sobreSelecao else c.titulo, negrito = true)
            }
        }
    }
}

/** Campo que não abre o teclado: o toque mostra a lista para escolher. */
@Composable
fun CampoEscolha(rotulo: String, valor: String, vazio: String, onAbrir: () -> Unit) {
    val c = Cores.atual
    val forma = RoundedCornerShape(14.dp)
    Column(Modifier.padding(bottom = 18.dp)) {
        Texto(rotulo, tamanho = 17.sp, cor = c.titulo, negrito = true)
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(forma).background(c.superficie).border(1.5.dp, c.bordaCampo, forma)
                .clickable(role = Role.DropdownList, onClick = onAbrir).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Texto(valor.ifBlank { vazio }, Modifier.weight(1f), cor = if (valor.isBlank()) c.textoSuave else c.texto, negrito = valor.isNotBlank())
            Icone(R.drawable.il_chevron_right)
        }
    }
}

@Composable
fun Avatar(nome: String, modifier: Modifier = Modifier, tamanho: Dp = 52.dp) {
    val partes = nome.trim().split(" ").filter { it.isNotBlank() }
    val iniciais = when (partes.size) {
        0 -> "?"
        1 -> partes[0].take(2)
        else -> "${partes.first().take(1)}${partes.last().take(1)}"
    }.uppercase()
    Box(modifier.size(tamanho).clip(CircleShape).background(Cores.atual.ceu), contentAlignment = Alignment.Center) {
        Texto(iniciais, tamanho = (tamanho.value * 0.36f).sp, cor = Cores.atual.titulo, negrito = true, maxLinhas = 1)
    }
}

@Composable
fun Cartao(
    modifier: Modifier = Modifier,
    fundo: Color = Cores.atual.superficie,
    borda: Color? = Cores.atual.linha,
    respiro: Dp = 18.dp,
    conteudo: @Composable ColumnScope.() -> Unit
) {
    val forma = RoundedCornerShape(20.dp)
    Column(
        modifier.fillMaxWidth().clip(forma).background(fundo)
            .then(if (borda != null) Modifier.border(1.5.dp, borda, forma) else Modifier)
            .padding(respiro),
        content = conteudo
    )
}

/** Linha tocável com ícone (ou iniciais), título, apoio e um elemento no fim. */
@Composable
fun Linha(
    titulo: String,
    apoio: String? = null,
    @DrawableRes icone: Int? = null,
    avatar: String? = null,
    onClick: (() -> Unit)? = null,
    fundo: Color = Cores.atual.superficie,
    cor: Color = Cores.atual.titulo,
    fundoIcone: Color = Cores.atual.ceu,
    fim: (@Composable () -> Unit)? = if (onClick != null) {
        { Icone(R.drawable.il_chevron_right) }
    } else null
) {
    val forma = RoundedCornerShape(18.dp)
    val toque = remember { MutableInteractionSource() }
    Row(
        Modifier.padding(bottom = 10.dp).fillMaxWidth().heightIn(min = 80.dp).afundaAoTocar(toque).clip(forma).background(fundo)
            .border(1.5.dp, Cores.atual.linha, forma)
            .then(if (onClick != null) Modifier.clickable(toque, LocalIndication.current, role = Role.Button, onClick = onClick) else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (avatar != null) {
            Avatar(avatar)
            Spacer(Modifier.width(14.dp))
        } else if (icone != null) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(fundoIcone), contentAlignment = Alignment.Center) {
                Icone(icone, tamanho = 26.dp, cor = cor)
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Texto(titulo, tamanho = 19.sp, cor = cor, negrito = true)
            if (!apoio.isNullOrBlank()) Texto(apoio, tamanho = 17.sp, cor = Cores.atual.textoSuave)
        }
        if (fim != null) {
            Spacer(Modifier.width(8.dp))
            fim()
        }
    }
}

/** Linha com chave de ligar e desligar; a linha inteira é a área de toque. */
@Composable
fun LinhaChave(titulo: String, apoio: String, @DrawableRes icone: Int, ligada: Boolean, onMudar: (Boolean) -> Unit) {
    val c = Cores.atual
    val forma = RoundedCornerShape(18.dp)
    Row(
        Modifier.padding(bottom = 10.dp).fillMaxWidth().heightIn(min = 80.dp).clip(forma).background(c.superficie)
            .border(1.5.dp, c.linha, forma)
            .toggleable(value = ligada, role = Role.Switch, onValueChange = onMudar)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(c.ceu), contentAlignment = Alignment.Center) {
            Icone(icone, tamanho = 26.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Texto(titulo, tamanho = 19.sp, cor = c.titulo, negrito = true)
            Texto(apoio, tamanho = 17.sp, cor = c.textoSuave)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = ligada, onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = c.acao, checkedThumbColor = c.sobreAcao,
                uncheckedTrackColor = c.fundo, uncheckedBorderColor = c.bordaCampo, uncheckedThumbColor = c.bordaCampo
            )
        )
    }
}

@Composable
fun Aviso(texto: String, @DrawableRes icone: Int = R.drawable.il_info, atencao: Boolean = false) {
    val c = Cores.atual
    val cor = if (atencao) c.ambar else c.titulo
    Row(
        Modifier.padding(bottom = 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (atencao) c.ambarSuave else c.ceu).padding(14.dp)
    ) {
        Icone(icone, cor = cor)
        Spacer(Modifier.width(10.dp))
        Texto(texto, tamanho = 17.sp, cor = cor)
    }
}

@Composable
fun Progresso(feitos: Int, total: Int) {
    val c = Cores.atual
    Column(Modifier.padding(bottom = 18.dp).semantics(mergeDescendants = true) {}) {
        Texto("$feitos de $total feitos hoje", tamanho = 20.sp, cor = c.titulo, negrito = true)
        Spacer(Modifier.height(8.dp))
        BarraProgresso(if (total == 0) 0f else feitos.toFloat() / total)
    }
}

@Composable
fun BarraProgresso(fracao: Float, altura: Dp = 14.dp) {
    val c = Cores.atual
    val cheia by animateFloatAsState(fracao.coerceIn(0f, 1f), tween(450), label = "progresso")
    Box(Modifier.fillMaxWidth().height(altura).clip(CircleShape).background(if (c.altoContraste) c.superficie else Color(0xFFD3E3E3))) {
        Box(Modifier.fillMaxWidth(cheia).fillMaxHeight().clip(CircleShape).background(c.acao))
    }
}
