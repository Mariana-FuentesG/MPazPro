package cl.duoc.mpazpro.usuarios.usuario;

import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.PerfilRequest;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.RegistroRequest;
import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.UsuarioResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CRUD de usuarios:
 *   GET    /api/usuarios?rol=ESTUDIANTE   lista (filtro opcional por rol)
 *   GET    /api/usuarios/{id}             perfil
 *   POST   /api/usuarios                  registro de usuario
 *   PUT    /api/usuarios/{id}             modificar perfil
 *   DELETE /api/usuarios/{id}             eliminar cuenta
 */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService servicio;

    public UsuarioController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<UsuarioResponse> listar(@RequestParam(required = false) Rol rol) {
        return servicio.listar(rol).stream().map(UsuarioResponse::de).toList();
    }

    @GetMapping("/{id}")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return UsuarioResponse.de(servicio.obtener(id));
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroRequest req) {
        Usuario u = servicio.registrar(req);
        return ResponseEntity.created(URI.create("/api/usuarios/" + u.getId())).body(UsuarioResponse.de(u));
    }

    @PutMapping("/{id}")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody PerfilRequest req) {
        return UsuarioResponse.de(servicio.actualizarPerfil(id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
