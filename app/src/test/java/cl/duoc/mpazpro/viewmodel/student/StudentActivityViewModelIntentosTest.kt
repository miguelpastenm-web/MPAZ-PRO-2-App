package cl.duoc.mpazpro.viewmodel.student

import android.app.Application
import cl.duoc.mpazpro.data.local.preferences.ConfiguracionEvaluacion
import cl.duoc.mpazpro.data.local.preferences.EvaluacionConfig
import cl.duoc.mpazpro.data.remote.ContenidosApi
import cl.duoc.mpazpro.data.remote.ResultadosApi
import cl.duoc.mpazpro.data.remote.dto.ActividadDto
import cl.duoc.mpazpro.data.remote.dto.AprobacionDto
import cl.duoc.mpazpro.data.remote.dto.ObjetivoDto
import cl.duoc.mpazpro.data.remote.dto.ResultadoDto
import cl.duoc.mpazpro.data.repository.AppRepository
import cl.duoc.mpazpro.data.repository.ContenidosRemoteRepository
import cl.duoc.mpazpro.data.repository.ResultadosRemoteRepository
import cl.duoc.mpazpro.respuestaExitosa
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Reglas del estudiante: exige parámetros del docente, respeta el máximo de intentos,
 * usa solo actividades de objetivos asignados y nunca expone promedio ni puntaje.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StudentActivityViewModelIntentosTest {

    private lateinit var repository: AppRepository
    private lateinit var contenidosApi: ContenidosApi
    private lateinit var resultadosApi: ResultadosApi

    // Matemática (asignatura 2): el docente asignó solo el objetivo 17.
    private val asignado = ObjetivoDto(17, 2, "MA02 OA 01", "Sumar hasta el 20", true)
    private val noAsignado = ObjetivoDto(20, 2, "MA02 OA 02", "Restar hasta el 20", true)

    private fun actividad(id: Int, oaId: Int) =
        ActividadDto(id, oaId, "t$id", "opcion", "¿?", "4", "3", "5", null)

    private fun config(maximo: Int) =
        EvaluacionConfig("Matemática", "Marta Soto", "DOC-101", maximo, "2030-01-01", true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(ConfiguracionEvaluacion)
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns config(3)
        every { ConfiguracionEvaluacion.obtenerObjetivosAsignados(any(), any()) } returns setOf(17)

        repository = mockk(relaxed = true)
        coEvery { repository.contarIntentos(any(), any()) } returns 0

        contenidosApi = mockk()
        coEvery { contenidosApi.listarObjetivos() } returns respuestaExitosa(listOf(asignado, noAsignado))
        coEvery { contenidosApi.listarActividades(17) } returns
            respuestaExitosa(listOf(actividad(32, 17), actividad(33, 17)))
        coEvery { contenidosApi.listarActividades(20) } returns respuestaExitosa(listOf(actividad(40, 20)))

        resultadosApi = mockk()
        coEvery { resultadosApi.crear(any()) } answers { respuestaExitosa(firstArg<ResultadoDto>()) }
        coEvery { resultadosApi.aprobacion(any(), any()) } returns
            respuestaExitosa(AprobacionDto(1, 17, 1, 50.0, false))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    private fun crearViewModel() = StudentActivityViewModel(
        mockk<Application>(relaxed = true),
        repository,
        ContenidosRemoteRepository(contenidosApi),
        ResultadosRemoteRepository(resultadosApi)
    )

    // --- Parámetros del docente obligatorios ---

    @Test
    fun sinParametrosDelDocente_noSePuedeRendir() {
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns null
        val viewModel = crearViewModel()

        viewModel.cargarActividades(2)

        assertEquals("Tu docente aún no habilitó esta evaluación", viewModel.mensajeError.value)
        assertTrue(viewModel.actividades.value.isEmpty())
        coVerify(exactly = 0) { contenidosApi.listarActividades(any()) }
    }

    // --- Máximo de intentos ---

    @Test
    fun conMaximoNYNIntentosUsados_noPermiteNuevaEvaluacion() {
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns config(3)
        coEvery { repository.contarIntentos(1, 2) } returns 3
        val viewModel = crearViewModel()

        viewModel.cargarActividades(2)

        assertEquals("Ya usaste tus intentos disponibles", viewModel.mensajeError.value)
        assertTrue(viewModel.actividades.value.isEmpty())
    }

    @Test
    fun siElDocenteBajaElMaximoPorDebajoDeLosUsados_muestraMaxDeMaxYBloquea() {
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns config(2)
        coEvery { repository.contarIntentos(1, 2) } returns 3
        val viewModel = crearViewModel()

        viewModel.cargarActividades(2)

        assertEquals("Intentos usados: 2 de 2", viewModel.intentosUsadosTexto.value)
        assertEquals("Ya usaste tus intentos disponibles", viewModel.mensajeError.value)
        assertNull(viewModel.intentoActual.value)
        assertTrue(viewModel.actividades.value.isEmpty())
    }

    @Test
    fun siElDocenteSubeElMaximo_desbloqueaYMuestraElNuevoDisponible() {
        coEvery { repository.contarIntentos(1, 2) } returns 3
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns config(2)
        val viewModel = crearViewModel()
        viewModel.cargarActividades(2)
        assertEquals("Ya usaste tus intentos disponibles", viewModel.mensajeError.value)

        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns config(5)
        viewModel.cargarActividades(2)

        assertNull(viewModel.mensajeError.value)
        assertEquals("Intentos usados: 3 de 5", viewModel.intentosUsadosTexto.value)
        assertEquals("Intento 4 de 5", viewModel.intentoActual.value?.texto)
        assertEquals(listOf(32, 33), viewModel.actividades.value.map { it.id })
    }

    @Test
    fun alGuardarElUltimoIntento_yaNoQuedanIntentos() {
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns config(3)
        coEvery { repository.contarIntentos(1, 2) } returns 2 // este será el tercero de 3
        val viewModel = crearViewModel()
        viewModel.cargarActividades(2)

        viewModel.guardarResultados(mapOf(32 to true, 33 to true))

        assertTrue(viewModel.resultadosGuardados.value)
        assertFalse(viewModel.quedanIntentos.value)
    }

    @Test
    fun alGuardarUnIntentoConMargen_todaviaPuedeRepetir() {
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns config(3)
        coEvery { repository.contarIntentos(1, 2) } returns 0
        val viewModel = crearViewModel()
        viewModel.cargarActividades(2)

        viewModel.guardarResultados(mapOf(32 to true, 33 to true))

        assertTrue(viewModel.quedanIntentos.value)
    }

    @Test
    fun alCargar_elIntentoActualEsLosRegistradosMasUno() {
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns config(3)
        coEvery { repository.contarIntentos(1, 2) } returns 1
        val viewModel = crearViewModel()

        viewModel.cargarActividades(2)

        assertEquals(IntentoActual(usados = 1, maximo = 3), viewModel.intentoActual.value)
        assertEquals("Intento 2 de 3", viewModel.intentoActual.value?.texto)
    }

    @Test
    fun sinIntentosPrevios_empiezaEnElIntentoUno() {
        val viewModel = crearViewModel()

        viewModel.cargarActividades(2)

        assertEquals("Intento 1 de 3", viewModel.intentoActual.value?.texto)
    }

    @Test
    fun sinIntentosDisponibles_noHayIntentoActual() {
        coEvery { repository.contarIntentos(1, 2) } returns 3
        val viewModel = crearViewModel()

        viewModel.cargarActividades(2)

        assertEquals("Ya usaste tus intentos disponibles", viewModel.mensajeError.value)
        assertNull(viewModel.intentoActual.value)
    }

    // --- Solo objetivos asignados, nunca actividades locales ---

    @Test
    fun soloSeCarganActividadesDeObjetivosAsignados_yNingunaLocal() {
        val viewModel = crearViewModel()

        viewModel.cargarActividades(2)

        assertEquals(listOf(32, 33), viewModel.actividades.value.map { it.id })
        coVerify(exactly = 0) { contenidosApi.listarActividades(20) }
        verify(exactly = 0) { repository.obtenerActividadesPorObjetivo(any()) }
        verify(exactly = 0) { repository.obtenerActividades() }
    }

    @Test
    fun sinObjetivosAsignados_avisaYNoUsaActividadesDeRoom() {
        every { ConfiguracionEvaluacion.obtenerObjetivosAsignados(any(), any()) } returns emptySet()
        every { repository.obtenerActividadesPorObjetivo(any()) } returns flowOf(emptyList())
        val viewModel = crearViewModel()

        viewModel.cargarActividades(2)

        assertEquals("Aún no tienes objetivos asignados", viewModel.mensajeError.value)
        assertTrue(viewModel.actividades.value.isEmpty())
        verify(exactly = 0) { repository.obtenerActividadesPorObjetivo(any()) }
    }

    @Test
    fun objetivoAsignadoSinActividades_muestraElMensajeDelObjetivo_noElDeSinAsignados() {
        coEvery { contenidosApi.listarActividades(17) } returns respuestaExitosa(emptyList())
        val viewModel = crearViewModel()

        viewModel.cargarActividades(2)

        assertEquals("Este objetivo aún no tiene actividades", viewModel.mensajeError.value)
        assertTrue(viewModel.actividades.value.isEmpty())
    }

    @Test
    fun sinObjetivosAsignados_muestraElMensajeDeSinAsignados_noElDelObjetivo() {
        every { ConfiguracionEvaluacion.obtenerObjetivosAsignados(any(), any()) } returns emptySet()
        val viewModel = crearViewModel()

        viewModel.cargarActividades(2)

        assertEquals("Aún no tienes objetivos asignados", viewModel.mensajeError.value)
    }

    // --- Visibilidad: el estudiante no ve promedio ni puntaje ---

    @Test
    fun elEstadoDelObjetivoEsSoloLogradoONo_sinPromedioNiPuntaje() {
        coEvery { resultadosApi.aprobacion(1, 17) } returns
            respuestaExitosa(AprobacionDto(1, 17, 2, 92.5, true))
        val viewModel = crearViewModel()
        viewModel.cargarActividades(2)

        viewModel.guardarResultados(mapOf(32 to true, 33 to true))

        assertEquals(mapOf(17 to true), viewModel.estadoObjetivos.value)
        val objetivo = viewModel.objetivoDe(32)
        assertEquals("MA02 OA 01", objetivo?.codigo)
        // El objetivo que ve el estudiante no tiene métricas; la API pública del ViewModel tampoco
        // (quedanIntentos es solo un indicador de si puede repetir, no un dato de rendimiento).
        val prohibidas = listOf("promedio", "puntaje", "aprobacion")
        val camposObjetivo = ObjetivoEstudianteUi::class.java.declaredFields.map { it.name.lowercase() }
        val metodosViewModel = StudentActivityViewModel::class.java.methods.map { it.name.lowercase() }
        prohibidas.forEach { palabra ->
            assertTrue(palabra, camposObjetivo.none { it.contains(palabra) })
            assertTrue(palabra, metodosViewModel.none { it.contains(palabra) })
        }
        assertTrue(camposObjetivo.none { it.contains("intento") })
    }

    @Test
    fun sinRespuestaDelServidor_elObjetivoQuedaEnPracticaYSinDatosExtra() {
        coEvery { resultadosApi.aprobacion(any(), any()) } throws java.io.IOException("sin red")
        val viewModel = crearViewModel()
        viewModel.cargarActividades(2)

        viewModel.guardarResultados(mapOf(32 to true, 33 to true))

        assertTrue(viewModel.resultadosGuardados.value)
        assertNull(viewModel.mensajeError.value)
        assertTrue(viewModel.estadoObjetivos.value[17] != true)
    }
}
