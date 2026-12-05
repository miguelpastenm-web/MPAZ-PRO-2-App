package cl.duoc.mpazpro.viewmodel.student

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.database.AppDatabase
import cl.duoc.mpazpro.data.model.Asignaturas
import cl.duoc.mpazpro.data.repository.AppRepository
import cl.duoc.mpazpro.data.local.preferences.ConfiguracionEvaluacion
import cl.duoc.mpazpro.data.local.preferences.PerfilEstudianteManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * Modelo de datos de UI inmutable que representa los parámetros de evaluación fijados por el docente.
 * Desacopla la vista visual (StudentHomeScreen) de la capa data/local.
 */
data class EvaluacionConfigUi(
    val asignatura: String,
    val docente: String,
    val codigoDocente: String,
    val maxIntentos: Int,
    val fechaLimite: String,
    val permitirPistas: Boolean
)

/**
 * Estado de la interfaz de la pantalla principal del estudiante.
 */
data class StudentHomeUiState(
    val nombreCompleto: String = "Estudiante",
    val tienePerfil: Boolean = false,
    val curso: String = PerfilEstudianteManager.CURSO,
    val avatarBitmap: Bitmap? = null,
    val configuraciones: Map<String, EvaluacionConfigUi?> = emptyMap(),
    // Intentos ya registrados por asignatura (clave: id de la asignatura).
    val intentosUsados: Map<Int, Int> = emptyMap()
) {
    /** Saludo neutro hasta que el estudiante personalice su perfil. */
    val saludo: String
        get() = if (tienePerfil) "¡Hola, $nombreCompleto!" else "¡Hola, estudiante!"
}

/**
 * ViewModel que provee los datos necesarios para StudentHomeScreen.
 *
 * Desacopla la pantalla de PerfilEstudianteManager y ConfiguracionEvaluacion,
 * centralizando la lectura de SharedPreferences en la capa ViewModel.
 */
class StudentHomeViewModel(
    application: Application,
    private val repository: AppRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        AppRepository(AppDatabase.getDatabase(application.applicationContext))
    )

    private val context = application.applicationContext

    private val _uiState = MutableStateFlow(StudentHomeUiState())
    val uiState: StateFlow<StudentHomeUiState> = _uiState.asStateFlow()

    init {
        recargar()
    }

    /** Vuelve a leer el perfil y los parámetros, por ejemplo al regresar de la pantalla de perfil. */
    fun recargar() {
        cargarDatos()
        cargarIntentos()
    }

    /** Intentos ya registrados del estudiante en cada asignatura. */
    private fun cargarIntentos() {
        viewModelScope.launch {
            val usados = runCatching {
                Asignaturas.todas.associate {
                    it.id to repository.contarIntentos(StudentActivityViewModel.ESTUDIANTE_FICTICIO_ID, it.id)
                }
            }.getOrNull() ?: return@launch
            _uiState.update { it.copy(intentosUsados = usados) }
        }
    }

    /**
     * Carga el perfil del estudiante y las configuraciones de evaluación
     * de las 4 asignaturas desde SharedPreferences y almacenamiento interno.
     */
    private fun cargarDatos() {
        val tienePerfil = PerfilEstudianteManager.hayPerfilGuardado(context)
        val nombreCompleto = PerfilEstudianteManager.obtenerNombreCompleto(context)
        val curso = PerfilEstudianteManager.obtenerCurso(context)
        val avatar = runCatching {
            val file = File(context.filesDir, "avatar_perfil.png")
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }.getOrNull()

        val asignaturas = listOf(
            "Lenguaje y Comunicación",
            "Matemática",
            "Ciencias Naturales",
            "Historia y Geografía"
        )

        val configs = asignaturas.associateWith { materia ->
            ConfiguracionEvaluacion.obtenerParametros(context, materia)?.let { config ->
                EvaluacionConfigUi(
                    asignatura = config.asignatura,
                    docente = config.docente,
                    codigoDocente = config.codigoDocente,
                    maxIntentos = config.maxIntentos,
                    fechaLimite = config.fechaLimite,
                    permitirPistas = config.permitirPistas
                )
            }
        }

        _uiState.value = StudentHomeUiState(
            intentosUsados = _uiState.value.intentosUsados,
            nombreCompleto = nombreCompleto,
            tienePerfil = tienePerfil,
            curso = curso,
            avatarBitmap = avatar,
            configuraciones = configs
        )
    }

    /**
     * Obtiene la configuración de evaluación para una asignatura específica.
     */
    fun obtenerConfiguracion(asignatura: String): EvaluacionConfigUi? {
        return _uiState.value.configuraciones[asignatura]
    }
}
