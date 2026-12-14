package cl.duoc.mpazpro.ui.cuenta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.entity.UsuarioEntity
import cl.duoc.mpazpro.data.remote.comoErrorRemoto
import cl.duoc.mpazpro.data.repository.CuentaRepository
import cl.duoc.mpazpro.data.repository.SesionRepository
import cl.duoc.mpazpro.data.repository.aPerfil
import cl.duoc.mpazpro.domain.model.DatosPerfil
import cl.duoc.mpazpro.domain.model.DatosRegistro
import cl.duoc.mpazpro.domain.model.OpcionesCuenta
import cl.duoc.mpazpro.domain.model.PerfilUsuario
import cl.duoc.mpazpro.domain.model.Rol
import cl.duoc.mpazpro.domain.validation.ValidadorAsignacion
import cl.duoc.mpazpro.domain.validation.ValidadorCuenta
import cl.duoc.mpazpro.domain.validation.ValidadorLogin
import cl.duoc.mpazpro.domain.validation.error
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Campos de los formularios de cuenta. Los nombres del servidor se traducen a estos. */
enum class CampoCuenta(val claveServidor: String) {
    NOMBRE("nombre"), CORREO("correo"), ROL("rol"), CURSO("curso"), PUPILO("pupiloId"), AVATAR("avatar"),
    PIN("pin"), CONFIRMACION("confirmacion"), PREGUNTA("preguntaSeguridad"), RESPUESTA("respuestaSeguridad"),
    PIN_ACTUAL("pinActual"), PIN_NUEVO("pinNuevo");

    companion object {
        /** Errores por campo que devuelve el microservicio (400) → campos del formulario. */
        fun desdeServidor(errores: Map<String, String>): Map<CampoCuenta, String> =
            errores.mapNotNull { (clave, msj) -> CampoCuenta.entries.firstOrNull { it.claveServidor == clave }?.let { it to msj } }.toMap()
    }
}

// =================================== REGISTRO ===================================

data class RegistroState(
    val nombre: String = "",
    val correo: String = "",
    val rol: Rol? = null,
    val curso: String = "",
    val pupiloId: Long? = null,
    val avatar: String = "",
    val pin: String = "",
    val confirmacion: String = "",
    val pregunta: String = OpcionesCuenta.preguntas.first(),
    val respuesta: String = "",
    val estudiantes: List<UsuarioEntity> = emptyList(),
    val errores: Map<CampoCuenta, String> = emptyMap(),
    val errorGeneral: String? = null,
    val guardando: Boolean = false,
    val intentosFallidos: Int = 0,
    val registrado: UsuarioEntity? = null,
) {
    fun error(c: CampoCuenta) = errores[c]

    /** Para el ícono verde de "correcto" junto al campo (la regla sigue estando en el validador). */
    fun ok(c: CampoCuenta, valor: String) = valor.isNotBlank() && c !in RegistroViewModel.validar(this)
}

/** Registro de usuarios (EFT). La validación vive en domain/ (ValidadorCuenta), no en la pantalla. */
class RegistroViewModel(private val cuentas: CuentaRepository) : ViewModel() {

    private val _ui = MutableStateFlow(RegistroState())
    val ui: StateFlow<RegistroState> = _ui.asStateFlow()
    private var intentoEnviar = false

    init {
        viewModelScope.launch {
            cuentas.estudiantes().collect { lista -> _ui.update { it.copy(estudiantes = lista) } }
        }
    }

    fun nombre(v: String) = cambiar { it.copy(nombre = v.take(40)) }
    fun correo(v: String) = cambiar { it.copy(correo = v.trim().take(80)) }
    fun rol(r: Rol) = cambiar {
        it.copy(rol = r, avatar = if (it.avatar.isBlank()) OpcionesCuenta.avatarPorDefecto(r) else it.avatar)
    }
    fun curso(v: String) = cambiar { it.copy(curso = v.uppercase().replace("º", "°").take(3)) }
    fun pupilo(id: Long) = cambiar { it.copy(pupiloId = id) }
    fun avatar(a: String) = cambiar { it.copy(avatar = a) }
    fun pin(v: String) = cambiar { it.copy(pin = v.filter(Char::isDigit).take(4)) }
    fun confirmacion(v: String) = cambiar { it.copy(confirmacion = v.filter(Char::isDigit).take(4)) }
    fun pregunta(v: String) = cambiar { it.copy(pregunta = v) }
    fun respuesta(v: String) = cambiar { it.copy(respuesta = v.take(40)) }

