package com.seniorlink.app.data

import java.security.SecureRandom

/**
 * Códigos de acesso de uso único que ligam um dispositivo ou uma conta a um idoso.
 *
 * Substituem o antigo PIN de 4 dígitos: têm 8 caracteres de um alfabeto sem
 * símbolos parecidos (sem 0/O, 1/I/L), o que dá mais de 10^12 combinações,
 * expiram em 48 horas e são apagados assim que alguém os usa.
 */
object CodigoAcesso {

    const val TAMANHO = 8
    const val VALIDADE_MS = 48L * 60 * 60 * 1000

    /** Alfabeto também validado nas Security Rules (`database.rules.json`). */
    const val ALFABETO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

    private val aleatorio = SecureRandom()

    fun gerar(random: java.util.Random = aleatorio): String =
        buildString(TAMANHO) {
            repeat(TAMANHO) { append(ALFABETO[random.nextInt(ALFABETO.length)]) }
        }

    /** Remove espaços e hífens e coloca em maiúsculas. */
    fun normalizar(entrada: String): String =
        entrada.uppercase().filterNot { it.isWhitespace() || it == '-' }

    fun valido(codigo: String): Boolean =
        codigo.length == TAMANHO && codigo.all { it in ALFABETO }

    /** Exibe como `ABCD-EFGH`, mais fácil de ditar por telefone. */
    fun formatar(codigo: String): String =
        if (codigo.length == TAMANHO) "${codigo.substring(0, 4)}-${codigo.substring(4)}" else codigo
}
