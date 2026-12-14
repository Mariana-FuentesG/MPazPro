package cl.duoc.mpazpro.usuarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservicio de usuarios de MPAZ PRO 2.º (puerto 9091).
 * Registro, inicio de sesión, recuperación de PIN y perfil de los 4 roles:
 * Jefatura UTP, Docente, Estudiante y Apoderado. Todos los datos son ficticios.
 */
@SpringBootApplication
public class MsUsuariosApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsUsuariosApplication.class, args);
    }
}
