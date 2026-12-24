package com.seniorlink.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.seniorlink.app.data.Contato
import com.seniorlink.app.data.SeniorLinkRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Contatos de confiança de um idoso. `null` até a primeira leitura. */
class ContatosViewModel(
    private val idosoId: String,
    private val repositorio: SeniorLinkRepository = SeniorLinkRepository()
) : ViewModel() {

    val contatos: StateFlow<List<Contato>?> = repositorio.observarContatos(idosoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _mensagens = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val mensagens: SharedFlow<String> = _mensagens.asSharedFlow()

    fun salvar(contato: Contato, aoConcluir: () -> Unit) {
        if (contato.nome.isBlank() || contato.telefone.count { it.isDigit() } < 3) {
            _mensagens.tryEmit("Preencha o nome e o telefone.")
            return
        }
        viewModelScope.launch {
            runCatching { repositorio.salvarContato(idosoId, contato) }
                .onSuccess {
                    _mensagens.tryEmit("Contato salvo.")
                    aoConcluir()
                }
                .onFailure { _mensagens.tryEmit("Não foi possível salvar o contato.") }
        }
    }

    fun excluir(contato: Contato) {
        viewModelScope.launch {
            runCatching { repositorio.excluirContato(idosoId, contato.id) }
                .onSuccess { _mensagens.tryEmit("Contato excluído.") }
                .onFailure { _mensagens.tryEmit("Não foi possível excluir o contato.") }
        }
    }
}
