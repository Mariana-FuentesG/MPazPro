package cl.duoc.mpazpro.ui.docente

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.entity.AsignacionDetalle
import cl.duoc.mpazpro.data.local.entity.OaDetalle
import cl.duoc.mpazpro.data.local.entity.UsuarioEntity
import cl.duoc.mpazpro.data.remote.comoErrorRemoto
import cl.duoc.mpazpro.data.repository.AsignacionRepository
import cl.duoc.mpazpro.data.repository.AuthRepository
import cl.duoc.mpazpro.data.repository.CurriculoRepository
import cl.duoc.mpazpro.data.repository.EvaluacionRepository
import cl.duoc.mpazpro.data.repository.GeneradorInforme
import cl.duoc.mpazpro.data.repository.InformeEstudiante
import cl.duoc.mpazpro.data.repository.InformeRepository
import cl.duoc.mpazpro.data.repository.ObservacionRepository
import cl.duoc.mpazpro.data.repository.ResumenOaCurso
import cl.duoc.mpazpro.data.repository.SesionRepository
import cl.duoc.mpazpro.domain.model.Observacion
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.domain.puertos.Avisador
import cl.duoc.mpazpro.domain.validation.ValidadorAsignacion
import cl.duoc.mpazpro.domain.validation.ValidadorObservacion
import cl.duoc.mpazpro.domain.validation.error
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

// ------------------------------ Panel del docente ------------------------------

