package com.seniorlink.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.seniorlink.app.R
import com.seniorlink.app.alarm.HorarioLembrete
import com.seniorlink.app.alarm.LembreteScheduler
import com.seniorlink.app.data.EstadoEmergencia
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.Repeticao
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.location.LocationRepository
import com.seniorlink.app.services.CompanhiaService
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.ui.viewmodel.LembretesViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

internal fun temPermissaoDeLocalizacao(context: android.content.Context): Boolean =
    listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

@Composable
fun HomeScreen(onNavigate: (String) -> Unit, onAcessoRemovido: () -> Unit = {}) {
    val context = LocalContext.current
    val idosoId = remember { Sessao.idosoId(context) }
    val repositorio = remember { SeniorLinkRepository() }
    val localizacao = remember(idosoId) { LocationRepository(context, idosoId) }
    val viewModel: LembretesViewModel = viewModel(key = "lembretes_$idosoId") { LembretesViewModel(idosoId) }
    MostrarMensagens(viewModel.mensagens)

    val idoso by remember(idosoId) { repositorio.observarIdoso(idosoId) }.collectAsState(initial = null)
    val nome = idoso?.nome?.ifBlank { null } ?: Sessao.nomeIdoso(context)
    val lembretes by viewModel.lembretes.collectAsState()
    val ranking by remember { repositorio.observarRanking() }.collectAsState(initial = emptyList())
    val uid = remember { FirebaseAuth.getInstance().currentUser?.uid }

    // Mantém os alarmes do aparelho em dia sempre que a lista do banco mudar.
    LaunchedEffect(lembretes) {
        lembretes?.let { LembreteScheduler.sincronizar(context, idosoId, it) }
    }

    var temGps by remember { mutableStateOf(temPermissaoDeLocalizacao(context)) }
    val pedirGps = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        temGps = temPermissaoDeLocalizacao(context)
    }
    LaunchedEffect(Unit) {
        if (!temGps) pedirGps.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    // Ao voltar das configurações do sistema, confere de novo a permissão.
    val dono = LocalLifecycleOwner.current
    DisposableEffect(dono) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) temGps = temPermissaoDeLocalizacao(context)
        }
        dono.lifecycle.addObserver(observador)
        onDispose { dono.lifecycle.removeObserver(observador) }
    }
    DisposableEffect(temGps, idosoId) {
        if (temGps && idosoId.isNotBlank()) localizacao.iniciarAtualizacao { }
        onDispose { localizacao.pararAtualizacao() }
    }

    // Com o app fechado, quem cuida de lembretes e localização é o serviço.
    LaunchedEffect(temGps) { CompanhiaService.iniciar(context) }

    // Um pedido de ajuda aberto volta para a tela dele, mesmo depois de fechar o app.
    val emergencia by remember(idosoId) { repositorio.observarEmergencia(idosoId) }.collectAsState(initial = EstadoEmergencia())
    LaunchedEffect(emergencia.ativo) { if (emergencia.ativo) onNavigate("emergencia") }

    InicioIdosoConteudo(
        nome = nome,
        lembretes = lembretes.orEmpty(),
        mostrarJogos = idoso?.controles?.jogos != false,
        estrelas = ranking.firstOrNull { it.uid == uid }?.pontos ?: 0,
        localizacaoLigada = temGps,
        agora = System.currentTimeMillis(),
        onNavigate = onNavigate,
        onFeito = { viewModel.marcar(it, nome.substringBefore(" ")) },
        onLigarLocalizacao = {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            )
        }
    )

    // Se o responsável remover este celular, avisa e volta para a entrada.
    val temAcesso by remember(idosoId) { repositorio.observarAcesso(idosoId) }.collectAsState(initial = true)
    if (!temAcesso) {
        val sair = {
            LembreteScheduler.cancelarTodos(context)
            onAcessoRemovido()
        }
        Painel("Celular desconectado", sair) {
            Texto("O acesso deste celular foi removido. Peça um novo código a quem acompanha você.", tamanho = 21.sp)
            Spacer(Modifier.height(22.dp))
            Botao("Digitar novo código", sair, icone = R.drawable.il_key_round, altura = 72.dp)
        }
    }
}

