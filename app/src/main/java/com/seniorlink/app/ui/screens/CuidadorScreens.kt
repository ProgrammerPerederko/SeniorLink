package com.seniorlink.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seniorlink.app.R
import com.seniorlink.app.data.CodigoAcesso
import com.seniorlink.app.data.Contato
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.Papel
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.Posicao
import com.seniorlink.app.data.Repeticao
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.location.enderecoDe
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.ui.viewmodel.CuidadorViewModel
import com.seniorlink.app.ui.viewmodel.EmergenciaViewModel
import com.seniorlink.app.ui.viewmodel.LembretesViewModel
import com.seniorlink.app.util.descreverTempoDecorrido

internal val abasCuidador = listOf(
    Aba("Início", R.drawable.il_house),
    Aba("Agenda", R.drawable.il_calendar_clock),
    Aba("Mapa", R.drawable.il_map_pin),
    Aba("Contatos", R.drawable.il_phone),
    Aba("Guia", R.drawable.il_graduation_cap)
)

@Composable
fun CuidadorScreen(onAjustes: () -> Unit) {
    val context = LocalContext.current
    val viewModel: CuidadorViewModel = viewModel()
    val repositorio = remember { SeniorLinkRepository() }
    MonitorarEmergencias()
    MostrarMensagens(viewModel.mensagens)

    val idosos by viewModel.idosos.collectAsState()
    val idosoEstado by viewModel.idosoAtual.collectAsState()
    val vinculando by viewModel.vinculando.collectAsState()
    var aba by rememberSaveable { mutableIntStateOf(0) }
    var tela by rememberSaveable { mutableStateOf("abas") }
    var trocando by remember { mutableStateOf(false) }
    val idoso = idosoEstado
    val rodape: @Composable () -> Unit = { BarraAbas(abasCuidador, aba) { aba = it } }

    BackHandler(enabled = tela != "abas" || aba != 0) {
        if (tela != "abas") tela = "abas" else aba = 0
    }

    when {
        idosos == null -> Tela { Texto("Carregando…", cor = Cores.atual.textoSuave) }

        idoso == null || tela == "vincular" -> VincularIdosoConteudo(
            nomeConta = viewModel.nomeDaConta, vinculando = vinculando,
            onVoltar = if (idoso != null) { { tela = "abas" } } else null,
            onAjustes = onAjustes,
            onVincular = { codigo -> viewModel.vincular(codigo) { tela = "abas" } }
        )

        tela == "documentos" -> DocumentosScreen(idoso.id, idoso.nome.substringBefore(" "), viewModel.nomeDaConta) { tela = "abas" }

        tela == "esquecimentos" -> EsquecimentosScreen(idoso, viewModel.nomeDaConta) { tela = "abas" }

        tela == "emergencia" -> {
            val emergencia: EmergenciaViewModel = viewModel(key = "emergencia_${idoso.id}") { EmergenciaViewModel(idoso.id) }
            MostrarMensagens(emergencia.mensagens)
            val estado by emergencia.estado.collectAsState()
            val contatos by remember(idoso.id) { repositorio.observarContatos(idoso.id) }.collectAsState(initial = emptyList())
            val posicao by remember(idoso.id) { repositorio.observarPosicao(idoso.id) }.collectAsState(initial = null)
            EmergenciaCuidadorConteudo(
                idoso, estado, contatos,
                onVoltar = { tela = "abas" },
                onAvisar = { emergencia.pedirAjuda(idoso.nome, posicao?.latitude, posicao?.longitude) },
                onAtender = { repositorio.atenderEmergencia(idoso.id) },
                onEncerrar = emergencia::encerrar,
                onLigar = { ligarPara(context, it) }
            )
        }

        aba == 1 -> LembretesScreen("Cuidados de ${idoso.nome.substringBefore(" ")}", quemMarca = viewModel.nomeDaConta, idosoId = idoso.id, mostrarSemana = true, rodape = rodape)

        aba == 2 -> MapaDoIdosoScreen(idoso.id, idoso.nome, idoso.telefone, rodape)

        aba == 3 -> ContatosScreen(
            "Contatos de ${idoso.nome.substringBefore(" ")}", idosoId = idoso.id,
            fixo = idoso.telefone.takeIf { it.isNotBlank() }?.let { Contato(nome = idoso.nome, parentesco = "Celular do idoso", telefone = it) },
            rodape = rodape
        )

        aba == 4 -> GuiaScreen("Guia do cuidador", Papel.CUIDADOR, rodape = rodape)

        else -> {
            val agenda: LembretesViewModel = viewModel(key = "lembretes_${idoso.id}") { LembretesViewModel(idoso.id) }
            val lembretes by agenda.lembretes.collectAsState()
            val posicao by remember(idoso.id) { repositorio.observarPosicao(idoso.id) }.collectAsState(initial = null)
            InicioCuidadorConteudo(
                nomeConta = viewModel.nomeDaConta, idoso = idoso, posicao = posicao,
                endereco = enderecoDe(posicao?.latitude, posicao?.longitude),
                lembretes = lembretes.orEmpty(), agora = relogio(),
                onAjustes = onAjustes, onTrocar = { trocando = true }, onAgenda = { aba = 1 },
                onMarcar = { agenda.marcar(it, viewModel.nomeDaConta) },
                onEmergencia = { tela = "emergencia" }, onEsquecimentos = { tela = "esquecimentos" }, onDocumentos = { tela = "documentos" }, rodape = rodape
            )
        }
    }

    if (trocando) {
        Painel("Quem você acompanha", { trocando = false }) {
            idosos.orEmpty().forEach {
                Linha(it.nome, avatar = it.nome, onClick = {
                    viewModel.selecionar(it)
                    trocando = false
                })
            }
            Botao("Acompanhar outra pessoa", {
                trocando = false
                tela = "vincular"
            }, tipo = TipoBotao.Secundario, icone = R.drawable.il_plus)
        }
    }
}

