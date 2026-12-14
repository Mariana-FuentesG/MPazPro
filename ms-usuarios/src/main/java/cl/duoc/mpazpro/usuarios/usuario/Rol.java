package cl.duoc.mpazpro.usuarios.usuario;

import cl.duoc.mpazpro.usuarios.usuario.UsuarioDtos.RegistroRequest;
import java.util.Map;

/**
 * Los 4 roles del caso, con privilegios distintos.
 * Polimorfismo: cada constante sobrescribe las reglas que le corresponden
 * (quién puede crear su propia cuenta y qué datos extra exige).
 */
public enum Rol {

    /** Jefatura UTP: aprueba el currículo. La cuenta la crea el colegio, no se auto-registra. */
    UTP("Jefatura UTP") {
        @Override public boolean permiteAutoRegistro() { return false; }
    },

    /** Docente: asigna OA y revisa informes de SU curso. */
    DOCENTE("Docente") {
        @Override public boolean permiteAutoRegistro() { return true; }

        @Override
        public void validarRegistro(RegistroRequest r, Map<String, String> errores) {
            if (r.curso() == null || !r.curso().trim().matches(PATRON_CURSO)) {
                errores.put("curso", "Indica tu curso con el formato 2°A");
            }
        }
    },

    /** Estudiante de 7-8 años: lo inscribe su docente; no tiene correo. */
    ESTUDIANTE("Estudiante") {
        @Override public boolean permiteAutoRegistro() { return false; }
    },

    /** Apoderado: solo ve el avance y las observaciones de su pupilo/a. */
    APODERADO("Apoderado") {
        @Override public boolean permiteAutoRegistro() { return true; }

        @Override
        public void validarRegistro(RegistroRequest r, Map<String, String> errores) {
            if (r.pupiloId() == null) errores.put("pupiloId", "Selecciona a tu pupilo/a");
        }
    };

    static final String PATRON_CURSO = "^2°[A-Z]$";

    private final String etiqueta;

    Rol(String etiqueta) { this.etiqueta = etiqueta; }

    public String etiqueta() { return etiqueta; }

    /** ¿Puede una persona crear su propia cuenta con este rol desde la app? */
    public abstract boolean permiteAutoRegistro();

    /** Reglas extra del rol. Por defecto no exige nada; DOCENTE y APODERADO la sobrescriben. */
    public void validarRegistro(RegistroRequest r, Map<String, String> errores) {
        // sin reglas adicionales
    }
}
