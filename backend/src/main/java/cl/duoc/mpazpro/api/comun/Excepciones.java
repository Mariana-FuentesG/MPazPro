package cl.duoc.mpazpro.api.comun;

/** Errores de negocio que el manejador global convierte en respuestas HTTP. */
public final class Excepciones {
    private Excepciones() {}

    /** 404: el recurso pedido no existe. */
    public static class NoEncontrado extends RuntimeException {
        public NoEncontrado(String mensaje) { super(mensaje); }
    }

    /** 409: la operación choca con una regla (estado no permitido, código repetido...). */
    public static class Conflicto extends RuntimeException {
        public Conflicto(String mensaje) { super(mensaje); }
    }
}
