package cl.duoc.mpazpro.ui

import androidx.lifecycle.SavedStateHandle
import cl.duoc.mpazpro.data.local.entity.AsignaturaEntity
import cl.duoc.mpazpro.data.remote.ErrorRemoto
import cl.duoc.mpazpro.data.repository.AuthRepository
import cl.duoc.mpazpro.data.repository.CurriculoRepository
import cl.duoc.mpazpro.data.repository.ResultadoLogin
import cl.duoc.mpazpro.domain.model.EstadoContenido
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.ui.login.LoginViewModel
import cl.duoc.mpazpro.ui.utp.ConexionUi
import cl.duoc.mpazpro.ui.utp.UnidadFormState.Campo
import cl.duoc.mpazpro.ui.utp.UnidadFormViewModel
import cl.duoc.mpazpro.ui.utp.UtpViewModel
import cl.duoc.mpazpro.util.Datos
import cl.duoc.mpazpro.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {
    @get:Rule val regla = MainDispatcherRule()

    private val auth = mockk<AuthRepository> {
        every { perfiles } returns flowOf(listOf(Datos.estudiante, Datos.docente))
    }

    @Test fun `filtra perfiles por rol`() {
        val vm = LoginViewModel(auth)
        assertEquals(listOf(Datos.estudiante), vm.ui.value.perfilesFiltrados)
        vm.elegirRol(Rol.DOCENTE)
        assertEquals(listOf(Datos.docente), vm.ui.value.perfilesFiltrados)
    }

    @Test fun `ingresar sin perfil ni pin muestra errores y sacude`() {
        val vm = LoginViewModel(auth)
        vm.ingresar()
        assertEquals("Elige tu perfil para continuar", vm.ui.value.errorPerfil)
        assertEquals("Escribe tu PIN", vm.ui.value.errorPin)
        assertEquals(1, vm.ui.value.intentosFallidos)
        // Tras el primer intento, el error se recalcula mientras escribe
        vm.cambiarPin("12")
        assertEquals("El PIN tiene 4 números", vm.ui.value.errorPin)
        vm.cambiarPin("123456")
        assertEquals("1234", vm.ui.value.pin)
    }

    @Test fun `pin correcto navega al rol`() {
        coEvery { auth.ingresar(301, "1234") } returns ResultadoLogin.Exito(Datos.estudiante)
        val vm = LoginViewModel(auth)
        vm.elegirPerfil(301)
        vm.cambiarPin("1234")
        assertTrue(vm.ui.value.pinValido)
        vm.ingresar()
        assertEquals(Rol.ESTUDIANTE, vm.ui.value.ingresoComo)
        vm.navegacionConsumida()
        assertNull(vm.ui.value.ingresoComo)
        assertEquals("", vm.ui.value.pin)
    }

    @Test fun `pin incorrecto`() {
        coEvery { auth.ingresar(301, "0000") } returns ResultadoLogin.PinIncorrecto
        val vm = LoginViewModel(auth)
        vm.elegirPerfil(301)
        vm.cambiarPin("0000")
        vm.ingresar()
        assertTrue(vm.ui.value.errorPin!!.startsWith("PIN incorrecto"))
        assertFalse(vm.ui.value.cargando)
    }
}

class UtpViewModelTest {
    @get:Rule val regla = MainDispatcherRule()

    private val curriculo = mockk<CurriculoRepository> {
        every { unidades } returns flowOf(emptyList())
        every { historial } returns flowOf(emptyList())
    }

    @Test fun `al abrir sincroniza con el servidor`() = runTest(regla.dispatcher) {
        coEvery { curriculo.sincronizar() } returns 5
        val vm = UtpViewModel(curriculo)
        assertEquals(ConexionUi(), vm.conexion.value)
        backgroundScope.launch { vm.unidades.collect {} }
        backgroundScope.launch { vm.historial.collect {} }
        assertEquals(emptyList<Any>(), vm.unidades.value)
        coVerify { curriculo.sincronizar() }
    }

    @Test fun `sin conexion muestra el aviso`() {
        coEvery { curriculo.sincronizar() } throws ErrorRemoto("Sin conexión con el servidor", sinConexion = true)
        val vm = UtpViewModel(curriculo)
        assertEquals("Sin conexión con el servidor", vm.conexion.value.error)
        assertFalse(vm.conexion.value.sincronizando)
    }

