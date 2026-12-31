package com.tutoria.app

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tutoria.app.audio.FuenteAudio
import com.tutoria.app.audio.Microfono
import com.tutoria.app.dominio.Escenario
import com.tutoria.app.dominio.Idioma
import com.tutoria.app.dominio.Intercambio
import com.tutoria.app.dominio.Nivel
import com.tutoria.app.llm.Analizador
import com.tutoria.app.memoria.Preferencias
import com.tutoria.app.modelos.Catalogo
import com.tutoria.app.stt.OidoWhisper
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CadenaCompletaTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as TutorApp

    @Test
    fun ingles() = recorrer(Idioma.INGLES, "She have two brothers and one sister.", "brothers")

    @Test
    fun espanol() = recorrer(Idioma.ESPANOL, "La problema es muy grande hoy.", "problema")

    private fun recorrer(idioma: Idioma, frase: String, esperada: String) = runBlocking {
        assumeTrue("Faltan los modelos en ${app.modelos.carpeta}", app.modelos.completos())
        val preferencias = Preferencias(idioma, Nivel.A2, Escenario.CHARLA)

        medir("cargar voz") { app.vozNeuronal.cargar(idioma) }
        val audio = medir("sintetizar") { app.vozNeuronal.sintetizar(frase, idioma, 1f) }
        Log.i(ETIQUETA, "factor de tiempo real ${audio.factorTiempoReal}")
        assertTrue(audio.muestras.size > audio.frecuencia)

        val oido = OidoWhisper(app.assets, { app.modelos.archivo(Catalogo.STT) }, Grabacion(audio.muestras, audio.frecuencia))
        medir("cargar oido") { oido.cargar(idioma) }
        val muestras = medir("escuchar") { oido.escuchar(1.2f) {} }
        assertNotNull(muestras)
        val texto = medir("transcribir") { oido.transcribir(muestras!!) }
        assertTrue(texto, esperada in Analizador.palabras(texto))

        medir("cargar tutor") { app.tutor.empezar(preferencias, listOf("Works in a hotel")) }
        val respuesta = medir("responder") { app.tutor.responder(texto).toList().joinToString("") }
        assertTrue(respuesta.isNotBlank())
        app.tutor.registrar(Intercambio(texto, Analizador.limpiar(respuesta)))
        val correccion = medir("corregir") { app.tutor.corregir(frase) }
        assertNotNull(correccion)
        val cierre = medir("cerrar") { app.tutor.cerrar() }
        assertNotNull(cierre)
    }

    private inline fun <T> medir(nombre: String, bloque: () -> T): T {
        val inicio = System.nanoTime()
        val resultado = bloque()
        Log.i(ETIQUETA, "$nombre ${(System.nanoTime() - inicio) / 1_000_000} ms: $resultado")
        return resultado
    }

    private class Grabacion(private val muestras: FloatArray, private val frecuencia: Int) : FuenteAudio {
        override fun bloques() = flow {
            val silencio = Microfono.FRECUENCIA / 2
            val voz = (muestras.size.toLong() * Microfono.FRECUENCIA / frecuencia).toInt()
            var posicion = 0
            while (posicion < silencio + voz + Microfono.FRECUENCIA * 3) {
                emit(FloatArray(Microfono.BLOQUE) {
                    val indice = posicion + it - silencio
                    if (indice in 0 until voz) muestras[(indice.toLong() * frecuencia / Microfono.FRECUENCIA).toInt()] else 0f
                })
                posicion += Microfono.BLOQUE
            }
        }
    }

    private companion object {
        const val ETIQUETA = "CadenaCompleta"
    }
}
