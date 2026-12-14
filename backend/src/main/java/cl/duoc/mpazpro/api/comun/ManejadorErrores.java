package cl.duoc.mpazpro.api.comun;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Todas las respuestas de error tienen la misma forma:
 * { "mensaje": "...", "errores": { "campo": "detalle" } }
 * La app muestra "mensaje" y, si vienen, los errores bajo cada campo.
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

    @ExceptionHandler(Excepciones.NoEncontrado.class)
    public ResponseEntity<ErrorApi> noEncontrado(Excepciones.NoEncontrado e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorApi(e.getMessage(), Map.of()));
    }

    @ExceptionHandler(Excepciones.Conflicto.class)
    public ResponseEntity<ErrorApi> conflicto(Excepciones.Conflicto e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorApi(e.getMessage(), Map.of()));
    }
}
