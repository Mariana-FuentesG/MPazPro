package cl.duoc.mpazpro.domain

import cl.duoc.mpazpro.data.repository.SesionRepository
import cl.duoc.mpazpro.data.repository.aPerfil
import cl.duoc.mpazpro.domain.model.OpcionesCuenta
import cl.duoc.mpazpro.domain.model.PerfilUsuario
import cl.duoc.mpazpro.domain.model.Permiso
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.util.Datos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** POO: herencia y polimorfismo de la jerarquía PerfilUsuario (IE 1.3.1). */
class PerfilUsuarioTest {

    private val perfiles: List<PerfilUsuario> = listOf(Datos.utp, Datos.docente, Datos.estudiante, Datos.apoderado).map { it.aPerfil() }

    @Test fun `la fabrica crea la subclase que corresponde a cada rol`() {
        assertTrue(perfiles[0] is PerfilUsuario.Utp)
        assertTrue(perfiles[1] is PerfilUsuario.Docente)
        assertTrue(perfiles[2] is PerfilUsuario.Estudiante)
        assertTrue(perfiles[3] is PerfilUsuario.Apoderado)
        assertEquals(listOf(Rol.UTP, Rol.DOCENTE, Rol.ESTUDIANTE, Rol.APODERADO), perfiles.map { it.rol })
        assertEquals("2°A", (perfiles[1] as PerfilUsuario.Docente).curso)
        assertEquals(302L, (perfiles[3] as PerfilUsuario.Apoderado).pupiloId)
    }

    @Test fun `polimorfismo - cada rol responde con su propio saludo y descripcion`() {
        assertEquals("Hola, UTP Demo", perfiles[0].saludo())            // método heredado (open)
        assertEquals("Hola, Docente Demo 2°A", perfiles[1].saludo())    // método heredado
        assertEquals("¡Hola, Zorro Azul! 🦊", perfiles[2].saludo())      // sobrescrito
        assertEquals("Bienvenido/a, Apoderado Demo", perfiles[3].saludo()) // sobrescrito
        assertEquals(4, perfiles.map { it.descripcion() }.toSet().size)  // 4 descripciones distintas
        assertTrue(perfiles[1].descripcion().contains("2°A"))
    }

    @Test fun `herencia - todos editan su perfil y cada uno tiene privilegios distintos`() {
        perfiles.forEach { assertTrue(it.puede(Permiso.EDITAR_PERFIL)) }
        assertEquals(4, perfiles.map { it.permisos }.toSet().size)

        assertTrue(perfiles[0].puede(Permiso.GESTIONAR_CURRICULO))
        assertFalse(perfiles[1].puede(Permiso.GESTIONAR_CURRICULO))
        assertTrue(perfiles[1].puede(Permiso.REGISTRAR_OBSERVACIONES))
        assertTrue(perfiles[2].puede(Permiso.APRENDER_Y_RENDIR))
        assertFalse(perfiles[2].puede(Permiso.VER_INFORMES_CURSO))
        assertTrue(perfiles[3].puede(Permiso.VER_AVANCE_PUPILO))
        assertFalse(perfiles[3].puede(Permiso.REGISTRAR_OBSERVACIONES))
    }

    @Test fun `el apoderado solo puede ver a su pupilo`() {
        val apoderado = perfiles[3] as PerfilUsuario.Apoderado
        assertTrue(apoderado.puedeVerA(302))
        assertFalse(apoderado.puedeVerA(301))
        val sinPupilo = Datos.apoderado.copy(pupiloId = null).aPerfil() as PerfilUsuario.Apoderado
        assertFalse(sinPupilo.puedeVerA(302))
    }

    @Test fun `la sesion exige permisos usando el perfil`() {
        val sesion = SesionRepository()
        assertNull(sesion.perfil)
        assertTrue(runCatching { sesion.exigirPermiso(Permiso.EDITAR_PERFIL) }.exceptionOrNull() is SecurityException)

        sesion.iniciar(Datos.apoderado)
        assertTrue(sesion.exigirPermiso(Permiso.VER_AVANCE_PUPILO) is PerfilUsuario.Apoderado)
        assertTrue(runCatching { sesion.exigirPermiso(Permiso.GESTIONAR_CURRICULO) }.exceptionOrNull() is SecurityException)

        // actualizar solo reemplaza al mismo usuario
        sesion.actualizar(Datos.apoderado.copy(nombreFicticio = "Apoderada Ana"))
        assertEquals("Apoderada Ana", sesion.usuario.value?.nombreFicticio)
        sesion.actualizar(Datos.docente)
        assertEquals(401L, sesion.usuario.value?.id)
    }

    @Test fun `opciones de cuenta`() {
        assertEquals(listOf(Rol.DOCENTE, Rol.APODERADO), OpcionesCuenta.rolesRegistrables)
        assertEquals(4, Rol.entries.map { OpcionesCuenta.avatarPorDefecto(it) }.toSet().size)
        assertTrue(OpcionesCuenta.preguntas.isNotEmpty() && OpcionesCuenta.avatares.isNotEmpty())
        Permiso.entries.forEach { assertTrue(it.descripcion.isNotBlank()) }
    }
}
