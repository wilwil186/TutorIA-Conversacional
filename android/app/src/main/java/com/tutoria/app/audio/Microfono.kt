package com.tutoria.app.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive

interface FuenteAudio {
    fun bloques(): Flow<FloatArray>
}

class Microfono : FuenteAudio {
    @SuppressLint("MissingPermission")
    override fun bloques(): Flow<FloatArray> = flow {
        val minimo = AudioRecord.getMinBufferSize(
            FRECUENCIA, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        val grabadora = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            FRECUENCIA,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minimo, FRECUENCIA)
        )
        try {
            if (grabadora.state != AudioRecord.STATE_INITIALIZED) throw IOException("El micrófono no está disponible.")
            grabadora.startRecording()
            val bloque = ShortArray(BLOQUE)
            while (currentCoroutineContext().isActive) {
                val leidos = grabadora.read(bloque, 0, BLOQUE)
                if (leidos < 0) throw IOException("El micrófono dejó de responder.")
                if (leidos == BLOQUE) emit(FloatArray(BLOQUE) { bloque[it] / 32768f })
            }
        } finally {
            if (grabadora.recordingState == AudioRecord.RECORDSTATE_RECORDING) grabadora.stop()
            grabadora.release()
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        const val FRECUENCIA = 16000
        const val BLOQUE = 512
    }
}
