package com.seniorlink.app.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.seniorlink.app.R
import com.seniorlink.app.data.Documento
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.util.LeitorDeDocumento
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private val tiposDeDocumento = listOf("Exame", "Receita", "Laudo", "Outro")

private fun iconeDoDocumento(tipo: String): Int = when (tipo) {
    "Receita" -> R.drawable.il_pill
    "Laudo" -> R.drawable.il_stethoscope
    else -> R.drawable.il_file_text
}

@Composable
fun DocumentosScreen(idosoId: String, nome: String, quem: String, onVoltar: () -> Unit) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val repositorio = remember { SeniorLinkRepository() }
    val lista by remember(idosoId) { repositorio.observarDocumentos(idosoId) }.collectAsState(initial = emptyList())
    var tela by rememberSaveable { mutableStateOf("lista") }
    var aberto by remember { mutableStateOf<Documento?>(null) }
    fun avisar(texto: String) = Toast.makeText(context, texto, Toast.LENGTH_LONG).show()

    val documento = aberto
    when {
        documento != null -> {
            BackHandler { aberto = null }
            VerDocumento(idosoId, documento, { aberto = null }) {
                escopo.launch {
                    runCatching { repositorio.excluirDocumento(idosoId, documento.id) }
                        .onSuccess {
                            avisar("Documento excluído.")
                            aberto = null
                        }
                        .onFailure { avisar("Não foi possível excluir.") }
                }
            }
        }
        tela == "novo" -> {
            BackHandler { tela = "lista" }
            NovoDocumento(idosoId, quem) { tela = "lista" }
        }
        else -> DocumentosConteudo(nome, lista, relogio(), onVoltar, { tela = "novo" }) { aberto = it }
    }
}

@Composable
internal fun DocumentosConteudo(nome: String, lista: List<Documento>?, agora: Long, onVoltar: () -> Unit, onNovo: () -> Unit, onAbrir: (Documento) -> Unit) {
    Tela("Documentos e exames", "Só quem acompanha $nome pode ver.", onVoltar = onVoltar) {
        Botao("Adicionar documento", onNovo, icone = R.drawable.il_plus, altura = 64.dp)
        Spacer(Modifier.height(20.dp))
        when {
            // Acesso negado costuma ser regra do Firebase ainda não publicada.
            lista == null -> Aviso("Não foi possível abrir os documentos agora. Tente de novo mais tarde.", R.drawable.il_triangle_alert, atencao = true)
            lista.isEmpty() -> Texto("Guarde aqui receitas, laudos e resultados de exames para ter à mão na consulta.", tamanho = 19.sp)
            else -> lista.forEach {
                Linha(it.nome, listOf(it.tipo, rotuloDoDia(it.em, agora)).joinToString(", ") + if (it.por.isBlank()) "" else "\nPor ${it.por}", iconeDoDocumento(it.tipo), onClick = { onAbrir(it) })
            }
        }
    }
}

private fun novaFoto(context: Context): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.arquivos", File.createTempFile("foto", ".jpg", LeitorDeDocumento.pastaTemporaria(context)))

@Composable
private fun NovoDocumento(idosoId: String, quem: String, onFechar: () -> Unit) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val repositorio = remember { SeniorLinkRepository() }
    var nome by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable { mutableStateOf(tiposDeDocumento.first()) }
    var paginas by remember { mutableStateOf<List<String>>(emptyList()) }
    var ocupado by remember { mutableStateOf(false) }
    var foto by rememberSaveable { mutableStateOf<String?>(null) }
    fun avisar(texto: String) = Toast.makeText(context, texto, Toast.LENGTH_LONG).show()

    fun ler(uri: Uri, daCamera: Boolean) {
        ocupado = true
        escopo.launch {
            runCatching { withContext(Dispatchers.IO) { LeitorDeDocumento.paginas(context, uri) } }
                .onSuccess { novas ->
                    if (paginas.size + novas.size > LeitorDeDocumento.MAXIMO_DE_PAGINAS) avisar("Cada documento aceita até ${LeitorDeDocumento.MAXIMO_DE_PAGINAS} páginas.")
                    else paginas = paginas + novas
                }
                .onFailure { avisar(if (it is LeitorDeDocumento.MuitasPaginas) it.message.orEmpty() else "Não foi possível abrir. Use uma foto ou um PDF sem senha.") }
            if (daCamera) runCatching { context.contentResolver.delete(uri, null, null) }
            ocupado = false
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tirou ->
        val uri = foto?.let(Uri::parse)
        if (uri != null && tirou) ler(uri, true)
        else if (uri != null) runCatching { context.contentResolver.delete(uri, null, null) }
    }
    val arquivo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let { uri -> ler(uri, false) } }

    NovoDocumentoConteudo(
        nome, tipo, paginas.size, ocupado, onFechar, { nome = it.take(80) }, { tipo = it },
        onFoto = {
            val uri = novaFoto(context)
            foto = uri.toString()
            runCatching { camera.launch(uri) }.onFailure { avisar("Este aparelho não tem câmera disponível.") }
        },
        onArquivo = { runCatching { arquivo.launch(arrayOf("image/*", "application/pdf")) }.onFailure { avisar("Não foi possível abrir os arquivos.") } },
        onLimpar = { paginas = emptyList() },
        onSalvar = {
            when {
                nome.isBlank() -> avisar("Dê um nome ao documento.")
                paginas.isEmpty() -> avisar("Tire uma foto ou escolha um arquivo.")
                else -> {
                    ocupado = true
                    escopo.launch {
                        runCatching { withTimeout(90_000) { repositorio.salvarDocumento(idosoId, Documento(nome = nome, tipo = tipo, por = quem), paginas) } }
                            .onSuccess {
                                avisar("Documento guardado.")
                                onFechar()
                            }
                            .onFailure { avisar(if (it is TimeoutCancellationException) "A internet está lenta. Tente de novo." else "Não foi possível guardar o documento.") }
                        ocupado = false
                    }
                }
            }
        }
    )
}

