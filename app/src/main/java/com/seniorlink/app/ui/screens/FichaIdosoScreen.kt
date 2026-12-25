package com.seniorlink.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.data.EscolhaDaFicha
import com.seniorlink.app.data.ListaDaFicha
import com.seniorlink.app.data.OpcoesDaFicha
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import kotlinx.coroutines.delay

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

/** O rascunho sobrevive a girar a tela ou atender uma ligação no meio do preenchimento. */
private val salvarFicha = listSaver<PerfilIdosoVinculado, String>(
    save = { listOf(it.id, it.nome, it.idade, it.tipoSanguineo, it.telefone, it.endereco) },
    restore = { PerfilIdosoVinculado(id = it[0], nome = it[1], idade = it[2], tipoSanguineo = it[3], telefone = it[4], endereco = it[5]) }
)
private val salvarEscolha = listSaver<EscolhaDaFicha, String>(
    save = { listOf(it.outros) + it.marcadas },
    restore = { EscolhaDaFicha(it.drop(1), it.first()) }
)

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
    var f by rememberSaveable(idoso.id, stateSaver = salvarFicha) { mutableStateOf(idoso.copy(tipoSanguineo = OpcoesDaFicha.sangueDe(idoso.tipoSanguineo))) }
    var condicoes by rememberSaveable(idoso.id, stateSaver = salvarEscolha) { mutableStateOf(OpcoesDaFicha.condicoes.ler(idoso.condicoesMedicas)) }
    var remedios by rememberSaveable(idoso.id, stateSaver = salvarEscolha) { mutableStateOf(OpcoesDaFicha.remedios.ler(idoso.medicamentos)) }
    var alergias by rememberSaveable(idoso.id, stateSaver = salvarEscolha) { mutableStateOf(OpcoesDaFicha.alergias.ler(idoso.alergias)) }
    var salvando by remember { mutableStateOf(false) }
    var escolherIdade by remember { mutableStateOf(false) }
    fun avisar(texto: String) = Toast.makeText(context, texto, Toast.LENGTH_LONG).show()

    fun salvar() {
        val falta = listOf("nome" to f.nome, "idade" to f.idade, "tipo de sangue" to f.tipoSanguineo, "telefone" to f.telefone, "endereço" to f.endereco)
            .firstOrNull { it.second.isBlank() }
        if (falta != null) {
            avisar("Falta preencher: ${falta.first}.")
            return
        }
        salvando = true
        SeniorLinkRepository().atualizarFichaCompletaIdoso(
            idosoId = f.id, idade = f.idade, tipoSanguineo = f.tipoSanguineo, condicoesMedicas = condicoes.texto,
            alergias = alergias.texto, medicamentos = remedios.texto, endereco = f.endereco, telefone = f.telefone,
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

    LaunchedEffect(salvando) {
        if (salvando) {
            delay(15_000)
            salvando = false
            avisar("A internet está lenta e a ficha ainda não foi salva. Tente de novo.")
        }
    }

    // O botão fica fixo embaixo: a ficha é longa e ele sumia no fim da rolagem.
    val salvarFixo: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().background(Cores.atual.superficie)) {
            HorizontalDivider(color = Cores.atual.linha, thickness = 1.5.dp)
            Botao("Salvar ficha", ::salvar, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), altura = 64.dp, carregando = salvando)
        }
    }
    Tela(titulo, subtitulo, onVoltar = onVoltar, rodape = salvarFixo) {
        Secao("Dados pessoais")
        if (editarNome) Campo("Nome *", f.nome, { f = f.copy(nome = it.take(120)) }, maiusculas = KeyboardCapitalization.Words)
        CampoEscolha("Idade *", if (f.idade.isBlank()) "" else "${f.idade} anos", "Toque para escolher") { escolherIdade = true }
        Texto("Tipo de sangue *", tamanho = 17.sp, cor = Cores.atual.titulo, negrito = true)
        Spacer(Modifier.height(6.dp))
        Opcoes(OpcoesDaFicha.sangue, f.tipoSanguineo, { f = f.copy(tipoSanguineo = it) })
        Campo("Telefone *", f.telefone, { f = f.copy(telefone = it.take(20)) }, exemplo = "(11) 90000-0000", teclado = KeyboardType.Phone)
        Campo("Endereço *", f.endereco, { f = f.copy(endereco = it) }, exemplo = "Rua, número, bairro e cidade", umaLinha = false)
        Secao("Saúde")
        GrupoDaFicha("Condições de saúde", OpcoesDaFicha.condicoes, condicoes, "Outra condição") { condicoes = it }
        GrupoDaFicha("Remédios de uso contínuo", OpcoesDaFicha.remedios, remedios, "Outros remédios e doses", "Ex.: Losartana 50mg de manhã") { remedios = it }
        GrupoDaFicha("Alergias", OpcoesDaFicha.alergias, alergias, "Outra alergia") { alergias = it }
    }

    if (escolherIdade) {
        Painel("Quantos anos?", { escolherIdade = false }) {
            OpcoesDaFicha.idades.forEach { (dezena, idades) ->
                Texto("$dezena a ${idades.last()}", tamanho = 17.sp, cor = Cores.atual.textoSuave, negrito = true)
                Spacer(Modifier.height(6.dp))
                Opcoes(idades.map { "$it" }, f.idade, {
                    f = f.copy(idade = it)
                    escolherIdade = false
                })
            }
        }
    }
}

