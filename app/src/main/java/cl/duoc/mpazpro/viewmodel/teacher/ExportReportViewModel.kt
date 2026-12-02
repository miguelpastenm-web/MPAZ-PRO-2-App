package cl.duoc.mpazpro.viewmodel.teacher

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.database.AppDatabase
import cl.duoc.mpazpro.data.local.database.entities.ResultadoPruebaEntity
import cl.duoc.mpazpro.data.local.preferences.PerfilEstudianteManager
import cl.duoc.mpazpro.data.repository.AppRepository
import cl.duoc.mpazpro.data.repository.ContenidosRemoteRepository
import cl.duoc.mpazpro.data.repository.ResultadosRemoteRepository
import cl.duoc.mpazpro.data.local.storage.ReportStorageManager
import cl.duoc.mpazpro.viewmodel.student.StudentActivityViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado de la interfaz de exportación de reportes.
 */
data class ExportReportUiState(
    val nombreEstudiante: String = "Estudiante",
    val cursoEstudiante: String = PerfilEstudianteManager.CURSO,
    val nombreArchivo: String = "reporte_academico_2basico.json",
    val mensajeResultado: String? = null,
    val esError: Boolean = false,
    val rutaFisicaReciente: String? = null,
    val observacionDocente: String = ""
)

/** Estados de la carga del informe general desde los microservicios. */
sealed interface InformeUiState {
    data object Cargando : InformeUiState
    data class Exito(val informe: InformeGeneral) : InformeUiState
    data class Error(val mensaje: String) : InformeUiState
}

/**
 * ViewModel que gestiona la generación y exportación del reporte académico.
 *
 * Desacopla la pantalla de ExportReportScreen de AppDatabase, PerfilEstudianteManager
 * y ReportStorageManager, centralizando todas las operaciones de datos en esta capa.
 */
class ExportReportViewModel(
    application: Application,
    private val contenidos: ContenidosRemoteRepository,
    private val resultadosRemotos: ResultadosRemoteRepository
) : AndroidViewModel(application) {

    constructor(application: Application) :
        this(application, ContenidosRemoteRepository(), ResultadosRemoteRepository())

    private val context = application.applicationContext
    private val repository: AppRepository

    private val _uiState = MutableStateFlow(ExportReportUiState())
    val uiState: StateFlow<ExportReportUiState> = _uiState.asStateFlow()

    private val _informe = MutableStateFlow<InformeUiState>(InformeUiState.Cargando)
    val informe: StateFlow<InformeUiState> = _informe.asStateFlow()

    /**
     * Flow reactivo de los resultados de evaluaciones almacenados en Room.
     */
    val resultados: StateFlow<List<ResultadoPruebaEntity>>

    init {
        val database = AppDatabase.getDatabase(context)
        repository = AppRepository(database)

        resultados = repository.obtenerResultados()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        cargarInforme()

        // Cargar datos del perfil
        val nombre = PerfilEstudianteManager.obtenerNombreCompleto(context)
        val curso = PerfilEstudianteManager.obtenerCurso(context)
        _uiState.update {
            it.copy(
                nombreEstudiante = nombre,
                cursoEstudiante = curso
            )
        }
    }

    /**
     * Arma el informe general con los resultados del estudiante y el catálogo de objetivos.
     * Cubre todas las asignaturas: no depende de la que el docente eligió al entrar.
     */
    fun cargarInforme() {
        viewModelScope.launch {
            _informe.value = InformeUiState.Cargando
            val resultados = resultadosRemotos.listar(estudianteId = StudentActivityViewModel.ESTUDIANTE_FICTICIO_ID)
            val objetivos = contenidos.listarObjetivos()
            _informe.value = when {
                resultados.isFailure -> InformeUiState.Error(resultados.exceptionOrNull()?.message ?: "Error desconocido")
                objetivos.isFailure -> InformeUiState.Error(objetivos.exceptionOrNull()?.message ?: "Error desconocido")
                else -> InformeUiState.Exito(construirInforme(resultados.getOrThrow(), objetivos.getOrThrow()))
            }
        }
    }

    fun onObservacionChange(texto: String) {
        _uiState.update { it.copy(observacionDocente = texto) }
    }

    fun onNombreArchivoChange(nombre: String) {
        _uiState.update { it.copy(nombreArchivo = nombre) }
    }

    /**
     * Genera el JSON del informe general con la observación del docente.
     * Devuelve null si el informe todavía no se pudo cargar.
     */
    fun generarReporte(): String? {
        val estado = _informe.value as? InformeUiState.Exito ?: return null
        val ui = _uiState.value
        return estado.informe.aJson(ui.nombreEstudiante, ui.cursoEstudiante, ui.observacionDocente.trim())
    }

    private fun avisarInformeNoDisponible() {
        _uiState.update {
            it.copy(
                mensajeResultado = "El informe aún no está disponible. Revisa la conexión con los servicios e inténtalo de nuevo.",
                esError = true
            )
        }
    }

    /**
     * Guarda el reporte en almacenamiento interno privado (context.filesDir).
     */
    fun guardarEnAlmacenamientoInterno() {
        val contenido = generarReporte() ?: return avisarInformeNoDisponible()
        val resultado = ReportStorageManager.guardarEnAlmacenamientoInterno(
            context = context,
            nombreArchivo = _uiState.value.nombreArchivo,
            contenido = contenido
        )
        if (resultado.isSuccess) {
            val archivo = resultado.getOrThrow()
            _uiState.update {
                it.copy(
                    mensajeResultado = "Reporte académico guardado con éxito en memoria interna privada.",
                    esError = false,
                    rutaFisicaReciente = archivo.absolutePath
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    mensajeResultado = "Error al escribir en almacenamiento interno: ${resultado.exceptionOrNull()?.message}",
                    esError = true
                )
            }
        }
    }

    /**
     * Exporta el reporte a la ubicación seleccionada por el usuario mediante SAF.
     */
    fun exportarConSAF(uri: Uri) {
        val contenido = generarReporte() ?: return avisarInformeNoDisponible()
        val resultado = ReportStorageManager.exportarConSAF(context, uri, contenido)
        if (resultado.isSuccess && resultado.getOrDefault(false)) {
            _uiState.update {
                it.copy(
                    mensajeResultado = "Reporte académico descargado y exportado exitosamente mediante SAF.",
                    esError = false,
                    rutaFisicaReciente = uri.toString()
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    mensajeResultado = "Error al exportar archivo mediante SAF.",
                    esError = true
                )
            }
        }
    }

    /**
     * Vacía todos los resultados de evaluaciones de la base de datos.
     */
    fun vaciarEvaluaciones() {
        viewModelScope.launch {
            repository.borrarTodosLosResultados()
            _uiState.update {
                it.copy(
                    mensajeResultado = "Base de datos de evaluaciones vaciada correctamente.",
                    esError = false
                )
            }
        }
    }
}
