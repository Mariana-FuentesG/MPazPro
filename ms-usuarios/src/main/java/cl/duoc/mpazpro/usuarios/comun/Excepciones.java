package cl.duoc.mpazpro.usuarios.comun;

import java.util.Map;

/**
 * Errores de negocio. Todas heredan de {@link ErrorNegocio} y el manejador global
 * las convierte en la respuesta HTTP que corresponde (herencia + polimorfismo:
 * cada subclase decide su propio código de estado).
 */
public final class Excepciones {
    private Excepciones() {}

    /** Clase base: cada error sabe qué código HTTP le corresponde. */
    public abstract static class ErrorNegocio extends RuntimeException {
        protected ErrorNegocio(String mensaje) { super(mensaje); }

        public abstract int codigoHttp();

        /** Detalle por campo (vacío salvo en errores de validación). */
        public Map<String, String> errores() { return Map.of(); }
    }

    /** 400: datos que no cumplen las reglas del rol (curso, pupilo...). */
    public static class SolicitudInvalida extends ErrorNegocio {
        private final Map<String, String> errores;

        public SolicitudInvalida(String mensaje, Map<String, String> errores) {
            super(mensaje);
            this.errores = Map.copyOf(errores);
        }

        @Override public int codigoHttp() { return 400; }
        @Override public Map<String, String> errores() { return errores; }
    }

    /** 401: PIN o respuesta de seguridad incorrectos. */
    public static class NoAutorizado extends ErrorNegocio {
        public NoAutorizado(String mensaje) { super(mensaje); }
        @Override public int codigoHttp() { return 401; }
    }

    /** 404: el recurso pedido no existe. */
    public static class NoEncontrado extends ErrorNegocio {
        public NoEncontrado(String mensaje) { super(mensaje); }
        @Override public int codigoHttp() { return 404; }
    }

    /** 409: la operación choca con una regla (correo repetido, cuenta de demostración...). */
    public static class Conflicto extends ErrorNegocio {
        public Conflicto(String mensaje) { super(mensaje); }
        @Override public int codigoHttp() { return 409; }
    }
}
