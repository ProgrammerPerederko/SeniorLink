package com.seniorlink.app.model

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

/** Preferências de acessibilidade, guardadas no aparelho. */
object SeniorLinkPrefs {
    private const val PREFS_NAME = "seniorlink_prefs"
    private const val KEY_ESCALA_FONTE = "escala_fonte"
    private const val KEY_ALTO_CONTRASTE = "alto_contraste"
    private const val KEY_LEITURA_VOZ = "leitura_voz_ativa"

    private var prefsContext: Context? = null

    private var _escalaFonte by mutableFloatStateOf(1.0f)
    var escalaFonte: Float
        get() = _escalaFonte
        set(value) {
            _escalaFonte = value
            prefsContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit { putFloat(KEY_ESCALA_FONTE, value) }
        }

    private var _altoContraste by mutableStateOf(false)
    var altoContraste: Boolean
        get() = _altoContraste
        set(value) {
            _altoContraste = value
            prefsContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit { putBoolean(KEY_ALTO_CONTRASTE, value) }
        }

    private var _leituraVozAtiva by mutableStateOf(true)
    var leituraVozAtiva: Boolean
        get() = _leituraVozAtiva
        set(value) {
            _leituraVozAtiva = value
            prefsContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit { putBoolean(KEY_LEITURA_VOZ, value) }
        }

    fun inicializar(context: Context) {
        if (prefsContext != null) return

        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefsContext = appContext

        // Versões antigas guardavam 1,25 e 1,45; as opções atuais são 1,15 e 1,3.
        val salva = prefs.getFloat(KEY_ESCALA_FONTE, 1.0f)
        _escalaFonte = if (salva >= 1.28f) 1.3f else if (salva > 1.05f) 1.15f else 1f
        _altoContraste = prefs.getBoolean(KEY_ALTO_CONTRASTE, false)
        _leituraVozAtiva = prefs.getBoolean(KEY_LEITURA_VOZ, true)
    }
}
