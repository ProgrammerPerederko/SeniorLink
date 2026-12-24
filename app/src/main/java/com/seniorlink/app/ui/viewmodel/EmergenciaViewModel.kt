package com.seniorlink.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.seniorlink.app.data.EstadoEmergencia
import com.seniorlink.app.data.Membro
import com.seniorlink.app.data.SeniorLinkRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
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

    /**
     * Verdadeiro até o servidor confirmar o pedido. O Firebase mostra a gravação local na
     * hora, mesmo sem internet, e a tela não pode dizer "enviado" antes da confirmação.
     */
    private val _enviando = MutableStateFlow(false)
    val enviando: StateFlow<Boolean> = _enviando.asStateFlow()

    val membros: StateFlow<List<Membro>> = repositorio.observarMembros(idosoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun pedirAjuda(nomeIdoso: String, latitude: Double?, longitude: Double?) {
        if (idosoId.isBlank()) {
            _mensagens.tryEmit("Nenhum idoso vinculado a este aparelho.")
            return
        }
        _enviando.value = true
        repositorio.dispararEmergencia(idosoId, nomeIdoso, latitude, longitude) { sucesso: Boolean ->
            _enviando.value = false
            _mensagens.tryEmit(
                if (sucesso) "Pedido de ajuda enviado."
                else "Não foi possível enviar o alerta. Verifique a internet e ligue para alguém."
            )
        }
    }

    fun atualizarPosicao(latitude: Double, longitude: Double) {
        repositorio.atualizarLocalizacaoEmergencia(idosoId, latitude, longitude)
    }

    fun encerrar() {
        _enviando.value = false
        repositorio.encerrarEmergencia(idosoId)
        _mensagens.tryEmit("Alerta encerrado.")
    }
}
