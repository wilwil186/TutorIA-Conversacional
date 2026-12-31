package com.tutoria.app.llm

import com.tutoria.app.dominio.Escenario
import com.tutoria.app.dominio.Idioma
import com.tutoria.app.dominio.Intercambio
import com.tutoria.app.dominio.Nivel

object Instrucciones {
    private const val MAXIMO_RECUERDOS = 90

    fun conversar(idioma: Idioma, nivel: Nivel, escenario: Escenario, recuerdos: List<String>): String {
        val meta = idioma.enIngles
        val nativo = idioma.nativo.enIngles
        val hechos = recuerdos.runningReduce { juntos, otro -> "$juntos; $otro" }
            .lastOrNull { it.length <= MAXIMO_RECUERDOS }
            ?.let { "\nStudent facts: $it" }
            .orEmpty()
        return "$meta partner for a $nativo-speaking student. Role-play: ${escenario.papel}. " +
            "${nivel.guia} No emojis.$hechos\n" +
            "Always answer with these lines:\n" +
            "REPLY: <in $meta, react and end with ONE short question>\n" +
            "FIX: <student's last message with its grammar and vocabulary corrected, or OK if it was right. " +
            "It is speech: ignore punctuation and capitals>\n" +
            "TYPE: <tense, agreement, article, preposition, pronoun, order, vocabulary or other>\n" +
            "WHY: <short reason in $nativo>"
    }

    fun cerrar(): String =
        "Write notes about the student of this language practice.\n" +
            "Answer only with lines in this format:\n" +
            "SUMMARY: <two short sentences in Spanish, spoken to the student as «tú», about what you talked about>\n" +
            "FACT: <a lasting personal fact the student said, in English, maximum 8 words>\n" +
            "Zero to three FACT lines, only facts said clearly, such as job, family or hobbies. " +
            "Never invent. Do not mention grammar."

    fun transcripcion(intercambios: List<Intercambio>): String = intercambios.joinToString("\n") {
        "Student: ${it.alumno}\nPartner: ${it.tutor}"
    }
}
