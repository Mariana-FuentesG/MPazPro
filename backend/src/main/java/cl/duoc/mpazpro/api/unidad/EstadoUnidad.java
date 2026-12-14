package cl.duoc.mpazpro.api.unidad;

import java.util.List;

/** Ciclo de vida de una unidad: las mismas reglas que la app (Enums.kt). */
public enum EstadoUnidad {
    BORRADOR, EN_REVISION, AUTORIZADO, PUBLICADO, DESHABILITADO;

    public List<EstadoUnidad> siguientesPermitidos() {
        return switch (this) {
            case BORRADOR -> List.of(EN_REVISION);
            case EN_REVISION -> List.of(AUTORIZADO, BORRADOR);
            case AUTORIZADO -> List.of(PUBLICADO, DESHABILITADO);
            case PUBLICADO -> List.of(DESHABILITADO);
            case DESHABILITADO -> List.of(BORRADOR);
        };
    }

    /** Solo se puede eliminar lo que ningún estudiante está viendo. */
    public boolean eliminable() {
        return this == BORRADOR || this == DESHABILITADO;
    }
}
