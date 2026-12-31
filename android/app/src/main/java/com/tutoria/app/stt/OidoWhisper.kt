package com.tutoria.app.stt

import android.content.res.AssetManager
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import com.k2fsa.sherpa.onnx.SileroVadModelConfig
import com.k2fsa.sherpa.onnx.Vad
import com.k2fsa.sherpa.onnx.VadModelConfig
import com.tutoria.app.audio.FuenteAudio
import com.tutoria.app.audio.Microfono
import com.tutoria.app.dominio.Idioma
import com.tutoria.app.llm.Analizador
import java.io.File
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class OidoWhisper(
    private val assets: AssetManager,
    private val carpeta: () -> File,
    private val fuente: FuenteAudio
) : Oido {
    private val turno = Mutex()
    private var reconocedor: OfflineRecognizer? = null
    private var cargado: Idioma? = null

    @Volatile
    private var detener = false

    override suspend fun cargar(idioma: Idioma) = withContext(Dispatchers.Default) {
        turno.withLock {
            if (cargado != idioma) {
                reconocedor?.release()
                reconocedor = null
                cargado = null
                val base = carpeta()
                reconocedor = OfflineRecognizer(
                    null,
                    OfflineRecognizerConfig(
                        modelConfig = OfflineModelConfig(
                            whisper = OfflineWhisperModelConfig(
                                encoder = File(base, "base-encoder.int8.onnx").path,
                                decoder = File(base, "base-decoder.int8.onnx").path,
                                language = idioma.codigo,
                                task = "transcribe"
                            ),
                            tokens = File(base, "base-tokens.txt").path,
                            numThreads = 4
                        )
                    )
                )
                cargado = idioma
            }
        }
    }

    override fun terminar() {
        detener = true
    }

    override suspend fun escuchar(silencioFinal: Float, alCambiarVolumen: (Float) -> Unit): FloatArray? =
        withContext(Dispatchers.Default) {
            detener = false
            val vad = Vad(
                assets,
                VadModelConfig(
                    sileroVadModelConfig = SileroVadModelConfig(
                        model = "silero_vad.onnx",
                        threshold = 0.6f,
                        minSilenceDuration = silencioFinal,
                        minSpeechDuration = 0.3f,
                        windowSize = Microfono.BLOQUE,
                        maxSpeechDuration = MAXIMO_SEGUNDOS
                    ),
                    sampleRate = Microfono.FRECUENCIA
                )
            )
            try {
                val grabado = ArrayList<FloatArray>()
                var huboVoz = false
                fuente.bloques().takeWhile { bloque ->
                    grabado += bloque
                    vad.acceptWaveform(bloque)
                    huboVoz = huboVoz || vad.isSpeechDetected()
                    alCambiarVolumen(volumen(bloque))
                    val segundos = grabado.size * Microfono.BLOQUE / Microfono.FRECUENCIA.toFloat()
                    val sinVoz = !huboVoz && segundos > ESPERA_SEGUNDOS
                    !(detener || !vad.empty() || sinVoz || segundos > MAXIMO_SEGUNDOS + ESPERA_SEGUNDOS)
                }.collect {}
                vad.flush()
                if (vad.empty()) null else recortar(grabado, vad)
            } finally {
                vad.release()
                alCambiarVolumen(0f)
            }
        }

    override suspend fun transcribir(muestras: FloatArray): String = withContext(Dispatchers.Default) {
        turno.withLock {
            val activo = checkNotNull(reconocedor) { "El reconocedor no está cargado" }
            val flujo = activo.createStream()
            try {
                flujo.acceptWaveform(muestras, Microfono.FRECUENCIA)
                activo.decode(flujo)
                Analizador.limpiarTranscripcion(activo.getResult(flujo).text)
            } finally {
                flujo.release()
            }
        }
    }

    private fun recortar(grabado: List<FloatArray>, vad: Vad): FloatArray {
        val inicio = vad.front().start.toInt()
        var fin = inicio
        while (!vad.empty()) {
            val segmento = vad.front()
            fin = segmento.start.toInt() + segmento.samples.size
            vad.pop()
        }
        val total = grabado.size * Microfono.BLOQUE
        val desde = (inicio - MARGEN).coerceAtLeast(0)
        val hasta = (fin + MARGEN / 2).coerceAtMost(total)
            .coerceAtMost(desde + (MAXIMO_SEGUNDOS * Microfono.FRECUENCIA).toInt())
        return FloatArray((hasta - desde).coerceAtLeast(0)) {
            val posicion = desde + it
            grabado[posicion / Microfono.BLOQUE][posicion % Microfono.BLOQUE]
        }
    }

    private fun volumen(bloque: FloatArray): Float =
        (sqrt(bloque.sumOf { (it * it).toDouble() } / bloque.size).toFloat() * 8f).coerceIn(0f, 1f)

    private companion object {
        const val MAXIMO_SEGUNDOS = 28f
        const val ESPERA_SEGUNDOS = 12f
        const val MARGEN = Microfono.FRECUENCIA / 2
    }
}
