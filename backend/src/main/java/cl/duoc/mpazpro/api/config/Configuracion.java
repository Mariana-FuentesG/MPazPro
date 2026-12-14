package cl.duoc.mpazpro.api.config;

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
}
