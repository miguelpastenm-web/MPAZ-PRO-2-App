package cl.duoc.mpazpro.viewmodel.teacher

import android.app.Application
import android.net.Uri
import cl.duoc.mpazpro.data.local.database.AppDatabase
import cl.duoc.mpazpro.data.local.database.dao.ResultadoPruebaDao
import cl.duoc.mpazpro.data.local.preferences.PerfilEstudianteManager
import cl.duoc.mpazpro.data.local.storage.ReportStorageManager
import cl.duoc.mpazpro.data.repository.ContenidosRemoteRepository
import cl.duoc.mpazpro.data.repository.ResultadosRemoteRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/** Carga del informe general, estados de error y exportación del reporte del docente. */
@OptIn(ExperimentalCoroutinesApi::class)
class ExportReportViewModelTest : FunSpec({

    val contenidos = mockk<ContenidosRemoteRepository>()
    val resultadosRemotos = mockk<ResultadosRemoteRepository>()
    val resultadoDao = mockk<ResultadoPruebaDao>(relaxed = true)

    fun crear(): ExportReportViewModel =
        ExportReportViewModel(mockk<Application>(relaxed = true), contenidos, resultadosRemotos)

    fun informeDisponible() {
        coEvery { resultadosRemotos.listar(any(), any()) } returns Result.success(emptyList())
        coEvery { contenidos.listarObjetivos() } returns Result.success(emptyList())
    }

    beforeTest {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val database = mockk<AppDatabase>(relaxed = true)
        every { database.resultadoPruebaDao() } returns resultadoDao
        every { resultadoDao.obtenerTodos() } returns flowOf(emptyList())
        mockkObject(AppDatabase.Companion)
        every { AppDatabase.getDatabase(any()) } returns database
        mockkObject(PerfilEstudianteManager)
        every { PerfilEstudianteManager.obtenerNombreCompleto(any()) } returns "Ana Mora"
        every { PerfilEstudianteManager.obtenerCurso(any()) } returns "2.° Básico"
        mockkObject(ReportStorageManager)
    }

    afterTest {
        Dispatchers.resetMain()
        unmockkAll()
    }

    test("al iniciar toma el nombre y el curso del perfil y carga el informe") {
        informeDisponible()

        val viewModel = crear()

        viewModel.uiState.value.nombreEstudiante shouldBe "Ana Mora"
        viewModel.uiState.value.cursoEstudiante shouldBe "2.° Básico"
        viewModel.informe.value.shouldBeInstanceOf<InformeUiState.Exito>()
    }

    test("si fallan los resultados muestra el error del servicio") {
        coEvery { resultadosRemotos.listar(any(), any()) } returns Result.failure(Exception("sin ms-resultados"))
        coEvery { contenidos.listarObjetivos() } returns Result.success(emptyList())

        (crear().informe.value as InformeUiState.Error).mensaje shouldBe "sin ms-resultados"
    }

    test("si falla el catalogo muestra el error y usa un texto por defecto sin mensaje") {
        coEvery { resultadosRemotos.listar(any(), any()) } returns Result.success(emptyList())
        coEvery { contenidos.listarObjetivos() } returns Result.failure(Exception())

        (crear().informe.value as InformeUiState.Error).mensaje shouldBe "Error desconocido"
    }

    test("cargarInforme reintenta y se recupera cuando el servicio vuelve") {
        coEvery { resultadosRemotos.listar(any(), any()) } returns Result.failure(Exception("caido"))
        coEvery { contenidos.listarObjetivos() } returns Result.success(emptyList())
        val viewModel = crear()
        viewModel.informe.value.shouldBeInstanceOf<InformeUiState.Error>()

        informeDisponible()
        viewModel.cargarInforme()

        viewModel.informe.value.shouldBeInstanceOf<InformeUiState.Exito>()
    }

    test("la observacion y el nombre del archivo se reflejan en el estado") {
        informeDisponible()
        val viewModel = crear()

        viewModel.onObservacionChange("Reforzar sumas")
        viewModel.onNombreArchivoChange("informe.json")

        viewModel.uiState.value.observacionDocente shouldBe "Reforzar sumas"
        viewModel.uiState.value.nombreArchivo shouldBe "informe.json"
    }

    test("generarReporte incluye la observacion y devuelve null si no hay informe") {
        informeDisponible()
        val viewModel = crear()
        viewModel.onObservacionChange("  Buen avance  ")
        viewModel.generarReporte()!! shouldContain "Buen avance"

        coEvery { resultadosRemotos.listar(any(), any()) } returns Result.failure(Exception("caido"))
        viewModel.cargarInforme()
        viewModel.generarReporte() shouldBe null
    }

    test("guardar en memoria interna informa el exito con la ruta") {
        informeDisponible()
        every { ReportStorageManager.guardarEnAlmacenamientoInterno(any(), any(), any()) } returns
            Result.success(File("/datos/informe.json"))
        val viewModel = crear()

        viewModel.guardarEnAlmacenamientoInterno()

        viewModel.uiState.value.esError shouldBe false
        viewModel.uiState.value.rutaFisicaReciente shouldBe File("/datos/informe.json").absolutePath
    }

    test("guardar en memoria interna informa el error de escritura") {
        informeDisponible()
        every { ReportStorageManager.guardarEnAlmacenamientoInterno(any(), any(), any()) } returns
            Result.failure(Exception("disco lleno"))
        val viewModel = crear()

        viewModel.guardarEnAlmacenamientoInterno()

        viewModel.uiState.value.esError shouldBe true
        viewModel.uiState.value.mensajeResultado!! shouldContain "disco lleno"
    }

    test("sin informe disponible avisa y no guarda ni exporta") {
        coEvery { resultadosRemotos.listar(any(), any()) } returns Result.failure(Exception("caido"))
        coEvery { contenidos.listarObjetivos() } returns Result.success(emptyList())
        val viewModel = crear()

        viewModel.guardarEnAlmacenamientoInterno()
        viewModel.uiState.value.esError shouldBe true
        viewModel.uiState.value.mensajeResultado!! shouldContain "aún no está disponible"

        viewModel.exportarConSAF(mockk<Uri>())
        viewModel.uiState.value.mensajeResultado!! shouldContain "aún no está disponible"
    }

    test("exportar con SAF informa exito o error segun el resultado") {
        informeDisponible()
        val uri = mockk<Uri>()
        every { uri.toString() } returns "content://informe"
        val viewModel = crear()

        every { ReportStorageManager.exportarConSAF(any(), any(), any()) } returns Result.success(true)
        viewModel.exportarConSAF(uri)
        viewModel.uiState.value.esError shouldBe false
        viewModel.uiState.value.rutaFisicaReciente shouldBe "content://informe"

        every { ReportStorageManager.exportarConSAF(any(), any(), any()) } returns Result.success(false)
        viewModel.exportarConSAF(uri)
        viewModel.uiState.value.esError shouldBe true
        viewModel.uiState.value.mensajeResultado!! shouldContain "SAF"
    }

    test("vaciar evaluaciones borra los resultados locales y lo informa") {
        informeDisponible()
        val viewModel = crear()

        viewModel.vaciarEvaluaciones()

        coVerify(exactly = 1) { resultadoDao.borrarTodos() }
        viewModel.uiState.value.esError shouldBe false
        viewModel.uiState.value.mensajeResultado!! shouldContain "vaciada"
    }
})
