package com.tutoria.app.stt

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.tutoria.app.dominio.Idioma
import com.tutoria.app.dominio.Nivel
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class Oido(private val context: Context) {
    private var activo: SpeechRecognizer? = null

    suspend fun escuchar(
        idioma: Idioma,
        nivel: Nivel,
        alCambiarVolumen: (Float) -> Unit,
        alCallar: () -> Unit
    ): String = withContext(Dispatchers.Main) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            throw IOException("Este teléfono no reconoce la voz. Instala la app de Google o escribe.")
        }
        val reconocedor = SpeechRecognizer.createSpeechRecognizer(context)
        activo = reconocedor
        try {
            suspendCancellableCoroutine { continuacion ->
                reconocedor.setRecognitionListener(Escucha(continuacion, alCambiarVolumen, alCallar))
                reconocedor.startListening(peticion(idioma, nivel))
            }
        } finally {
            activo = null
            reconocedor.destroy()
            alCambiarVolumen(0f)
        }
    }

    fun terminar() {
        activo?.stopListening()
    }

    private fun peticion(idioma: Idioma, nivel: Nivel) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma.region)
        .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        .putExtra(
            RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
            (nivel.silencioFinal * 1000).toLong()
        )

    private class Escucha(
        private val continuacion: CancellableContinuation<String>,
        private val alCambiarVolumen: (Float) -> Unit,
        private val alCallar: () -> Unit
    ) : RecognitionListener {
        override fun onResults(results: Bundle?) = entregar(
            results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
        )

        override fun onError(error: Int) = when (error) {
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> entregar("")
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                fallar("No hay conexión para entender tu voz. Revisa tu internet.")
            else -> fallar("No pude usar el reconocimiento de voz (código $error). También puedes escribir.")
        }

        override fun onRmsChanged(rmsdB: Float) {
            if (continuacion.isActive) alCambiarVolumen((rmsdB / 10f).coerceIn(0f, 1f))
        }

        override fun onEndOfSpeech() {
            if (continuacion.isActive) alCallar()
        }

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onPartialResults(partialResults: Bundle?) = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit

        private fun entregar(texto: String) {
            if (continuacion.isActive) continuacion.resume(texto)
        }

        private fun fallar(mensaje: String) {
            if (continuacion.isActive) continuacion.resumeWithException(IOException(mensaje))
        }
    }
}
