package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.remote.DiccionarioApi
import cl.duoc.mpazpro.data.remote.ErrorRemoto
import cl.duoc.mpazpro.data.remote.MPazApi
import cl.duoc.mpazpro.data.remote.dto.ResumenWikiDto
import cl.duoc.mpazpro.domain.model.ResultadoDiccionario
import cl.duoc.mpazpro.util.Datos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class ObservacionRepositoryTest {

    private val api = mockk<MPazApi>()
    private val repo = ObservacionRepository(api, Datos.sesionCon(Datos.docente))

    @Test fun `listar convierte las observaciones del servidor`() = runTest {
        coEvery { api.listarObservaciones(301) } returns listOf(Datos.observacionDto(1), Datos.observacionDto(2))
        assertEquals(listOf(1L, 2L), repo.listar(301).map { it.id })
    }

    @Test fun `crear envia el id del docente de la sesion`() = runTest {
        coEvery { api.crearObservacion(any()) } returns Datos.observacionDto(5)
        repo.crear(301, "MA02 OA 09", "  Texto de prueba suficiente  ")
        coVerify { api.crearObservacion(match { it.docenteId == 200L && it.texto == "Texto de prueba suficiente" }) }
    }

    @Test fun `actualizar usa PUT con el id`() = runTest {
        coEvery { api.actualizarObservacion(5, any()) } returns Datos.observacionDto(5, "Texto editado de prueba")
        assertEquals("Texto editado de prueba", repo.actualizar(5, 301, "MA02 OA 09", "Texto editado de prueba").texto)
    }

    @Test fun `eliminar exitoso y eliminar inexistente`() = runTest {
        coEvery { api.eliminarObservacion(5) } returns Response.success(Unit)
        repo.eliminar(5)
        coVerify { api.eliminarObservacion(5) }

        coEvery { api.eliminarObservacion(9) } returns Response.error(404, "{}".toResponseBody("application/json".toMediaType()))
        val e = runCatching { repo.eliminar(9) }.exceptionOrNull() as ErrorRemoto
        assertEquals(404, e.codigo)
    }

    @Test fun `un estudiante no puede leer observaciones`() = runTest {
        val repoEst = ObservacionRepository(api, Datos.sesionCon(Datos.estudiante))
        assertTrue(runCatching { repoEst.listar(301) }.exceptionOrNull() is SecurityException)
    }
}

class DiccionarioRepositoryTest {

    private val api = mockk<DiccionarioApi>()
    private val repo = DiccionarioRepository(api)

    @Test fun `encuentra una palabra y normaliza el titulo`() = runTest {
        coEvery { api.resumen("Cordillera_de_los_Andes") } returns
            ResumenWikiDto("standard", "Cordillera de los Andes", "Cadena montañosa", "Los Andes son...", null, null)
        val r = repo.buscar("cordillera de los Andes")
        assertTrue(r is ResultadoDiccionario.Encontrada)
    }

    @Test fun `404 significa palabra no encontrada`() = runTest {
        coEvery { api.resumen(any()) } throws HttpException(Response.error<Any>(404, "{}".toResponseBody(null)))
        assertEquals(ResultadoDiccionario.NoEncontrada, repo.buscar("xyz"))
    }

    @Test fun `sin internet muestra mensaje claro`() = runTest {
        coEvery { api.resumen(any()) } throws IOException("sin red")
        assertEquals(ResultadoDiccionario.Error("Sin conexión a internet. Intenta más tarde."), repo.buscar("Pudú"))
    }

    @Test fun `error del servidor externo`() = runTest {
        coEvery { api.resumen(any()) } throws HttpException(Response.error<Any>(503, "".toResponseBody(null)))
        val r = repo.buscar("Pudú") as ResultadoDiccionario.Error
        assertTrue(r.mensaje.contains("503"))
    }

    @Test fun `palabra vacia no consulta la API`() = runTest {
        assertEquals(ResultadoDiccionario.NoEncontrada, repo.buscar("  "))
        coVerify(exactly = 0) { api.resumen(any()) }
    }
}
