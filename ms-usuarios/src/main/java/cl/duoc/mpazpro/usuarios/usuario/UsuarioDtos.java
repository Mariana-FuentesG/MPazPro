package cl.duoc.mpazpro.usuarios.usuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Cuerpos JSON que entran y salen del microservicio. */
public final class UsuarioDtos {
    private UsuarioDtos() {}

    static final String PIN = "^\\d{4}$";
    static final String MSG_PIN = "El PIN tiene 4 números";

    /** POST /api/usuarios (registro). Solo DOCENTE y APODERADO pueden crear su cuenta. */
    public record RegistroRequest(
            @NotBlank(message = "Escribe tu nombre") @Size(min = 3, max = 40, message = "Entre 3 y 40 caracteres") String nombre,
            @NotNull(message = "Elige un rol") Rol rol,
            @NotBlank(message = "Escribe tu correo") @Email(message = "Correo no válido") @Size(max = 80) String correo,
            @NotBlank(message = "Escribe un PIN") @Pattern(regexp = PIN, message = MSG_PIN) String pin,
            String curso,
            Long pupiloId,
            @Size(max = 8) String avatar,
            @NotBlank(message = "Elige una pregunta de seguridad") @Size(max = 80) String preguntaSeguridad,
            @NotBlank(message = "Escribe la respuesta") @Size(min = 2, max = 40, message = "Entre 2 y 40 caracteres") String respuestaSeguridad
    ) {}

    /** POST /api/auth/login */
    public record LoginRequest(
            @NotNull(message = "Elige tu perfil") @Positive Long usuarioId,
            @NotBlank(message = "Escribe tu PIN") @Pattern(regexp = PIN, message = MSG_PIN) String pin
    ) {}

    /** POST /api/auth/recuperar/pregunta */
    public record PreguntaRequest(
            @NotBlank(message = "Escribe tu correo") @Email(message = "Correo no válido") String correo
    ) {}

    public record PreguntaResponse(Long usuarioId, String pregunta) {}

    /** POST /api/auth/recuperar */
    public record RecuperarRequest(
            @NotBlank(message = "Escribe tu correo") @Email(message = "Correo no válido") String correo,
            @NotBlank(message = "Escribe la respuesta") String respuesta,
            @NotBlank(message = "Escribe el nuevo PIN") @Pattern(regexp = PIN, message = MSG_PIN) String nuevoPin
    ) {}

    /** PUT /api/usuarios/{id} (modificar perfil). Para cambiar el PIN se exige el PIN actual. */
    public record PerfilRequest(
            @NotBlank(message = "Escribe tu nombre") @Size(min = 3, max = 40, message = "Entre 3 y 40 caracteres") String nombre,
            @NotBlank(message = "Elige un avatar") @Size(max = 8) String avatar,
            @Email(message = "Correo no válido") @Size(max = 80) String correo,
            String pinActual,
            @Pattern(regexp = PIN, message = MSG_PIN) String pinNuevo
    ) {}

    /** Lo que se devuelve de un usuario: nunca incluye el PIN ni la respuesta. */
    public record UsuarioResponse(
            Long id, String nombre, Rol rol, String correo, String curso, Long docenteId, Long pupiloId,
            String avatar, long creadoEn, long modificadoEn
    ) {
        public static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(
                    u.getId(), u.getNombre(), u.getRol(), u.getCorreo(), u.getCurso(), u.getDocenteId(), u.getPupiloId(),
                    u.getAvatar(), u.getCreadoEn().toEpochMilli(), u.getModificadoEn().toEpochMilli());
        }
    }
}
