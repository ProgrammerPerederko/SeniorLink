package com.seniorlink.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.SeniorLinkRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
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

    fun criar(titulo: String, horario: String, categoria: String, aoConcluir: () -> Unit = {}) {
        if (titulo.isBlank()) {
            _mensagens.tryEmit("Digite o nome do lembrete.")
            return
        }
        if (idosoId.isBlank()) {
            _mensagens.tryEmit("Nenhum idoso identificado.")
            return
        }
        viewModelScope.launch {
            runCatching { repositorio.salvarLembretePorIdoso(idosoId, titulo.trim(), horario, categoria) }
                .onSuccess {
                    _mensagens.tryEmit("Lembrete criado para as $horario!")
                    aoConcluir()
                }
                .onFailure { _mensagens.tryEmit("Não foi possível salvar o lembrete.") }
        }
    }

    fun alternarConcluido(lembrete: Lembrete) {
        viewModelScope.launch {
            runCatching { repositorio.alternarConcluidoLembretePorIdoso(idosoId, lembrete.id, lembrete.concluido) }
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