/** Lembrete em destaque: o mais antigo ainda não feito hoje. */
internal fun lembreteEmDestaque(lembretes: List<Lembrete>, agora: Long): Lembrete? =
    lembretes.filter { Repeticao.valeNoDia(it, agora) && !it.concluido }.minByOrNull { it.horario }

internal fun quandoAcontece(lembrete: Lembrete, agora: Long): String {
    val (hora, minuto) = HorarioLembrete.interpretar(lembrete.horario) ?: return "Hoje"
    val calendario = Calendar.getInstance().apply { timeInMillis = agora }
    val diferenca = hora * 60 + minuto - (calendario.get(Calendar.HOUR_OF_DAY) * 60 + calendario.get(Calendar.MINUTE))
    return when {
        diferenca in -15..5 -> "Agora, às ${lembrete.horario}"
        diferenca < 0 -> "Era às ${lembrete.horario}"
        else -> "A seguir, às ${lembrete.horario}"
    }
}

@Composable
internal fun InicioIdosoConteudo(
    nome: String,
    lembretes: List<Lembrete>,
    estrelas: Int,
    localizacaoLigada: Boolean,
    agora: Long,
    onNavigate: (String) -> Unit,
    onFeito: (Lembrete) -> Unit,
    onLigarLocalizacao: () -> Unit,
    mostrarJogos: Boolean = true
) {
    val c = Cores.atual
    val hora = Calendar.getInstance().apply { timeInMillis = agora }.get(Calendar.HOUR_OF_DAY)
    val saudacao = when (hora) {
        in 5..11 -> "Bom dia"
        in 12..17 -> "Boa tarde"
        else -> "Boa noite"
    }
    val primeiroNome = nome.trim().substringBefore(" ")
    val data = SimpleDateFormat("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR")).format(agora).replaceFirstChar { it.uppercase() }
    val deHoje = lembretes.filter { Repeticao.valeNoDia(it, agora) }

    Tela(rodape = { BarraAjuda { onNavigate("emergencia") } }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Titulo(if (primeiroNome.isBlank()) saudacao else "$saudacao, $primeiroNome", tamanho = 31.sp)
                Texto(data, cor = c.textoSuave)
            }
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(c.superficie).border(1.5.dp, c.linha, CircleShape)
                    .clickable(role = Role.Button) { onNavigate("configuracoes") },
                contentAlignment = Alignment.Center
            ) { Icone(R.drawable.il_settings, tamanho = 28.dp, descricao = "Ajustes") }
        }
        Spacer(Modifier.height(18.dp))

        CartaoDestaque(lembreteEmDestaque(lembretes, agora), deHoje.isNotEmpty(), agora, onFeito) { onNavigate("lembretes") }
        Spacer(Modifier.height(16.dp))

        Linha(
            "Falar", "Diga o que você precisa", R.drawable.il_mic, onClick = { onNavigate("falar") }, fundoIcone = c.menta
        )
        val atalhos = listOfNotNull(
            AtalhoInicio("Lembretes", if (deHoje.isEmpty()) "Nenhum hoje" else "${deHoje.count { it.concluido }} de ${deHoje.size} feitos", R.drawable.il_calendar_clock, "lembretes"),
            AtalhoInicio("Ligar", "Família e médicos", R.drawable.il_phone, "contatos"),
            AtalhoInicio("Aprender", "Usar o celular", R.drawable.il_graduation_cap, "aprender"),
            AtalhoInicio("Jogos", if (estrelas > 0) "$estrelas estrelas" else "Exercite a mente", R.drawable.il_gamepad_2, "jogos").takeIf { mostrarJogos }
        )
        if (letraApertada()) {
            atalhos.forEach { Linha(it.titulo, it.apoio, it.icone, onClick = { onNavigate(it.destino) }, fundoIcone = c.menta) }
        } else {
            atalhos.chunked(2).forEach { dupla ->
                Row(Modifier.padding(bottom = 12.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    dupla.forEach { Atalho(it.titulo, it.apoio, it.icone, Modifier.weight(1f)) { onNavigate(it.destino) } }
                }
            }
        }
        if (localizacaoLigada) {
            Linha("Onde estou", "Ver no mapa", R.drawable.il_map_pin, onClick = { onNavigate("localizacao") }, fundoIcone = c.menta)
        } else {
            Linha(
                "Localização desligada", "Toque para ligar", R.drawable.il_triangle_alert, onClick = onLigarLocalizacao,
                fundo = c.ambarSuave, cor = c.ambar, fundoIcone = c.superficie
            )
        }
    }
}

