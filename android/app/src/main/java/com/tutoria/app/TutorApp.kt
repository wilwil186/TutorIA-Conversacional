package com.tutoria.app

import android.app.Application
import com.tutoria.app.llm.ClienteQwen
import com.tutoria.app.llm.Tutor
import com.tutoria.app.memoria.BaseDatos
import com.tutoria.app.memoria.Memoria
import com.tutoria.app.stt.Oido
import com.tutoria.app.tts.Voz
import java.io.File
import kotlin.concurrent.thread

class TutorApp : Application() {
    val memoria by lazy { Memoria(BaseDatos.crear(this).dao()) }
    val cliente by lazy { ClienteQwen() }
    val tutor by lazy { Tutor(cliente) }
    val oido by lazy { Oido(this) }
    val voz by lazy { Voz(this) }

    override fun onCreate() {
        super.onCreate()
        thread { borrarModelosAntiguos() }
    }

    private fun borrarModelosAntiguos() {
        getExternalFilesDir(null)?.let { File(it, "modelos").deleteRecursively() }
    }
}
