package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.remote.dto.LoginRequestDto
import cl.duoc.mpazpro.data.remote.dto.PerfilRequestDto
import cl.duoc.mpazpro.data.remote.dto.PreguntaRequestDto
import cl.duoc.mpazpro.data.remote.dto.RecuperarRequestDto
import cl.duoc.mpazpro.domain.model.DatosPerfil
import cl.duoc.mpazpro.domain.model.DatosRegistro
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.util.Datos
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException

/** Retrofit ↔ ms-usuarios con un servidor falso: rutas, verbos HTTP y JSON (EFT). */
class UsuariosApiTest {

    private val servidor = MockWebServer()
    private lateinit var api: UsuariosApi

    @Before fun iniciar() {
        servidor.start()
        api = ApiModule.usuariosApi(servidor.url("/").toString(), OkHttpClient())
    }

    @After fun detener() = servidor.shutdown()

    private fun json(cuerpo: String, codigo: Int = 200) =
        servidor.enqueue(MockResponse().setResponseCode(codigo).setHeader("Content-Type", "application/json").setBody(cuerpo))

    private val usuarioJson = """{"id":200,"nombre":"Docente Demo","rol":"DOCENTE","correo":"docente.a@mpaz.cl",
        "curso":"2A","docenteId":null,"pupiloId":null,"avatar":"A","creadoEn":1,"modificadoEn":2}"""

    @Test fun `POST login envia perfil y PIN`() = runTest {
        json(usuarioJson)
        val u = api.login(LoginRequestDto(200, "2000"))
        val req = servidor.takeRequest()
        assertEquals("POST", req.method)
        assertEquals("/api/auth/login", req.path)
        assertTrue(req.body.readUtf8().contains("\"pin\":\"2000\""))
        assertEquals("DOCENTE", u.rol)
    }

    @Test fun `login incorrecto llega como 401`() = runTest {
        json("""{"mensaje":"Perfil o PIN incorrecto","errores":{}}""", 401)
        val e = runCatching { llamar { api.login(LoginRequestDto(200, "0000")) } }.exceptionOrNull() as ErrorRemoto
        assertEquals(401, e.codigo)
        assertEquals("Perfil o PIN incorrecto", e.mensaje)
    }

    @Test fun `POST registro con el JSON del formulario`() = runTest {
        json(usuarioJson, 201)
        val datos = DatosRegistro(" Profe Nueva ", Rol.DOCENTE, " Profe@MPAZ.cl ", "5678", " 2°C ", 302, "📚", "¿Mascota?", " luna ")
        api.registrar(datos.aRequest())
        val req = servidor.takeRequest()
        val cuerpo = req.body.readUtf8()
        assertEquals("POST", req.method)
        assertEquals("/api/usuarios", req.path)
        assertTrue(cuerpo.contains("\"rol\":\"DOCENTE\""))
        assertTrue(cuerpo.contains("\"correo\":\"profe@mpaz.cl\""))
        assertTrue(cuerpo.contains("\"respuestaSeguridad\":\"luna\""))
        assertTrue(!cuerpo.contains("pupiloId\":302")) // un docente no envía pupilo
    }

    @Test fun `recuperacion en dos pasos`() = runTest {
        json("""{"usuarioId":200,"pregunta":"Mascota?"}""")
        assertEquals("Mascota?", api.preguntaSeguridad(PreguntaRequestDto("docente.a@mpaz.cl")).pregunta)
        assertEquals("/api/auth/recuperar/pregunta", servidor.takeRequest().path)

        json(usuarioJson)
        api.recuperar(RecuperarRequestDto("docente.a@mpaz.cl", "luna", "9999"))
        val req = servidor.takeRequest()
        assertEquals("/api/auth/recuperar", req.path)
        assertTrue(req.body.readUtf8().contains("\"nuevoPin\":\"9999\""))
    }

    @Test fun `GET lista con filtro, GET por id, PUT perfil y DELETE`() = runTest {
        json("[$usuarioJson]")
        assertEquals(1, api.listar("ESTUDIANTE").size)
        assertEquals("/api/usuarios?rol=ESTUDIANTE", servidor.takeRequest().path)

        json(usuarioJson)
        api.obtener(200)
        assertEquals("/api/usuarios/200", servidor.takeRequest().path)

        json(usuarioJson)
        api.actualizar(200, PerfilRequestDto("Profe Ana", "📚", null, "2000", "3333"))
        val put = servidor.takeRequest()
        assertEquals("PUT", put.method)
        assertEquals("/api/usuarios/200", put.path)

        servidor.enqueue(MockResponse().setResponseCode(204))
        assertTrue(api.eliminar(1001).isSuccessful)
        val del = servidor.takeRequest()
        assertEquals("DELETE", del.method)
        assertEquals("/api/usuarios/1001", del.path)
    }

    @Test fun `GET por id inexistente lanza HttpException 404`() = runTest {
        json("""{"mensaje":"No existe el usuario 9","errores":{}}""", 404)
        val e = runCatching { api.obtener(9) }.exceptionOrNull()
        assertTrue(e is HttpException && e.code() == 404)
    }
}

/** Traducciones JSON ↔ Room ↔ formularios de cuenta. */
class MapeosUsuariosTest {

    @Test fun `dto a entidad conserva el PIN escrito y los datos del rol`() {
        val u = Datos.usuarioDto(id = 401, nombre = "Apoderado Demo", rol = "APODERADO", curso = null, pupiloId = 302, avatar = null)
            .aEntidad(pin = "4000")
        assertEquals(Rol.APODERADO, u.rol)
        assertEquals("4000", u.pin)
        assertEquals(302L, u.pupiloId)
        assertEquals("🏡", u.avatar) // sin avatar → el del rol
        assertEquals("docente.a@mpaz.cl", u.correo)
    }

    @Test fun `rol desconocido se trata como estudiante`() {
        assertEquals(Rol.ESTUDIANTE, Datos.usuarioDto(rol = "SUPERADMIN").aEntidad("1234").rol)
    }

    @Test fun `registro de apoderado no envia curso y perfil limpia campos vacios`() {
        val r = DatosRegistro("Ana", Rol.APODERADO, "ana@mpaz.cl", "1111", "2°A", 302, "🏡", "¿P?", "r1").aRequest()
        assertNull(r.curso)
        assertEquals(302L, r.pupiloId)
        assertEquals("APODERADO", r.rol)

        val p = DatosPerfil(" Ana ", "🦊", "  ", "", "").aRequest()
        assertEquals("Ana", p.nombre)
        assertNull(p.correo)
        assertNull(p.pinActual)
        assertNull(p.pinNuevo)
        assertEquals("ana@mpaz.cl", DatosPerfil("Ana", "🦊", " ANA@mpaz.cl ", null, null).aRequest().correo)
    }
}
