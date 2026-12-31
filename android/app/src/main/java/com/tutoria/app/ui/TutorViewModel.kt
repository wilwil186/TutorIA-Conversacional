package com.tutoria.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tutoria.app.TutorApp
import com.tutoria.app.dominio.Categoria
import com.tutoria.app.dominio.Correccion
import com.tutoria.app.dominio.Escenario
import com.tutoria.app.dominio.Idioma
import com.tutoria.app.dominio.Nivel
import com.tutoria.app.llm.Analizador
import com.tutoria.app.memoria.Preferencias
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Pantalla { ONBOARDING, CONVERSACION, RESUMEN }

enum class Fase { CARGANDO, LISTO, ESCUCHANDO, TRANSCRIBIENDO, PENSANDO, HABLANDO }

data class Mensaje(
    val id: Int,
    val texto: String,
    val esAlumno: Boolean,
    val correccion: Correccion? = null,
    val revisado: Boolean = false
)

data class Resumen(
    val cargando: Boolean = true,
    val turnos: Int = 0,
    val texto: String? = null,
    val errores: List<Correccion> = emptyList(),
    val practicar: List<Pair<Categoria, Int>> = emptyList()
)

data class EstadoUi(
    val pantalla: Pantalla = Pantalla.ONBOARDING,
    val preferencias: Preferencias = Preferencias(Idioma.INGLES, Nivel.A2, Escenario.CHARLA),
    val fase: Fase = Fase.CARGANDO,
    val mensajes: List<Mensaje> = emptyList(),
    val volumen: Float = 0f,
    val esperando: Boolean = false,
    val resumen: Resumen = Resumen(),
    val aviso: String? = null
)

class TutorViewModel(aplicacion: Application) : AndroidViewModel(aplicacion) {
    private val app = aplicacion as TutorApp
    private val _estado = MutableStateFlow(EstadoUi())
    val estado = _estado.asStateFlow()

    private var tarea: Job? = null
    private var sesionId: Long? = null
    private var siguienteId = 0

    init {
        viewModelScope.launch {
            app.memoria.preferencias()?.let { guardadas -> _estado.update { it.copy(preferencias = guardadas) } }
        }
        viewModelScope.launch {
            app.cliente.esperando.collect { espera -> _estado.update { it.copy(esperando = espera) } }
        }
    }

    fun elegir(preferencias: Preferencias) = _estado.update { it.copy(preferencias = preferencias) }

    fun avisoVisto() = _estado.update { it.copy(aviso = null) }

    fun avisar(texto: String) = _estado.update { it.copy(aviso = texto) }

    fun olvidar() {
        viewModelScope.launch {
            app.memoria.olvidar()
            avisar("Olvidé lo que sabía de ti.")
        }
    }

    fun empezar(escenario: Escenario) {
        val preferencias = estado.value.preferencias.copy(escenario = escenario)
        _estado.update {
            it.copy(
                pantalla = Pantalla.CONVERSACION,
                preferencias = preferencias,
                fase = Fase.CARGANDO,
                mensajes = emptyList(),
                resumen = Resumen()
            )
        }
        reemplazar {
            try {
                app.memoria.guardar(preferencias)
                val conVoz = app.voz.cargar(preferencias.idioma)
                app.tutor.empezar(preferencias, app.memoria.recuerdos())
                sesionId = app.memoria.abrirSesion(preferencias)
                if (!conVoz) avisar("No hay voz disponible: el tutor responderá solo con texto.")
                val apertura = preferencias.escenario.apertura(preferencias.idioma)
                agregar(apertura, esAlumno = false)
                fase(Fase.HABLANDO)
                decir(apertura)
                fase(Fase.LISTO)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar("No se pudo iniciar el tutor: ${e.message}")
                _estado.update { it.copy(pantalla = Pantalla.ONBOARDING) }
            }
        }
    }

    fun tocarMicrofono() {
        when (estado.value.fase) {
            Fase.LISTO -> escuchar()
            Fase.ESCUCHANDO -> app.oido.terminar()
            Fase.HABLANDO -> escuchar()
            else -> Unit
        }
    }

    fun escribir(texto: String) {
        val limpio = texto.trim()
        if (limpio.isEmpty() || estado.value.fase !in listOf(Fase.LISTO, Fase.HABLANDO)) return
        reemplazar { atender(limpio) }
    }

