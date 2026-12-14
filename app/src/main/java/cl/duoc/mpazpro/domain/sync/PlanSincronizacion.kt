package cl.duoc.mpazpro.domain.sync

import cl.duoc.mpazpro.domain.model.UnidadRemota

/**
 * Fila mínima de una unidad local para decidir cómo sincronizar.
 * Room la llena con una consulta (las columnas se llaman igual que los campos).
 */
data class RefUnidadLocal(
    val unidadId: Long,
    val remotoId: Long?,
    val oaId: Long?,
    val codigo: String?,
)

/** Lo que hay que hacer en Room para que quede igual al servidor. */
sealed interface AccionSync {
    data class Actualizar(val unidadId: Long, val oaId: Long?, val remota: UnidadRemota) : AccionSync
    data class Insertar(val remota: UnidadRemota) : AccionSync
    data class Eliminar(val unidadId: Long) : AccionSync
}

/**
 * Compara el servidor con la base local (sin tocar ninguna de las dos):
 *  - Una unidad remota se empareja con la local por id remoto o, si la local
 *    todavía no lo tiene (semilla de la app), por código de OA.
 *  - Lo emparejado se actualiza; lo remoto sin pareja se inserta.
 *  - Una local que YA estaba sincronizada y desapareció del servidor se elimina.
 *  - Una local nunca sincronizada y sin pareja se conserva (modo sin conexión).
 * Es una función pura: se prueba con JUnit sin base de datos ni red.
 */
object PlanSincronizacion {

    fun planificar(remotas: List<UnidadRemota>, locales: List<RefUnidadLocal>): List<AccionSync> {
        val porRemotoId = locales.filter { it.remotoId != null }.associateBy { it.remotoId }
        val porCodigo = locales.filter { it.codigo != null }.associateBy { it.codigo!!.normalizado() }
        val usadas = mutableSetOf<Long>()
        val acciones = mutableListOf<AccionSync>()

        for (r in remotas) {
            val local = porRemotoId[r.id]
                ?: porCodigo[r.codigoOa.normalizado()]?.takeIf { it.unidadId !in usadas }
            if (local != null && usadas.add(local.unidadId)) {
                acciones += AccionSync.Actualizar(local.unidadId, local.oaId, r)
            } else {
                acciones += AccionSync.Insertar(r)
            }
        }

        locales
            .filter { it.remotoId != null && it.unidadId !in usadas }
            .map { it.unidadId }
            .distinct()
            .forEach { acciones += AccionSync.Eliminar(it) }

        return acciones
    }

    private fun String.normalizado() = trim().uppercase()
}
