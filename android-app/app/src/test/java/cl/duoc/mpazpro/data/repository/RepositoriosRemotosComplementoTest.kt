package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.remote.ContenidosApi
import cl.duoc.mpazpro.data.remote.DogCeoApi
import cl.duoc.mpazpro.data.remote.ResultadosApi
import cl.duoc.mpazpro.data.remote.dto.AprobacionDto
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

/** Ramas de éxito y error de los repositorios remotos, con la API simulada. */
class RepositoriosRemotosComplementoTest {

    private fun <T> errorHttp(codigo: Int, cuerpo: String): Response<T> =
        Response.error(codigo, ResponseBody.create(MediaType.get("application/json"), cuerpo))

    @Test
    fun constructoresPorDefectoCreanElClienteRetrofit() {
        assertNotNull(ContenidosRemoteRepository())
        assertNotNull(ResultadosRemoteRepository())
        assertNotNull(DogCeoRepository())
    }

    @Test
    fun contenidos_unErrorDeServidorUsaElMensajeGenerico() = runBlocking {
        val api = mockk<ContenidosApi>()
        coEvery { api.listarObjetivos() } returns errorHttp(500, """{"mensaje":"detalle interno"}""")

        val error = ContenidosRemoteRepository(api).listarObjetivos().exceptionOrNull()

        assertEquals("Error de ms-contenidos. (HTTP 500)", error?.message)
    }

    @Test
    fun contenidos_unaExcepcionInesperadaSeInformaComoRespuestaInvalida() = runBlocking {
        val api = mockk<ContenidosApi>()
        coEvery { api.listarObjetivos() } throws IllegalArgumentException("json roto")

        val error = ContenidosRemoteRepository(api).listarObjetivos().exceptionOrNull()

        assertEquals("Respuesta inválida de ms-contenidos.", error?.message)
    }

    @Test
    fun contenidos_ConservaElDetalleDelServidorEnUn400() = runBlocking {
        val api = mockk<ContenidosApi>()
        coEvery { api.listarObjetivos() } returns errorHttp(400, """{"mensaje":"Código duplicado"}""")

        val error = ContenidosRemoteRepository(api).listarObjetivos().exceptionOrNull()

        assertEquals("Código duplicado (HTTP 400)", error?.message)
    }

    @Test
    fun resultados_listaYAprobacionDevuelvenElCuerpo() = runBlocking {
        val api = mockk<ResultadosApi>()
        val aprobacion = AprobacionDto(1, 2, 3, 70.0, true)
        coEvery { api.listar(1, 2) } returns Response.success(emptyList())
        coEvery { api.aprobacion(1, 2) } returns Response.success(aprobacion)
        val repositorio = ResultadosRemoteRepository(api)

        assertEquals(emptyList<Any>(), repositorio.listar(1, 2).getOrNull())
        assertEquals(aprobacion, repositorio.aprobacion(1, 2).getOrNull())
    }

    @Test
    fun resultados_mapeaLosCodigosHttpYLaFaltaDeConexion() = runBlocking {
        val api = mockk<ResultadosApi>()
        coEvery { api.listar(null, null) } returns errorHttp(404, "{}")
        coEvery { api.aprobacion(1, 2) } returns errorHttp(400, "{}")
        coEvery { api.obtener(9) } returns errorHttp(500, "{}")
        coEvery { api.eliminar(9) } throws java.io.IOException("apagado")
        val repositorio = ResultadosRemoteRepository(api)

        assertTrue(repositorio.listar().exceptionOrNull()!!.message!!.contains("404"))
        assertTrue(repositorio.aprobacion(1, 2).exceptionOrNull()!!.message!!.contains("400"))
        assertTrue(repositorio.obtener(9).exceptionOrNull()!!.message!!.contains("500"))
        assertTrue(repositorio.eliminar(9).exceptionOrNull()!!.message!!.contains("No se pudo conectar"))
    }

    @Test
    fun dogCeo_unaFalloDeLaApiDevuelveFalla() = runBlocking {
        val api = mockk<DogCeoApi>()
        coEvery { api.obtenerFotoAleatoria() } throws java.io.IOException("sin red")

        assertTrue(DogCeoRepository(api).obtenerFoto().isFailure)
    }
}
