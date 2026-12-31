package com.tutoria.app.llm

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.SamplerConfig
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class LiteRtMotor(private val modelo: () -> File, private val cache: File) : MotorLlm {
    private val turno = Mutex()
    private var motor: Engine? = null
    private var charla: Conversation? = null
    private var tarea: Conversation? = null

    override suspend fun cargar() = enTurno {
        if (motor == null) {
            val hilos = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 4)
            val nuevo = Engine(
                EngineConfig(
                    modelPath = modelo().path,
                    backend = Backend.CPU(hilos),
                    maxNumTokens = MAXIMO_TOKENS,
                    cacheDir = cache.path
                )
            )
            nuevo.initialize()
            motor = nuevo
        }
    }

    override suspend fun abrirCharla(instruccion: String, historial: List<Pair<String, String>>) = enTurno {
        charla?.close()
        charla = null
        charla = crear(instruccion, historial, CREATIVO, 160)
    }

    override fun responder(texto: String): Flow<String> = flow {
        turno.withLock {
            val activa = checkNotNull(charla) { "La charla no está abierta" }
            var completa = false
            try {
                activa.sendMessageStream(texto).collect { mensaje ->
                    if (mensaje.finishReason == null) emit(mensaje.toString())
                }
                completa = true
            } finally {
                if (!completa) {
                    charla = null
                    runCatching { activa.cancelProcess() }
                    activa.close()
                }
            }
        }
    }.flowOn(Dispatchers.Default)

    override suspend fun prepararTarea(instruccion: String, ejemplos: List<Pair<String, String>>) = enTurno {
        tarea?.close()
        tarea = null
        tarea = crear(instruccion, ejemplos, PRECISO, 140)
    }

    override suspend fun ejecutarTarea(texto: String): String = enTurno {
        checkNotNull(tarea) { "La tarea no está preparada" }.clone().use { it.sendMessage(texto).toString() }
    }

    override suspend fun preguntar(instruccion: String, texto: String): String = enTurno {
        crear(instruccion, emptyList(), PRECISO, 200).use { it.sendMessage(texto).toString() }
    }

    override suspend fun cerrarCharla() = enTurno {
        charla?.close()
        charla = null
    }

    private fun crear(
        instruccion: String,
        ejemplos: List<Pair<String, String>>,
        muestreo: SamplerConfig,
        maximo: Int
    ): Conversation = checkNotNull(motor) { "El modelo no está cargado" }.createConversation(
        ConversationConfig(
            systemInstruction = Contents.of(instruccion),
            initialMessages = ejemplos.flatMap { listOf(Message.user(it.first), Message.model(it.second)) },
            samplerConfig = muestreo,
            extraContext = mapOf("enable_thinking" to false),
            prefillPrefaceOnInit = true,
            maxOutputToken = maximo
        )
    )

    private suspend fun <T> enTurno(bloque: () -> T): T =
        withContext(Dispatchers.Default) { turno.withLock { bloque() } }

    private companion object {
        const val MAXIMO_TOKENS = 2048
        val PRECISO = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.1)
        val CREATIVO = SamplerConfig(topK = 40, topP = 0.95, temperature = 0.7)
    }
}
