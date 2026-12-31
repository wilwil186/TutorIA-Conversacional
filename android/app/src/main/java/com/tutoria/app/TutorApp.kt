package com.tutoria.app

import android.app.Application
import android.content.Context
import com.tutoria.app.audio.Microfono
import com.tutoria.app.audio.Reproductor
import com.tutoria.app.llm.LiteRtMotor
import com.tutoria.app.llm.Tutor
import com.tutoria.app.memoria.BaseDatos
import com.tutoria.app.memoria.Memoria
import com.tutoria.app.modelos.Catalogo
import com.tutoria.app.modelos.GestorModelos
import com.tutoria.app.stt.OidoWhisper
import com.tutoria.app.tts.VozAdaptable
import com.tutoria.app.tts.VozSistema
import com.tutoria.app.tts.VozSupertonic

class TutorApp : Application() {
    val modelos by lazy { GestorModelos(this) }
    val memoria by lazy { Memoria(BaseDatos.crear(this).dao()) }
    val motor by lazy { LiteRtMotor({ modelos.archivo(Catalogo.LLM) }, cacheDir) }
    val tutor by lazy { Tutor(motor) }
    val oido by lazy { OidoWhisper(assets, { modelos.archivo(Catalogo.STT) }, Microfono()) }
    val vozNeuronal by lazy { VozSupertonic({ modelos.archivo(Catalogo.TTS) }, reproductor) }
    val voz by lazy {
        VozAdaptable(vozNeuronal, VozSistema(this), reproductor, getSharedPreferences("voz", Context.MODE_PRIVATE))
    }

    private val reproductor by lazy { Reproductor() }
}
