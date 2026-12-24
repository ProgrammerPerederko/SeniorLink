package com.seniorlink.app.data

/** O que o responsável deixa o idoso usar e alterar. O pedido de ajuda nunca é limitado. */
data class Controles(
    val jogos: Boolean = true,
    val editarContatos: Boolean = true,
    val editarLembretes: Boolean = true
)

/** Um cuidado confirmado em um dia; continua no histórico mesmo se o lembrete for apagado. */
data class CuidadoFeito(val titulo: String = "", val horario: String = "", val hora: String = "", val por: String = "")

data class DiaDeCuidados(val dia: String, val feitos: List<CuidadoFeito>)

data class Documento(
    val id: String = "",
    val nome: String = "",
    val tipo: String = "Exame",
    val em: Long = 0L,
    val por: String = "",
    val paginas: Int = 0
)

/** Motivos gravados em um alerta de emergência. */
object MotivoAlerta {
    const val QUEDA = "queda"
}

fun tituloDoAlerta(nome: String, motivo: String): String =
    if (motivo == MotivoAlerta.QUEDA) "Possível queda de $nome" else "$nome pediu ajuda"
