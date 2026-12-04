
package cl.duoc.mpazpro.viewmodel.student

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.database.AppDatabase
import cl.duoc.mpazpro.data.local.database.entities.ActividadEntity
import cl.duoc.mpazpro.data.local.database.entities.ResultadoPruebaEntity
import cl.duoc.mpazpro.data.local.preferences.ConfiguracionEvaluacion
import cl.duoc.mpazpro.data.repository.AppRepository
import cl.duoc.mpazpro.data.repository.ConexionContenidosException
import cl.duoc.mpazpro.data.model.Asignaturas
import cl.duoc.mpazpro.data.remote.dto.ObjetivoDto
import cl.duoc.mpazpro.data.remote.dto.ResultadoDto
import cl.duoc.mpazpro.data.repository.ContenidosRemoteRepository
import cl.duoc.mpazpro.data.repository.ResultadosRemoteRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ViewModel de las actividades del estudiante.
 *
 * Se encarga de cargar las preguntas del catálogo remoto o de Room,
 * comprobar las respuestas y calcular los puntajes.
 *
 * También administra los estados de carga y guardado
 * para que la pantalla pueda mostrar los cambios.
 *
 * Centraliza el acceso a ConfiguracionEvaluacion para que
 * la pantalla no dependa directamente de la capa de datos.
 */
