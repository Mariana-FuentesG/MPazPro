package cl.duoc.mpazpro.api.observacion;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObservacionRepository extends JpaRepository<Observacion, Long> {
    List<Observacion> findByEstudianteIdOrderByCreadaEnDesc(Long estudianteId);
    List<Observacion> findAllByOrderByCreadaEnDesc();
}
