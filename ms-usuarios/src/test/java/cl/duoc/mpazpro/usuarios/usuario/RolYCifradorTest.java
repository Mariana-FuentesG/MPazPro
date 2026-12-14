package cl.duoc.mpazpro.usuarios.usuario;

import static org.assertj.core.api.Assertions.assertThat;

import cl.duoc.mpazpro.usuarios.comun.Excepciones;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.RegistroRequest;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Polimorfismo del enum Rol, herencia de los errores y cifrado de secretos. */
class RolYCifradorTest {

    private RegistroRequest req(Rol rol, String curso, Long pupilo) {
        return new RegistroRequest("Nombre", rol, "a@b.cl", "1234", curso, pupilo, null, "¿P?", "r");
    }

    @Test
    void cadaRolDecideSiPermiteAutoRegistro() {
        assertThat(Rol.UTP.permiteAutoRegistro()).isFalse();
        assertThat(Rol.ESTUDIANTE.permiteAutoRegistro()).isFalse();
        assertThat(Rol.DOCENTE.permiteAutoRegistro()).isTrue();
        assertThat(Rol.APODERADO.permiteAutoRegistro()).isTrue();
        assertThat(Rol.APODERADO.etiqueta()).isEqualTo("Apoderado");
    }

    @Test
    void cadaRolValidaSusPropiosDatos() {
        Map<String, String> errores = new HashMap<>();
        Rol.DOCENTE.validarRegistro(req(Rol.DOCENTE, "2°A", null), errores);
        Rol.UTP.validarRegistro(req(Rol.UTP, null, null), errores);
        assertThat(errores).isEmpty();

        Rol.DOCENTE.validarRegistro(req(Rol.DOCENTE, "2A", null), errores);
        Rol.APODERADO.validarRegistro(req(Rol.APODERADO, null, null), errores);
        assertThat(errores).containsKeys("curso", "pupiloId");
    }

    @Test
    void cadaErrorDeNegocioTieneSuCodigoHttp() {
        Excepciones.ErrorNegocio[] errores = {
                new Excepciones.SolicitudInvalida("x", Map.of("campo", "detalle")),
                new Excepciones.NoAutorizado("x"),
                new Excepciones.NoEncontrado("x"),
                new Excepciones.Conflicto("x"),
        };
        assertThat(errores).extracting(Excepciones.ErrorNegocio::codigoHttp).containsExactly(400, 401, 404, 409);
        assertThat(errores[0].errores()).containsEntry("campo", "detalle");
        assertThat(errores[1].errores()).isEmpty();
    }

    @Test
    void cifradorUsaSalYNoGuardaElValorPlano() {
        Cifrador c = new Cifrador(new SecureRandom());
        String sal1 = c.nuevaSal();
        String sal2 = c.nuevaSal();
        assertThat(sal1).isNotEqualTo(sal2);
        assertThat(c.hash("1234", sal1)).isNotEqualTo("1234").isNotEqualTo(c.hash("1234", sal2));
        assertThat(c.coincide("1234", sal1, c.hash("1234", sal1))).isTrue();
        assertThat(c.coincide("0000", sal1, c.hash("1234", sal1))).isFalse();
        assertThat(c.coincide("1234", sal1, null)).isFalse();
        assertThat(Cifrador.normalizarRespuesta("  LuNa ")).isEqualTo("luna");
        assertThat(Cifrador.normalizarRespuesta(null)).isEmpty();
    }

    @Test
    void usuarioDescribeSuRolYDetectaCuentasDemo() {
        Usuario u = new Usuario();
        u.setId(200L);
        u.setRol(Rol.DOCENTE);
        u.setNombre("Ana");
        assertThat(u.descripcion()).isEqualTo("Docente Ana");
        assertThat(u.esCuentaDemo()).isTrue();
        u.setId(1000L);
        assertThat(u.esCuentaDemo()).isFalse();
    }
}
