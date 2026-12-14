package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.remote.dto.LoginRequestDto
import cl.duoc.mpazpro.data.remote.dto.PerfilRequestDto
import cl.duoc.mpazpro.data.remote.dto.PreguntaDto
import cl.duoc.mpazpro.data.remote.dto.PreguntaRequestDto
import cl.duoc.mpazpro.data.remote.dto.RecuperarRequestDto
import cl.duoc.mpazpro.data.remote.dto.RegistroRequestDto
import cl.duoc.mpazpro.data.remote.dto.UsuarioDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints del SEGUNDO microservicio propio: ms-usuarios (carpeta ms-usuarios/, puerto 9091).
 * Retrofit genera la implementación de esta interfaz.
 */
interface UsuariosApi {

    // ---------------- Autenticación ----------------
    @POST("api/auth/login")
    suspend fun login(@Body cuerpo: LoginRequestDto): UsuarioDto

    @POST("api/auth/recuperar/pregunta")
    suspend fun preguntaSeguridad(@Body cuerpo: PreguntaRequestDto): PreguntaDto

    @POST("api/auth/recuperar")
    suspend fun recuperar(@Body cuerpo: RecuperarRequestDto): UsuarioDto

    // ---------------- CRUD de usuarios ----------------
    @GET("api/usuarios")
    suspend fun listar(@Query("rol") rol: String? = null): List<UsuarioDto>

    @GET("api/usuarios/{id}")
    suspend fun obtener(@Path("id") id: Long): UsuarioDto

    @POST("api/usuarios")
    suspend fun registrar(@Body cuerpo: RegistroRequestDto): UsuarioDto

    @PUT("api/usuarios/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body cuerpo: PerfilRequestDto): UsuarioDto

    @DELETE("api/usuarios/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}
