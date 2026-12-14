package cl.duoc.mpazpro.domain.model

/** Datos del formulario de registro (EFT). Solo DOCENTE y APODERADO crean su propia cuenta. */
data class DatosRegistro(
    val nombre: String,
    val rol: Rol,
    val correo: String,
    val pin: String,
    val curso: String?,
    val pupiloId: Long?,
    val avatar: String,
    val pregunta: String,
    val respuesta: String,
)

/** Datos del formulario "Mi perfil". El PIN solo cambia si se escribe uno nuevo. */
data class DatosPerfil(
    val nombre: String,
    val avatar: String,
    val correo: String?,
    val pinActual: String?,
    val pinNuevo: String?,
)

/** Opciones fijas de los formularios de cuenta. */
object OpcionesCuenta {
    val rolesRegistrables = listOf(Rol.DOCENTE, Rol.APODERADO)

    val avatares = listOf("🍎", "📐", "📚", "🏡", "🌳", "🎨", "⚽", "🦊", "🦉", "🐢", "🐬", "🐧", "🦌", "🙂")

    val preguntas = listOf(
        "¿Cómo se llamaba tu primera mascota?",
        "¿En qué ciudad naciste?",
        "¿Cuál es tu comida favorita?",
    )

    fun avatarPorDefecto(rol: Rol) = when (rol) {
        Rol.UTP -> "🗂️"
        Rol.DOCENTE -> "🍎"
        Rol.ESTUDIANTE -> "🙂"
        Rol.APODERADO -> "🏡"
    }
}
