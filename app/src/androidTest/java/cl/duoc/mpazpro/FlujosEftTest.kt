package cl.duoc.mpazpro

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.File

/**
 * Prueba de interfaz (IE 3.1.1): recorre en un emulador real las pantallas y flujos del EFT
 * con los dos microservicios encendidos, y guarda capturas de pantalla como evidencia.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class FlujosEftTest {

    @get:Rule val regla = createAndroidComposeRule<MainActivity>()

    // ----------------------------------------------------------------- ayudas

    private fun esperar(m: SemanticsMatcher, ms: Long = 30_000) {
        regla.waitUntil(ms) { regla.onAllNodes(m, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        Thread.sleep(400) // pausa corta para que el video del recorrido se pueda seguir
    }

    private fun esperarTexto(t: String, sub: Boolean = false) = esperar(hasText(t, substring = sub))

    private fun campo(etiqueta: String) = regla.onNode(hasSetTextAction() and hasText(etiqueta))

    private fun escribir(etiqueta: String, valor: String) = campo(etiqueta).performScrollTo().performTextInput(valor)

    private fun boton(texto: String) = regla.onNode(hasText(texto) and hasClickAction())

    private fun captura(nombre: String) {
        regla.waitForIdle()
        Thread.sleep(700) // deja terminar las animaciones
        val bmp = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "capturas")
        dir.mkdirs()
        File(dir, "$nombre.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Marca en el registro del sistema: sirve para poner subtítulos al video del recorrido. */
    private fun paso(texto: String) { Log.i("MPAZ_PASO", texto) }

    private fun ingresar(rol: String, perfil: String, pin: String) {
        paso("Ingreso como $perfil ($rol)")
        esperarTexto("¿Quién eres?")
        regla.onNodeWithText(rol).performClick()
        esperarTexto(perfil)
        regla.onNodeWithText(perfil).performScrollTo().performClick()
        escribir("Tu PIN (4 números)", pin)
        boton("Entrar").performScrollTo().performClick()
        esperar(hasContentDescription("Mi perfil"))
    }

    private fun salir(descripcion: String = "Cerrar sesión") {
        regla.onNodeWithContentDescription(descripcion).performClick()
        esperarTexto("¿Quién eres?")
    }

    // ----------------------------------------------------------------- flujos

    @Test fun a_registroDeUsuario() {
        esperarTexto("Crear cuenta")
        esperar(hasContentDescription("Logo de MPAZ PRO 2.º"))
        captura("00_ingreso_logo")
        paso("Pantalla de ingreso: logo propio y 4 roles")
        Thread.sleep(1500)
        paso("Registro de usuario")
        boton("Crear cuenta").performScrollTo().performClick()
        esperarTexto("¿Cómo usarás MPAZ PRO?")

        paso("Validación por campo: errores en rojo")
        // Enviar vacío: aparecen los errores por campo
        boton("Crear cuenta").performScrollTo().performClick()
        esperarTexto("Escribe tu nombre")
        captura("01_registro_errores")

        // El formulario quedó desplazado hacia abajo: primero se vuelve al selector de rol
        regla.onNodeWithText("Apoderado").performScrollTo().performClick()
        esperarTexto("¿Quién es tu pupilo/a?")
        escribir("Nombre", "Apoderada Prueba")
        escribir("Correo", "prueba${System.currentTimeMillis()}@mpaz.cl")
        esperarTexto("Zorro Azul", sub = true)
        regla.onNode(hasText("Zorro Azul", substring = true) and hasClickAction()).performScrollTo().performClick()
        escribir("PIN de 4 números", "1357")
        escribir("Repite el PIN", "1357")
        escribir("Respuesta", "sol")
        captura("02_registro_completo")

        paso("POST /api/usuarios → cuenta creada en ms-usuarios")
        boton("Crear cuenta").performScrollTo().performClick()
        esperarTexto("¡Cuenta creada!")
        captura("03_registro_exitoso")
        regla.onNodeWithText("Ir a ingresar").performClick()

        // La cuenta nueva entra contra ms-usuarios
        ingresar("Apoderado", "Apoderada Prueba", "1357")
        esperarTexto("Bienvenido/a, Apoderada Prueba")
        esperarTexto("Zorro Azul", sub = true)
        captura("04_apoderada_nueva_inicio")
        salir()
    }

    @Test fun b_recuperarPin() {
        esperarTexto("¿Olvidaste tu PIN?")
        paso("Recuperación de PIN con pregunta de seguridad")
        regla.onNodeWithText("¿Olvidaste tu PIN?").performScrollTo().performClick()
        esperarTexto("Escribe el correo de tu cuenta", sub = true)
        escribir("Correo", "docente.b@mpaz.cl")
        captura("05_recuperar_correo")
        boton("Continuar").performClick()

        esperarTexto("¿Cómo se llamaba tu primera mascota?")
        escribir("Tu respuesta", "luna")
        escribir("Nuevo PIN (4 números)", "2001")
        escribir("Repite el nuevo PIN", "2001")
        captura("06_recuperar_pregunta")
        boton("Cambiar PIN").performScrollTo().performClick()

        esperarTexto("¡Listo! Tu PIN fue cambiado.")
        captura("07_recuperar_listo")
        boton("Volver al ingreso").performClick()

        ingresar("Docente", "Docente Demo 2°B", "2001")
        captura("08_docente_b_con_pin_recuperado")
        salir()
    }

    @Test fun c_apoderadoYPerfil() {
        ingresar("Apoderado", "Apoderado Demo", "4000")
        paso("Apoderado: avance de su pupilo (solo lectura)")
        esperarTexto("Bienvenido/a, Apoderado Demo")
        esperarTexto("Búho Verde", sub = true)
        Thread.sleep(1500)
        captura("09_apoderado_inicio")

        paso("Mi perfil: permisos según el rol (polimorfismo)")
        regla.onNodeWithContentDescription("Mi perfil").performClick()
        esperarTexto("Lo que puedes hacer como Apoderado")
        captura("10_perfil_apoderado")

        paso("Modificar perfil: PUT /api/usuarios/{id}")
        regla.onNode(hasText("🦉") and hasClickAction()).performScrollTo().performClick()
        boton("Guardar cambios").performScrollTo().performClick()
        esperarTexto("Perfil actualizado")
        captura("11_perfil_guardado")

        regla.onNodeWithContentDescription("Volver").performClick()
        esperarTexto("Bienvenido/a", sub = true)
        salir()
    }

    @Test fun d_cuatroRoles() {
        ingresar("Jefatura UTP", "UTP Demo", "1000")
        captura("12_utp_inicio")
        regla.onNodeWithContentDescription("Mi perfil").performClick()
        esperarTexto("Lo que puedes hacer como Jefatura UTP")
        captura("13_perfil_utp")
        regla.onNodeWithContentDescription("Volver").performClick()
        salir()

        ingresar("Docente", "Docente Demo 2°A", "2000")
        captura("14_docente_inicio")
        salir()

        ingresar("Estudiante", "Zorro Azul", "1234")
        captura("15_estudiante_inicio")
        salir("Salir")
    }

    /** IE 3.1.3: la API externa (Wikipedia) se consume en vivo y se muestra en la interfaz. */
    @Test fun e_diccionarioApiExterna() {
        // Estudiante: lista cerrada de palabras
        ingresar("Estudiante", "Zorro Azul", "1234")
        paso("API externa: diccionario con Wikipedia")
        regla.onNodeWithContentDescription("Diccionario ilustrado").performClick()
        esperarTexto("Toca una palabra")
        regla.onNode(hasText("🦅 Cóndor") and hasClickAction()).performScrollTo().performClick()
        esperarTexto("Fuente: Wikipedia en español (licencia CC BY-SA)", sub = false)
        // El título lo decide Wikipedia (ej. "Vultur gryphus"): basta con que llegue la tarjeta con su fuente
        esperar(hasContentDescription("Escuchar", substring = true) or hasText("Escuchar", substring = true))
        regla.onNodeWithText("Fuente: Wikipedia en español (licencia CC BY-SA)").performScrollTo()
        Thread.sleep(3000) // deja cargar la imagen desde Wikimedia
        captura("16_diccionario_estudiante_wikipedia")
        regla.onNodeWithContentDescription("Volver").performClick()
        esperar(hasContentDescription("Mi perfil"))
        salir("Salir")

        // Docente: búsqueda libre
        ingresar("Docente", "Docente Demo 2°A", "2000")
        regla.onNodeWithContentDescription("Diccionario ilustrado").performClick()
        esperarTexto("Toca una palabra")
        paso("Docente: búsqueda libre en Wikipedia")
        escribir("Buscar una palabra", "Volcán")
        boton("Buscar").performScrollTo().performClick()
        esperarTexto("Fuente: Wikipedia en español (licencia CC BY-SA)")
        Espresso.closeSoftKeyboard()
        regla.onNodeWithText("Fuente: Wikipedia en español (licencia CC BY-SA)").performScrollTo()
        Thread.sleep(3000)
        captura("17_diccionario_docente_busqueda_libre")
        regla.onNodeWithContentDescription("Volver").performClick()
        esperar(hasContentDescription("Mi perfil"))
        salir()
    }
}
