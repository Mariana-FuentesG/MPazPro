package cl.duoc.mpazpro.util

import cl.duoc.mpazpro.data.local.entity.AsignacionDetalle
import cl.duoc.mpazpro.data.local.entity.AsignacionEntity
import cl.duoc.mpazpro.data.local.entity.ContenidoEntity
import cl.duoc.mpazpro.data.local.entity.ObjetivoEntity
import cl.duoc.mpazpro.data.local.entity.OaDetalle
import cl.duoc.mpazpro.data.local.entity.PreguntaEntity
import cl.duoc.mpazpro.data.local.entity.UnidadEntity
import cl.duoc.mpazpro.data.local.entity.UsuarioEntity
import cl.duoc.mpazpro.data.remote.dto.ObservacionDto
import cl.duoc.mpazpro.data.remote.dto.UnidadDto
import cl.duoc.mpazpro.data.remote.dto.UsuarioDto
import cl.duoc.mpazpro.data.repository.SesionRepository
import cl.duoc.mpazpro.domain.model.DatosUnidad
import cl.duoc.mpazpro.domain.model.Dificultad
import cl.duoc.mpazpro.domain.model.EstadoContenido
import cl.duoc.mpazpro.domain.model.Observacion
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.domain.model.TipoDesafio
import java.time.LocalDate

/** Datos ficticios reutilizados por todas las pruebas. */
object Datos {
    val utp = UsuarioEntity(id = 100, nombreFicticio = "UTP Demo", rol = Rol.UTP, pin = "1000")
    val docente = UsuarioEntity(id = 200, nombreFicticio = "Docente Demo 2°A", rol = Rol.DOCENTE, curso = "2°A", pin = "2000")
    val estudiante = UsuarioEntity(
        id = 301, nombreFicticio = "Zorro Azul", rol = Rol.ESTUDIANTE, curso = "2°A", docenteId = 200, pin = "1234", avatar = "🦊",
    )

    // EFT: 4.º rol. Apoderado de Búho Verde (302)
    val apoderado = UsuarioEntity(
        id = 401, nombreFicticio = "Apoderado Demo", rol = Rol.APODERADO, pin = "4000", avatar = "🏡",
        correo = "apoderado@mpaz.cl", pupiloId = 302,
    )

    fun usuarioDto(
        id: Long = 200, nombre: String = "Docente Demo 2°A", rol: String = "DOCENTE", curso: String? = "2°A",
        correo: String? = "docente.a@mpaz.cl", pupiloId: Long? = null, avatar: String? = "🍎",
    ) = UsuarioDto(
        id = id, nombre = nombre, rol = rol, correo = correo, curso = curso, docenteId = null, pupiloId = pupiloId,
        avatar = avatar, creadoEn = 1, modificadoEn = 2,
    )

    fun sesionCon(u: UsuarioEntity) = SesionRepository().apply { iniciar(u) }

    val hoy: Long get() = LocalDate.now().toEpochDay()

    fun unidad(id: Long = 1, estado: EstadoContenido = EstadoContenido.PUBLICADO, remotoId: Long? = 10) = UnidadEntity(
        id = id, asignaturaId = 2, titulo = "Sumo y resto hasta el 100", textoReferencia = "Texto base",
        estado = estado, utpResponsableId = 100, creadaEn = 0, modificadaEn = 0,
        origen = "Propio (equipo docente)", remotoId = remotoId,
    )

    fun objetivo(id: Long = 5, unidadId: Long = 1) =
        ObjetivoEntity(id = id, unidadId = unidadId, codigo = "MA02 OA 09", descripcion = "Sumar y restar hasta 100", eje = "Números")

    fun oaDetalle(oaId: Long = 5, estado: EstadoContenido = EstadoContenido.PUBLICADO) = OaDetalle(
        oaId = oaId, codigo = "MA02 OA 09", descripcion = "Sumar y restar hasta 100", eje = "Números",
        unidadId = 1, unidadTitulo = "Sumo y resto hasta el 100", unidadEstado = estado,
        asignaturaId = 2, asignaturaNombre = "Matemática", asignaturaIcono = "🔢", asignaturaColor = 0xFF1864AB,
    )

    fun unidadDto(id: Long = 10, codigo: String = "MA02 OA 09", estado: String = "PUBLICADO") = UnidadDto(
        id = id, asignaturaId = 2, titulo = "Sumo y resto hasta el 100", textoReferencia = "", codigoOa = codigo,
        descripcionOa = "Sumar y restar números hasta 100", eje = "Números", origen = "Propio (equipo docente)",
        estado = estado, creadaEn = 1, modificadaEn = 2,
    )

    val datosUnidad = DatosUnidad(
        asignaturaId = 4, titulo = "Trabajos de mi barrio", textoReferencia = "",
        codigoOa = " hi02 oa 12 ", descripcionOa = "Identificar trabajos del barrio y su aporte",
        eje = "Formación ciudadana", origen = "Propio (equipo docente)",
    )

    fun observacionDto(id: Long = 1, texto: String = "Avanza bien en sumas con decenas") =
        ObservacionDto(id = id, estudianteId = 301, docenteId = 200, codigoOa = "MA02 OA 09", texto = texto, creadaEn = 10, modificadaEn = 10)

    fun observacion(id: Long = 1, texto: String = "Avanza bien en sumas con decenas") =
        Observacion(id = id, estudianteId = 301, docenteId = 200, codigoOa = "MA02 OA 09", texto = texto, creadaEn = 10, modificadaEn = 10)

    fun pregunta(id: Long, correcta: Int = 0, final: Boolean = false, orden: Int = id.toInt()) = PreguntaEntity(
        id = id, oaId = 5, esPruebaFinal = final, tipo = TipoDesafio.SELECCION, enunciado = "¿Pregunta $id?",
        alternativas = listOf("A", "B", "C"), indiceCorrecto = correcta, explicacion = "Porque sí",
        dificultad = Dificultad.BASICA, orden = orden,
    )

    fun contenido(id: Long) = ContenidoEntity(
        id = id, oaId = 5, titulo = "Contenido $id", explicacion = "Explicación", instruccionAudio = "Audio",
        ejemploGuiado = "Ejemplo", apoyoVisual = "📚", orden = id.toInt(), origen = "Propio",
    )

    fun asignacion(id: Long = 7, maxIntentos: Int = 2, desde: Long = hoy - 1, hasta: Long = hoy + 7) = AsignacionEntity(
        id = id, oaId = 5, docenteId = 200, curso = "2°A", desdeEpochDay = desde, hastaEpochDay = hasta,
        maxIntentos = maxIntentos, creadaEn = 0,
    )

    fun asignacionDetalle(a: AsignacionEntity = asignacion()) = AsignacionDetalle(
        asignacion = a, oaCodigo = "MA02 OA 09", oaDescripcion = "Sumar y restar", asignaturaNombre = "Matemática",
        asignaturaIcono = "🔢", asignaturaColor = 0xFF1864AB,
    )
}
