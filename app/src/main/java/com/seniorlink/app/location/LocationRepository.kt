package com.seniorlink.app.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.util.Log
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.seniorlink.app.BuildConfig
import com.seniorlink.app.data.Posicao
import com.seniorlink.app.data.Sessao

/**
 * Captura a localização do aparelho e, quando [idosoId] é informado, publica em
 * `localizacoes/{idosoId}`. As Security Rules só aceitam a gravação de membros
 * daquele idoso. Com [idosoId] vazio, a posição é usada apenas na tela.
 */
class LocationRepository(
    context: Context,
    private val idosoId: String = "",
    prioridade: Int = Priority.PRIORITY_HIGH_ACCURACY,
    intervaloMs: Long = 10_000L
) {

    companion object {
        private const val TAG = "SeniorLinkLocation"

        /** Compartilhada: a tela inicial e o serviço publicam ao mesmo tempo, com precisões diferentes. */
        @Volatile
        private var publicada: Pair<String, Posicao>? = null
    }

    private val contexto = context.applicationContext

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context.applicationContext)

    private fun locationRef() =
        idosoId.trim().takeIf { it.isNotBlank() }?.let {
            FirebaseDatabase.getInstance().getReference("localizacoes").child(it)
        }

    private val locationRequest =
        LocationRequest.Builder(prioridade, intervaloMs)
            .setMinUpdateIntervalMillis(intervaloMs / 2)
            .build()

    private var onLocationUpdated: ((Location) -> Unit)? = null
    private var atualizando = false

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            salvarLocalizacao(location)
            onLocationUpdated?.invoke(location)
        }
    }

    @SuppressLint("MissingPermission")
    fun iniciarAtualizacao(onLocationUpdated: (Location) -> Unit) {
        this.onLocationUpdated = onLocationUpdated
        if (atualizando) return
        atualizando = true

        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    salvarLocalizacao(location)
                    this.onLocationUpdated?.invoke(location)
                }
            }
            .addOnFailureListener { erro -> Log.e(TAG, "Erro ao obter última localização", erro) }

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, null)
            .addOnFailureListener { erro ->
                atualizando = false
                Log.e(TAG, "Erro ao iniciar atualizações", erro)
            }
    }

    /** Última posição conhecida, para o pedido de ajuda já sair com o local. */
    @SuppressLint("MissingPermission")
    fun ultimaPosicao(aoReceber: (Location?) -> Unit) {
        fusedLocationClient.lastLocation
            .addOnSuccessListener { aoReceber(it) }
            .addOnFailureListener { aoReceber(null) }
    }

    fun pararAtualizacao() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
        onLocationUpdated = null
        atualizando = false
    }

    private fun salvarLocalizacao(location: Location) {
        val ref = locationRef() ?: return
        if (!Sessao.compartilhaLocalizacao(contexto)) return

        // A hora gravada é a do envio: publicar uma posição antiga diria que ela é de agora.
        val nova = Posicao(location.latitude, location.longitude, location.accuracy.toDouble(), location.time)
        if (!FiltroDePosicao.recente(nova, System.currentTimeMillis())) return
        if (!FiltroDePosicao.aceitar(publicada?.takeIf { it.first == idosoId }?.second, nova)) return

        val dados = mapOf(
            "latitude" to location.latitude,
            "longitude" to location.longitude,
            "precisao" to location.accuracy.toDouble(),
            "timestamp" to ServerValue.TIMESTAMP
        )
        publicada = idosoId to nova

        ref.setValue(dados)
            .addOnFailureListener { erro -> Log.e(TAG, "Erro ao salvar localização", erro) }
            .addOnSuccessListener {
                if (BuildConfig.DEBUG) Log.d(TAG, "Localização publicada")
            }
    }
}
