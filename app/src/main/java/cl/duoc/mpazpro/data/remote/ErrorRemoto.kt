package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.remote.dto.ErrorApiDto
import com.google.gson.Gson
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Error de red ya traducido a un mensaje para el usuario.
 * [errores] trae el detalle por campo cuando el microservicio responde 400.
 */
class ErrorRemoto(
    val mensaje: String,
    val codigo: Int? = null,
    val errores: Map<String, String> = emptyMap(),
    /** true cuando no hubo respuesta (servidor apagado, sin internet, tiempo agotado). */
    val sinConexion: Boolean = false,
) : Exception(mensaje)

private val gson = Gson()

/** Convierte cualquier falla de Retrofit/OkHttp en [ErrorRemoto]. */
fun Throwable.comoErrorRemoto(): ErrorRemoto = when (this) {
    is ErrorRemoto -> this
    is HttpException -> {
        val cuerpo = runCatching { response()?.errorBody()?.string() }.getOrNull()
        val api = cuerpo?.let { runCatching { gson.fromJson(it, ErrorApiDto::class.java) }.getOrNull() }
        ErrorRemoto(
            mensaje = api?.mensaje ?: mensajePorCodigo(code()),
            codigo = code(),
            errores = api?.errores.orEmpty(),
        )
    }
    is IOException -> ErrorRemoto(
        "Sin conexión con el servidor. Revisa que el microservicio esté encendido.", sinConexion = true,
    )
    else -> ErrorRemoto(message ?: "Ocurrió un error inesperado")
}

private fun mensajePorCodigo(codigo: Int) = when (codigo) {
    400 -> "Revisa los datos enviados"
    404 -> "No se encontró el recurso"
    409 -> "La operación no está permitida en este estado"
    in 500..599 -> "El servidor tuvo un problema. Intenta de nuevo"
    else -> "Error de comunicación ($codigo)"
}

/**
 * Ejecuta una llamada remota y lanza [ErrorRemoto] si falla.
 * Así los repositorios no repiten try/catch.
 */
suspend fun <T> llamar(bloque: suspend () -> T): T =
    try {
        bloque()
    } catch (e: Throwable) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        throw e.comoErrorRemoto()
    }

/** Para DELETE: Retrofit devuelve Response sin lanzar en 4xx/5xx; aquí se convierte en error. */
fun Response<Unit>.exigirExito() {
    if (!isSuccessful) throw HttpException(this).comoErrorRemoto()
}
