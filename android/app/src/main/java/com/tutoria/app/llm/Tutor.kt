package com.tutoria.app.llm

import com.tutoria.app.dominio.CierreSesion
import com.tutoria.app.dominio.Correccion
import com.tutoria.app.dominio.Intercambio
import com.tutoria.app.memoria.Preferencias
import java.io.IOException
import kotlinx.coroutines.CancellationException

data class Turno(val respuesta: String, val correccion: Correccion?)

class Tutor(private val cliente: ClienteQwen) {
    private lateinit var preferencias: Preferencias
    private var recuerdos: List<String> = emptyList()
    private val historial = mutableListOf<Intercambio>()

    val intercambios: List<Intercambio> get() = historial.toList()

    fun empezar(nuevas: Preferencias, conocidos: List<String>) {
        preferencias = nuevas
        recuerdos = conocidos
        historial.clear()
    }

    suspend fun responder(texto: String): Turno {
        val instruccion = Instrucciones.conversar(
            preferencias.idioma, preferencias.nivel, preferencias.escenario, recuerdos
        )
        val espacio = ClienteQwen.MAXIMO_CARACTERES - instruccion.length - texto.length
        if (espacio < 0) throw IOException("Eso fue muy largo para el tutor. Dilo en partes más cortas.")
        val apertura = MensajeLlm("assistant", preferencias.escenario.apertura(preferencias.idioma))
        val previos = listOf(apertura) + historial.flatMap {
            listOf(MensajeLlm("user", it.alumno), MensajeLlm("assistant", it.tutor))
        }
        val salida = cliente.pedir(instruccion, recientes(previos, espacio) + MensajeLlm("user", texto))
        val respuesta = Analizador.respuesta(salida)
            ?: throw IOException("El tutor respondió algo que no entendí. Inténtalo otra vez.")
        historial += Intercambio(texto, respuesta)
        val correccion = if (Analizador.palabras(texto).size < 2) null else Analizador.correccion(texto, salida)
        return Turno(respuesta, correccion)
    }

    suspend fun cerrar(): CierreSesion? {
        if (historial.isEmpty()) return null
        val instruccion = Instrucciones.cerrar()
        val charla = Instrucciones.transcripcion(historial)
            .takeLast(ClienteQwen.MAXIMO_CARACTERES - instruccion.length)
        return try {
            Analizador.cierre(cliente.pedir(instruccion, listOf(MensajeLlm("user", charla))))
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            null
        }
    }

    companion object {
        fun recientes(mensajes: List<MensajeLlm>, espacio: Int): List<MensajeLlm> {
            var libre = espacio
            return mensajes.takeLastWhile {
                libre -= it.texto.length
                libre >= 0
            }
        }
    }
}
