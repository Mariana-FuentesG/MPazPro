package cl.duoc.mpazpro.ui.apoderado

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.remote.comoErrorRemoto
import cl.duoc.mpazpro.data.repository.InformeEstudiante
import cl.duoc.mpazpro.data.repository.InformeRepository
import cl.duoc.mpazpro.data.repository.ObservacionRepository
import cl.duoc.mpazpro.data.repository.SesionRepository
import cl.duoc.mpazpro.domain.model.Observacion
import cl.duoc.mpazpro.domain.model.PerfilUsuario
import cl.duoc.mpazpro.domain.model.Permiso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ApoderadoState(
    val cargando: Boolean = true,
    val informe: InformeEstudiante? = null,
    val observaciones: List<Observacion> = emptyList(),
    val cargandoObservaciones: Boolean = true,
    val errorObservaciones: String? = null,
    val error: String? = null,
)

/**
 * 4.º rol (EFT): el apoderado ve el avance de SU pupilo/a y las observaciones del docente.
 * Es solo lectura: no hay ninguna acción que modifique datos.
 */
class ApoderadoViewModel(
    sesion: SesionRepository,
    private val informes: InformeRepository,
    private val observaciones: ObservacionRepository,
) : ViewModel() {

    /** Polimorfismo: se pide el permiso; el objeto que vuelve es un PerfilUsuario.Apoderado. */
    val perfil: PerfilUsuario.Apoderado = sesion.exigirPermiso(Permiso.VER_AVANCE_PUPILO) as PerfilUsuario.Apoderado

    private val _ui = MutableStateFlow(ApoderadoState())
    val ui: StateFlow<ApoderadoState> = _ui.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            runCatching { informes.informeDe(perfil.pupiloId) }
                .onSuccess { inf -> _ui.update { it.copy(cargando = false, informe = inf) } }
                .onFailure { e -> _ui.update { it.copy(cargando = false, error = e.message ?: "No se pudo cargar el avance") } }
        }
        // Observaciones del docente: vienen del microservicio (puede estar sin conexión)
        viewModelScope.launch {
            _ui.update { it.copy(cargandoObservaciones = true) }
            runCatching { observaciones.listar(perfil.pupiloId) }
                .onSuccess { l -> _ui.update { it.copy(cargandoObservaciones = false, observaciones = l, errorObservaciones = null) } }
                .onFailure { e -> _ui.update { it.copy(cargandoObservaciones = false, errorObservaciones = e.comoErrorRemoto().mensaje) } }
        }
    }
}
