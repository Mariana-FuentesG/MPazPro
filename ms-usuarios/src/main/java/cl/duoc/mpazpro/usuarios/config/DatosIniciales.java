package cl.duoc.mpazpro.usuarios.config;

import cl.duoc.mpazpro.usuarios.usuario.Rol;
import cl.duoc.mpazpro.usuarios.usuario.Usuario;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioRepository;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioService;
import java.time.Clock;
import java.time.Instant;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Carga las cuentas 100 % FICTICIAS la primera vez (tabla vacía).
 * Los ids coinciden con la semilla de la app para que ambas bases hablen de las mismas personas.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    static final String PREGUNTA = "¿Cómo se llamaba tu primera mascota?";
    static final String RESPUESTA = "luna";

    private final UsuarioRepository usuarios;
    private final UsuarioService servicio;
    private final Clock reloj;

    public DatosIniciales(UsuarioRepository usuarios, UsuarioService servicio, Clock reloj) {
        this.usuarios = usuarios;
        this.servicio = servicio;
        this.reloj = reloj;
    }

    @Override
    public void run(String... args) {
        if (usuarios.count() > 0) return;

        adulto(100L, "UTP Demo", Rol.UTP, "utp@mpaz.cl", null, null, "1000", "🗂️");
        adulto(200L, "Docente Demo 2°A", Rol.DOCENTE, "docente.a@mpaz.cl", "2°A", null, "2000", "🍎");
        adulto(201L, "Docente Demo 2°B", Rol.DOCENTE, "docente.b@mpaz.cl", "2°B", null, "2001", "📐");
        adulto(401L, "Apoderado Demo", Rol.APODERADO, "apoderado@mpaz.cl", null, 302L, "4000", "🏡");

        estudiante(301L, "Zorro Azul", "2°A", 200L, "🦊");
        estudiante(302L, "Búho Verde", "2°A", 200L, "🦉");
        estudiante(303L, "Tortuga Roja", "2°A", 200L, "🐢");
        estudiante(304L, "Delfín Amarillo", "2°A", 200L, "🐬");
        estudiante(311L, "Pingüino Lila", "2°B", 201L, "🐧");
        estudiante(312L, "Huemul Café", "2°B", 201L, "🦌");
    }

    private void adulto(Long id, String nombre, Rol rol, String correo, String curso, Long pupilo, String pin, String avatar) {
        Usuario u = base(id, nombre, rol, curso, avatar);
        u.setCorreo(correo);
        u.setPupiloId(pupilo);
        u.setPreguntaSeguridad(PREGUNTA);
        servicio.asignarSecretos(u, pin, RESPUESTA);
        usuarios.save(u);
    }

    private void estudiante(Long id, String nombre, String curso, Long docente, String avatar) {
        Usuario u = base(id, nombre, Rol.ESTUDIANTE, curso, avatar);
        u.setDocenteId(docente);
        servicio.asignarSecretos(u, "1234", null); // los niños recuperan su PIN con su docente
        usuarios.save(u);
    }

    private Usuario base(Long id, String nombre, Rol rol, String curso, String avatar) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre(nombre);
        u.setRol(rol);
        u.setCurso(curso);
        u.setAvatar(avatar);
        u.marcarCreacion(Instant.now(reloj));
        return u;
    }
}
