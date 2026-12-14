package cl.duoc.mpazpro.usuarios.usuario;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Cifra PIN y respuestas de seguridad con SHA-256 + sal aleatoria.
 * Así, aunque alguien abra la base de datos, no ve los PIN.
 */
@Component
public class Cifrador {

    private final SecureRandom aleatorio;

    public Cifrador(SecureRandom aleatorio) {
        this.aleatorio = aleatorio;
    }

    public String nuevaSal() {
        byte[] bytes = new byte[16];
        aleatorio.nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    public String hash(String valor, String sal) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] resultado = sha.digest((sal + ":" + valor).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(resultado);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    public boolean coincide(String valor, String sal, String hashGuardado) {
        return hashGuardado != null && MessageDigest.isEqual(
                hash(valor, sal).getBytes(StandardCharsets.UTF_8),
                hashGuardado.getBytes(StandardCharsets.UTF_8));
    }

    /** Las respuestas de seguridad no distinguen mayúsculas ni espacios extra. */
    public static String normalizarRespuesta(String respuesta) {
        return respuesta == null ? "" : respuesta.trim().toLowerCase(Locale.ROOT);
    }
}
