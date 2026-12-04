package cl.duoc.mpazpro.data.remote.dto

/**
 * Resumen de aprobación que calcula ms-resultados para un estudiante y un objetivo.
 * aprobado = al menos 2 resultados y promedio de puntaje >= 60 (regla simple del servidor).
 */
data class AprobacionDto(
    val estudianteId: Int,
    val oaId: Int,
    val intentos: Int,
    val promedio: Double,
    val aprobado: Boolean
)
