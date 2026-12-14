package cl.duoc.mpazpro.usuarios.usuario;

import cl.duoc.mpazpro.usuarios.comun.EntidadAuditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * Tabla "usuarios". Hereda id y fechas de {@link EntidadAuditable}.
 * El PIN y la respuesta de seguridad NUNCA se guardan en texto plano: solo su hash con sal.
 */
@Entity
@Table(name = "usuarios", indexes = @Index(columnList = "correo", unique = true))
public class Usuario extends EntidadAuditable {

    @Column(nullable = false, length = 40)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private Rol rol;

    @Column(length = 80)
    private String correo;          // null en estudiantes (niños de 7-8 años)

    @Column(length = 4)
    private String curso;           // docentes y estudiantes, ej. "2°A"

    private Long docenteId;         // estudiantes: su profesor/a jefe
    private Long pupiloId;          // apoderados: el estudiante a su cargo

    @Column(nullable = false, length = 8)
    private String avatar;

    @Column(nullable = false, length = 64)
    private String pinHash;

    @Column(nullable = false, length = 32)
    private String sal;

    @Column(length = 80)
    private String preguntaSeguridad;

    @Column(length = 64)
    private String respuestaHash;

    @Override
    public String descripcion() {
        return rol.etiqueta() + " " + nombre;
    }

    public boolean esCuentaDemo() {
        return getId() != null && getId() < UsuarioService.PRIMER_ID_REGISTRADO;
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getCurso() { return curso; }
    public void setCurso(String curso) { this.curso = curso; }
    public Long getDocenteId() { return docenteId; }
    public void setDocenteId(Long docenteId) { this.docenteId = docenteId; }
    public Long getPupiloId() { return pupiloId; }
    public void setPupiloId(Long pupiloId) { this.pupiloId = pupiloId; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public String getPinHash() { return pinHash; }
    public void setPinHash(String pinHash) { this.pinHash = pinHash; }
    public String getSal() { return sal; }
    public void setSal(String sal) { this.sal = sal; }
    public String getPreguntaSeguridad() { return preguntaSeguridad; }
    public void setPreguntaSeguridad(String preguntaSeguridad) { this.preguntaSeguridad = preguntaSeguridad; }
    public String getRespuestaHash() { return respuestaHash; }
    public void setRespuestaHash(String respuestaHash) { this.respuestaHash = respuestaHash; }
}
