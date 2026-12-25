package com.seniorlink.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seniorlink.app.R
import com.seniorlink.app.data.Contato
import com.seniorlink.app.data.EstadoEmergencia
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.Membro
import com.seniorlink.app.data.Papel
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.Posicao
import com.seniorlink.app.data.Repeticao
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.descreverRaio
import com.seniorlink.app.data.semSinalRecente
import com.seniorlink.app.data.tituloDoAlerta
import com.seniorlink.app.location.enderecoDe
import com.seniorlink.app.location.estaPertoDeCasa
import com.seniorlink.app.services.iniciarMonitoramentoDeEmergencias
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.ui.viewmodel.PainelResponsavelViewModel
import com.seniorlink.app.util.descreverTempoDecorrido

internal val abasResponsavel = listOf(
    Aba("Início", R.drawable.il_house),
    Aba("Agenda", R.drawable.il_calendar_clock),
    Aba("Mapa", R.drawable.il_map_pin),
    Aba("Contatos", R.drawable.il_phone),
    Aba("Acessos", R.drawable.il_shield_check)
)

/** Pede a notificação e liga o aviso de emergência com o app fechado. */
@Composable
internal fun MonitorarEmergencias() {
    val context = LocalContext.current
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        iniciarMonitoramentoDeEmergencias(context)
    }
}

@Composable
fun PainelResponsavelScreen(onAjustes: () -> Unit) {
    val context: Context = LocalContext.current
    val viewModel: PainelResponsavelViewModel = viewModel()
    val repositorio = remember { SeniorLinkRepository() }
    MonitorarEmergencias()
    MostrarMensagens(viewModel.mensagens)

    val idosos by viewModel.idosos.collectAsState()
    val carregou by viewModel.carregou.collectAsState()
    val idosoEstado by viewModel.idosoAtual.collectAsState()
    val emergencias by viewModel.emergencias.collectAsState()
    val emEmergencia by viewModel.idosoEmEmergencia.collectAsState()
    val membros by viewModel.membros.collectAsState()
    val codigo by viewModel.codigoGerado.collectAsState()
    val gerando by viewModel.processando.collectAsState()

    var aba by rememberSaveable { mutableIntStateOf(0) }
    var tela by rememberSaveable { mutableStateOf("abas") }
    val idoso = idosoEstado
    val rodape: @Composable () -> Unit = { BarraAbas(abasResponsavel, aba) { aba = it } }

    BackHandler(enabled = tela != "abas" || aba != 0) {
        if (tela != "abas") tela = "abas" else aba = 0
    }

    when {
        tela == "adicionar" || tela == "codigo" -> AdicionarIdosoScreen(
            comCodigo = tela == "codigo",
            onVoltar = { tela = "abas" },
            onIdosoCriado = {
                viewModel.adicionado(it)
                tela = "ficha"
            },
            onIdosoVinculado = {
                viewModel.adicionado(it)
                tela = "abas"
            }
        )

        tela == "ficha" && idoso != null -> FichaDoIdosoScreen(idoso) { tela = "abas" }

        tela == "esquecimentos" && idoso != null -> EsquecimentosScreen(idoso, viewModel.nomeDaConta) { tela = "abas" }

        tela == "area" && idoso != null -> AreaSeguraScreen(idoso) { tela = "abas" }

        tela == "documentos" && idoso != null -> DocumentosScreen(idoso.id, idoso.nome.substringBefore(" "), viewModel.nomeDaConta) { tela = "abas" }

        tela == "controles" && idoso != null -> ControlesScreen(idoso) { tela = "abas" }

        tela == "guia" -> GuiaScreen("Guia do responsável", Papel.RESPONSAVEL, onVoltar = { tela = "abas" })

        idoso == null && (!carregou || idosos.isNotEmpty()) -> Tela { Texto("Carregando…", cor = Cores.atual.textoSuave) }

        idoso == null -> InicioSemIdoso(viewModel.nomeDaConta, onAjustes, { tela = "adicionar" }, { tela = "codigo" })

        aba == 1 -> LembretesScreen(
            "Agenda de ${idoso.nome.substringBefore(" ")}", quemMarca = viewModel.nomeDaConta, idosoId = idoso.id, mostrarSemana = true, rodape = rodape
        )

        aba == 2 -> MapaDoIdosoScreen(idoso.id, idoso.nome, idoso.telefone, rodape) {
            Linha(
                "Avisar se sair da área", idoso.area?.let { "Ligado, até ${descreverRaio(it.raioMetros)}" } ?: "Desligado",
                R.drawable.il_bell, onClick = { tela = "area" }
            )
        }

        aba == 3 -> ContatosScreen(
            "Contatos de ${idoso.nome.substringBefore(" ")}", idosoId = idoso.id,
            fixo = idoso.telefone.takeIf { it.isNotBlank() }?.let { Contato(nome = idoso.nome, parentesco = "Celular do idoso", telefone = it) },
            rodape = rodape
        )

        aba == 4 -> AcessosConteudo(
            idoso, membros, gerando,
            onGerar = { viewModel.gerarCodigo(idoso, it) },
            onRemover = { viewModel.removerMembro(idoso.id, it) },
            rodape = rodape,
            onApagar = { viewModel.apagar(idoso) { aba = 0 } }
        )

        else -> {
            val posicao by remember(idoso.id) { repositorio.observarPosicao(idoso.id) }.collectAsState(initial = null)
            val lembretes by remember(idoso.id) { repositorio.observarLembretesPorIdoso(idoso.id) }.collectAsState(initial = emptyList())
            val alerta = emEmergencia?.let { emergencias[it.id] }
            InicioResponsavelConteudo(
                nomeConta = viewModel.nomeDaConta,
                idosos = idosos,
                idoso = idoso,
                posicao = posicao,
                endereco = enderecoDe(posicao?.latitude, posicao?.longitude),
                pertoDeCasa = estaPertoDeCasa(idoso.endereco, posicao?.latitude, posicao?.longitude),
                lembretes = lembretes,
                emEmergencia = emEmergencia,
                alerta = alerta,
                enderecoAlerta = enderecoDe(alerta?.latitude, alerta?.longitude),
                agora = relogio(),
                acoes = AcoesInicio(
                    ajustes = onAjustes,
                    selecionar = { viewModel.selecionar(it) },
                    adicionar = { tela = "adicionar" },
                    mapa = { aba = 2 },
                    agenda = { aba = 1 },
                    ficha = { tela = "ficha" },
                    guia = { tela = "guia" },
                    documentos = { tela = "documentos" },
                    controles = { tela = "controles" },
                    esquecimentos = { tela = "esquecimentos" },
                    ligar = { ligarPara(context, it) },
                    atender = { repositorio.atenderEmergencia(it) },
                    rota = { alerta?.let { a -> if (a.latitude != null && a.longitude != null) abrirRota(context, a.latitude, a.longitude) } },
                    encerrar = { viewModel.encerrarEmergencia(it) }
                ),
                rodape = rodape
            )
        }
    }

    codigo?.let {
        val primeiroNome = it.nomeIdoso.substringBefore(" ")
        PainelCodigo(
            titulo = if (it.papel == Papel.IDOSO) "Código para o celular de $primeiroNome" else "Código para um cuidador",
            instrucao = if (it.papel == Papel.IDOSO) "No celular de $primeiroNome, abra o SeniorLink, toque em \"Sou idoso\" e digite:"
            else "O cuidador cria uma conta no SeniorLink como \"Cuidador\" e digita este código:",
            codigo = it.codigo,
            onFechar = viewModel::fecharCodigo
        )
    }
}

