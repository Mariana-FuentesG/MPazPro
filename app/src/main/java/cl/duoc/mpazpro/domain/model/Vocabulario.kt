package cl.duoc.mpazpro.domain.model

/**
 * Lista CERRADA de palabras que el estudiante puede consultar en el diccionario.
 * Se elige así por seguridad: un niño de 7 años no escribe búsquedas libres
 * en internet. El docente sí puede buscar cualquier palabra.
 * Para agregar palabras, sumar una línea aquí.
 */
object Vocabulario {
    val palabras = listOf(
        PalabraVocabulario("Cuento", "Cuento", "📖", "Lenguaje"),
        PalabraVocabulario("Paraguas", "Paraguas", "☂️", "Lenguaje"),
        PalabraVocabulario("Lluvia", "Lluvia", "🌧️", "Lenguaje"),
        PalabraVocabulario("Número", "Número", "🔢", "Matemática"),
        PalabraVocabulario("Ábaco", "Ábaco", "🧮", "Matemática"),
        PalabraVocabulario("Hábitat", "Hábitat", "🏞️", "Ciencias"),
        PalabraVocabulario("Pudú", "Pudú", "🦌", "Ciencias"),
        PalabraVocabulario("Cóndor", "Cóndor andino", "🦅", "Ciencias"),
        PalabraVocabulario("Pingüino", "Pingüino de Humboldt", "🐧", "Ciencias"),
        PalabraVocabulario("Desierto", "Desierto de Atacama", "🏜️", "Historia"),
        PalabraVocabulario("Cordillera", "Cordillera de los Andes", "🏔️", "Historia"),
        PalabraVocabulario("Bosque", "Bosque", "🌲", "Historia"),
    )

    /** Convierte lo que escribe el docente al formato de título de Wikipedia. */
    fun normalizarTitulo(texto: String): String =
        texto.trim().replace(Regex("\\s+"), "_").replaceFirstChar { it.uppercase() }
}
