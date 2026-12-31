package com.tutoria.app.llm

import com.tutoria.app.dominio.Escenario
import com.tutoria.app.dominio.Idioma
import com.tutoria.app.dominio.Intercambio
import com.tutoria.app.dominio.Nivel

object Instrucciones {
    const val INICIO = "(start)"

    fun conversar(
        idioma: Idioma,
        nivel: Nivel,
        escenario: Escenario,
        recuerdos: List<String>,
        resumenPrevio: String?
    ): String = buildString {
        append("You are a friendly ${idioma.enIngles} conversation partner for a ${idioma.nativo.enIngles}-speaking student. ")
        append("Role-play: ${escenario.papel}. ")
        append("Always answer in ${idioma.enIngles}, stay in the role-play and react to what the student says. ")
        append("End with ONE short question. ${nivel.guia} ")
        append("The student's words come from speech recognition, so ignore small transcription mistakes. ")
        append("Do not correct the student. No lists, no emojis, no formatting.")
        if (recuerdos.isNotEmpty()) {
            append("\nFacts about the student, use them only when relevant:\n")
            recuerdos.forEach { append("- $it\n") }
        }
        if (!resumenPrevio.isNullOrBlank()) append("\nEarlier in this conversation: $resumenPrevio")
    }

    fun corregir(idioma: Idioma): String {
        val meta = idioma.enIngles
        val nativo = idioma.nativo.enIngles
        return "You check $meta sentences spoken by a $nativo-speaking student. " +
            "Find real grammar or vocabulary mistakes. The text comes from speech recognition, " +
            "so ignore punctuation, capital letters, accent marks and informal style. " +
            "Change as few words as possible and keep the meaning.\n" +
            "If there is no mistake, answer exactly: OK\n" +
            "If there is a mistake, answer exactly three lines:\n" +
            "FIX: <the corrected $meta sentence>\n" +
            "TYPE: <tense, agreement, article, preposition, pronoun, order, vocabulary or other>\n" +
            "WHY: <one short explanation in $nativo>"
    }

    fun ejemplosCorreccion(idioma: Idioma): List<Pair<String, String>> = when (idioma) {
        Idioma.INGLES -> listOf(
            "she have two brothers" to
                "FIX: She has two brothers.\nTYPE: agreement\nWHY: Con «she» el verbo «have» cambia a «has».",
            "i would like a coffee please" to "OK",
            "i am agree with you" to
                "FIX: I agree with you.\nTYPE: vocabulary\nWHY: «Agree» ya es un verbo; no lleva «am».",
            "he buyed a new car" to
                "FIX: He bought a new car.\nTYPE: tense\nWHY: «Buy» es irregular: su pasado es «bought».",
            "we went to the beach last weekend" to "OK"
        )
        Idioma.ESPANOL -> listOf(
            "ella tienen dos hermanos" to
                "FIX: Ella tiene dos hermanos.\nTYPE: agreement\nWHY: \"Ella\" is singular, so the verb is \"tiene\".",
            "quiero un café por favor" to "OK",
            "yo soy veinte años" to
                "FIX: Yo tengo veinte años.\nTYPE: vocabulary\nWHY: Spanish uses \"tener\", not \"ser\", to say your age.",
            "el mano está fría" to
                "FIX: La mano está fría.\nTYPE: article\nWHY: \"Mano\" ends in -o but it is feminine, so it takes \"la\".",
            "fuimos a la playa el fin de semana" to "OK"
        )
    }

    fun cerrar(): String =
        "You read a language practice conversation and write notes about the student.\n" +
            "Answer only with lines in this format:\n" +
            "SUMMARY: <two short sentences in Spanish, spoken to the student as «tú», about what you talked about>\n" +
            "FACT: <a lasting personal fact the student said, in English, maximum 12 words>\n" +
            "Write between zero and three FACT lines. Only use facts the student said clearly, " +
            "such as job, family, city or hobbies. Never invent. Do not mention grammar."

    fun transcripcion(intercambios: List<Intercambio>): String = intercambios.joinToString("\n") {
        "Student: ${it.alumno}\nPartner: ${it.tutor}"
    }
}
