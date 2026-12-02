package cl.duoc.mpazpro.viewmodel.teacher

import cl.duoc.mpazpro.data.remote.dto.AprobacionDto

/** Estado de un objetivo para el docente, según los resultados registrados y la aprobación del servidor. */
enum class EstadoRendimiento(val etiqueta: String) {
    SIN_DATOS("Rendimiento no disponible"),
    EN_PROCESO("En proceso (aún sin resultados suficientes)"),
    LOGRADO("Logrado"),
    REFUERZO("Refuerzo")
}

/**
 * Menos de 2 resultados todavía no alcanzan para evaluar: queda en proceso.
 * Con 2 o más resultados, el servidor decide si está logrado o necesita refuerzo.
 */
fun estadoRendimiento(aprobacion: AprobacionDto?): EstadoRendimiento = when {
    aprobacion == null -> EstadoRendimiento.SIN_DATOS
    aprobacion.intentos < 2 -> EstadoRendimiento.EN_PROCESO
    aprobacion.aprobado -> EstadoRendimiento.LOGRADO
    else -> EstadoRendimiento.REFUERZO
}
