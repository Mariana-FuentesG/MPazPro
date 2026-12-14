package cl.duoc.mpazpro.api.unidad;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Objetos que viajan en el JSON. Las validaciones replican las de la app (Validacion.kt). */
public final class UnidadDtos {
    private UnidadDtos() {}

    /** Cuerpo de POST y PUT /api/unidades. */
    public record UnidadRequest(
            @NotNull(message = "Selecciona una asignatura")
            @Min(value = 1, message = "Asignatura no válida") @Max(value = 4, message = "Asignatura no válida")
            Integer asignaturaId,

            @NotBlank(message = "El título es obligatorio")
            @Size(min = 5, max = 80, message = "El título debe tener entre 5 y 80 caracteres")
            String titulo,

            @Size(max = 1200, message = "Máximo 1200 caracteres")
            String textoReferencia,

            @NotBlank(message = "El código del OA es obligatorio")
            @Pattern(regexp = "^[A-Z]{2}0?2 OA \\d{1,2}$", message = "Formato esperado: MA02 OA 09")
            String codigoOa,

            @NotBlank(message = "Describe el objetivo de aprendizaje")
            @Size(min = 15, max = 300, message = "La descripción debe tener entre 15 y 300 caracteres")
            String descripcionOa,

            @NotBlank(message = "Indica el eje curricular")
            @Size(min = 3, max = 60, message = "El eje debe tener entre 3 y 60 caracteres")
            String eje,

            @NotBlank(message = "Declara el origen del material")
            String origen
    ) {}

    /** Cuerpo de PUT /api/unidades/{id}/estado. */
    public record EstadoRequest(@NotNull(message = "Indica el nuevo estado") EstadoUnidad estado) {}

    /** Respuesta: fechas como milisegundos para que la app las lea fácil. */
    public record UnidadResponse(
            Long id, Integer asignaturaId, String titulo, String textoReferencia, String codigoOa,
            String descripcionOa, String eje, String origen, EstadoUnidad estado,
            long creadaEn, long modificadaEn
    ) {
        public static UnidadResponse de(Unidad u) {
            return new UnidadResponse(
                    u.getId(), u.getAsignaturaId(), u.getTitulo(), u.getTextoReferencia(), u.getCodigoOa(),
                    u.getDescripcionOa(), u.getEje(), u.getOrigen(), u.getEstado(),
                    u.getCreadaEn().toEpochMilli(), u.getModificadaEn().toEpochMilli());
        }
    }
}
