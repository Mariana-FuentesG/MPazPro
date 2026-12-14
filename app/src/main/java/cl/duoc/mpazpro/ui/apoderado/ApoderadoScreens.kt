package cl.duoc.mpazpro.ui.apoderado

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.mpazpro.domain.rules.comoMarcaDeTiempo
import cl.duoc.mpazpro.ui.components.BarraSuperior
import cl.duoc.mpazpro.ui.components.Cargando
import cl.duoc.mpazpro.ui.components.ChipNivel
import cl.duoc.mpazpro.ui.components.EstadoVacio
import cl.duoc.mpazpro.ui.components.ProgresoAnimado
import cl.duoc.mpazpro.ui.mpazViewModel

/** Inicio del 4.º rol (EFT): avance del pupilo/a, solo lectura. */
@Composable
fun ApoderadoHomeScreen(alPerfil: () -> Unit, alSalir: () -> Unit) {
    val vm = mpazViewModel { c, _ -> ApoderadoViewModel(c.sesion, c.informes, c.observaciones) }
    val ui by vm.ui.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            BarraSuperior("${vm.perfil.avatar} ${vm.perfil.nombre}", acciones = {
                IconButton(onClick = { vm.cargar() }) { Icon(Icons.Filled.Refresh, "Actualizar") }
                IconButton(onClick = alPerfil) { Icon(Icons.Filled.AccountCircle, "Mi perfil") }
                IconButton(onClick = alSalir) { Icon(Icons.AutoMirrored.Filled.Logout, "Cerrar sesión") }
            })
        },
    ) { pad ->
        val informe = ui.informe
        when {
            ui.cargando -> Cargando()
            informe == null -> EstadoVacio("🔒", ui.error ?: "No se pudo cargar el avance", Modifier.padding(pad))
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(pad),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(vm.perfil.saludo(), style = MaterialTheme.typography.titleLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Visibility, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Vista de solo lectura del avance de tu pupilo/a",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item {
                    val e = informe.estudiante
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${e.avatar} ${e.nombreFicticio} · ${e.curso.orEmpty()}", style = MaterialTheme.typography.titleLarge)
                            val global = informe.porcentajeGlobal
                            if (global == null) {
                                Text("Aún no rinde pruebas finales.", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                ProgresoAnimado(global / 100f, etiqueta = "Logro global: $global %")
                            }
                            if (informe.fortalezas.isNotEmpty()) Text("💪 Fortalezas: ${informe.fortalezas.joinToString()}")
                            if (informe.refuerzos.isNotEmpty()) Text("📌 Para reforzar en casa: ${informe.refuerzos.joinToString()}")
                        }
                    }
                }
                item { Text("Avance por objetivo", style = MaterialTheme.typography.titleMedium) }
                if (informe.resultados.isEmpty()) {
                    item { Text("Todavía no hay objetivos asignados.", style = MaterialTheme.typography.bodyMedium) }
                }
                items(informe.resultados, key = { it.oa.oaId }) { r ->
                    Card(Modifier.fillMaxWidth().animateContentSize()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${r.oa.asignaturaIcono} ${r.oa.codigo}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                ChipNivel(r.nivel)
                            }
                            Text(r.oa.descripcion, style = MaterialTheme.typography.bodyMedium)
                            r.porcentaje?.let { ProgresoAnimado(it / 100f, etiqueta = "Mejor prueba: $it % · ${r.intentosUsados} intento(s)") }
                            Text(
                                "Práctica: ${r.practicaCorrectas} de ${r.actividadesPractica} actividades correctas",
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item { Text("Observaciones del docente", style = MaterialTheme.typography.titleMedium) }
                item {
                    when {
                        ui.cargandoObservaciones -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        ui.errorObservaciones != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CloudOff, null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(8.dp))
                            Text(ui.errorObservaciones.orEmpty(), modifier = Modifier.weight(1f))
                            TextButton(onClick = { vm.cargar() }) { Text("Reintentar") }
                        }
                        ui.observaciones.isEmpty() -> Text("El docente aún no registra observaciones.")
                    }
                }
                items(ui.observaciones, key = { it.id }) { o ->
                    // animateItem: cada observación entra y se reordena con animación
                    Card(
                        Modifier.fillMaxWidth().animateItem(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Text("${o.codigoOa} · ${o.modificadaEn.comoMarcaDeTiempo()}", style = MaterialTheme.typography.labelMedium)
                            Text(o.texto, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}
