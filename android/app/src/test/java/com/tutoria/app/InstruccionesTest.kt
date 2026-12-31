package com.tutoria.app

import com.tutoria.app.dominio.Escenario
import com.tutoria.app.dominio.Idioma
import com.tutoria.app.dominio.Nivel
import com.tutoria.app.llm.ClienteQwen
import com.tutoria.app.llm.Instrucciones
import com.tutoria.app.llm.MensajeLlm
import com.tutoria.app.llm.Tutor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InstruccionesTest {
    private val recuerdos = List(10) { "Works in a big hospital in the city number $it" }

    @Test
    fun siempreQuedaEspacioParaElAlumno() {
        for (idioma in Idioma.entries) for (nivel in Nivel.entries) for (escenario in Escenario.entries) {
            val largo = Instrucciones.conversar(idioma, nivel, escenario, recuerdos).length
            assertTrue("$idioma $nivel $escenario: $largo", largo <= ClienteQwen.MAXIMO_CARACTERES - 250)
        }
    }

    @Test
    fun conservaLosMensajesMasRecientes() {
        val mensajes = listOf("aaaa", "bbb", "cc").map { MensajeLlm("user", it) }
        assertEquals(listOf("bbb", "cc"), Tutor.recientes(mensajes, 6).map { it.texto })
        assertTrue(Tutor.recientes(mensajes, 1).isEmpty())
    }
}
