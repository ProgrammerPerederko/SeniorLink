package com.seniorlink.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.seniorlink.app.data.EstadoEmergencia
import com.seniorlink.app.data.Membro
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.mensagemDeErro
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Código recém-gerado, exibido em diálogo. */
data class CodigoGerado(val papel: String, val codigo: String, val nomeIdoso: String)

/** O escolhido da lista; se ainda não chegou, o recém-cadastrado; senão, o primeiro. */
internal fun escolherIdoso(lista: List<PerfilIdosoVinculado>, id: String, recente: PerfilIdosoVinculado?): PerfilIdosoVinculado? =
    lista.find { it.id == id } ?: recente?.takeIf { it.id == id } ?: lista.firstOrNull()

/**
 * Estado do painel do responsável: idosos vinculados, emergências ativas,
 * pessoas com acesso ao idoso selecionado e geração de códigos.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PainelResponsavelViewModel(
    private val repositorio: SeniorLinkRepository = SeniorLinkRepository()
) : ViewModel() {

    private val compartilhamento = SharingStarted.WhileSubscribed(5_000)

    private val _carregou = MutableStateFlow(false)

    /** Falso até a primeira resposta do banco, para não confundir "carregando" com "sem idoso". */
    val carregou: StateFlow<Boolean> = _carregou.asStateFlow()

    val idosos: StateFlow<List<PerfilIdosoVinculado>> = repositorio.observarIdososVinculados()
        .onEach { _carregou.value = it != null }
        .map { it.orEmpty() }
        .stateIn(viewModelScope, compartilhamento, emptyList())

    private val idSelecionado = MutableStateFlow("")

    /** Pessoa que acabou de ser cadastrada: aparece na hora, sem esperar o servidor devolver a lista. */
    private val recemAdicionado = MutableStateFlow<PerfilIdosoVinculado?>(null)

    /** Idoso escolhido nas abas; se não houver escolha válida, o primeiro da lista. */
    val idosoAtual: StateFlow<PerfilIdosoVinculado?> = combine(idosos, idSelecionado, recemAdicionado, ::escolherIdoso).stateIn(viewModelScope, compartilhamento, null)

    /** Estado de emergência de cada idoso vinculado, por id. */
    val emergencias: StateFlow<Map<String, EstadoEmergencia>> = idosos
        .map { lista -> lista.map { it.id } }
        .distinctUntilChanged()
        .flatMapLatest { ids ->
            if (ids.isEmpty()) {
                flowOf(emptyMap())
            } else {
                combine(ids.map { id -> repositorio.observarEmergencia(id).map { id to it } }) { pares ->
                    pares.toMap()
                }
            }
        }
        .stateIn(viewModelScope, compartilhamento, emptyMap())

    /** Primeiro idoso com alerta ativo, para o banner vermelho. */
    val idosoEmEmergencia: StateFlow<PerfilIdosoVinculado?> = combine(idosos, emergencias) { lista, estados ->
        lista.firstOrNull { estados[it.id]?.ativo == true }
    }.stateIn(viewModelScope, compartilhamento, null)

    val membros: StateFlow<List<Membro>> = idosoAtual
        .map { it?.id.orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { id -> if (id.isBlank()) flowOf(emptyList()) else repositorio.observarMembros(id) }
        .stateIn(viewModelScope, compartilhamento, emptyList())

    private val _codigoGerado = MutableStateFlow<CodigoGerado?>(null)
    val codigoGerado: StateFlow<CodigoGerado?> = _codigoGerado.asStateFlow()

    private val _processando = MutableStateFlow(false)
    val processando: StateFlow<Boolean> = _processando.asStateFlow()

    private val _mensagens = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val mensagens: SharedFlow<String> = _mensagens.asSharedFlow()

    fun selecionar(idosoId: String) {
        idSelecionado.value = idosoId
    }

    fun adicionado(idoso: PerfilIdosoVinculado) {
        recemAdicionado.value = idoso
        idSelecionado.value = idoso.id
    }

    fun apagar(idoso: PerfilIdosoVinculado, aoConcluir: () -> Unit) {
        if (_processando.value) return
        _processando.value = true
        viewModelScope.launch {
            runCatching { repositorio.apagarIdoso(idoso.id) }
                .onSuccess {
                    recemAdicionado.value = null
                    idSelecionado.value = ""
                    _mensagens.tryEmit("Cadastro de ${idoso.nome.substringBefore(" ")} apagado.")
                    aoConcluir()
                }
                .onFailure {
                    val negado = it.message?.contains("Permission denied", ignoreCase = true) == true
                    _mensagens.tryEmit(if (negado) "O servidor não permitiu apagar. Publique as regras novas do Firebase." else mensagemDeErro(it))
                }
            _processando.value = false
        }
    }

    fun gerarCodigo(idoso: PerfilIdosoVinculado, papel: String) {
        if (_processando.value) return
        _processando.value = true
        viewModelScope.launch {
            runCatching { repositorio.gerarCodigo(idoso.id, papel) }
                .onSuccess { _codigoGerado.value = CodigoGerado(papel, it, idoso.nome) }
                .onFailure { _mensagens.tryEmit(mensagemDeErro(it)) }
            _processando.value = false
        }
    }

    fun fecharCodigo() {
        _codigoGerado.value = null
    }

    val nomeDaConta: String get() = repositorio.nomeDaConta()

    fun encerrarEmergencia(idosoId: String) {
        repositorio.encerrarEmergencia(idosoId)
        _mensagens.tryEmit("Alerta encerrado.")
    }

    fun removerMembro(idosoId: String, membro: Membro) {
        viewModelScope.launch {
            runCatching { repositorio.removerMembro(idosoId, membro.uid) }
                .onSuccess { _mensagens.tryEmit("Acesso de ${membro.nome.ifBlank { "esta pessoa" }} removido.") }
                .onFailure { _mensagens.tryEmit(mensagemDeErro(it)) }
        }
    }
}
