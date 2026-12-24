package com.seniorlink.app.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seniorlink.app.R
import com.seniorlink.app.alarm.HorarioLembrete
import com.seniorlink.app.alarm.LembreteScheduler
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.Repeticao
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.ui.viewmodel.LembretesViewModel
import java.util.Calendar
import java.util.Locale

/**
 * Lembretes de um idoso. Sem [idosoId], a tela é do próprio idoso neste aparelho e os
 * alarmes são agendados aqui; com ele, é a agenda vista pelo responsável ou cuidador.
 */
@Composable
fun LembretesScreen(
    titulo: String,
    quemMarca: String,
    onVoltar: (() -> Unit)? = null,
    idosoId: String = "",
    mostrarSemana: Boolean = false,
    rodape: @Composable () -> Unit
) {
    val context = LocalContext.current
    val aparelhoDoIdoso = idosoId.isBlank()
    val idAlvo = remember(idosoId) { idosoId.ifBlank { Sessao.idosoId(context) } }
    val viewModel: LembretesViewModel = viewModel(key = "lembretes_$idAlvo") { LembretesViewModel(idAlvo) }
    val lembretes by viewModel.lembretes.collectAsState()
    val salvando by viewModel.salvando.collectAsState()
    MostrarMensagens(viewModel.mensagens)

    val pedirNotificacao = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (aparelhoDoIdoso && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pedirNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(lembretes) {
        lembretes?.takeIf { aparelhoDoIdoso }?.let { LembreteScheduler.sincronizar(context, idAlvo, it) }
    }

    var emEdicao by remember { mutableStateOf<Lembrete?>(null) }
    var historico by remember { mutableStateOf(false) }
    val podeEditar = !aparelhoDoIdoso || controlesDoAparelho().editarLembretes
    val aberto = emEdicao
    if (historico) {
        BackHandler { historico = false }
        HistoricoScreen(idAlvo) { historico = false }
    } else if (aberto != null) {
        BackHandler { emEdicao = null }
        FormularioLembrete(
            inicial = aberto,
            salvando = salvando,
            onCancelar = { emEdicao = null },
            onSalvar = { viewModel.salvar(it) { emEdicao = null } },
            onExcluir = {
                viewModel.excluir(aberto) {
                    if (aparelhoDoIdoso) LembreteScheduler.cancelarLembrete(context, aberto.id)
                    emEdicao = null
                }
            }
        )
    } else {
        ListaDeLembretes(
            titulo = titulo,
            lembretes = lembretes,
            agora = System.currentTimeMillis(),
            mostrarSemana = mostrarSemana,
            onVoltar = onVoltar,
            onNovo = { emEdicao = Lembrete(horario = "08:00") },
            onEditar = { emEdicao = it },
            onMarcar = { viewModel.marcar(it, quemMarca) },
            rodape = rodape,
            podeEditar = podeEditar,
            onHistorico = if (mostrarSemana) { { historico = true } } else null
        )
    }
}

internal fun detalheDoLembrete(lembrete: Lembrete): String = when {
    !lembrete.concluido -> Repeticao.descrever(lembrete)
    lembrete.concluidoPor.isNotBlank() && lembrete.concluidoHora.isNotBlank() -> "Feito por ${lembrete.concluidoPor} às ${lembrete.concluidoHora}"
    lembrete.concluidoHora.isNotBlank() -> "Feito às ${lembrete.concluidoHora}"
    else -> "Feito"
}

@Composable
internal fun ListaDeLembretes(
    titulo: String,
    lembretes: List<Lembrete>?,
    agora: Long,
    mostrarSemana: Boolean,
    onVoltar: (() -> Unit)?,
    onNovo: () -> Unit,
    onEditar: (Lembrete) -> Unit,
    onMarcar: (Lembrete) -> Unit,
    rodape: @Composable () -> Unit,
    podeEditar: Boolean = true,
    onHistorico: (() -> Unit)? = null
) {
    // Na agenda dá para ver outro dia da semana; só o de hoje pode ser marcado.
    var deslocamento by remember { mutableIntStateOf(0) }
    val diaVisto = remember(agora, deslocamento) {
        Calendar.getInstance().apply { timeInMillis = agora; add(Calendar.DAY_OF_YEAR, deslocamento) }.timeInMillis
    }
    Tela(titulo, onVoltar = onVoltar, rodape = rodape) {
        if (lembretes == null) {
            Texto("Carregando…", cor = Cores.atual.textoSuave)
            return@Tela
        }
        if (lembretes.isEmpty()) {
            if (podeEditar) SemLembretes(onNovo) else Texto("Nada marcado. Quem acompanha você cria os lembretes.", tamanho = 20.sp)
            return@Tela
        }
        if (mostrarSemana) FaixaDaSemana(agora, deslocamento) { deslocamento = it }

        val doDia = lembretes.filter { Repeticao.valeNoDia(it, diaVisto) }
        val outros = if (mostrarSemana) emptyList() else lembretes - doDia.toSet()
        if (deslocamento == 0) {
            Progresso(doDia.count { it.concluido }, doDia.size)
        }
        if (doDia.isEmpty()) {
            Texto("Nada marcado para este dia.", Modifier.padding(bottom = 16.dp), cor = Cores.atual.textoSuave)
        }
        doDia.forEach { l ->
            val visto = if (deslocamento == 0) l else l.copy(concluido = false)
            CartaoLembrete(visto, detalheDoLembrete(visto), podeMarcar = deslocamento == 0, { onMarcar(l) }, if (podeEditar) { { onEditar(l) } } else null)
        }
        if (outros.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Secao("Outros dias")
            outros.forEach { CartaoLembrete(it, Repeticao.descrever(it), podeMarcar = false, {}, if (podeEditar) { { onEditar(it) } } else null) }
        }
        Spacer(Modifier.height(4.dp))
        if (podeEditar) Botao("Novo lembrete", onNovo, tipo = if (mostrarSemana) TipoBotao.Principal else TipoBotao.Secundario, icone = R.drawable.il_plus, altura = 64.dp)
        if (onHistorico != null) {
            Spacer(Modifier.height(12.dp))
            Botao("Ver histórico", onHistorico, tipo = TipoBotao.Secundario, icone = R.drawable.il_history)
        }
    }
}

@Composable
private fun ColumnScope.SemLembretes(onNovo: () -> Unit) {
    val c = Cores.atual
    Spacer(Modifier.height(40.dp))
    Box(Modifier.size(140.dp).clip(CircleShape).background(c.menta).align(Alignment.CenterHorizontally), contentAlignment = Alignment.Center) {
        Icone(R.drawable.il_calendar_clock, tamanho = 68.dp, cor = c.acao)
    }
    Spacer(Modifier.height(26.dp))
    Titulo("Nenhum lembrete ainda", Modifier.fillMaxWidth(), 26.sp, alinhar = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    Texto("Crie um aviso e o celular do idoso toca na hora, mesmo com a tela bloqueada.", Modifier.fillMaxWidth(), 20.sp, alinhar = TextAlign.Center)
    Spacer(Modifier.height(26.dp))
    Botao("Criar lembrete", onNovo, icone = R.drawable.il_plus, altura = 68.dp)
}

@Composable
private fun FaixaDaSemana(agora: Long, escolhido: Int, onEscolher: (Int) -> Unit) {
    val c = Cores.atual
    val nomes = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")
    Row(Modifier.fillMaxWidth().padding(bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(7) { i ->
            val dia = Calendar.getInstance().apply { timeInMillis = agora; add(Calendar.DAY_OF_YEAR, i) }
            val ativo = i == escolhido
            val forma = RoundedCornerShape(16.dp)
            Column(
                Modifier.weight(1f).heightIn(min = 72.dp).clip(forma).background(if (ativo) c.selecao else c.superficie)
                    .border(1.5.dp, if (ativo) c.selecao else c.linha, forma)
                    .selectable(selected = ativo, role = Role.Tab, onClick = { onEscolher(i) }).padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
            ) {
                Texto(if (i == 0) "Hoje" else nomes[dia.get(Calendar.DAY_OF_WEEK) - 1], tamanho = tamanhoLimitado(14f), cor = if (ativo) c.sobreSelecao else c.textoSuave, maxLinhas = 1)
                Texto(dia.get(Calendar.DAY_OF_MONTH).toString(), tamanho = tamanhoLimitado(20f), cor = if (ativo) c.sobreSelecao else c.titulo, negrito = true, maxLinhas = 1)
            }
        }
    }
}

private val rotulosRepeticao = listOf(
    Repeticao.UMA_VEZ to "Uma vez",
    Repeticao.TODO_DIA to "Todo dia",
    Repeticao.ALGUNS_DIAS to "Alguns dias"
)

@Composable
internal fun FormularioLembrete(
    inicial: Lembrete,
    salvando: Boolean,
    onCancelar: () -> Unit,
    onSalvar: (Lembrete) -> Unit,
    onExcluir: () -> Unit
) {
    val novo = inicial.id.isBlank()
    var rascunho by remember(inicial.id) {
        mutableStateOf(inicial.copy(categoria = if (inicial.categoria in listOf("Remédio", "Consulta")) inicial.categoria else "Rotina"))
    }
    var confirmarExclusao by remember { mutableStateOf(false) }

    Tela(if (novo) "Novo lembrete" else "Editar lembrete", voltar = "Cancelar", onVoltar = onCancelar) {
        Texto("Tipo", tamanho = 17.sp, cor = Cores.atual.titulo, negrito = true)
        Spacer(Modifier.height(6.dp))
        Opcoes(listOf("Remédio", "Consulta", "Rotina"), rascunho.categoria, { rascunho = rascunho.copy(categoria = it) })

        Campo(
            "O que lembrar?", rascunho.titulo, { rascunho = rascunho.copy(titulo = it.take(80)) },
            exemplo = "Ex.: tomar Losartana 50mg", acaoTeclado = ImeAction.Done
        )

        Texto("Horário", tamanho = 17.sp, cor = Cores.atual.titulo, negrito = true)
        Spacer(Modifier.height(6.dp))
        SeletorDeHorario(rascunho.horario) { rascunho = rascunho.copy(horario = it) }

        Texto("Repetir", tamanho = 17.sp, cor = Cores.atual.titulo, negrito = true)
        Spacer(Modifier.height(6.dp))
        Opcoes(
            rotulosRepeticao.map { it.second },
            rotulosRepeticao.firstOrNull { it.first == rascunho.repeticao }?.second ?: "Todo dia",
            { r -> rascunho = rascunho.copy(repeticao = rotulosRepeticao.first { it.second == r }.first) }
        )
        if (rascunho.repeticao == Repeticao.ALGUNS_DIAS) {
            DiasDaSemana(Repeticao.lerDias(rascunho.dias)) { rascunho = rascunho.copy(dias = Repeticao.gravarDias(it)) }
        }

        LinhaChave("Falar em voz alta", "Lê o lembrete quando tocar", R.drawable.il_volume_2, rascunho.falar) { rascunho = rascunho.copy(falar = it) }
        Spacer(Modifier.height(10.dp))
        Botao("Salvar lembrete", { onSalvar(comDataAcertada(rascunho, inicial)) }, altura = 64.dp, carregando = salvando)
        if (!novo) {
            Spacer(Modifier.height(12.dp))
            Botao("Excluir lembrete", { confirmarExclusao = true }, tipo = TipoBotao.Remover, icone = R.drawable.il_trash_2)
        }
    }

    if (confirmarExclusao) {
        Painel("Excluir este lembrete?", { confirmarExclusao = false }) {
            Texto("\"${inicial.titulo}\" não vai mais tocar.", tamanho = 20.sp)
            Spacer(Modifier.height(20.dp))
            Botao("Excluir", {
                confirmarExclusao = false
                onExcluir()
            }, tipo = TipoBotao.Ajuda)
            Spacer(Modifier.height(12.dp))
            Botao("Cancelar", { confirmarExclusao = false }, tipo = TipoBotao.Secundario)
        }
    }
}

/**
 * "Uma vez" toca na próxima vez que o relógio marcar o horário: hoje ou amanhã. Ao editar
 * só o texto de um lembrete futuro, a data original é mantida.
 */
internal fun comDataAcertada(rascunho: Lembrete, inicial: Lembrete, agora: Long = System.currentTimeMillis()): Lembrete {
    if (rascunho.repeticao != Repeticao.UMA_VEZ) return rascunho.copy(data = "")
    val aindaVaiTocar = inicial.repeticao == Repeticao.UMA_VEZ && rascunho.horario == inicial.horario &&
        HorarioLembrete.proximoDisparo(inicial, agora) != null
    if (aindaVaiTocar) return rascunho
    val proximo = HorarioLembrete.proximoDisparo(rascunho.horario, agora) ?: agora
    return rascunho.copy(data = Repeticao.formatarDia(proximo))
}

@Composable
private fun SeletorDeHorario(horario: String, onHorario: (String) -> Unit) {
    val c = Cores.atual
    val context = LocalContext.current
    val (hora, minuto) = HorarioLembrete.interpretar(horario) ?: (8 to 0)
    fun somar(minutos: Int) {
        val total = (hora * 60 + minuto + minutos + 1440) % 1440
        onHorario(String.format(Locale.US, "%02d:%02d", total / 60, total % 60))
    }
    val forma = RoundedCornerShape(20.dp)
    Row(
        Modifier.padding(bottom = 18.dp).fillMaxWidth().heightIn(min = 96.dp).clip(forma).background(c.superficie)
            .border(1.5.dp, c.bordaCampo, forma).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BotaoHorario(R.drawable.il_minus, "15 minutos antes") { somar(-15) }
        Box(
            Modifier.weight(1f).heightIn(min = 60.dp).clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClickLabel = "Escolher no relógio") {
                    TimePickerDialog(context, { _, h, m -> onHorario(String.format(Locale.US, "%02d:%02d", h, m)) }, hora, minuto, true).show()
                },
            contentAlignment = Alignment.Center
        ) { Texto(horario, tamanho = 42.sp, cor = c.titulo, negrito = true, maxLinhas = 1) }
        BotaoHorario(R.drawable.il_plus, "15 minutos depois") { somar(15) }
    }
}

@Composable
private fun BotaoHorario(icone: Int, descricao: String, onClick: () -> Unit) {
    Box(
        Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)).background(Cores.atual.menta).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icone(icone, tamanho = 28.dp, cor = Cores.atual.acao, descricao = descricao) }
}

@Composable
private fun DiasDaSemana(dias: Set<Int>, onDias: (Set<Int>) -> Unit) {
    val c = Cores.atual
    val letras = listOf("D", "S", "T", "Q", "Q", "S", "S")
    val nomes = listOf("Domingo", "Segunda-feira", "Terça-feira", "Quarta-feira", "Quinta-feira", "Sexta-feira", "Sábado")
    Row(Modifier.fillMaxWidth().padding(bottom = 20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        letras.forEachIndexed { i, letra ->
            val dia = i + 1
            val ativo = dia in dias
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(if (ativo) c.selecao else c.superficie)
                    .border(1.5.dp, if (ativo) c.selecao else c.bordaCampo, CircleShape)
                    .toggleable(value = ativo, role = Role.Checkbox) { onDias(if (ativo) dias - dia else dias + dia) }
                    .semantics { contentDescription = nomes[i] },
                contentAlignment = Alignment.Center
            ) { Texto(letra, cor = if (ativo) c.sobreSelecao else c.titulo, negrito = true, maxLinhas = 1) }
        }
    }
}
