package cl.duoc.mpazpro.api.unidad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Tabla "unidades": una unidad didáctica con su objetivo de aprendizaje (OA) principal. */
@Entity
@Table(name = "unidades")
public class Unidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer asignaturaId; // 1 Lenguaje, 2 Matemática, 3 Ciencias, 4 Historia

    @Column(nullable = false, length = 80)
    private String titulo;

    @Column(length = 1200)
    private String textoReferencia = "";

    @Column(nullable = false, unique = true, length = 12)
    private String codigoOa;

    @Column(nullable = false, length = 300)
    private String descripcionOa;

    @Column(nullable = false, length = 60)
    private String eje;

    @Column(nullable = false, length = 60)
    private String origen;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoUnidad estado = EstadoUnidad.BORRADOR;

    @Column(nullable = false)
    private Instant creadaEn;

    @Column(nullable = false)
    private Instant modificadaEn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getAsignaturaId() { return asignaturaId; }
    public void setAsignaturaId(Integer asignaturaId) { this.asignaturaId = asignaturaId; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getTextoReferencia() { return textoReferencia; }
    public void setTextoReferencia(String textoReferencia) { this.textoReferencia = textoReferencia; }
    public String getCodigoOa() { return codigoOa; }
    public void setCodigoOa(String codigoOa) { this.codigoOa = codigoOa; }
    public String getDescripcionOa() { return descripcionOa; }
    public void setDescripcionOa(String descripcionOa) { this.descripcionOa = descripcionOa; }
    public String getEje() { return eje; }
    public void setEje(String eje) { this.eje = eje; }
    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }
    public EstadoUnidad getEstado() { return estado; }
    public void setEstado(EstadoUnidad estado) { this.estado = estado; }
    public Instant getCreadaEn() { return creadaEn; }
    public void setCreadaEn(Instant creadaEn) { this.creadaEn = creadaEn; }
    public Instant getModificadaEn() { return modificadaEn; }
    public void setModificadaEn(Instant modificadaEn) { this.modificadaEn = modificadaEn; }
}
