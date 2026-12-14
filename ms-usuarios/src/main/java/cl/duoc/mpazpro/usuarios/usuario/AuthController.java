package cl.duoc.mpazpro.usuarios.usuario;

import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.LoginRequest;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.PreguntaRequest;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.PreguntaResponse;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.RecuperarRequest;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.UsuarioResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Autenticación:
 *   POST /api/auth/login                 inicio de sesión (perfil + PIN)        200 / 401
 *   POST /api/auth/recuperar/pregunta    paso 1: pregunta de seguridad del correo 200 / 404
 *   POST /api/auth/recuperar             paso 2: respuesta + nuevo PIN          200 / 401
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService servicio;

    public AuthController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/login")
    public UsuarioResponse login(@Valid @RequestBody LoginRequest req) {
        return UsuarioResponse.de(servicio.login(req.usuarioId(), req.pin()));
    }

    @PostMapping("/recuperar/pregunta")
    public PreguntaResponse pregunta(@Valid @RequestBody PreguntaRequest req) {
        Usuario u = servicio.buscarPorCorreo(req.correo());
        return new PreguntaResponse(u.getId(), u.getPreguntaSeguridad());
    }

    @PostMapping("/recuperar")
    public UsuarioResponse recuperar(@Valid @RequestBody RecuperarRequest req) {
        return UsuarioResponse.de(servicio.recuperar(req));
    }
}
