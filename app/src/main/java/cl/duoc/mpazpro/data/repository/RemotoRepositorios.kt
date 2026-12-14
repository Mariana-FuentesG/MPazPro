package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.remote.DiccionarioApi
import cl.duoc.mpazpro.data.remote.MPazApi
import cl.duoc.mpazpro.data.remote.aDominio
import cl.duoc.mpazpro.data.remote.aResultado
import cl.duoc.mpazpro.data.remote.comoErrorRemoto
import cl.duoc.mpazpro.data.remote.dto.ObservacionRequestDto
import cl.duoc.mpazpro.data.remote.exigirExito
import cl.duoc.mpazpro.data.remote.llamar
import cl.duoc.mpazpro.domain.model.Observacion
import cl.duoc.mpazpro.domain.model.PerfilUsuario
import cl.duoc.mpazpro.domain.model.ResultadoDiccionario
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.domain.model.Vocabulario
import kotlinx.coroutines.CancellationException

/**
 * Observaciones pedagógicas: CRUD completo contra el microservicio.
 * Solo el perfil DOCENTE puede usarlas (bloqueo por rol).
 */
class ObservacionRepository(private val api: MPazApi, private val sesion: SesionRepository) {

    /** GET /api/observaciones?estudianteId= . EFT: el apoderado puede leer (no escribir) las de su pupilo/a. */
    suspend fun listar(estudianteId: Long): List<Observacion> {
        val perfil = sesion.exigirRol(Rol.DOCENTE, Rol.APODERADO).aPerfil()
        if (perfil is PerfilUsuario.Apoderado && !perfil.puedeVerA(estudianteId)) {
            throw SecurityException("Solo puedes ver las observaciones de tu pupilo/a")
        }
        return llamar { api.listarObservaciones(estudianteId) }.map { it.aDominio() }
    }

    /** POST /api/observaciones */
    suspend fun crear(estudianteId: Long, codigoOa: String, texto: String): Observacion {
        val docente = sesion.exigirRol(Rol.DOCENTE)
        return llamar {
            api.crearObservacion(ObservacionRequestDto(estudianteId, docente.id, codigoOa, texto.trim()))
        }.aDominio()
    }

    /** PUT /api/observaciones/{id} */
    suspend fun actualizar(id: Long, estudianteId: Long, codigoOa: String, texto: String): Observacion {
        val docente = sesion.exigirRol(Rol.DOCENTE)
        return llamar {
            api.actualizarObservacion(id, ObservacionRequestDto(estudianteId, docente.id, codigoOa, texto.trim()))
        }.aDominio()
    }

    /** DELETE /api/observaciones/{id} */
    suspend fun eliminar(id: Long) {
        sesion.exigirRol(Rol.DOCENTE)
        llamar { api.eliminarObservacion(id).exigirExito() }
    }
}

/**
 * Diccionario ilustrado: consume la API EXTERNA (Wikipedia en español).
 * Solo lee; no escribe en Room ni en el microservicio.
 */
class DiccionarioRepository(private val api: DiccionarioApi) {

    suspend fun buscar(palabra: String): ResultadoDiccionario {
        if (palabra.isBlank()) return ResultadoDiccionario.NoEncontrada
        return try {
            api.resumen(Vocabulario.normalizarTitulo(palabra)).aResultado()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val error = e.comoErrorRemoto()
            when {
                error.codigo == 404 -> ResultadoDiccionario.NoEncontrada
                error.sinConexion -> ResultadoDiccionario.Error("Sin conexión a internet. Intenta más tarde.")
                else -> ResultadoDiccionario.Error("El diccionario no respondió (${error.codigo})")
            }
        }
    }
}
