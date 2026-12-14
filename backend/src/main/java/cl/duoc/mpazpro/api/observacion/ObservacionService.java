package cl.duoc.mpazpro.api.observacion;

import cl.duoc.mpazpro.api.comun.Excepciones;
import cl.duoc.mpazpro.api.observacion.ObservacionDtos.ObservacionRequest;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ObservacionService {

    private final ObservacionRepository repositorio;
    private final Clock reloj;

    public ObservacionService(ObservacionRepository repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<Observacion> listar(Long estudianteId) {
        return estudianteId == null
                ? repositorio.findAllByOrderByCreadaEnDesc()
                : repositorio.findByEstudianteIdOrderByCreadaEnDesc(estudianteId);
    }

    @Transactional(readOnly = true)
    public Observacion obtener(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new Excepciones.NoEncontrado("No existe la observación " + id));
    }

    @Transactional
    public Observacion crear(ObservacionRequest req) {
        Instant ahora = Instant.now(reloj);
        Observacion o = new Observacion();
        copiar(req, o);
        o.setCreadaEn(ahora);
        o.setModificadaEn(ahora);
        return repositorio.save(o);
    }

    /** Solo el docente que la escribió puede modificarla. */
    @Transactional
    public Observacion actualizar(Long id, ObservacionRequest req) {
        Observacion o = obtener(id);
        if (!o.getDocenteId().equals(req.docenteId())) {
            throw new Excepciones.Conflicto("Solo el docente que escribió la observación puede editarla");
        }
        copiar(req, o);
        o.setModificadaEn(Instant.now(reloj));
        return repositorio.save(o);
    }

    @Transactional
    public void eliminar(Long id) {
        repositorio.delete(obtener(id));
    }

    private static void copiar(ObservacionRequest req, Observacion o) {
        o.setEstudianteId(req.estudianteId());
        o.setDocenteId(req.docenteId());
        o.setCodigoOa(req.codigoOa().trim().toUpperCase());
        o.setTexto(req.texto().trim());
    }
}
