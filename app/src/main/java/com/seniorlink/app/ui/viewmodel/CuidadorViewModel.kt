package com.seniorlink.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.seniorlink.app.data.Papel
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.data.mensagemDeErro
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Estado da área do cuidador. O idoso escolhido fica salvo na [Sessao] para que
 * agenda, localização e emergência abram com ele.
 */
class CuidadorViewModel(application: Application) : AndroidViewModel(application) {

    private val repositorio = SeniorLinkRepository()
    private val contexto get() = getApplication<Application>()

    /** `null` enquanto carrega; lista vazia quando não há idoso vinculado. */
    val idosos: StateFlow<List<PerfilIdosoVinculado>?> = repositorio.observarIdososVinculados()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val idSelecionado = MutableStateFlow(Sessao.idosoId(application))

    val idosoAtual: StateFlow<PerfilIdosoVinculado?> = combine(idosos, idSelecionado) { lista, id ->
        val escolhido = lista?.find { it.id == id } ?: lista?.firstOrNull()
        if (escolhido != null && escolhido.id != Sessao.idosoId(contexto)) {
            Sessao.selecionarIdoso(contexto, escolhido.id, escolhido.nome)
        }
        escolhido
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _vinculando = MutableStateFlow(false)
    val vinculando: StateFlow<Boolean> = _vinculando.asStateFlow()

    private val _mensagens = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val mensagens: SharedFlow<String> = _mensagens.asSharedFlow()

    val nomeDaConta: String get() = repositorio.nomeDaConta()

    fun selecionar(idoso: PerfilIdosoVinculado) {
        idSelecionado.value = idoso.id
        Sessao.selecionarIdoso(contexto, idoso.id, idoso.nome)
    }

    /** Usa um código de cuidador. Chama [aoConcluir] com sucesso para limpar o campo. */
    fun vincular(codigo: String, aoConcluir: () -> Unit) {
        if (_vinculando.value) return
        _vinculando.value = true
        viewModelScope.launch {
            runCatching { repositorio.resgatarCodigo(codigo, Papel.CUIDADOR) }
                .onSuccess { idoso ->
                    selecionar(idoso)
                    _mensagens.tryEmit("Agora você acompanha ${idoso.nome}.")
                    aoConcluir()
                }
                .onFailure { _mensagens.tryEmit(mensagemDeErro(it)) }
            _vinculando.value = false
        }
    }
}
