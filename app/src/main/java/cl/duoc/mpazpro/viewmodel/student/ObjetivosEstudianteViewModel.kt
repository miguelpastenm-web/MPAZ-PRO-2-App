package cl.duoc.mpazpro.viewmodel.student

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.preferences.ConfiguracionEvaluacion
import cl.duoc.mpazpro.data.model.Asignatura
import cl.duoc.mpazpro.data.model.Asignaturas
import cl.duoc.mpazpro.data.remote.dto.ObjetivoDto
import cl.duoc.mpazpro.data.repository.ContenidosRemoteRepository
import cl.duoc.mpazpro.data.repository.ResultadosRemoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Objetivo asignado visto por el estudiante: solo un estado simple (logrado o en proceso).
 * A propósito no tiene promedio, puntaje ni intentos: el estudiante no accede a métricas.
 */
data class ObjetivoEstudianteUi(
    val id: Int,
    val codigo: String,
    val descripcion: String,
    val logrado: Boolean,
    val tieneActividades: Boolean = true
)

data class AsignaturaEstudianteUi(
    val asignatura: Asignatura,
    val objetivos: List<ObjetivoEstudianteUi>
)

sealed interface ObjetivosEstudianteUiState {
    data object Cargando : ObjetivosEstudianteUiState
    data class Exito(val asignaturas: List<AsignaturaEstudianteUi>) : ObjetivosEstudianteUiState
    data class Error(val mensaje: String) : ObjetivosEstudianteUiState
}

/**
 * ViewModel del estudiante: lista sus objetivos asignados agrupados por asignatura.
 * Un objetivo figura como logrado cuando ms-resultados lo marca aprobado.
 */
class ObjetivosEstudianteViewModel(
    application: Application,
    private val contenidos: ContenidosRemoteRepository,
    private val resultados: ResultadosRemoteRepository
) : AndroidViewModel(application) {

    constructor(application: Application) :
        this(application, ContenidosRemoteRepository(), ResultadosRemoteRepository())

    private val context = application.applicationContext

    private val _uiState = MutableStateFlow<ObjetivosEstudianteUiState>(ObjetivosEstudianteUiState.Cargando)
    val uiState: StateFlow<ObjetivosEstudianteUiState> = _uiState.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = ObjetivosEstudianteUiState.Cargando
            _uiState.value = contenidos.listarObjetivos().fold(
                onSuccess = { ObjetivosEstudianteUiState.Exito(agruparPorAsignatura(it)) },
                onFailure = { ObjetivosEstudianteUiState.Error(it.message ?: "Error desconocido") }
            )
        }
    }

    /** Solo objetivos autorizados por UTP y asignados por el docente, por asignatura. */
    private suspend fun agruparPorAsignatura(objetivos: List<ObjetivoDto>): List<AsignaturaEstudianteUi> =
        Asignaturas.todas.map { asignatura ->
            val asignados = ConfiguracionEvaluacion.obtenerObjetivosAsignados(context, asignatura.nombre)
            val propios = objetivos.filter {
                it.asignaturaId == asignatura.id && it.autorizado && it.id in asignados
            }
            AsignaturaEstudianteUi(asignatura, propios.map { it.aEstado() })
        }.filter { it.objetivos.isNotEmpty() }

    private suspend fun ObjetivoDto.aEstado(): ObjetivoEstudianteUi {
        val aprobado = resultados.aprobacion(StudentActivityViewModel.ESTUDIANTE_FICTICIO_ID, id)
            .getOrNull()?.aprobado == true
        // Si no se puede consultar el catálogo de actividades, no se bloquea el objetivo.
        val conActividades = contenidos.listarActividades(id).getOrNull()?.isNotEmpty() ?: true
        return ObjetivoEstudianteUi(id, codigoMineduc, descripcion, logrado = aprobado, tieneActividades = conActividades)
    }
}
