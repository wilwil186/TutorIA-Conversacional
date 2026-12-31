package com.tutoria.app.llm

import com.tutoria.app.dominio.Categoria
import com.tutoria.app.dominio.CierreSesion
import com.tutoria.app.dominio.Correccion
import com.tutoria.app.dominio.Intercambio

object Analizador {
    private const val MAXIMO_RECUERDO = 200
    private val espacios = Regex("\\s+")
    private val formato = Regex("[*_#`]+")
    private val simbolos = Regex("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{FE0F}]")
    private val separadores = Regex("[^\\p{L}\\p{N}']+")
    private val finDeFrase = Regex("(?<=[.!?])\\s+")
    private val anotaciones = Regex("\\[[^]]*]|\\([^)]*\\)")

    fun limpiar(texto: String): String =
        texto.replace(formato, "").replace(simbolos, "").replace(espacios, " ").trim()

    fun limpiarTranscripcion(texto: String): String =
        texto.replace(anotaciones, " ").replace(espacios, " ").trim()

    fun palabras(texto: String): List<String> =
        texto.lowercase().replace('’', '\'').split(separadores).filter { it.isNotEmpty() }

    fun frasesCompletas(texto: String): Pair<List<String>, String> {
        val partes = texto.split(finDeFrase)
        return partes.dropLast(1).filter { it.isNotBlank() } to partes.last()
    }

    fun correccion(original: String, respuesta: String): Correccion? {
        val corregido = campo(respuesta, "FIX") ?: return null
        if (!esCreible(original, corregido)) return null
        return Correccion(
            original = original,
            corregido = corregido,
            explicacion = campo(respuesta, "WHY"),
            categoria = Categoria.desde(campo(respuesta, "TYPE"))
        )
    }

    fun esCreible(original: String, corregido: String): Boolean {
        val antes = palabras(original)
        val despues = palabras(corregido)
        if (antes.isEmpty() || despues.isEmpty()) return false
        if (antes.joinToString("") == despues.joinToString("")) return false
        if (despues.size > antes.size * 2 + 3 || despues.size * 2 + 3 < antes.size) return false
        return antes.size < 3 || antes.any { it in despues }
    }

    fun cierre(respuesta: String): CierreSesion? {
        val resumen = campo(respuesta, "SUMMARY") ?: return null
        val recuerdos = respuesta.lines()
            .map { it.trim() }
            .filter { it.startsWith("FACT:", ignoreCase = true) }
            .map { limpiar(it.substringAfter(":")) }
            .filter { it.length in 4..MAXIMO_RECUERDO && !it.startsWith("none", ignoreCase = true) }
            .distinct()
            .take(3)
        return CierreSesion(resumen, recuerdos)
    }

    fun resumenDeterminista(intercambios: List<Intercambio>, maximo: Int = 500): String =
        intercambios.joinToString(" ") { "Student: ${it.alumno.take(80)}. Partner: ${it.tutor.take(80)}" }
            .takeLast(maximo)

    private fun campo(respuesta: String, nombre: String): String? =
        respuesta.lines().map { it.replace("*", "").trim() }
            .firstOrNull { it.startsWith("$nombre:", ignoreCase = true) }
            ?.substringAfter(":")?.trim()?.let(::sinComillas)?.takeIf { it.isNotEmpty() }

    private fun sinComillas(texto: String): String =
        if (texto.length > 1 && texto.first() == '"' && texto.last() == '"' && texto.count { it == '"' } == 2) {
            texto.substring(1, texto.length - 1)
        } else {
            texto
        }
}
