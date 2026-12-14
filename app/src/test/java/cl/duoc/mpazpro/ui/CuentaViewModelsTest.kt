package cl.duoc.mpazpro.ui

import cl.duoc.mpazpro.data.remote.ErrorRemoto
import cl.duoc.mpazpro.data.repository.CuentaRepository
import cl.duoc.mpazpro.domain.model.PerfilUsuario
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.ui.cuenta.CampoCuenta
import cl.duoc.mpazpro.ui.cuenta.PerfilViewModel
import cl.duoc.mpazpro.ui.cuenta.RecuperarState
import cl.duoc.mpazpro.ui.cuenta.RecuperarViewModel
import cl.duoc.mpazpro.ui.cuenta.RegistroViewModel
import cl.duoc.mpazpro.util.Datos
import cl.duoc.mpazpro.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RegistroViewModelTest {
    @get:Rule val regla = MainDispatcherRule()

    private val cuentas = mockk<CuentaRepository> {
        every { estudiantes() } returns flowOf(listOf(Datos.estudiante))
    }

    private fun completarDocente(vm: RegistroViewModel) {
        vm.rol(Rol.DOCENTE)
        vm.nombre("Profe Nueva")
        vm.correo("profe@mpaz.cl")
        vm.curso("2°c")
        vm.pin("56a78")
        vm.confirmacion("5678")
        vm.respuesta("luna")
    }

    @Test fun `formulario vacio muestra los errores de cada campo y sacude`() {
        val vm = RegistroViewModel(cuentas)
        assertEquals(listOf(Datos.estudiante), vm.ui.value.estudiantes)
        vm.registrar()
        val e = vm.ui.value.errores
        assertEquals("Escribe tu nombre", e[CampoCuenta.NOMBRE])
        assertEquals("Escribe tu correo", e[CampoCuenta.CORREO])
        assertEquals("Elige cómo usarás la app", e[CampoCuenta.ROL])
        assertEquals("Escribe tu PIN", e[CampoCuenta.PIN])
        assertEquals("Repite el PIN", e[CampoCuenta.CONFIRMACION])
        assertEquals("Escribe la respuesta", e[CampoCuenta.RESPUESTA])
        assertEquals(1, vm.ui.value.intentosFallidos)
        coVerify(exactly = 0) { cuentas.registrar(any()) }

        // después del primer intento, los errores se recalculan mientras escribe
        vm.nombre("Ana Pérez")
        assertNull(vm.ui.value.error(CampoCuenta.NOMBRE))
        assertTrue(vm.ui.value.ok(CampoCuenta.NOMBRE, vm.ui.value.nombre))
    }

    @Test fun `cada rol exige sus propios campos`() {
        val vm = RegistroViewModel(cuentas)
        vm.rol(Rol.DOCENTE)
        assertEquals("🍎", vm.ui.value.avatar) // avatar por defecto del rol
        vm.registrar()
        assertEquals("Indica el curso", vm.ui.value.error(CampoCuenta.CURSO))
        assertNull(vm.ui.value.error(CampoCuenta.PUPILO))

        vm.rol(Rol.APODERADO)
        assertEquals("Selecciona a tu pupilo/a", vm.ui.value.error(CampoCuenta.PUPILO))
        assertNull(vm.ui.value.error(CampoCuenta.CURSO))
        vm.pupilo(301)
        assertNull(vm.ui.value.error(CampoCuenta.PUPILO))
    }

    @Test fun `datos validos se envian al servidor`() {
        coEvery { cuentas.registrar(any()) } returns Datos.docente.copy(id = 1000)
        val vm = RegistroViewModel(cuentas)
        completarDocente(vm)
        assertEquals("5678", vm.ui.value.pin)   // solo números, máximo 4
        assertEquals("2°C", vm.ui.value.curso)  // se normaliza a mayúscula
        vm.registrar()
        assertEquals(1000L, vm.ui.value.registrado?.id)
        assertFalse(vm.ui.value.guardando)
        coVerify { cuentas.registrar(match { it.rol == Rol.DOCENTE && it.curso == "2°C" && it.avatar == "🍎" }) }
    }

    @Test fun `errores del servidor aparecen bajo cada campo`() {
        coEvery { cuentas.registrar(any()) } throws ErrorRemoto("Revisa los datos enviados", 400, mapOf("curso" to "Indica tu curso con el formato 2°A", "otro" to "x"))
        val vm = RegistroViewModel(cuentas)
        completarDocente(vm)
        vm.registrar()
        assertEquals("Indica tu curso con el formato 2°A", vm.ui.value.error(CampoCuenta.CURSO))
        assertEquals("Revisa los datos enviados", vm.ui.value.errorGeneral)
        assertNull(vm.ui.value.registrado)
    }

    @Test fun `correo repetido 409 se marca en el campo correo`() {
        coEvery { cuentas.registrar(any()) } throws ErrorRemoto("Ya existe una cuenta con ese correo", 409)
        val vm = RegistroViewModel(cuentas)
        completarDocente(vm)
        vm.registrar()
        assertEquals("Ya existe una cuenta con ese correo", vm.ui.value.error(CampoCuenta.CORREO))
    }
}

