package cl.duoc.mpazpro.viewmodel.student

/** "Intento N de M": N es el siguiente intento a rendir (los ya registrados + 1). */
fun textoIntentoActual(usados: Int, maximo: Int): String = "Intento ${usados + 1} de $maximo"

/** "Intentos usados: K de M": K nunca supera el máximo permitido por el docente. */
fun textoIntentosUsados(usados: Int, maximo: Int): String =
    "Intentos usados: ${usados.coerceIn(0, maximo)} de $maximo"

/** Intento que está por rendir el estudiante, sin promedios ni puntajes. */
data class IntentoActual(val usados: Int, val maximo: Int) {
    val texto: String get() = textoIntentoActual(usados, maximo)
}
