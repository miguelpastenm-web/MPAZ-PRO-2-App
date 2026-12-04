package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.local.database.AppDatabase
import cl.duoc.mpazpro.data.local.database.dao.ActividadDao
import cl.duoc.mpazpro.data.local.database.dao.DocenteDao
import cl.duoc.mpazpro.data.local.database.dao.ObjetivoAprendizajeDao
import cl.duoc.mpazpro.data.local.database.dao.ResultadoPruebaDao
import cl.duoc.mpazpro.data.local.database.entities.ActividadEntity
import cl.duoc.mpazpro.data.local.database.entities.DocenteEntity
import cl.duoc.mpazpro.data.local.database.entities.ObjetivoAprendizajeEntity
import cl.duoc.mpazpro.data.local.database.entities.ResultadoPruebaEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** Verifica que el repositorio delegue en cada DAO sin alterar los datos. */
class AppRepositoryTest {
    private val docenteDao = mockk<DocenteDao>(relaxed = true)
    private val objetivoDao = mockk<ObjetivoAprendizajeDao>(relaxed = true)
    private val actividadDao = mockk<ActividadDao>(relaxed = true)
    private val resultadoDao = mockk<ResultadoPruebaDao>(relaxed = true)
    private val database = mockk<AppDatabase> {
        every { docenteDao() } returns docenteDao
        every { objetivoAprendizajeDao() } returns objetivoDao
        every { actividadDao() } returns actividadDao
        every { resultadoPruebaDao() } returns resultadoDao
    }
    private val repositorio = AppRepository(database)

    private val docente = mockk<DocenteEntity>()
    private val objetivo = mockk<ObjetivoAprendizajeEntity>()
    private val actividad = mockk<ActividadEntity>()
    private val resultado = mockk<ResultadoPruebaEntity>()

    @Test
    fun docentes_delegaEnElDao() = runBlocking {
        val lista = flowOf(listOf(docente))
        every { docenteDao.obtenerTodos() } returns lista

        assertEquals(lista, repositorio.obtenerDocentes())
        repositorio.insertarDocente(docente)
        repositorio.actualizarDocente(docente)
        repositorio.eliminarDocente(docente)

        coVerify(exactly = 1) { docenteDao.insertar(docente) }
        coVerify(exactly = 1) { docenteDao.actualizar(docente) }
        coVerify(exactly = 1) { docenteDao.eliminar(docente) }
    }

    @Test
    fun objetivos_delegaEnElDao() = runBlocking {
        val lista = flowOf(listOf(objetivo))
        every { objetivoDao.obtenerTodos() } returns lista
        every { objetivoDao.obtenerPorAsignatura(3) } returns lista
        every { objetivoDao.obtenerAutorizados() } returns lista

        assertEquals(lista, repositorio.obtenerObjetivos())
        assertEquals(lista, repositorio.obtenerObjetivosPorAsignatura(3))
        assertEquals(lista, repositorio.obtenerObjetivosAutorizados())
        repositorio.insertarObjetivo(objetivo)
        repositorio.actualizarObjetivo(objetivo)
        repositorio.eliminarObjetivo(objetivo)

        verify(exactly = 1) { objetivoDao.obtenerPorAsignatura(3) }
        coVerify(exactly = 1) { objetivoDao.insertar(objetivo) }
        coVerify(exactly = 1) { objetivoDao.actualizar(objetivo) }
        coVerify(exactly = 1) { objetivoDao.eliminar(objetivo) }
    }

    @Test
    fun actividades_delegaEnElDao() = runBlocking {
        val lista = flowOf(listOf(actividad))
        every { actividadDao.obtenerTodas() } returns lista
        every { actividadDao.obtenerPorObjetivo(7) } returns lista

        assertEquals(lista, repositorio.obtenerActividades())
        assertEquals(lista, repositorio.obtenerActividadesPorObjetivo(7))
        repositorio.insertarActividad(actividad)
        repositorio.actualizarActividad(actividad)
        repositorio.eliminarActividad(actividad)

        verify(exactly = 1) { actividadDao.obtenerPorObjetivo(7) }
        coVerify(exactly = 1) { actividadDao.insertar(actividad) }
        coVerify(exactly = 1) { actividadDao.actualizar(actividad) }
        coVerify(exactly = 1) { actividadDao.eliminar(actividad) }
    }

    @Test
    fun resultados_delegaEnElDao() = runBlocking {
        val lista = flowOf(listOf(resultado))
        every { resultadoDao.obtenerTodos() } returns lista
        every { resultadoDao.obtenerPorEstudiante(1) } returns lista
        every { resultadoDao.obtenerHistorial() } returns lista
        coEvery { resultadoDao.contarIntentos(1, 9) } returns 4

        assertEquals(lista, repositorio.obtenerResultados())
        assertEquals(lista, repositorio.obtenerResultadosPorEstudiante(1))
        assertEquals(lista, repositorio.obtenerHistorialResultados())
        assertEquals(4, repositorio.contarIntentos(1, 9))
        repositorio.insertarResultado(resultado)
        repositorio.insertarResultados(listOf(resultado))
        repositorio.actualizarResultado(resultado)
        repositorio.eliminarResultado(resultado)
        repositorio.borrarTodosLosResultados()

        coVerify(exactly = 1) { resultadoDao.insertar(resultado) }
        coVerify(exactly = 1) { resultadoDao.insertarTodos(listOf(resultado)) }
        coVerify(exactly = 1) { resultadoDao.actualizar(resultado) }
        coVerify(exactly = 1) { resultadoDao.eliminar(resultado) }
        coVerify(exactly = 1) { resultadoDao.borrarTodos() }
    }
}
