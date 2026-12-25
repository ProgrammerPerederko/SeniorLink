package com.seniorlink.app.data

/**
 * Repositório central do Firebase Realtime Database usado pelo SeniorLink.
 *
 * Modelo de acesso (ver `database.rules.json` e `docs/13-modelo-firebase.md`):
 *
 * - `usuarios/{idosoId}/membros/{uid}` diz quem pode ver e alterar os dados do idoso
 *   e com qual papel (idoso, responsável ou cuidador);
 * - `vinculos/{uid}/{idosoId}` é o índice que cada conta usa para listar seus idosos;
 * - `codigos_acesso/{codigo}` guarda códigos de uso único que permitem a outra conta
 *   ou a outro aparelho entrar como membro de um idoso.
 *
 * O aparelho do idoso usa autenticação anônima do Firebase, então toda gravação
 * acontece com um `auth.uid` real e passa pelas Security Rules.
 */

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withTimeoutOrNull

data class Jogador(
    val uid: String = "",
    val nome: String = "",
    val avatar: String = "🌟",
    val pontos: Int = 0
)

data class Lembrete(
    val id: String = "",
    val titulo: String = "",
    val horario: String = "",
    val categoria: String = "Remédio",
    val concluido: Boolean = false,
    /** Dia (yyyy-MM-dd) em que foi marcado como feito. */
    val concluidoEm: String = "",
    /** Quem marcou como feito e a que horas (HH:mm). */
    val concluidoPor: String = "",
    val concluidoHora: String = "",
    /** Ver [Repeticao]. */
    val repeticao: String = Repeticao.TODO_DIA,
    val dias: String = "",
    val data: String = "",
    /** Ler o lembrete em voz alta quando o alarme tocar. */
    val falar: Boolean = true,
    /** Última criação ou edição; um horário anterior a isso não conta como esquecido. */
    val alteradoEm: Long = 0L
)

data class Contato(
    val id: String = "",
    val nome: String = "",
    val parentesco: String = "",
    val telefone: String = ""
)

data class PerfilIdosoVinculado(
    val id: String = "",
    val nome: String = "",
    val email: String = "",
    val telefone: String = "",
    val tipo: String = "",
    // Informações aprofundadas do Idoso
    val idade: String = "",
    val tipoSanguineo: String = "",
    val condicoesMedicas: String = "",
    val alergias: String = "",
    val medicamentos: String = "",
    val endereco: String = "",
    val cadastroCompleto: Boolean = false,
    val area: AreaSegura? = null,
    val controles: Controles = Controles()
)

/** Pessoa ou aparelho com acesso aos dados de um idoso. */
data class Membro(
    val uid: String = "",
    val papel: String = "",
    val nome: String = "",
    val desde: Long = 0L,
    val ehVoce: Boolean = false
)

data class EstadoEmergencia(
    val ativo: Boolean = false,
    val nomeIdoso: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timestamp: Long = 0L,
    /** Quem avisou que está atendendo: uid da conta e nome. */
    val atendentes: Map<String, String> = emptyMap(),
    val motivo: String = ""
)

/** Última posição publicada pelo celular do idoso. */
data class Posicao(
    val latitude: Double,
    val longitude: Double,
    val precisao: Double? = null,
    val timestamp: Long = 0L
)

/** O servidor não respondeu a tempo; nada foi gravado. */
class SemConexaoException : Exception("Sem conexão com o servidor.")

private const val PRAZO_CONEXAO_MS = 12_000L

class CodigoInvalidoException(mensagem: String) : Exception(mensagem)

class SeniorLinkRepository {
    private val db = FirebaseDatabase.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private fun usuarioAutenticado(): String? =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    private fun exigirUsuario(): String =
        usuarioAutenticado() ?: throw IllegalStateException("É necessário estar autenticado.")

    private fun refIdoso(idosoId: String) = db.getReference("usuarios").child(idosoId)

    /** Primeiro nome de quem está usando esta conta, ou vazio. */
    fun nomeDaConta(): String {
        val usuario = auth.currentUser
        val nome = usuario?.displayName?.takeIf { it.isNotBlank() }
            ?: usuario?.email?.substringBefore("@").orEmpty()
        return nome.trim().substringBefore(" ").replaceFirstChar { it.uppercase() }
    }

    /** Nome exibido na lista de acessos: nome da conta, e-mail ou o tipo de acesso. */
    private fun nomeParaMembro(papel: String): String {
        val usuario = auth.currentUser
        return usuario?.displayName?.takeIf { it.isNotBlank() }
            ?: usuario?.email?.takeIf { it.isNotBlank() }
            ?: if (papel == Papel.IDOSO) "Celular do idoso" else "Conta sem nome"
    }

