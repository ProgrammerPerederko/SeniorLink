package com.seniorlink.app.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager

/** Toque de alarme contínuo. Com [volumeMaximo], sobe o volume de alarme e devolve ao parar. */
class Sirene(context: Context, private val volumeMaximo: Boolean = false) {
    private val contexto = context.applicationContext
    private val audio = contexto.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var player: MediaPlayer? = null
    private var volumeAnterior: Int? = null

    fun tocar() {
        if (player != null) return
        try {
            if (volumeMaximo) {
                volumeAnterior = audio.getStreamVolume(AudioManager.STREAM_ALARM)
                audio.setStreamVolume(AudioManager.STREAM_ALARM, audio.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
            }
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
                )
                setDataSource(contexto, uri)
                isLooping = true
                setOnPreparedListener { it.start() }
                prepareAsync()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun parar() {
        runCatching { player?.release() }
        player = null
        volumeAnterior?.let { anterior -> runCatching { audio.setStreamVolume(AudioManager.STREAM_ALARM, anterior, 0) } }
        volumeAnterior = null
    }
}
