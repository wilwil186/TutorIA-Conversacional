package com.tutoria.app.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.tutoria.app.dominio.Idioma
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class Voz(private val context: Context) {
    private var servicio: TextToSpeech? = null

    suspend fun cargar(idioma: Idioma): Boolean = withContext(Dispatchers.Main) {
        val activo = servicio ?: conectar() ?: return@withContext false
        servicio = activo
        if (activo.setLanguage(Locale.forLanguageTag(idioma.region)) < TextToSpeech.LANG_AVAILABLE) {
            return@withContext false
        }
        runCatching {
            activo.voices.orEmpty()
                .filter {
                    it.locale.toLanguageTag() == idioma.region &&
                        TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features
                }
                .maxWithOrNull(compareBy({ it.quality }, { it.isNetworkConnectionRequired }, { it.name }))
                ?.let { activo.setVoice(it) }
        }
        true
    }

    suspend fun decir(texto: String, idioma: Idioma, velocidad: Float) {
        val activo = servicio ?: return
        suspendCancellableCoroutine { continuacion ->
            val id = UUID.randomUUID().toString()
            activo.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) = seguir(utteranceId)
                override fun onError(utteranceId: String?, errorCode: Int) = seguir(utteranceId)
                override fun onStop(utteranceId: String?, interrupted: Boolean) = seguir(utteranceId)

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) = seguir(utteranceId)

                private fun seguir(utteranceId: String?) {
                    if (utteranceId == id && continuacion.isActive) continuacion.resume(Unit)
                }
            })
            continuacion.invokeOnCancellation { activo.stop() }
            activo.setSpeechRate(velocidad)
            if (activo.speak(texto, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS &&
                continuacion.isActive
            ) {
                continuacion.resume(Unit)
            }
        }
    }

    private suspend fun conectar(): TextToSpeech? {
        val listo = CompletableDeferred<Boolean>()
        val nuevo = TextToSpeech(context) { listo.complete(it == TextToSpeech.SUCCESS) }
        return if (withTimeoutOrNull(5000) { listo.await() } == true) {
            nuevo
        } else {
            nuevo.shutdown()
            null
        }
    }
}