    // ============================================================
    // SESSÃO DO APARELHO DO IDOSO
    // ============================================================

    /**
     * Garante uma sessão Firebase no aparelho do idoso. Usa autenticação anônima,
     * que precisa estar habilitada no console do Firebase.
     */
    suspend fun garantirSessaoDoAparelho(): String {
        usuarioAutenticado()?.let { return it }
        val resultado = auth.signInAnonymously().await()
        return resultado.user?.uid ?: throw IllegalStateException("Não foi possível iniciar a sessão.")
    }

    /** Espera a ligação com o servidor por alguns segundos; sem ela, avisa em vez de travar. */
    private suspend fun exigirConexao(uid: String) {
        // Só ouvir ".info" não reabre uma ligação parada por inatividade; ouvir um dado real, sim.
        val apoio = db.getReference("vinculos").child(uid)
        val ouvinteApoio = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) = Unit
            override fun onCancelled(error: DatabaseError) = Unit
        }
        apoio.addValueEventListener(ouvinteApoio)
        try {
            withTimeoutOrNull(PRAZO_CONEXAO_MS) { conectado().first { it } } ?: throw SemConexaoException()
        } finally {
            apoio.removeEventListener(ouvinteApoio)
        }
    }

    private fun conectado(): Flow<Boolean> = callbackFlow {
        val ref = db.getReference(".info/connected")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(Boolean::class.java) == true)
            }
            override fun onCancelled(error: DatabaseError) {
                trySend(false)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /** Conta em uso, avisando também quando alguém sai ou entra. */
    private fun observarUid(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    // ============================================================
    // CADASTRO E VÍNCULO DE IDOSOS
    // ============================================================

    /**
     * Cria o registro de um idoso tendo a conta atual como primeiro membro.
     * Usado pelo responsável ("Adicionar idoso") e pelo próprio idoso no cadastro.
     */
    suspend fun criarIdoso(nome: String, papelCriador: String): PerfilIdosoVinculado {
        require(papelCriador == Papel.RESPONSAVEL || papelCriador == Papel.IDOSO)
        val nomeLimpo = nome.trim()
        require(nomeLimpo.isNotBlank()) { "Informe o nome do idoso." }

        val uid = exigirUsuario()
        // Sem internet a gravação ficaria na fila: a pessoa tentaria de novo e criaria dois cadastros.
        exigirConexao(uid)
        val ref = db.getReference("usuarios").push()
        val idosoId = ref.key ?: throw IllegalStateException("Falha ao gerar o identificador.")

        val dados = mapOf(
            "nome" to nomeLimpo,
            "tipo" to "idoso",
            "cadastroCompleto" to false,
            "emailResponsavel" to if (papelCriador == Papel.RESPONSAVEL) auth.currentUser?.email.orEmpty() else "",
            "criadoEm" to ServerValue.TIMESTAMP,
            "membros" to mapOf(
                uid to mapOf(
                    "papel" to papelCriador,
                    "nome" to nomeParaMembro(papelCriador),
                    "desde" to ServerValue.TIMESTAMP
                )
            )
        )

        // O servidor aplica na ordem de envio; mandar as duas juntas corta uma ida e volta.
        val cadastro = ref.setValue(dados)
        val vinculo = db.getReference("vinculos").child(uid).child(idosoId).setValue(papelCriador)
        cadastro.await()
        vinculo.await()

        return PerfilIdosoVinculado(id = idosoId, nome = nomeLimpo, tipo = "idoso")
    }

    /** Gera um código de uso único para outra pessoa ou aparelho entrar como [papel]. */
    suspend fun gerarCodigo(idosoId: String, papel: String): String {
        require(papel in Papel.todos)
        val uid = exigirUsuario()

        repeat(5) {
            val codigo = CodigoAcesso.gerar()
            val dados = mapOf(
                "idosoId" to idosoId,
                "papel" to papel,
                "criadoPor" to uid,
                "criadoEm" to ServerValue.TIMESTAMP
            )
            try {
                db.getReference("codigos_acesso").child(codigo).setValue(dados).await()
                return codigo
            } catch (e: Exception) {
                // Colisão de código (já existe) é negada pelas regras; tenta outro.
                if (it == 4) throw e
            }
        }
        throw IllegalStateException("Não foi possível gerar o código.")
    }

    /**
     * Apaga o cadastro e tudo que pertence ao idoso, para todos. Só o responsável pode.
     * É uma gravação única: ou some tudo, ou não muda nada.
     */
    suspend fun apagarIdoso(idosoId: String) {
        val uid = exigirUsuario()
        require(idosoId.isNotBlank()) { "Identificador do idoso não informado." }
        exigirConexao(uid)
        db.reference.updateChildren(
            mapOf<String, Any?>(
                "documentos_paginas/$idosoId" to null,
                "documentos/$idosoId" to null,
                "localizacoes/$idosoId" to null,
                "emergencias/$idosoId" to null,
                "usuarios/$idosoId" to null,
                "vinculos/$uid/$idosoId" to null
            )
        ).await()
    }

    /**
     * Usa um código de acesso: torna a conta atual membro do idoso com o papel do
     * código, cria o vínculo e apaga o código. Retorna o perfil do idoso.
     */
    suspend fun resgatarCodigo(codigoDigitado: String, papelEsperado: String): PerfilIdosoVinculado {
        val codigo = CodigoAcesso.normalizar(codigoDigitado)
        if (!CodigoAcesso.valido(codigo)) {
            throw CodigoInvalidoException("O código precisa ter ${CodigoAcesso.TAMANHO} letras e números.")
        }

        val uid = exigirUsuario()
        exigirConexao(uid)
        val refCodigo = db.getReference("codigos_acesso").child(codigo)
        val snapshot = try {
            refCodigo.get().await()
        } catch (e: Exception) {
            val semPermissao = e.message?.contains("Permission denied", ignoreCase = true) == true
            throw CodigoInvalidoException(
                if (semPermissao) "O servidor recusou a consulta. Confira se as regras do Firebase estão publicadas."
                else "Não foi possível consultar o código. Confira a internet e tente de novo."
            )
        }

        val idosoId = snapshot.child("idosoId").getValue(String::class.java)
        val papel = snapshot.child("papel").getValue(String::class.java)
        val criadoEm = snapshot.child("criadoEm").getValue(Long::class.java) ?: 0L

        if (!snapshot.exists() || idosoId.isNullOrBlank()) {
            throw CodigoInvalidoException("Código não encontrado ou expirado.")
        }
        if (papel != papelEsperado) {
            throw CodigoInvalidoException("Este código não é para o perfil escolhido.")
        }
        if (System.currentTimeMillis() - criadoEm > CodigoAcesso.VALIDADE_MS) {
            throw CodigoInvalidoException("Este código expirou. Peça um novo.")
        }

        val acesso = refIdoso(idosoId).child("membros").child(uid).setValue(
            mapOf(
                "papel" to papel,
                "codigo" to codigo,
                "nome" to nomeParaMembro(papel),
                "desde" to ServerValue.TIMESTAMP
            )
        )
        val vinculo = db.getReference("vinculos").child(uid).child(idosoId).setValue(papel)
        acesso.await()
        vinculo.await()

        // O código é de uso único. Não vale esperar: se a remoção falhar, ele expira em 48 horas.
        refCodigo.removeValue()

        // Só o nome: o cadastro inteiro traz lembretes e histórico e demora mais para chegar.
        val nome = runCatching { refIdoso(idosoId).child("nome").get().await().getValue(String::class.java) }.getOrNull().orEmpty()
        return PerfilIdosoVinculado(id = idosoId, nome = nome, tipo = "idoso")
    }

    /** Remove o vínculo da conta atual com o idoso. */
    suspend fun desvincular(idosoId: String) {
        val uid = exigirUsuario()
        db.getReference("vinculos").child(uid).child(idosoId).removeValue().await()
        refIdoso(idosoId).child("membros").child(uid).removeValue().await()
    }

    /** Lista em tempo real quem tem acesso ao idoso (responsáveis, cuidadores e aparelhos). */
    fun observarMembros(idosoId: String): Flow<List<Membro>> = callbackFlow {
        val uidAtual = usuarioAutenticado()
        if (idosoId.isBlank() || uidAtual == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val ref = refIdoso(idosoId).child("membros")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val lista = snapshot.children.map { doc ->
                    val uid = doc.key.orEmpty()
                    val papel = doc.child("papel").getValue(String::class.java).orEmpty()
                    Membro(
                        uid = uid,
                        papel = papel,
                        nome = doc.child("nome").getValue(String::class.java).orEmpty(),
                        desde = doc.child("desde").getValue(Long::class.java) ?: 0L,
                        ehVoce = uid == uidAtual
                    )
                }.sortedWith(compareBy({ ordemPapel(it.papel) }, { it.desde }))
                trySend(lista)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /**
     * Remove o acesso de outra pessoa ou aparelho. Só o responsável pode fazer isso
     * (regra em `database.rules.json`). O vínculo da pessoa removida é apagado pelo
     * próprio app dela quando perde a permissão de leitura.
     */
    suspend fun removerMembro(idosoId: String, uid: String) {
        if (idosoId.isBlank() || uid.isBlank()) return
        if (uid == usuarioAutenticado()) {
            desvincular(idosoId)
        } else {
            refIdoso(idosoId).child("membros").child(uid).removeValue().await()
        }
    }

    /** Emite `false` quando este aparelho/conta perde o acesso ao idoso. */
    fun observarAcesso(idosoId: String): Flow<Boolean> = callbackFlow {
        val uid = usuarioAutenticado()
        if (idosoId.isBlank() || uid == null) {
            trySend(false)
            close()
            return@callbackFlow
        }
        val ref = refIdoso(idosoId).child("membros").child(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.exists())
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(false)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /**
     * Lista em tempo real os idosos vinculados à conta em uso; `null` enquanto carrega.
     * Recomeça quando a conta muda: antes, sair e entrar de novo deixava a lista vazia.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observarIdososVinculados(): Flow<List<PerfilIdosoVinculado>?> =
        observarUid().distinctUntilChanged().flatMapLatest { uid ->
            if (uid == null) flowOf(emptyList())
            else idososDaConta(uid).map<List<PerfilIdosoVinculado>, List<PerfilIdosoVinculado>?> { it }.onStart { emit(null) }.catch { emit(emptyList()) }
        }

    private fun idososDaConta(uid: String): Flow<List<PerfilIdosoVinculado>> = callbackFlow {
        val perfis = linkedMapOf<String, PerfilIdosoVinculado>()
        val listenersPerfil = mutableMapOf<String, ValueEventListener>()
        val respondidos = mutableSetOf<String>()

        fun emitir() {
            // Lista pela metade faria a tela trocar de pessoa enquanto carrega.
            if (respondidos.containsAll(listenersPerfil.keys)) trySend(perfis.values.sortedBy { it.nome.lowercase() })
        }

        fun pararDeObservar(id: String) {
            listenersPerfil.remove(id)?.let { refIdoso(id).removeEventListener(it) }
            perfis.remove(id)
            respondidos.remove(id)
        }

        val refVinculos = db.getReference("vinculos").child(uid)
        val listenerVinculos = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val ids = snapshot.children.mapNotNull { it.key }.toSet()

                (listenersPerfil.keys - ids).forEach { pararDeObservar(it) }

                (ids - listenersPerfil.keys).forEach { id ->
                    val listener = object : ValueEventListener {
                        override fun onDataChange(perfil: DataSnapshot) {
                            respondidos += id
                            if (perfil.exists()) perfis[id] = mapearIdoso(perfil) else perfis.remove(id)
                            emitir()
                        }

                        override fun onCancelled(error: DatabaseError) {
                            // Sem permissão: o acesso foi removido pelo responsável.
                            // Apaga o vínculo órfão para o idoso sumir da lista.
                            respondidos += id
                            perfis.remove(id)
                            if (error.code == DatabaseError.PERMISSION_DENIED) {
                                db.getReference("vinculos").child(uid).child(id).removeValue()
                            }
                            emitir()
                        }
                    }
                    listenersPerfil[id] = listener
                    refIdoso(id).addValueEventListener(listener)
                }

                emitir()
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        refVinculos.addValueEventListener(listenerVinculos)
        awaitClose {
            refVinculos.removeEventListener(listenerVinculos)
            listenersPerfil.keys.toList().forEach { pararDeObservar(it) }
        }
    }

    /** Leitura única dos idosos vinculados, usada pelo serviço de monitoramento. */
    suspend fun listarIdososVinculados(): List<PerfilIdosoVinculado> {
        val uid = usuarioAutenticado() ?: return emptyList()
        val ids = db.getReference("vinculos").child(uid).get().await().children.mapNotNull { it.key }
        return ids.mapNotNull { id ->
            runCatching { refIdoso(id).get().await() }.getOrNull()
                ?.takeIf { it.exists() }
                ?.let { mapearIdoso(it) }
        }
    }

    fun atualizarFichaCompletaIdoso(
        idosoId: String,
        idade: String,
        tipoSanguineo: String,
        condicoesMedicas: String,
        alergias: String,
        medicamentos: String,
        endereco: String,
        telefone: String,
        nome: String? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (idosoId.isBlank()) {
            onError("Identificador do idoso não informado.")
            return
        }

        if (usuarioAutenticado() == null) {
            onError("É necessário estar autenticado para atualizar a ficha.")
            return
        }

        val atualizacoes = mutableMapOf<String, Any>(
            "idade" to idade.trim(),
            "tipoSanguineo" to tipoSanguineo.trim(),
            "condicoesMedicas" to condicoesMedicas.trim(),
            "alergias" to alergias.trim(),
            "medicamentos" to medicamentos.trim(),
            "endereco" to endereco.trim(),
            "telefone" to telefone.trim(),
            "cadastroCompleto" to true
        )
        nome?.trim()?.takeIf { it.isNotBlank() }?.let { atualizacoes["nome"] = it }

        refIdoso(idosoId)
            .updateChildren(atualizacoes)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onError(it.localizedMessage ?: "Erro desconhecido") }
    }

    private fun mapearIdoso(doc: DataSnapshot): PerfilIdosoVinculado {
        return PerfilIdosoVinculado(
            id = doc.key ?: "",
            nome = doc.child("nome").getValue(String::class.java) ?: "",
            email = doc.child("emailResponsavel").getValue(String::class.java) ?: "",
            telefone = doc.child("telefone").getValue(String::class.java) ?: "",
            tipo = "idoso",
            idade = doc.child("idade").getValue(String::class.java) ?: "",
            tipoSanguineo = doc.child("tipoSanguineo").getValue(String::class.java) ?: "",
            condicoesMedicas = doc.child("condicoesMedicas").getValue(String::class.java) ?: "",
            alergias = doc.child("alergias").getValue(String::class.java) ?: "",
            medicamentos = doc.child("medicamentos").getValue(String::class.java) ?: "",
            endereco = doc.child("endereco").getValue(String::class.java) ?: "",
            cadastroCompleto = doc.child("cadastroCompleto").getValue(Boolean::class.java) ?: false,
            area = lerArea(doc.child("area")),
            controles = doc.child("controles").let {
                Controles(
                    jogos = it.child("jogos").getValue(Boolean::class.java) ?: true,
                    editarContatos = it.child("editarContatos").getValue(Boolean::class.java) ?: true,
                    editarLembretes = it.child("editarLembretes").getValue(Boolean::class.java) ?: true
                )
            }
        )
    }

    // ============================================================
    // RANKING DOS JOGOS
    // ============================================================

    fun observarRanking(): Flow<List<Jogador>> = callbackFlow {
        val ref = db.getReference("ranking_idosos")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val lista = snapshot.children.mapNotNull { doc ->
                    doc.getValue(Jogador::class.java)?.copy(uid = doc.key ?: "")
                }.sortedByDescending { it.pontos }.take(20)
                trySend(lista)
            }
            override fun onCancelled(error: DatabaseError) { close(error.toException()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun adicionarPontos(pontosGanhos: Int, nomeJogador: String) {
        val uid = usuarioAutenticado() ?: return
        if (pontosGanhos <= 0) return

        try {
            val ref = db.getReference("ranking_idosos").child(uid)
            val snapshot = ref.get().await()
            val atual = snapshot.getValue(Jogador::class.java)
            val novosPontos = (atual?.pontos ?: 0) + pontosGanhos
            val nome = nomeJogador.trim().ifBlank { "Jogador" }.take(40)
            ref.setValue(mapOf("nome" to nome, "avatar" to "🌟", "pontos" to novosPontos)).await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ============================================================
    // LEMBRETES (SEMPRE POR IDOSO)
    // ============================================================

    fun observarLembretesPorIdoso(idosoId: String): Flow<List<Lembrete>> = callbackFlow {
        if (idosoId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val ref = refIdoso(idosoId).child("lembretes")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val hoje = diaAtual()
                val lista = snapshot.children.mapNotNull { doc ->
                    doc.getValue(Lembrete::class.java)?.let { bruto ->
                        // "Concluído" vale só para o dia em que foi marcado.
                        bruto.copy(id = doc.key ?: "", concluido = bruto.concluido && bruto.concluidoEm == hoje)
                    }
                }.sortedBy { it.horario }
                trySend(lista)
            }
            override fun onCancelled(error: DatabaseError) {
                // Não emite lista vazia: isso apagaria os alarmes já agendados.
                close()
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /** Cria o lembrete ou, se já tiver id, grava as alterações sem perder o "feito" de hoje. */
    suspend fun salvarLembrete(idosoId: String, lembrete: Lembrete) {
        require(idosoId.isNotBlank() && lembrete.titulo.isNotBlank())
        val dados = mapOf(
            "titulo" to lembrete.titulo.trim(),
            "horario" to lembrete.horario,
            "categoria" to lembrete.categoria,
            "repeticao" to lembrete.repeticao,
            "dias" to lembrete.dias,
            "data" to lembrete.data,
            "falar" to lembrete.falar,
            "alteradoEm" to System.currentTimeMillis()
        )
        val lista = refIdoso(idosoId).child("lembretes")
        if (lembrete.id.isBlank()) {
            lista.push().setValue(dados + ("concluido" to false)).await()
        } else {
            lista.child(lembrete.id).updateChildren(dados).await()
        }
    }

    /** Marca o lembrete e, na mesma gravação, atualiza o histórico do dia. */
    suspend fun marcarLembrete(idosoId: String, lembrete: Lembrete, feito: Boolean, por: String) {
        if (idosoId.isBlank() || lembrete.id.isBlank()) return
        val raiz = "lembretes/${lembrete.id}"
        val quem = por.trim().take(60)
        val hora = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date())
        refIdoso(idosoId).updateChildren(
            mapOf(
                "$raiz/concluido" to feito,
                "$raiz/concluidoEm" to diaAtual(),
                "$raiz/concluidoPor" to if (feito) quem else "",
                "$raiz/concluidoHora" to if (feito) hora else "",
                "historico/${diaAtual()}/${lembrete.id}" to if (!feito) null else mapOf(
                    "titulo" to lembrete.titulo, "horario" to lembrete.horario, "hora" to hora, "por" to quem
                )
            )
        ).await()
    }

    /** Lembrete como está no banco, sem descartar o "feito" de outro dia; null se foi apagado. */
    suspend fun lerLembrete(idosoId: String, lembreteId: String): Lembrete? =
        refIdoso(idosoId).child("lembretes").child(lembreteId).get().await()
            .getValue(Lembrete::class.java)?.copy(id = lembreteId)

    suspend fun excluirLembretePorIdoso(idosoId: String, lembreteId: String) {
        if (idosoId.isBlank() || lembreteId.isBlank()) return
        refIdoso(idosoId).child("lembretes").child(lembreteId).removeValue().await()
    }

    // ============================================================
    // HISTÓRICO, CONTROLES E DOCUMENTOS
    // ============================================================

    /** Últimos dias com algum cuidado confirmado, do mais recente para o mais antigo. */
    fun observarHistorico(idosoId: String, dias: Int = 14): Flow<List<DiaDeCuidados>> = callbackFlow {
        if (idosoId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val ref = refIdoso(idosoId).child("historico").orderByKey().limitToLast(dias)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(
                    snapshot.children.map { dia ->
                        DiaDeCuidados(dia.key.orEmpty(), dia.children.mapNotNull { it.getValue(CuidadoFeito::class.java) }.sortedBy { it.hora })
                    }.reversed()
                )
            }
            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun salvarControles(idosoId: String, c: Controles) {
        require(idosoId.isNotBlank())
        refIdoso(idosoId).child("controles").setValue(
            mapOf("jogos" to c.jogos, "editarContatos" to c.editarContatos, "editarLembretes" to c.editarLembretes)
        ).await()
    }

    /**
     * Os documentos ficam fora de `usuarios/{id}` porque a ficha é observada em tempo real:
     * lá dentro, cada abertura do app baixaria todas as imagens.
     */
    fun observarDocumentos(idosoId: String): Flow<List<Documento>?> = callbackFlow {
        if (idosoId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val ref = db.getReference("documentos").child(idosoId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(
                    snapshot.children.mapNotNull { it.getValue(Documento::class.java)?.copy(id = it.key.orEmpty()) }
                        .sortedByDescending { it.em }
                )
            }
            override fun onCancelled(error: DatabaseError) {
                trySend(null)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /** [paginas] são imagens JPEG em Base64. O item só entra na lista depois das páginas. */
    suspend fun salvarDocumento(idosoId: String, documento: Documento, paginas: List<String>) {
        require(idosoId.isNotBlank() && documento.nome.isNotBlank() && paginas.isNotEmpty())
        val item = db.getReference("documentos").child(idosoId).push()
        val id = requireNotNull(item.key)
        val conteudo = db.getReference("documentos_paginas").child(idosoId).child(id)
        try {
            paginas.forEachIndexed { i, pagina -> conteudo.child("p$i").setValue(pagina).await() }
            item.setValue(
                mapOf(
                    "nome" to documento.nome.trim().take(80), "tipo" to documento.tipo, "em" to ServerValue.TIMESTAMP,
                    "por" to documento.por.take(60), "paginas" to paginas.size
                )
            ).await()
        } catch (e: Exception) {
            conteudo.removeValue()
            throw e
        }
    }

    suspend fun lerPaginas(idosoId: String, documento: Documento): List<String> {
        val conteudo = db.getReference("documentos_paginas").child(idosoId).child(documento.id).get().await()
        return (0 until documento.paginas).mapNotNull { conteudo.child("p$it").getValue(String::class.java) }
    }

    suspend fun excluirDocumento(idosoId: String, documentoId: String) {
        if (idosoId.isBlank() || documentoId.isBlank()) return
        db.getReference("documentos_paginas").child(idosoId).child(documentoId).removeValue().await()
        db.getReference("documentos").child(idosoId).child(documentoId).removeValue().await()
    }

    // ============================================================
    // ESQUECIMENTOS E ÁREA COMBINADA
    // ============================================================

    fun observarEsquecimentos(idosoId: String): Flow<List<Esquecimento>> = callbackFlow {
        if (idosoId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val ref = refIdoso(idosoId).child("esquecimentos").orderByChild("em").limitToLast(60)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(
                    snapshot.children.mapNotNull { it.getValue(Esquecimento::class.java)?.copy(id = it.key.orEmpty()) }
                        .sortedByDescending { it.em }
                )
            }
            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /** Com [Esquecimento.id], vários celulares que notarem o mesmo atraso gravam um registro só. */
    suspend fun registrarEsquecimento(idosoId: String, registro: Esquecimento) {
        require(idosoId.isNotBlank() && registro.texto.isNotBlank())
        val lista = refIdoso(idosoId).child("esquecimentos")
        val ref = if (registro.id.isBlank()) lista.push() else lista.child(registro.id)
        ref.setValue(
            mapOf(
                "tipo" to registro.tipo, "texto" to registro.texto.trim().take(200), "em" to registro.em,
                "por" to registro.por.take(60), "automatico" to registro.automatico
            )
        ).await()
    }

    suspend fun excluirEsquecimento(idosoId: String, id: String) {
        if (idosoId.isBlank() || id.isBlank()) return
        refIdoso(idosoId).child("esquecimentos").child(id).removeValue().await()
    }

    /** `null` desliga o aviso de saída da área. */
    suspend fun salvarArea(idosoId: String, area: AreaSegura?) {
        require(idosoId.isNotBlank())
        refIdoso(idosoId).child("area").setValue(
            area?.let { mapOf("latitude" to it.latitude, "longitude" to it.longitude, "raio" to it.raioMetros) }
        ).await()
    }

    private fun lerArea(doc: DataSnapshot): AreaSegura? {
        val lat = doc.child("latitude").getValue(Double::class.java) ?: return null
        val lng = doc.child("longitude").getValue(Double::class.java) ?: return null
        val raio = doc.child("raio").getValue(Int::class.java)?.takeIf { it > 0 } ?: return null
        return AreaSegura(lat, lng, raio)
    }

    // ============================================================
    // CONTATOS E LOCALIZAÇÃO
    // ============================================================

    fun observarContatos(idosoId: String): Flow<List<Contato>> = callbackFlow {
        if (idosoId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val ref = refIdoso(idosoId).child("contatos")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.children.mapNotNull { it.getValue(Contato::class.java)?.copy(id = it.key.orEmpty()) })
            }
            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun salvarContato(idosoId: String, contato: Contato) {
        require(idosoId.isNotBlank()) { "Nenhum idoso identificado." }
        refIdoso(idosoId).child("contatos").push().setValue(
            mapOf("nome" to contato.nome.trim(), "parentesco" to contato.parentesco, "telefone" to contato.telefone.trim())
        ).await()
    }

    suspend fun excluirContato(idosoId: String, contatoId: String) {
        if (idosoId.isBlank() || contatoId.isBlank()) return
        refIdoso(idosoId).child("contatos").child(contatoId).removeValue().await()
    }

    /** Dados do idoso em tempo real; `null` se o acesso for negado ou o registro não existir. */
    fun observarIdoso(idosoId: String): Flow<PerfilIdosoVinculado?> = callbackFlow {
        if (idosoId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val ref = refIdoso(idosoId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(if (snapshot.exists()) mapearIdoso(snapshot) else null)
            }
            override fun onCancelled(error: DatabaseError) {
                trySend(null)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observarPosicao(idosoId: String): Flow<Posicao?> = callbackFlow {
        if (idosoId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val ref = db.getReference("localizacoes").child(idosoId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val lat = snapshot.child("latitude").getValue(Double::class.java)
                val lng = snapshot.child("longitude").getValue(Double::class.java)
                trySend(
                    if (lat == null || lng == null) null else Posicao(
                        latitude = lat,
                        longitude = lng,
                        precisao = snapshot.child("precisao").getValue(Double::class.java),
                        timestamp = snapshot.child("timestamp").getValue(Long::class.java) ?: 0L
                    )
                )
            }
            override fun onCancelled(error: DatabaseError) {
                trySend(null)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /** Apaga a última posição quando o idoso para de compartilhar. */
    fun apagarPosicao(idosoId: String) {
        if (idosoId.isBlank()) return
        db.getReference("localizacoes").child(idosoId).removeValue()
    }

    // ============================================================
    // EMERGÊNCIA EM TEMPO REAL (FONTE ÚNICA: emergencias/{idosoId})
    // ============================================================

    /** Aciona o alerta. Coordenadas ausentes ficam nulas — nunca 0,0. */
    fun dispararEmergencia(
        idosoId: String,
        nomeIdoso: String,
        latitude: Double?,
        longitude: Double?,
        motivo: String = "",
        onResultado: (Boolean) -> Unit = {}
    ) {
        if (idosoId.isBlank()) {
            onResultado(false)
            return
        }

        val alerta = hashMapOf<String, Any?>(
            "ativo" to true,
            "idosoId" to idosoId,
            "nomeIdoso" to nomeIdoso,
            "latitude" to latitude,
            "longitude" to longitude,
            "acionadoPor" to usuarioAutenticado(),
            "motivo" to motivo.ifBlank { null },
            "timestamp" to ServerValue.TIMESTAMP
        )

        db.getReference("emergencias").child(idosoId)
            .setValue(alerta)
            .addOnSuccessListener { onResultado(true) }
            .addOnFailureListener { onResultado(false) }
    }

    /** Atualiza só a posição de um alerta que já está ativo. */
    fun atualizarLocalizacaoEmergencia(idosoId: String, latitude: Double, longitude: Double) {
        if (idosoId.isBlank()) return
        db.getReference("emergencias").child(idosoId).updateChildren(
            mapOf("latitude" to latitude, "longitude" to longitude)
        )
    }

    /** Avisa ao idoso e aos demais que esta conta já está cuidando do pedido. */
    fun atenderEmergencia(idosoId: String, onResultado: (Boolean) -> Unit = {}) {
        val uid = usuarioAutenticado()
        if (idosoId.isBlank() || uid == null) {
            onResultado(false)
            return
        }
        db.getReference("emergencias").child(idosoId).child("atendentes").child(uid)
            .setValue(mapOf("nome" to nomeDaConta().ifBlank { "Responsável" }, "em" to ServerValue.TIMESTAMP))
            .addOnSuccessListener { onResultado(true) }
            .addOnFailureListener { onResultado(false) }
    }

    fun encerrarEmergencia(idosoId: String) {
        if (idosoId.isBlank()) return
        db.getReference("emergencias").child(idosoId).updateChildren(
            mapOf(
                "ativo" to false,
                "encerradoPor" to usuarioAutenticado(),
                "encerradoEm" to ServerValue.TIMESTAMP
            )
        )
    }

    fun observarEmergencia(idosoId: String): Flow<EstadoEmergencia> = callbackFlow {
        if (idosoId.isBlank()) {
            trySend(EstadoEmergencia())
            close()
            return@callbackFlow
        }
        val ref = db.getReference("emergencias").child(idosoId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(lerEmergencia(snapshot))
            }
            override fun onCancelled(error: DatabaseError) {
                trySend(EstadoEmergencia())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    companion object {
        fun ordemPapel(papel: String): Int = when (papel) {
            Papel.RESPONSAVEL -> 0
            Papel.CUIDADOR -> 1
            Papel.IDOSO -> 2
            else -> 3
        }

        fun diaAtual(): String =
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

        fun lerEmergencia(snapshot: DataSnapshot): EstadoEmergencia = EstadoEmergencia(
            ativo = snapshot.child("ativo").getValue(Boolean::class.java) == true,
            nomeIdoso = snapshot.child("nomeIdoso").getValue(String::class.java).orEmpty(),
            latitude = snapshot.child("latitude").getValue(Double::class.java),
            longitude = snapshot.child("longitude").getValue(Double::class.java),
            timestamp = snapshot.child("timestamp").getValue(Long::class.java) ?: 0L,
            atendentes = snapshot.child("atendentes").children.associate {
                it.key.orEmpty() to it.child("nome").getValue(String::class.java).orEmpty()
            },
            motivo = snapshot.child("motivo").getValue(String::class.java).orEmpty()
        )
    }
}
