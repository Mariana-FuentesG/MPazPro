package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.remote.dto.ResumenWikiDto
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * API EXTERNA: resumen de un artículo de Wikipedia en español (API REST pública
 * de Wikimedia, sin clave). Se usa como diccionario ilustrado: definición breve
 * + imagen. No toca la base local ni el microservicio propio.
 */
interface DiccionarioApi {
    @GET("api/rest_v1/page/summary/{titulo}")
    suspend fun resumen(@Path("titulo") titulo: String): ResumenWikiDto
}
