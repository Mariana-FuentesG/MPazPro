package cl.duoc.mpazpro.api.observacion;

import cl.duoc.mpazpro.api.observacion.ObservacionDtos.ObservacionRequest;
import cl.duoc.mpazpro.api.observacion.ObservacionDtos.ObservacionResponse;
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
 *   GET    /api/observaciones?estudianteId=301   observaciones de un estudiante
 *   GET    /api/observaciones/{id}
 *   POST   /api/observaciones
 *   PUT    /api/observaciones/{id}
 *   DELETE /api/observaciones/{id}
 */
@RestController
@RequestMapping("/api/observaciones")
public class ObservacionController {

    private final ObservacionService servicio;

    public ObservacionController(ObservacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<ObservacionResponse> listar(@RequestParam(required = false) Long estudianteId) {
        return servicio.listar(estudianteId).stream().map(ObservacionResponse::de).toList();
    }

    @GetMapping("/{id}")
    public ObservacionResponse obtener(@PathVariable Long id) {
        return ObservacionResponse.de(servicio.obtener(id));
    }

    @PostMapping
    public ResponseEntity<ObservacionResponse> crear(@Valid @RequestBody ObservacionRequest req) {
        Observacion o = servicio.crear(req);
        return ResponseEntity.created(URI.create("/api/observaciones/" + o.getId())).body(ObservacionResponse.de(o));
    }

    @PutMapping("/{id}")
    public ObservacionResponse actualizar(@PathVariable Long id, @Valid @RequestBody ObservacionRequest req) {
        return ObservacionResponse.de(servicio.actualizar(id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
