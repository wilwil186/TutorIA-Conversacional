package com.tutoria.app.tts

import com.tutoria.app.dominio.Idioma

interface Voz {
    suspend fun cargar(idioma: Idioma): Boolean
    suspend fun decir(texto: String, idioma: Idioma, velocidad: Float)
}
