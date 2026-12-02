package cl.duoc.mpazpro.viewmodel.teacher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.preferences.ConfiguracionEvaluacion
import cl.duoc.mpazpro.data.model.Asignaturas
import cl.duoc.mpazpro.data.remote.dto.AprobacionDto
import cl.duoc.mpazpro.data.remote.dto.ObjetivoDto
import cl.duoc.mpazpro.data.repository.ContenidosRemoteRepository
import cl.duoc.mpazpro.data.repository.ResultadosRemoteRepository
import cl.duoc.mpazpro.viewmodel.student.StudentActivityViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Un objetivo autorizado por UTP, si el docente ya lo asignó al curso y su rendimiento.
 * aprobacion es null cuando ms-resultados no respondió.
 */
data class ObjetivoDocenteUi(
    val objetivo: ObjetivoDto,
    val asignado: Boolean,
    val aprobacion: AprobacionDto? = null
)

/** Estados de la pantalla "Objetivos de aprendizaje" del docente. */
sealed interface ObjetivosDocenteUiState {
    data object Cargando : ObjetivosDocenteUiState
    data class Exito(
        val objetivos: List<ObjetivoDocenteUi>,
        val sinGuardar: Boolean = false,
        val mensaje: String? = null
    ) : ObjetivosDocenteUiState
    data class Error(val mensaje: String) : ObjetivosDocenteUiState
}

/**
 * ViewModel del docente: muestra solo los objetivos autorizados de su asignatura,
 * deja marcar cuáles asigna al curso (solo se guardan al pulsar "Guardar asignación",
 * en SharedPreferences por asignatura) y consulta el rendimiento de cada objetivo.
 */
class ObjetivosDocenteViewModel(
    application: Application,
    private val contenidos: ContenidosRemoteRepository,
    private val resultados: ResultadosRemoteRepository
) : AndroidViewModel(application) {

    constructor(application: Application) :
        this(application, ContenidosRemoteRepository(), ResultadosRemoteRepository())

    private val context = application.applicationContext

    private val _uiState = MutableStateFlow<ObjetivosDocenteUiState>(ObjetivosDocenteUiState.Cargando)
    val uiState: StateFlow<ObjetivosDocenteUiState> = _uiState.asStateFlow()

    private var asignaturaId = 0

    // Asignación que ya está guardada; sirve para saber si hay cambios sin guardar.
    private var asignadosGuardados: Set<Int> = emptySet()

    /** Carga los objetivos autorizados de la asignatura elegida por el docente. */
    fun cargar(asignaturaId: Int) {
        this.asignaturaId = asignaturaId
        asignadosGuardados = ConfiguracionEvaluacion.obtenerObjetivosAsignados(context, Asignaturas.nombreDe(asignaturaId))
        viewModelScope.launch {
            _uiState.value = ObjetivosDocenteUiState.Cargando
            _uiState.value = contenidos.listarObjetivos().fold(
                onSuccess = { ObjetivosDocenteUiState.Exito(conRendimiento(armarLista(it))) },
                onFailure = { ObjetivosDocenteUiState.Error(it.message ?: "Error desconocido") }
            )
        }
    }

    /** Marca o desmarca un objetivo solo en pantalla; no se guarda hasta "Guardar asignación". */
    fun alternarAsignacion(oaId: Int) {
        val actual = _uiState.value as? ObjetivosDocenteUiState.Exito ?: return
        val objetivos = actual.objetivos.map {
            if (it.objetivo.id == oaId) it.copy(asignado = !it.asignado) else it
        }
        _uiState.value = ObjetivosDocenteUiState.Exito(
            objetivos = objetivos,
            sinGuardar = idsAsignados(objetivos) != asignadosGuardados
        )
    }

    /** Guarda la asignación marcada en SharedPreferences, por asignatura. */
    fun guardarAsignacion() {
        val actual = _uiState.value as? ObjetivosDocenteUiState.Exito ?: return
        val asignatura = Asignaturas.nombreDe(asignaturaId)
        val ids = idsAsignados(actual.objetivos)
        ConfiguracionEvaluacion.guardarObjetivosAsignados(context, asignatura, ids)
        asignadosGuardados = ids
        _uiState.value = ObjetivosDocenteUiState.Exito(
            objetivos = actual.objetivos,
            sinGuardar = false,
            mensaje = "Asignación guardada para $asignatura"
        )
    }

    private fun idsAsignados(objetivos: List<ObjetivoDocenteUi>): Set<Int> =
        objetivos.filter { it.asignado }.map { it.objetivo.id }.toSet()

    /** Pide a ms-resultados la aprobación de cada objetivo; si falla, queda sin rendimiento. */
    private suspend fun conRendimiento(lista: List<ObjetivoDocenteUi>): List<ObjetivoDocenteUi> =
        lista.map {
            val aprobacion = resultados.aprobacion(StudentActivityViewModel.ESTUDIANTE_FICTICIO_ID, it.objetivo.id)
            it.copy(aprobacion = aprobacion.getOrNull())
        }

    /** Solo objetivos de la asignatura y autorizados por UTP. */
    private fun armarLista(objetivos: List<ObjetivoDto>): List<ObjetivoDocenteUi> {
        val asignados = ConfiguracionEvaluacion.obtenerObjetivosAsignados(context, Asignaturas.nombreDe(asignaturaId))
        return objetivos
            .filter { it.asignaturaId == asignaturaId && it.autorizado }
            .map { ObjetivoDocenteUi(it, asignado = it.id in asignados) }
    }
}
