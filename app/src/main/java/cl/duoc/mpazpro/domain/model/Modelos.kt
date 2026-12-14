package cl.duoc.mpazpro.domain.model

/*
 * Modelos de dominio que vienen del microservicio o de la API externa.
 * No dependen de Room, Retrofit ni Android: la UI y las pruebas trabajan con ellos.
 */

/** Unidad tal como la tiene el servidor (fuente oficial del currículo). */
data class UnidadRemota(
    val id: Long,
    val asignaturaId: Long,
    val titulo: String,
    val textoReferencia: String,
    val codigoOa: String,
    val descripcionOa: String,
    val eje: String,
    val origen: String,
    val estado: EstadoContenido,
    val creadaEn: Long,
    val modificadaEn: Long,
)

/** Datos que el formulario de UTP envía para crear o editar una unidad. */
data class DatosUnidad(
    val asignaturaId: Long,
    val titulo: String,
    val textoReferencia: String,
    val codigoOa: String,
    val descripcionOa: String,
    val eje: String,
    val origen: String,
)

/** Observación pedagógica guardada en el microservicio. */
data class Observacion(
    val id: Long,
    val estudianteId: Long,
    val docenteId: Long,
    val codigoOa: String,
    val texto: String,
    val creadaEn: Long,
    val modificadaEn: Long,
)

/** Resultado de buscar una palabra en el diccionario (API externa). */
data class Definicion(
    val titulo: String,
    val descripcion: String?,
    val texto: String,
    val imagenUrl: String?,
    val enlace: String?,
)

sealed interface ResultadoDiccionario {
    data class Encontrada(val definicion: Definicion) : ResultadoDiccionario
    data class VariosSignificados(val titulo: String) : ResultadoDiccionario
    data object NoEncontrada : ResultadoDiccionario
    data class Error(val mensaje: String) : ResultadoDiccionario
}

/**
 * Palabra del vocabulario del curso. [titulo] es el artículo que se consulta
 * (puede ser distinto de lo que ve el niño, ej. "Cóndor" → "Cóndor andino").
 */
data class PalabraVocabulario(val palabra: String, val titulo: String, val emoji: String, val asignatura: String)
