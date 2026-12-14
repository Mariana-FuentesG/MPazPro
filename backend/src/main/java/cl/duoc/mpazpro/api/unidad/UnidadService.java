package cl.duoc.mpazpro.api.unidad;

import cl.duoc.mpazpro.api.comun.Excepciones;
import cl.duoc.mpazpro.api.unidad.UnidadDtos.UnidadRequest;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reglas de negocio del currículo. El controlador solo traduce HTTP; aquí se decide. */
@Service
public class UnidadService {

    private final UnidadRepository repositorio;
    private final Clock reloj;

    public UnidadService(UnidadRepository repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<Unidad> listar(EstadoUnidad estado) {
        return estado == null
                ? repositorio.findAllByOrderByAsignaturaIdAscTituloAsc()
                : repositorio.findByEstadoOrderByAsignaturaIdAscTituloAsc(estado);
    }

    @Transactional(readOnly = true)
    public Unidad obtener(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new Excepciones.NoEncontrado("No existe la unidad " + id));
    }

    @Transactional
    public Unidad crear(UnidadRequest req) {
        String codigo = normalizar(req.codigoOa());
        repositorio.findByCodigoOa(codigo).ifPresent(u -> {
            throw new Excepciones.Conflicto("Ya existe una unidad con el OA " + codigo);
        });
        Instant ahora = Instant.now(reloj);
        Unidad u = new Unidad();
        copiar(req, u, codigo);
        u.setEstado(EstadoUnidad.BORRADOR);
        u.setCreadaEn(ahora);
        u.setModificadaEn(ahora);
        return repositorio.save(u);
    }

    /** Editar algo ya revisado o aprobado lo devuelve a revisión, igual que en la app. */
    @Transactional
    public Unidad actualizar(Long id, UnidadRequest req) {
        Unidad u = obtener(id);
        String codigo = normalizar(req.codigoOa());
        repositorio.findByCodigoOa(codigo)
                .filter(otra -> !otra.getId().equals(id))
                .ifPresent(otra -> {
                    throw new Excepciones.Conflicto("Ya existe una unidad con el OA " + codigo);
                });
        copiar(req, u, codigo);
        if (u.getEstado() != EstadoUnidad.BORRADOR) u.setEstado(EstadoUnidad.EN_REVISION);
        u.setModificadaEn(Instant.now(reloj));
        return repositorio.save(u);
    }

    @Transactional
    public Unidad cambiarEstado(Long id, EstadoUnidad nuevo) {
        Unidad u = obtener(id);
        if (!u.getEstado().siguientesPermitidos().contains(nuevo)) {
            throw new Excepciones.Conflicto("No se puede pasar de " + u.getEstado() + " a " + nuevo);
        }
        u.setEstado(nuevo);
        u.setModificadaEn(Instant.now(reloj));
        return repositorio.save(u);
    }

    @Transactional
    public void eliminar(Long id) {
        Unidad u = obtener(id);
        if (!u.getEstado().eliminable()) {
            throw new Excepciones.Conflicto("Solo se pueden eliminar unidades en borrador o deshabilitadas");
        }
        repositorio.delete(u);
    }

    private static String normalizar(String codigo) {
        return codigo.trim().toUpperCase();
    }

    private static void copiar(UnidadRequest req, Unidad u, String codigo) {
        u.setAsignaturaId(req.asignaturaId());
        u.setTitulo(req.titulo().trim());
        u.setTextoReferencia(req.textoReferencia() == null ? "" : req.textoReferencia().trim());
        u.setCodigoOa(codigo);
        u.setDescripcionOa(req.descripcionOa().trim());
        u.setEje(req.eje().trim());
        u.setOrigen(req.origen().trim());
    }
}
