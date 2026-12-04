package cl.duoc.mpazpro.viewmodel.teacher

/**
 * Estado inmutable de la interfaz del formulario docente
 * Centraliza los valores y mensajes de error desacoplados de la vista.
 */
data class TeacherFormUiState(
    val nombreDocente: String = "",
    val codigoDocente: String = "",
    val maxIntentos: String = "",
    val fechaLimite: String = "",
    val asignatura: String = "Matemática",
    val permitirPistas: Boolean = true,
    val confirmarParametros: Boolean = false,
    val nombreDocenteError: String? = null,
    val codigoDocenteError: String? = null,
    val maxIntentosError: String? = null,
    val fechaLimiteError: String? = null,
    val confirmarParametrosError: String? = null,
    val isSuccess: Boolean = false,
    val successMessage: String? = null,
    val avisoSinObjetivos: String? = null
)
