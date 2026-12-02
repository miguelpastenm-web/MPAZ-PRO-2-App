package cl.duoc.mpazpro.viewmodel.teacher

import android.app.Application
import cl.duoc.mpazpro.data.local.preferences.ConfiguracionEvaluacion
import cl.duoc.mpazpro.data.local.preferences.EvaluacionConfig
import cl.duoc.mpazpro.data.repository.AppRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/** El formulario docente opera solo sobre la asignatura elegida al entrar. */
@OptIn(ExperimentalCoroutinesApi::class)
class TeacherFormAsignaturaTest : FunSpec({

    val lenguaje = "Lenguaje y Comunicación"
    val ciencias = "Ciencias Naturales"

    fun crearViewModel() = TeacherFormViewModel(mockk<Application>(relaxed = true), mockk<AppRepository>(relaxed = true))

    beforeTest {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(ConfiguracionEvaluacion)
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns null
        every { ConfiguracionEvaluacion.obtenerParametros(any(), lenguaje) } returns
            EvaluacionConfig(lenguaje, "Ana Mora", "DOC-200", 4, "2030-05-05", false)
        every { ConfiguracionEvaluacion.guardarParametros(any(), any()) } just runs
    }

    afterTest {
        Dispatchers.resetMain()
        unmockkAll()
    }

    test("al entrar a una asignatura carga solo lo guardado para ella") {
        val viewModel = crearViewModel()

        viewModel.iniciarParaAsignatura(lenguaje)

        val estado = viewModel.uiState.value
        estado.asignatura shouldBe lenguaje
        estado.nombreDocente shouldBe "Ana Mora"
        estado.maxIntentos shouldBe "4"
    }

    test("una asignatura sin configurar entra con el formulario vacio, sin datos de otra") {
        val viewModel = crearViewModel()
        viewModel.iniciarParaAsignatura(lenguaje)

        viewModel.iniciarParaAsignatura(ciencias)

        val estado = viewModel.uiState.value
        estado.asignatura shouldBe ciencias
        estado.nombreDocente shouldBe ""
        estado.maxIntentos shouldBe ""
    }

    test("guardar escribe los parametros en la asignatura elegida") {
        val viewModel = crearViewModel()
        viewModel.iniciarParaAsignatura(ciencias)
        viewModel.onNombreDocenteChange("Luis Rojas")
        viewModel.onCodigoDocenteChange("DOC-300")
        viewModel.onMaxIntentosChange("2")
        viewModel.onFechaLimiteChange("2099-01-01")
        viewModel.onConfirmarParametrosChange(true)

        viewModel.validarYGuardar() shouldBe true

        io.mockk.verify {
            ConfiguracionEvaluacion.guardarParametros(any(), match { it.asignatura == ciencias && it.maxIntentos == 2 })
        }
    }

    fun llenarYGuardar(viewModel: TeacherFormViewModel) {
        viewModel.iniciarParaAsignatura(ciencias)
        viewModel.onNombreDocenteChange("Luis Rojas")
        viewModel.onCodigoDocenteChange("DOC-300")
        viewModel.onMaxIntentosChange("2")
        viewModel.onFechaLimiteChange("2099-01-01")
        viewModel.onConfirmarParametrosChange(true)
        viewModel.validarYGuardar()
    }

    test("guardar sin objetivos asignados avisa que el estudiante no vera la asignatura, y guarda igual") {
        every { ConfiguracionEvaluacion.obtenerObjetivosAsignados(any(), any()) } returns emptySet()
        val viewModel = crearViewModel()

        llenarYGuardar(viewModel)

        viewModel.uiState.value.isSuccess shouldBe true
        viewModel.uiState.value.avisoSinObjetivos shouldBe
            "Esta asignatura aún no tiene objetivos asignados; el estudiante no la verá todavía."
        io.mockk.verify { ConfiguracionEvaluacion.guardarParametros(any(), match { it.asignatura == ciencias }) }
    }

    test("guardar con objetivos asignados no muestra aviso") {
        every { ConfiguracionEvaluacion.obtenerObjetivosAsignados(any(), any()) } returns setOf(10)
        val viewModel = crearViewModel()

        llenarYGuardar(viewModel)

        viewModel.uiState.value.isSuccess shouldBe true
        viewModel.uiState.value.avisoSinObjetivos shouldBe null
    }

    test("limpiar el formulario conserva la asignatura elegida") {
        val viewModel = crearViewModel()
        viewModel.iniciarParaAsignatura(ciencias)
        viewModel.onNombreDocenteChange("Luis Rojas")

        viewModel.limpiarFormulario()

        viewModel.uiState.value.asignatura shouldBe ciencias
        viewModel.uiState.value.nombreDocente shouldBe ""
    }
})
