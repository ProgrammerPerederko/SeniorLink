package com.seniorlink.app.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException

/** Converte falhas do Firebase em mensagens curtas e compreensíveis para a pessoa idosa. */
fun mensagemDeErro(erro: Throwable): String = when {
    erro is CodigoInvalidoException -> erro.message ?: "Código inválido."
    erro is SemConexaoException -> "O servidor não respondeu. Confira a internet e tente de novo."
    erro is FirebaseNetworkException -> "Sem conexão com a internet. Tente novamente."
    erro is FirebaseAuthException && erro.errorCode in setOf("ERROR_OPERATION_NOT_ALLOWED", "ERROR_ADMIN_RESTRICTED_OPERATION") ->
        "Este tipo de acesso está desligado no Firebase. Ative o login Anônimo em Authentication."
    erro.message?.contains("Permission denied", ignoreCase = true) == true ->
        "Sem permissão para essa ação. Confira se o código ainda é válido."
    else -> erro.localizedMessage ?: "Algo deu errado. Tente novamente."
}
