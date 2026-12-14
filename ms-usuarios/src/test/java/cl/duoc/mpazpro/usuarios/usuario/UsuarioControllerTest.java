package cl.duoc.mpazpro.usuarios.usuario;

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

import cl.duoc.mpazpro.usuarios.comun.Excepciones;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Capa HTTP: rutas, códigos de estado, validación del JSON y que el PIN nunca salga en la respuesta. */
@WebMvcTest({UsuarioController.class, AuthController.class})
class UsuarioControllerTest {

    @Autowired MockMvc mvc;
    @MockBean UsuarioService servicio;

    private Usuario ejemplo(long id, Rol rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre("Docente Demo");
        u.setRol(rol);
        u.setCorreo("docente.a@mpaz.cl");
        u.setCurso("2A");
        u.setAvatar("🍎");
        u.setPinHash("hash-secreto");
        u.setSal("sal");
        u.marcarCreacion(Instant.EPOCH);
        return u;
    }

    private static final String REGISTRO = """
            {"nombre":"Profe Nueva","rol":"DOCENTE","correo":"profe@mpaz.cl","pin":"5678","curso":"2°C",
             "preguntaSeguridad":"¿Color favorito?","respuestaSeguridad":"azul"}""";

    @Test
    void getListaFiltraPorRolYNoExponeElPin() throws Exception {
        when(servicio.listar(Rol.DOCENTE)).thenReturn(List.of(ejemplo(200L, Rol.DOCENTE)));
        mvc.perform(get("/api/usuarios").param("rol", "DOCENTE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rol").value("DOCENTE"))
                .andExpect(jsonPath("$[0].pinHash").doesNotExist())
                .andExpect(jsonPath("$[0].sal").doesNotExist());
    }

    @Test
    void rolDesconocidoEnLaUrlEs400() throws Exception {
        mvc.perform(get("/api/usuarios").param("rol", "PROFESOR")).andExpect(status().isBadRequest());
    }

    @Test
    void postRegistroDevuelve201() throws Exception {
        when(servicio.registrar(any())).thenReturn(ejemplo(1000L, Rol.DOCENTE));
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1000));
    }

    @Test
    void postRegistroInvalidoDevuelve400ConErroresPorCampo() throws Exception {
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"A\",\"rol\":\"DOCENTE\",\"correo\":\"malo\",\"pin\":\"12\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.pin").exists());
    }

    @Test
    void errorDeReglaDelRolLlegaComoErroresPorCampo() throws Exception {
        when(servicio.registrar(any())).thenThrow(
                new Excepciones.SolicitudInvalida("Revisa los datos enviados", java.util.Map.of("curso", "Indica tu curso con el formato 2°A")));
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.curso").exists());
    }

    @Test
    void loginIncorrectoDevuelve401() throws Exception {
        when(servicio.login(200L, "0000")).thenThrow(new Excepciones.NoAutorizado("Perfil o PIN incorrecto"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":200,\"pin\":\"0000\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Perfil o PIN incorrecto"));
    }

    @Test
    void loginCorrectoDevuelveElUsuario() throws Exception {
        when(servicio.login(200L, "2000")).thenReturn(ejemplo(200L, Rol.DOCENTE));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":200,\"pin\":\"2000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Docente Demo"));
    }

    @Test
    void recuperarPreguntaYNuevoPin() throws Exception {
        Usuario u = ejemplo(200L, Rol.DOCENTE);
        u.setPreguntaSeguridad("Mascota?");
        when(servicio.buscarPorCorreo("docente.a@mpaz.cl")).thenReturn(u);
        mvc.perform(post("/api/auth/recuperar/pregunta").contentType(MediaType.APPLICATION_JSON).content("{\"correo\":\"docente.a@mpaz.cl\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pregunta").value("Mascota?"))
                .andExpect(jsonPath("$.usuarioId").value(200));

        when(servicio.recuperar(any())).thenReturn(u);
        mvc.perform(post("/api/auth/recuperar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"docente.a@mpaz.cl\",\"respuesta\":\"luna\",\"nuevoPin\":\"9999\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void putPerfilYGetInexistente() throws Exception {
        when(servicio.actualizarPerfil(eq(200L), any())).thenReturn(ejemplo(200L, Rol.DOCENTE));
        mvc.perform(put("/api/usuarios/200").contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Profe Ana\",\"avatar\":\"📚\"}"))
                .andExpect(status().isOk());

        when(servicio.obtener(9L)).thenThrow(new Excepciones.NoEncontrado("No existe el usuario 9"));
        mvc.perform(get("/api/usuarios/9")).andExpect(status().isNotFound());
    }

    @Test
    void deleteDevuelve204OConflictoEnCuentaDemo() throws Exception {
        mvc.perform(delete("/api/usuarios/1001")).andExpect(status().isNoContent());
        doThrow(new Excepciones.Conflicto("Las cuentas de demostración no se pueden eliminar")).when(servicio).eliminar(200L);
        mvc.perform(delete("/api/usuarios/200")).andExpect(status().isConflict());
    }
}
