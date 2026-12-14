package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.local.MPazDatabase
import cl.duoc.mpazpro.data.local.dao.AsignacionDao
import cl.duoc.mpazpro.data.local.dao.EvaluacionDao
import cl.duoc.mpazpro.data.local.dao.UsuarioDao
import cl.duoc.mpazpro.data.remote.ErrorRemoto
import cl.duoc.mpazpro.data.remote.MPazApi
import cl.duoc.mpazpro.data.remote.UsuariosApi
import cl.duoc.mpazpro.data.remote.dto.PreguntaDto
import cl.duoc.mpazpro.domain.model.DatosPerfil
import cl.duoc.mpazpro.domain.model.DatosRegistro
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.util.Datos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/** Cuentas contra ms-usuarios: registro, recuperación, perfil, eliminación y sincronización (EFT). */
class CuentaRepositoryTest {

    private val db = mockk<MPazDatabase>()
    private val usuarios = mockk<UsuarioDao>(relaxed = true)
    private val api = mockk<UsuariosApi>()

    @Before fun preparar() {
        every { db.usuarioDao() } returns usuarios
    }

    private fun repo(sesion: SesionRepository = SesionRepository()) = CuentaRepository(db, sesion, api)

    private val registro = DatosRegistro("Profe Nueva", Rol.DOCENTE, "profe@mpaz.cl", "5678", "2°C", null, "📚", "¿Mascota?", "luna")

    @Test fun `registrar hace POST y guarda la cuenta en Room con el PIN escrito`() = runTest {
        coEvery { api.registrar(any()) } returns Datos.usuarioDto(id = 1000, nombre = "Profe Nueva", curso = "2°C")
        val u = repo().registrar(registro)
        assertEquals(1000L, u.id)
        assertEquals("5678", u.pin)
        coVerify { api.registrar(match { it.rol == "DOCENTE" && it.curso == "2°C" }) }
        coVerify { usuarios.guardar(match { it.id == 1000L && it.pin == "5678" }) }
    }

    @Test fun `registro rechazado por el servidor no guarda nada`() = runTest {
        val cuerpo = """{"mensaje":"Ya existe una cuenta con ese correo","errores":{}}""".toResponseBody("application/json".toMediaType())
        coEvery { api.registrar(any()) } throws retrofit2.HttpException(Response.error<Any>(409, cuerpo))
        val e = runCatching { repo().registrar(registro) }.exceptionOrNull() as ErrorRemoto
        assertEquals(409, e.codigo)
        assertEquals("Ya existe una cuenta con ese correo", e.mensaje)
        coVerify(exactly = 0) { usuarios.guardar(any()) }
    }

    @Test fun `recuperar en dos pasos actualiza el PIN local`() = runTest {
        coEvery { api.preguntaSeguridad(any()) } returns PreguntaDto(200, "¿Mascota?")
        assertEquals("¿Mascota?", repo().preguntaSeguridad(" Docente.A@mpaz.cl "))
        coVerify { api.preguntaSeguridad(match { it.correo == "docente.a@mpaz.cl" }) }

        coEvery { api.recuperar(any()) } returns Datos.usuarioDto()
        val u = repo().recuperar("docente.a@mpaz.cl", " luna ", "9999")
        assertEquals("9999", u.pin)
        coVerify { api.recuperar(match { it.respuesta == "luna" && it.nuevoPin == "9999" }) }
        coVerify { usuarios.guardar(match { it.pin == "9999" }) }
    }

    @Test fun `actualizar perfil hace PUT, guarda y refresca la sesion`() = runTest {
        val sesion = Datos.sesionCon(Datos.docente)
        coEvery { api.actualizar(200, any()) } returns Datos.usuarioDto(nombre = "Profe Ana", avatar = "📚")

        // Sin PIN nuevo: se conserva el PIN que había
        val u = repo(sesion).actualizarPerfil(DatosPerfil("Profe Ana", "📚", "docente.a@mpaz.cl", null, null))
        assertEquals("2000", u.pin)
        assertEquals("Profe Ana", sesion.usuario.value?.nombreFicticio)

        // Con PIN nuevo: queda el nuevo
        val u2 = repo(sesion).actualizarPerfil(DatosPerfil("Profe Ana", "📚", null, "2000", "3333"))
        assertEquals("3333", u2.pin)
        coVerify { api.actualizar(200, match { it.pinActual == "2000" && it.pinNuevo == "3333" }) }
    }

    @Test fun `sin sesion no se puede editar el perfil`() = runTest {
        val e = runCatching { repo().actualizarPerfil(DatosPerfil("Ana", "🦊", null, null, null)) }.exceptionOrNull()
        assertTrue(e is SecurityException)
    }

    @Test fun `eliminar cuenta hace DELETE, borra en Room y cierra la sesion`() = runTest {
        val sesion = Datos.sesionCon(Datos.apoderado.copy(id = 1001))
        coEvery { api.eliminar(1001) } returns Response.success(Unit)
        repo(sesion).eliminarCuenta()
        coVerify { usuarios.eliminar(1001) }
        assertNull(sesion.usuario.value)
    }

    @Test fun `eliminar cuenta demo rechazada no borra local`() = runTest {
        val sesion = Datos.sesionCon(Datos.docente)
        coEvery { api.eliminar(200) } returns Response.error(409, "{}".toResponseBody("application/json".toMediaType()))
        val e = runCatching { repo(sesion).eliminarCuenta() }.exceptionOrNull() as ErrorRemoto
        assertEquals(409, e.codigo)
        coVerify(exactly = 0) { usuarios.eliminar(any()) }
        assertEquals(Datos.docente, sesion.usuario.value)
    }

