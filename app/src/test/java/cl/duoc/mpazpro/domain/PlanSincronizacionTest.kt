package cl.duoc.mpazpro.domain

import cl.duoc.mpazpro.domain.model.EstadoContenido
import cl.duoc.mpazpro.domain.model.UnidadRemota
import cl.duoc.mpazpro.domain.model.Vocabulario
import cl.duoc.mpazpro.domain.sync.AccionSync
import cl.duoc.mpazpro.domain.sync.PlanSincronizacion
import cl.duoc.mpazpro.domain.sync.RefUnidadLocal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanSincronizacionTest {

    private fun remota(id: Long, codigo: String) = UnidadRemota(
        id = id, asignaturaId = 2, titulo = "Unidad $id", textoReferencia = "", codigoOa = codigo,
        descripcionOa = "Descripción larga del objetivo", eje = "Eje", origen = "Propio",
        estado = EstadoContenido.PUBLICADO, creadaEn = 0, modificadaEn = 0,
    )

    @Test fun `empareja por codigo la semilla local que aun no tiene id remoto`() {
        val plan = PlanSincronizacion.planificar(
            remotas = listOf(remota(10, "MA02 OA 09")),
            locales = listOf(RefUnidadLocal(unidadId = 1, remotoId = null, oaId = 5, codigo = "ma02 oa 09")),
        )
        assertEquals(listOf(AccionSync.Actualizar(1, 5, remota(10, "MA02 OA 09"))), plan)
    }

    @Test fun `empareja por id remoto aunque cambie el codigo`() {
        val plan = PlanSincronizacion.planificar(
            listOf(remota(10, "MA02 OA 10")),
            listOf(RefUnidadLocal(1, 10, 5, "MA02 OA 09")),
        )
        assertTrue(plan.single() is AccionSync.Actualizar)
    }

    @Test fun `inserta lo que solo existe en el servidor`() {
        val plan = PlanSincronizacion.planificar(listOf(remota(11, "CN02 OA 03")), emptyList())
        assertEquals(listOf(AccionSync.Insertar(remota(11, "CN02 OA 03"))), plan)
    }

    @Test fun `elimina la unidad sincronizada que desaparecio del servidor`() {
        val plan = PlanSincronizacion.planificar(emptyList(), listOf(RefUnidadLocal(2, 99, 6, "HI02 OA 11")))
        assertEquals(listOf(AccionSync.Eliminar(2)), plan)
    }

    @Test fun `conserva la unidad local nunca sincronizada`() {
        val plan = PlanSincronizacion.planificar(emptyList(), listOf(RefUnidadLocal(3, null, 7, "LE02 OA 05")))
        assertTrue(plan.isEmpty())
    }

    @Test fun `una unidad local no se empareja dos veces`() {
        val plan = PlanSincronizacion.planificar(
            listOf(remota(10, "MA02 OA 09"), remota(12, "MA02 OA 09")),
            listOf(RefUnidadLocal(1, null, 5, "MA02 OA 09")),
        )
        assertEquals(1, plan.count { it is AccionSync.Actualizar })
        assertEquals(1, plan.count { it is AccionSync.Insertar })
    }

    @Test fun `vocabulario normaliza el titulo para la API`() {
        assertEquals("Cordillera_de_los_Andes", Vocabulario.normalizarTitulo("  cordillera de   los Andes "))
        assertFalse(Vocabulario.palabras.isEmpty())
    }

    @Test fun `solo se elimina contenido en borrador o deshabilitado`() {
        assertTrue(EstadoContenido.BORRADOR.eliminable)
        assertTrue(EstadoContenido.DESHABILITADO.eliminable)
        assertFalse(EstadoContenido.PUBLICADO.eliminable)
        assertFalse(EstadoContenido.AUTORIZADO.eliminable)
        assertFalse(EstadoContenido.EN_REVISION.eliminable)
    }
}
