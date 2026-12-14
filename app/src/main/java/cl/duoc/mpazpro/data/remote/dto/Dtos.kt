package cl.duoc.mpazpro.data.remote.dto

/*
 * DTO = objetos tal como viajan en el JSON. Gson los llena por nombre de campo.
 * Se marcan como opcionales (?) los campos que el servidor podría omitir, para
 * que un JSON incompleto no rompa la app.
 */

// ------------------------------ Microservicio propio ------------------------------

data class UnidadDto(
    val id: Long,
    val asignaturaId: Int,
    val titulo: String,
    val textoReferencia: String?,
    val codigoOa: String,
    val descripcionOa: String,
    val eje: String,
    val origen: String?,
    val estado: String,
    val creadaEn: Long,
    val modificadaEn: Long,
)

data class UnidadRequestDto(
    val asignaturaId: Int,
    val titulo: String,
    val textoReferencia: String,
    val codigoOa: String,
    val descripcionOa: String,
    val eje: String,
    val origen: String,
)

data class EstadoRequestDto(val estado: String)

data class ObservacionDto(
    val id: Long,
    val estudianteId: Long,
    val docenteId: Long,
    val codigoOa: String,
    val texto: String,
    val creadaEn: Long,
    val modificadaEn: Long,
)

data class ObservacionRequestDto(
    val estudianteId: Long,
    val docenteId: Long,
    val codigoOa: String,
    val texto: String,
)

/** Forma de todos los errores del microservicio (ManejadorErrores.java). */
data class ErrorApiDto(val mensaje: String?, val errores: Map<String, String>?)

// ------------------------------ API externa (Wikipedia) ------------------------------

/** Respuesta de GET https://es.wikipedia.org/api/rest_v1/page/summary/{titulo} */
data class ResumenWikiDto(
    val type: String?,          // "standard" o "disambiguation"
    val title: String?,
    val description: String?,
    val extract: String?,
    val thumbnail: ImagenWikiDto?,
    val content_urls: EnlacesWikiDto?,
)

data class ImagenWikiDto(val source: String?, val width: Int?, val height: Int?)
data class EnlacesWikiDto(val mobile: EnlaceWikiDto?)
data class EnlaceWikiDto(val page: String?)
