package com.seniorlink.app.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.seniorlink.app.data.distanciaEmMetros
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Converte coordenadas em endereço usando o serviço do próprio Android, sem chave de API.
 * Precisa de internet; quando falha, as telas mostram um texto neutro no lugar.
 */
object Enderecos {
    private const val RAIO_CASA_METROS = 150.0
    private val porPosicao = ConcurrentHashMap<String, String>()
    private val porTexto = ConcurrentHashMap<String, Pair<Double, Double>>()

    /** Cerca de 11 metros: evita consultar o serviço a cada pequena oscilação do GPS. */
    private fun chave(lat: Double, lng: Double) = String.format(Locale.US, "%.4f,%.4f", lat, lng)

    suspend fun descrever(context: Context, lat: Double, lng: Double): String? {
        val chave = chave(lat, lng)
        porPosicao[chave]?.let { return it }
        val endereco = buscar(context) { geo, resposta ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                geo.getFromLocation(lat, lng, 1, ouvinte(resposta))
            } else {
                @Suppress("DEPRECATION")
                resposta(geo.getFromLocation(lat, lng, 1)?.firstOrNull())
            }
        } ?: return null
        val rua = listOfNotNull(endereco.thoroughfare, endereco.subThoroughfare).joinToString(", ")
        val texto = rua.ifBlank { endereco.subLocality ?: endereco.getAddressLine(0) ?: return null }
        porPosicao[chave] = texto
        return texto
    }

    /** Só responde "perto de casa" se o endereço da ficha for localizado com número. */
    suspend fun pertoDeCasa(context: Context, enderecoCasa: String, lat: Double, lng: Double): Boolean {
        if (enderecoCasa.isBlank()) return false
        val casa = porTexto[enderecoCasa] ?: run {
            val achado = buscar(context) { geo, resposta ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    geo.getFromLocationName(enderecoCasa, 1, ouvinte(resposta))
                } else {
                    @Suppress("DEPRECATION")
                    resposta(geo.getFromLocationName(enderecoCasa, 1)?.firstOrNull())
                }
            }
            if (achado == null || achado.subThoroughfare.isNullOrBlank()) return false
            (achado.latitude to achado.longitude).also { porTexto[enderecoCasa] = it }
        }
        return distanciaEmMetros(casa.first, casa.second, lat, lng) <= RAIO_CASA_METROS
    }

    private fun ouvinte(resposta: (Address?) -> Unit): Geocoder.GeocodeListener =
        object : Geocoder.GeocodeListener {
            override fun onGeocode(enderecos: MutableList<Address>) = resposta(enderecos.firstOrNull())
            override fun onError(mensagem: String?) = resposta(null)
        }

    private suspend fun buscar(context: Context, consulta: (Geocoder, (Address?) -> Unit) -> Unit): Address? {
        if (!Geocoder.isPresent()) return null
        val geo = Geocoder(context.applicationContext, Locale.forLanguageTag("pt-BR"))
        return withContext(Dispatchers.IO) {
            suspendCancellableCoroutine { continuacao ->
                try {
                    consulta(geo) { if (continuacao.isActive) continuacao.resume(it) }
                } catch (_: Exception) {
                    if (continuacao.isActive) continuacao.resume(null)
                }
            }
        }
    }
}

/** Endereço da posição para exibir, ou null enquanto busca ou se não houver. */
@Composable
fun enderecoDe(lat: Double?, lng: Double?): String? {
    val context = LocalContext.current
    val endereco by produceState<String?>(null, lat, lng) {
        value = if (lat == null || lng == null) null else Enderecos.descrever(context, lat, lng)
    }
    return endereco
}

@Composable
fun estaPertoDeCasa(casa: String, lat: Double?, lng: Double?): Boolean {
    val context = LocalContext.current
    val perto by produceState(false, casa, lat, lng) {
        value = lat != null && lng != null && Enderecos.pertoDeCasa(context, casa, lat, lng)
    }
    return perto
}
