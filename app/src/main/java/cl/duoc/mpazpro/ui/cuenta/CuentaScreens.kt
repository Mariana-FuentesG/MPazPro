package cl.duoc.mpazpro.ui.cuenta

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.mpazpro.domain.model.OpcionesCuenta
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.ui.components.BarraSuperior
import cl.duoc.mpazpro.ui.components.BotonGrande
import cl.duoc.mpazpro.ui.components.CampoValidado
import cl.duoc.mpazpro.ui.components.LogoMPaz
import cl.duoc.mpazpro.ui.mpazViewModel

// =================================== REGISTRO ===================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegistroScreen(alVolver: () -> Unit, alRegistrado: () -> Unit) {
    val vm = mpazViewModel { c, _ -> RegistroViewModel(c.cuentas) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val sacudida = rememberSacudida(ui.intentosFallidos)

    Scaffold(topBar = { BarraSuperior("Crear cuenta", alVolver) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(20.dp)
                .graphicsLayer { translationX = sacudida },
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LogoMPaz(tamano = 56.dp)
                Spacer(Modifier.width(12.dp))
                Text("¿Cómo usarás MPAZ PRO?", style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OpcionesCuenta.rolesRegistrables.forEach { rol ->
                    FilterChip(
                        selected = ui.rol == rol, onClick = { vm.rol(rol) },
                        label = { Text(rol.etiqueta) },
                        leadingIcon = { Text(OpcionesCuenta.avatarPorDefecto(rol)) },
                    )
                }
            }
            ErrorTexto(ui.error(CampoCuenta.ROL))
            Text(
                "Las cuentas de Jefatura UTP y de estudiantes las crea el colegio.",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            CampoValidado(
                ui.nombre, vm::nombre, "Nombre", Icons.Filled.Person, ui.error(CampoCuenta.NOMBRE),
                mostrarOk = ui.ok(CampoCuenta.NOMBRE, ui.nombre), contador = 40,
            )
            CampoValidado(
                ui.correo, vm::correo, "Correo", Icons.Filled.Email, ui.error(CampoCuenta.CORREO),
                mostrarOk = ui.ok(CampoCuenta.CORREO, ui.correo), teclado = KeyboardType.Email,
                ayuda = "Lo usarás para recuperar tu PIN",
            )

            // Campos que dependen del rol: aparecen con animación
            AnimatedVisibility(ui.rol == Rol.DOCENTE, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                CampoValidado(
                    ui.curso, vm::curso, "Curso que diriges", Icons.Filled.Groups, ui.error(CampoCuenta.CURSO),
                    mostrarOk = ui.ok(CampoCuenta.CURSO, ui.curso), ayuda = "Formato 2°A",
                )
            }
            AnimatedVisibility(ui.rol == Rol.APODERADO, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("¿Quién es tu pupilo/a?", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ui.estudiantes.forEach { e ->
                            FilterChip(
                                selected = ui.pupiloId == e.id, onClick = { vm.pupilo(e.id) },
                                label = { Text("${e.avatar} ${e.nombreFicticio} · ${e.curso.orEmpty()}") },
                            )
                        }
                    }
                    ErrorTexto(ui.error(CampoCuenta.PUPILO))
                }
            }

            SelectorAvatar(ui.avatar, vm::avatar)

            CampoValidado(
                ui.pin, vm::pin, "PIN de 4 números", Icons.Filled.Pin, ui.error(CampoCuenta.PIN),
                mostrarOk = ui.ok(CampoCuenta.PIN, ui.pin), teclado = KeyboardType.NumberPassword, oculto = true,
            )
            CampoValidado(
                ui.confirmacion, vm::confirmacion, "Repite el PIN", Icons.Filled.Lock, ui.error(CampoCuenta.CONFIRMACION),
                mostrarOk = ui.ok(CampoCuenta.CONFIRMACION, ui.confirmacion), teclado = KeyboardType.NumberPassword, oculto = true,
            )

            Text("Pregunta de seguridad (para recuperar tu PIN)", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OpcionesCuenta.preguntas.forEach { p ->
                    FilterChip(selected = ui.pregunta == p, onClick = { vm.pregunta(p) }, label = { Text(p) })
                }
            }
            ErrorTexto(ui.error(CampoCuenta.PREGUNTA))
            CampoValidado(
                ui.respuesta, vm::respuesta, "Respuesta", Icons.Filled.QuestionAnswer, ui.error(CampoCuenta.RESPUESTA),
                mostrarOk = ui.ok(CampoCuenta.RESPUESTA, ui.respuesta), ayuda = "No distingue mayúsculas",
            )

            AvisoError(ui.errorGeneral)
            BotonGrande("Crear cuenta", vm::registrar, icono = Icons.Filled.PersonAdd, cargando = ui.guardando)
            Spacer(Modifier.height(8.dp))
        }
    }

    ui.registrado?.let { u ->
        AlertDialog(
            onDismissRequest = alRegistrado,
            icon = { Text(u.avatar, style = MaterialTheme.typography.displaySmall) },
            title = { Text("¡Cuenta creada!") },
            text = { Text("Ya puedes entrar como ${u.rol.etiqueta}: elige tu perfil \"${u.nombreFicticio}\" y escribe tu PIN.") },
            confirmButton = { TextButton(onClick = alRegistrado) { Text("Ir a ingresar") } },
        )
    }
}