class StudentActivityViewModel(
    application: Application,
    private val repository: AppRepository,
    private val contenidos: ContenidosRemoteRepository? = null,
    private val resultadosRemotos: ResultadosRemoteRepository? = null
) : AndroidViewModel(application) {

    /**
     * Constructor secundario que inicializa el repositorio mediante Room.
     * Permite que la pantalla UI instancie el ViewModel directamente sin
     * importar Room ni el Repositorio.
     */
    constructor(application: Application) : this(
        application,
        AppRepository(AppDatabase.getDatabase(application.applicationContext)),
        ContenidosRemoteRepository(),
        ResultadosRemoteRepository()
    )

    private val context = application.applicationContext

    // Guardamos las preguntas de la evaluación actual.
    // La pantalla puede observarlas, pero no modificarlas directamente.
    private val _actividades =
        MutableStateFlow<List<ActividadEntity>>(emptyList())

    val actividades: StateFlow<List<ActividadEntity>> =
        _actividades.asStateFlow()

    // Indica si todavía estamos cargando las preguntas.
    private val _estaCargando = MutableStateFlow(true)

    val estaCargando: StateFlow<Boolean> =
        _estaCargando.asStateFlow()

    // Almacena un mensaje cuando ocurre un error.
    private val _mensajeError = MutableStateFlow<String?>(null)

    val mensajeError: StateFlow<String?> =
        _mensajeError.asStateFlow()

    // Indica si Room está guardando los resultados.
    private val _guardandoResultados = MutableStateFlow(false)

    val guardandoResultados: StateFlow<Boolean> =
        _guardandoResultados.asStateFlow()

    // Confirma que los resultados terminaron de guardarse.
    private val _resultadosGuardados = MutableStateFlow(false)

    val resultadosGuardados: StateFlow<Boolean> =
        _resultadosGuardados.asStateFlow()

    private var jobCarga: Job? = null

    // Objetivo remoto (ms-contenidos) de cada actividad cargada. Solo vive en memoria:
    // sirve para mostrarlo al estudiante y para enviar el resultado a ms-resultados.
    private var objetivoRemotoPorActividad: Map<Int, ObjetivoDto> = emptyMap()

    // Intento que el estudiante está por rendir (ya registrados + 1) y el máximo del docente.
    private val _intentoActual = MutableStateFlow<IntentoActual?>(null)
    val intentoActual: StateFlow<IntentoActual?> = _intentoActual.asStateFlow()

    // "Intentos usados: K de M" (K limitado al máximo del docente), visible cuando no puede rendir.
    private val _intentosUsadosTexto = MutableStateFlow<String?>(null)
    val intentosUsadosTexto: StateFlow<String?> = _intentosUsadosTexto.asStateFlow()

    // Indica si, tras guardar la evaluación, todavía quedan intentos para repetirla.
    private val _quedanIntentos = MutableStateFlow(true)
    val quedanIntentos: StateFlow<Boolean> = _quedanIntentos.asStateFlow()

    // Estado simple por objetivo remoto: true = logrado. No incluye promedios ni puntajes.
    private val _estadoObjetivos = MutableStateFlow<Map<Int, Boolean>>(emptyMap())
    val estadoObjetivos: StateFlow<Map<Int, Boolean>> = _estadoObjetivos.asStateFlow()

    /** Objetivo al que pertenece una actividad cargada, para mostrarlo en la pantalla. */
    fun objetivoDe(actividadId: Int): ObjetivoEstudianteUi? =
        objetivoRemotoPorActividad[actividadId]?.let {
            ObjetivoEstudianteUi(it.id, it.codigoMineduc, it.descripcion, logrado = false)
        }

    companion object {
        // Estudiante ficticio hasta que exista identificación real.
        const val ESTUDIANTE_FICTICIO_ID = 1
    }

    /**
     * La ruta de estudiante identifica la asignatura (1 a 4).
     * El catálogo remoto se consulta con los identificadores de objetivo que devuelve el servidor.
     */
    fun cargarActividades(oaId: Int? = null) {
        jobCarga?.cancel()
        jobCarga = viewModelScope.launch {
            _estaCargando.value = true
            _actividades.value = emptyList()
            _mensajeError.value = null
            objetivoRemotoPorActividad = emptyMap()
            _estadoObjetivos.value = emptyMap()
            _quedanIntentos.value = true
            _intentoActual.value = null
            _intentosUsadosTexto.value = null

            try {
                val asignaturaId = oaId?.takeIf { it > 0 }
                if (asignaturaId != null) {
                    val mensaje = mensajeIntentosAgotados(asignaturaId, ESTUDIANTE_FICTICIO_ID)
                    // Si el docente bajó el máximo, los usados se muestran limitados a ese máximo.
                    val maximo = maxIntentosDe(asignaturaId)
                    val usados = if (maximo != null) repository.contarIntentos(ESTUDIANTE_FICTICIO_ID, asignaturaId) else 0
                    if (maximo != null) _intentosUsadosTexto.value = textoIntentosUsados(usados, maximo)
                    if (mensaje != null) {
                        _mensajeError.value = mensaje
                        return@launch
                    }
                    if (maximo != null) _intentoActual.value = IntentoActual(usados, maximo)
                }

                // El estudiante solo recibe actividades de los objetivos que el docente le asignó.
                // Nunca se usan las actividades sembradas en Room.
                if (contenidos != null) {
                    try {
                        val catalogo = consultarCatalogo(contenidos, asignaturaId)
                        if (catalogo.actividades.isNotEmpty()) {
                            _actividades.value = catalogo.actividades
                        } else if (catalogo.hayObjetivosAsignados) {
                            _mensajeError.value = "Este objetivo aún no tiene actividades"
                        } else {
                            _mensajeError.value = "Aún no tienes objetivos asignados"
                        }
                    } catch (e: ConexionContenidosException) {
                        _mensajeError.value = "No se pudo conectar. Intenta de nuevo."
                    }
                    return@launch
                }

                // Solo pruebas: sin catálogo remoto configurado se leen las actividades de Room.
                val locales = if (asignaturaId != null) {
                    repository.obtenerActividadesPorObjetivo(asignaturaId)
                } else {
                    repository.obtenerActividades()
                }
                locales.collect { lista ->
                    _actividades.value = lista
                    _estaCargando.value = false
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mensajeError.value = e.message ?: "No se pudieron cargar las actividades."
            } finally {
                if (isActive) _estaCargando.value = false
            }
        }
    }

    /** Actividades de los objetivos asignados y si hay al menos un objetivo asignado. */
    private class CatalogoAsignado(val actividades: List<ActividadEntity>, val hayObjetivosAsignados: Boolean)

    private suspend fun consultarCatalogo(
        contenidos: ContenidosRemoteRepository,
        asignaturaId: Int?
    ): CatalogoAsignado {
        val objetivos = contenidos.listarObjetivos().getOrThrow()
            .filter { it.asignaturaId in 1..4 && (asignaturaId == null || it.asignaturaId == asignaturaId) }
        if (objetivos.isEmpty()) return CatalogoAsignado(emptyList(), hayObjetivosAsignados = false)
        // El estudiante solo recibe los objetivos autorizados por UTP que el docente asignó.
        val asignados = objetivos.map { it.asignaturaId }.distinct().associateWith {
            ConfiguracionEvaluacion.obtenerObjetivosAsignados(context, Asignaturas.nombreDe(it))
        }
        val publicados = objetivos.filter { it.autorizado && it.id in asignados.getValue(it.asignaturaId) }
        if (publicados.isEmpty()) return CatalogoAsignado(emptyList(), hayObjetivosAsignados = false)
        val origen = mutableMapOf<Int, ObjetivoDto>()
        val actividades = publicados.flatMap { objetivo ->
            contenidos.listarActividades(objetivo.id).getOrThrow().map { actividad ->
                origen[actividad.id] = objetivo
                ActividadEntity(
                    id = actividad.id,
                    // Los intentos y reportes de Room conservan el OA local de la asignatura.
                    oaId = objetivo.asignaturaId,
                    titulo = actividad.titulo,
                    tipoDesafio = actividad.tipoDesafio,
                    pregunta = actividad.pregunta,
                    respuestaCorrecta = actividad.respuestaCorrecta,
                    alternativaIncorrecta1 = actividad.alternativaIncorrecta1.orEmpty(),
                    alternativaIncorrecta2 = actividad.alternativaIncorrecta2.orEmpty(),
                    alternativaIncorrecta3 = actividad.alternativaIncorrecta3.orEmpty()
                )
            }
        }
        objetivoRemotoPorActividad = origen
        return CatalogoAsignado(actividades, hayObjetivosAsignados = true)
    }

    /**
     * Máximo de intentos que definió el docente para la asignatura,
     * o null si todavía no guardó los parámetros de evaluación (entonces no se puede rendir).
     */
    private fun maxIntentosDe(oaId: Int): Int? {
        val asignatura = obtenerNombreAsignatura(oaId)
        return ConfiguracionEvaluacion.obtenerParametros(context, asignatura)?.maxIntentos
    }

    /**
     * Devuelve el mensaje de error si el estudiante no puede rendir: el docente aún no
     * guardó los parámetros de la asignatura o ya usó todos sus intentos.
     * Compara los intentos registrados en Room con el máximo del docente.
     */
    private suspend fun mensajeIntentosAgotados(oaId: Int, estudianteId: Int): String? {
        val max = maxIntentosDe(oaId) ?: return "Tu docente aún no habilitó esta evaluación"
        val usados = repository.contarIntentos(estudianteId, oaId)
        return if (usados >= max) "Ya usaste tus intentos disponibles" else null
    }

    /**
     * Relaciona el identificador del objetivo de aprendizaje
     * con el nombre de su asignatura.
     */
    fun obtenerNombreAsignatura(oaId: Int): String {
        return when (oaId) {
            1 -> "Lenguaje y Comunicación"
            2 -> "Matemática"
            3 -> "Ciencias Naturales"
            4 -> "Historia y Geografía"
            else -> "Asignatura desconocida"
        }
    }

    /**
     * Obtiene la configuración de evaluación para una asignatura en formato UI.
     * Centraliza la lectura de SharedPreferences para que la pantalla no acceda a la capa data.
     */
    fun obtenerConfiguracionMateria(asignatura: String): EvaluacionConfigUi? {
        val config = ConfiguracionEvaluacion.obtenerParametros(context, asignatura) ?: return null
        return EvaluacionConfigUi(
            asignatura = config.asignatura,
            docente = config.docente,
            codigoDocente = config.codigoDocente,
            maxIntentos = config.maxIntentos,
            fechaLimite = config.fechaLimite,
            permitirPistas = config.permitirPistas
        )
    }

    /**
     * Calcula y guarda los resultados de una evaluación.
     *
     * Recibe un mapa donde la clave es el ID de la actividad
     * y el valor indica si fue respondida correctamente.
     *
     * Utilizamos un estudiante ficticio mientras no exista
     * un sistema de identificación de estudiantes.
     */
    fun guardarResultados(
        respuestas: Map<Int, Boolean>,
        estudianteId: Int = ESTUDIANTE_FICTICIO_ID
    ) {

        // Evitamos iniciar un nuevo guardado si ya hay
        // uno en proceso o la evaluación está registrada.
        if (_guardandoResultados.value ||
            _resultadosGuardados.value
        ) return

        // Comprobamos que existan actividades y que
        // todas tengan una respuesta registrada.
        val preguntas = _actividades.value

        if (preguntas.isEmpty() ||
            preguntas.any { !respuestas.containsKey(it.id) }
        ) {
            _mensajeError.value = "Faltan preguntas por responder."
            return
        }

        viewModelScope.launch {
            _guardandoResultados.value = true
            _mensajeError.value = null
            _resultadosGuardados.value = false

            try {
                // Agrupamos las preguntas según su objetivo.
                val actividadesPorObjetivo =
                    preguntas.groupBy { it.oaId }

                // Intentos ya registrados por objetivo. Con esto aplicamos el
                // límite del docente y numeramos el intento que se guardará.
                val intentosPrevios = actividadesPorObjetivo.keys.associateWith {
                    repository.contarIntentos(estudianteId, it)
                }

                // Si algún objetivo ya llegó al máximo, no se guarda nada.
                val agotado = actividadesPorObjetivo.keys.firstNotNullOfOrNull { oaId ->
                    mensajeIntentosAgotados(oaId, estudianteId)
                }
                if (agotado != null) {
                    _mensajeError.value = agotado
                    return@launch
                }

                // Calculamos el puntaje de cada objetivo.
                val resultados = actividadesPorObjetivo.map { (oaId, actividades) ->

                    val aciertos = actividades.count {
                        respuestas[it.id] == true
                    }

                    // Calculamos el porcentaje de respuestas correctas.
                    val puntaje = aciertos * 100 / actividades.size

                    // Preparamos un registro por objetivo.
                    val resultado = ResultadoPruebaEntity(
                        estudianteFicticioId = estudianteId,
                        oaId = oaId,
                        puntaje = puntaje,

                        // Número de intento: los ya guardados + este.
                        intentosUsados = (intentosPrevios[oaId] ?: 0) + 1,

                        fechaRegistro = System.currentTimeMillis()
                    )

                    resultado
                }

                // Guardamos los resultados juntos mediante Room.
                repository.insertarResultados(resultados)

                // Con este intento guardado, ¿puede repetir la evaluación?
                _quedanIntentos.value = actividadesPorObjetivo.keys.all { oaId ->
                    (intentosPrevios[oaId] ?: 0) + 1 < (maxIntentosDe(oaId) ?: 0)
                }

                // Informamos a la pantalla que el guardado terminó.
                _resultadosGuardados.value = true

                enviarAlServidor(preguntas, respuestas, estudianteId, intentosPrevios)

            } catch (e: Exception) {
                _mensajeError.value =
                    "Ocurrió un problema al guardar los resultados."
            } finally {
                // Quitamos el estado de carga, incluso si hubo un error.
                _guardandoResultados.value = false
            }
        }
    }

    /**
     * Envía a ms-resultados un resultado por cada objetivo remoto asignado.
     * Es de mejor esfuerzo: corre aparte y, si el servidor falla, el estudiante no ve ningún error
     * porque Room ya guardó el resultado.
     */
    private fun enviarAlServidor(
        preguntas: List<ActividadEntity>,
        respuestas: Map<Int, Boolean>,
        estudianteId: Int,
        intentosPrevios: Map<Int, Int>
    ) {
        val servidor = resultadosRemotos ?: return
        val porObjetivo = preguntas
            .filter { it.id in objetivoRemotoPorActividad }
            .groupBy { objetivoRemotoPorActividad.getValue(it.id).id }
        if (porObjetivo.isEmpty()) return

        viewModelScope.launch {
            porObjetivo.forEach { (objetivoId, actividades) ->
                val aciertos = actividades.count { respuestas[it.id] == true }
                servidor.crear(
                    ResultadoDto(
                        estudianteFicticioId = estudianteId,
                        oaId = objetivoId,
                        puntaje = aciertos * 100 / actividades.size,
                        intentosUsados = ((intentosPrevios[actividades.first().oaId] ?: 0) + 1).coerceIn(1, 5),
                        fechaRegistro = System.currentTimeMillis()
                    )
                )
            }
            // Con los resultados enviados, consultamos si cada objetivo quedó logrado.
            val logrados = porObjetivo.keys.mapNotNull { objetivoId ->
                servidor.aprobacion(estudianteId, objetivoId).getOrNull()?.let { objetivoId to it.aprobado }
            }.toMap()
            _estadoObjetivos.value = logrados
        }
    }

    /**
     * Prepara el ViewModel para otra evaluación.
     *
     * Reinicia los indicadores de guardado, pero no
     * elimina los resultados existentes en SQLite.
     */
    fun reiniciarGuardado() {
        if (_guardandoResultados.value) return

        _resultadosGuardados.value = false
        _mensajeError.value = null
    }
}

