package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.remote.dto.ObservacionDto
import cl.duoc.mpazpro.data.remote.dto.ResumenWikiDto
import cl.duoc.mpazpro.data.remote.dto.UnidadDto
import cl.duoc.mpazpro.data.remote.dto.UnidadRequestDto
import cl.duoc.mpazpro.domain.model.DatosUnidad
import cl.duoc.mpazpro.domain.model.Definicion
import cl.duoc.mpazpro.domain.model.EstadoContenido
import cl.duoc.mpazpro.domain.model.Observacion
import cl.duoc.mpazpro.domain.model.ResultadoDiccionario
import cl.duoc.mpazpro.domain.model.UnidadRemota

/** Traducciones entre el JSON (DTO) y los modelos de dominio. */

fun UnidadDto.aDominio() = UnidadRemota(
    id = id,
    asignaturaId = asignaturaId.toLong(),
    titulo = titulo,
    textoReferencia = textoReferencia.orEmpty(),
    codigoOa = codigoOa,
    descripcionOa = descripcionOa,
    eje = eje,
    origen = origen ?: "Propio (equipo docente)",
    // Si el servidor enviara un estado desconocido, se trata como borrador (no visible).
    estado = runCatching { EstadoContenido.valueOf(estado) }.getOrDefault(EstadoContenido.BORRADOR),
    creadaEn = creadaEn,
    modificadaEn = modificadaEn,
)

fun DatosUnidad.aRequest() = UnidadRequestDto(
    asignaturaId = asignaturaId.toInt(),
    titulo = titulo.trim(),
    textoReferencia = textoReferencia.trim(),
    codigoOa = codigoOa.trim().uppercase(),
    descripcionOa = descripcionOa.trim(),
    eje = eje.trim(),
    origen = origen,
)

fun ObservacionDto.aDominio() = Observacion(id, estudianteId, docenteId, codigoOa, texto, creadaEn, modificadaEn)

/** Convierte el resumen de Wikipedia en el resultado que muestra el diccionario. */
fun ResumenWikiDto.aResultado(): ResultadoDiccionario = when {
    type == "disambiguation" -> ResultadoDiccionario.VariosSignificados(title.orEmpty())
    extract.isNullOrBlank() -> ResultadoDiccionario.NoEncontrada
    else -> ResultadoDiccionario.Encontrada(
        Definicion(
            titulo = title.orEmpty(),
            descripcion = description,
            texto = extract,
            imagenUrl = thumbnail?.source,
            enlace = content_urls?.mobile?.page,
        ),
    )
}
