package cl.duoc.mpazpro.api.observacion;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

/** Tabla "observaciones": comentario pedagógico que el docente registra en el informe de un estudiante. */
@Entity
@Table(name = "observaciones", indexes = @Index(columnList = "estudianteId"))
public class Observacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long estudianteId; // id ficticio del estudiante en la app

    @Column(nullable = false)
    private Long docenteId;

    @Column(nullable = false, length = 12)
    private String codigoOa;

    @Column(nullable = false, length = 500)
    private String texto;

    @Column(nullable = false)
    private Instant creadaEn;

    @Column(nullable = false)
    private Instant modificadaEn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEstudianteId() { return estudianteId; }
    public void setEstudianteId(Long estudianteId) { this.estudianteId = estudianteId; }
    public Long getDocenteId() { return docenteId; }
    public void setDocenteId(Long docenteId) { this.docenteId = docenteId; }
    public String getCodigoOa() { return codigoOa; }
    public void setCodigoOa(String codigoOa) { this.codigoOa = codigoOa; }
    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
    public Instant getCreadaEn() { return creadaEn; }
    public void setCreadaEn(Instant creadaEn) { this.creadaEn = creadaEn; }
    public Instant getModificadaEn() { return modificadaEn; }
    public void setModificadaEn(Instant modificadaEn) { this.modificadaEn = modificadaEn; }
}
