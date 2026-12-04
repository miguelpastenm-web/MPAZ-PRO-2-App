package cl.duoc.mpazpro.viewmodel.student

import android.app.Application
import cl.duoc.mpazpro.data.local.preferences.ConfiguracionEvaluacion
import cl.duoc.mpazpro.data.remote.ContenidosApi
import cl.duoc.mpazpro.data.remote.ResultadosApi
import cl.duoc.mpazpro.data.remote.dto.ActividadDto
import cl.duoc.mpazpro.data.remote.dto.AprobacionDto
import cl.duoc.mpazpro.data.remote.dto.ObjetivoDto
import cl.duoc.mpazpro.data.repository.ContenidosRemoteRepository
import cl.duoc.mpazpro.data.repository.ResultadosRemoteRepository
import cl.duoc.mpazpro.respuestaExitosa
import cl.duoc.mpazpro.respuestaFallida
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/**
 * Pruebas del estudiante: solo ve objetivos asignados con estado simple y su estado
 * nunca contiene promedio, puntaje ni intentos (el caso le prohíbe ver métricas).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ObjetivosEstudianteViewModelTest : FunSpec({

    val contenidosApi = mockk<ContenidosApi>()
    val resultadosApi = mockk<ResultadosApi>()

    val objetivos = listOf(
        ObjetivoDto(10, 2, "MA02 OA 01", "Sumar", true),   // asignado y aprobado
        ObjetivoDto(11, 2, "MA02 OA 02", "Restar", true),  // asignado, sin aprobar
        ObjetivoDto(12, 2, "MA02 OA 03", "Borrador", false), // asignado pero sin autorizar
        ObjetivoDto(13, 2, "MA02 OA 04", "Multiplicar", true) // autorizado pero no asignado
    )

    fun crearViewModel() = ObjetivosEstudianteViewModel(
        mockk<Application>(relaxed = true),
        ContenidosRemoteRepository(contenidosApi),
        ResultadosRemoteRepository(resultadosApi)
    )

    beforeTest {
        clearAllMocks()
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(ConfiguracionEvaluacion)
        every { ConfiguracionEvaluacion.obtenerObjetivosAsignados(any(), any()) } returns emptySet()
        every { ConfiguracionEvaluacion.obtenerObjetivosAsignados(any(), "Matemática") } returns setOf(10, 11, 12)
        coEvery { contenidosApi.listarObjetivos() } returns respuestaExitosa(objetivos)
        coEvery { resultadosApi.aprobacion(1, 10) } returns
            respuestaExitosa(AprobacionDto(1, 10, 3, 85.0, true))
        coEvery { resultadosApi.aprobacion(1, 11) } returns
            respuestaExitosa(AprobacionDto(1, 11, 1, 40.0, false))
    }

    afterTest {
        Dispatchers.resetMain()
        unmockkAll()
    }

    test("agrupa por asignatura solo los objetivos autorizados y asignados") {
        val viewModel = crearViewModel()

        viewModel.cargar()

        val estado = viewModel.uiState.value as ObjetivosEstudianteUiState.Exito
        estado.asignaturas.map { it.asignatura.nombre } shouldBe listOf("Matemática")
        estado.asignaturas.single().objetivos.map { it.id } shouldBe listOf(10, 11)
    }

    test("un objetivo aprobado figura como logrado y el otro como en proceso") {
        val viewModel = crearViewModel()

        viewModel.cargar()

        val lista = (viewModel.uiState.value as ObjetivosEstudianteUiState.Exito).asignaturas.single().objetivos
        lista.map { it.logrado } shouldBe listOf(true, false)
    }

    test("un objetivo asignado sin actividades se marca para deshabilitar el desafio") {
        coEvery { contenidosApi.listarActividades(10) } returns respuestaExitosa(
            listOf(ActividadDto(1, 10, "t", "opcion", "¿?", "4", "3", "5", null))
        )
        coEvery { contenidosApi.listarActividades(11) } returns respuestaExitosa(emptyList())
        val viewModel = crearViewModel()

        viewModel.cargar()

        val lista = (viewModel.uiState.value as ObjetivosEstudianteUiState.Exito).asignaturas.single().objetivos
        lista.map { it.tieneActividades } shouldBe listOf(true, false)
    }

    test("si ms-resultados no responde el objetivo queda en proceso") {
        coEvery { resultadosApi.aprobacion(any(), any()) } returns respuestaFallida<AprobacionDto>(500)
        val viewModel = crearViewModel()

        viewModel.cargar()

        val lista = (viewModel.uiState.value as ObjetivosEstudianteUiState.Exito).asignaturas.single().objetivos
        lista.map { it.logrado } shouldBe listOf(false, false)
    }

    test("si ms-contenidos esta apagado el estado es Error") {
        coEvery { contenidosApi.listarObjetivos() } throws IOException("sin red")
        val viewModel = crearViewModel()

        viewModel.cargar()

        viewModel.uiState.value.shouldBeInstanceOf<ObjetivosEstudianteUiState.Error>()
    }

    test("el estado del estudiante no contiene promedio, puntaje ni intentos") {
        val prohibidas = listOf("promedio", "puntaje", "intento", "aprobacion", "nota")
        val clases = listOf(
            ObjetivoEstudianteUi::class.java,
            AsignaturaEstudianteUi::class.java,
            ObjetivosEstudianteUiState.Exito::class.java
        )

        clases.forEach { clase ->
            val nombres = clase.declaredFields.map { it.name.lowercase() } +
                clase.declaredMethods.map { it.name.lowercase() }
            prohibidas.forEach { palabra ->
                nombres.none { it.contains(palabra) } shouldBe true
            }
        }
    }
})
