package com.tutoria.app.tts

import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig
import com.tutoria.app.audio.Reproductor
import com.tutoria.app.dominio.Idioma
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class VozSupertonic(private val carpeta: () -> File, private val reproductor: Reproductor) : Voz {
    class Audio(val muestras: FloatArray, val frecuencia: Int, val factorTiempoReal: Float)

    private val turno = Mutex()
    private var sintetizador: OfflineTts? = null

    override suspend fun cargar(idioma: Idioma): Boolean = withContext(Dispatchers.Default) {
        turno.withLock {
            if (sintetizador == null) {
                val base = carpeta()
                fun ruta(nombre: String) = File(base, nombre).path
                sintetizador = OfflineTts(
                    null,
                    OfflineTtsConfig(
                        model = OfflineTtsModelConfig(
                            supertonic = OfflineTtsSupertonicModelConfig(
                                durationPredictor = ruta("duration_predictor.int8.onnx"),
                                textEncoder = ruta("text_encoder.int8.onnx"),
                                vectorEstimator = ruta("vector_estimator.int8.onnx"),
                                vocoder = ruta("vocoder.int8.onnx"),
                                ttsJson = ruta("tts.json"),
                                unicodeIndexer = ruta("unicode_indexer.bin"),
                                voiceStyle = ruta("voice.bin")
                            ),
                            numThreads = 4
                        )
                    )
                )
            }
            true
        }
    }

    override suspend fun decir(texto: String, idioma: Idioma, velocidad: Float) {
        val audio = sintetizar(texto, idioma, velocidad)
        reproductor.reproducir(audio.muestras, audio.frecuencia)
    }

    suspend fun sintetizar(texto: String, idioma: Idioma, velocidad: Float): Audio =
        withContext(Dispatchers.Default) {
            turno.withLock {
                val inicio = System.nanoTime()
                val audio = checkNotNull(sintetizador) { "La voz no está cargada" }.generateWithConfig(
                    texto,
                    GenerationConfig(speed = velocidad, numSteps = PASOS, extra = mapOf("lang" to idioma.codigo))
                )
                val segundos = (System.nanoTime() - inicio) / 1e9f
                val duracion = audio.samples.size / audio.sampleRate.toFloat()
                Audio(audio.samples, audio.sampleRate, if (duracion > 0f) segundos / duracion else Float.MAX_VALUE)
            }
        }

    private companion object {
        const val PASOS = 5
    }
}
