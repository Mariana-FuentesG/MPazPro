package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.remote.dto.EnlaceWikiDto
import cl.duoc.mpazpro.data.remote.dto.EnlacesWikiDto
import cl.duoc.mpazpro.data.remote.dto.ImagenWikiDto
import cl.duoc.mpazpro.data.remote.dto.ResumenWikiDto
import cl.duoc.mpazpro.domain.model.EstadoContenido
import cl.duoc.mpazpro.domain.model.ResultadoDiccionario
import cl.duoc.mpazpro.util.Datos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapeosTest {

    @Test fun `unidad del servidor se convierte a dominio`() {
        val u = Datos.unidadDto(estado = "AUTORIZADO").aDominio()
        assertEquals(EstadoContenido.AUTORIZADO, u.estado)
        assertEquals(2L, u.asignaturaId)
        assertEquals("MA02 OA 09", u.codigoOa)
    }

    @Test fun `estado desconocido se trata como borrador`() {
        assertEquals(EstadoContenido.BORRADOR, Datos.unidadDto(estado = "RARO").aDominio().estado)
    }

    @Test fun `campos opcionales nulos tienen valor por defecto`() {
        val u = Datos.unidadDto().copy(textoReferencia = null, origen = null).aDominio()
        assertEquals("", u.textoReferencia)
        assertEquals("Propio (equipo docente)", u.origen)
    }

    @Test fun `request normaliza codigo y recorta espacios`() {
        val r = Datos.datosUnidad.aRequest()
        assertEquals("HI02 OA 12", r.codigoOa)
        assertEquals(4, r.asignaturaId)
    }

    @Test fun `observacion se convierte a dominio`() {
        assertEquals(Datos.observacion(), Datos.observacionDto().aDominio())
    }

    @Test fun `resumen de wikipedia con texto es una definicion`() {
        val dto = ResumenWikiDto(
            type = "standard", title = "Pudú", description = "Especie de ciervo", extract = "El pudú es un ciervo pequeño.",
            thumbnail = ImagenWikiDto("https://img/pudu.jpg", 320, 200),
            content_urls = EnlacesWikiDto(EnlaceWikiDto("https://es.m.wikipedia.org/wiki/Pudú")),
        )
        val r = dto.aResultado() as ResultadoDiccionario.Encontrada
        assertEquals("Pudú", r.definicion.titulo)
        assertEquals("https://img/pudu.jpg", r.definicion.imagenUrl)
        assertEquals("https://es.m.wikipedia.org/wiki/Pudú", r.definicion.enlace)
    }

    @Test fun `desambiguacion y texto vacio`() {
        assertTrue(ResumenWikiDto("disambiguation", "Valle", null, "x", null, null).aResultado() is ResultadoDiccionario.VariosSignificados)
        assertEquals(ResultadoDiccionario.NoEncontrada, ResumenWikiDto("standard", "X", null, "", null, null).aResultado())
    }
}
