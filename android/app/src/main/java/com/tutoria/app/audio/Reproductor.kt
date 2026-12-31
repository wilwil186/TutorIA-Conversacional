package com.tutoria.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class Reproductor {
    suspend fun reproducir(muestras: FloatArray, frecuencia: Int) = withContext(Dispatchers.IO) {
        if (muestras.isEmpty()) return@withContext
        val pista = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(frecuencia)
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(muestras.size * Float.SIZE_BYTES)
            .build()
        try {
            pista.write(muestras, 0, muestras.size, AudioTrack.WRITE_BLOCKING)
            pista.play()
            val limite = System.nanoTime() + (muestras.size * 1_000_000_000L / frecuencia) + 1_000_000_000L
            while (pista.playbackHeadPosition < muestras.size && System.nanoTime() < limite) delay(30)
        } finally {
            pista.release()
        }
    }
}
