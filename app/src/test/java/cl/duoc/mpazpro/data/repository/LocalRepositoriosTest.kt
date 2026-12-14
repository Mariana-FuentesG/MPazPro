package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.local.MPazDatabase
import cl.duoc.mpazpro.data.local.dao.AsignacionDao
import cl.duoc.mpazpro.data.local.dao.CurriculoDao
import cl.duoc.mpazpro.data.local.dao.EvaluacionDao
import cl.duoc.mpazpro.data.local.dao.HistorialDao
import cl.duoc.mpazpro.data.local.dao.UsuarioDao
import cl.duoc.mpazpro.data.local.entity.IntentoEntity
import cl.duoc.mpazpro.data.local.entity.ProgresoEntity
import cl.duoc.mpazpro.data.local.entity.RespuestaEntity
import cl.duoc.mpazpro.domain.model.EstadoContenido
import cl.duoc.mpazpro.domain.model.NivelLogro
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.domain.rules.Habilitacion
import cl.duoc.mpazpro.util.Datos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class LocalRepositoriosTest {

    private val db = mockk<MPazDatabase>()
    private val usuarios = mockk<UsuarioDao>(relaxed = true)
    private val curriculo = mockk<CurriculoDao>(relaxed = true)
    private val asignaciones = mockk<AsignacionDao>(relaxed = true)
    private val evaluacion = mockk<EvaluacionDao>(relaxed = true)
    private val historial = mockk<HistorialDao>(relaxed = true)

    @Before fun preparar() {
        every { db.usuarioDao() } returns usuarios
        every { db.curriculoDao() } returns curriculo
        every { db.asignacionDao() } returns asignaciones
        every { db.evaluacionDao() } returns evaluacion
        every { db.historialDao() } returns historial
    }

    // ------------------------------ Sesión y login ------------------------------

    @Test fun `exigirRol sin sesion o con otro rol lanza SecurityException`() {
        val sesion = SesionRepository()
        assertTrue(runCatching { sesion.exigirRol(Rol.UTP) }.exceptionOrNull() is SecurityException)
        sesion.iniciar(Datos.estudiante)
        assertTrue(runCatching { sesion.exigirRol(Rol.DOCENTE) }.exceptionOrNull() is SecurityException)
        assertEquals(Datos.estudiante, sesion.exigirRol(Rol.ESTUDIANTE, Rol.DOCENTE))
        sesion.cerrar()
        assertNull(sesion.usuario.value)
    }

    @Test fun `login correcto abre la sesion y login incorrecto no`() = runTest {
        val sesion = SesionRepository()
        val auth = AuthRepository(db, sesion)
        coEvery { usuarios.porId(301) } returns Datos.estudiante
        coEvery { usuarios.porId(999) } returns null

        assertEquals(ResultadoLogin.PinIncorrecto, auth.ingresar(301, "0000"))
        assertNull(sesion.usuario.value)
        assertEquals(ResultadoLogin.PinIncorrecto, auth.ingresar(999, "1234"))
        assertEquals(ResultadoLogin.Exito(Datos.estudiante), auth.ingresar(301, "1234"))
        assertEquals(Datos.estudiante, sesion.usuario.value)
        assertEquals(Datos.estudiante, auth.usuario(301))
    }

    // ------------------------------ Asignaciones ------------------------------

    @Test fun `docente asigna un OA autorizado y queda en el historial`() = runTest {
        val repo = AsignacionRepository(db, Datos.sesionCon(Datos.docente))
        coEvery { curriculo.oaDetalle(5) } returns Datos.oaDetalle(5, EstadoContenido.AUTORIZADO)
        coEvery { asignaciones.insertar(any()) } returns 33L

        val id = repo.crear(5, "2°A", LocalDate.now(), LocalDate.now().plusDays(7), 3)

        assertEquals(33L, id)
        coVerify { asignaciones.insertar(match { it.maxIntentos == 3 && it.docenteId == 200L }) }
        coVerify { historial.registrar(match { it.entidad == "Asignación" }) }
    }

    @Test fun `no se puede asignar un OA en borrador`() = runTest {
        val repo = AsignacionRepository(db, Datos.sesionCon(Datos.docente))
        coEvery { curriculo.oaDetalle(5) } returns Datos.oaDetalle(5, EstadoContenido.BORRADOR)
        val e = runCatching { repo.crear(5, "2°A", LocalDate.now(), LocalDate.now(), 1) }.exceptionOrNull()
        assertTrue(e is IllegalArgumentException)
        coVerify(exactly = 0) { asignaciones.insertar(any()) }
    }

    @Test fun `consultas de asignaciones delegan en el DAO`() = runTest {
        val repo = AsignacionRepository(db, Datos.sesionCon(Datos.docente))
        coEvery { asignaciones.contarVigentesMismoOa("2°A", 5, any()) } returns 1
        coEvery { asignaciones.porId(7) } returns Datos.asignacion()
        assertEquals(1, repo.vigentesMismoOa("2°A", 5))
        assertEquals(7L, repo.porId(7)?.id)
    }

    // ------------------------------ Evaluación ------------------------------

    @Test fun `rendir prueba calcula el puntaje y numera el intento`() = runTest {
        val repo = EvaluacionRepository(db, Datos.sesionCon(Datos.estudiante))
        coEvery { evaluacion.intentosUsados(301, 7) } returns 0
        coEvery { evaluacion.registrarIntento(any(), any()) } returns 55L
        val p1 = Datos.pregunta(1, correcta = 0, final = true)
        val p2 = Datos.pregunta(2, correcta = 1, final = true)

        val id = repo.rendirPrueba(Datos.asignacion(), mapOf(p1 to 0, p2 to 2))

        assertEquals(55L, id)
        coVerify {
            evaluacion.registrarIntento(
                match { it.puntaje == 1 && it.puntajeMaximo == 2 && it.numero == 1 },
                match { r -> r.size == 2 && r.count { it.correcta } == 1 },
            )
        }
    }

    @Test fun `con los intentos agotados no se guarda la prueba`() = runTest {
        val repo = EvaluacionRepository(db, Datos.sesionCon(Datos.estudiante))
        coEvery { evaluacion.intentosUsados(301, 7) } returns 2
        val e = runCatching { repo.rendirPrueba(Datos.asignacion(maxIntentos = 2), emptyMap()) }.exceptionOrNull()
        assertEquals("Ya usaste tus 2 intentos", e?.message)
        coVerify(exactly = 0) { evaluacion.registrarIntento(any(), any()) }
    }

    @Test fun `habilitacion permitida y guardado de practica`() = runTest {
        val repo = EvaluacionRepository(db, Datos.sesionCon(Datos.estudiante))
        coEvery { evaluacion.intentosUsados(301, 7) } returns 1
        assertEquals(Habilitacion.Permitida(2, 0), repo.verificarHabilitacion(Datos.asignacion(maxIntentos = 2)))

        repo.guardarRespuestaPractica(Datos.pregunta(1), true)
        coVerify { evaluacion.guardarProgreso(match { it.estudianteId == 301L && it.correcta }) }
        repo.marcarContenidoVisto(Datos.contenido(1))
        coVerify { evaluacion.marcarContenidoVisto(match { it.contenidoId == 1L }) }
    }

    // ------------------------------ Informes ------------------------------

    @Test fun `informe por estudiante con nivel y desglose`() = runTest {
        val repo = InformeRepository(db, Datos.sesionCon(Datos.docente))
        val intento = IntentoEntity(id = 40, estudianteId = 301, asignacionId = 7, oaId = 5, numero = 1, puntaje = 4, puntajeMaximo = 5, rendidoEn = 1)
        coEvery { usuarios.porId(301) } returns Datos.estudiante
        coEvery { evaluacion.intentosDe(301) } returns listOf(intento)
        every { asignaciones.observarDeDocente(200) } returns flowOf(listOf(Datos.asignacionDetalle()))
        coEvery { curriculo.oaDetalle(5) } returns Datos.oaDetalle()
        coEvery { evaluacion.progresoEnOa(301, 5) } returns listOf(ProgresoEntity(301, 1, 5, true, 0), ProgresoEntity(301, 2, 5, false, 0))
        coEvery { evaluacion.respuestasDe(40) } returns listOf(
            RespuestaEntity(1, 40, 2, 0, false), RespuestaEntity(2, 40, 1, 0, true),
        )
        coEvery { curriculo.preguntasPorIds(any()) } returns listOf(Datos.pregunta(1, 0, true), Datos.pregunta(2, 1, true))

        val inf = repo.informeDe(301)

        assertEquals(80, inf.porcentajeGlobal)
        val r = inf.resultados.single()
        assertEquals(NivelLogro.FORTALEZA, r.nivel)
        assertEquals(2, r.actividadesPractica)
        assertEquals(1, r.practicaCorrectas)
        assertEquals(listOf("¿Pregunta 1?", "¿Pregunta 2?"), r.desgloseUltimo.map { it.enunciado })
        assertEquals(listOf("Matemática · MA02 OA 09"), inf.fortalezas)
    }

    @Test fun `resumen del curso promedia el mejor intento de cada estudiante`() = runTest {
        val repo = InformeRepository(db, Datos.sesionCon(Datos.docente))
        every { asignaciones.observarDeDocente(200) } returns flowOf(listOf(Datos.asignacionDetalle()))
        coEvery { curriculo.oaDetalle(5) } returns Datos.oaDetalle()
        coEvery { evaluacion.intentosDe(301) } returns listOf(
            IntentoEntity(1, 301, 7, 5, 1, 2, 4, 1), IntentoEntity(2, 301, 7, 5, 2, 4, 4, 2),
        )

        val r = repo.resumenCurso("2°A", listOf(Datos.estudiante)).single()
        assertEquals(100, r.promedio)
        assertEquals(1, r.rindieron)
    }

    @Test fun `un estudiante no puede pedir informes`() = runTest {
        val repo = InformeRepository(db, Datos.sesionCon(Datos.estudiante))
        assertTrue(runCatching { repo.informeDe(301) }.exceptionOrNull() is SecurityException)
    }
}