private class AtalhoInicio(val titulo: String, val apoio: String, @DrawableRes val icone: Int, val destino: String)

@Composable
private fun CartaoDestaque(lembrete: Lembrete?, temHoje: Boolean, agora: Long, onFeito: (Lembrete) -> Unit, onAbrir: () -> Unit) {
    val c = Cores.atual
    val forma = RoundedCornerShape(26.dp)
    Column(
        Modifier.fillMaxWidth().clip(forma).background(c.destaque)
            .then(if (c.altoContraste) Modifier.border(1.5.dp, c.linha, forma) else Modifier)
            .clickable(role = Role.Button, onClickLabel = "Abrir lembretes", onClick = onAbrir)
            .padding(22.dp)
    ) {
        if (lembrete == null) {
            Texto(if (temHoje) "Tudo feito por hoje" else "Nada marcado para hoje", tamanho = 26.sp, cor = if (c.altoContraste) c.titulo else c.sobreDestaque, negrito = true)
            Texto("Toque para ver ou criar lembretes.", cor = c.sobreDestaque)
            return@Column
        }
        Texto(quandoAcontece(lembrete, agora), tamanho = 19.sp, cor = if (c.altoContraste) c.sobreDestaque else Color(0xFFBFE5DF), negrito = true)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val cor = if (c.altoContraste) c.titulo else c.sobreDestaque
            Icone(iconeDaCategoria(lembrete.categoria), tamanho = 34.dp, cor = cor)
            Spacer(Modifier.width(12.dp))
            Texto(lembrete.titulo, tamanho = 28.sp, cor = cor, negrito = true, maxLinhas = 2)
        }
        Spacer(Modifier.height(18.dp))
        val fundo = if (c.altoContraste) c.acao else Color.White
        val frente = if (c.altoContraste) c.sobreAcao else c.acao
        Row(
            Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(RoundedCornerShape(18.dp)).background(fundo)
                .clickable(role = Role.Button) { onFeito(lembrete) }.padding(12.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
        ) {
            Icone(R.drawable.il_check, tamanho = 30.dp, cor = frente)
            Spacer(Modifier.width(10.dp))
            Texto(if (lembrete.categoria == "Remédio") "Já tomei" else "Já fiz", tamanho = 24.sp, cor = frente, negrito = true)
        }
    }
}

@Composable
internal fun Atalho(titulo: String, apoio: String, @DrawableRes icone: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = Cores.atual
    val forma = RoundedCornerShape(22.dp)
    val toque = remember { MutableInteractionSource() }
    Column(
        modifier.fillMaxHeight().heightIn(min = 136.dp).afundaAoTocar(toque).clip(forma).background(c.superficie).border(1.5.dp, c.linha, forma)
            .clickable(toque, LocalIndication.current, role = Role.Button, onClick = onClick).padding(16.dp)
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(c.menta), contentAlignment = Alignment.Center) {
            Icone(icone, tamanho = 28.dp, cor = c.acao)
        }
        Spacer(Modifier.height(8.dp))
        Texto(titulo, tamanho = 22.sp, cor = c.titulo, negrito = true)
        Texto(apoio, tamanho = 17.sp, cor = c.textoSuave)
    }
}
