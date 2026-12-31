package com.tutoria.app.llm

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class MensajeLlm(val rol: String, val texto: String)

class ClienteQwen {
    private class Respuesta(val codigo: Int, val cuerpo: String, val espera: Int?)

    private val _esperando = MutableStateFlow(false)
    val esperando = _esperando.asStateFlow()

    suspend fun pedir(instruccion: String, mensajes: List<MensajeLlm>): String {
        val cuerpo = JSONObject()
            .put("model", MODELO)
            .put("reasoning_effort", "none")
            .put("temperature", 0.5)
            .put("max_tokens", 400)
            .put("messages", JSONArray((listOf(MensajeLlm("system", instruccion)) + mensajes).map {
                JSONObject().put("role", it.rol).put("content", it.texto)
            }))
            .toString()
        var esperado = 0
        try {
            while (true) {
                val respuesta = enviar(cuerpo)
                if (respuesta.codigo == HttpURLConnection.HTTP_OK) return leer(respuesta.cuerpo)
                if (respuesta.codigo != DEMASIADAS) {
                    throw IOException("El tutor no está disponible ahora (código ${respuesta.codigo}).")
                }
                val pausa = (respuesta.espera ?: 20) + 1
                if (esperado + pausa > ESPERA_MAXIMA) {
                    throw IOException("El tutor gratuito llegó a su límite. Espera un minuto e inténtalo otra vez.")
                }
                _esperando.value = true
                delay(pausa * 1000L)
                esperado += pausa
            }
        } finally {
            _esperando.value = false
        }
    }

    private suspend fun enviar(cuerpo: String): Respuesta = withContext(Dispatchers.IO) {
        val conexion = URL(DIRECCION).openConnection() as HttpURLConnection
        try {
            conexion.requestMethod = "POST"
            conexion.connectTimeout = 10_000
            conexion.readTimeout = 40_000
            conexion.doOutput = true
            conexion.setRequestProperty("Content-Type", "application/json")
            conexion.outputStream.use { it.write(cuerpo.toByteArray()) }
            val codigo = conexion.responseCode
            val flujo = if (codigo < 400) conexion.inputStream else conexion.errorStream
            Respuesta(
                codigo,
                flujo?.use { it.readBytes().decodeToString() }.orEmpty(),
                conexion.getHeaderField("Retry-After")?.toIntOrNull()
            )
        } catch (e: IOException) {
            throw IOException("No hay conexión con el tutor. Revisa tu internet.", e)
        } finally {
            conexion.disconnect()
        }
    }

    private fun leer(cuerpo: String): String = runCatching {
        JSONObject(cuerpo).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
    }.getOrElse { throw IOException("El tutor respondió algo que no entendí. Inténtalo otra vez.") }

    companion object {
        const val MAXIMO_CARACTERES = 1000
        private const val DIRECCION = "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/chat/completions"
        private const val MODELO = "Qwen3.8-27B"
        private const val DEMASIADAS = 429
        private const val ESPERA_MAXIMA = 65
    }
}
