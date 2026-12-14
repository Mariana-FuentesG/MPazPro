package cl.duoc.mpazpro.api.unidad;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data genera el SQL a partir del nombre de cada método. */
public interface UnidadRepository extends JpaRepository<Unidad, Long> {
    List<Unidad> findAllByOrderByAsignaturaIdAscTituloAsc();
    List<Unidad> findByEstadoOrderByAsignaturaIdAscTituloAsc(EstadoUnidad estado);
    Optional<Unidad> findByCodigoOa(String codigoOa);
}
