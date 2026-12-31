package com.tutoria.app

import com.tutoria.app.dominio.Categoria
import com.tutoria.app.llm.Analizador
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalizadorTest {
    @Test
    fun leeUnaCorreccionCompleta() {
        val correccion = Analizador.correccion(
            "i goed to the park",
            "FIX: I went to the park.\nTYPE: tense\nWHY: El pasado de «go» es «went»."
        )!!
        assertEquals("I went to the park.", correccion.corregido)
        assertEquals(Categoria.TIEMPO, correccion.categoria)
        assertEquals("El pasado de «go» es «went».", correccion.explicacion)
    }

    @Test
    fun ignoraRespuestasSinError() {
        assertNull(Analizador.correccion("i like tea", "OK"))
        assertNull(Analizador.correccion("i like tea", ""))
        assertNull(Analizador.correccion("i agree", "FIX: OK"))
    }

    @Test
    fun descartaCambiosDePuntuacionYMayusculas() {
        assertFalse(Analizador.esCreible("i play on sundays", "I play on Sundays."))
        assertFalse(Analizador.esCreible("it is cold to day", "It is cold today."))
    }

    @Test
    fun descartaCorreccionesQueNoSeParecen() {
        assertFalse(Analizador.esCreible("i like tea", "He works there."))
        assertFalse(Analizador.esCreible("i like tea", "I like ${"very ".repeat(12)}hot tea."))
        assertTrue(Analizador.esCreible("she don't like tea", "She doesn't like tea."))
    }

    @Test
    fun conservaComillasInternas() {
        val correccion = Analizador.correccion(
            "la problema es grande",
            "FIX: \"El problema es grande.\"\nTYPE: article\nWHY: \"Problema\" is masculine."
        )!!
        assertEquals("El problema es grande.", correccion.corregido)
        assertEquals("\"Problema\" is masculine.", correccion.explicacion)
    }

    @Test
    fun separaLaRespuestaDeLaCorreccion() {
        val salida = "REPLY: Nice! Do you like it?\nFIX: I went to the park\nTYPE: tense\nWHY: «Go» es irregular."
        assertEquals("Nice! Do you like it?", Analizador.respuesta(salida))
        assertEquals("I went to the park", Analizador.correccion("i goed to the park", salida)!!.corregido)
    }

    @Test
    fun aceptaRespuestasSinEtiqueta() {
        assertEquals("Good idea!", Analizador.respuesta("Good idea!\nFIX: OK"))
        assertNull(Analizador.respuesta("FIX: OK"))
    }

    @Test
    fun noCorrigeCuandoDevuelveLaMismaFrase() {
        assertNull(Analizador.correccion("i like tea", "REPLY: Me too!\nFIX: I like tea.\nTYPE: OK\nWHY: Está bien."))
    }

    @Test
    fun leeElCierreDeSesion() {
        val cierre = Analizador.cierre("SUMMARY: Hablaste de música.\nFACT: Plays guitar.\nFACT: None")!!
        assertEquals("Hablaste de música.", cierre.resumen)
        assertEquals(listOf("Plays guitar."), cierre.recuerdos)
    }

    @Test
    fun limpiaEmojisYFormato() {
        assertEquals("Great job!", Analizador.limpiar("**Great** job! 🎉"))
    }
}
