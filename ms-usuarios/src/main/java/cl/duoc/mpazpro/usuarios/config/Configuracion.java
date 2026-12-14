package cl.duoc.mpazpro.usuarios.config;

import java.security.SecureRandom;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Configuracion {

    /** Reloj inyectable: en las pruebas se reemplaza por uno fijo. */
    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }

    /** Generador de "sal" para cifrar PIN y respuestas de seguridad. */
    @Bean
    public SecureRandom aleatorio() {
        return new SecureRandom();
    }
}
