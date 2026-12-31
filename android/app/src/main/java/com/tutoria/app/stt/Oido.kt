package com.tutoria.app.stt

import com.tutoria.app.dominio.Idioma

interface Oido {
    suspend fun cargar(idioma: Idioma)
    suspend fun escuchar(silencioFinal: Float, alCambiarVolumen: (Float) -> Unit): FloatArray?
    fun terminar()
    suspend fun transcribir(muestras: FloatArray): String
}
