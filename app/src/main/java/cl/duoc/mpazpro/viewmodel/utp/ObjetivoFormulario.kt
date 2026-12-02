package cl.duoc.mpazpro.viewmodel.utp

import cl.duoc.mpazpro.data.remote.dto.ActividadRequest

/** Errores del formulario de objetivo; null significa que el campo es válido. */
data class ErroresObjetivo(val codigo: String?, val descripcion: String?) {
    val esValido: Boolean get() = codigo == null && descripcion == null
}

/** Código y descripción son obligatorios: así el servidor nunca rechaza el formulario. */
fun validarObjetivo(codigo: String, descripcion: String) = ErroresObjetivo(
    codigo = if (codigo.isBlank()) "El código es obligatorio" else null,
    descripcion = if (descripcion.isBlank()) "La descripción es obligatoria" else null
)

/** Una actividad necesita título, tipo, pregunta y respuesta correcta. */
fun actividadValida(actividad: ActividadRequest): Boolean =
    actividad.titulo.isNotBlank() &&
        actividad.tipoDesafio.isNotBlank() &&
        actividad.pregunta.isNotBlank() &&
        actividad.respuestaCorrecta.isNotBlank()

/** Descripción acortada para las listas. */
fun descripcionCorta(descripcion: String, maximo: Int = 60): String =
    if (descripcion.length <= maximo) descripcion else descripcion.take(maximo).trimEnd() + "…"

/**
 * Convierte el error del repositorio en un mensaje simple, sin códigos HTTP.
 * Si el servidor explicó el motivo (por ejemplo, que el objetivo tiene actividades), se conserva.
 */
fun mensajeAmigable(error: String): String {
    val sinCodigo = error.replace(Regex("\\s*\\(HTTP \\d+\\)"), "").trim()
    return when {
        "No se pudo conectar" in error -> "No se pudo conectar. Intenta de nuevo."
        sinCodigo.isBlank() -> "No se pudo completar la operación. Intenta de nuevo."
        sinCodigo.startsWith("Error de ms-contenidos") -> "No se pudo completar la operación. Intenta de nuevo."
        else -> sinCodigo
    }
}
