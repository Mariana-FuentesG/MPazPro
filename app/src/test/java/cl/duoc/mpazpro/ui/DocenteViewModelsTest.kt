package cl.duoc.mpazpro.ui

import androidx.lifecycle.SavedStateHandle
import cl.duoc.mpazpro.data.remote.ErrorRemoto
import cl.duoc.mpazpro.data.repository.AsignacionRepository
import cl.duoc.mpazpro.data.repository.AuthRepository
import cl.duoc.mpazpro.data.repository.CurriculoRepository
import cl.duoc.mpazpro.data.repository.EvaluacionRepository
import cl.duoc.mpazpro.data.repository.GeneradorInforme
import cl.duoc.mpazpro.data.repository.InformeEstudiante
import cl.duoc.mpazpro.data.repository.InformeRepository
import cl.duoc.mpazpro.data.repository.ObservacionRepository
import cl.duoc.mpazpro.data.repository.ResultadoOa
import cl.duoc.mpazpro.data.repository.ResumenOaCurso
import cl.duoc.mpazpro.domain.model.NivelLogro
import cl.duoc.mpazpro.domain.puertos.Avisador
import cl.duoc.mpazpro.ui.docente.AsignacionFormViewModel
import cl.duoc.mpazpro.ui.docente.DocenteViewModel
import cl.duoc.mpazpro.ui.docente.InformeState
import cl.duoc.mpazpro.ui.docente.InformeViewModel
import cl.duoc.mpazpro.util.Datos
import cl.duoc.mpazpro.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.LocalDate

class DocenteViewModelTest {
    @get:Rule val regla = MainDispatcherRule()

    @Test fun `panel muestra asignaciones, estudiantes y resumen por OA`() = runTest(regla.dispatcher) {
        val sesion = Datos.sesionCon(Datos.docente)
        val asignaciones = mockk<AsignacionRepository> { every { deDocente(200) } returns flowOf(listOf(Datos.asignacionDetalle())) }
        val auth = mockk<AuthRepository> { every { estudiantesDeCurso("2°A") } returns flowOf(listOf(Datos.estudiante)) }
        val evaluacion = mockk<EvaluacionRepository> { every { intentosObservados(301) } returns flowOf(emptyList()) }
        val informes = mockk<InformeRepository> {
            coEvery { resumenCurso("2°A", any()) } returns listOf(ResumenOaCurso(Datos.oaDetalle(), 1, 1, 80))
        }
        val vm = DocenteViewModel(sesion, asignaciones, auth, evaluacion, informes)
        backgroundScope.launch { vm.asignaciones.collect {} }
        backgroundScope.launch { vm.estudiantes.collect {} }
        backgroundScope.launch { vm.resumen.collect {} }

        assertEquals(1, vm.asignaciones.value?.size)
        assertEquals(listOf(Datos.estudiante), vm.estudiantes.value)
        assertEquals(80, vm.resumen.value?.single()?.promedio)
        vm.cerrarSesion()
        assertNull(sesion.usuario.value)
    }

    @Test fun `curso sin estudiantes tiene resumen vacio`() = runTest(regla.dispatcher) {
        val vm = DocenteViewModel(
            Datos.sesionCon(Datos.docente),
            mockk { every { deDocente(200) } returns flowOf(emptyList()) },
            mockk { every { estudiantesDeCurso("2°A") } returns flowOf(emptyList()) },
            mockk(),
            mockk { coEvery { resumenCurso("2°A", emptyList()) } returns emptyList() },
        )
        backgroundScope.launch { vm.resumen.collect {} }
        assertEquals(emptyList<ResumenOaCurso>(), vm.resumen.value)
    }
}

class AsignacionFormViewModelTest {
    @get:Rule val regla = MainDispatcherRule()

    private val curriculo = mockk<CurriculoRepository> { every { oaVisiblesDocente } returns flowOf(listOf(Datos.oaDetalle())) }
    private val asignaciones = mockk<AsignacionRepository>()
    private val avisador = mockk<Avisador> { every { avisar(any(), any(), any()) } returns true }
    private fun vm() = AsignacionFormViewModel(Datos.sesionCon(Datos.docente), curriculo, asignaciones, avisador)

