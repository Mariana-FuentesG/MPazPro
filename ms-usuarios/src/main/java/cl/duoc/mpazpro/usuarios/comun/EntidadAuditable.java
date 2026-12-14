package cl.duoc.mpazpro.usuarios.comun;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;

/**
 * Clase base (abstracta) de las entidades: id y fechas de auditoría.
 * Las entidades concretas la heredan con "extends" y JPA mapea estos campos
 * en la tabla de cada una.
 */
@MappedSuperclass
public abstract class EntidadAuditable {

    /** Lo asigna el servicio (los usuarios de demostración tienen ids fijos, igual que en la app). */
    @Id
    private Long id;

    @Column(nullable = false)
    private Instant creadoEn;

    @Column(nullable = false)
    private Instant modificadoEn;

    /** Marca la creación y la última modificación con la misma hora. */
    public void marcarCreacion(Instant ahora) {
        this.creadoEn = ahora;
        this.modificadoEn = ahora;
    }

    public void marcarModificacion(Instant ahora) {
        this.modificadoEn = ahora;
    }

    /** Cada entidad describe qué es (se usa en mensajes y registros). */
    public abstract String descripcion();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Instant getCreadoEn() { return creadoEn; }
    public Instant getModificadoEn() { return modificadoEn; }
}
