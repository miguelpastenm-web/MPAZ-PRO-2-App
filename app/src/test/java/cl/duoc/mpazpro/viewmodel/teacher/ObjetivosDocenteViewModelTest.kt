package cl.duoc.mpazpro.viewmodel.teacher

import android.app.Application
import cl.duoc.mpazpro.data.local.preferences.ConfiguracionEvaluacion
import cl.duoc.mpazpro.data.remote.ContenidosApi
import cl.duoc.mpazpro.data.remote.ResultadosApi
import cl.duoc.mpazpro.data.remote.dto.AprobacionDto
import cl.duoc.mpazpro.data.remote.dto.ObjetivoDto
import cl.duoc.mpazpro.data.repository.ContenidosRemoteRepository
import cl.duoc.mpazpro.data.repository.ResultadosRemoteRepository
import cl.duoc.mpazpro.respuestaExitosa
import cl.duoc.mpazpro.respuestaFallida
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/**
 * Pruebas del ViewModel docente: filtro por asignatura y autorización, estados
 * Cargando / Exito / Error, asignación al curso y rendimiento por objetivo.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ObjetivosDocenteViewModelTest : FunSpec({

    val contenidosApi = mockk<ContenidosApi>()
    val resultadosApi = mockk<ResultadosApi>()

    // Matemática = asignatura 2. Solo los ids 10 y 11 son autorizados de Matemática.
    val objetivos = listOf(
        ObjetivoDto(10, 2, "MA02 OA 01", "Sumar", true),
        ObjetivoDto(11, 2, "MA02 OA 02", "Restar", true),
        ObjetivoDto(12, 2, "MA02 OA 03", "Borrador", false),
        ObjetivoDto(20, 1, "LE02 OA 01", "Leer", true)
    )

    fun crearViewModel() = ObjetivosDocenteViewModel(
        mockk<Application>(relaxed = true),
        ContenidosRemoteRepository(contenidosApi),
        ResultadosRemoteRepository(resultadosApi)
    )

    beforeTest {
        clearAllMocks()
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(ConfiguracionEvaluacion)
        every { ConfiguracionEvaluacion.obtenerObjetivosAsignados(any(), any()) } returns emptySet()
        every { ConfiguracionEvaluacion.guardarObjetivosAsignados(any(), any(), any()) } returns Unit
        coEvery { contenidosApi.listarObjetivos() } returns respuestaExitosa(objetivos)
        coEvery { resultadosApi.aprobacion(any(), any()) } returns
            respuestaFallida<AprobacionDto>(500)
    }

    afterTest {
        Dispatchers.resetMain()
        unmockkAll()
    }

    test("antes de cargar el estado es Cargando") {
        crearViewModel().uiState.value shouldBe ObjetivosDocenteUiState.Cargando
    }

    test("mientras espera al servidor queda en Cargando y luego pasa a Exito") {
        val compuerta = CompletableDeferred<Unit>()
        coEvery { contenidosApi.listarObjetivos() } coAnswers {
            compuerta.await()
            respuestaExitosa(objetivos)
        }
        val viewModel = crearViewModel()

        viewModel.cargar(2)
        viewModel.uiState.value shouldBe ObjetivosDocenteUiState.Cargando

        compuerta.complete(Unit)
        viewModel.uiState.value.shouldBeInstanceOf<ObjetivosDocenteUiState.Exito>()
    }

    test("solo muestra los objetivos autorizados de la asignatura elegida") {
        val viewModel = crearViewModel()

        viewModel.cargar(2)

        val estado = viewModel.uiState.value as ObjetivosDocenteUiState.Exito
        estado.objetivos.map { it.objetivo.id } shouldBe listOf(10, 11)
    }

    test("otra asignatura recibe solo sus propios objetivos") {
        val viewModel = crearViewModel()

        viewModel.cargar(1)

        val estado = viewModel.uiState.value as ObjetivosDocenteUiState.Exito
        estado.objetivos.map { it.objetivo.id } shouldBe listOf(20)
    }

    test("si el servidor esta apagado queda en Error con el mensaje") {
        coEvery { contenidosApi.listarObjetivos() } throws IOException("sin red")
        val viewModel = crearViewModel()

        viewModel.cargar(2)

        val estado = viewModel.uiState.value.shouldBeInstanceOf<ObjetivosDocenteUiState.Error>()
        estado.mensaje shouldContain "ms-contenidos"
    }

    test("marca como asignados los objetivos guardados por el docente") {
        every { ConfiguracionEvaluacion.obtenerObjetivosAsignados(any(), "Matemática") } returns setOf(11)
        val viewModel = crearViewModel()

        viewModel.cargar(2)

        val estado = viewModel.uiState.value as ObjetivosDocenteUiState.Exito
        estado.objetivos.map { it.asignado } shouldBe listOf(false, true)
    }

    test("marcar un objetivo cambia solo la pantalla y no persiste hasta guardar") {
        val viewModel = crearViewModel()
        viewModel.cargar(2)

        viewModel.alternarAsignacion(10)

        verify(exactly = 0) { ConfiguracionEvaluacion.guardarObjetivosAsignados(any(), any(), any()) }
        val estado = viewModel.uiState.value as ObjetivosDocenteUiState.Exito
        estado.objetivos.first { it.objetivo.id == 10 }.asignado shouldBe true
        estado.sinGuardar shouldBe true
    }

    test("desmarcar lo marcado vuelve a no tener cambios sin guardar") {
        val viewModel = crearViewModel()
        viewModel.cargar(2)

        viewModel.alternarAsignacion(10)
        viewModel.alternarAsignacion(10)

        (viewModel.uiState.value as ObjetivosDocenteUiState.Exito).sinGuardar shouldBe false
    }

    test("guardar asignacion persiste en la asignatura y avisa") {
        val viewModel = crearViewModel()
        viewModel.cargar(2)
        viewModel.alternarAsignacion(10)

        viewModel.guardarAsignacion()

        verify(exactly = 1) { ConfiguracionEvaluacion.guardarObjetivosAsignados(any(), "Matemática", setOf(10)) }
        val estado = viewModel.uiState.value as ObjetivosDocenteUiState.Exito
        estado.sinGuardar shouldBe false
        estado.mensaje shouldBe "Asignación guardada para Matemática"
    }

    test("incluye intentos, promedio y estado de aprobacion de cada objetivo") {
        val aprobacion = AprobacionDto(1, 10, intentos = 2, promedio = 75.0, aprobado = true)
        coEvery { resultadosApi.aprobacion(1, 10) } returns respuestaExitosa(aprobacion)
        val viewModel = crearViewModel()

        viewModel.cargar(2)

        val estado = viewModel.uiState.value as ObjetivosDocenteUiState.Exito
        estado.objetivos.first { it.objetivo.id == 10 }.aprobacion shouldBe aprobacion
        // ms-resultados falla para el otro objetivo: queda sin rendimiento, sin romper la lista.
        estado.objetivos.first { it.objetivo.id == 11 }.aprobacion shouldBe null
    }
})