    @Test fun `sin OA no se guarda y valida en vivo`() {
        val vm = vm()
        assertEquals("2°A", vm.ui.value.curso)
        assertEquals(1, vm.ui.value.oas.size)
        vm.guardar()
        assertEquals("Selecciona un objetivo de aprendizaje", vm.ui.value.errorOa)
        vm.curso("3°a")
        assertEquals("Formato de curso: 2°A", vm.ui.value.errorCurso)
        vm.hasta(LocalDate.now().minusDays(3))
        assertTrue(vm.ui.value.errorFechas != null)
        vm.desde(LocalDate.now())
        vm.oa(5)
        assertNull(vm.ui.value.errorOa)
    }

    @Test fun `intentos se mantienen entre 1 y 5`() {
        val vm = vm()
        repeat(10) { vm.sumarIntento(1) }
        assertEquals("5", vm.ui.value.maxIntentos)
        repeat(10) { vm.sumarIntento(-1) }
        assertEquals("1", vm.ui.value.maxIntentos)
        vm.maxIntentos("x7")
        assertEquals("7", vm.ui.value.maxIntentos)
    }

    @Test fun `no duplica un OA vigente`() {
        coEvery { asignaciones.vigentesMismoOa("2°A", 5) } returns 1
        val vm = vm()
        vm.oa(5)
        vm.guardar()
        assertEquals("Este OA ya está asignado y vigente para el curso", vm.ui.value.errorOa)
        coVerify(exactly = 0) { asignaciones.crear(any(), any(), any(), any(), any()) }
    }

    @Test fun `asignacion valida se guarda y notifica`() {
        coEvery { asignaciones.vigentesMismoOa("2°A", 5) } returns 0
        coEvery { asignaciones.crear(5, "2°A", any(), any(), 2) } returns 33L
        val vm = vm()
        vm.oa(5)
        vm.guardar()
        assertTrue(vm.ui.value.guardado)
        assertEquals(true, vm.ui.value.avisoEnviado)
        verify { avisador.avisar(33, "Actividad asignada a 2°A", any()) }
    }

    @Test fun `error del repositorio se muestra`() {
        coEvery { asignaciones.vigentesMismoOa(any(), any()) } returns 0
        coEvery { asignaciones.crear(any(), any(), any(), any(), any()) } throws IllegalArgumentException("La unidad no está autorizada por UTP")
        val vm = vm()
        vm.oa(5)
        vm.guardar()
        assertEquals("La unidad no está autorizada por UTP", vm.ui.value.errorGeneral)
        assertFalse(vm.ui.value.guardado)
    }
}

class InformeViewModelTest {
    @get:Rule val regla = MainDispatcherRule()

    private val informe = InformeEstudiante(
        estudiante = Datos.estudiante,
        resultados = listOf(ResultadoOa(Datos.oaDetalle(), 1, null, 80, NivelLogro.FORTALEZA, emptyList(), 3, 2)),
        porcentajeGlobal = 80, fortalezas = listOf("Matemática · MA02 OA 09"), refuerzos = emptyList(), emitidoEn = 0,
    )
    private val informes = mockk<InformeRepository> { coEvery { informeDe(301) } returns informe }
    private val observaciones = mockk<ObservacionRepository> {
        coEvery { listar(301) } returns listOf(Datos.observacion(1))
    }
    private val generador = mockk<GeneradorInforme>()
    private fun vm() = InformeViewModel(informes, observaciones, generador, SavedStateHandle(mapOf("estudianteId" to 301L)), regla.dispatcher)

    @Test fun `carga informe y observaciones del servidor`() {
        val vm = vm()
        assertEquals(80, vm.ui.value.informe?.porcentajeGlobal)
        assertEquals("MA02 OA 09", vm.ui.value.codigoOa)
        assertEquals(1, vm.ui.value.observaciones.size)
        assertFalse(vm.ui.value.cargando)
    }

