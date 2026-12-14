package cl.duoc.mpazpro.ui.diccionario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.repository.DiccionarioRepository
import cl.duoc.mpazpro.data.repository.SesionRepository
import cl.duoc.mpazpro.domain.model.PalabraVocabulario
import cl.duoc.mpazpro.domain.model.ResultadoDiccionario
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.domain.model.Vocabulario
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiccionarioState(
    val palabras: List<PalabraVocabulario> = Vocabulario.palabras,
    /** Solo el docente puede escribir búsquedas libres (seguridad para niños de 7 años). */
    val busquedaLibre: Boolean = false,
    val consulta: String = "",
    val errorConsulta: String? = null,
    val seleccion: String? = null,
    val cargando: Boolean = false,
    val resultado: ResultadoDiccionario? = null,
)

class DiccionarioViewModel(
    sesion: SesionRepository,
    private val repositorio: DiccionarioRepository,
) : ViewModel() {

    private val rol = sesion.exigirRol(Rol.ESTUDIANTE, Rol.DOCENTE).rol
    private val _ui = MutableStateFlow(DiccionarioState(busquedaLibre = rol == Rol.DOCENTE))
    val ui: StateFlow<DiccionarioState> = _ui.asStateFlow()
    private var busqueda: Job? = null

    /** Estudiante y docente: toca una palabra del vocabulario. */
    fun elegir(palabra: PalabraVocabulario) = buscar(palabra.titulo, etiqueta = palabra.palabra)

    fun consulta(v: String) = _ui.update { it.copy(consulta = v.take(40), errorConsulta = null) }

    /** Solo docente: busca lo escrito en el campo. */
    fun buscarConsulta() {
        val s = _ui.value
        if (!s.busquedaLibre) return
        val texto = s.consulta.trim()
        val error = when {
            texto.length < 2 -> "Escribe al menos 2 letras"
            !texto.all { it.isLetter() || it == ' ' || it == '-' } -> "Usa solo letras"
            else -> null
        }
        _ui.update { it.copy(errorConsulta = error) }
        if (error == null) buscar(texto, etiqueta = texto)
    }

    private fun buscar(titulo: String, etiqueta: String) {
        busqueda?.cancel() // si toca otra palabra rápido, se descarta la búsqueda anterior
        busqueda = viewModelScope.launch {
            _ui.update { it.copy(seleccion = etiqueta, cargando = true, resultado = null) }
            val r = repositorio.buscar(titulo)
            _ui.update { it.copy(cargando = false, resultado = r) }
        }
    }

    fun limpiar() = _ui.update { it.copy(seleccion = null, resultado = null, cargando = false) }
}
