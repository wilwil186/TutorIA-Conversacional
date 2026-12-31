package com.tutoria.app.tts

import android.content.SharedPreferences
import com.tutoria.app.audio.Reproductor
import com.tutoria.app.dominio.Idioma

class VozAdaptable(
    private val neuronal: VozSupertonic,
    private val sistema: Voz,
    private val reproductor: Reproductor,
    private val ajustes: SharedPreferences
) : Voz {
    private var usarSistema = false
    private var lentas = 0

    override suspend fun cargar(idioma: Idioma): Boolean {
        lentas = 0
        usarSistema = ajustes.getBoolean(EQUIPO_LENTO, false) && sistema.cargar(idioma)
        return usarSistema || neuronal.cargar(idioma)
    }

    override suspend fun decir(texto: String, idioma: Idioma, velocidad: Float) {
        if (usarSistema) {
            sistema.decir(texto, idioma, velocidad)
            return
        }
        val audio = neuronal.sintetizar(texto, idioma, velocidad)
        reproductor.reproducir(audio.muestras, audio.frecuencia)
        lentas = if (audio.factorTiempoReal > LIMITE) lentas + 1 else 0
        if (lentas >= FRASES_LENTAS && sistema.cargar(idioma)) {
            usarSistema = true
            ajustes.edit().putBoolean(EQUIPO_LENTO, true).apply()
        }
    }

    private companion object {
        const val EQUIPO_LENTO = "equipo_lento"
        const val LIMITE = 1.2f
        const val FRASES_LENTAS = 3
    }
}
