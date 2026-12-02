package cl.duoc.mpazpro.viewmodel.student

import android.app.Application
import cl.duoc.mpazpro.data.local.preferences.ConfiguracionEvaluacion
import cl.duoc.mpazpro.data.local.preferences.EvaluacionConfig
import cl.duoc.mpazpro.data.remote.ContenidosApi
import cl.duoc.mpazpro.data.remote.ResultadosApi
import cl.duoc.mpazpro.data.remote.dto.ActividadDto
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
import io.mockk.slot
import io.mockk.unmockkAll
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Envío de resultados a ms-resultados: éxito, servidor caído y solo objetivos asignados. */
@OptIn(ExperimentalCoroutinesApi::class)
class StudentActivityViewModelEnvioTest {

    private lateinit var repository: AppRepository
    private lateinit var contenidosApi: ContenidosApi
    private lateinit var resultadosApi: ResultadosApi

    // Matemática (asignatura 2): el docente asignó solo el objetivo 17, el 20 no.
    private val asignado = ObjetivoDto(17, 2, "MA02 OA 01", "Sumas", true)
    private val noAsignado = ObjetivoDto(20, 2, "MA02 OA 02", "Restas", true)

    private fun actividad(id: Int, oaId: Int) =
        ActividadDto(id, oaId, "t$id", "opcion", "¿?", "4", "3", "5", null)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(ConfiguracionEvaluacion)
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns EvaluacionConfig(
            "Matemática", "Marta Soto", "DOC-101", 3, "2030-01-01", true
        )
        every { ConfiguracionEvaluacion.obtenerObjetivosAsignados(any(), any()) } returns setOf(17)

        repository = mockk(relaxed = true)
        every { repository.obtenerActividadesPorObjetivo(any()) } returns flowOf(emptyList())
        coEvery { repository.contarIntentos(any(), any()) } returns 0

        contenidosApi = mockk()
        coEvery { contenidosApi.listarObjetivos() } returns respuestaExitosa(listOf(asignado, noAsignado))
        coEvery { contenidosApi.listarActividades(17) } returns
            respuestaExitosa(listOf(actividad(32, 17), actividad(33, 17)))
        coEvery { contenidosApi.listarActividades(20) } returns respuestaExitosa(listOf(actividad(40, 20)))

        resultadosApi = mockk()
        coEvery { resultadosApi.crear(any()) } answers { respuestaExitosa(firstArg<ResultadoDto>()) }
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

    @Test
    fun guardarResultados_enviaAlServidorElResultadoDelObjetivoAsignado() {
        val viewModel = crearViewModel()
        viewModel.cargarActividades(2)

        viewModel.guardarResultados(mapOf(32 to true, 33 to false))

        val enviado = slot<ResultadoDto>()
        coVerify(exactly = 1) { resultadosApi.crear(capture(enviado)) }
        assertEquals(17, enviado.captured.oaId) // id del objetivo remoto, no el OA local
        assertEquals(1, enviado.captured.estudianteFicticioId)
        assertEquals(50, enviado.captured.puntaje)
        assertEquals(1, enviado.captured.intentosUsados)
        assertTrue(viewModel.resultadosGuardados.value)
    }

    @Test
    fun guardarResultados_conServidorCaido_noRompeNiMuestraError() {
        coEvery { resultadosApi.crear(any()) } throws IOException("sin red")
        val viewModel = crearViewModel()
        viewModel.cargarActividades(2)

        viewModel.guardarResultados(mapOf(32 to true, 33 to true))

        assertTrue(viewModel.resultadosGuardados.value)
        assertNull(viewModel.mensajeError.value)
        coVerify(exactly = 1) { repository.insertarResultados(any()) }
    }

    @Test
    fun cargarActividades_yEnvio_incluyenSoloLosObjetivosAsignados() {
        val viewModel = crearViewModel()
        viewModel.cargarActividades(2)

        assertEquals(listOf(32, 33), viewModel.actividades.value.map { it.id })
        coVerify(exactly = 0) { contenidosApi.listarActividades(20) }

        viewModel.guardarResultados(mapOf(32 to true, 33 to true))

        coVerify(exactly = 1) { resultadosApi.crear(any()) }
        coVerify(exactly = 0) { resultadosApi.crear(match { it.oaId == 20 }) }
    }
}
