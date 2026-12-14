package cl.duoc.mpazpro.domain.puertos

/*
 * "Puertos": interfaces que los ViewModels usan para los recursos nativos.
 * La implementación real (platform/) usa Android; en las pruebas se reemplaza
 * por un mock de MockK. Así la lógica se prueba sin emulador.
 */

/** Sonido + vibración al responder. Implementación: RetroalimentacionSensorial. */
interface Retroalimentacion {
    fun acierto()
    fun error()
    fun logro()
}

/** Notificación del sistema. Implementación: Notificador. */
interface Avisador {
    fun avisar(id: Int, titulo: String, texto: String): Boolean
}
