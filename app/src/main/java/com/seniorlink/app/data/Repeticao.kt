package com.seniorlink.app.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Regras de repetição dos lembretes, sem dependência do Android para testar em JVM.
 *
 * No banco: `repeticao` é um dos valores abaixo; `dias` guarda os dias da semana como
 * "2,4,6" (1 = domingo, igual a [Calendar.DAY_OF_WEEK]); `data` guarda o dia de um
 * lembrete de uma vez só (yyyy-MM-dd). Lembretes antigos não têm esses campos e
 * continuam valendo todos os dias.
 */
object Repeticao {
    const val UMA_VEZ = "uma_vez"
    const val TODO_DIA = "todo_dia"
    const val ALGUNS_DIAS = "alguns_dias"

    private val nomes = listOf("dom", "seg", "ter", "qua", "qui", "sex", "sáb")

    fun lerDias(texto: String): Set<Int> =
        texto.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSortedSet()

    fun gravarDias(dias: Set<Int>): String = dias.sorted().joinToString(",")

    fun formatarDia(instante: Long, fuso: TimeZone = TimeZone.getDefault()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = fuso }.format(Date(instante))

    /** O lembrete deve acontecer no dia em que cai [instante]? */
    fun valeNoDia(lembrete: Lembrete, instante: Long, fuso: TimeZone = TimeZone.getDefault()): Boolean =
        when (lembrete.repeticao) {
            UMA_VEZ -> lembrete.data == formatarDia(instante, fuso)
            ALGUNS_DIAS -> {
                val dia = Calendar.getInstance(fuso).apply { timeInMillis = instante }.get(Calendar.DAY_OF_WEEK)
                dia in lerDias(lembrete.dias)
            }
            else -> true
        }

    fun descrever(lembrete: Lembrete, hoje: String = formatarDia(System.currentTimeMillis())): String =
        when (lembrete.repeticao) {
            UMA_VEZ -> if (lembrete.data == hoje) "Só hoje" else {
                val partes = lembrete.data.split("-")
                if (partes.size == 3) "Só em ${partes[2]}/${partes[1]}" else "Uma vez"
            }
            ALGUNS_DIAS -> {
                val dias = lerDias(lembrete.dias).map { nomes[it - 1] }
                when (dias.size) {
                    0 -> "Sem dia escolhido"
                    1 -> "Toda semana, ${dias[0]}"
                    7 -> "Todos os dias"
                    else -> (dias.dropLast(1).joinToString(", ") + " e " + dias.last()).replaceFirstChar { it.uppercase() }
                }
            }
            else -> "Todos os dias"
        }
}