    @Test fun `valida texto y confirmacion antes de enviar`() {
        val vm = vm()
        vm.texto("corto")
        vm.guardarObservacion()
        assertEquals("Mínimo 10 caracteres", vm.ui.value.errorTexto)
        assertEquals("Confirma que revisaste el informe", vm.ui.value.errorConfirmado)
        vm.texto("ahora es un texto suficientemente largo")
        assertNull(vm.ui.value.errorTexto)
        coVerify(exactly = 0) { observaciones.crear(any(), any(), any()) }
    }

    @Test fun `crear observacion hace POST y recarga la lista`() {
        coEvery { observaciones.crear(301, "MA02 OA 09", any()) } returns Datos.observacion(2)
        val vm = vm()
        vm.texto("Reconoce decenas y unidades sin apoyo")
        vm.confirmado(true)
        vm.guardarObservacion()
        assertEquals("Observación registrada e informe validado", vm.ui.value.mensaje)
        assertEquals("", vm.ui.value.texto)
        coVerify(exactly = 2) { observaciones.listar(301) }
        vm.mensaje(null)
        assertNull(vm.ui.value.mensaje)
    }

    @Test fun `editar observacion hace PUT`() {
        coEvery { observaciones.actualizar(1, 301, "MA02 OA 09", any()) } returns Datos.observacion(1, "Texto corregido y validado")
        val vm = vm()
        vm.editar(Datos.observacion(1))
        assertTrue(vm.ui.value.editando)
        vm.texto("Texto corregido y validado")
        vm.confirmado(true)
        vm.guardarObservacion()
        assertEquals("Observación actualizada", vm.ui.value.mensaje)
        assertFalse(vm.ui.value.editando)
    }

    @Test fun `cancelar edicion limpia el formulario`() {
        val vm = vm()
        vm.editar(Datos.observacion(1))
        vm.codigoOa("LE02 OA 05")
        vm.cancelarEdicion()
        assertFalse(vm.ui.value.editando)
        assertEquals("", vm.ui.value.texto)
    }

    @Test fun `eliminar observacion hace DELETE y la quita de la lista`() {
        coEvery { observaciones.eliminar(1) } returns Unit
        val vm = vm()
        vm.editar(Datos.observacion(1))
        vm.eliminarObservacion(1)
        assertTrue(vm.ui.value.observaciones.isEmpty())
        assertEquals("Observación eliminada", vm.ui.value.mensaje)
        assertFalse(vm.ui.value.editando)
    }

    @Test fun `errores del servidor se informan`() {
        coEvery { observaciones.listar(301) } throws ErrorRemoto("Sin conexión con el servidor", sinConexion = true)
        coEvery { observaciones.eliminar(1) } throws ErrorRemoto("No existe la observación 1", 404)
        coEvery { observaciones.crear(any(), any(), any()) } throws ErrorRemoto("Revisa los datos enviados", 400)
        val vm = vm()
        assertEquals("Sin conexión con el servidor", vm.ui.value.errorObservaciones)
        vm.eliminarObservacion(1)
        assertEquals("No existe la observación 1", vm.ui.value.mensaje)
        vm.texto("Un texto válido de observación")
        vm.confirmado(true)
        vm.guardarObservacion()
        assertEquals("Revisa los datos enviados", vm.ui.value.mensaje)
        assertFalse(vm.ui.value.guardandoObservacion)
    }

    @Test fun `exportar genera el PDF`() {
        val archivo = File("informe.pdf")
        every { generador.generarPdf(informe, any()) } returns archivo
        val vm = vm()
        vm.exportar(InformeState.AccionPdf.COMPARTIR)
        assertEquals(archivo, vm.ui.value.pdf)
        assertEquals(InformeState.AccionPdf.COMPARTIR, vm.ui.value.accionPdf)
        vm.accionPdfConsumida()
        assertNull(vm.ui.value.accionPdf)
    }

    @Test fun `informe que falla muestra el error`() {
        coEvery { informes.informeDe(301) } throws SecurityException("Sin acceso")
        val vm = vm()
        assertEquals("Sin acceso", vm.ui.value.error)
        assertNull(vm.ui.value.informe)
    }
}