internal class AcoesInicio(
    val ajustes: () -> Unit = {},
    val selecionar: (String) -> Unit = {},
    val adicionar: () -> Unit = {},
    val mapa: () -> Unit = {},
    val agenda: () -> Unit = {},
    val ficha: () -> Unit = {},
    val guia: () -> Unit = {},
    val esquecimentos: () -> Unit = {},
    val documentos: () -> Unit = {},
    val controles: () -> Unit = {},
    val ligar: (String) -> Unit = {},
    val atender: (String) -> Unit = {},
    val rota: () -> Unit = {},
    val encerrar: (String) -> Unit = {}
)

@Composable
internal fun Saudacao(nome: String, onAjustes: () -> Unit) {
    val c = Cores.atual
    Row(Modifier.padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Titulo(if (nome.isBlank()) "Olá" else "Olá, $nome", Modifier.weight(1f), 28.sp)
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(c.superficie).border(1.5.dp, c.linha, CircleShape).clickable(role = Role.Button, onClick = onAjustes),
            contentAlignment = Alignment.Center
        ) { Icone(R.drawable.il_settings, descricao = "Ajustes") }
    }
}

@Composable
internal fun InicioSemIdoso(nomeConta: String, onAjustes: () -> Unit, onAdicionar: () -> Unit, onCodigo: () -> Unit) {
    Tela {
        Saudacao(nomeConta, onAjustes)
        Spacer(Modifier.height(24.dp))
        Image(painterResource(R.drawable.icon_responsavel), null, Modifier.size(190.dp).align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(20.dp))
        Titulo("Quem você vai acompanhar?", Modifier.fillMaxWidth(), 28.sp, alinhar = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Texto("Cadastre a pessoa ou use o código que ela passou para você.", Modifier.fillMaxWidth(), 19.sp, alinhar = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Botao("Adicionar idoso", onAdicionar, icone = R.drawable.il_plus)
        Spacer(Modifier.height(12.dp))
        Botao("Tenho um código", onCodigo, tipo = TipoBotao.Secundario, icone = R.drawable.il_key_round)
    }
}

@Composable
internal fun InicioResponsavelConteudo(
    nomeConta: String,
    idosos: List<PerfilIdosoVinculado>,
    idoso: PerfilIdosoVinculado,
    posicao: Posicao?,
    endereco: String?,
    pertoDeCasa: Boolean,
    lembretes: List<Lembrete>,
    emEmergencia: PerfilIdosoVinculado?,
    alerta: EstadoEmergencia?,
    enderecoAlerta: String?,
    agora: Long,
    acoes: AcoesInicio,
    rodape: @Composable () -> Unit
) {
    val c = Cores.atual
    Tela(rodape = rodape) {
        Saudacao(nomeConta, acoes.ajustes)

        if (emEmergencia != null && alerta != null) {
            CartaoEmergencia(emEmergencia, alerta, enderecoAlerta, agora, acoes)
            Spacer(Modifier.height(16.dp))
        }

        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            idosos.forEach { pessoa ->
                val ativo = pessoa.id == idoso.id
                Row(
                    Modifier.heightIn(min = 52.dp).clip(CircleShape).background(if (ativo) c.selecao else c.superficie)
                        .border(1.5.dp, if (ativo) c.selecao else c.bordaCampo, CircleShape)
                        .selectable(selected = ativo, role = Role.Tab, onClick = { acoes.selecionar(pessoa.id) }).padding(start = 6.dp, end = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(pessoa.nome, tamanho = 40.dp)
                    Spacer(Modifier.width(8.dp))
                    Texto(pessoa.nome.substringBefore(" "), cor = if (ativo) c.sobreSelecao else c.titulo, negrito = true, maxLinhas = 1)
                }
            }
            Row(
                Modifier.heightIn(min = 52.dp).clip(CircleShape).background(c.superficie).border(1.5.dp, c.bordaCampo, CircleShape)
                    .clickable(role = Role.Button, onClick = acoes.adicionar).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icone(R.drawable.il_plus, tamanho = 20.dp, cor = c.acao)
                Spacer(Modifier.width(6.dp))
                Texto("Adicionar", tamanho = 17.sp, cor = c.acao, negrito = true, maxLinhas = 1)
            }
        }

        if (!idoso.cadastroCompleto) {
            Linha(
                "Complete a ficha de saúde", "Remédios, alergias e endereço ajudam em uma emergência.", R.drawable.il_triangle_alert,
                onClick = acoes.ficha, fundo = c.ambarSuave, cor = c.ambar, fundoIcone = c.superficie
            )
        }

        CartaoLocalizacao(posicao, endereco, pertoDeCasa, agora, acoes.mapa)
        Spacer(Modifier.height(12.dp))

        val deHoje = lembretes.filter { Repeticao.valeNoDia(it, agora) }
        val feitos = deHoje.count { it.concluido }
        Cartao(Modifier.clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button, onClickLabel = "Abrir agenda", onClick = acoes.agenda)) {
            Row {
                Texto("Lembretes de hoje", Modifier.weight(1f), 20.sp, c.titulo, negrito = true)
                if (deHoje.isNotEmpty()) Texto("$feitos de ${deHoje.size}", cor = c.acao, negrito = true)
            }
            Spacer(Modifier.height(10.dp))
            BarraProgresso(if (deHoje.isEmpty()) 0f else feitos.toFloat() / deHoje.size, 12.dp)
            Spacer(Modifier.height(12.dp))
            val proximo = lembreteEmDestaque(lembretes, agora)
            Texto(
                when {
                    deHoje.isEmpty() -> "Nada marcado para hoje."
                    proximo == null -> "Tudo feito por hoje."
                    quandoAcontece(proximo, agora).startsWith("Era") -> "Ainda não feito: ${proximo.titulo}, às ${proximo.horario}"
                    else -> "Próximo: ${proximo.titulo}, às ${proximo.horario}"
                }
            )
        }
        Spacer(Modifier.height(12.dp))
        Linha("Ficha de saúde", "Remédios, alergias e endereço", R.drawable.il_heart_pulse, onClick = acoes.ficha)
        Linha("Documentos e exames", "Receitas, laudos e resultados", R.drawable.il_file_text, onClick = acoes.documentos)
        Linha("Esquecimentos", "O que ficou sem confirmação", R.drawable.il_clock, onClick = acoes.esquecimentos)
        Linha("O que ${idoso.nome.substringBefore(" ")} pode usar", "Jogos, contatos e lembretes", R.drawable.il_lock, onClick = acoes.controles)
        Linha("Guia do responsável", "Como acompanhar com segurança", R.drawable.il_graduation_cap, onClick = acoes.guia)
    }
}

@Composable
internal fun CartaoLocalizacao(posicao: Posicao?, endereco: String?, pertoDeCasa: Boolean, agora: Long, onAbrir: () -> Unit) {
    val c = Cores.atual
    val forma = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().clip(forma).background(c.superficie).border(1.5.dp, c.linha, forma)) {
        if (posicao != null) {
            // A camada de cima recebe o toque: o mapa pequeno só abre o mapa completo.
            Box(Modifier.fillMaxWidth().height(150.dp)) {
                Mapa(posicao.latitude, posicao.longitude, "", false, Modifier.matchParentSize())
                Box(Modifier.matchParentSize().clickable(onClickLabel = "Abrir mapa", role = Role.Button, onClick = onAbrir))
            }
        }
        Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onAbrir).padding(18.dp)) {
            if (posicao == null) {
                Texto("Sem localização", tamanho = 22.sp, cor = c.titulo, negrito = true)
                Texto("O celular do idoso ainda não enviou a posição.", tamanho = 17.sp, cor = c.textoSuave)
            } else {
                val velha = semSinalRecente(posicao.timestamp, agora)
                val titulo = when {
                    velha -> "Sem sinal recente"
                    pertoDeCasa -> "Perto de casa"
                    else -> endereco ?: "Ver no mapa"
                }
                Texto(titulo, tamanho = 22.sp, cor = if (velha) c.ambar else c.titulo, negrito = true)
                Texto(
                    listOfNotNull(endereco?.takeIf { it != titulo }, descreverTempoDecorrido(posicao.timestamp, agora)).joinToString(", ").replaceFirstChar { it.uppercase() },
                    tamanho = 17.sp, cor = c.textoSuave
                )
            }
        }
    }
}

