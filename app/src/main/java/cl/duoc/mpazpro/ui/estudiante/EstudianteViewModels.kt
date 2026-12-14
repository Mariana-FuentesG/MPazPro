package cl.duoc.mpazpro.ui.estudiante

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.entity.AsignacionDetalle
import cl.duoc.mpazpro.data.local.entity.AsignacionEntity
import cl.duoc.mpazpro.data.local.entity.ContenidoEntity
import cl.duoc.mpazpro.data.local.entity.OaDetalle
import cl.duoc.mpazpro.data.local.entity.PreguntaEntity
import cl.duoc.mpazpro.data.local.entity.UsuarioEntity
import cl.duoc.mpazpro.data.repository.AsignacionRepository
import cl.duoc.mpazpro.data.repository.CurriculoRepository
import cl.duoc.mpazpro.data.repository.EvaluacionRepository
import cl.duoc.mpazpro.data.repository.SesionRepository
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.domain.puertos.Retroalimentacion
import cl.duoc.mpazpro.domain.rules.Calificador
import cl.duoc.mpazpro.domain.rules.Habilitacion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ----------------------------- Inicio del estudiante -----------------------------

data class TarjetaOa(val detalle: AsignacionDetalle, val avance: Float)

class EstudianteHomeViewModel(
    private val sesion: SesionRepository,
    asignaciones: AsignacionRepository,
    evaluacion: EvaluacionRepository,
    private val curriculo: CurriculoRepository,
) : ViewModel() {
    val estudiante: UsuarioEntity = sesion.exigirRol(Rol.ESTUDIANTE)

    /** Solo las asignaciones vigentes de SU curso: no ve nada que el docente no haya asignado. */
    val tarjetas: StateFlow<List<TarjetaOa>?> = combine(
        asignaciones.vigentesDeCurso(estudiante.curso.orEmpty()),
        evaluacion.progreso(estudiante.id),
        evaluacion.contenidosVistos(estudiante.id),
    ) { vigentes, progreso, vistos ->
        vigentes.map { a ->
            val oaId = a.asignacion.oaId
            val total = curriculo.contenidos(oaId).size + curriculo.practica(oaId).size
            val hechos = vistos.count { it.oaId == oaId } + progreso.count { it.oaId == oaId }
            TarjetaOa(a, Calificador.avance(hechos, total))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun cerrarSesion() = sesion.cerrar()
}

// ------------------------- Aprender: explicaciones del OA -------------------------

data class AprenderState(
    val cargando: Boolean = true,
    val oa: OaDetalle? = null,
    val contenidos: List<ContenidoEntity> = emptyList(),
    val indice: Int = 0,
) {
    val actual get() = contenidos.getOrNull(indice)
    val esUltimo get() = indice >= contenidos.lastIndex
}

class AprenderViewModel(
    sesion: SesionRepository,
    private val asignaciones: AsignacionRepository,
    private val curriculo: CurriculoRepository,
    private val evaluacion: EvaluacionRepository,
    estado: SavedStateHandle,
) : ViewModel() {
    private val asignacionId: Long = checkNotNull(estado["asignacionId"])
    private val _ui = MutableStateFlow(AprenderState())
    val ui: StateFlow<AprenderState> = _ui.asStateFlow()

    init {
        sesion.exigirRol(Rol.ESTUDIANTE)
        viewModelScope.launch {
            val a = asignaciones.porId(asignacionId) ?: return@launch
            val contenidos = curriculo.contenidos(a.oaId)
            _ui.value = AprenderState(cargando = false, oa = curriculo.oa(a.oaId), contenidos = contenidos)
            contenidos.firstOrNull()?.let { evaluacion.marcarContenidoVisto(it) }
        }
    }

    fun ir(delta: Int) {
        val s = _ui.value
        val nuevo = (s.indice + delta).coerceIn(0, (s.contenidos.size - 1).coerceAtLeast(0))
        _ui.update { it.copy(indice = nuevo) }
        // Guardado en tiempo real del avance
        s.contenidos.getOrNull(nuevo)?.let { viewModelScope.launch { evaluacion.marcarContenidoVisto(it) } }
    }
}

// ------------------------- Práctica: actividades y desafíos -------------------------

enum class Feedback { NINGUNO, CORRECTO, INCORRECTO }

data class PracticaState(
    val cargando: Boolean = true,
    val preguntas: List<PreguntaEntity> = emptyList(),
    val indice: Int = 0,
    val seleccion: Int? = null,
    val feedback: Feedback = Feedback.NINGUNO,
    val correctasPrimerIntento: Int = 0,
    val terminado: Boolean = false,
) {
    val actual get() = preguntas.getOrNull(indice)
    val fraccion get() = if (preguntas.isEmpty()) 0f else (indice + if (feedback == Feedback.CORRECTO) 1 else 0).toFloat() / preguntas.size
}

class PracticaViewModel(
    sesion: SesionRepository,
    private val asignaciones: AsignacionRepository,
    private val curriculo: CurriculoRepository,
    private val evaluacion: EvaluacionRepository,
    private val retro: Retroalimentacion,
    estado: SavedStateHandle,
) : ViewModel() {
    private val asignacionId: Long = checkNotNull(estado["asignacionId"])
    private val _ui = MutableStateFlow(PracticaState())
    val ui: StateFlow<PracticaState> = _ui.asStateFlow()
    private var falloEnEsta = false

    init {
        sesion.exigirRol(Rol.ESTUDIANTE)
        viewModelScope.launch {
            val a = asignaciones.porId(asignacionId) ?: return@launch
            _ui.value = PracticaState(cargando = false, preguntas = curriculo.practica(a.oaId))
        }
    }

    fun elegir(indice: Int) {
        val s = _ui.value
        val p = s.actual ?: return
        if (s.feedback == Feedback.CORRECTO) return
        val ok = indice == p.indiceCorrecto
        if (ok) {
            retro.acierto()
        } else {
            retro.error()
        }
        _ui.update {
            it.copy(
                seleccion = indice,
                feedback = if (ok) Feedback.CORRECTO else Feedback.INCORRECTO,
                correctasPrimerIntento = it.correctasPrimerIntento + if (ok && !falloEnEsta) 1 else 0,
            )
        }
        // El primer resultado de cada actividad se guarda al instante (guardado en tiempo real)
        if (ok || !falloEnEsta) viewModelScope.launch { evaluacion.guardarRespuestaPractica(p, ok && !falloEnEsta) }
        if (!ok) falloEnEsta = true
    }

    fun reintentar() = _ui.update { it.copy(seleccion = null, feedback = Feedback.NINGUNO) }

    fun siguiente() {
        falloEnEsta = false
        val s = _ui.value
        if (s.indice >= s.preguntas.lastIndex) {
            retro.logro()
            _ui.update { it.copy(terminado = true) }
        } else {
            _ui.update { it.copy(indice = it.indice + 1, seleccion = null, feedback = Feedback.NINGUNO) }
        }
    }
}

// ------------------------------- Prueba final -------------------------------

data class PruebaState(
    val cargando: Boolean = true,
    val asignacion: AsignacionEntity? = null,
    val textoReferencia: String = "",
    val habilitacion: Habilitacion? = null,
    val preguntas: List<PreguntaEntity> = emptyList(),
    val respuestas: Map<Long, Int> = emptyMap(),   // preguntaId -> alternativa
    val indice: Int = 0,
    val revisando: Boolean = false,
    val enviando: Boolean = false,
    val intentoId: Long? = null,
    val error: String? = null,
) {
    val actual get() = preguntas.getOrNull(indice)
    val completa get() = preguntas.isNotEmpty() && preguntas.all { it.id in respuestas }
}

class PruebaViewModel(
    sesion: SesionRepository,
    private val asignaciones: AsignacionRepository,
    private val curriculo: CurriculoRepository,
    private val evaluacion: EvaluacionRepository,
    private val retro: Retroalimentacion,
    estado: SavedStateHandle,
) : ViewModel() {
    private val asignacionId: Long = checkNotNull(estado["asignacionId"])
    private val _ui = MutableStateFlow(PruebaState())
    val ui: StateFlow<PruebaState> = _ui.asStateFlow()

    init {
        sesion.exigirRol(Rol.ESTUDIANTE)
        viewModelScope.launch {
            val a = asignaciones.porId(asignacionId) ?: return@launch
            val oa = curriculo.oa(a.oaId)
            val texto = oa?.let { curriculo.unidad(it.unidadId)?.textoReferencia }.orEmpty()
            _ui.value = PruebaState(
                cargando = false, asignacion = a, textoReferencia = texto,
                habilitacion = evaluacion.verificarHabilitacion(a), preguntas = curriculo.pruebaFinal(a.oaId),
            )
        }
    }

    fun responder(preguntaId: Long, alternativa: Int) =
        _ui.update { it.copy(respuestas = it.respuestas + (preguntaId to alternativa)) }

    fun ir(delta: Int) = _ui.update { it.copy(indice = (it.indice + delta).coerceIn(0, it.preguntas.lastIndex)) }
    fun irA(i: Int) = _ui.update { it.copy(indice = i, revisando = false) }
    fun revisar(v: Boolean) = _ui.update { it.copy(revisando = v) }

    fun enviar() {
        val s = _ui.value
        val a = s.asignacion ?: return
        if (!s.completa || s.enviando) return  // evita doble envío
        viewModelScope.launch {
            _ui.update { it.copy(enviando = true) }
            runCatching {
                evaluacion.rendirPrueba(a, s.preguntas.associateWith { s.respuestas.getValue(it.id) })
            }.onSuccess { id ->
                retro.logro()
                _ui.update { it.copy(enviando = false, intentoId = id) }
            }.onFailure { e ->
                _ui.update { it.copy(enviando = false, error = e.message) }
            }
        }
    }
}

// ------------------------- Revisión del intento (estudiante) -------------------------

data class FilaRevision(val pregunta: PreguntaEntity, val elegida: Int, val correcta: Boolean)

data class RevisionState(
    val cargando: Boolean = true,
    val puntaje: Int = 0,
    val maximo: Int = 0,
    val numero: Int = 0,
    val filas: List<FilaRevision> = emptyList(),
)

class RevisionViewModel(
    sesion: SesionRepository,
    private val evaluacion: EvaluacionRepository,
    private val curriculo: CurriculoRepository,
    estado: SavedStateHandle,
) : ViewModel() {
    private val intentoId: Long = checkNotNull(estado["intentoId"])
    private val _ui = MutableStateFlow(RevisionState())
    val ui: StateFlow<RevisionState> = _ui.asStateFlow()

    init {
        val est = sesion.exigirRol(Rol.ESTUDIANTE)
        viewModelScope.launch {
            val intento = evaluacion.intento(intentoId) ?: return@launch
            // Solo puede revisar sus propios intentos
            check(intento.estudianteId == est.id) { "Intento ajeno" }
            val respuestas = evaluacion.respuestasDe(intentoId)
            val preguntas = curriculo.preguntas(respuestas.map { it.preguntaId }).associateBy { it.id }
            _ui.value = RevisionState(
                cargando = false, puntaje = intento.puntaje, maximo = intento.puntajeMaximo, numero = intento.numero,
                filas = respuestas.mapNotNull { r -> preguntas[r.preguntaId]?.let { FilaRevision(it, r.indiceSeleccionado, r.correcta) } }
                    .sortedBy { it.pregunta.orden },
            )
        }
    }
}
