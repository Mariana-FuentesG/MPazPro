package cl.duoc.mpazpro.domain

import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.domain.validation.Resultado
import cl.duoc.mpazpro.domain.validation.ValidadorCuenta
import cl.duoc.mpazpro.domain.validation.error
import org.junit.Assert.assertEquals
import org.junit.Test

/** Validaciones de registro, recuperación y perfil: lógica pura, sin Android (EFT). */
class ValidacionCuentaTest {

    @Test fun `nombre`() {
        assertEquals("Escribe tu nombre", ValidadorCuenta.nombre("  ").error)
        assertEquals("Mínimo 3 caracteres", ValidadorCuenta.nombre("Al").error)
        assertEquals("Máximo 40 caracteres", ValidadorCuenta.nombre("a".repeat(41)).error)
        assertEquals(Resultado.Valido, ValidadorCuenta.nombre(" Ana Pérez "))
    }

    @Test fun `correo`() {
        assertEquals("Escribe tu correo", ValidadorCuenta.correo("").error)
        assertEquals("Correo no válido (ej: nombre@mpaz.cl)", ValidadorCuenta.correo("ana@").error)
        assertEquals("Correo no válido (ej: nombre@mpaz.cl)", ValidadorCuenta.correo("ana.mpaz.cl").error)
        assertEquals(Resultado.Valido, ValidadorCuenta.correo("ana.perez+2@mpaz.cl"))
    }

    @Test fun `solo docente y apoderado se registran solos`() {
        assertEquals("Elige cómo usarás la app", ValidadorCuenta.rol(null).error)
        assertEquals("Esa cuenta la crea el colegio", ValidadorCuenta.rol(Rol.UTP).error)
        assertEquals("Esa cuenta la crea el colegio", ValidadorCuenta.rol(Rol.ESTUDIANTE).error)
        assertEquals(Resultado.Valido, ValidadorCuenta.rol(Rol.DOCENTE))
        assertEquals(Resultado.Valido, ValidadorCuenta.rol(Rol.APODERADO))
    }

    @Test fun `pupilo pin y confirmacion`() {
        assertEquals("Selecciona a tu pupilo/a", ValidadorCuenta.pupilo(null).error)
        assertEquals(Resultado.Valido, ValidadorCuenta.pupilo(302))
        assertEquals("Repite el PIN", ValidadorCuenta.confirmacionPin("1234", "").error)
        assertEquals("Los PIN no coinciden", ValidadorCuenta.confirmacionPin("1234", "4321").error)
        assertEquals(Resultado.Valido, ValidadorCuenta.confirmacionPin("1234", "1234"))
    }

    @Test fun `pregunta respuesta y avatar`() {
        assertEquals("Elige una pregunta de seguridad", ValidadorCuenta.pregunta("").error)
        assertEquals(Resultado.Valido, ValidadorCuenta.pregunta("¿Mascota?"))
        assertEquals("Escribe la respuesta", ValidadorCuenta.respuesta(" ").error)
        assertEquals("Mínimo 2 caracteres", ValidadorCuenta.respuesta("a").error)
        assertEquals("Máximo 40 caracteres", ValidadorCuenta.respuesta("a".repeat(41)).error)
        assertEquals(Resultado.Valido, ValidadorCuenta.respuesta("Luna"))
        assertEquals("Elige un avatar", ValidadorCuenta.avatar("").error)
        assertEquals(Resultado.Valido, ValidadorCuenta.avatar("🦊"))
    }

    @Test fun `pin actual solo se exige si se cambia el pin`() {
        assertEquals(Resultado.Valido, ValidadorCuenta.pinActual("", ""))
        assertEquals("Escribe tu PIN actual", ValidadorCuenta.pinActual("", "1234").error)
        assertEquals("El PIN tiene 4 números", ValidadorCuenta.pinActual("12", "1234").error)
        assertEquals(Resultado.Valido, ValidadorCuenta.pinActual("2000", "1234"))
    }
}
