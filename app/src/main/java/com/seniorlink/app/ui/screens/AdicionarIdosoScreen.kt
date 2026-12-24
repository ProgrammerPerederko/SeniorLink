package com.seniorlink.app.ui.screens

import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.seniorlink.app.data.CodigoAcesso
import com.seniorlink.app.data.Papel
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.mensagemDeErro
import com.seniorlink.app.ui.components.*
import kotlinx.coroutines.launch

@Composable
internal fun AdicionarIdosoScreen(
    comCodigo: Boolean,
    onVoltar: () -> Unit,
    onIdosoCriado: (PerfilIdosoVinculado) -> Unit,
    onIdosoVinculado: (PerfilIdosoVinculado) -> Unit
) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val repositorio = remember { SeniorLinkRepository() }
    var usarCodigo by rememberSaveable { mutableStateOf(comCodigo) }
    var nome by rememberSaveable { mutableStateOf("") }
    var codigo by rememberSaveable { mutableStateOf("") }
    var processando by remember { mutableStateOf(false) }
    fun avisar(texto: String) = Toast.makeText(context, texto, Toast.LENGTH_LONG).show()

    fun continuar() {
        val erro = when {
            usarCodigo && !CodigoAcesso.valido(codigo) -> "O código tem ${CodigoAcesso.TAMANHO} letras e números."
            !usarCodigo && nome.isBlank() -> "Digite o nome do idoso."
            else -> null
        }
        if (erro != null) {
            avisar(erro)
            return
        }
        processando = true
        escopo.launch {
            runCatching {
                if (usarCodigo) repositorio.resgatarCodigo(codigo, Papel.RESPONSAVEL) else repositorio.criarIdoso(nome, Papel.RESPONSAVEL)
            }.onSuccess { if (usarCodigo) onIdosoVinculado(it) else onIdosoCriado(it) }
                .onFailure { avisar(mensagemDeErro(it)) }
            processando = false
        }
    }

    Tela("Adicionar idoso", if (usarCodigo) null else "Etapa 1 de 2", onVoltar = onVoltar) {
        Opcoes(listOf("Cadastrar novo", "Tenho um código"), if (usarCodigo) "Tenho um código" else "Cadastrar novo", { usarCodigo = it == "Tenho um código" })
        if (usarCodigo) {
            Campo("Código do idoso", CodigoAcesso.formatar(codigo), { codigo = CodigoAcesso.normalizar(it).take(CodigoAcesso.TAMANHO) }, exemplo = "Ex.: ABCD-2345", teclado = KeyboardType.Ascii, maiusculas = KeyboardCapitalization.Characters, acaoTeclado = ImeAction.Done)
            Aviso("Use esta opção se a pessoa já se cadastrou no próprio celular e passou um código para você.")
        } else {
            Campo("Nome completo", nome, { nome = it.take(120) }, exemplo = "Ex.: Maria Aparecida Silva", maiusculas = KeyboardCapitalization.Words, acaoTeclado = ImeAction.Done)
            Aviso("Na próxima etapa você preenche a ficha de saúde. Depois gera o código para o celular dessa pessoa.")
        }
        Botao(if (usarCodigo) "Vincular" else "Continuar", ::continuar, carregando = processando)
    }
}
