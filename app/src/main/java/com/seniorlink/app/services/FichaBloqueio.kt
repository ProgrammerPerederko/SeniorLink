package com.seniorlink.app.services

import android.content.Context
import androidx.core.content.edit
import com.seniorlink.app.data.PerfilIdosoVinculado
import org.json.JSONException
import org.json.JSONObject

/** Cópia local da ficha para abrir sem internet. O endereço fica de fora de propósito. */
object FichaBloqueio {
    private const val PREFS = "ficha_bloqueio"
    private const val CHAVE = "ficha"

    fun guardar(context: Context, p: PerfilIdosoVinculado) {
        val json = JSONObject().put("nome", p.nome).put("idade", p.idade).put("sangue", p.tipoSanguineo)
            .put("condicoes", p.condicoesMedicas).put("remedios", p.medicamentos).put("alergias", p.alergias)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(CHAVE, json.toString()) }
    }

    fun ler(context: Context): PerfilIdosoVinculado? = try {
        val o = JSONObject(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(CHAVE, null).orEmpty())
        PerfilIdosoVinculado(
            nome = o.optString("nome"), idade = o.optString("idade"), tipoSanguineo = o.optString("sangue"),
            condicoesMedicas = o.optString("condicoes"), medicamentos = o.optString("remedios"), alergias = o.optString("alergias")
        )
    } catch (_: JSONException) {
        null
    }

    fun apagar(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { clear() }
}
