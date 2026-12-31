package com.tutoria.app.llm

import com.tutoria.app.dominio.CierreSesion
import com.tutoria.app.dominio.Correccion
import com.tutoria.app.dominio.Intercambio
import com.tutoria.app.memoria.Preferencias
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class Tutor(private val motor: MotorLlm) {
    private lateinit var preferencias: Preferencias
    private var recuerdos: List<String> = emptyList()
    private val historial = mutableListOf<Intercambio>()
    private var enContexto = 0
    private var abierta = false

    val intercambios: List<Intercambio> get() = historial.toList()

    suspend fun empezar(nuevas: Preferencias, conocidos: List<String>) {
        motor.cargar()
        preferencias = nuevas
        recuerdos = conocidos
        historial.clear()
        abrir()
        motor.prepararTarea(
            Instrucciones.corregir(nuevas.idioma),
            Instrucciones.ejemplosCorreccion(nuevas.idioma)
        )
    }

    fun responder(texto: String): Flow<String> = flow {
        if (!abierta) abrir()
        abierta = false
        emitAll(motor.responder(texto))
        abierta = true
    }

    suspend fun registrar(intercambio: Intercambio) {
        historial += intercambio
        enContexto++
        if (abierta && enContexto >= MAXIMO_EN_CONTEXTO) abrir()
    }

    fun registrarInterrumpido(intercambio: Intercambio) {
        historial += intercambio
        abierta = false
    }

    suspend fun corregir(texto: String): Correccion? {
        if (Analizador.palabras(texto).size < 2) return null
        return Analizador.correccion(texto, motor.ejecutarTarea(texto.lowercase().trimEnd('.', '!', '?')))
    }

    suspend fun cerrar(): CierreSesion? {
        if (historial.isEmpty()) return null
        abierta = false
        motor.cerrarCharla()
        return try {
            Analizador.cierre(
                motor.preguntar(Instrucciones.cerrar(), Instrucciones.transcripcion(historial.takeLast(12)))
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun abrir() {
        val recientes = historial.takeLast(CONSERVADOS)
        val anteriores = historial.dropLast(CONSERVADOS)
        val inicio = if (anteriores.isEmpty()) {
            listOf(Instrucciones.INICIO to preferencias.escenario.apertura(preferencias.idioma))
        } else {
            emptyList()
        }
        motor.abrirCharla(
            Instrucciones.conversar(
                preferencias.idioma,
                preferencias.nivel,
                preferencias.escenario,
                recuerdos,
                Analizador.resumenDeterminista(anteriores).takeIf { it.isNotBlank() }
            ),
            inicio + recientes.map { it.alumno to it.tutor }
        )
        enContexto = recientes.size
        abierta = true
    }

    private companion object {
        const val CONSERVADOS = 4
        const val MAXIMO_EN_CONTEXTO = 10
    }
}
