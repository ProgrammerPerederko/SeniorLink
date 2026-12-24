package com.seniorlink.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores

/** Pares de rótulo e valor em um cartão; o que falta aparece como "Não informado". */
@Composable
internal fun FichaResumida(itens: List<Pair<String, String>>) {
    Cartao(Modifier.padding(bottom = 16.dp)) {
        itens.forEachIndexed { i, (rotulo, valor) ->
            if (i > 0) HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Cores.atual.linha)
            Texto(rotulo, tamanho = 17.sp, cor = Cores.atual.textoSuave)
            Texto(valor.ifBlank { "Não informado" }, tamanho = 20.sp, negrito = valor.isNotBlank())
        }
    }
}

/** Formulário único da ficha, usado pelo responsável e pelo próprio idoso. */
@Composable
internal fun FormularioFicha(
    idoso: PerfilIdosoVinculado,
    titulo: String,
    subtitulo: String?,
    editarNome: Boolean,
    onVoltar: () -> Unit,
    onConcluido: () -> Unit
) {
    val context = LocalContext.current
    val repositorio = remember { SeniorLinkRepository() }
    var f by remember(idoso.id) { mutableStateOf(idoso) }
    var salvando by remember { mutableStateOf(false) }
    fun avisar(texto: String) = Toast.makeText(context, texto, Toast.LENGTH_LONG).show()

    Tela(titulo, subtitulo, onVoltar = onVoltar) {
        Secao("Dados pessoais")
        if (editarNome) Campo("Nome *", f.nome, { f = f.copy(nome = it.take(120)) }, maiusculas = KeyboardCapitalization.Words)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Campo("Idade *", f.idade, { t -> f = f.copy(idade = t.filter { it.isDigit() }.take(3)) }, Modifier.weight(0.8f), teclado = KeyboardType.Number)
            Campo("Sangue *", f.tipoSanguineo, { f = f.copy(tipoSanguineo = it.uppercase().take(8)) }, Modifier.weight(1f), exemplo = "Ex.: O+", maiusculas = KeyboardCapitalization.Characters)
        }
        Campo("Telefone *", f.telefone, { f = f.copy(telefone = it.take(20)) }, exemplo = "(11) 90000-0000", teclado = KeyboardType.Phone)
        Campo("Endereço *", f.endereco, { f = f.copy(endereco = it) }, exemplo = "Rua, número, bairro e cidade", umaLinha = false)
        Secao("Saúde")
        Campo("Condições médicas", f.condicoesMedicas, { f = f.copy(condicoesMedicas = it) }, exemplo = "Ex.: pressão alta, diabetes", umaLinha = false)
        Campo("Remédios de uso contínuo", f.medicamentos, { f = f.copy(medicamentos = it) }, exemplo = "Ex.: Losartana 50mg (manhã)", umaLinha = false)
        Campo("Alergias", f.alergias, { f = f.copy(alergias = it) }, exemplo = "Ex.: dipirona ou nenhuma", umaLinha = false, acaoTeclado = ImeAction.Default)
        Botao("Salvar ficha", {
            if (listOf(f.nome, f.idade, f.tipoSanguineo, f.telefone, f.endereco).any { it.isBlank() }) {
                avisar("Preencha os itens com *. Se não souber o sangue, escreva \"não sei\".")
            } else {
                salvando = true
                repositorio.atualizarFichaCompletaIdoso(
                    idosoId = f.id, idade = f.idade, tipoSanguineo = f.tipoSanguineo, condicoesMedicas = f.condicoesMedicas,
                    alergias = f.alergias, medicamentos = f.medicamentos, endereco = f.endereco, telefone = f.telefone,
                    nome = if (editarNome) f.nome else null,
                    onSuccess = {
                        salvando = false
                        avisar("Ficha salva.")
                        onConcluido()
                    },
                    onError = {
                        salvando = false
                        avisar("Não foi possível salvar: $it")
                    }
                )
            }
        }, altura = 64.dp, carregando = salvando)
    }
}

@Composable
fun PerfilIdosoScreen(onVoltar: () -> Unit) {
    val context = LocalContext.current
    val idosoId = remember { Sessao.idosoId(context) }
    val repositorio = remember { SeniorLinkRepository() }
    val idoso by remember(idosoId) { repositorio.observarIdoso(idosoId) }.collectAsState(initial = null)
    var editando by remember { mutableStateOf(false) }
    val atual = idoso ?: PerfilIdosoVinculado(id = idosoId, nome = Sessao.nomeIdoso(context))

    if (editando) {
        BackHandler { editando = false }
        FormularioFicha(atual, "Editar perfil", "Itens com * são obrigatórios.", editarNome = true, onVoltar = { editando = false }) { editando = false }
    } else {
        LaunchedEffect(idoso?.nome) { idoso?.nome?.takeIf { it.isNotBlank() }?.let { Sessao.selecionarIdoso(context, idosoId, it) } }
        PerfilConteudo(atual, onVoltar) { editando = true }
    }
}

@Composable
internal fun PerfilConteudo(idoso: PerfilIdosoVinculado, onVoltar: () -> Unit, onEditar: () -> Unit) {
    Tela("Meu perfil", onVoltar = onVoltar) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(idoso.nome, tamanho = 76.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Texto(idoso.nome, tamanho = 24.sp, cor = Cores.atual.titulo, negrito = true)
                val detalhe = listOfNotNull(idoso.idade.takeIf { it.isNotBlank() }?.let { "$it anos" }, idoso.tipoSanguineo.takeIf { it.isNotBlank() }?.let { "sangue $it" })
                if (detalhe.isNotEmpty()) Texto(detalhe.joinToString(", "), cor = Cores.atual.textoSuave)
            }
        }
        Spacer(Modifier.height(18.dp))
        Secao("Dados pessoais", "Editar", onEditar)
        FichaResumida(listOf("Telefone" to idoso.telefone, "Endereço" to idoso.endereco))
        Secao("Saúde", "Editar", onEditar)
        FichaResumida(listOf("Condições" to idoso.condicoesMedicas, "Remédios de uso contínuo" to idoso.medicamentos, "Alergias" to idoso.alergias))
    }
}
