package com.seniorlink.app.util

/** Texto curto como "agora mesmo", "há 5 min" ou "há 2 h" para atualizações recebidas. */
fun descreverTempoDecorrido(timestamp: Long?, agora: Long = System.currentTimeMillis()): String {
    if (timestamp == null || timestamp <= 0L) return "horário desconhecido"
    val segundos = ((agora - timestamp) / 1000).coerceAtLeast(0)
    return when {
        segundos < 60 -> "agora mesmo"
        segundos < 3_600 -> "há ${segundos / 60} min"
        segundos < 86_400 -> "há ${segundos / 3_600} h"
        else -> "há ${segundos / 86_400} dia(s)"
    }
}
