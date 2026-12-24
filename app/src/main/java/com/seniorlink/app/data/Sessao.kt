package com.seniorlink.app.data

import android.content.Context
import androidx.core.content.edit

/** Perfis de uso do aplicativo. Os mesmos valores são validados nas Security Rules. */
object Papel {
    const val IDOSO = "idoso"
    const val RESPONSAVEL = "responsavel"
    const val CUIDADOR = "cuidador"

    val todos = setOf(IDOSO, RESPONSAVEL, CUIDADOR)
}

/**
 * Estado local da sessão: qual perfil está usando este aparelho e qual idoso
 * está selecionado. A autorização real é feita pelas Security Rules a partir
 * de `usuarios/{idosoId}/membros/{auth.uid}`; estes dados só guiam a navegação.
 */
object Sessao {
    private const val PREFS = "seniorlink_prefs"
    private const val KEY_PAPEL = "papel"
    private const val KEY_ID_IDOSO = "id_idoso"
    private const val KEY_NOME_IDOSO = "nome_idoso"
    private const val KEY_FICHA_BLOQUEIO = "ficha_no_bloqueio"
    private const val KEY_QUEDA = "detecta_queda"
    private const val KEY_COMPARTILHA = "compartilha_localizacao"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun papel(context: Context): String? =
        prefs(context).getString(KEY_PAPEL, null)?.takeIf { it in Papel.todos }

    fun salvarPapel(context: Context, papel: String) {
        prefs(context).edit { putString(KEY_PAPEL, papel) }
    }

    fun idosoId(context: Context): String =
        prefs(context).getString(KEY_ID_IDOSO, null)?.trim().orEmpty()

    fun nomeIdoso(context: Context): String =
        prefs(context).getString(KEY_NOME_IDOSO, null)?.trim().orEmpty()

    fun selecionarIdoso(context: Context, idosoId: String, nome: String) {
        prefs(context).edit {
            putString(KEY_ID_IDOSO, idosoId)
            putString(KEY_NOME_IDOSO, nome)
        }
    }

    /** O idoso decide se a família vê a posição no dia a dia; pedidos de ajuda sempre enviam. */
    fun compartilhaLocalizacao(context: Context): Boolean =
        prefs(context).getBoolean(KEY_COMPARTILHA, true)

    fun definirCompartilhamento(context: Context, ligado: Boolean) {
        prefs(context).edit { putBoolean(KEY_COMPARTILHA, ligado) }
    }

    /** Escolha do idoso: mostrar a ficha de emergência com o celular bloqueado. */
    fun fichaNoBloqueio(context: Context): Boolean = prefs(context).getBoolean(KEY_FICHA_BLOQUEIO, false)

    fun definirFichaNoBloqueio(context: Context, ligada: Boolean) {
        prefs(context).edit { putBoolean(KEY_FICHA_BLOQUEIO, ligada) }
    }

    /** Detecção de queda neste aparelho; gasta mais bateria, então começa desligada. */
    fun detectaQueda(context: Context): Boolean = prefs(context).getBoolean(KEY_QUEDA, false)

    fun definirDeteccaoDeQueda(context: Context, ligada: Boolean) {
        prefs(context).edit { putBoolean(KEY_QUEDA, ligada) }
    }

    /** Apaga os dados da sessão, preservando preferências como tamanho de fonte. */
    fun limpar(context: Context) {
        prefs(context).edit {
            remove(KEY_PAPEL)
            remove(KEY_ID_IDOSO)
            remove(KEY_NOME_IDOSO)
            remove(KEY_COMPARTILHA)
            remove(KEY_QUEDA)
            remove(KEY_FICHA_BLOQUEIO)
            remove("idoso_id")
            remove("email_responsavel")
        }
    }
}