/** Opções para tocar e, se faltar alguma, um campo para escrever. */
@Composable
internal fun GrupoDaFicha(
    titulo: String,
    lista: ListaDaFicha,
    escolha: EscolhaDaFicha,
    rotuloOutros: String,
    exemplo: String = "Escreva só se não estiver acima",
    onMudar: (EscolhaDaFicha) -> Unit
) {
    Texto(titulo, tamanho = 19.sp, cor = Cores.atual.titulo, negrito = true)
    Texto("Pode marcar mais de uma.", tamanho = 17.sp, cor = Cores.atual.textoSuave)
    Spacer(Modifier.height(8.dp))
    OpcoesMultiplas(lista.todas, escolha.marcadas) { onMudar(lista.alternar(escolha, it)) }
    Campo(rotuloOutros, escolha.outros, { onMudar(lista.escrever(escolha, it.take(400))) }, exemplo = exemplo, umaLinha = false, acaoTeclado = ImeAction.Default)
}

/** Ficha vista pelo responsável: fica pronta para consultar e só muda ao tocar em Editar. */
@Composable
internal fun FichaDoIdosoScreen(idoso: PerfilIdosoVinculado, onVoltar: () -> Unit) {
    val nome = idoso.nome.substringBefore(" ")
    var editando by rememberSaveable(idoso.id) { mutableStateOf(!idoso.cadastroCompleto) }
    if (editando) {
        val completa = idoso.cadastroCompleto
        BackHandler { if (completa) editando = false else onVoltar() }
        FormularioFicha(
            idoso, "Ficha de $nome", if (completa) "Itens com * são obrigatórios." else "Etapa 2 de 2. Itens com * são obrigatórios.",
            editarNome = false, onVoltar = { if (completa) editando = false else onVoltar() }, onConcluido = { editando = false }
        )
    } else PerfilConteudo(idoso, onVoltar, titulo = "Ficha de $nome") { editando = true }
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
        // Editar antes de a ficha chegar abriria um formulário vazio, que apagaria os dados ao salvar.
        var demorou by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(8_000)
            demorou = true
        }
        PerfilConteudo(atual, onVoltar, carregando = idoso == null, demorou = demorou) { editando = true }
    }
}

@Composable
internal fun PerfilConteudo(
    idoso: PerfilIdosoVinculado,
    onVoltar: () -> Unit,
    titulo: String = "Meu perfil",
    carregando: Boolean = false,
    demorou: Boolean = false,
    onEditar: () -> Unit
) {
    val editarFixo: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().background(Cores.atual.superficie)) {
            HorizontalDivider(color = Cores.atual.linha, thickness = 1.5.dp)
            Botao("Editar ficha", onEditar, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), TipoBotao.Secundario, R.drawable.il_pencil, habilitado = !carregando)
        }
    }
    Tela(titulo, onVoltar = onVoltar, rodape = editarFixo) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(idoso.nome, tamanho = 76.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Texto(idoso.nome, tamanho = 24.sp, cor = Cores.atual.titulo, negrito = true)
                if (idoso.idade.isNotBlank()) Texto("${idoso.idade} anos", cor = Cores.atual.textoSuave)
            }
        }
        Spacer(Modifier.height(18.dp))
        if (carregando) {
            if (demorou) Aviso("A ficha está demorando para abrir. Confira a internet do celular; ela aparece assim que a conexão voltar.", R.drawable.il_wifi, atencao = true)
            else Texto("Abrindo a ficha…", cor = Cores.atual.textoSuave)
            return@Tela
        }
        Secao("Saúde")
        FichaResumida(
            listOf(
                "Tipo de sangue" to idoso.tipoSanguineo, "Alergias" to idoso.alergias,
                "Remédios de uso contínuo" to idoso.medicamentos, "Condições de saúde" to idoso.condicoesMedicas
            )
        )
        Secao("Dados pessoais")
        FichaResumida(listOf("Telefone" to idoso.telefone, "Endereço" to idoso.endereco))
    }
}