class RecuperarViewModelTest {
    @get:Rule val regla = MainDispatcherRule()
    private val cuentas = mockk<CuentaRepository>()

    @Test fun `flujo completo de recuperacion`() {
        coEvery { cuentas.preguntaSeguridad("docente.a@mpaz.cl") } returns "¿Mascota?"
        coEvery { cuentas.recuperar("docente.a@mpaz.cl", "luna", "9999") } returns Datos.docente
        val vm = RecuperarViewModel(cuentas)

        vm.correo("malo")
        vm.buscarPregunta()
        assertEquals(RecuperarState.Paso.CORREO, vm.ui.value.paso)
        assertTrue(vm.ui.value.error(CampoCuenta.CORREO)!!.startsWith("Correo no válido"))

        vm.correo("docente.a@mpaz.cl")
        assertNull(vm.ui.value.error(CampoCuenta.CORREO))
        vm.buscarPregunta()
        assertEquals(RecuperarState.Paso.PREGUNTA, vm.ui.value.paso)
        assertEquals("¿Mascota?", vm.ui.value.pregunta)

        vm.recuperar() // vacío
        assertEquals("Escribe la respuesta", vm.ui.value.error(CampoCuenta.RESPUESTA))
        assertEquals("Escribe tu PIN", vm.ui.value.error(CampoCuenta.PIN))

        vm.respuesta("luna")
        vm.pin("9999")
        vm.confirmacion("9998")
        vm.recuperar()
        assertEquals("Los PIN no coinciden", vm.ui.value.error(CampoCuenta.CONFIRMACION))

        vm.confirmacion("9999")
        vm.recuperar()
        assertEquals(RecuperarState.Paso.LISTO, vm.ui.value.paso)
    }

    @Test fun `correo inexistente, respuesta incorrecta y sin conexion`() {
        coEvery { cuentas.preguntaSeguridad("nadie@mpaz.cl") } throws ErrorRemoto("No hay una cuenta con ese correo", 404)
        coEvery { cuentas.preguntaSeguridad("docente.a@mpaz.cl") } returns "¿Mascota?"
        coEvery { cuentas.preguntaSeguridad("x@mpaz.cl") } throws ErrorRemoto("Sin conexión con el servidor", sinConexion = true)
        coEvery { cuentas.recuperar(any(), "sol", any()) } throws ErrorRemoto("La respuesta de seguridad no es correcta", 401)
        coEvery { cuentas.recuperar(any(), "error", any()) } throws ErrorRemoto("El servidor tuvo un problema", 500)
        val vm = RecuperarViewModel(cuentas)

        vm.correo("nadie@mpaz.cl"); vm.buscarPregunta()
        assertEquals("No hay una cuenta con ese correo", vm.ui.value.error(CampoCuenta.CORREO))

        vm.correo("x@mpaz.cl"); vm.buscarPregunta()
        assertEquals("Sin conexión con el servidor", vm.ui.value.errorGeneral)

        vm.correo("docente.a@mpaz.cl"); vm.buscarPregunta()
        vm.respuesta("sol"); vm.pin("1111"); vm.confirmacion("1111")
        vm.recuperar()
        assertEquals("La respuesta de seguridad no es correcta", vm.ui.value.error(CampoCuenta.RESPUESTA))
        assertEquals(RecuperarState.Paso.PREGUNTA, vm.ui.value.paso)

        vm.respuesta("error"); vm.recuperar()
        assertEquals("El servidor tuvo un problema", vm.ui.value.errorGeneral)

        vm.volverAlCorreo()
        assertEquals(RecuperarState.Paso.CORREO, vm.ui.value.paso)
        assertEquals("", vm.ui.value.pin)
    }
}

class PerfilViewModelTest {
    @get:Rule val regla = MainDispatcherRule()
    private val cuentas = mockk<CuentaRepository>()

    @Test fun `carga el perfil de la sesion con su subclase`() {
        val vm = PerfilViewModel(Datos.sesionCon(Datos.docente), cuentas)
        val s = vm.ui.value
        assertTrue(s.perfil is PerfilUsuario.Docente)
        assertEquals("Docente Demo 2°A", s.nombre)
        assertTrue(s.muestraCorreo)
        assertFalse(s.puedeEliminar) // cuenta demo
        assertFalse(PerfilViewModel(Datos.sesionCon(Datos.estudiante), cuentas).ui.value.muestraCorreo)
        assertTrue(PerfilViewModel(Datos.sesionCon(Datos.apoderado.copy(id = 1001)), cuentas).ui.value.puedeEliminar)
    }

