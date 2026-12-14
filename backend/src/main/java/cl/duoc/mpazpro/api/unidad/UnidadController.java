package cl.duoc.mpazpro.api.unidad;

import cl.duoc.mpazpro.api.unidad.UnidadDtos.EstadoRequest;
import cl.duoc.mpazpro.api.unidad.UnidadDtos.UnidadRequest;
import cl.duoc.mpazpro.api.unidad.UnidadDtos.UnidadResponse;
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
 * Endpoints del currículo:
 *   GET    /api/unidades            lista (filtro opcional ?estado=PUBLICADO)
 *   GET    /api/unidades/{id}       una unidad
 *   POST   /api/unidades            crea (queda en BORRADOR)
 *   PUT    /api/unidades/{id}       edita
 *   PUT    /api/unidades/{id}/estado cambia el estado (flujo de aprobación UTP)
 *   DELETE /api/unidades/{id}       elimina (solo BORRADOR o DESHABILITADO)
 */
@RestController
@RequestMapping("/api/unidades")
public class UnidadController {

    private final UnidadService servicio;

    public UnidadController(UnidadService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<UnidadResponse> listar(@RequestParam(required = false) EstadoUnidad estado) {
        return servicio.listar(estado).stream().map(UnidadResponse::de).toList();
    }

    @GetMapping("/{id}")
    public UnidadResponse obtener(@PathVariable Long id) {
        return UnidadResponse.de(servicio.obtener(id));
    }

    @PostMapping
    public ResponseEntity<UnidadResponse> crear(@Valid @RequestBody UnidadRequest req) {
        Unidad u = servicio.crear(req);
        return ResponseEntity.created(URI.create("/api/unidades/" + u.getId())).body(UnidadResponse.de(u));
    }

    @PutMapping("/{id}")
    public UnidadResponse actualizar(@PathVariable Long id, @Valid @RequestBody UnidadRequest req) {
        return UnidadResponse.de(servicio.actualizar(id, req));
    }

    @PutMapping("/{id}/estado")
    public UnidadResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest req) {
        return UnidadResponse.de(servicio.cambiarEstado(id, req.estado()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