    @Test fun `sincronizar trae las cuentas y conserva el PIN local`() = runTest {
        coEvery { api.listar(null) } returns listOf(Datos.usuarioDto(), Datos.usuarioDto(id = 1002, nombre = "Nueva"))
        coEvery { usuarios.porId(200) } returns Datos.docente
        coEvery { usuarios.porId(1002) } returns null
        assertEquals(2, repo().sincronizar())
        coVerify { usuarios.guardar(match { it.id == 200L && it.pin == "2000" }) }
        coVerify { usuarios.guardar(match { it.id == 1002L && it.pin == "" }) }
    }

    @Test fun `lista de estudiantes para elegir pupilo`() = runTest {
        every { usuarios.observarPorRol(Rol.ESTUDIANTE) } returns flowOf(listOf(Datos.estudiante))
        assertEquals(listOf(Datos.estudiante), repo().estudiantes().first())
    }
}

/** Inicio de sesión contra ms-usuarios con respaldo local sin conexión (EFT). */
class AuthRemotoTest {

    private val db = mockk<MPazDatabase>()
    private val usuarios = mockk<UsuarioDao>(relaxed = true)
    private val api = mockk<UsuariosApi>()
    private val sesion = SesionRepository()
    private val auth by lazy { AuthRepository(db, sesion, api) }

    @Before fun preparar() {
        every { db.usuarioDao() } returns usuarios
    }

    @Test fun `login en el servidor abre la sesion y actualiza la copia local`() = runTest {
        coEvery { api.login(any()) } returns Datos.usuarioDto()
        val r = auth.ingresar(200, "2000") as ResultadoLogin.Exito
        assertFalse(r.sinConexion)
        assertEquals(200L, sesion.usuario.value?.id)
        coVerify { usuarios.guardar(match { it.id == 200L && it.pin == "2000" }) }
        coVerify(exactly = 0) { usuarios.porId(any()) }
    }

    @Test fun `PIN incorrecto segun el servidor no revisa la copia local`() = runTest {
        val cuerpo = """{"mensaje":"Perfil o PIN incorrecto","errores":{}}""".toResponseBody("application/json".toMediaType())
        coEvery { api.login(any()) } throws retrofit2.HttpException(Response.error<Any>(401, cuerpo))
        assertEquals(ResultadoLogin.PinIncorrecto, auth.ingresar(200, "0000"))
        assertNull(sesion.usuario.value)
        coVerify(exactly = 0) { usuarios.porId(any()) }
    }

    @Test fun `sin conexion valida con Room y lo informa`() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")
        coEvery { usuarios.porId(200) } returns Datos.docente
        val r = auth.ingresar(200, "2000") as ResultadoLogin.Exito
        assertTrue(r.sinConexion)
        assertEquals(ResultadoLogin.PinIncorrecto, auth.ingresar(200, "1111"))
    }

    @Test fun `una cuenta sincronizada sin PIN local no entra sin conexion`() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")
        coEvery { usuarios.porId(1002) } returns Datos.docente.copy(id = 1002, pin = "")
        assertEquals(ResultadoLogin.PinIncorrecto, auth.ingresar(1002, ""))
    }
}

/** 4.º rol: el apoderado solo puede leer el informe y las observaciones de SU pupilo/a. */
class ApoderadoAccesoTest {

    private val db = mockk<MPazDatabase>()
    private val usuarios = mockk<UsuarioDao>(relaxed = true)
    private val evaluacion = mockk<EvaluacionDao>(relaxed = true)
    private val asignaciones = mockk<AsignacionDao>(relaxed = true)
    private val mpazApi = mockk<MPazApi>()
    private val sesion = Datos.sesionCon(Datos.apoderado)
    private val pupilo = Datos.estudiante.copy(id = 302, nombreFicticio = "Búho Verde")

    @Before fun preparar() {
        every { db.usuarioDao() } returns usuarios
        every { db.evaluacionDao() } returns evaluacion
        every { db.asignacionDao() } returns asignaciones
        every { db.curriculoDao() } returns mockk(relaxed = true)
    }

    @Test fun `ve el informe de su pupilo usando las asignaciones de su docente`() = runTest {
        coEvery { usuarios.porId(302) } returns pupilo
        every { asignaciones.observarDeDocente(200) } returns flowOf(emptyList())
        val inf = InformeRepository(db, sesion).informeDe(302)
        assertEquals("Búho Verde", inf.estudiante.nombreFicticio)
        io.mockk.verify { asignaciones.observarDeDocente(200) }
    }

    @Test fun `no ve el informe de otro estudiante`() = runTest {
        val e = runCatching { InformeRepository(db, sesion).informeDe(301) }.exceptionOrNull()
        assertTrue(e is SecurityException)
    }

    @Test fun `lee las observaciones de su pupilo pero no las de otro`() = runTest {
        coEvery { mpazApi.listarObservaciones(302) } returns listOf(Datos.observacionDto(1))
        val repo = ObservacionRepository(mpazApi, sesion)
        assertEquals(1, repo.listar(302).size)
        assertTrue(runCatching { repo.listar(301) }.exceptionOrNull() is SecurityException)
        // y no puede escribir
        assertTrue(runCatching { repo.crear(302, "MA02 OA 09", "Texto suficientemente largo") }.exceptionOrNull() is SecurityException)
    }
}
