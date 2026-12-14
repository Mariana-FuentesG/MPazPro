package cl.duoc.mpazpro.usuarios.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.mpazpro.usuarios.comun.Excepciones;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.PerfilRequest;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.RecuperarRequest;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.RegistroRequest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock UsuarioRepository repositorio;
    final Cifrador cifrador = new Cifrador(new SecureRandom());
    final Instant ahora = Instant.parse("2026-12-10T12:00:00Z");
    UsuarioService servicio;

    @BeforeEach
    void preparar() {
        servicio = new UsuarioService(repositorio, cifrador, Clock.fixed(ahora, ZoneOffset.UTC));
    }

    private RegistroRequest registro(Rol rol, String curso, Long pupilo) {
        return new RegistroRequest("  Profe Nueva  ", rol, "Profe@Mpaz.cl", "5678", curso, pupilo, null,
                "¿Color favorito?", "Azul");
    }

    /** Usuario existente con PIN 2000 y respuesta "luna". */
    private Usuario existente(long id, Rol rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre("Docente Demo 2°A");
        u.setRol(rol);
        u.setCorreo("docente.a@mpaz.cl");
        u.setAvatar("🍎");
        u.setPreguntaSeguridad("¿Mascota?");
        servicio.asignarSecretos(u, "2000", "luna");
        u.marcarCreacion(ahora);
        return u;
    }

    // ------------------------------------------------------------ registro

    @Test
    void registrarDocenteCifraElPinYAsignaIdDesde1000() {
        when(repositorio.existsByCorreoIgnoreCase("profe@mpaz.cl")).thenReturn(false);
        when(repositorio.findTopByOrderByIdDesc()).thenReturn(Optional.of(existente(401L, Rol.APODERADO)));
        when(repositorio.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        Usuario u = servicio.registrar(registro(Rol.DOCENTE, "2°C", null));

        assertThat(u.getId()).isEqualTo(1000L);
        assertThat(u.getNombre()).isEqualTo("Profe Nueva");
        assertThat(u.getCorreo()).isEqualTo("profe@mpaz.cl");
        assertThat(u.getCurso()).isEqualTo("2°C");
        assertThat(u.getAvatar()).isEqualTo("🍎");
        assertThat(u.getPinHash()).isNotEqualTo("5678");
        assertThat(cifrador.coincide("5678", u.getSal(), u.getPinHash())).isTrue();
        assertThat(cifrador.coincide("azul", u.getSal(), u.getRespuestaHash())).isTrue();
        assertThat(u.getCreadoEn()).isEqualTo(ahora);
    }

    @Test
    void registrarUtpNoEstaPermitido() {
        assertThatThrownBy(() -> servicio.registrar(registro(Rol.UTP, null, null)))
                .isInstanceOf(Excepciones.SolicitudInvalida.class)
                .satisfies(e -> assertThat(((Excepciones.SolicitudInvalida) e).errores()).containsKey("rol"));
        verify(repositorio, never()).save(any());
    }

    @Test
    void docenteSinCursoValidoFalla() {
        assertThatThrownBy(() -> servicio.registrar(registro(Rol.DOCENTE, "segundo", null)))
                .isInstanceOf(Excepciones.SolicitudInvalida.class)
                .satisfies(e -> assertThat(((Excepciones.SolicitudInvalida) e).errores()).containsKey("curso"));
    }

    @Test
    void apoderadoConPupiloQueNoEsEstudianteFalla() {
        when(repositorio.findById(200L)).thenReturn(Optional.of(existente(200L, Rol.DOCENTE)));
        assertThatThrownBy(() -> servicio.registrar(registro(Rol.APODERADO, null, 200L)))
                .isInstanceOf(Excepciones.SolicitudInvalida.class)
                .satisfies(e -> assertThat(((Excepciones.SolicitudInvalida) e).errores()).containsKey("pupiloId"));
    }

    @Test
    void apoderadoConPupiloValidoSeRegistra() {
        when(repositorio.findById(302L)).thenReturn(Optional.of(existente(302L, Rol.ESTUDIANTE)));
        when(repositorio.existsByCorreoIgnoreCase("profe@mpaz.cl")).thenReturn(false);
        when(repositorio.findTopByOrderByIdDesc()).thenReturn(Optional.of(existente(1004L, Rol.DOCENTE)));
        when(repositorio.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        Usuario u = servicio.registrar(registro(Rol.APODERADO, "2°A", 302L));

        assertThat(u.getId()).isEqualTo(1005L);
        assertThat(u.getPupiloId()).isEqualTo(302L);
        assertThat(u.getCurso()).isNull();
        assertThat(u.getAvatar()).isEqualTo("🏡");
    }

    @Test
    void correoRepetidoEsConflicto() {
        when(repositorio.existsByCorreoIgnoreCase("profe@mpaz.cl")).thenReturn(true);
        assertThatThrownBy(() -> servicio.registrar(registro(Rol.DOCENTE, "2°A", null)))
                .isInstanceOf(Excepciones.Conflicto.class);
    }

    // ------------------------------------------------------------ login y recuperación

    @Test
    void loginCorrectoEIncorrecto() {
        when(repositorio.findById(200L)).thenReturn(Optional.of(existente(200L, Rol.DOCENTE)));
        when(repositorio.findById(999L)).thenReturn(Optional.empty());

        assertThat(servicio.login(200L, "2000").getId()).isEqualTo(200L);
        assertThatThrownBy(() -> servicio.login(200L, "0000")).isInstanceOf(Excepciones.NoAutorizado.class);
        assertThatThrownBy(() -> servicio.login(999L, "2000")).isInstanceOf(Excepciones.NoAutorizado.class);
    }

    @Test
    void recuperarConRespuestaCorrectaCambiaElPin() {
        Usuario u = existente(200L, Rol.DOCENTE);
        when(repositorio.findByCorreoIgnoreCase("docente.a@mpaz.cl")).thenReturn(Optional.of(u));
        when(repositorio.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        servicio.recuperar(new RecuperarRequest("docente.a@mpaz.cl", "  LUNA ", "9999"));

        assertThat(cifrador.coincide("9999", u.getSal(), u.getPinHash())).isTrue();
        assertThat(cifrador.coincide("2000", u.getSal(), u.getPinHash())).isFalse();
    }

    @Test
    void recuperarConRespuestaIncorrectaNoCambiaNada() {
        when(repositorio.findByCorreoIgnoreCase("docente.a@mpaz.cl")).thenReturn(Optional.of(existente(200L, Rol.DOCENTE)));
        assertThatThrownBy(() -> servicio.recuperar(new RecuperarRequest("docente.a@mpaz.cl", "sol", "9999")))
                .isInstanceOf(Excepciones.NoAutorizado.class);
        verify(repositorio, never()).save(any());
    }

    @Test
    void correoInexistenteYCuentaSinPregunta() {
        when(repositorio.findByCorreoIgnoreCase("nadie@mpaz.cl")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.buscarPorCorreo("nadie@mpaz.cl")).isInstanceOf(Excepciones.NoEncontrado.class);

        Usuario sinPregunta = existente(300L, Rol.DOCENTE);
        sinPregunta.setPreguntaSeguridad(null);
        when(repositorio.findByCorreoIgnoreCase("x@mpaz.cl")).thenReturn(Optional.of(sinPregunta));
        assertThatThrownBy(() -> servicio.buscarPorCorreo("x@mpaz.cl")).isInstanceOf(Excepciones.Conflicto.class);
    }

    // ------------------------------------------------------------ perfil y eliminación

    @Test
    void actualizarPerfilCambiaNombreAvatarYPinConPinActual() {
        Usuario u = existente(200L, Rol.DOCENTE);
        when(repositorio.findById(200L)).thenReturn(Optional.of(u));
        when(repositorio.findByCorreoIgnoreCase("nuevo@mpaz.cl")).thenReturn(Optional.empty());
        when(repositorio.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        servicio.actualizarPerfil(200L, new PerfilRequest(" Profe Ana ", "📚", "NUEVO@mpaz.cl", "2000", "3333"));

        assertThat(u.getNombre()).isEqualTo("Profe Ana");
        assertThat(u.getAvatar()).isEqualTo("📚");
        assertThat(u.getCorreo()).isEqualTo("nuevo@mpaz.cl");
        assertThat(cifrador.coincide("3333", u.getSal(), u.getPinHash())).isTrue();
    }

    @Test
    void cambiarPinConPinActualIncorrectoFalla() {
        when(repositorio.findById(200L)).thenReturn(Optional.of(existente(200L, Rol.DOCENTE)));
        assertThatThrownBy(() -> servicio.actualizarPerfil(200L, new PerfilRequest("Profe Ana", "📚", null, "1111", "3333")))
                .isInstanceOf(Excepciones.NoAutorizado.class);
    }

    @Test
    void correoDeOtraCuentaEsConflicto() {
        when(repositorio.findById(200L)).thenReturn(Optional.of(existente(200L, Rol.DOCENTE)));
        when(repositorio.findByCorreoIgnoreCase("utp@mpaz.cl")).thenReturn(Optional.of(existente(100L, Rol.UTP)));
        assertThatThrownBy(() -> servicio.actualizarPerfil(200L, new PerfilRequest("Profe Ana", "📚", "utp@mpaz.cl", null, null)))
                .isInstanceOf(Excepciones.Conflicto.class);
    }

    @Test
    void noSeEliminanCuentasDemoPeroSiLasRegistradas() {
        when(repositorio.findById(200L)).thenReturn(Optional.of(existente(200L, Rol.DOCENTE)));
        assertThatThrownBy(() -> servicio.eliminar(200L)).isInstanceOf(Excepciones.Conflicto.class);

        Usuario registrado = existente(1001L, Rol.APODERADO);
        when(repositorio.findById(1001L)).thenReturn(Optional.of(registrado));
        servicio.eliminar(1001L);
        verify(repositorio).delete(registrado);
    }

    @Test
    void listarConYSinFiltro() {
        servicio.listar(null);
        verify(repositorio).findAllByOrderByRolAscNombreAsc();
        servicio.listar(Rol.ESTUDIANTE);
        verify(repositorio).findByRolOrderByNombreAsc(Rol.ESTUDIANTE);
    }
}
