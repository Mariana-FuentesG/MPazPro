package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.remote.dto.EstadoRequestDto
import cl.duoc.mpazpro.data.remote.dto.ObservacionRequestDto
import cl.duoc.mpazpro.util.Datos
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Prueba la integración Retrofit ↔ microservicio con un servidor HTTP falso
 * (MockWebServer): rutas, métodos GET/POST/PUT/DELETE y lectura del JSON.
 */
class MPazApiTest {

    private val servidor = MockWebServer()
    private lateinit var api: MPazApi

    @Before fun iniciar() {
        servidor.start()
        api = ApiModule.mpazApi(servidor.url("/").toString(), OkHttpClient())
    }

    @After fun detener() = servidor.shutdown()

    private fun json(cuerpo: String, codigo: Int = 200) =
        servidor.enqueue(MockResponse().setResponseCode(codigo).setHeader("Content-Type", "application/json").setBody(cuerpo))

    private val unidadJson = """{"id":10,"asignaturaId":2,"titulo":"Sumo y resto","textoReferencia":"","codigoOa":"MA02 OA 09",
        "descripcionOa":"Sumar y restar","eje":"Números","origen":"Propio","estado":"PUBLICADO","creadaEn":1,"modificadaEn":2}"""

    @Test fun `GET lista de unidades`() = runTest {
        json("[$unidadJson]")
        val lista = api.listarUnidades()
        val req = servidor.takeRequest()
        assertEquals("GET", req.method)
        assertEquals("/api/unidades", req.path)
        assertEquals("MA02 OA 09", lista.single().codigoOa)
    }

    @Test fun `POST crea unidad enviando JSON`() = runTest {
        json(unidadJson, 201)
        api.crearUnidad(Datos.datosUnidad.aRequest())
        val req = servidor.takeRequest()
        assertEquals("POST", req.method)
        assertTrue(req.body.readUtf8().contains("\"codigoOa\":\"HI02 OA 12\""))
    }

    @Test fun `PUT edita y PUT estado`() = runTest {
        json(unidadJson); json(unidadJson)
        api.actualizarUnidad(10, Datos.datosUnidad.aRequest())
        api.cambiarEstado(10, EstadoRequestDto("AUTORIZADO"))
        assertEquals("PUT /api/unidades/10", servidor.takeRequest().let { "${it.method} ${it.path}" })
        val estado = servidor.takeRequest()
        assertEquals("/api/unidades/10/estado", estado.path)
        assertTrue(estado.body.readUtf8().contains("AUTORIZADO"))
    }

    @Test fun `DELETE unidad y observaciones con filtro`() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(204))
        json("[]")
        assertTrue(api.eliminarUnidad(10).isSuccessful)
        api.listarObservaciones(301)
        assertEquals("DELETE", servidor.takeRequest().method)
        assertEquals("/api/observaciones?estudianteId=301", servidor.takeRequest().path)
    }

    @Test fun `POST y PUT de observaciones`() = runTest {
        val obs = """{"id":1,"estudianteId":301,"docenteId":200,"codigoOa":"MA02 OA 09","texto":"Bien","creadaEn":1,"modificadaEn":1}"""
        json(obs, 201); json(obs); servidor.enqueue(MockResponse().setResponseCode(204))
        api.crearObservacion(ObservacionRequestDto(301, 200, "MA02 OA 09", "Bien hecho"))
        api.actualizarObservacion(1, ObservacionRequestDto(301, 200, "MA02 OA 09", "Bien hecho"))
        api.eliminarObservacion(1)
        assertEquals("POST", servidor.takeRequest().method)
        assertEquals("PUT /api/observaciones/1", servidor.takeRequest().let { "${it.method} ${it.path}" })
        assertEquals("DELETE", servidor.takeRequest().method)
    }

    @Test fun `diccionario llama al resumen con el titulo codificado`() = runTest {
        json("""{"type":"standard","title":"Pudú","extract":"Ciervo pequeño"}""")
        val dicc = ApiModule.diccionarioApi(servidor.url("/").toString(), ApiModule.clienteHttp(registrarTrafico = false))
        val r = dicc.resumen("Pudú")
        val req = servidor.takeRequest()
        assertEquals("/api/rest_v1/page/summary/Pud%C3%BA", req.path)
        assertTrue(req.getHeader("User-Agent")!!.startsWith("MPazPro2"))
        assertEquals("Ciervo pequeño", r.extract)
    }
}

class ErrorRemotoTest {

    @Test fun `400 del microservicio trae mensaje y errores por campo`() {
        val cuerpo = """{"mensaje":"Revisa los datos enviados","errores":{"codigoOa":"Formato esperado: MA02 OA 09"}}"""
        val e = HttpException(Response.error<Any>(400, cuerpo.toResponseBody("application/json".toMediaType()))).comoErrorRemoto()
        assertEquals("Revisa los datos enviados", e.mensaje)
        assertEquals("Formato esperado: MA02 OA 09", e.errores["codigoOa"])
        assertEquals(400, e.codigo)
    }

    @Test fun `cuerpo no JSON usa un mensaje por codigo`() {
        val e = HttpException(Response.error<Any>(500, "<html>".toResponseBody(null))).comoErrorRemoto()
        assertEquals("El servidor tuvo un problema. Intenta de nuevo", e.mensaje)
        assertEquals("No se encontró el recurso", HttpException(Response.error<Any>(404, "".toResponseBody(null))).comoErrorRemoto().mensaje)
        assertEquals("La operación no está permitida en este estado", HttpException(Response.error<Any>(409, "".toResponseBody(null))).comoErrorRemoto().mensaje)
        assertEquals("Revisa los datos enviados", HttpException(Response.error<Any>(400, "".toResponseBody(null))).comoErrorRemoto().mensaje)
        assertEquals("Error de comunicación (418)", HttpException(Response.error<Any>(418, "".toResponseBody(null))).comoErrorRemoto().mensaje)
    }

    @Test fun `sin red y errores genericos`() {
        assertTrue(IOException().comoErrorRemoto().sinConexion)
        assertEquals("boom", IllegalStateException("boom").comoErrorRemoto().mensaje)
        val original = ErrorRemoto("ya traducido")
        assertTrue(original.comoErrorRemoto() === original)
    }

    @Test fun `llamar traduce la excepcion`() = runTest {
        val e = runCatching { llamar { throw IOException("x") } }.exceptionOrNull()
        assertTrue(e is ErrorRemoto && e.sinConexion)
        assertEquals(5, llamar { 5 })
    }
}