    /** Tras el primer intento de enviar, los errores se recalculan en vivo mientras escribe. */
    private fun cambiar(f: (RegistroState) -> RegistroState) = _ui.update {
        val nuevo = f(it)
        nuevo.copy(errores = if (intentoEnviar) validar(nuevo) else emptyMap(), errorGeneral = null)
    }

    fun registrar() {
        intentoEnviar = true
        val s = _ui.value
        val errores = validar(s)
        _ui.update { it.copy(errores = errores) }
        if (errores.isNotEmpty()) {
            _ui.update { it.copy(intentosFallidos = it.intentosFallidos + 1) }
            return
        }
        val datos = DatosRegistro(
            nombre = s.nombre, rol = s.rol!!, correo = s.correo, pin = s.pin, curso = s.curso, pupiloId = s.pupiloId,
            avatar = s.avatar.ifBlank { OpcionesCuenta.avatarPorDefecto(s.rol) }, pregunta = s.pregunta, respuesta = s.respuesta,
        )
        viewModelScope.launch {
            _ui.update { it.copy(guardando = true, errorGeneral = null) }
            runCatching { cuentas.registrar(datos) }
                .onSuccess { u -> _ui.update { it.copy(guardando = false, registrado = u) } }
                .onFailure { e ->
                    val er = e.comoErrorRemoto()
                    _ui.update {
                        it.copy(
                            guardando = false, errorGeneral = er.mensaje, intentosFallidos = it.intentosFallidos + 1,
                            errores = CampoCuenta.desdeServidor(er.errores) +
                                (if (er.codigo == 409) mapOf(CampoCuenta.CORREO to er.mensaje) else emptyMap()),
                        )
                    }
                }
        }
    }

    companion object {
        fun validar(s: RegistroState): Map<CampoCuenta, String> = buildMap {
            ValidadorCuenta.nombre(s.nombre).error?.let { put(CampoCuenta.NOMBRE, it) }
            ValidadorCuenta.correo(s.correo).error?.let { put(CampoCuenta.CORREO, it) }
            ValidadorCuenta.rol(s.rol).error?.let { put(CampoCuenta.ROL, it) }
            if (s.rol == Rol.DOCENTE) ValidadorAsignacion.curso(s.curso).error?.let { put(CampoCuenta.CURSO, it) }
            if (s.rol == Rol.APODERADO) ValidadorCuenta.pupilo(s.pupiloId).error?.let { put(CampoCuenta.PUPILO, it) }
            ValidadorLogin.pin(s.pin).error?.let { put(CampoCuenta.PIN, it) }
            ValidadorCuenta.confirmacionPin(s.pin, s.confirmacion).error?.let { put(CampoCuenta.CONFIRMACION, it) }
            ValidadorCuenta.pregunta(s.pregunta).error?.let { put(CampoCuenta.PREGUNTA, it) }
            ValidadorCuenta.respuesta(s.respuesta).error?.let { put(CampoCuenta.RESPUESTA, it) }
        }
    }
}

// ============================== RECUPERAR PIN ==============================

data class RecuperarState(
    val paso: Paso = Paso.CORREO,
    val correo: String = "",
    val pregunta: String = "",
    val respuesta: String = "",
    val pin: String = "",
    val confirmacion: String = "",
    val errores: Map<CampoCuenta, String> = emptyMap(),
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
) {
    enum class Paso { CORREO, PREGUNTA, LISTO }
    fun error(c: CampoCuenta) = errores[c]
}

/** Recuperación de contraseña (PIN) en 2 pasos: correo → pregunta de seguridad + nuevo PIN. */
class RecuperarViewModel(private val cuentas: CuentaRepository) : ViewModel() {

    private val _ui = MutableStateFlow(RecuperarState())
    val ui: StateFlow<RecuperarState> = _ui.asStateFlow()

