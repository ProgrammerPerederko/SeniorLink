package com.seniorlink.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.Repeticao
import com.seniorlink.app.data.SeniorLinkRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Lembretes de um idoso. `lembretes` é `null` até a primeira leitura do banco. */
class LembretesViewModel(
    val idosoId: String,
    private val repositorio: SeniorLinkRepository = SeniorLinkRepository()
) : ViewModel() {

    val lembretes: StateFlow<List<Lembrete>?> = repositorio.observarLembretesPorIdoso(idosoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _mensagens = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val mensagens: SharedFlow<String> = _mensagens.asSharedFlow()

    private val _salvando = MutableStateFlow(false)
    val salvando: StateFlow<Boolean> = _salvando.asStateFlow()

    /** Cria ou altera, conforme o lembrete tenha id. */
    fun salvar(lembrete: Lembrete, aoConcluir: () -> Unit) {
        val erro = when {
            idosoId.isBlank() -> "Nenhum idoso identificado."
            lembrete.titulo.isBlank() -> "Escreva o que é para lembrar."
            lembrete.repeticao == Repeticao.ALGUNS_DIAS && Repeticao.lerDias(lembrete.dias).isEmpty() ->
                "Escolha pelo menos um dia da semana."
            else -> null
        }
        if (erro != null) {
            _mensagens.tryEmit(erro)
            return
        }
        if (_salvando.value) return
        _salvando.value = true
        viewModelScope.launch {
            runCatching { repositorio.salvarLembrete(idosoId, lembrete) }
                .onSuccess {
                    _mensagens.tryEmit("Lembrete salvo para as ${lembrete.horario}.")
                    aoConcluir()
                }
                .onFailure { _mensagens.tryEmit("Não foi possível salvar o lembrete.") }
            _salvando.value = false
        }
    }

    fun marcar(lembrete: Lembrete, por: String) {
        viewModelScope.launch {
            runCatching { repositorio.marcarLembrete(idosoId, lembrete.id, !lembrete.concluido, por) }
                .onFailure { _mensagens.tryEmit("Não foi possível atualizar o lembrete.") }
        }
    }

    fun excluir(lembrete: Lembrete, aoExcluir: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repositorio.excluirLembretePorIdoso(idosoId, lembrete.id) }
                .onSuccess {
                    aoExcluir()
                    _mensagens.tryEmit("Lembrete removido")
                }
                .onFailure { _mensagens.tryEmit("Não foi possível remover o lembrete.") }
        }
    }
}
