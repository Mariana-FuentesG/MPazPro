package cl.duoc.mpazpro.api.unidad;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.mpazpro.api.comun.Excepciones;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Prueba la capa HTTP: rutas, códigos de estado y validación del JSON. */
@WebMvcTest(UnidadController.class)
class UnidadControllerTest {

    @Autowired MockMvc mvc;
    @MockBean UnidadService servicio;

    private Unidad ejemplo() {
        Unidad u = new Unidad();
        u.setId(1L);
        u.setAsignaturaId(2);
        u.setTitulo("Sumo y resto hasta el 100");
        u.setCodigoOa("MA02 OA 09");
        u.setDescripcionOa("Sumar y restar números hasta 100.");
        u.setEje("Números");
        u.setOrigen("Propio");
        u.setEstado(EstadoUnidad.BORRADOR);
        u.setCreadaEn(Instant.EPOCH);
        u.setModificadaEn(Instant.EPOCH);
        return u;
    }

    private static final String JSON_VALIDO = """
            {"asignaturaId":2,"titulo":"Sumo y resto hasta el 100","textoReferencia":"",
             "codigoOa":"MA02 OA 09","descripcionOa":"Sumar y restar números hasta 100.",
             "eje":"Números","origen":"Propio"}""";

    @Test
    void getListaUnidades() throws Exception {
        when(servicio.listar(null)).thenReturn(List.of(ejemplo()));
        mvc.perform(get("/api/unidades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigoOa").value("MA02 OA 09"));
    }

    @Test
    void postCreaYDevuelve201() throws Exception {
        when(servicio.crear(any())).thenReturn(ejemplo());
        mvc.perform(post("/api/unidades").contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void postInvalidoDevuelve400ConErroresPorCampo() throws Exception {
        String invalido = JSON_VALIDO.replace("MA02 OA 09", "OA9");
        mvc.perform(post("/api/unidades").contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.codigoOa").value("Formato esperado: MA02 OA 09"));
    }

    @Test
    void putEstadoNoPermitidoDevuelve409() throws Exception {
        when(servicio.cambiarEstado(eq(1L), any())).thenThrow(new Excepciones.Conflicto("No se puede"));
        mvc.perform(put("/api/unidades/1/estado").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"PUBLICADO\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No se puede"));
    }

    @Test
    void deleteDevuelve204() throws Exception {
        mvc.perform(delete("/api/unidades/1")).andExpect(status().isNoContent());
    }

    @Test
    void getInexistenteDevuelve404() throws Exception {
        when(servicio.obtener(9L)).thenThrow(new Excepciones.NoEncontrado("No existe la unidad 9"));
        mvc.perform(get("/api/unidades/9")).andExpect(status().isNotFound());
    }

    @Test
    void deleteDeUnidadPublicadaDevuelve409() throws Exception {
        doThrow(new Excepciones.Conflicto("Solo borrador")).when(servicio).eliminar(2L);
        mvc.perform(delete("/api/unidades/2")).andExpect(status().isConflict());
    }
}
