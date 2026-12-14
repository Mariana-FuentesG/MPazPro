package cl.duoc.mpazpro.api.observacion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class ObservacionDtos {
    private ObservacionDtos() {}

    /** Cuerpo de POST y PUT /api/observaciones. */
    public record ObservacionRequest(
            @NotNull(message = "Falta el estudiante") @Positive Long estudianteId,
            @NotNull(message = "Falta el docente") @Positive Long docenteId,
            @NotBlank(message = "Indica el objetivo de aprendizaje") @Size(max = 12) String codigoOa,
            @NotBlank(message = "Escribe la observación pedagógica")
            @Size(min = 10, max = 500, message = "La observación debe tener entre 10 y 500 caracteres")
            String texto
    ) {}

    public record ObservacionResponse(
            Long id, Long estudianteId, Long docenteId, String codigoOa, String texto,
            long creadaEn, long modificadaEn
    ) {
        public static ObservacionResponse de(Observacion o) {
            return new ObservacionResponse(
                    o.getId(), o.getEstudianteId(), o.getDocenteId(), o.getCodigoOa(), o.getTexto(),
                    o.getCreadaEn().toEpochMilli(), o.getModificadaEn().toEpochMilli());
        }
    }
}
