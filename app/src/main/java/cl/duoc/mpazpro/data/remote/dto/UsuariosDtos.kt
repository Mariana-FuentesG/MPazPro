package cl.duoc.mpazpro.data.remote.dto

// ------------------------------ ms-usuarios (segundo microservicio) ------------------------------

data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val rol: String,
    val correo: String?,
    val curso: String?,
    val docenteId: Long?,
    val pupiloId: Long?,
    val avatar: String?,
    val creadoEn: Long,
    val modificadoEn: Long,
)

data class LoginRequestDto(val usuarioId: Long, val pin: String)

data class RegistroRequestDto(
    val nombre: String,
    val rol: String,
    val correo: String,
    val pin: String,
    val curso: String?,
    val pupiloId: Long?,
    val avatar: String,
    val preguntaSeguridad: String,
    val respuestaSeguridad: String,
)

data class PreguntaRequestDto(val correo: String)

data class PreguntaDto(val usuarioId: Long, val pregunta: String)

data class RecuperarRequestDto(val correo: String, val respuesta: String, val nuevoPin: String)

data class PerfilRequestDto(
    val nombre: String,
    val avatar: String,
    val correo: String?,
    val pinActual: String?,
    val pinNuevo: String?,
)