@Composable
internal fun NovoDocumentoConteudo(
    nome: String,
    tipo: String,
    paginas: Int,
    ocupado: Boolean,
    onCancelar: () -> Unit,
    onNome: (String) -> Unit,
    onTipo: (String) -> Unit,
    onFoto: () -> Unit,
    onArquivo: () -> Unit,
    onLimpar: () -> Unit,
    onSalvar: () -> Unit
) {
    Tela("Novo documento", voltar = "Cancelar", onVoltar = onCancelar) {
        Texto("Tipo", tamanho = 17.sp, cor = Cores.atual.titulo, negrito = true)
        Spacer(Modifier.height(6.dp))
        Opcoes(tiposDeDocumento, tipo, onTipo)
        Campo("Nome", nome, onNome, exemplo = "Ex.: exame de sangue", acaoTeclado = ImeAction.Done)
        Texto("Páginas", tamanho = 17.sp, cor = Cores.atual.titulo, negrito = true)
        Spacer(Modifier.height(6.dp))
        if (paginas > 0) {
            Linha(if (paginas == 1) "1 página pronta" else "$paginas páginas prontas", "Toque para começar de novo", R.drawable.il_file_text, onClick = onLimpar, fim = { Icone(R.drawable.il_trash_2, cor = Cores.atual.alertaTexto) })
        }
        Botao(if (paginas == 0) "Tirar foto" else "Fotografar outra página", onFoto, tipo = TipoBotao.Secundario, icone = R.drawable.il_camera, habilitado = !ocupado)
        Spacer(Modifier.height(12.dp))
        Botao("Escolher foto ou PDF", onArquivo, tipo = TipoBotao.Secundario, icone = R.drawable.il_image, habilitado = !ocupado)
        Spacer(Modifier.height(20.dp))
        Botao("Guardar documento", onSalvar, altura = 64.dp, carregando = ocupado)
    }
}

@Composable
private fun VerDocumento(idosoId: String, documento: Documento, onVoltar: () -> Unit, onExcluir: () -> Unit) {
    var imagens by remember(documento.id) { mutableStateOf<List<Bitmap>?>(null) }
    var falhou by remember(documento.id) { mutableStateOf(false) }
    LaunchedEffect(documento.id) {
        runCatching {
            val paginas = withTimeout(60_000) { SeniorLinkRepository().lerPaginas(idosoId, documento) }
            withContext(Dispatchers.Default) { paginas.mapNotNull { LeitorDeDocumento.abrir(it) } }
        }.onSuccess { imagens = it }.onFailure { falhou = true }
    }
    VerDocumentoConteudo(documento, imagens, falhou, onVoltar, onExcluir)
}

@Composable
internal fun VerDocumentoConteudo(documento: Documento, imagens: List<Bitmap>?, falhou: Boolean, onVoltar: () -> Unit, onExcluir: () -> Unit) {
    var ampliado by remember { mutableStateOf(false) }
    var confirmar by remember { mutableStateOf(false) }
    Tela(documento.nome, documento.tipo, onVoltar = onVoltar) {
        when {
            falhou -> Aviso("Não foi possível abrir. Confira a internet e tente de novo.", R.drawable.il_triangle_alert, atencao = true)
            imagens == null -> Texto("Abrindo…", cor = Cores.atual.textoSuave)
            else -> {
                Botao(if (ampliado) "Voltar ao tamanho normal" else "Ampliar", { ampliado = !ampliado }, tipo = TipoBotao.Secundario, icone = R.drawable.il_eye)
                Spacer(Modifier.height(14.dp))
                imagens.forEachIndexed { i, imagem ->
                    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                        val largura = if (ampliado) maxWidth * 2.5f else maxWidth
                        Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            Image(
                                imagem.asImageBitmap(), "Página ${i + 1} de ${documento.nome}",
                                Modifier.width(largura).aspectRatio(imagem.width.toFloat() / imagem.height).clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.FillBounds
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Botao("Excluir documento", { confirmar = true }, tipo = TipoBotao.Remover, icone = R.drawable.il_trash_2)
    }
    if (confirmar) {
        Painel("Excluir este documento?", { confirmar = false }) {
            Texto("\"${documento.nome}\" será apagado para todos e não dá para recuperar.", tamanho = 20.sp)
            Spacer(Modifier.height(20.dp))
            Botao("Excluir", {
                confirmar = false
                onExcluir()
            }, tipo = TipoBotao.Ajuda)
            Spacer(Modifier.height(12.dp))
            Botao("Cancelar", { confirmar = false }, tipo = TipoBotao.Secundario)
        }
    }
}
