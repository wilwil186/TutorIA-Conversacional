package com.tutoria.app.dominio

enum class Idioma(val codigo: String, val nombre: String, val enIngles: String) {
    INGLES("en", "Inglés", "English"),
    ESPANOL("es", "Español", "Spanish");

    val nativo: Idioma get() = if (this == INGLES) ESPANOL else INGLES
}

enum class Nivel(val descripcion: String, val guia: String, val silencioFinal: Float, val velocidadVoz: Float) {
    A1("Principiante", "Use only very common words and the present tense. Maximum 12 words in total.", 1.8f, 0.85f),
    A2("Básico", "Use simple words and short sentences. Maximum 20 words in total.", 1.8f, 0.9f),
    B1("Intermedio", "Use everyday language. Maximum 30 words in total.", 1.2f, 1.0f),
    B2("Intermedio alto", "Use natural language with some idioms. Maximum 40 words in total.", 1.2f, 1.0f),
    C1("Avanzado", "Use rich, natural language. Maximum 50 words in total.", 1.2f, 1.05f),
    C2("Maestría", "Speak as you would to a native speaker. Maximum 60 words in total.", 1.2f, 1.05f)
}

enum class Escenario(
    val titulo: String,
    val papel: String,
    private val aperturaIngles: String,
    private val aperturaEspanol: String
) {
    CHARLA(
        "Charla casual",
        "you are a new friend having an everyday casual conversation",
        "Hi! Nice to meet you. How are you today?",
        "¡Hola! Mucho gusto. ¿Cómo estás hoy?"
    ),
    RESTAURANTE(
        "Restaurante",
        "you are the waiter and the student is the customer at a restaurant",
        "Hello! Welcome to our restaurant. What would you like to drink?",
        "¡Hola! Bienvenido a nuestro restaurante. ¿Qué quieres beber?"
    ),
    VIAJE(
        "Viajes",
        "you are a local person helping the student, who is a tourist, with directions, transport and hotels",
        "Hi! You look like a visitor. Where do you want to go?",
        "¡Hola! Pareces turista. ¿A dónde quieres ir?"
    ),
    ENTREVISTA(
        "Entrevista de trabajo",
        "you are the interviewer and the student is the candidate in a job interview",
        "Good morning! Thank you for coming. Can you tell me about yourself?",
        "¡Buenos días! Gracias por venir. ¿Me cuentas un poco sobre ti?"
    ),
    COMPRAS(
        "De compras",
        "you are the shop assistant and the student is the customer in a clothes store",
        "Hello! Welcome to our store. What are you looking for today?",
        "¡Hola! Bienvenido a la tienda. ¿Qué buscas hoy?"
    );

    fun apertura(idioma: Idioma): String = if (idioma == Idioma.INGLES) aperturaIngles else aperturaEspanol
}

enum class Categoria(val etiqueta: String, val clave: String) {
    TIEMPO("Tiempos verbales", "tense"),
    CONCORDANCIA("Concordancia", "agreement"),
    ARTICULO("Artículos", "article"),
    PREPOSICION("Preposiciones", "preposition"),
    PRONOMBRE("Pronombres", "pronoun"),
    ORDEN("Orden de palabras", "order"),
    VOCABULARIO("Vocabulario", "vocabulary"),
    OTRO("Otros", "other");

    companion object {
        fun desde(texto: String?): Categoria {
            val limpio = texto?.lowercase().orEmpty()
            return entries.firstOrNull { limpio.contains(it.clave) } ?: OTRO
        }
    }
}

data class Correccion(
    val original: String,
    val corregido: String,
    val explicacion: String?,
    val categoria: Categoria
)

data class Intercambio(val alumno: String, val tutor: String)

data class CierreSesion(val resumen: String, val recuerdos: List<String>)
