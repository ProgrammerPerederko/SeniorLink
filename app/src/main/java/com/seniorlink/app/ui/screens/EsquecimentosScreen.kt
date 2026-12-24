package com.seniorlink.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.data.Esquecimento
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.Repeticao
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.launch

private val tipos = listOf("Remédio", "Refeição", "Compromisso", "Outro")

@Composable
fun EsquecimentosScreen(idoso: PerfilIdosoVinculado, quem: String, onVoltar: () -> Unit) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val repositorio = remember { SeniorLinkRepository() }
    val lista by remember(idoso.id) { repositorio.observarEsquecimentos(idoso.id) }.collectAsState(initial = null as List<Esquecimento>?)
    var anotando by remember { mutableStateOf(false) }
    fun avisar(texto: String) = Toast.makeText(context, texto, Toast.LENGTH_LONG).show()

    if (anotando) {
        BackHandler { anotando = false }
        AnotarEsquecimentoConteudo({ anotando = false }) { tipo, texto ->
            if (texto.isBlank()) avisar("Escreva o que foi esquecido.") else escopo.launch {
                runCatching { repositorio.registrarEsquecimento(idoso.id, Esquecimento(tipo = tipo, texto = texto, em = System.currentTimeMillis(), por = quem)) }
                    .onSuccess {
                        avisar("Anotado.")
                        anotando = false
                    }
                    .onFailure { avisar("Não foi possível salvar.") }
            }
        }
    } else {
        EsquecimentosConteudo(idoso.nome.substringBefore(" "), lista, relogio(), onVoltar, { anotando = true }) { item ->
            escopo.launch { runCatching { repositorio.excluirEsquecimento(idoso.id, item.id) }.onFailure { avisar("Não foi possível apagar.") } }
        }
    }
}

internal fun rotuloDoDia(instante: Long, agora: Long): String = when (Repeticao.formatarDia(instante)) {
    Repeticao.formatarDia(agora) -> "Hoje"
    Repeticao.formatarDia(agora - 86_400_000L) -> "Ontem"
    else -> SimpleDateFormat("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR")).format(instante).replaceFirstChar { it.uppercase() }
}

@Composable
internal fun EsquecimentosConteudo(
    nome: String,
    lista: List<Esquecimento>?,
    agora: Long,
    onVoltar: () -> Unit,
    onAnotar: () -> Unit,
    onApagar: (Esquecimento) -> Unit
) {
    var aberto by remember { mutableStateOf<Esquecimento?>(null) }
    val hora = remember { SimpleDateFormat("HH:mm", Locale.US) }
    Tela("Esquecimentos", "Leve para a consulta: ajuda o médico a acompanhar $nome.", onVoltar = onVoltar) {
        Botao("Anotar um esquecimento", onAnotar, icone = R.drawable.il_plus)
        Spacer(Modifier.height(20.dp))
        if (lista != null && lista.isEmpty()) {
            Texto("Nada por aqui. Lembretes que passarem 30 minutos sem confirmação aparecem sozinhos.", tamanho = 19.sp)
        }
        lista.orEmpty().groupBy { rotuloDoDia(it.em, agora) }.forEach { (dia, itens) ->
            Secao(dia)
            itens.forEach { item ->
                val origem = if (item.automatico) "Sem confirmação em 30 minutos" else "Às ${hora.format(item.em)}, por ${item.por.ifBlank { "alguém da família" }}"
                Linha(item.texto, origem, if (item.automatico) R.drawable.il_bell else R.drawable.il_pencil, onClick = { aberto = item })
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    aberto?.let { item ->
        Painel(item.tipo, { aberto = null }) {
            Texto(item.texto, tamanho = 20.sp)
            Spacer(Modifier.height(6.dp))
            if (item.automatico) Texto("Pode ter sido feito sem marcar no aplicativo.", cor = Cores.atual.textoSuave)
            Spacer(Modifier.height(20.dp))
            Botao("Apagar registro", {
                aberto = null
                onApagar(item)
            }, tipo = TipoBotao.Remover, icone = R.drawable.il_trash_2)
            Spacer(Modifier.height(12.dp))
            Botao("Fechar", { aberto = null }, tipo = TipoBotao.Secundario)
        }
    }
}

@Composable
internal fun AnotarEsquecimentoConteudo(onCancelar: () -> Unit, onSalvar: (String, String) -> Unit) {
    var tipo by remember { mutableStateOf(tipos.first()) }
    var texto by remember { mutableStateOf("") }
    Tela("Anotar esquecimento", voltar = "Cancelar", onVoltar = onCancelar) {
        Texto("Tipo", tamanho = 17.sp, cor = Cores.atual.titulo, negrito = true)
        Spacer(Modifier.height(6.dp))
        Opcoes(tipos, tipo, { tipo = it })
        Campo("O que aconteceu?", texto, { texto = it.take(200) }, exemplo = "Ex.: esqueceu de almoçar", umaLinha = false, acaoTeclado = ImeAction.Default)
        Botao("Salvar", { onSalvar(tipo, texto) }, altura = 64.dp)
    }
}
