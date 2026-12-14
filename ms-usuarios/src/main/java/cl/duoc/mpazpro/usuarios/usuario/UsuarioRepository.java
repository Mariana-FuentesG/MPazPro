package cl.duoc.mpazpro.usuarios.usuario;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByCorreoIgnoreCase(String correo);
    boolean existsByCorreoIgnoreCase(String correo);
    List<Usuario> findByRolOrderByNombreAsc(Rol rol);
    List<Usuario> findAllByOrderByRolAscNombreAsc();
    Optional<Usuario> findTopByOrderByIdDesc();
}