// ============================== RECUPERAR PIN ==============================

@Composable
fun RecuperarScreen(alVolver: () -> Unit) {
    val vm = mpazViewModel { c, _ -> RecuperarViewModel(c.cuentas) }
    val ui by vm.ui.collectAsStateWithLifecycle()

    Scaffold(topBar = { BarraSuperior("Recuperar PIN", alVolver) }) { pad ->
        // Cada paso entra deslizándose desde la derecha
        AnimatedContent(
            targetState = ui.paso,
            transitionSpec = { (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut()) },
            label = "pasoRecuperar",
            modifier = Modifier.padding(pad),
        ) { paso ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (paso) {
                    RecuperarState.Paso.CORREO -> {
                        LogoMPaz(tamano = 80.dp)
                        Text("Escribe el correo de tu cuenta. Te haremos tu pregunta de seguridad.", style = MaterialTheme.typography.bodyLarge)
                        CampoValidado(
                            ui.correo, vm::correo, "Correo", Icons.Filled.Email, ui.error(CampoCuenta.CORREO),
                            teclado = KeyboardType.Email,
                        )
                        Text(
                            "¿Eres estudiante? Pide a tu profesor/a que te ayude con tu PIN.",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        AvisoError(ui.errorGeneral)
                        BotonGrande("Continuar", vm::buscarPregunta, icono = Icons.Filled.Key, cargando = ui.cargando)
                    }
                    RecuperarState.Paso.PREGUNTA -> {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Text("Pregunta de seguridad", style = MaterialTheme.typography.labelMedium)
                                Text(ui.pregunta, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        CampoValidado(ui.respuesta, vm::respuesta, "Tu respuesta", Icons.Filled.QuestionAnswer, ui.error(CampoCuenta.RESPUESTA))
                        CampoValidado(
                            ui.pin, vm::pin, "Nuevo PIN (4 números)", Icons.Filled.Pin, ui.error(CampoCuenta.PIN),
                            teclado = KeyboardType.NumberPassword, oculto = true,
                        )
                        CampoValidado(
                            ui.confirmacion, vm::confirmacion, "Repite el nuevo PIN", Icons.Filled.Lock, ui.error(CampoCuenta.CONFIRMACION),
                            teclado = KeyboardType.NumberPassword, oculto = true,
                        )
                        AvisoError(ui.errorGeneral)
                        BotonGrande("Cambiar PIN", vm::recuperar, icono = Icons.Filled.LockReset, cargando = ui.cargando)
                        TextButton(onClick = vm::volverAlCorreo) { Text("Usar otro correo") }
                    }
                    RecuperarState.Paso.LISTO -> {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // El ícono "rebota" al aparecer
                            val escala = remember { Animatable(0f) }
                            LaunchedEffect(Unit) { escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                            Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.scale(escala.value * 2f))
                            Spacer(Modifier.height(12.dp))
                            Text("¡Listo! Tu PIN fue cambiado.", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                            Text("Ya puedes ingresar con tu nuevo PIN.", style = MaterialTheme.typography.bodyLarge)
                            BotonGrande("Volver al ingreso", alVolver)
                        }
                    }
                }
            }
        }
    }
}

// ================================== MI PERFIL ==================================

@Composable
fun PerfilScreen(alVolver: () -> Unit, alCuentaEliminada: () -> Unit) {
    val vm = mpazViewModel { c, _ -> PerfilViewModel(c.sesion, c.cuentas) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmarEliminar by remember { mutableStateOf(false) }

    LaunchedEffect(ui.mensaje) { ui.mensaje?.let { snackbar.showSnackbar(it); vm.mensajeMostrado() } }
    LaunchedEffect(ui.eliminada) { if (ui.eliminada) alCuentaEliminada() }

    Scaffold(topBar = { BarraSuperior("Mi perfil", alVolver) }, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Encabezado: cada subclase de PerfilUsuario responde con su propio saludo y descripción (polimorfismo)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    AnimatedContent(ui.avatar, label = "avatar") { a -> Text(a, style = MaterialTheme.typography.displaySmall) }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(ui.perfil.saludo(), style = MaterialTheme.typography.titleLarge)
                        Text(ui.perfil.descripcion(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Card {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Lo que puedes hacer como ${ui.perfil.rol.etiqueta}", style = MaterialTheme.typography.titleMedium)
                    ui.perfil.permisos.sortedBy { it.ordinal }.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(Modifier.width(8.dp))
                            Text(p.descripcion, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Text("Datos de la cuenta", style = MaterialTheme.typography.titleMedium)
            CampoValidado(ui.nombre, vm::nombre, "Nombre", Icons.Filled.Badge, ui.error(CampoCuenta.NOMBRE), contador = 40)
            SelectorAvatar(ui.avatar, vm::avatar)
            ErrorTexto(ui.error(CampoCuenta.AVATAR))
            if (ui.muestraCorreo) {
                CampoValidado(ui.correo, vm::correo, "Correo", Icons.Filled.Email, ui.error(CampoCuenta.CORREO), teclado = KeyboardType.Email)
            }

            HorizontalDivider()
            Text("Cambiar PIN (opcional)", style = MaterialTheme.typography.titleMedium)
            CampoValidado(
                ui.pinActual, vm::pinActual, "PIN actual", Icons.Filled.Lock, ui.error(CampoCuenta.PIN_ACTUAL),
                teclado = KeyboardType.NumberPassword, oculto = true,
            )
            CampoValidado(
                ui.pinNuevo, vm::pinNuevo, "PIN nuevo", Icons.Filled.Pin, ui.error(CampoCuenta.PIN_NUEVO),
                teclado = KeyboardType.NumberPassword, oculto = true,
            )
            AnimatedVisibility(ui.pinNuevo.isNotEmpty()) {
                CampoValidado(
                    ui.confirmacion, vm::confirmacion, "Repite el PIN nuevo", Icons.Filled.Lock, ui.error(CampoCuenta.CONFIRMACION),
                    teclado = KeyboardType.NumberPassword, oculto = true,
                )
            }

            AvisoError(ui.errorGeneral)
            BotonGrande("Guardar cambios", vm::guardar, icono = Icons.Filled.Save, cargando = ui.guardando)

            if (ui.puedeEliminar) {
                OutlinedButton(onClick = { confirmarEliminar = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.DeleteForever, null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(8.dp))
                    Text("Eliminar mi cuenta", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("¿Eliminar tu cuenta?") },
            text = { Text("Se borrará del servidor y de este dispositivo. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { confirmarEliminar = false; vm.eliminarCuenta() }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") } },
        )
    }
}

// ================================== COMPONENTES ==================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectorAvatar(actual: String, alElegir: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Elige tu avatar", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OpcionesCuenta.avatares.forEach { a ->
                val escala by animateFloatAsState(if (a == actual) 1.2f else 1f, label = "escalaAvatar")
                FilterChip(
                    selected = a == actual, onClick = { alElegir(a) },
                    label = { Text(a, style = MaterialTheme.typography.titleLarge, modifier = Modifier.scale(escala)) },
                )
            }
        }
    }
}

@Composable
private fun ErrorTexto(error: String?) {
    AnimatedVisibility(error != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AvisoError(error: String?) {
    AnimatedVisibility(error != null) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CloudOff, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                Spacer(Modifier.width(8.dp))
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
}

/** "Sacudida" del formulario cuando el envío falla (misma animación que el ingreso). */
@Composable
private fun rememberSacudida(intentosFallidos: Int): Float {
    val sacudida = remember { Animatable(0f) }
    LaunchedEffect(intentosFallidos) {
        if (intentosFallidos > 0) {
            sacudida.animateTo(0f, keyframes {
                durationMillis = 400
                -18f at 50; 18f at 120; -12f at 190; 12f at 260; -6f at 330; 0f at 400
            })
        }
    }
    return sacudida.value
}
