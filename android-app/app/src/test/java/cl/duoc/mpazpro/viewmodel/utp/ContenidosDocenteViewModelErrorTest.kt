package cl.duoc.mpazpro.viewmodel.utp

import cl.duoc.mpazpro.data.remote.ContenidosApi
import cl.duoc.mpazpro.data.repository.ContenidosRemoteRepository
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** El error del listado no debe seguir visible al abrir un formulario nuevo. */
@OptIn(ExperimentalCoroutinesApi::class)
class ContenidosDocenteViewModelErrorTest {

    private val api = mockk<ContenidosApi>()

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun restaurar() {
        Dispatchers.resetMain()
    }

    @Test
    fun limpiarError_quitaElErrorDelListadoSinTocarLoDemas() {
        coEvery { api.listarObjetivos() } throws IOException("sin red")
        val viewModel = ContenidosDocenteViewModel(ContenidosRemoteRepository(api))
        viewModel.cargarObjetivos()
        assertNotNull(viewModel.estado.value.error)

        viewModel.limpiarError()

        assertNull(viewModel.estado.value.error)
        assertTrue(viewModel.estado.value.objetivos.isEmpty())
    }
}
