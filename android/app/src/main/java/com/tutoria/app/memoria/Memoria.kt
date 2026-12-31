package com.tutoria.app.memoria

import com.tutoria.app.dominio.Categoria
import com.tutoria.app.dominio.CierreSesion
import com.tutoria.app.dominio.Correccion
import com.tutoria.app.dominio.Escenario
import com.tutoria.app.dominio.Idioma
import com.tutoria.app.dominio.Intercambio
import com.tutoria.app.dominio.Nivel

data class Preferencias(val idioma: Idioma, val nivel: Nivel, val escenario: Escenario)

class Memoria(private val dao: TutorDao) {
    suspend fun preferencias(): Preferencias? = dao.alumno()?.let { fila ->
        runCatching {
            Preferencias(
                Idioma.valueOf(fila.idioma),
                Nivel.valueOf(fila.nivel),
                Escenario.valueOf(fila.escenario)
            )
        }.getOrNull()
    }

    suspend fun guardar(preferencias: Preferencias) = dao.guardarAlumno(
        AlumnoFila(
            idioma = preferencias.idioma.name,
            nivel = preferencias.nivel.name,
            escenario = preferencias.escenario.name
        )
    )

    suspend fun abrirSesion(preferencias: Preferencias): Long = dao.crearSesion(
        SesionFila(
            idioma = preferencias.idioma.name,
            nivel = preferencias.nivel.name,
            escenario = preferencias.escenario.name,
            inicio = System.currentTimeMillis()
        )
    )

    suspend fun guardarIntercambio(sesionId: Long, intercambio: Intercambio) =
        dao.guardarTurno(TurnoFila(sesionId = sesionId, alumno = intercambio.alumno, tutor = intercambio.tutor))

    suspend fun guardarCorreccion(sesionId: Long, correccion: Correccion) = dao.guardarError(
        ErrorFila(
            sesionId = sesionId,
            original = correccion.original,
            corregido = correccion.corregido,
            explicacion = correccion.explicacion,
            categoria = correccion.categoria.name
        )
    )

    suspend fun cerrarSesion(sesionId: Long, cierre: CierreSesion?) {
        val ahora = System.currentTimeMillis()
        dao.cerrarSesion(sesionId, ahora, cierre?.resumen)
        dao.guardarRecuerdos(cierre?.recuerdos.orEmpty().map { RecuerdoFila(texto = it, creado = ahora) })
        dao.podarRecuerdos(MAXIMO_GUARDADOS)
    }

    suspend fun errores(sesionId: Long): List<Correccion> = dao.erroresDe(sesionId).map {
        Correccion(it.original, it.corregido, it.explicacion, Categoria.valueOf(it.categoria))
    }

    suspend fun paraPracticar(idioma: Idioma): List<Pair<Categoria, Int>> =
        dao.erroresFrecuentes(idioma.name).map { Categoria.valueOf(it.categoria) to it.total }

    suspend fun recuerdos(): List<String> = dao.recuerdos(MAXIMO_EN_PROMPT)

    suspend fun olvidar() = dao.borrarRecuerdos()

    private companion object {
        const val MAXIMO_GUARDADOS = 150
        const val MAXIMO_EN_PROMPT = 10
    }
}
