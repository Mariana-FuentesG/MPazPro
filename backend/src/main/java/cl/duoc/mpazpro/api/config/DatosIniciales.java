package cl.duoc.mpazpro.api.config;

import cl.duoc.mpazpro.api.observacion.Observacion;
import cl.duoc.mpazpro.api.observacion.ObservacionRepository;
import cl.duoc.mpazpro.api.unidad.EstadoUnidad;
import cl.duoc.mpazpro.api.unidad.Unidad;
import cl.duoc.mpazpro.api.unidad.UnidadRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Carga datos 100 % FICTICIOS la primera vez que arranca (tabla vacía).
 * Los códigos de OA coinciden con la semilla de la app: así la app reconoce
 * sus unidades locales al sincronizar.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private final UnidadRepository unidades;
    private final ObservacionRepository observaciones;
    private final Clock reloj;

    public DatosIniciales(UnidadRepository unidades, ObservacionRepository observaciones, Clock reloj) {
        this.unidades = unidades;
        this.observaciones = observaciones;
        this.reloj = reloj;
    }

    @Override
    public void run(String... args) {
        if (unidades.count() > 0) return;

        unidad(1, "Leo y comprendo cuentos breves", "LE02 OA 05",
                "Comprender cuentos breves: reconocer personajes, lugar y hechos principales.", "Lectura",
                EstadoUnidad.PUBLICADO,
                "El paraguas de Benjamín\n\nBenjamín fue al parque con su abuela. De pronto empezó a llover. "
                        + "La abuela abrió un paraguas amarillo y caminaron juntos a casa. Al llegar, tomaron "
                        + "leche caliente mirando la lluvia por la ventana.");
        unidad(2, "Sumo y resto hasta el 100", "MA02 OA 09",
                "Sumar y restar números hasta 100 usando estrategias como descomponer en decenas y unidades.",
                "Números y operaciones", EstadoUnidad.PUBLICADO, "");
        unidad(3, "Los animales y sus hábitats", "CN02 OA 03",
                "Relacionar animales de Chile con el hábitat donde viven y lo que necesitan para vivir.",
                "Ciencias de la vida", EstadoUnidad.AUTORIZADO, "");
        unidad(4, "Paisajes de Chile", "HI02 OA 08",
                "Reconocer paisajes del norte, centro y sur de Chile y algunas de sus características.",
                "Geografía", EstadoUnidad.PUBLICADO, "");
        unidad(4, "Mi comunidad y sus trabajos", "HI02 OA 11",
                "Identificar trabajos de la comunidad y su aporte a la vida diaria.",
                "Formación ciudadana", EstadoUnidad.BORRADOR, "");

        Observacion o = new Observacion();
        o.setEstudianteId(302L);
        o.setDocenteId(200L);
        o.setCodigoOa("MA02 OA 09");
        o.setTexto("Resuelve sumas descomponiendo sin ayuda. Reforzar restas con canje.");
        o.setCreadaEn(Instant.now(reloj));
        o.setModificadaEn(Instant.now(reloj));
        observaciones.save(o);
    }

    private void unidad(int asignatura, String titulo, String codigo, String descripcion, String eje,
                        EstadoUnidad estado, String texto) {
        Instant ahora = Instant.now(reloj);
        Unidad u = new Unidad();
        u.setAsignaturaId(asignatura);
        u.setTitulo(titulo);
        u.setCodigoOa(codigo);
        u.setDescripcionOa(descripcion);
        u.setEje(eje);
        u.setOrigen("Propio (equipo docente)");
        u.setEstado(estado);
        u.setTextoReferencia(texto);
        u.setCreadaEn(ahora);
        u.setModificadaEn(ahora);
        unidades.save(u);
    }
}
