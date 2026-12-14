package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.local.MPazDatabase
import cl.duoc.mpazpro.data.local.entity.UsuarioEntity
import cl.duoc.mpazpro.data.remote.UsuariosApi
import cl.duoc.mpazpro.data.remote.aEntidad
import cl.duoc.mpazpro.data.remote.aRequest
import cl.duoc.mpazpro.data.remote.dto.PreguntaRequestDto
import cl.duoc.mpazpro.data.remote.dto.RecuperarRequestDto
import cl.duoc.mpazpro.data.remote.exigirExito
import cl.duoc.mpazpro.data.remote.llamar
import cl.duoc.mpazpro.domain.model.DatosPerfil
import cl.duoc.mpazpro.domain.model.DatosRegistro
import cl.duoc.mpazpro.domain.model.Permiso
import cl.duoc.mpazpro.domain.model.Rol
import kotlinx.coroutines.flow.Flow

/**
 * Cuentas de usuario (EFT): registro, recuperación de PIN, modificación de perfil y
 * eliminación de cuenta, todo contra el microservicio ms-usuarios. Room guarda una copia
 * de cada usuario para que el inicio de sesión funcione sin conexión.
 */
class CuentaRepository(
    private val db: MPazDatabase,
    private val sesion: SesionRepository,
    private val api: UsuariosApi,
) {
    private val dao get() = db.usuarioDao()

    /** Para el registro de apoderados: elegir a su pupilo/a. */
    fun estudiantes(): Flow<List<UsuarioEntity>> = dao.observarPorRol(Rol.ESTUDIANTE)

    /** POST /api/usuarios */
    suspend fun registrar(datos: DatosRegistro): UsuarioEntity {
        val u = llamar { api.registrar(datos.aRequest()) }.aEntidad(datos.pin)
        dao.guardar(u)
        return u
    }

    /** POST /api/auth/recuperar/pregunta — paso 1 de la recuperación. */
    suspend fun preguntaSeguridad(correo: String): String =
        llamar { api.preguntaSeguridad(PreguntaRequestDto(correo.trim().lowercase())) }.pregunta

    /** POST /api/auth/recuperar — paso 2: respuesta + nuevo PIN. */
    suspend fun recuperar(correo: String, respuesta: String, nuevoPin: String): UsuarioEntity {
        val u = llamar { api.recuperar(RecuperarRequestDto(correo.trim().lowercase(), respuesta.trim(), nuevoPin)) }
            .aEntidad(nuevoPin)
        dao.guardar(u)
        return u
    }

    /** PUT /api/usuarios/{id} — modificar perfil del usuario de la sesión. */
    suspend fun actualizarPerfil(datos: DatosPerfil): UsuarioEntity {
        sesion.exigirPermiso(Permiso.EDITAR_PERFIL)
        val actual = checkNotNull(sesion.usuario.value)
        val pin = datos.pinNuevo?.takeIf { it.isNotBlank() } ?: actual.pin
        val u = llamar { api.actualizar(actual.id, datos.aRequest()) }.aEntidad(pin)
        dao.guardar(u)
        sesion.actualizar(u)
        return u
    }

    /** DELETE /api/usuarios/{id} — elimina la propia cuenta y cierra la sesión. */
    suspend fun eliminarCuenta() {
        val perfil = sesion.exigirPermiso(Permiso.EDITAR_PERFIL)
        llamar { api.eliminar(perfil.id).exigirExito() }
        dao.eliminar(perfil.id)
        sesion.cerrar()
    }

    /**
     * GET /api/usuarios — trae a Room las cuentas creadas en otros dispositivos.
     * El servidor no envía PIN: se conserva el PIN local si ya existía.
     */
    suspend fun sincronizar(): Int {
        val remotos = llamar { api.listar() }
        remotos.forEach { dto -> dao.guardar(dto.aEntidad(dao.porId(dto.id)?.pin.orEmpty())) }
        return remotos.size
    }
}
