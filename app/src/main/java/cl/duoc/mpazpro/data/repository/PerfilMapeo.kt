package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.local.entity.UsuarioEntity
import cl.duoc.mpazpro.domain.model.PerfilUsuario
import cl.duoc.mpazpro.domain.model.Rol

/**
 * Fábrica: convierte la fila de Room en la subclase de [PerfilUsuario] que corresponde a su rol.
 * Es el único "when" por rol; de aquí en adelante se usa polimorfismo.
 */
fun UsuarioEntity.aPerfil(): PerfilUsuario = when (rol) {
    Rol.UTP -> PerfilUsuario.Utp(id, nombreFicticio, avatar)
    Rol.DOCENTE -> PerfilUsuario.Docente(id, nombreFicticio, avatar, curso.orEmpty())
    Rol.ESTUDIANTE -> PerfilUsuario.Estudiante(id, nombreFicticio, avatar, curso.orEmpty())
    Rol.APODERADO -> PerfilUsuario.Apoderado(id, nombreFicticio, avatar, pupiloId ?: -1L)
}
