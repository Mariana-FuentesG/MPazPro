package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.local.MPazDatabase
import cl.duoc.mpazpro.data.local.dao.CurriculoDao
import cl.duoc.mpazpro.data.local.dao.HistorialDao
import cl.duoc.mpazpro.data.remote.ErrorRemoto
import cl.duoc.mpazpro.data.remote.MPazApi
import cl.duoc.mpazpro.data.remote.dto.EstadoRequestDto
import cl.duoc.mpazpro.domain.model.EstadoContenido
import cl.duoc.mpazpro.domain.sync.RefUnidadLocal
import cl.duoc.mpazpro.util.Datos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class CurriculoRepositoryTest {

    private val db = mockk<MPazDatabase>()
    private val dao = mockk<CurriculoDao>(relaxed = true)
    private val historial = mockk<HistorialDao>(relaxed = true)
    private val api = mockk<MPazApi>()
    private lateinit var repo: CurriculoRepository

    @Before fun preparar() {
        every { db.curriculoDao() } returns dao
        every { db.historialDao() } returns historial
        repo = CurriculoRepository(db, Datos.sesionCon(Datos.utp), api, Transaccion { it() }, ahora = { 99L })
    }

    @Test fun `sincronizar actualiza, inserta y elimina segun el servidor`() = runTest {
        coEvery { api.listarUnidades() } returns listOf(Datos.unidadDto(10, "MA02 OA 09"), Datos.unidadDto(11, "CN02 OA 03"))
        coEvery { dao.referenciasSincronizacion() } returns listOf(
            RefUnidadLocal(1, null, 5, "MA02 OA 09"),
            RefUnidadLocal(2, 99, 6, "HI02 OA 11"),
        )
        coEvery { dao.unidadPorId(1) } returns Datos.unidad(1, remotoId = null)
        coEvery { dao.objetivosDeUnidad(1) } returns listOf(Datos.objetivo(5, 1))
        coEvery { dao.insertarUnidad(any()) } returns 3L

        assertEquals(3, repo.sincronizar())

        coVerify { dao.actualizarUnidad(match { it.id == 1L && it.remotoId == 10L && it.estado == EstadoContenido.PUBLICADO }) }
        coVerify { dao.actualizarObjetivo(match { it.id == 5L }) }
        coVerify { dao.insertarUnidad(match { it.remotoId == 11L }) }
        coVerify { dao.insertarObjetivo(match { it.unidadId == 3L && it.codigo == "CN02 OA 03" }) }
        coVerify { dao.eliminarUnidad(2L) }
    }

    @Test fun `sin conexion lanza ErrorRemoto y no toca Room`() = runTest {
        coEvery { api.listarUnidades() } throws IOException("apagado")
        val e = runCatching { repo.sincronizar() }.exceptionOrNull()
        assertTrue(e is ErrorRemoto && e.sinConexion)
        coVerify(exactly = 0) { dao.actualizarUnidad(any()) }
    }

    @Test fun `crear unidad envia POST y la guarda en Room`() = runTest {
        coEvery { api.crearUnidad(any()) } returns Datos.unidadDto(12, "HI02 OA 12", "BORRADOR")
        coEvery { dao.insertarUnidad(any()) } returns 8L

        assertEquals(8L, repo.guardarUnidad(null, Datos.datosUnidad))

        coVerify { api.crearUnidad(match { it.codigoOa == "HI02 OA 12" && it.asignaturaId == 4 }) }
        coVerify { historial.registrar(match { it.accion.startsWith("Creada") && it.fecha == 99L }) }
    }

    @Test fun `editar unidad envia PUT con el id del servidor`() = runTest {
        coEvery { dao.unidadPorId(1) } returns Datos.unidad(1, remotoId = 10)
        coEvery { dao.objetivosDeUnidad(1) } returns emptyList()
        coEvery { api.actualizarUnidad(10, any()) } returns Datos.unidadDto(10, estado = "EN_REVISION")

        assertEquals(1L, repo.guardarUnidad(1, Datos.datosUnidad))

        coVerify { dao.actualizarUnidad(match { it.estado == EstadoContenido.EN_REVISION }) }
        coVerify { dao.insertarObjetivo(match { it.unidadId == 1L }) }
        coVerify { historial.registrar(match { it.accion.startsWith("Editada") }) }
    }

    @Test fun `unidad sin id remoto sincroniza antes y falla si sigue sin existir`() = runTest {
        coEvery { dao.unidadPorId(1) } returns Datos.unidad(1, remotoId = null)
        coEvery { api.listarUnidades() } returns emptyList()
        coEvery { dao.referenciasSincronizacion() } returns emptyList()

        val e = runCatching { repo.guardarUnidad(1, Datos.datosUnidad) }.exceptionOrNull() as ErrorRemoto
        assertEquals("Esta unidad todavía no está en el servidor", e.mensaje)
        coVerify { api.listarUnidades() }
    }

    @Test fun `cambiar estado permitido usa PUT estado`() = runTest {
        coEvery { dao.unidadPorId(1) } returns Datos.unidad(1, EstadoContenido.EN_REVISION, remotoId = 10)
        coEvery { dao.objetivosDeUnidad(1) } returns listOf(Datos.objetivo())
        coEvery { api.cambiarEstado(10, EstadoRequestDto("AUTORIZADO")) } returns Datos.unidadDto(10, estado = "AUTORIZADO")

        repo.cambiarEstado(1, EstadoContenido.AUTORIZADO)

        coVerify { dao.actualizarUnidad(match { it.estado == EstadoContenido.AUTORIZADO }) }
        coVerify { historial.registrar(match { it.accion == "En revisión → Autorizado" }) }
    }

    @Test fun `cambio de estado no permitido no llama al servidor`() = runTest {
        coEvery { dao.unidadPorId(1) } returns Datos.unidad(1, EstadoContenido.BORRADOR)
        val e = runCatching { repo.cambiarEstado(1, EstadoContenido.PUBLICADO) }.exceptionOrNull()
        assertTrue(e is ErrorRemoto)
        coVerify(exactly = 0) { api.cambiarEstado(any(), any()) }
    }

    @Test fun `eliminar borrador envia DELETE y borra en Room`() = runTest {
        coEvery { dao.unidadPorId(1) } returns Datos.unidad(1, EstadoContenido.BORRADOR, remotoId = 10)
        coEvery { api.eliminarUnidad(10) } returns Response.success(Unit)

        repo.eliminarUnidad(1)

        coVerify { dao.eliminarUnidad(1) }
        coVerify { historial.registrar(match { it.accion.startsWith("Eliminada") }) }
    }

    @Test fun `no se elimina una unidad publicada`() = runTest {
        coEvery { dao.unidadPorId(1) } returns Datos.unidad(1, EstadoContenido.PUBLICADO)
        val e = runCatching { repo.eliminarUnidad(1) }.exceptionOrNull() as ErrorRemoto
        assertEquals("Solo se pueden eliminar unidades en borrador o deshabilitadas", e.mensaje)
        coVerify(exactly = 0) { api.eliminarUnidad(any()) }
    }

    @Test fun `si el servidor rechaza el DELETE se muestra su mensaje y no se borra local`() = runTest {
        coEvery { dao.unidadPorId(1) } returns Datos.unidad(1, EstadoContenido.DESHABILITADO, remotoId = 10)
        val cuerpo = """{"mensaje":"Solo borrador","errores":{}}""".toResponseBody("application/json".toMediaType())
        coEvery { api.eliminarUnidad(10) } returns Response.error(409, cuerpo)

        val e = runCatching { repo.eliminarUnidad(1) }.exceptionOrNull() as ErrorRemoto
        assertEquals("Solo borrador", e.mensaje)
        assertEquals(409, e.codigo)
        coVerify(exactly = 0) { dao.eliminarUnidad(any()) }
    }

    @Test fun `unidad inexistente`() = runTest {
        coEvery { dao.unidadPorId(9) } returns null
        assertTrue(runCatching { repo.eliminarUnidad(9) }.exceptionOrNull() is ErrorRemoto)
        assertTrue(runCatching { repo.cambiarEstado(9, EstadoContenido.AUTORIZADO) }.exceptionOrNull() is ErrorRemoto)
    }

    @Test fun `solo UTP puede modificar el curriculo`() = runTest {
        val repoDocente = CurriculoRepository(db, Datos.sesionCon(Datos.docente), api, Transaccion { it() })
        assertTrue(runCatching { repoDocente.guardarUnidad(null, Datos.datosUnidad) }.exceptionOrNull() is SecurityException)
    }

    @Test fun `lecturas locales delegan en el DAO`() = runTest {
        coEvery { dao.preguntasDeOa(5, false) } returns listOf(Datos.pregunta(1))
        coEvery { dao.preguntasDeOa(5, true) } returns listOf(Datos.pregunta(2, final = true))
        coEvery { dao.contenidosDeOa(5) } returns listOf(Datos.contenido(1))
        coEvery { dao.oaDetalle(5) } returns Datos.oaDetalle()
        coEvery { dao.preguntasPorIds(listOf(1L)) } returns listOf(Datos.pregunta(1))

        assertEquals(1, repo.practica(5).size)
        assertTrue(repo.pruebaFinal(5).single().esPruebaFinal)
        assertEquals(1, repo.contenidos(5).size)
        assertEquals("MA02 OA 09", repo.oa(5)?.codigo)
        assertEquals(1, repo.preguntas(listOf(1L)).size)
    }
}
