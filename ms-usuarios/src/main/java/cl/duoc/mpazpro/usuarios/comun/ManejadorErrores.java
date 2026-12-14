package cl.duoc.mpazpro.usuarios.comun;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Todas las respuestas de error tienen la misma forma que en el microservicio de currículo:
 * { "mensaje": "...", "errores": { "campo": "detalle" } }
 */
@RestControllerAdvice
public class ManejadorErrores {

    public record ErrorApi(String mensaje, Map<String, String> errores) {}

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorApi> validacion(MethodArgumentNotValidException e) {
        Map<String, String> errores = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> errores.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ErrorApi("Revisa los datos enviados", errores));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorApi> jsonInvalido(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new ErrorApi("El cuerpo de la solicitud no es válido", Map.of()));
    }

    /** Parámetro de la URL con formato incorrecto, ej. ?rol=PROFESOR */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorApi> parametroInvalido(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body(new ErrorApi("Parámetro no válido: " + e.getName(), Map.of()));
    }

    /** Un solo manejador para todos los errores de negocio: el código lo decide cada subclase. */
    @ExceptionHandler(Excepciones.ErrorNegocio.class)
    public ResponseEntity<ErrorApi> negocio(Excepciones.ErrorNegocio e) {
        return ResponseEntity.status(e.codigoHttp()).body(new ErrorApi(e.getMessage(), e.errores()));
    }
}
