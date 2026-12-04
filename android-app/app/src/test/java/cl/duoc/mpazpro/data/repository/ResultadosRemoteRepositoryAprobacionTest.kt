package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.remote.ResultadosApi
import cl.duoc.mpazpro.data.remote.dto.AprobacionDto
import cl.duoc.mpazpro.respuestaExitosa
import cl.duoc.mpazpro.respuestaFallida
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException

/** Pruebas de la consulta de aprobación: se mockea la API y se revisa el Result que entrega. */
class ResultadosRemoteRepositoryAprobacionTest : FunSpec({

    val api = mockk<ResultadosApi>()
    val repository = ResultadosRemoteRepository(api)
    val aprobacion = AprobacionDto(estudianteId = 1, oaId = 7, intentos = 2, promedio = 60.0, aprobado = true)

    test("aprobacion devuelve los datos cuando el servidor responde 200") {
        coEvery { api.aprobacion(1, 7) } returns respuestaExitosa(aprobacion)

        val resultado = repository.aprobacion(1, 7)

        resultado.isSuccess shouldBe true
        resultado.getOrNull() shouldBe aprobacion
        coVerify(exactly = 1) { api.aprobacion(1, 7) }
    }

    test("aprobacion entrega un fallo con el codigo cuando el servidor responde 400") {
        coEvery { api.aprobacion(0, 7) } returns respuestaFallida<AprobacionDto>(400)

        val resultado = repository.aprobacion(0, 7)

        resultado.isFailure shouldBe true
        resultado.exceptionOrNull()?.message shouldContain "400"
    }

    test("aprobacion entrega un fallo legible cuando el servidor esta apagado") {
        coEvery { api.aprobacion(1, 7) } throws IOException("sin red")

        val resultado = repository.aprobacion(1, 7)

        resultado.isFailure shouldBe true
        resultado.exceptionOrNull()?.message shouldContain "ms-resultados"
    }
})
