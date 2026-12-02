package cl.duoc.mpazpro.data.local.preferences

import android.content.Context

/**
 * Gestor de persistencia del perfil del estudiante mediante SharedPreferences.
 * Permite registrar y recuperar nombre, apellido y curso para personalizar la experiencia
 * escolar (saludo en pantalla de inicio, ficha de credencial y autoría de reportes).
 */
object PerfilEstudianteManager {

    private const val PREFS_PERFIL = "perfil_estudiante_prefs"
    private const val KEY_NOMBRE = "estudiante_nombre"
    private const val KEY_APELLIDO = "estudiante_apellido"

    /** El curso es fijo para todo el MVP: no se edita ni se guarda. */
    const val CURSO = "2.° Básico"

    fun guardarPerfil(
        context: Context,
        nombre: String,
        apellido: String
    ) {
        context.applicationContext
            .getSharedPreferences(PREFS_PERFIL, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NOMBRE, nombre.trim())
            .putString(KEY_APELLIDO, apellido.trim())
            .apply()
    }

    fun obtenerNombre(context: Context): String {
        return context.applicationContext
            .getSharedPreferences(PREFS_PERFIL, Context.MODE_PRIVATE)
            .getString(KEY_NOMBRE, "") ?: ""
    }

    fun obtenerApellido(context: Context): String {
        return context.applicationContext
            .getSharedPreferences(PREFS_PERFIL, Context.MODE_PRIVATE)
            .getString(KEY_APELLIDO, "") ?: ""
    }

    fun obtenerCurso(@Suppress("UNUSED_PARAMETER") context: Context): String = CURSO

    /** Hay perfil cuando el estudiante guardó al menos su nombre o su apellido. */
    fun hayPerfilGuardado(context: Context): Boolean =
        "${obtenerNombre(context)}${obtenerApellido(context)}".isNotBlank()

    fun obtenerNombreCompleto(context: Context): String {
        val nom = obtenerNombre(context).trim()
        val ape = obtenerApellido(context).trim()
        val completo = "$nom $ape".trim()
        return if (completo.isNotEmpty()) completo else "Estudiante"
    }
}
