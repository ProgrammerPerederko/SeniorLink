package com.seniorlink.app.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.Repeticao
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.util.ComandoVoz
import com.seniorlink.app.util.InterpreteDeVoz
import com.seniorlink.app.util.Voz
import java.text.SimpleDateFormat
import java.util.Locale

/** Resumo do dia para ser ouvido por quem não consegue ler a tela. */
internal fun resumoDoDia(lembretes: List<Lembrete>, agora: Long): String {
    val hoje = lembretes.filter { Repeticao.valeNoDia(it, agora) }
    val faltam = hoje.filter { !it.concluido }.sortedBy { it.horario }
    return when {
        hoje.isEmpty() -> "Você não tem nada marcado para hoje."
        faltam.isEmpty() -> "Você já fez tudo o que estava marcado para hoje. Muito bem!"
        else -> (if (faltam.size == 1) "Falta uma coisa hoje. " else "Faltam ${faltam.size} coisas hoje. ") +
            faltam.take(4).joinToString(". ") { "${it.titulo}, às ${horaFalada(it.horario)}" } + "."
    }
}

/** "08:30" vira "8 e 30": a voz lê melhor assim. */
internal fun horaFalada(horario: String): String {
    val hora = horario.substringBefore(":").toIntOrNull() ?: return horario
    val minuto = horario.substringAfter(":", "0").toIntOrNull() ?: 0
    return if (minuto == 0) "$hora horas" else "$hora e $minuto"
}

@Composable
fun FalarScreen(onVoltar: () -> Unit, onAbrir: (String) -> Unit, rodape: @Composable () -> Unit) {
    val context = LocalContext.current
    val idosoId = remember { Sessao.idosoId(context) }
    val repositorio = remember { SeniorLinkRepository() }
    val contatos by remember(idosoId) { repositorio.observarContatos(idosoId) }.collectAsState(initial = emptyList())
    val lembretes by remember(idosoId) { repositorio.observarLembretesPorIdoso(idosoId) }.collectAsState(initial = emptyList())
    val voz = remember { Voz(context) }
    DisposableEffect(Unit) { onDispose { voz.encerrar() } }
    var ouvido by remember { mutableStateOf("") }
    var resposta by remember { mutableStateOf("Toque no microfone e diga o que você precisa.") }

    fun responder(texto: String) {
        resposta = texto
        voz.falar(texto)
    }
    LaunchedEffect(Unit) { voz.falar(resposta) }

    fun executar(frase: String) {
        ouvido = frase
        when (val comando = InterpreteDeVoz.interpretar(frase, contatos)) {
            // A voz pode entender errado: o pedido de ajuda ainda passa pela confirmação.
            ComandoVoz.Ajuda -> onAbrir("emergencia")
            is ComandoVoz.Ligar -> {
                responder("Ligando para ${comando.contato.nome}. Toque no botão de telefone para confirmar.")
                ligarPara(context, comando.contato.telefone)
            }
            ComandoVoz.LigarParaQuem -> {
                if (contatos.isEmpty()) responder("Você ainda não tem contatos salvos.")
                else responder("Para quem? Você pode dizer: ligar para " + juntarNomes(contatos.take(3).map { it.nome.substringBefore(" ") }) + ".")
            }
            ComandoVoz.MeuDia -> responder(resumoDoDia(lembretes, System.currentTimeMillis()))
            ComandoVoz.Horas -> {
                val agora = System.currentTimeMillis()
                val br = Locale.forLanguageTag("pt-BR")
                responder("São ${horaFalada(SimpleDateFormat("HH:mm", Locale.US).format(agora))}. Hoje é ${SimpleDateFormat("EEEE, d 'de' MMMM", br).format(agora)}.")
            }
            is ComandoVoz.Abrir -> onAbrir(comando.tela)
            ComandoVoz.NaoEntendi -> responder("Não entendi. Tente dizer: o que eu tenho hoje, ou ligar para alguém.")
        }
    }

    val escutar = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultado ->
        val frase = resultado.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (resultado.resultCode == Activity.RESULT_OK && !frase.isNullOrBlank()) executar(frase) else responder("Não ouvi nada. Toque no microfone para tentar de novo.")
    }
    FalarConteudo(ouvido, resposta, onVoltar, {
        voz.parar()
        try {
            escutar.launch(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                    .putExtra(RecognizerIntent.EXTRA_PROMPT, "Pode falar")
            )
        } catch (_: ActivityNotFoundException) {
            responder("Este celular não tem o reconhecimento de voz do Google instalado.")
        }
    }, { executar(it) }, rodape)
}

@Composable
internal fun FalarConteudo(ouvido: String, resposta: String, onVoltar: () -> Unit, onFalar: () -> Unit, onExemplo: (String) -> Unit, rodape: @Composable () -> Unit) {
    val c = Cores.atual
    Tela("Falar", onVoltar = onVoltar, rodape = rodape) {
        Column(
            Modifier.align(Alignment.CenterHorizontally).size(200.dp).clip(CircleShape).background(c.acao).clickable(role = Role.Button, onClick = onFalar),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
        ) {
            Icone(R.drawable.il_mic, tamanho = 84.dp, cor = c.sobreAcao)
            Texto("Falar", tamanho = 24.sp, cor = c.sobreAcao, negrito = true)
        }
        Spacer(Modifier.height(20.dp))
        if (ouvido.isNotBlank()) {
            Texto("Você disse: $ouvido", Modifier.fillMaxWidth(), cor = c.textoSuave, alinhar = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
        }
        Texto(resposta, Modifier.fillMaxWidth(), 22.sp, c.titulo, negrito = true, alinhar = TextAlign.Center)
        Spacer(Modifier.height(22.dp))
        Secao("Você pode dizer")
        listOf(
            Triple("O que eu tenho hoje?", R.drawable.il_calendar_clock, "Lê seus lembretes"),
            Triple("Que horas são?", R.drawable.il_clock, "Diz a hora e o dia"),
            Triple("Onde estou?", R.drawable.il_map_pin, "Abre o mapa"),
            Triple("Preciso de ajuda", R.drawable.il_siren, "Abre o pedido de ajuda")
        ).forEach { (frase, icone, apoio) -> Linha(frase, apoio, icone, onClick = { onExemplo(frase) }, fundoIcone = c.menta) }
    }
}
