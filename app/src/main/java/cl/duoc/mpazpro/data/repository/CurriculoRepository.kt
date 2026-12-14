package cl.duoc.mpazpro.data.repository

import androidx.room.withTransaction
import cl.duoc.mpazpro.data.local.MPazDatabase
import cl.duoc.mpazpro.data.local.entity.ContenidoEntity
import cl.duoc.mpazpro.data.local.entity.HistorialEntity
import cl.duoc.mpazpro.data.local.entity.ObjetivoEntity
import cl.duoc.mpazpro.data.local.entity.OaDetalle
import cl.duoc.mpazpro.data.local.entity.PreguntaEntity
import cl.duoc.mpazpro.data.local.entity.UnidadEntity
import cl.duoc.mpazpro.data.remote.ErrorRemoto
import cl.duoc.mpazpro.data.remote.MPazApi
import cl.duoc.mpazpro.data.remote.aDominio
import cl.duoc.mpazpro.data.remote.aRequest
import cl.duoc.mpazpro.data.remote.dto.EstadoRequestDto
import cl.duoc.mpazpro.data.remote.exigirExito
import cl.duoc.mpazpro.data.remote.llamar
import cl.duoc.mpazpro.domain.model.DatosUnidad
import cl.duoc.mpazpro.domain.model.EstadoContenido
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.domain.model.UnidadRemota
import cl.duoc.mpazpro.domain.sync.AccionSync
import cl.duoc.mpazpro.domain.sync.PlanSincronizacion
import kotlinx.coroutines.flow.Flow

/** Agrupa varias escrituras en Room para que se guarden todas o ninguna. */
fun interface Transaccion {
    suspend fun ejecutar(bloque: suspend () -> Unit)
}

/**
 * Currículo (unidades, OA, contenidos y preguntas).
 *
 * - El MICROSERVICIO es la fuente oficial de unidades y OA: crear, editar,
 *   cambiar estado y eliminar se hacen allá (POST, PUT, PUT /estado, DELETE).
 * - ROOM guarda una copia para que docentes y estudiantes trabajen aunque no haya
 *   conexión. Después de cada operación se copia la respuesta del servidor en Room.
 * - Contenidos y preguntas siguen siendo locales (semilla de la app).
 */
