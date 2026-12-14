package cl.duoc.mpazpro.ui.diccionario

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.mpazpro.MPazApp
import cl.duoc.mpazpro.domain.model.ResultadoDiccionario
import cl.duoc.mpazpro.ui.components.BarraSuperior
import cl.duoc.mpazpro.ui.components.BotonEscuchar
import cl.duoc.mpazpro.ui.components.BotonGrande
import cl.duoc.mpazpro.ui.components.CampoValidado
import cl.duoc.mpazpro.ui.mpazViewModel
import coil.compose.AsyncImage

/**
 * Diccionario ilustrado (API externa vía Retrofit).
 * - Estudiante: elige entre palabras del vocabulario del curso.
 * - Docente: además puede escribir cualquier palabra.
 * La definición se puede escuchar con el lector de voz (recurso nativo).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiccionarioScreen(alVolver: () -> Unit) {
    val vm = mpazViewModel { c, _ -> DiccionarioViewModel(c.sesion, c.diccionario) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val lector = remember { (ctx.applicationContext as MPazApp).contenedor.lectorVoz }
    val estadoVoz by lector.estado.collectAsStateWithLifecycle()
    DisposableEffect(Unit) { onDispose { lector.detener() } }

    Scaffold(topBar = { BarraSuperior("Diccionario ilustrado", alVolver) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (ui.busquedaLibre) {
                CampoValidado(
                    ui.consulta, vm::consulta, "Buscar una palabra", Icons.Filled.Search, ui.errorConsulta,
                    ayuda = "Solo docentes: búsqueda libre",
                )
                BotonGrande("Buscar", vm::buscarConsulta, icono = Icons.Filled.Search, cargando = ui.cargando)
            }

            Text("Toca una palabra", style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ui.palabras.forEach { p ->
                    FilterChip(
                        selected = ui.seleccion == p.palabra,
                        onClick = { vm.elegir(p) },
                        label = { Text("${p.emoji} ${p.palabra}", style = MaterialTheme.typography.titleMedium) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            // Cada resultado entra con una animación suave
            AnimatedContent(
                targetState = Triple(ui.cargando, ui.resultado, ui.seleccion),
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.95f)) togetherWith fadeOut() },
                label = "resultadoDiccionario",
            ) { (cargando, resultado, seleccion) ->
                when {
                    cargando -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    resultado is ResultadoDiccionario.Encontrada -> {
                        val d = resultado.definicion
                        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (d.imagenUrl != null) {
                                    AsyncImage(
                                        model = d.imagenUrl,
                                        contentDescription = "Imagen de ${d.titulo}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(16.dp)),
                                    )
                                }
                                Text(d.titulo, style = MaterialTheme.typography.headlineSmall)
                                d.descripcion?.let { Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
                                Text(d.texto, style = MaterialTheme.typography.bodyLarge)
                                BotonEscuchar("${d.titulo}. ${d.texto}", estadoVoz, lector)
                                Text(
                                    "Fuente: Wikipedia en español (licencia CC BY-SA)",
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    resultado is ResultadoDiccionario.VariosSignificados ->
                        Mensaje("🤔", "«${resultado.titulo}» tiene varios significados. Prueba con otra palabra.")
                    resultado is ResultadoDiccionario.NoEncontrada ->
                        Mensaje("🔍", "No encontramos «${seleccion.orEmpty()}».")
                    resultado is ResultadoDiccionario.Error ->
                        Mensaje("📡", resultado.mensaje)
                    else -> Mensaje("📚", "Elige una palabra para ver qué significa.")
                }
            }
        }
    }
}

@Composable
private fun Mensaje(emoji: String, texto: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, style = MaterialTheme.typography.displaySmall, modifier = Modifier.size(56.dp), textAlign = TextAlign.Center)
            Text(texto, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