@Composable
private fun CartaoEmergencia(idoso: PerfilIdosoVinculado, alerta: EstadoEmergencia, endereco: String?, agora: Long, acoes: AcoesInicio) {
    val primeiroNome = idoso.nome.substringBefore(" ")
    var confirmar by remember { mutableStateOf(false) }
    if (confirmar) ConfirmarEncerramento("Encerrar o alerta?", "Encerre só se $primeiroNome já estiver em segurança.", "Encerrar alerta", { confirmar = false }) { acoes.encerrar(idoso.id) }
    Cartao(fundo = Color(0xFFB83232), borda = null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icone(R.drawable.il_siren, tamanho = 34.dp, cor = Color.White)
            Spacer(Modifier.width(12.dp))
            Titulo(tituloDoAlerta(primeiroNome, alerta.motivo), tamanho = 25.sp, cor = Color.White)
        }
        Spacer(Modifier.height(6.dp))
        val local = endereco ?: if (alerta.latitude == null) "ainda sem localização" else "veja o ponto no mapa"
        Texto("${descreverTempoDecorrido(alerta.timestamp, agora).replaceFirstChar { it.uppercase() }}, $local.", cor = Color.White)
        if (alerta.atendentes.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Texto("Atendendo: ${juntarNomes(alerta.atendentes.values.toList())}", cor = Color.White, negrito = true)
        }
        Spacer(Modifier.height(16.dp))
        Botao("Ligar para $primeiroNome", { acoes.ligar(idoso.telefone) }, tipo = TipoBotao.SobreAlerta, icone = R.drawable.il_phone)
        Spacer(Modifier.height(10.dp))
        Botao("Estou atendendo", { acoes.atender(idoso.id) }, tipo = TipoBotao.ContornoClaro, altura = 56.dp, tamanho = 18.sp)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Botao("Como chegar", acoes.rota, Modifier.weight(1f), TipoBotao.ContornoClaro, altura = 56.dp, tamanho = 18.sp, habilitado = alerta.latitude != null)
            Botao("Encerrar", { confirmar = true }, Modifier.weight(1f), TipoBotao.ContornoClaro, altura = 56.dp, tamanho = 18.sp)
        }
    }
}