class CurriculoRepository(
    private val db: MPazDatabase,
    private val sesion: SesionRepository,
    private val api: MPazApi,
    private val transaccion: Transaccion = Transaccion { bloque -> db.withTransaction { bloque() } },
    private val ahora: () -> Long = System::currentTimeMillis,
) {
    private val dao get() = db.curriculoDao()

    val asignaturas get() = dao.observarAsignaturas()
    val unidades get() = dao.observarUnidades()
    val historial get() = db.historialDao().observar()
    val oaVisiblesDocente: Flow<List<OaDetalle>> get() = dao.observarOaVisiblesDocente()

    suspend fun unidad(id: Long) = dao.unidadPorId(id)
    suspend fun objetivosDeUnidad(id: Long) = dao.objetivosDeUnidad(id)
    suspend fun oa(id: Long) = dao.oaDetalle(id)
    suspend fun contenidos(oaId: Long): List<ContenidoEntity> = dao.contenidosDeOa(oaId)
    suspend fun practica(oaId: Long): List<PreguntaEntity> = dao.preguntasDeOa(oaId, esFinal = false)
    suspend fun pruebaFinal(oaId: Long): List<PreguntaEntity> = dao.preguntasDeOa(oaId, esFinal = true)
    suspend fun preguntas(ids: List<Long>) = dao.preguntasPorIds(ids)

    // ------------------------------- Microservicio -------------------------------

    /** GET /api/unidades y deja Room igual al servidor. Devuelve cuántas unidades se procesaron. */
    suspend fun sincronizar(): Int {
        val remotas = llamar { api.listarUnidades() }.map { it.aDominio() }
        val plan = PlanSincronizacion.planificar(remotas, dao.referenciasSincronizacion())
        transaccion.ejecutar { plan.forEach { aplicar(it) } }
        return plan.size
    }

    /** POST (nueva) o PUT (edición) /api/unidades. Devuelve el id LOCAL de la unidad. */
    suspend fun guardarUnidad(unidadIdLocal: Long?, datos: DatosUnidad): Long {
        val utp = sesion.exigirRol(Rol.UTP)
        val remota = if (unidadIdLocal == null) {
            llamar { api.crearUnidad(datos.aRequest()) }
        } else {
            val remotoId = remotoIdDe(unidadIdLocal)
            llamar { api.actualizarUnidad(remotoId, datos.aRequest()) }
        }.aDominio()

        var idLocal = unidadIdLocal ?: 0L
        transaccion.ejecutar {
            idLocal = if (unidadIdLocal == null) insertar(remota) else {
                aplicar(AccionSync.Actualizar(unidadIdLocal, null, remota)); unidadIdLocal
            }
        }
        registrar(idLocal, if (unidadIdLocal == null) "Creada (origen: ${datos.origen})" else "Editada (origen: ${datos.origen})", utp.id)
        return idLocal
    }

    /** PUT /api/unidades/{id}/estado: flujo de aprobación de UTP. */
    suspend fun cambiarEstado(unidadIdLocal: Long, nuevo: EstadoContenido) {
        val utp = sesion.exigirRol(Rol.UTP)
        val actual = dao.unidadPorId(unidadIdLocal) ?: throw ErrorRemoto("La unidad ya no existe")
        if (nuevo !in actual.estado.siguientesPermitidos()) throw ErrorRemoto("Transición no permitida")
        val remotoId = remotoIdDe(unidadIdLocal)
        val remota = llamar { api.cambiarEstado(remotoId, EstadoRequestDto(nuevo.name)) }.aDominio()
        transaccion.ejecutar { aplicar(AccionSync.Actualizar(unidadIdLocal, null, remota)) }
        registrar(unidadIdLocal, "${actual.estado.etiqueta} → ${remota.estado.etiqueta}", utp.id)
    }

    /** DELETE /api/unidades/{id}: solo unidades en borrador o deshabilitadas. */
    suspend fun eliminarUnidad(unidadIdLocal: Long) {
        val utp = sesion.exigirRol(Rol.UTP)
        val actual = dao.unidadPorId(unidadIdLocal) ?: throw ErrorRemoto("La unidad ya no existe")
        if (!actual.estado.eliminable) {
            throw ErrorRemoto("Solo se pueden eliminar unidades en borrador o deshabilitadas")
        }
        val remotoId = remotoIdDe(unidadIdLocal)
        llamar { api.eliminarUnidad(remotoId).exigirExito() }
        dao.eliminarUnidad(unidadIdLocal)
        registrar(unidadIdLocal, "Eliminada: ${actual.titulo}", utp.id)
    }

    // ------------------------------- Auxiliares -------------------------------

    /** Id en el servidor; si la unidad aún no lo tiene, sincroniza una vez para obtenerlo. */
    private suspend fun remotoIdDe(unidadIdLocal: Long): Long {
        dao.unidadPorId(unidadIdLocal)?.remotoId?.let { return it }
        sincronizar()
        return dao.unidadPorId(unidadIdLocal)?.remotoId
            ?: throw ErrorRemoto("Esta unidad todavía no está en el servidor")
    }

    private suspend fun aplicar(accion: AccionSync) {
        when (accion) {
            is AccionSync.Insertar -> insertar(accion.remota)
            is AccionSync.Eliminar -> dao.eliminarUnidad(accion.unidadId)
            is AccionSync.Actualizar -> {
                val r = accion.remota
                val local = dao.unidadPorId(accion.unidadId) ?: return
                dao.actualizarUnidad(
                    local.copy(
                        asignaturaId = r.asignaturaId, titulo = r.titulo, textoReferencia = r.textoReferencia,
                        estado = r.estado, origen = r.origen, remotoId = r.id, modificadaEn = r.modificadaEn,
                    ),
                )
                val oa = dao.objetivosDeUnidad(accion.unidadId).firstOrNull()
                if (oa == null) {
                    dao.insertarObjetivo(ObjetivoEntity(unidadId = accion.unidadId, codigo = r.codigoOa, descripcion = r.descripcionOa, eje = r.eje))
                } else {
                    dao.actualizarObjetivo(oa.copy(codigo = r.codigoOa, descripcion = r.descripcionOa, eje = r.eje))
                }
            }
        }
    }

    private suspend fun insertar(r: UnidadRemota): Long {
        val id = dao.insertarUnidad(
            UnidadEntity(
                asignaturaId = r.asignaturaId, titulo = r.titulo, textoReferencia = r.textoReferencia,
                estado = r.estado, utpResponsableId = sesion.usuario.value?.id ?: 0L,
                creadaEn = r.creadaEn, modificadaEn = r.modificadaEn, origen = r.origen, remotoId = r.id,
            ),
        )
        dao.insertarObjetivo(ObjetivoEntity(unidadId = id, codigo = r.codigoOa, descripcion = r.descripcionOa, eje = r.eje))
        return id
    }

    private suspend fun registrar(unidadId: Long, accion: String, usuarioId: Long) =
        db.historialDao().registrar(HistorialEntity(0, "Unidad", unidadId, accion, usuarioId, ahora()))
}
