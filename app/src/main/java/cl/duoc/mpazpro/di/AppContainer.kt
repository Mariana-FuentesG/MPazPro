package cl.duoc.mpazpro.di

import android.content.Context
import cl.duoc.mpazpro.BuildConfig
import cl.duoc.mpazpro.data.local.MPazDatabase
import cl.duoc.mpazpro.data.remote.ApiModule
import cl.duoc.mpazpro.data.repository.AsignacionRepository
import cl.duoc.mpazpro.data.repository.AuthRepository
import cl.duoc.mpazpro.data.repository.CuentaRepository
import cl.duoc.mpazpro.data.repository.CurriculoRepository
import cl.duoc.mpazpro.data.repository.DiccionarioRepository
import cl.duoc.mpazpro.data.repository.EvaluacionRepository
import cl.duoc.mpazpro.data.repository.InformeRepository
import cl.duoc.mpazpro.data.repository.ObservacionRepository
import cl.duoc.mpazpro.data.repository.SesionRepository
import cl.duoc.mpazpro.data.seed.SemillaFicticia
import cl.duoc.mpazpro.platform.ExportadorInforme
import cl.duoc.mpazpro.platform.LectorVoz
import cl.duoc.mpazpro.platform.Notificador
import cl.duoc.mpazpro.platform.RetroalimentacionSensorial
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Inyección de dependencias manual (sin Hilt, para mantener el MVP simple).
 * Una única instancia vive en MPazApp y los ViewModels reciben de aquí lo que necesitan.
 */
class AppContainer(context: Context) {
    private val app = context.applicationContext
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val db: MPazDatabase = MPazDatabase.crear(app)
    val sesion = SesionRepository()

    // Red: un cliente HTTP compartido y un Retrofit por servidor
    /** Cliente HTTP compartido (Retrofit y Coil): lleva el User-Agent que exige Wikimedia. */
    val http = ApiModule.clienteHttp(registrarTrafico = BuildConfig.DEBUG)
    private val mpazApi = ApiModule.mpazApi(BuildConfig.MPAZ_API_URL, http)
    private val diccionarioApi = ApiModule.diccionarioApi(BuildConfig.DICCIONARIO_URL, http)
    private val usuariosApi = ApiModule.usuariosApi(BuildConfig.USUARIOS_API_URL, http) // EFT: ms-usuarios

    val auth = AuthRepository(db, sesion, usuariosApi)
    val cuentas = CuentaRepository(db, sesion, usuariosApi)
    val curriculo = CurriculoRepository(db, sesion, mpazApi)
    val asignaciones = AsignacionRepository(db, sesion)
    val evaluacion = EvaluacionRepository(db, sesion)
    val informes = InformeRepository(db, sesion)
    val observaciones = ObservacionRepository(mpazApi, sesion)
    val diccionario = DiccionarioRepository(diccionarioApi)

    // Recursos nativos
    val lectorVoz by lazy { LectorVoz(app) }
    val sensorial by lazy { RetroalimentacionSensorial(app) }
    val notificador by lazy { Notificador(app) }
    val exportador by lazy { ExportadorInforme(app) }

    init {
        alcance.launch {
            SemillaFicticia.poblarSiVacia(db)
            // Primer intento de traer el currículo del microservicio. Si está apagado,
            // la app sigue funcionando con los datos locales.
            runCatching { curriculo.sincronizar() }
            // EFT: cuentas creadas en otros dispositivos (ms-usuarios). Sin conexión, se omite.
            runCatching { cuentas.sincronizar() }
        }
    }
}
