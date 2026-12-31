package com.tutoria.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tutoria.app.dominio.Escenario
import com.tutoria.app.dominio.Idioma
import com.tutoria.app.dominio.Nivel
import com.tutoria.app.llm.ClienteQwen
import com.tutoria.app.llm.Tutor
import com.tutoria.app.memoria.Preferencias
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConversacionEnLineaTest {
    @Test
    fun respondeCorrigeYResume() = runBlocking {
        val tutor = Tutor(ClienteQwen())
        tutor.empezar(Preferencias(Idioma.INGLES, Nivel.A2, Escenario.CHARLA), listOf("Works in a hotel"))
        val turno = tutor.responder("yesterday i goed to the beach with my two brothers")
        assertTrue(turno.respuesta.isNotBlank())
        assertTrue(turno.toString(), "went" in turno.correccion!!.corregido)
        assertNotNull(tutor.cerrar())
    }
}