    @Test fun `cambiar estado y eliminar informan el resultado`() {
        coEvery { curriculo.sincronizar() } returns 0
        coEvery { curriculo.cambiarEstado(1, EstadoContenido.AUTORIZADO) } returns Unit
        coEvery { curriculo.eliminarUnidad(2) } throws ErrorRemoto("Solo borrador")
        val vm = UtpViewModel(curriculo)

        vm.cambiarEstado(1, EstadoContenido.AUTORIZADO)
        assertEquals("Unidad movida a «Autorizado»", vm.mensaje.value)
        vm.mensajeMostrado()
        assertNull(vm.mensaje.value)

        vm.eliminar(2)
        assertEquals("Solo borrador", vm.mensaje.value)
    }

    @Test fun `eliminar exitoso y cambio de estado fallido`() {
        coEvery { curriculo.sincronizar() } returns 0
        coEvery { curriculo.eliminarUnidad(2) } returns Unit
        coEvery { curriculo.cambiarEstado(1, any()) } throws ErrorRemoto("Transición no permitida")
        val vm = UtpViewModel(curriculo)
        vm.eliminar(2)
        assertEquals("Unidad eliminada", vm.mensaje.value)
        vm.cambiarEstado(1, EstadoContenido.PUBLICADO)
        assertEquals("Transición no permitida", vm.mensaje.value)
    }
}

class UnidadFormViewModelTest {
    @get:Rule val regla = MainDispatcherRule()

    private val curriculo = mockk<CurriculoRepository> {
        every { asignaturas } returns flowOf(listOf(AsignaturaEntity(4, "Historia", "Historia", 0, "🗺️")))
    }

    private fun completar(vm: UnidadFormViewModel) {
        vm.asignatura(4)
        vm.titulo("Trabajos de mi barrio")
        vm.codigo("hi02 oa 12")
        vm.descripcion("Identificar trabajos del barrio y su aporte")
        vm.eje("Formación ciudadana")
        vm.origen("Propio (equipo docente)")
    }

    @Test fun `formulario nuevo vacio muestra los seis errores`() {
        val vm = UnidadFormViewModel(curriculo, SavedStateHandle())
        assertTrue(vm.ui.value.esNueva)
        assertFalse(vm.ui.value.cargando)
        assertEquals(1, vm.ui.value.asignaturas.size)
        vm.guardar()
        assertEquals(Campo.entries.toSet(), vm.ui.value.errores.keys)
        coVerify(exactly = 0) { curriculo.guardarUnidad(any(), any()) }
    }

    @Test fun `datos validos se envian al servidor`() {
        coEvery { curriculo.guardarUnidad(null, any()) } returns 9L
        val vm = UnidadFormViewModel(curriculo, SavedStateHandle())
        completar(vm)
        assertEquals("HI02 OA 12", vm.ui.value.codigoOa)
        assertTrue(vm.campoOk(Campo.TITULO))
        assertTrue(vm.campoOk(Campo.CODIGO))
        assertTrue(vm.campoOk(Campo.DESCRIPCION))
        assertTrue(vm.campoOk(Campo.EJE))
        assertFalse(vm.campoOk(Campo.ORIGEN))
        vm.textoReferencia("Un texto breve")
        vm.guardar()
        assertTrue(vm.ui.value.guardado)
        coVerify { curriculo.guardarUnidad(null, match { it.codigoOa == "HI02 OA 12" && it.asignaturaId == 4L }) }
    }

    @Test fun `errores del servidor aparecen bajo cada campo`() {
        coEvery { curriculo.guardarUnidad(null, any()) } throws ErrorRemoto(
            "Revisa los datos enviados", 400,
            mapOf("codigoOa" to "Ya existe", "titulo" to "t", "eje" to "e", "origen" to "o", "asignaturaId" to "a", "descripcionOa" to "d", "otro" to "x"),
        )
        val vm = UnidadFormViewModel(curriculo, SavedStateHandle())
        completar(vm)
        vm.guardar()
        assertEquals("Ya existe", vm.ui.value.errores[Campo.CODIGO])
        assertEquals(6, vm.ui.value.errores.size)
        assertEquals("Revisa los datos enviados", vm.ui.value.errorGeneral)
        assertFalse(vm.ui.value.guardando)
    }

    @Test fun `edicion carga los datos y avisa que vuelve a revision`() {
        coEvery { curriculo.unidad(1) } returns Datos.unidad(1, EstadoContenido.PUBLICADO)
        coEvery { curriculo.objetivosDeUnidad(1) } returns listOf(Datos.objetivo())
        val vm = UnidadFormViewModel(curriculo, SavedStateHandle(mapOf("id" to 1L)))
        val s = vm.ui.value
        assertFalse(s.esNueva)
        assertEquals("Sumo y resto hasta el 100", s.titulo)
        assertEquals("MA02 OA 09", s.codigoOa)
        assertEquals("Propio (equipo docente)", s.origen)
        assertTrue(s.avisoRevision)
    }
}
