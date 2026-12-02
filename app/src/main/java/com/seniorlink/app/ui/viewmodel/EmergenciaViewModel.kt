package com.seniorlink.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.seniorlink.app.data.EstadoEmergencia
import com.seniorlink.app.data.SeniorLinkRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn

/** Alerta de emergência de um idoso, lido em tempo real de `emergencias/{idosoId}`. */
class EmergenciaViewModel(
    val idosoId: String,
    private val repositorio: SeniorLinkRepository = SeniorLinkRepository()
) : ViewModel() {

    val estado: StateFlow<EstadoEmergencia> = repositorio.observarEmergencia(idosoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoEmergencia())

    private val _mensagens = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val mensagens: SharedFlow<String> = _mensagens.asSharedFlow()

    fun pedirAjuda(nomeIdoso: String, latitude: Double?, longitude: Double?) {
        if (idosoId.isBlank()) {
            _mensagens.tryEmit("Nenhum idoso vinculado a este aparelho.")
            return
        }
        repositorio.dispararEmergencia(idosoId, nomeIdoso, latitude, longitude) { sucesso ->
            _mensagens.tryEmit(
                if (sucesso) "Alerta urgente enviado!"
                else "Não foi possível enviar o alerta. Verifique a internet e ligue para alguém."
            )
        }
    }

    fun atualizarPosicao(latitude: Double, longitude: Double) {
        repositorio.atualizarLocalizacaoEmergencia(idosoId, latitude, longitude)
    }

    fun encerrar() {
        repositorio.encerrarEmergencia(idosoId)
        _mensagens.tryEmit("Alerta encerrado.")
    }
}
