package cl.duoc.mpazpro.ui

import androidx.lifecycle.SavedStateHandle
import cl.duoc.mpazpro.data.local.entity.ContenidoVistoEntity
import cl.duoc.mpazpro.data.local.entity.IntentoEntity
import cl.duoc.mpazpro.data.local.entity.ProgresoEntity
import cl.duoc.mpazpro.data.local.entity.RespuestaEntity
import cl.duoc.mpazpro.data.repository.AsignacionRepository
import cl.duoc.mpazpro.data.repository.CurriculoRepository
import cl.duoc.mpazpro.data.repository.DiccionarioRepository
import cl.duoc.mpazpro.data.repository.EvaluacionRepository
import cl.duoc.mpazpro.domain.model.Definicion
import cl.duoc.mpazpro.domain.model.ResultadoDiccionario
import cl.duoc.mpazpro.domain.model.Vocabulario
import cl.duoc.mpazpro.domain.puertos.Retroalimentacion
import cl.duoc.mpazpro.domain.rules.Habilitacion
import cl.duoc.mpazpro.ui.diccionario.DiccionarioViewModel
import cl.duoc.mpazpro.ui.estudiante.AprenderViewModel
import cl.duoc.mpazpro.ui.estudiante.EstudianteHomeViewModel
import cl.duoc.mpazpro.ui.estudiante.Feedback
import cl.duoc.mpazpro.ui.estudiante.PracticaViewModel
import cl.duoc.mpazpro.ui.estudiante.PruebaViewModel
import cl.duoc.mpazpro.ui.estudiante.RevisionViewModel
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

class EstudianteViewModelsTest {
    @get:Rule val regla = MainDispatcherRule()

    private val sesion = Datos.sesionCon(Datos.estudiante)
    private val asignaciones = mockk<AsignacionRepository> { coEvery { porId(7) } returns Datos.asignacion() }
    private val curriculo = mockk<CurriculoRepository>()
    private val evaluacion = mockk<EvaluacionRepository>(relaxed = true)
    private val retro = mockk<Retroalimentacion>(relaxed = true)
    private val conAsignacion = SavedStateHandle(mapOf("asignacionId" to 7L))

    @Test fun `inicio calcula el avance de cada asignatura`() = runTest(regla.dispatcher) {
        every { asignaciones.vigentesDeCurso("2°A") } returns flowOf(listOf(Datos.asignacionDetalle()))
        every { evaluacion.progreso(301) } returns flowOf(listOf(ProgresoEntity(301, 1, 5, true, 0)))
        every { evaluacion.contenidosVistos(301) } returns flowOf(listOf(ContenidoVistoEntity(301, 1, 5, 0)))
        coEvery { curriculo.contenidos(5) } returns listOf(Datos.contenido(1), Datos.contenido(2))
        coEvery { curriculo.practica(5) } returns listOf(Datos.pregunta(1), Datos.pregunta(2))

        val vm = EstudianteHomeViewModel(sesion, asignaciones, evaluacion, curriculo)
        backgroundScope.launch { vm.tarjetas.collect {} }

        assertEquals(0.5f, vm.tarjetas.value!!.single().avance)
        vm.cerrarSesion()
        assertNull(sesion.usuario.value)
    }

    @Test fun `aprender avanza y guarda cada contenido visto`() {
        coEvery { curriculo.contenidos(5) } returns listOf(Datos.contenido(1), Datos.contenido(2), Datos.contenido(3))
        coEvery { curriculo.oa(5) } returns Datos.oaDetalle()
        val vm = AprenderViewModel(sesion, asignaciones, curriculo, evaluacion, conAsignacion)

        assertEquals(1L, vm.ui.value.actual?.id)
        vm.ir(1)
        assertEquals(1, vm.ui.value.indice)
        vm.ir(10)
        assertTrue(vm.ui.value.esUltimo)
        vm.ir(-10)
        assertEquals(0, vm.ui.value.indice)
        coVerify(atLeast = 3) { evaluacion.marcarContenidoVisto(any()) }
    }

    @Test fun `practica da retroalimentacion y cuenta solo aciertos al primer intento`() {
        val p1 = Datos.pregunta(1, correcta = 0)
        val p2 = Datos.pregunta(2, correcta = 1)
        coEvery { curriculo.practica(5) } returns listOf(p1, p2)
        val vm = PracticaViewModel(sesion, asignaciones, curriculo, evaluacion, retro, conAsignacion)

        vm.elegir(2) // incorrecta
        assertEquals(Feedback.INCORRECTO, vm.ui.value.feedback)
        verify { retro.error() }
        vm.reintentar()
        assertEquals(Feedback.NINGUNO, vm.ui.value.feedback)
        vm.elegir(0) // correcta, pero no al primer intento
        assertEquals(Feedback.CORRECTO, vm.ui.value.feedback)
        assertEquals(0, vm.ui.value.correctasPrimerIntento)
        assertEquals(0.5f, vm.ui.value.fraccion)
        vm.elegir(1) // ya respondida: se ignora
        coVerify(exactly = 2) { evaluacion.guardarRespuestaPractica(p1, false) }

        vm.siguiente()
        vm.elegir(1) // correcta al primer intento
        assertEquals(1, vm.ui.value.correctasPrimerIntento)
        coVerify { evaluacion.guardarRespuestaPractica(p2, true) }
        vm.siguiente()
        assertTrue(vm.ui.value.terminado)
        verify { retro.logro() }
    }