internal fun rotuloPapel(papel: String): String = when (papel) {
    Papel.RESPONSAVEL -> "Responsável"
    Papel.CUIDADOR -> "Cuidador"
    Papel.IDOSO -> "Celular do idoso"
    else -> "Acesso"
}

/** Exige o primeiro nome digitado, sem se importar com maiúsculas ou espaços. */
internal fun nomeConfere(digitado: String, nome: String): Boolean =
    digitado.isNotBlank() && digitado.trim().equals(nome.trim().substringBefore(" "), ignoreCase = true)

@Composable
internal fun AcessosConteudo(
    idoso: PerfilIdosoVinculado,
    membros: List<Membro>,
    gerando: Boolean,
    onGerar: (String) -> Unit,
    onRemover: (Membro) -> Unit,
    rodape: @Composable () -> Unit,
    onApagar: () -> Unit = {}
) {
    val primeiroNome = idoso.nome.substringBefore(" ")
    var remover by remember { mutableStateOf<Membro?>(null) }
    var apagar by remember(idoso.id) { mutableStateOf(false) }
    fun nomeDe(m: Membro) = if (m.papel == Papel.IDOSO) "Celular de $primeiroNome" else m.nome.ifBlank { rotuloPapel(m.papel) }

    Tela("Quem acompanha $primeiroNome", rodape = rodape) {
        membros.forEach { m ->
            Linha(
                nomeDe(m) + if (m.ehVoce) " (você)" else "",
                if (m.papel == Papel.IDOSO) "Conectado" else rotuloPapel(m.papel),
                icone = if (m.papel == Papel.IDOSO) R.drawable.il_smartphone else null,
                avatar = if (m.papel == Papel.IDOSO) null else m.nome.ifBlank { rotuloPapel(m.papel) },
                fim = if (m.ehVoce) null else {
                    {
                        Box(
                            Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { remover = m }.padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Texto("Remover", tamanho = 17.sp, cor = Cores.atual.alertaTexto, negrito = true) }
                    }
                }
            )
        }
        Spacer(Modifier.height(12.dp))
        Secao("Dar acesso a mais alguém")
        Texto("Cada código vale uma vez, por 48 horas.", cor = Cores.atual.textoSuave)
        Spacer(Modifier.height(14.dp))
        Botao("Código para o celular", { onGerar(Papel.IDOSO) }, icone = R.drawable.il_smartphone, carregando = gerando)
        Spacer(Modifier.height(12.dp))
        Botao("Código para um cuidador", { onGerar(Papel.CUIDADOR) }, tipo = TipoBotao.Secundario, icone = R.drawable.il_key_round, habilitado = !gerando)
        Spacer(Modifier.height(28.dp))
        Secao("Cadastro feito errado?")
        Texto("Apagar remove $primeiroNome para todos que acompanham.", cor = Cores.atual.textoSuave)
        Spacer(Modifier.height(14.dp))
        Botao("Apagar cadastro", { apagar = true }, tipo = TipoBotao.Remover, icone = R.drawable.il_trash_2, habilitado = !gerando)
    }

    if (apagar) {
        var digitado by remember { mutableStateOf("") }
        val confere = nomeConfere(digitado, idoso.nome)
        Painel("Apagar ${idoso.nome}?", { apagar = false }) {
            Texto("Somem para sempre a ficha, os lembretes, o histórico, os contatos, os documentos e a localização. Ninguém consegue recuperar.", tamanho = 19.sp)
            Spacer(Modifier.height(12.dp))
            if (membros.any { it.papel == Papel.IDOSO }) Aviso("O celular de $primeiroNome será desconectado e deixa de avisar os remédios.", R.drawable.il_triangle_alert, atencao = true)
            Campo("Para confirmar, digite $primeiroNome", digitado, { digitado = it }, maiusculas = KeyboardCapitalization.Words, acaoTeclado = ImeAction.Done)
            Botao("Apagar para sempre", {
                apagar = false
                onApagar()
            }, tipo = TipoBotao.Ajuda, habilitado = confere)
            Spacer(Modifier.height(12.dp))
            Botao("Cancelar", { apagar = false }, tipo = TipoBotao.Secundario)
        }
    }

    remover?.let { m ->
        Painel("Remover este acesso?", { remover = null }) {
            Texto("${nomeDe(m)} deixa de ver os dados, a localização e os alertas de $primeiroNome. Para voltar, vai precisar de um novo código.", tamanho = 19.sp)
            Spacer(Modifier.height(20.dp))
            Botao("Remover acesso", {
                remover = null
                onRemover(m)
            }, tipo = TipoBotao.Ajuda)
            Spacer(Modifier.height(12.dp))
            Botao("Cancelar", { remover = null }, tipo = TipoBotao.Secundario)
        }
    }
}