@OptIn(ExperimentalCoroutinesApi::class)
class DocenteViewModel(
    private val sesion: SesionRepository,
    asignacionesRepo: AsignacionRepository,
    auth: AuthRepository,
    evaluacion: EvaluacionRepository,
    informes: InformeRepository,
) : ViewModel() {
    // Bloqueo de seguridad: si no es docente, el ViewModel no se puede construir.
    val docente: UsuarioEntity = sesion.exigirRol(Rol.DOCENTE)
    private val curso = docente.curso.orEmpty()

    val asignaciones: StateFlow<List<AsignacionDetalle>?> = asignacionesRepo.deDocente(docente.id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val estudiantes: StateFlow<List<UsuarioEntity>> = auth.estudiantesDeCurso(curso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Rendimiento agrupado por OA; se recalcula si cambian asignaciones o intentos. */
    val resumen: StateFlow<List<ResumenOaCurso>?> =
        combine(asignacionesRepo.deDocente(docente.id), auth.estudiantesDeCurso(curso)) { _, est -> est }
            .flatMapLatest { est ->
                if (est.isEmpty()) flowOf(est) else
                    // Cualquier intento nuevo de un estudiante del curso dispara el recálculo
                    combine(est.map { evaluacion.intentosObservados(it.id) }) { est }
            }
            .mapLatest { est -> informes.resumenCurso(curso, est) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun cerrarSesion() = sesion.cerrar()
}

// --------------------------- Formulario de asignación ---------------------------

data class AsignacionFormState(
    val oas: List<OaDetalle> = emptyList(),
    val oaId: Long? = null,
    val curso: String = "",
    val desde: LocalDate? = LocalDate.now(),
    val hasta: LocalDate? = LocalDate.now().plusDays(14),
    val maxIntentos: String = "2",
    val errorOa: String? = null,
    val errorCurso: String? = null,
    val errorFechas: String? = null,
    val errorIntentos: String? = null,
    val errorGeneral: String? = null,
    val guardando: Boolean = false,
    val guardado: Boolean = false,
    val avisoEnviado: Boolean? = null,
)

class AsignacionFormViewModel(
    sesion: SesionRepository,
    curriculo: CurriculoRepository,
    private val asignaciones: AsignacionRepository,
    private val avisador: Avisador,
) : ViewModel() {
    private val docente = sesion.exigirRol(Rol.DOCENTE)
    private val _ui = MutableStateFlow(AsignacionFormState(curso = docente.curso.orEmpty()))
    val ui: StateFlow<AsignacionFormState> = _ui.asStateFlow()
    private var validarEnVivo = false

    init {
        viewModelScope.launch {
            curriculo.oaVisiblesDocente.collect { l -> _ui.update { it.copy(oas = l) } }
        }
    }

    fun oa(id: Long) = actualizar { it.copy(oaId = id) }
    fun curso(v: String) = actualizar { it.copy(curso = v.uppercase().take(3)) }
    fun desde(d: LocalDate) = actualizar { it.copy(desde = d) }
    fun hasta(d: LocalDate) = actualizar { it.copy(hasta = d) }
    fun maxIntentos(v: String) = actualizar { it.copy(maxIntentos = v.filter(Char::isDigit).take(1)) }
    fun sumarIntento(delta: Int) {
        val n = (_ui.value.maxIntentos.toIntOrNull() ?: 0) + delta
        maxIntentos(n.coerceIn(ValidadorAsignacion.MIN_INTENTOS, ValidadorAsignacion.MAX_INTENTOS).toString())
    }

    private fun actualizar(cambio: (AsignacionFormState) -> AsignacionFormState) =
        _ui.update { s -> cambio(s).let { if (validarEnVivo) validar(it) else it } }

    private fun validar(s: AsignacionFormState) = s.copy(
        errorOa = ValidadorAsignacion.oa(s.oaId).error,
        errorCurso = ValidadorAsignacion.curso(s.curso).error,
        errorFechas = ValidadorAsignacion.rangoFechas(s.desde, s.hasta, LocalDate.now()).error,
        errorIntentos = ValidadorAsignacion.maxIntentos(s.maxIntentos).error,
    )

    fun guardar() {
        validarEnVivo = true
        val s = validar(_ui.value)
        _ui.value = s
        if (listOf(s.errorOa, s.errorCurso, s.errorFechas, s.errorIntentos).any { it != null }) return

        viewModelScope.launch {
            _ui.update { it.copy(guardando = true, errorGeneral = null) }
            // Regla de negocio que requiere la BD: no duplicar un OA vigente en el mismo curso.
            val duplicado = ValidadorAsignacion.noDuplicada(asignaciones.vigentesMismoOa(s.curso, s.oaId!!)).error
            if (duplicado != null) {
                _ui.update { it.copy(guardando = false, errorOa = duplicado) }
                return@launch
            }
            runCatching { asignaciones.crear(s.oaId, s.curso, s.desde!!, s.hasta!!, s.maxIntentos.toInt()) }
                .onSuccess { id ->
                    val oa = s.oas.firstOrNull { it.oaId == s.oaId }
                    val avisado = avisador.avisar(
                        id.toInt(), "Actividad asignada a ${s.curso}",
                        "${oa?.asignaturaIcono.orEmpty()} ${oa?.asignaturaNombre.orEmpty()}: ${oa?.codigo.orEmpty()}. Disponible hasta ${s.hasta}.",
                    )
                    _ui.update { it.copy(guardando = false, guardado = true, avisoEnviado = avisado) }
                }
                .onFailure { e -> _ui.update { it.copy(guardando = false, errorGeneral = e.message) } }
        }
    }
}

// ---------------------------------- Informe ----------------------------------

data class InformeState(
    val cargando: Boolean = true,
    val informe: InformeEstudiante? = null,
    // Observaciones: CRUD contra el microservicio
    val observaciones: List<Observacion> = emptyList(),
    val cargandoObservaciones: Boolean = false,
    val errorObservaciones: String? = null,
    val editandoId: Long? = null,
    val codigoOa: String? = null,
    val texto: String = "",
    val confirmado: Boolean = false,
    val errorTexto: String? = null,
    val errorConfirmado: String? = null,
    val guardandoObservacion: Boolean = false,
    val mensaje: String? = null,
    val pdf: File? = null,
    val accionPdf: AccionPdf? = null,
    val error: String? = null,
) {
    enum class AccionPdf { COMPARTIR, GUARDAR }
    val editando: Boolean get() = editandoId != null
}

class InformeViewModel(
    private val informes: InformeRepository,
    private val observaciones: ObservacionRepository,
    private val generador: GeneradorInforme,
    estado: SavedStateHandle,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val estudianteId: Long = checkNotNull(estado["estudianteId"])
    private val _ui = MutableStateFlow(InformeState())
    val ui: StateFlow<InformeState> = _ui.asStateFlow()

    init {
        cargar()
        cargarObservaciones()
    }

    private fun cargar() = viewModelScope.launch {
        runCatching { informes.informeDe(estudianteId) }
            .onSuccess { inf ->
                _ui.update { it.copy(cargando = false, informe = inf, codigoOa = it.codigoOa ?: inf.resultados.firstOrNull()?.oa?.codigo) }
            }
            .onFailure { e -> _ui.update { it.copy(cargando = false, error = e.message) } }
    }

    /** GET /api/observaciones?estudianteId= */
    fun cargarObservaciones() = viewModelScope.launch {
        _ui.update { it.copy(cargandoObservaciones = true) }
        runCatching { observaciones.listar(estudianteId) }
            .onSuccess { l -> _ui.update { it.copy(cargandoObservaciones = false, observaciones = l, errorObservaciones = null) } }
            .onFailure { e -> _ui.update { it.copy(cargandoObservaciones = false, errorObservaciones = e.comoErrorRemoto().mensaje) } }
    }

    fun texto(v: String) = _ui.update {
        it.copy(texto = v.take(ValidadorObservacion.MAX), errorTexto = if (it.errorTexto != null) ValidadorObservacion.texto(v).error else null)
    }
    fun confirmado(v: Boolean) = _ui.update { it.copy(confirmado = v, errorConfirmado = null) }
    fun codigoOa(codigo: String) = _ui.update { it.copy(codigoOa = codigo) }

    /** Carga una observación en el formulario para editarla. */
    fun editar(o: Observacion) = _ui.update {
        it.copy(editandoId = o.id, texto = o.texto, codigoOa = o.codigoOa, confirmado = false, errorTexto = null, errorConfirmado = null)
    }

    fun cancelarEdicion() = _ui.update { it.copy(editandoId = null, texto = "", confirmado = false, errorTexto = null) }

    /** POST (nueva) o PUT (edición) /api/observaciones */
    fun guardarObservacion() {
        val s = _ui.value
        val eT = ValidadorObservacion.texto(s.texto).error
        val eC = ValidadorObservacion.validacionConfirmada(s.confirmado).error
        _ui.update { it.copy(errorTexto = eT, errorConfirmado = eC) }
        val codigo = s.codigoOa
        if (eT != null || eC != null || codigo == null) return
        viewModelScope.launch {
            _ui.update { it.copy(guardandoObservacion = true) }
            runCatching {
                if (s.editandoId == null) observaciones.crear(estudianteId, codigo, s.texto)
                else observaciones.actualizar(s.editandoId, estudianteId, codigo, s.texto)
            }.onSuccess {
                _ui.update {
                    it.copy(
                        guardandoObservacion = false, texto = "", confirmado = false, editandoId = null,
                        mensaje = if (s.editandoId == null) "Observación registrada e informe validado" else "Observación actualizada",
                    )
                }
                cargarObservaciones()
            }.onFailure { e ->
                _ui.update { it.copy(guardandoObservacion = false, mensaje = e.comoErrorRemoto().mensaje) }
            }
        }
    }

    /** DELETE /api/observaciones/{id} */
    fun eliminarObservacion(id: Long) = viewModelScope.launch {
        runCatching { observaciones.eliminar(id) }
            .onSuccess {
                _ui.update { s -> s.copy(observaciones = s.observaciones.filterNot { it.id == id }, mensaje = "Observación eliminada") }
                if (_ui.value.editandoId == id) cancelarEdicion()
            }
            .onFailure { e -> _ui.update { it.copy(mensaje = e.comoErrorRemoto().mensaje) } }
    }

    fun exportar(accion: InformeState.AccionPdf) = viewModelScope.launch {
        val s = _ui.value
        val inf = s.informe ?: return@launch
        val archivo = withContext(io) { generador.generarPdf(inf, s.observaciones) }
        _ui.update { it.copy(pdf = archivo, accionPdf = accion) }
    }

    fun accionPdfConsumida() = _ui.update { it.copy(accionPdf = null) }
    fun mensaje(m: String?) = _ui.update { it.copy(mensaje = m) }
}