@Composable
internal fun VincularIdosoConteudo(nomeConta: String, vinculando: Boolean, onVoltar: (() -> Unit)?, onAjustes: () -> Unit, onVincular: (String) -> Unit) {
    var codigo by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    Tela(if (onVoltar != null) "Acompanhar outra pessoa" else null, onVoltar = onVoltar) {
        if (onVoltar == null) Saudacao(nomeConta, onAjustes)
        Texto("Digite o código que o responsável enviou.", cor = Cores.atual.textoSuave)
        Image(painterResource(R.drawable.icon_cuidador), null, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 14.dp).height(130.dp), contentScale = ContentScale.Fit)
        Campo(
            "Código do cuidador", CodigoAcesso.formatar(codigo), { codigo = CodigoAcesso.normalizar(it).take(CodigoAcesso.TAMANHO) },
            exemplo = "Ex.: ABCD-2345", teclado = KeyboardType.Ascii, maiusculas = KeyboardCapitalization.Characters, acaoTeclado = ImeAction.Done
        )
        Botao("Vincular", {
            if (CodigoAcesso.valido(codigo)) onVincular(codigo)
            else android.widget.Toast.makeText(context, "O código tem ${CodigoAcesso.TAMANHO} letras e números.", android.widget.Toast.LENGTH_LONG).show()
        }, icone = R.drawable.il_link, carregando = vinculando)
        Spacer(Modifier.height(16.dp))
        Aviso("O responsável gera esse código em Acessos, na opção \"Código para um cuidador\".", R.drawable.il_key_round)
    }
}

@Composable
internal fun InicioCuidadorConteudo(
    nomeConta: String,
    idoso: PerfilIdosoVinculado,
    posicao: Posicao?,
    endereco: String?,
    lembretes: List<Lembrete>,
    agora: Long,
    onAjustes: () -> Unit,
    onTrocar: () -> Unit,
    onAgenda: () -> Unit,
    onMarcar: (Lembrete) -> Unit,
    onEmergencia: () -> Unit,
    onEsquecimentos: () -> Unit,
    onDocumentos: () -> Unit,
    rodape: @Composable () -> Unit
) {
    val deHoje = lembretes.filter { Repeticao.valeNoDia(it, agora) }
    Tela(rodape = rodape) {
        Saudacao(nomeConta, onAjustes)
        val onde = posicao?.let { "${endereco ?: "Localização recebida"}, ${descreverTempoDecorrido(it.timestamp, agora)}" }
        Linha(
            idoso.nome, listOfNotNull(idoso.idade.takeIf { it.isNotBlank() }?.let { "$it anos" }, onde).joinToString("\n").ifBlank { null },
            avatar = idoso.nome, onClick = onTrocar, fim = { Texto("Trocar", tamanho = 17.sp, cor = Cores.atual.acao, negrito = true) }
        )
        Spacer(Modifier.height(4.dp))
        Botao("Emergência", onEmergencia, tipo = TipoBotao.Ajuda, icone = R.drawable.il_siren, altura = 64.dp)
        Spacer(Modifier.height(18.dp))
        Secao("Cuidados de hoje", "Ver agenda", onAgenda)
        if (deHoje.isEmpty()) {
            Texto("Nada marcado para hoje.", Modifier.padding(bottom = 16.dp), cor = Cores.atual.textoSuave)
        } else {
            Progresso(deHoje.count { it.concluido }, deHoje.size)
            deHoje.filter { !it.concluido }.take(3).forEach { CartaoLembrete(it, detalheDoLembrete(it), true, { onMarcar(it) }, onAgenda) }
        }
        Linha("Esquecimentos", "Ver ou anotar algo que passou", R.drawable.il_clock, onClick = onEsquecimentos)
        Linha("Documentos e exames", "Receitas, laudos e resultados", R.drawable.il_file_text, onClick = onDocumentos)
        val atencao = listOfNotNull(
            idoso.alergias.takeIf { it.isNotBlank() }?.let { "Alergias: $it." },
            idoso.condicoesMedicas.takeIf { it.isNotBlank() }?.let { "Condições: $it." }
        )
        if (atencao.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Aviso(atencao.joinToString(" "), R.drawable.il_heart_pulse, atencao = true)
        }
    }
}
