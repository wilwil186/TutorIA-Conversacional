package com.tutoria.app.llm

import kotlinx.coroutines.flow.Flow

interface MotorLlm {
    suspend fun cargar()
    suspend fun abrirCharla(instruccion: String, historial: List<Pair<String, String>>)
    fun responder(texto: String): Flow<String>
    suspend fun prepararTarea(instruccion: String, ejemplos: List<Pair<String, String>>)
    suspend fun ejecutarTarea(texto: String): String
    suspend fun preguntar(instruccion: String, texto: String): String
    suspend fun cerrarCharla()
}