    fun correo(v: String) = _ui.update { it.copy(correo = v.trim().take(80), errores = it.errores - CampoCuenta.CORREO, errorGeneral = null) }
    fun respuesta(v: String) = _ui.update { it.copy(respuesta = v.take(40), errores = it.errores - CampoCuenta.RESPUESTA) }
    fun pin(v: String) = _ui.update { it.copy(pin = v.filter(Char::isDigit).take(4), errores = it.errores - CampoCuenta.PIN) }
    fun confirmacion(v: String) =
        _ui.update { it.copy(confirmacion = v.filter(Char::isDigit).take(4), errores = it.errores - CampoCuenta.CONFIRMACION) }

    /** Paso 1: POST /api/auth/recuperar/pregunta */
    fun buscarPregunta() {
        val e = ValidadorCuenta.correo(_ui.value.correo).error
        if (e != null) { _ui.update { it.copy(errores = mapOf(CampoCuenta.CORREO to e)) }; return }
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, errorGeneral = null) }
            runCatching { cuentas.preguntaSeguridad(_ui.value.correo) }
                .onSuccess { p -> _ui.update { it.copy(cargando = false, pregunta = p, paso = RecuperarState.Paso.PREGUNTA) } }
                .onFailure { ex ->
                    val er = ex.comoErrorRemoto()
                    _ui.update {
                        if (er.sinConexion) it.copy(cargando = false, errorGeneral = er.mensaje)
                        else it.copy(cargando = false, errores = mapOf(CampoCuenta.CORREO to er.mensaje))
                    }
                }
        }
    }

    /** Paso 2: POST /api/auth/recuperar */
    fun recuperar() {
        val s = _ui.value
        val errores = buildMap {
            ValidadorCuenta.respuesta(s.respuesta).error?.let { put(CampoCuenta.RESPUESTA, it) }
            ValidadorLogin.pin(s.pin).error?.let { put(CampoCuenta.PIN, it) }
            ValidadorCuenta.confirmacionPin(s.pin, s.confirmacion).error?.let { put(CampoCuenta.CONFIRMACION, it) }
        }
        _ui.update { it.copy(errores = errores) }
        if (errores.isNotEmpty()) return
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, errorGeneral = null) }
            runCatching { cuentas.recuperar(s.correo, s.respuesta, s.pin) }
                .onSuccess { _ui.update { it.copy(cargando = false, paso = RecuperarState.Paso.LISTO) } }
                .onFailure { ex ->
                    val er = ex.comoErrorRemoto()
                    _ui.update {
                        if (er.codigo == 401) it.copy(cargando = false, errores = mapOf(CampoCuenta.RESPUESTA to er.mensaje))
                        else it.copy(cargando = false, errorGeneral = er.mensaje)
                    }
                }
        }
    }

    fun volverAlCorreo() = _ui.update { it.copy(paso = RecuperarState.Paso.CORREO, respuesta = "", pin = "", confirmacion = "", errores = emptyMap()) }
}

// ================================== MI PERFIL ==================================

data class PerfilState(
    val perfil: PerfilUsuario,
    val nombre: String,
    val avatar: String,
    val correo: String,
    val pinActual: String = "",
    val pinNuevo: String = "",
    val confirmacion: String = "",
    val errores: Map<CampoCuenta, String> = emptyMap(),
    val errorGeneral: String? = null,
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val eliminada: Boolean = false,
    val puedeEliminar: Boolean = false,
) {
    /** Los estudiantes (niños) no tienen correo. */
    val muestraCorreo: Boolean get() = perfil.rol != Rol.ESTUDIANTE
    fun error(c: CampoCuenta) = errores[c]
}

/** Modificación de perfil (EFT): nombre, avatar, correo y cambio de PIN; también eliminar la cuenta. */
class PerfilViewModel(private val sesion: SesionRepository, private val cuentas: CuentaRepository) : ViewModel() {

    private val _ui = MutableStateFlow(inicial(checkNotNull(sesion.usuario.value) { "Sesión no iniciada" }))
    val ui: StateFlow<PerfilState> = _ui.asStateFlow()

