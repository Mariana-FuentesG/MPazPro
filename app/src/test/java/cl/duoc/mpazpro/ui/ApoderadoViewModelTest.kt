package cl.duoc.mpazpro.ui

import cl.duoc.mpazpro.data.remote.ErrorRemoto
import cl.duoc.mpazpro.data.repository.InformeEstudiante
import cl.duoc.mpazpro.data.repository.InformeRepository
import cl.duoc.mpazpro.data.repository.ObservacionRepository
import cl.duoc.mpazpro.data.repository.ResultadoOa
import cl.duoc.mpazpro.domain.model.NivelLogro
import cl.duoc.mpazpro.ui.apoderado.ApoderadoViewModel
import cl.duoc.mpazpro.util.Datos
import cl.duoc.mpazpro.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** 4.º rol (EFT): inicio del apoderado, solo lectura del avance de su pupilo/a. */
class ApoderadoViewModelTest {
    @get:Rule val regla = MainDispatcherRule()

    private val pupilo = Datos.estudiante.copy(id = 302, nombreFicticio = "Búho Verde")
    private val informe = InformeEstudiante(
        estudiante = pupilo,
        resultados = listOf(ResultadoOa(Datos.oaDetalle(), 1, null, 70, NivelLogro.EN_DESARROLLO, emptyList(), 4, 3)),
        porcentajeGlobal = 70, fortalezas = emptyList(), refuerzos = emptyList(), emitidoEn = 0,
    )
    private val informes = mockk<InformeRepository>()
    private val observaciones = mockk<ObservacionRepository>()

    @Test fun `carga el avance y las observaciones de su pupilo`() {
        coEvery { informes.informeDe(302) } returns informe
        coEvery { observaciones.listar(302) } returns listOf(Datos.observacion(1))
        val vm = ApoderadoViewModel(Datos.sesionCon(Datos.apoderado), informes, observaciones)

        assertEquals(302L, vm.perfil.pupiloId)
        assertEquals("Bienvenido/a, Apoderado Demo", vm.perfil.saludo())
        assertFalse(vm.ui.value.cargando)
        assertEquals(70, vm.ui.value.informe?.porcentajeGlobal)
        assertEquals(1, vm.ui.value.observaciones.size)
        assertNull(vm.ui.value.errorObservaciones)
    }

    @Test fun `sin conexion con el microservicio igual muestra el avance local`() {
        coEvery { informes.informeDe(302) } returns informe
        coEvery { observaciones.listar(302) } throws ErrorRemoto("Sin conexión con el servidor", sinConexion = true)
        val vm = ApoderadoViewModel(Datos.sesionCon(Datos.apoderado), informes, observaciones)
        assertEquals("Búho Verde", vm.ui.value.informe?.estudiante?.nombreFicticio)
        assertEquals("Sin conexión con el servidor", vm.ui.value.errorObservaciones)

        // Reintentar vuelve a pedir ambas cosas
        coEvery { observaciones.listar(302) } returns emptyList()
        vm.cargar()
        assertNull(vm.ui.value.errorObservaciones)
        coVerify(exactly = 2) { informes.informeDe(302) }
    }

    @Test fun `error al cargar el informe`() {
        coEvery { informes.informeDe(302) } throws SecurityException("Solo puedes ver el informe de tu pupilo/a")
        coEvery { observaciones.listar(302) } returns emptyList()
        val vm = ApoderadoViewModel(Datos.sesionCon(Datos.apoderado), informes, observaciones)
        assertNull(vm.ui.value.informe)
        assertEquals("Solo puedes ver el informe de tu pupilo/a", vm.ui.value.error)
    }

    @Test fun `otro rol no puede abrir la pantalla del apoderado`() {
        val e = runCatching { ApoderadoViewModel(Datos.sesionCon(Datos.docente), informes, observaciones) }.exceptionOrNull()
        assertTrue(e is SecurityException)
    }
}
