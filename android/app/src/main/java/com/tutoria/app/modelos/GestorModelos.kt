package com.tutoria.app.modelos

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.StatFs
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

sealed interface EstadoModelos {
    data class Descargando(val bytes: Long, val total: Long, val esperandoRed: Boolean) : EstadoModelos
    data object Verificando : EstadoModelos
    data object Listos : EstadoModelos
}

class GestorModelos(private val context: Context) {
    private val gestor = context.getSystemService(DownloadManager::class.java)
    private val ids = context.getSharedPreferences("descargas", Context.MODE_PRIVATE)

    val carpeta: File
        get() = File(checkNotNull(context.getExternalFilesDir(null)) { "Almacenamiento no disponible" }, "modelos")

    fun archivo(ruta: String): File = File(carpeta, ruta)

    fun completos(): Boolean = Catalogo.archivos.all { archivo(it.ruta).length() == it.bytes }

    fun enCurso(): Boolean = Catalogo.archivos.any { ids.contains(it.ruta) }

    fun preparar(datosMoviles: Boolean): Flow<EstadoModelos> = flow {
        val pendientes = Catalogo.archivos.filter { archivo(it.ruta).length() != it.bytes }
        comprobarEspacio(pendientes)
        pendientes.forEach { if (!ids.contains(it.ruta)) encolar(it, datosMoviles) }

        val restantes = pendientes.toMutableList()
        while (restantes.isNotEmpty()) {
            currentCoroutineContext().ensureActive()
            var parcial = 0L
            var esperando = false
            val terminados = mutableListOf<ArchivoModelo>()
            for (modelo in restantes) {
                val avance = consultar(modelo)
                when (avance?.estado) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        terminados += modelo
                        parcial += modelo.bytes
                    }
                    DownloadManager.STATUS_FAILED, null -> {
                        descartar(modelo)
                        throw IOException(mensajeError(avance?.motivo))
                    }
                    else -> {
                        parcial += avance.bytes
                        esperando = esperando || avance.estado == DownloadManager.STATUS_PAUSED
                    }
                }
            }
            val listos = Catalogo.bytesTotales - restantes.sumOf { it.bytes }
            emit(EstadoModelos.Descargando(listos + parcial, Catalogo.bytesTotales, esperando))
            for (modelo in terminados) {
                if (modelo.bytes > UMBRAL_AVISO) emit(EstadoModelos.Verificando)
                instalar(modelo)
                restantes -= modelo
            }
            if (restantes.isNotEmpty()) delay(700)
        }
        emit(EstadoModelos.Listos)
    }.flowOn(Dispatchers.IO)

    fun cancelar() {
        Catalogo.archivos.forEach { descartar(it) }
    }

    private fun comprobarEspacio(pendientes: List<ArchivoModelo>) {
        if (pendientes.isEmpty()) return
        carpeta.mkdirs()
        val faltan = pendientes.sumOf { it.bytes - minOf(temporal(it).length(), it.bytes) }
        val libres = StatFs(carpeta.path).availableBytes
        if (libres < faltan + MARGEN) {
            val gb = (faltan + MARGEN) / 1e9
            throw IOException("Falta espacio libre: se necesitan %.1f GB.".format(gb))
        }
    }

    private fun encolar(modelo: ArchivoModelo, datosMoviles: Boolean) {
        val destino = temporal(modelo)
        destino.parentFile?.mkdirs()
        destino.delete()
        val solicitud = DownloadManager.Request(Uri.parse(modelo.url))
            .setTitle("TutorIA: ${destino.name.removeSuffix(SUFIJO)}")
            .setDestinationUri(Uri.fromFile(destino))
            .setAllowedOverMetered(datosMoviles)
            .setAllowedOverRoaming(false)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
        ids.edit().putLong(modelo.ruta, gestor.enqueue(solicitud)).apply()
    }

    private data class Avance(val estado: Int, val bytes: Long, val motivo: Int)

    private fun consultar(modelo: ArchivoModelo): Avance? {
        val consulta = DownloadManager.Query().setFilterById(ids.getLong(modelo.ruta, -1))
        return gestor.query(consulta)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            fun largo(columna: String) = cursor.getLong(cursor.getColumnIndexOrThrow(columna))
            Avance(
                largo(DownloadManager.COLUMN_STATUS).toInt(),
                largo(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR).coerceAtLeast(0),
                largo(DownloadManager.COLUMN_REASON).toInt()
            )
        }
    }

    private fun instalar(modelo: ArchivoModelo) {
        val origen = temporal(modelo)
        if (origen.length() != modelo.bytes || huella(origen) != modelo.sha256) {
            descartar(modelo)
            throw IOException("Un archivo llegó dañado. Toca descargar otra vez.")
        }
        if (!origen.renameTo(archivo(modelo.ruta))) throw IOException("No se pudo guardar ${modelo.ruta}.")
        ids.edit().remove(modelo.ruta).apply()
    }

    private fun descartar(modelo: ArchivoModelo) {
        val id = ids.getLong(modelo.ruta, -1)
        if (id != -1L) gestor.remove(id)
        ids.edit().remove(modelo.ruta).apply()
        temporal(modelo).delete()
    }

    private fun temporal(modelo: ArchivoModelo) = File(carpeta, modelo.ruta + SUFIJO)

    private fun huella(archivo: File): String {
        val resumen = MessageDigest.getInstance("SHA-256")
        archivo.inputStream().use { entrada ->
            val bloque = ByteArray(1 shl 20)
            while (true) {
                val leidos = entrada.read(bloque)
                if (leidos < 0) break
                resumen.update(bloque, 0, leidos)
            }
        }
        return resumen.digest().joinToString("") { "%02x".format(it) }
    }

    private fun mensajeError(motivo: Int?): String = when (motivo) {
        DownloadManager.ERROR_INSUFFICIENT_SPACE -> "No hay espacio suficiente en el teléfono."
        null -> "La descarga se canceló."
        else -> "La descarga falló (código $motivo). Revisa la conexión e inténtalo otra vez."
    }

    private companion object {
        const val SUFIJO = ".part"
        const val MARGEN = 1_200_000_000L
        const val UMBRAL_AVISO = 100_000_000L
    }
}