    fun nombre(v: String) = _ui.update { it.copy(nombre = v.take(40), errores = it.errores - CampoCuenta.NOMBRE) }
    fun avatar(a: String) = _ui.update { it.copy(avatar = a) }
    fun correo(v: String) = _ui.update { it.copy(correo = v.trim().take(80), errores = it.errores - CampoCuenta.CORREO) }
    fun pinActual(v: String) = _ui.update { it.copy(pinActual = v.filter(Char::isDigit).take(4), errores = it.errores - CampoCuenta.PIN_ACTUAL) }
    fun pinNuevo(v: String) = _ui.update { it.copy(pinNuevo = v.filter(Char::isDigit).take(4), errores = it.errores - CampoCuenta.PIN_NUEVO) }
    fun confirmacion(v: String) =
        _ui.update { it.copy(confirmacion = v.filter(Char::isDigit).take(4), errores = it.errores - CampoCuenta.CONFIRMACION) }
    fun mensajeMostrado() = _ui.update { it.copy(mensaje = null) }

    /** PUT /api/usuarios/{id} */
    fun guardar() {
        val s = _ui.value
        val errores = validar(s)
        _ui.update { it.copy(errores = errores) }
        if (errores.isNotEmpty()) return
        val datos = DatosPerfil(
            nombre = s.nombre, avatar = s.avatar, correo = if (s.muestraCorreo) s.correo else null,
            pinActual = s.pinActual, pinNuevo = s.pinNuevo,
        )
        viewModelScope.launch {
            _ui.update { it.copy(guardando = true, errorGeneral = null) }
            runCatching { cuentas.actualizarPerfil(datos) }
                .onSuccess { u ->
                    _ui.update { inicial(u).copy(mensaje = if (s.pinNuevo.isNotBlank()) "Perfil y PIN actualizados" else "Perfil actualizado") }
                }
                .onFailure { ex ->
                    val er = ex.comoErrorRemoto()
                    _ui.update {
                        when (er.codigo) {
                            401 -> it.copy(guardando = false, errores = mapOf(CampoCuenta.PIN_ACTUAL to er.mensaje))
                            409 -> it.copy(guardando = false, errores = mapOf(CampoCuenta.CORREO to er.mensaje))
                            else -> it.copy(guardando = false, errores = CampoCuenta.desdeServidor(er.errores), errorGeneral = er.mensaje)
                        }
                    }
                }
        }
    }

    /** DELETE /api/usuarios/{id} */
    fun eliminarCuenta() = viewModelScope.launch {
        _ui.update { it.copy(guardando = true, errorGeneral = null) }
        runCatching { cuentas.eliminarCuenta() }
            .onSuccess { _ui.update { it.copy(guardando = false, eliminada = true) } }
            .onFailure { ex -> _ui.update { it.copy(guardando = false, errorGeneral = ex.comoErrorRemoto().mensaje) } }
    }

    companion object {
        /** Solo las cuentas creadas con el registro (id ≥ 1000) se pueden eliminar desde la app. */
        const val PRIMER_ID_REGISTRADO = 1000L

        fun inicial(u: UsuarioEntity) = PerfilState(
            perfil = u.aPerfil(), nombre = u.nombreFicticio, avatar = u.avatar, correo = u.correo.orEmpty(),
            puedeEliminar = u.id >= PRIMER_ID_REGISTRADO && u.rol in OpcionesCuenta.rolesRegistrables,
        )

        fun validar(s: PerfilState): Map<CampoCuenta, String> = buildMap {
            ValidadorCuenta.nombre(s.nombre).error?.let { put(CampoCuenta.NOMBRE, it) }
            ValidadorCuenta.avatar(s.avatar).error?.let { put(CampoCuenta.AVATAR, it) }
            if (s.muestraCorreo && s.correo.isNotBlank()) ValidadorCuenta.correo(s.correo).error?.let { put(CampoCuenta.CORREO, it) }
            if (s.pinNuevo.isNotBlank()) {
                ValidadorCuenta.pinActual(s.pinActual, s.pinNuevo).error?.let { put(CampoCuenta.PIN_ACTUAL, it) }
                ValidadorLogin.pin(s.pinNuevo).error?.let { put(CampoCuenta.PIN_NUEVO, it) }
                ValidadorCuenta.confirmacionPin(s.pinNuevo, s.confirmacion).error?.let { put(CampoCuenta.CONFIRMACION, it) }
            }
        }
    }
}