    fun terminarSesion() {
        val sesion = sesionId
        if (sesion == null || app.tutor.intercambios.isEmpty()) {
            sesionId = null
            tarea?.cancel()
            _estado.update { it.copy(pantalla = Pantalla.ONBOARDING) }
            return
        }
        sesionId = null
        val turnos = app.tutor.intercambios.size
        _estado.update { it.copy(pantalla = Pantalla.RESUMEN, resumen = Resumen(turnos = turnos)) }
        reemplazar {
            val idioma = estado.value.preferencias.idioma
            _estado.update {
                it.copy(
                    resumen = it.resumen.copy(
                        errores = app.memoria.errores(sesion),
                        practicar = app.memoria.paraPracticar(idioma)
                    )
                )
            }
            val cierre = app.tutor.cerrar()
            app.memoria.cerrarSesion(sesion, cierre)
            _estado.update { it.copy(resumen = it.resumen.copy(cargando = false, texto = cierre?.resumen)) }
        }
    }

    fun volverAlInicio() {
        _estado.update { it.copy(pantalla = Pantalla.ONBOARDING) }
    }

    private fun escuchar() = reemplazar {
        fase(Fase.ESCUCHANDO)
        val preferencias = estado.value.preferencias
        val texto = app.oido.escuchar(
            preferencias.idioma,
            preferencias.nivel,
            { volumen -> _estado.update { it.copy(volumen = volumen) } },
            { fase(Fase.TRANSCRIBIENDO) }
        )
        if (Analizador.palabras(texto).isEmpty()) {
            avisar("No te escuché bien. Inténtalo otra vez.")
            fase(Fase.LISTO)
        } else {
            atender(texto)
        }
    }

    private suspend fun atender(texto: String) {
        val sesion = sesionId ?: return
        val idAlumno = agregar(texto, esAlumno = true)
        val idTutor = agregar("", esAlumno = false)
        fase(Fase.PENSANDO)
        val turno = try {
            app.tutor.responder(texto)
        } catch (e: Exception) {
            _estado.update { actual -> actual.copy(mensajes = actual.mensajes.filterNot { it.id == idTutor }) }
            throw e
        }
        actualizar(idTutor) { it.copy(texto = turno.respuesta) }
        actualizar(idAlumno) { it.copy(correccion = turno.correccion, revisado = true) }
        app.memoria.guardarIntercambio(sesion, app.tutor.intercambios.last())
        turno.correccion?.let { app.memoria.guardarCorreccion(sesion, it) }
        fase(Fase.HABLANDO)
        decir(turno.respuesta)
        fase(Fase.LISTO)
    }

    fun repetir(texto: String) {
        if (estado.value.fase !in listOf(Fase.LISTO, Fase.HABLANDO)) return
        reemplazar {
            fase(Fase.HABLANDO)
            decir(texto)
            fase(Fase.LISTO)
        }
    }

    private suspend fun decir(texto: String) {
        val limpio = Analizador.limpiar(texto)
        if (limpio.isEmpty()) return
        val preferencias = estado.value.preferencias
        try {
            app.voz.decir(limpio, preferencias.idioma, preferencias.nivel.velocidadVoz)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            avisar("La voz falló: ${e.message}")
        }
    }

    private fun reemplazar(bloque: suspend () -> Unit) {
        val anterior = tarea
        anterior?.cancel()
        tarea = viewModelScope.launch {
            anterior?.join()
            protegido(bloque)
        }
    }

    private suspend fun protegido(bloque: suspend () -> Unit) {
        try {
            bloque()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            avisar(e.message ?: "Algo salió mal.")
            fase(Fase.LISTO)
        }
    }

    private fun fase(nueva: Fase) = _estado.update { it.copy(fase = nueva) }

    private fun agregar(texto: String, esAlumno: Boolean): Int {
        val id = siguienteId++
        _estado.update { it.copy(mensajes = it.mensajes + Mensaje(id, texto, esAlumno)) }
        return id
    }

    private fun actualizar(id: Int, cambio: (Mensaje) -> Mensaje) = _estado.update { actual ->
        actual.copy(mensajes = actual.mensajes.map { if (it.id == id) cambio(it) else it })
    }
}
