package cl.duoc.mpazpro.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservicio de MPAZ PRO 2.º.
 * Expone el currículo (unidades y objetivos de aprendizaje) y las observaciones
 * pedagógicas que consume la app Android. Todos los datos son ficticios.
 */
@SpringBootApplication
public class MpazApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(MpazApiApplication.class, args);
    }
}
