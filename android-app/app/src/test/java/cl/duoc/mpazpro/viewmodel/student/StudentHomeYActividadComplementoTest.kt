package cl.duoc.mpazpro.viewmodel.student

import android.app.Application
import cl.duoc.mpazpro.data.local.preferences.ConfiguracionEvaluacion
import cl.duoc.mpazpro.data.local.preferences.EvaluacionConfig
import cl.duoc.mpazpro.data.local.preferences.PerfilEstudianteManager
import cl.duoc.mpazpro.data.repository.AppRepository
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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** Parámetros del docente visibles para el estudiante y utilidades de nombres de asignatura. */
@OptIn(ExperimentalCoroutinesApi::class)
class StudentHomeYActividadComplementoTest {

    private val repository = mockk<AppRepository>(relaxed = true)
    private val matematica = EvaluacionConfig("Matemática", "Marta Soto", "DOC-101", 3, "2030-01-01", true)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(PerfilEstudianteManager)
        mockkObject(ConfiguracionEvaluacion)
        every { PerfilEstudianteManager.hayPerfilGuardado(any()) } returns true
        every { PerfilEstudianteManager.obtenerNombreCompleto(any()) } returns "Ana Mora"
        every { PerfilEstudianteManager.obtenerCurso(any()) } returns "2.° Básico"
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns null
        every { ConfiguracionEvaluacion.obtenerParametros(any(), "Matemática") } returns matematica
        coEvery { repository.contarIntentos(any(), any()) } returns 0
    }

    @After
    fun restaurar() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun elInicioExponeSoloLosParametrosDeLasAsignaturasConfiguradas() {
        val viewModel = StudentHomeViewModel(mockk<Application>(relaxed = true), repository)

        val config = viewModel.obtenerConfiguracion("Matemática")!!
        assertEquals("Marta Soto", config.docente)
        assertEquals("DOC-101", config.codigoDocente)
        assertEquals(3, config.maxIntentos)
        assertEquals("2030-01-01", config.fechaLimite)
        assertNull(viewModel.obtenerConfiguracion("Ciencias Naturales"))
    }

    @Test
    fun sinConexionALaBaseLosIntentosQuedanVaciosSinFallar() {
        coEvery { repository.contarIntentos(any(), any()) } throws IllegalStateException("sin base")

        val viewModel = StudentHomeViewModel(mockk<Application>(relaxed = true), repository)

        assertEquals(emptyMap<Int, Int>(), viewModel.uiState.value.intentosUsados)
        assertNotNull(viewModel.uiState.value.configuraciones)
    }

    @Test
    fun laActividadTraduceElObjetivoAsuAsignatura() {
        val viewModel = StudentActivityViewModel(mockk<Application>(relaxed = true), repository)

        assertEquals("Lenguaje y Comunicación", viewModel.obtenerNombreAsignatura(1))
        assertEquals("Matemática", viewModel.obtenerNombreAsignatura(2))
        assertEquals("Ciencias Naturales", viewModel.obtenerNombreAsignatura(3))
        assertEquals("Historia y Geografía", viewModel.obtenerNombreAsignatura(4))
        assertEquals("Asignatura desconocida", viewModel.obtenerNombreAsignatura(99))
    }

    @Test
    fun laActividadLeeLosParametrosDeLaMateriaOdevuelveNull() {
        val viewModel = StudentActivityViewModel(mockk<Application>(relaxed = true), repository)

        val config = viewModel.obtenerConfiguracionMateria("Matemática")!!
        assertEquals("Marta Soto", config.docente)
        assertEquals(3, config.maxIntentos)
        assertNull(viewModel.obtenerConfiguracionMateria("Historia y Geografía"))
    }
}