    @Test fun `valida antes de enviar y exige PIN actual para cambiarlo`() {
        val vm = PerfilViewModel(Datos.sesionCon(Datos.docente), cuentas)
        vm.nombre("A")
        vm.correo("malo")
        vm.pinNuevo("3333")
        vm.guardar()
        assertEquals("Mínimo 3 caracteres", vm.ui.value.error(CampoCuenta.NOMBRE))
        assertTrue(vm.ui.value.error(CampoCuenta.CORREO)!!.startsWith("Correo no válido"))
        assertEquals("Escribe tu PIN actual", vm.ui.value.error(CampoCuenta.PIN_ACTUAL))
        assertEquals("Repite el PIN", vm.ui.value.error(CampoCuenta.CONFIRMACION))
        coVerify(exactly = 0) { cuentas.actualizarPerfil(any()) }
    }

    @Test fun `guardar hace PUT y muestra el mensaje`() {
        coEvery { cuentas.actualizarPerfil(any()) } returns Datos.docente.copy(nombreFicticio = "Profe Ana", avatar = "📚")
        val vm = PerfilViewModel(Datos.sesionCon(Datos.docente), cuentas)
        vm.nombre("Profe Ana")
        vm.avatar("📚")
        vm.correo(" docente.a@mpaz.cl ")
        vm.pinActual("2000"); vm.pinNuevo("3333"); vm.confirmacion("3333")
        vm.guardar()
        assertEquals("Perfil y PIN actualizados", vm.ui.value.mensaje)
        assertEquals("Profe Ana", vm.ui.value.nombre)
        assertEquals("", vm.ui.value.pinNuevo)
        coVerify { cuentas.actualizarPerfil(match { it.pinNuevo == "3333" && it.correo == "docente.a@mpaz.cl" }) }
        vm.mensajeMostrado()
        assertNull(vm.ui.value.mensaje)
    }

    @Test fun `errores del servidor al guardar`() {
        val vm = PerfilViewModel(Datos.sesionCon(Datos.docente), cuentas)
        vm.pinActual("1111"); vm.pinNuevo("3333"); vm.confirmacion("3333")

        coEvery { cuentas.actualizarPerfil(any()) } throws ErrorRemoto("El PIN actual no es correcto", 401)
        vm.guardar()
        assertEquals("El PIN actual no es correcto", vm.ui.value.error(CampoCuenta.PIN_ACTUAL))

        coEvery { cuentas.actualizarPerfil(any()) } throws ErrorRemoto("Ya existe una cuenta con ese correo", 409)
        vm.guardar()
        assertEquals("Ya existe una cuenta con ese correo", vm.ui.value.error(CampoCuenta.CORREO))

        coEvery { cuentas.actualizarPerfil(any()) } throws ErrorRemoto("Sin conexión", sinConexion = true)
        vm.guardar()
        assertEquals("Sin conexión", vm.ui.value.errorGeneral)
        assertFalse(vm.ui.value.guardando)
    }

    @Test fun `estudiante no envia correo`() {
        coEvery { cuentas.actualizarPerfil(any()) } returns Datos.estudiante
        val vm = PerfilViewModel(Datos.sesionCon(Datos.estudiante), cuentas)
        vm.avatar("🐢")
        vm.guardar()
        assertEquals("Perfil actualizado", vm.ui.value.mensaje)
        coVerify { cuentas.actualizarPerfil(match { it.correo == null && it.avatar == "🐢" }) }
    }

    @Test fun `eliminar cuenta`() {
        coEvery { cuentas.eliminarCuenta() } returns Unit
        val vm = PerfilViewModel(Datos.sesionCon(Datos.apoderado.copy(id = 1001)), cuentas)
        vm.eliminarCuenta()
        assertTrue(vm.ui.value.eliminada)

        coEvery { cuentas.eliminarCuenta() } throws ErrorRemoto("Las cuentas de demostración no se pueden eliminar", 409)
        val vm2 = PerfilViewModel(Datos.sesionCon(Datos.docente), cuentas)
        vm2.eliminarCuenta()
        assertFalse(vm2.ui.value.eliminada)
        assertEquals("Las cuentas de demostración no se pueden eliminar", vm2.ui.value.errorGeneral)
    }

    @Test fun `campos del servidor se traducen a campos del formulario`() {
        val m = CampoCuenta.desdeServidor(mapOf("preguntaSeguridad" to "a", "pupiloId" to "b", "desconocido" to "c"))
        assertEquals(mapOf(CampoCuenta.PREGUNTA to "a", CampoCuenta.PUPILO to "b"), m)
    }
}
