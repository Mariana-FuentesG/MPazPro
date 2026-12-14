package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.local.entity.UsuarioEntity
import cl.duoc.mpazpro.data.remote.dto.PerfilRequestDto
import cl.duoc.mpazpro.data.remote.dto.RegistroRequestDto
import cl.duoc.mpazpro.data.remote.dto.UsuarioDto
import cl.duoc.mpazpro.domain.model.DatosPerfil
import cl.duoc.mpazpro.domain.model.DatosRegistro
import cl.duoc.mpazpro.domain.model.OpcionesCuenta
import cl.duoc.mpazpro.domain.model.Rol

/**
 * JSON de ms-usuarios → fila de Room. El servidor nunca envía el PIN: se guarda el que
 * la persona acaba de escribir (o el que ya había) para poder entrar sin conexión.
 */
fun UsuarioDto.aEntidad(pin: String): UsuarioEntity {
    // Un rol desconocido se trata como el de menos privilegios.
    val r = runCatching { Rol.valueOf(rol) }.getOrDefault(Rol.ESTUDIANTE)
    return UsuarioEntity(
        id = id,
        nombreFicticio = nombre,
        rol = r,
        curso = curso,
        docenteId = docenteId,
        pin = pin,
        avatar = avatar ?: OpcionesCuenta.avatarPorDefecto(r),
        correo = correo,
        pupiloId = pupiloId,
    )
}

fun DatosRegistro.aRequest() = RegistroRequestDto(
    nombre = nombre.trim(),
    rol = rol.name,
    correo = correo.trim().lowercase(),
    pin = pin,
    curso = if (rol == Rol.DOCENTE) curso?.trim() else null,
    pupiloId = if (rol == Rol.APODERADO) pupiloId else null,
    avatar = avatar,
    preguntaSeguridad = pregunta,
    respuestaSeguridad = respuesta.trim(),
)

fun DatosPerfil.aRequest() = PerfilRequestDto(
    nombre = nombre.trim(),
    avatar = avatar,
    correo = correo?.trim()?.lowercase()?.takeIf { it.isNotEmpty() },
    pinActual = pinActual?.takeIf { it.isNotBlank() },
    pinNuevo = pinNuevo?.takeIf { it.isNotBlank() },
)
