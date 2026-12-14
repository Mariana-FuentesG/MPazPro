package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.remote.dto.EstadoRequestDto
import cl.duoc.mpazpro.data.remote.dto.ObservacionDto
import cl.duoc.mpazpro.data.remote.dto.ObservacionRequestDto
import cl.duoc.mpazpro.data.remote.dto.UnidadDto
import cl.duoc.mpazpro.data.remote.dto.UnidadRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints del microservicio propio (carpeta backend/, Spring Boot).
 * Retrofit genera la implementación de esta interfaz.
 */
interface MPazApi {

    // ---------------- Unidades y OA (perfil UTP) ----------------
    @GET("api/unidades")
    suspend fun listarUnidades(): List<UnidadDto>

    @GET("api/unidades/{id}")
    suspend fun obtenerUnidad(@Path("id") id: Long): UnidadDto

    @POST("api/unidades")
    suspend fun crearUnidad(@Body cuerpo: UnidadRequestDto): UnidadDto

    @PUT("api/unidades/{id}")
    suspend fun actualizarUnidad(@Path("id") id: Long, @Body cuerpo: UnidadRequestDto): UnidadDto

    @PUT("api/unidades/{id}/estado")
    suspend fun cambiarEstado(@Path("id") id: Long, @Body cuerpo: EstadoRequestDto): UnidadDto

    @DELETE("api/unidades/{id}")
    suspend fun eliminarUnidad(@Path("id") id: Long): Response<Unit>

    // ---------------- Observaciones pedagógicas (perfil Docente) ----------------
    @GET("api/observaciones")
    suspend fun listarObservaciones(@Query("estudianteId") estudianteId: Long): List<ObservacionDto>

    @POST("api/observaciones")
    suspend fun crearObservacion(@Body cuerpo: ObservacionRequestDto): ObservacionDto

    @PUT("api/observaciones/{id}")
    suspend fun actualizarObservacion(@Path("id") id: Long, @Body cuerpo: ObservacionRequestDto): ObservacionDto

    @DELETE("api/observaciones/{id}")
    suspend fun eliminarObservacion(@Path("id") id: Long): Response<Unit>
}
