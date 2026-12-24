package com.seniorlink.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seniorlink.app.R
import com.seniorlink.app.data.Contato
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.ui.viewmodel.ContatosViewModel

/** [fixo] é um contato que aparece no topo e não pode ser excluído (o celular do idoso). */
@Composable
fun ContatosScreen(
    titulo: String,
    onVoltar: (() -> Unit)? = null,
    idosoId: String = "",
    fixo: Contato? = null,
    rodape: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val idAlvo = remember(idosoId) { idosoId.ifBlank { Sessao.idosoId(context) } }
    val viewModel: ContatosViewModel = viewModel(key = "contatos_$idAlvo") { ContatosViewModel(idAlvo) }
    val contatos by viewModel.contatos.collectAsState()
    MostrarMensagens(viewModel.mensagens)
    val podeEditar = idosoId.isNotBlank() || controlesDoAparelho().editarContatos
    var criando by remember { mutableStateOf(false) }

    if (criando) {
        BackHandler { criando = false }
        NovoContatoConteudo({ criando = false }) { viewModel.salvar(it) { criando = false } }
    } else {
        ContatosConteudo(titulo, contatos, fixo, onVoltar, { criando = true }, { ligarPara(context, it) }, viewModel::excluir, rodape, podeEditar)
    }
}

@Composable
internal fun ContatosConteudo(
    titulo: String,
    contatos: List<Contato>?,
    fixo: Contato?,
    onVoltar: (() -> Unit)?,
    onNovo: () -> Unit,
    onLigar: (String) -> Unit,
    onExcluir: (Contato) -> Unit,
    rodape: (@Composable () -> Unit)?,
    podeEditar: Boolean = true
) {
    var aberto by remember { mutableStateOf<Contato?>(null) }
    Tela(titulo, onVoltar = onVoltar, rodape = rodape) {
        fixo?.let { CartaoContato(it, onAbrir = null) { onLigar(it.telefone) } }
        if (contatos != null && contatos.isEmpty()) {
            Texto("Adicione familiares, médicos e cuidadores para ligar com um toque.", Modifier.padding(bottom = 18.dp), 20.sp)
        }
        contatos.orEmpty().forEach { contato -> CartaoContato(contato, { aberto = contato }) { onLigar(contato.telefone) } }
        Spacer(Modifier.height(4.dp))
        if (podeEditar) Botao("Adicionar contato", onNovo, tipo = TipoBotao.Secundario, icone = R.drawable.il_plus, altura = 64.dp)
    }
    aberto?.let { contato ->
        var confirmarExclusao by remember(contato.id) { mutableStateOf(false) }
        Painel(contato.nome, { aberto = null }) {
            Texto(listOf(contato.parentesco, contato.telefone).filter { it.isNotBlank() }.joinToString("\n"), tamanho = 20.sp)
            Spacer(Modifier.height(20.dp))
            Botao("Ligar", { onLigar(contato.telefone) }, icone = R.drawable.il_phone, altura = 68.dp)
            if (podeEditar) Spacer(Modifier.height(12.dp))
            if (podeEditar) Botao(if (confirmarExclusao) "Toque de novo para excluir" else "Excluir contato", {
                if (confirmarExclusao) {
                    aberto = null
                    onExcluir(contato)
                } else confirmarExclusao = true
            }, tipo = TipoBotao.Remover, icone = R.drawable.il_trash_2)
        }
    }
}

@Composable
private fun CartaoContato(contato: Contato, onAbrir: (() -> Unit)?, onLigar: () -> Unit) {
    val c = Cores.atual
    val forma = RoundedCornerShape(20.dp)
    Row(
        Modifier.padding(bottom = 12.dp).fillMaxWidth().heightIn(min = 100.dp).clip(forma).background(c.superficie).border(1.5.dp, c.linha, forma)
            .then(if (onAbrir != null) Modifier.clickable(role = Role.Button, onClickLabel = "Ver contato", onClick = onAbrir) else Modifier)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(contato.nome, tamanho = 60.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Texto(contato.nome, tamanho = 21.sp, cor = c.titulo, negrito = true)
            if (contato.parentesco.isNotBlank()) Texto(contato.parentesco, cor = c.textoSuave)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(c.acao).clickable(role = Role.Button, onClick = onLigar),
            contentAlignment = Alignment.Center
        ) { Icone(R.drawable.il_phone, tamanho = 28.dp, cor = c.sobreAcao, descricao = "Ligar para ${contato.nome}") }
    }
}

@Composable
internal fun NovoContatoConteudo(onCancelar: () -> Unit, onSalvar: (Contato) -> Unit) {
    var nome by remember { mutableStateOf("") }
    var telefone by remember { mutableStateOf("") }
    var relacao by remember { mutableStateOf("Família") }
    Tela("Novo contato", voltar = "Cancelar", onVoltar = onCancelar) {
        Campo("Nome", nome, { nome = it.take(60) }, exemplo = "Ex.: Dra. Ana, filho Carlos", maiusculas = KeyboardCapitalization.Words)
        Campo("Telefone com DDD", telefone, { telefone = it.take(20) }, exemplo = "(11) 90000-0000", teclado = KeyboardType.Phone, acaoTeclado = ImeAction.Done)
        Texto("Quem é essa pessoa?", tamanho = 17.sp, cor = Cores.atual.titulo, negrito = true)
        Spacer(Modifier.height(6.dp))
        Opcoes(listOf("Família", "Médico", "Cuidador", "Vizinho"), relacao, { relacao = it })
        Botao("Salvar contato", { onSalvar(Contato(nome = nome, parentesco = relacao, telefone = telefone)) }, altura = 68.dp)
    }
}
