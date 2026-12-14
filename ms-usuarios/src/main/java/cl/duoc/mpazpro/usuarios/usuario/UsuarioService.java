package cl.duoc.mpazpro.usuarios.usuario;

import cl.duoc.mpazpro.usuarios.comun.Excepciones;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.PerfilRequest;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.RecuperarRequest;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.RegistroRequest;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reglas de negocio de las cuentas: registro, login, recuperación y perfil. */
@Service
public class UsuarioService {

    /** Los ids menores son las cuentas de demostración (los mismos de la app). */
    public static final long PRIMER_ID_REGISTRADO = 1000L;

    private final UsuarioRepository repositorio;
    private final Cifrador cifrador;
    private final Clock reloj;

    public UsuarioService(UsuarioRepository repositorio, Cifrador cifrador, Clock reloj) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar(Rol rol) {
        return rol == null ? repositorio.findAllByOrderByRolAscNombreAsc() : repositorio.findByRolOrderByNombreAsc(rol);
    }

    @Transactional(readOnly = true)
    public Usuario obtener(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new Excepciones.NoEncontrado("No existe el usuario " + id));
    }

    /** Registro de usuarios. Las reglas propias de cada rol las aplica el propio Rol (polimorfismo). */
    @Transactional
    public Usuario registrar(RegistroRequest req) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (!req.rol().permiteAutoRegistro()) {
            errores.put("rol", "Las cuentas de " + req.rol().etiqueta() + " las crea el colegio");
        } else {
            req.rol().validarRegistro(req, errores);
        }
        if (req.rol() == Rol.APODERADO && req.pupiloId() != null) {
            boolean esEstudiante = repositorio.findById(req.pupiloId())
                    .map(u -> u.getRol() == Rol.ESTUDIANTE).orElse(false);
            if (!esEstudiante) errores.put("pupiloId", "El estudiante seleccionado no existe");
        }
        if (!errores.isEmpty()) throw new Excepciones.SolicitudInvalida("Revisa los datos enviados", errores);

        String correo = req.correo().trim().toLowerCase();
        if (repositorio.existsByCorreoIgnoreCase(correo)) {
            throw new Excepciones.Conflicto("Ya existe una cuenta con ese correo");
        }

        Usuario u = new Usuario();
        u.setId(siguienteId());
        u.setNombre(req.nombre().trim());
        u.setRol(req.rol());
        u.setCorreo(correo);
        u.setCurso(req.rol() == Rol.DOCENTE ? req.curso().trim() : null);
        u.setPupiloId(req.rol() == Rol.APODERADO ? req.pupiloId() : null);
        u.setAvatar(req.avatar() == null || req.avatar().isBlank() ? avatarPorDefecto(req.rol()) : req.avatar().trim());
        u.setPreguntaSeguridad(req.preguntaSeguridad().trim());
        asignarSecretos(u, req.pin(), req.respuestaSeguridad());
        u.marcarCreacion(Instant.now(reloj));
        return repositorio.save(u);
    }

    /** Inicio de sesión: perfil + PIN. */
    @Transactional(readOnly = true)
    public Usuario login(Long usuarioId, String pin) {
        Usuario u = repositorio.findById(usuarioId)
                .orElseThrow(() -> new Excepciones.NoAutorizado("Perfil o PIN incorrecto"));
        if (!cifrador.coincide(pin, u.getSal(), u.getPinHash())) {
            throw new Excepciones.NoAutorizado("Perfil o PIN incorrecto");
        }
        return u;
    }

    /** Paso 1 de la recuperación: devuelve la pregunta de seguridad de esa cuenta. */
    @Transactional(readOnly = true)
    public Usuario buscarPorCorreo(String correo) {
        Usuario u = repositorio.findByCorreoIgnoreCase(correo.trim())
                .orElseThrow(() -> new Excepciones.NoEncontrado("No hay una cuenta con ese correo"));
        if (u.getPreguntaSeguridad() == null) {
            throw new Excepciones.Conflicto("Esta cuenta no tiene pregunta de seguridad. Pide ayuda a la Jefatura UTP");
        }
        return u;
    }

    /** Paso 2 de la recuperación: si la respuesta es correcta, se reemplaza el PIN. */
    @Transactional
    public Usuario recuperar(RecuperarRequest req) {
        Usuario u = buscarPorCorreo(req.correo());
        String respuesta = Cifrador.normalizarRespuesta(req.respuesta());
        if (!cifrador.coincide(respuesta, u.getSal(), u.getRespuestaHash())) {
            throw new Excepciones.NoAutorizado("La respuesta de seguridad no es correcta");
        }
        u.setPinHash(cifrador.hash(req.nuevoPin(), u.getSal()));
        u.marcarModificacion(Instant.now(reloj));
        return repositorio.save(u);
    }

    /** Modificación de perfil. Cambiar el PIN exige escribir el PIN actual. */
    @Transactional
    public Usuario actualizarPerfil(Long id, PerfilRequest req) {
        Usuario u = obtener(id);
        u.setNombre(req.nombre().trim());
        u.setAvatar(req.avatar().trim());

        if (req.correo() != null && !req.correo().isBlank() && u.getRol() != Rol.ESTUDIANTE) {
            String correo = req.correo().trim().toLowerCase();
            boolean esOtro = repositorio.findByCorreoIgnoreCase(correo).map(o -> !o.getId().equals(id)).orElse(false);
            if (esOtro) throw new Excepciones.Conflicto("Ya existe una cuenta con ese correo");
            u.setCorreo(correo);
        }

        if (req.pinNuevo() != null && !req.pinNuevo().isBlank()) {
            if (req.pinActual() == null || !cifrador.coincide(req.pinActual(), u.getSal(), u.getPinHash())) {
                throw new Excepciones.NoAutorizado("El PIN actual no es correcto");
            }
            u.setPinHash(cifrador.hash(req.pinNuevo(), u.getSal()));
        }
        u.marcarModificacion(Instant.now(reloj));
        return repositorio.save(u);
    }

    /** Eliminar cuenta. Las cuentas de demostración se protegen para no romper la demo. */
    @Transactional
    public void eliminar(Long id) {
        Usuario u = obtener(id);
        if (u.esCuentaDemo()) {
            throw new Excepciones.Conflicto("Las cuentas de demostración no se pueden eliminar");
        }
        repositorio.delete(u);
    }

    // ------------------------------------------------------------------ auxiliares

    /** Guarda PIN y respuesta cifrados con una sal nueva. También lo usa la carga de datos iniciales. */
    public void asignarSecretos(Usuario u, String pin, String respuesta) {
        String sal = cifrador.nuevaSal();
        u.setSal(sal);
        u.setPinHash(cifrador.hash(pin, sal));
        u.setRespuestaHash(respuesta == null ? null : cifrador.hash(Cifrador.normalizarRespuesta(respuesta), sal));
    }

    private long siguienteId() {
        long ultimo = repositorio.findTopByOrderByIdDesc().map(Usuario::getId).orElse(0L);
        return Math.max(PRIMER_ID_REGISTRADO, ultimo + 1);
    }

    private static String avatarPorDefecto(Rol rol) {
        return switch (rol) {
            case UTP -> "🗂️";
            case DOCENTE -> "🍎";
            case ESTUDIANTE -> "🙂";
            case APODERADO -> "🏡";
        };
    }
}
