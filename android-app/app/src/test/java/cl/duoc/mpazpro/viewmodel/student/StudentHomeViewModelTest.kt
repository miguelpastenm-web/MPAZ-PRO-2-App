package cl.duoc.mpazpro.viewmodel.student

import android.app.Application
import cl.duoc.mpazpro.data.local.preferences.ConfiguracionEvaluacion
import cl.duoc.mpazpro.data.local.preferences.PerfilEstudianteManager
import cl.duoc.mpazpro.data.local.preferences.contextoConPreferenciasEnMemoria
import cl.duoc.mpazpro.data.repository.AppRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/** Saludo según haya o no perfil guardado, intentos usados por asignatura y visibilidad. */
@OptIn(ExperimentalCoroutinesApi::class)
class StudentHomeViewModelTest : FunSpec({

    val repository = mockk<AppRepository>()

    fun crearViewModel() = StudentHomeViewModel(mockk<Application>(relaxed = true), repository)

    beforeTest {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(PerfilEstudianteManager)
        mockkObject(ConfiguracionEvaluacion)
        every { PerfilEstudianteManager.obtenerCurso(any()) } returns "2.° Básico"
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns null
        coEvery { repository.contarIntentos(any(), any()) } returns 0
    }

    afterTest {
        Dispatchers.resetMain()
        unmockkAll()
    }

    test("sin perfil guardado el saludo es neutro y sin nombre") {
        every { PerfilEstudianteManager.hayPerfilGuardado(any()) } returns false
        every { PerfilEstudianteManager.obtenerNombreCompleto(any()) } returns "Estudiante"

        val estado = crearViewModel().uiState.value

        estado.tienePerfil shouldBe false
        estado.saludo shouldBe "¡Hola, estudiante!"
    }

    test("con perfil guardado saluda con el nombre") {
        every { PerfilEstudianteManager.hayPerfilGuardado(any()) } returns true
        every { PerfilEstudianteManager.obtenerNombreCompleto(any()) } returns "Ana Mora"

        val estado = crearViewModel().uiState.value

        estado.tienePerfil shouldBe true
        estado.saludo shouldBe "¡Hola, Ana Mora!"
    }

    test("al guardar el perfil y recargar, el saludo pasa a usar el nombre") {
        every { PerfilEstudianteManager.hayPerfilGuardado(any()) } returns false
        every { PerfilEstudianteManager.obtenerNombreCompleto(any()) } returns "Estudiante"
        val viewModel = crearViewModel()
        viewModel.uiState.value.saludo shouldBe "¡Hola, estudiante!"

        every { PerfilEstudianteManager.hayPerfilGuardado(any()) } returns true
        every { PerfilEstudianteManager.obtenerNombreCompleto(any()) } returns "Luis Rojas"
        viewModel.recargar()

        viewModel.uiState.value.saludo shouldBe "¡Hola, Luis Rojas!"
    }

    test("carga los intentos ya registrados de cada asignatura") {
        every { PerfilEstudianteManager.hayPerfilGuardado(any()) } returns false
        every { PerfilEstudianteManager.obtenerNombreCompleto(any()) } returns "Estudiante"
        coEvery { repository.contarIntentos(1, 2) } returns 2
        coEvery { repository.contarIntentos(1, 3) } returns 1

        val usados = crearViewModel().uiState.value.intentosUsados

        usados shouldBe mapOf(1 to 0, 2 to 2, 3 to 1, 4 to 0)
    }

    test("el estado del inicio del estudiante no contiene promedio ni puntaje") {
        val campos = StudentHomeUiState::class.java.declaredFields.map { it.name.lowercase() } +
            EvaluacionConfigUi::class.java.declaredFields.map { it.name.lowercase() }

        listOf("promedio", "puntaje", "aprobacion").forEach { palabra ->
            campos.none { it.contains(palabra) } shouldBe true
        }
    }

    test("sin perfil guardado en las preferencias no hay perfil ni nombre precargado") {
        unmockkAll()
        val contexto = contextoConPreferenciasEnMemoria()

        PerfilEstudianteManager.hayPerfilGuardado(contexto) shouldBe false
        PerfilEstudianteManager.obtenerNombreCompleto(contexto) shouldBe "Estudiante"

        PerfilEstudianteManager.guardarPerfil(contexto, "Ana", "Mora")

        PerfilEstudianteManager.hayPerfilGuardado(contexto) shouldBe true
        PerfilEstudianteManager.obtenerNombreCompleto(contexto) shouldBe "Ana Mora"
    }
})
