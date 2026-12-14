package cl.duoc.mpazpro.domain.model

/** Acciones que la app controla por rol. */
enum class Permiso(val descripcion: String) {
    GESTIONAR_CURRICULO("Crear, editar y aprobar unidades y objetivos de aprendizaje"),
    ASIGNAR_OA("Asignar objetivos de aprendizaje a su curso"),
    VER_INFORMES_CURSO("Ver el rendimiento y los informes de su curso"),
    REGISTRAR_OBSERVACIONES("Registrar observaciones pedagógicas"),
    APRENDER_Y_RENDIR("Aprender, practicar y rendir pruebas"),
    USAR_DICCIONARIO("Usar el diccionario ilustrado"),
    VER_AVANCE_PUPILO("Ver el avance y las observaciones de su pupilo/a"),
    EDITAR_PERFIL("Modificar su perfil y su PIN"),
}

/**
 * Jerarquía de perfiles (POO): una clase base abstracta y una subclase por rol.
 *
 *  - Herencia: todas las subclases heredan [permisos], [puede] y [saludo].
 *  - Polimorfismo: cada subclase sobrescribe [rol], [permisosPropios] y [descripcion];
 *    Estudiante y Apoderado sobrescriben además [saludo].
 *  - Encapsulamiento: [permisosPropios] es protected; desde afuera solo se consulta [puede].
 *
 * Quien la usa (pantalla de perfil, inicio del apoderado, repositorios) trabaja con
 * "PerfilUsuario" sin preguntar de qué tipo es: cada objeto responde según su rol.
 */
sealed class PerfilUsuario(val id: Long, val nombre: String, val avatar: String) {

    abstract val rol: Rol

    /** Lo que solo este rol puede hacer. */
    protected abstract val permisosPropios: Set<Permiso>

    /** Todos los roles pueden editar su perfil; el resto depende de la subclase. */
    val permisos: Set<Permiso> get() = permisosPropios + Permiso.EDITAR_PERFIL

    fun puede(permiso: Permiso): Boolean = permiso in permisos

    /** Texto de bienvenida. Por defecto formal; los niños tienen uno más cercano. */
    open fun saludo(): String = "Hola, $nombre"

    /** Qué hace este perfil dentro de la app (se muestra en "Mi perfil"). */
    abstract fun descripcion(): String

    class Utp(id: Long, nombre: String, avatar: String) : PerfilUsuario(id, nombre, avatar) {
        override val rol = Rol.UTP
        override val permisosPropios = setOf(Permiso.GESTIONAR_CURRICULO)
        override fun descripcion() = "Jefatura UTP: aprueba el currículo que usan docentes y estudiantes."
    }

    class Docente(id: Long, nombre: String, avatar: String, val curso: String) : PerfilUsuario(id, nombre, avatar) {
        override val rol = Rol.DOCENTE
        override val permisosPropios = setOf(
            Permiso.ASIGNAR_OA, Permiso.VER_INFORMES_CURSO, Permiso.REGISTRAR_OBSERVACIONES, Permiso.USAR_DICCIONARIO,
        )
        override fun descripcion() = "Docente de $curso: asigna objetivos y sigue el avance de su curso."
    }

    class Estudiante(id: Long, nombre: String, avatar: String, val curso: String) : PerfilUsuario(id, nombre, avatar) {
        override val rol = Rol.ESTUDIANTE
        override val permisosPropios = setOf(Permiso.APRENDER_Y_RENDIR, Permiso.USAR_DICCIONARIO)
        override fun saludo() = "¡Hola, $nombre! $avatar"
        override fun descripcion() = "Estudiante de $curso: aprende, practica y rinde sus pruebas."
    }

    class Apoderado(id: Long, nombre: String, avatar: String, val pupiloId: Long) : PerfilUsuario(id, nombre, avatar) {
        override val rol = Rol.APODERADO
        override val permisosPropios = setOf(Permiso.VER_AVANCE_PUPILO)
        override fun saludo() = "Bienvenido/a, $nombre"
        override fun descripcion() = "Apoderado/a: revisa el avance de su pupilo/a. Solo lectura."

        /** Regla propia del apoderado: solo puede ver a SU pupilo. */
        fun puedeVerA(estudianteId: Long) = estudianteId == pupiloId
    }
}