    @Test fun `prueba final solo se entrega completa`() {
        val p1 = Datos.pregunta(1, correcta = 0, final = true)
        val p2 = Datos.pregunta(2, correcta = 1, final = true)
        coEvery { curriculo.oa(5) } returns Datos.oaDetalle()
        coEvery { curriculo.unidad(1) } returns Datos.unidad(1)
        coEvery { curriculo.pruebaFinal(5) } returns listOf(p1, p2)
        coEvery { evaluacion.verificarHabilitacion(any()) } returns Habilitacion.Permitida(1, 1)
        coEvery { evaluacion.rendirPrueba(any(), any()) } returns 77L
        val vm = PruebaViewModel(sesion, asignaciones, curriculo, evaluacion, retro, conAsignacion)

        assertEquals("Texto base", vm.ui.value.textoReferencia)
        vm.responder(1, 0)
        vm.enviar() // incompleta: no se envía
        coVerify(exactly = 0) { evaluacion.rendirPrueba(any(), any()) }

        vm.ir(1)
        assertEquals(p2, vm.ui.value.actual)
        vm.responder(2, 1)
        vm.revisar(true)
        assertTrue(vm.ui.value.revisando)
        vm.irA(0)
        assertFalse(vm.ui.value.revisando)
        assertTrue(vm.ui.value.completa)
        vm.enviar()
        assertEquals(77L, vm.ui.value.intentoId)
        verify { retro.logro() }
        coVerify { evaluacion.rendirPrueba(any(), mapOf(p1 to 0, p2 to 1)) }
    }

    @Test fun `prueba con error al guardar lo muestra`() {
        val p1 = Datos.pregunta(1, final = true)
        coEvery { curriculo.oa(5) } returns null
        coEvery { curriculo.pruebaFinal(5) } returns listOf(p1)
        coEvery { evaluacion.verificarHabilitacion(any()) } returns Habilitacion.Permitida(2, 0)
        coEvery { evaluacion.rendirPrueba(any(), any()) } throws IllegalStateException("Ya usaste tus 2 intentos")
        val vm = PruebaViewModel(sesion, asignaciones, curriculo, evaluacion, retro, conAsignacion)
        vm.responder(1, 0)
        vm.enviar()
        assertEquals("Ya usaste tus 2 intentos", vm.ui.value.error)
        assertFalse(vm.ui.value.enviando)
    }

    @Test fun `revision ordena las respuestas del intento`() {
        coEvery { evaluacion.intento(77) } returns IntentoEntity(77, 301, 7, 5, 1, 1, 2, 0)
        coEvery { evaluacion.respuestasDe(77) } returns listOf(RespuestaEntity(1, 77, 2, 0, false), RespuestaEntity(2, 77, 1, 0, true))
        coEvery { curriculo.preguntas(any()) } returns listOf(Datos.pregunta(1), Datos.pregunta(2, correcta = 1))
        val vm = RevisionViewModel(sesion, evaluacion, curriculo, SavedStateHandle(mapOf("intentoId" to 77L)))
        assertEquals(listOf(1L, 2L), vm.ui.value.filas.map { it.pregunta.id })
        assertEquals(1, vm.ui.value.puntaje)
        assertEquals(2, vm.ui.value.maximo)
    }
}

class DiccionarioViewModelTest {
    @get:Rule val regla = MainDispatcherRule()

    private val repo = mockk<DiccionarioRepository>()
    private val definicion = Definicion("Cóndor andino", "Ave", "El cóndor andino es un ave grande.", null, null)

    @Test fun `estudiante solo elige del vocabulario`() {
        coEvery { repo.buscar("Cóndor andino") } returns ResultadoDiccionario.Encontrada(definicion)
        val vm = DiccionarioViewModel(Datos.sesionCon(Datos.estudiante), repo)
        assertFalse(vm.ui.value.busquedaLibre)

        vm.elegir(Vocabulario.palabras.first { it.palabra == "Cóndor" })
        assertEquals("Cóndor", vm.ui.value.seleccion)
        assertEquals(ResultadoDiccionario.Encontrada(definicion), vm.ui.value.resultado)

        vm.consulta("cualquier cosa")
        vm.buscarConsulta() // ignorado para estudiantes
        coVerify(exactly = 1) { repo.buscar(any()) }
        vm.limpiar()
        assertNull(vm.ui.value.resultado)
    }

    @Test fun `docente puede buscar libremente con validacion`() {
        coEvery { repo.buscar("pudú") } returns ResultadoDiccionario.NoEncontrada
        val vm = DiccionarioViewModel(Datos.sesionCon(Datos.docente), repo)
        assertTrue(vm.ui.value.busquedaLibre)

        vm.consulta("a")
        vm.buscarConsulta()
        assertEquals("Escribe al menos 2 letras", vm.ui.value.errorConsulta)
        vm.consulta("123")
        vm.buscarConsulta()
        assertEquals("Usa solo letras", vm.ui.value.errorConsulta)
        vm.consulta("pudú")
        assertNull(vm.ui.value.errorConsulta)
        vm.buscarConsulta()
        assertEquals(ResultadoDiccionario.NoEncontrada, vm.ui.value.resultado)
        assertFalse(vm.ui.value.cargando)
    }

    @Test fun `UTP no tiene acceso al diccionario`() {
        val e = runCatching { DiccionarioViewModel(Datos.sesionCon(Datos.utp), repo) }.exceptionOrNull()
        assertTrue(e is SecurityException)
    }
}
