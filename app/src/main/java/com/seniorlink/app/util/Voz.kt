package com.seniorlink.app.util

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Leitura em voz alta em português. Se o aparelho não tiver a voz, simplesmente não fala. */
class Voz(context: Context, private val comoAlarme: Boolean = false) {

    private var pronta = false
    private var pendente: String? = null
    private var aoTerminar: (() -> Unit)? = null
    private var motor: TextToSpeech? = null

    init {
        motor = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) configurar()
        }
    }

    private fun configurar() {
        val tts = motor ?: return
        val resultado = tts.setLanguage(Locale.forLanguageTag("pt-BR"))
        pronta = resultado >= TextToSpeech.LANG_AVAILABLE
        tts.setSpeechRate(0.9f)
        if (comoAlarme) {
            tts.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) { aoTerminar?.invoke() }
            @Deprecated("Exigido pela classe base")
            override fun onError(id: String?) { aoTerminar?.invoke() }
        })
        pendente?.let { falar(it, aoTerminar) }
        pendente = null
    }

    fun falar(texto: String, aoTerminar: (() -> Unit)? = null) {
        this.aoTerminar = aoTerminar
        if (!pronta) {
            pendente = texto
            return
        }
        motor?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "seniorlink")
    }

    fun parar() {
        pendente = null
        motor?.stop()
    }

    fun encerrar() {
        motor?.stop()
        motor?.shutdown()
        motor = null
        pronta = false
    }
}
