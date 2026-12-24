package com.seniorlink.app.data

/** Distância entre dois pontos em metros (fórmula de haversine). */
fun distanciaEmMetros(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val raioTerra = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
        Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
        Math.sin(dLng / 2) * Math.sin(dLng / 2)
    return 2 * raioTerra * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
}

/** Depois deste tempo sem posição nova, a tela avisa que o sinal pode ter caído. */
const val LIMITE_SEM_SINAL_MS = 30L * 60 * 1000

fun semSinalRecente(timestamp: Long, agora: Long = System.currentTimeMillis()): Boolean =
    timestamp <= 0L || agora - timestamp > LIMITE_SEM_SINAL_MS
