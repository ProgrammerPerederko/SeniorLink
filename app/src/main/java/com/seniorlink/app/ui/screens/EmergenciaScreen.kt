package com.seniorlink.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seniorlink.app.R
import com.seniorlink.app.data.Contato
import com.seniorlink.app.data.EstadoEmergencia
import com.seniorlink.app.data.Membro
import com.seniorlink.app.data.Papel
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.location.LocationRepository
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.ui.viewmodel.EmergenciaViewModel
import com.seniorlink.app.util.Sirene

private const val SAMU = "192"

/** Pedido de ajuda feito pelo próprio idoso neste aparelho. */
@Composable
fun EmergenciaScreen(onVoltar: () -> Unit) {
    val context = LocalContext.current
    val idosoId = remember { Sessao.idosoId(context) }
    val viewModel: EmergenciaViewModel = viewModel(key = "emergencia_$idosoId") { EmergenciaViewModel(idosoId) }
    val repositorio = remember { SeniorLinkRepository() }
    MostrarMensagens(viewModel.mensagens)

    // O estado vem do banco: ao reabrir a tela, um alerta ativo continua visível.
    val estado by viewModel.estado.collectAsState()
    val enviando by viewModel.enviando.collectAsState()
    val membros by viewModel.membros.collectAsState()
    val contatos by remember(idosoId) { repositorio.observarContatos(idosoId) }.collectAsState(initial = emptyList())
    val localizacao = remember(idosoId) { LocationRepository(context, idosoId) }

    // Enquanto o alerta está ativo, a posição do alerta acompanha o GPS do idoso.
    DisposableEffect(estado.ativo) {
        if (estado.ativo && temPermissaoDeLocalizacao(context)) {
            localizacao.iniciarAtualizacao { viewModel.atualizarPosicao(it.latitude, it.longitude) }
        }
        onDispose { localizacao.pararAtualizacao() }
    }

    val acompanhantes = membros.filter { it.papel != Papel.IDOSO }
    if (estado.ativo) {
        val sirene = remember { Sirene(context, volumeMaximo = true) }
        var tocando by remember { mutableStateOf(false) }
        val view = LocalView.current
        // A tela fica acesa e presa no pedido até ele terminar.
        DisposableEffect(Unit) {
            view.keepScreenOn = true
            onDispose {
                view.keepScreenOn = false
                sirene.parar()
            }
        }
        BackHandler { }
        PedidoEnviadoConteudo(
            estado, enviando, acompanhantes, contatos.firstOrNull(), tocando,
            onLigar = { ligarPara(context, it) },
            onSirene = {
                tocando = !tocando
                if (tocando) sirene.tocar() else sirene.parar()
            },
            onCancelar = viewModel::encerrar
        )
    } else {
        PedirAjudaConteudo(
            acompanhantes = acompanhantes,
            // Só esconde o botão quando a lista carregou e realmente não há ninguém:
            // sem internet a lista vem vazia e o pedido de ajuda precisa continuar à mão.
            semNinguem = membros.isNotEmpty() && acompanhantes.isEmpty(),
            contato = contatos.firstOrNull(),
            onVoltar = onVoltar,
            onLigar = { ligarPara(context, it) },
            onPedir = {
                // O pedido sai na hora; a última posição conhecida entra em seguida.
                viewModel.pedirAjuda(Sessao.nomeIdoso(context).ifBlank { "Idoso" }, null, null)
                if (temPermissaoDeLocalizacao(context)) {
                    localizacao.ultimaPosicao { if (it != null) viewModel.atualizarPosicao(it.latitude, it.longitude) }
                }
            }
        )
    }
}

private fun nomeCurto(m: Membro): String = m.nome.substringBefore("@").trim().substringBefore(" ").replaceFirstChar { it.uppercase() }

internal fun juntarNomes(nomes: List<String>): String = when (nomes.size) {
    0 -> ""
    1 -> nomes[0]
    else -> nomes.dropLast(1).joinToString(", ") + " e " + nomes.last()
}

@Composable
internal fun PedirAjudaConteudo(
    acompanhantes: List<Membro>,
    semNinguem: Boolean,
    contato: Contato?,
    onVoltar: () -> Unit,
    onLigar: (String) -> Unit,
    onPedir: () -> Unit,
    confirmarInicial: Boolean = false
) {
    val c = Cores.atual
    var confirmar by remember { mutableStateOf(confirmarInicial) }
    val nomes = juntarNomes(acompanhantes.map(::nomeCurto).filter { it.isNotBlank() }.distinct())
    val quem = when {
        nomes.isBlank() -> "Quem acompanha você vai receber"
        acompanhantes.size > 1 -> "$nomes vão receber"
        else -> "$nomes vai receber"
    }
    Tela(
        "Precisa de ajuda?",
        if (semNinguem) "Ninguém acompanha você no aplicativo ainda. Ligue para alguém." else "$quem um alerta com a sua localização.",
        onVoltar = onVoltar
    ) {
        if (!semNinguem) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(300.dp).clip(CircleShape).background(if (c.altoContraste) c.superficie else Color(0xFFF6D9D7)), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.size(248.dp).clip(CircleShape).background(c.alerta).clickable(role = Role.Button) { confirmar = true },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    Icone(R.drawable.il_siren, tamanho = 76.dp, cor = c.sobreAlerta)
                    Spacer(Modifier.height(8.dp))
                    Texto("Pedir ajuda", tamanho = 32.sp, cor = c.sobreAlerta, negrito = true, alinhar = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        Secao(if (semNinguem) "Ligue agora" else "Ou ligue agora")
        LinhaSamu(onLigar)
        contato?.let { LinhaContatoRapido(it, onLigar) }
    }

    if (confirmar) {
        Painel("Enviar pedido de ajuda?", { confirmar = false }) {
            Texto("$quem um alerta urgente com a sua localização.", tamanho = 21.sp)
            Spacer(Modifier.height(22.dp))
            Botao("Sim, pedir ajuda", {
                confirmar = false
                onPedir()
            }, tipo = TipoBotao.Ajuda, icone = R.drawable.il_siren, altura = 80.dp, tamanho = 23.sp)
            Spacer(Modifier.height(12.dp))
            Botao("Cancelar", { confirmar = false }, tipo = TipoBotao.Secundario, altura = 68.dp)
        }
    }
}

@Composable
private fun LinhaSamu(onLigar: (String) -> Unit) {
    val c = Cores.atual
    Linha(
        "SAMU 192", "Emergência médica", R.drawable.il_heart_pulse, onClick = { onLigar(SAMU) },
        cor = c.alertaTexto, fundoIcone = c.alertaSuave, fim = { Texto("Ligar", tamanho = 17.sp, cor = c.acao, negrito = true) }
    )
}

@Composable
private fun LinhaContatoRapido(contato: Contato, onLigar: (String) -> Unit) {
    Linha(
        contato.nome, contato.parentesco, avatar = contato.nome, onClick = { onLigar(contato.telefone) },
        fim = { Texto("Ligar", tamanho = 17.sp, cor = Cores.atual.acao, negrito = true) }
    )
}

@Composable
internal fun PedidoEnviadoConteudo(
    estado: EstadoEmergencia,
    enviando: Boolean,
    acompanhantes: List<Membro>,
    contato: Contato?,
    tocando: Boolean,
    onLigar: (String) -> Unit,
    onSirene: () -> Unit,
    onCancelar: () -> Unit
) {
    var confirmar by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().background(Color(0xFFB83232)).verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        Box(Modifier.size(112.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            Icone(if (enviando) R.drawable.il_clock else R.drawable.il_check, tamanho = 66.dp, cor = Color(0xFFB83232))
        }
        Spacer(Modifier.height(18.dp))
        Titulo(if (enviando) "Enviando o pedido…" else "Pedido enviado", tamanho = 34.sp, cor = Color.White, alinhar = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Texto(
            if (enviando) "Se demorar, você pode estar sem internet. Ligue para alguém agora."
            else "Fique onde está. Quem acompanha você já pode ver onde você está.",
            tamanho = 21.sp, cor = Color.White, alinhar = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        if (!enviando && acompanhantes.isNotEmpty()) {
            Cartao(borda = null) {
                acompanhantes.forEachIndexed { i, membro ->
                    if (i > 0) Spacer(Modifier.height(16.dp))
                    val atendendo = membro.uid in estado.atendentes
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(nomeCurto(membro))
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Texto(nomeCurto(membro), tamanho = 20.sp, cor = Cores.atual.titulo, negrito = true)
                            Texto(if (atendendo) "Está atendendo" else "Alerta enviado", cor = if (atendendo) Cores.atual.acao else Cores.atual.textoSuave, negrito = atendendo)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        if (contato != null) {
            Botao("Ligar para ${contato.nome.substringBefore(" ")}", { onLigar(contato.telefone) }, tipo = TipoBotao.SobreAlerta, icone = R.drawable.il_phone, altura = 76.dp)
            Spacer(Modifier.height(12.dp))
        }
        Botao("Ligar para o SAMU 192", { onLigar(SAMU) }, tipo = if (contato == null) TipoBotao.SobreAlerta else TipoBotao.ContornoClaro, icone = R.drawable.il_heart_pulse, altura = 68.dp)
        Spacer(Modifier.height(12.dp))
        Botao(if (tocando) "Parar o alarme" else "Tocar alarme alto", onSirene, tipo = TipoBotao.ContornoClaro, icone = R.drawable.il_volume_2, altura = 64.dp)
        Spacer(Modifier.height(12.dp))
        Botao("Já estou bem, cancelar", { confirmar = true }, tipo = TipoBotao.ContornoClaro, altura = 64.dp)
    }
    if (confirmar) ConfirmarEncerramento("Você está bem?", "Quem acompanha você vai ver que o pedido terminou.", "Sim, estou bem", { confirmar = false }, onCancelar)
}

/** Encerrar um alerta por engano deixa alguém sem socorro, então sempre pede confirmação. */
@Composable
internal fun ConfirmarEncerramento(titulo: String, texto: String, acao: String, onFechar: () -> Unit, onConfirmar: () -> Unit) {
    Painel(titulo, onFechar) {
        Texto(texto, tamanho = 20.sp)
        Spacer(Modifier.height(20.dp))
        Botao(acao, {
            onFechar()
            onConfirmar()
        }, altura = 68.dp)
        Spacer(Modifier.height(12.dp))
        Botao("Continuar com o alerta", onFechar, tipo = TipoBotao.Secundario, altura = 68.dp)
    }
}

/** Emergência vista pelo cuidador: avisar o responsável, ligar e ter a ficha à mão. */
@Composable
internal fun EmergenciaCuidadorConteudo(
    idoso: PerfilIdosoVinculado,
    estado: EstadoEmergencia,
    contatos: List<Contato>,
    onVoltar: () -> Unit,
    onAvisar: () -> Unit,
    onAtender: () -> Unit,
    onEncerrar: () -> Unit,
    onLigar: (String) -> Unit
) {
    val primeiroNome = idoso.nome.substringBefore(" ")
    var confirmar by remember { mutableStateOf(false) }
    if (confirmar) ConfirmarEncerramento("Encerrar o alerta?", "Encerre só se $primeiroNome já estiver em segurança.", "Encerrar alerta", { confirmar = false }, onEncerrar)
    Tela("Emergência com $primeiroNome", "O responsável recebe o alerta na hora.", onVoltar = onVoltar) {
        if (estado.ativo) {
            Aviso("Há um pedido de ajuda ativo." + if (estado.atendentes.isEmpty()) "" else " Atendendo: ${juntarNomes(estado.atendentes.values.toList())}.", R.drawable.il_siren, atencao = true)
            Botao("Estou atendendo", onAtender, icone = R.drawable.il_check, altura = 72.dp)
            Spacer(Modifier.height(12.dp))
            Botao("Encerrar alerta", { confirmar = true }, tipo = TipoBotao.Remover)
        } else {
            Botao("Avisar o responsável", onAvisar, tipo = TipoBotao.Ajuda, icone = R.drawable.il_siren, altura = 84.dp, tamanho = 22.sp)
        }
        Spacer(Modifier.height(20.dp))
        Secao("Ligar")
        LinhaSamu(onLigar)
        contatos.take(3).forEach { LinhaContatoRapido(it, onLigar) }
        Spacer(Modifier.height(8.dp))
        Secao("Informe ao atendente")
        FichaResumida(
            listOf(
                "Idade e sangue" to listOf(idoso.idade.takeIf { it.isNotBlank() }?.let { "$it anos" }, idoso.tipoSanguineo.ifBlank { null }).filterNotNull().joinToString(", "),
                "Condições" to idoso.condicoesMedicas,
                "Remédios" to idoso.medicamentos,
                "Alergias" to idoso.alergias,
                "Endereço" to idoso.endereco
            )
        )
    }
}
