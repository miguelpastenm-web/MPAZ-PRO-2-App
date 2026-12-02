package cl.duoc.mpazpro.viewmodel.teacher

import cl.duoc.mpazpro.data.remote.dto.AprobacionDto
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

/** Estado del objetivo para el docente según intentos y aprobación. */
class EstadoRendimientoTest : FunSpec({

    fun aprobacion(intentos: Int, promedio: Double, aprobado: Boolean) =
        AprobacionDto(1, 10, intentos, promedio, aprobado)

    test("sin respuesta de ms-resultados no hay datos") {
        estadoRendimiento(null) shouldBe EstadoRendimiento.SIN_DATOS
    }

    test("sin intentos queda en proceso") {
        estadoRendimiento(aprobacion(0, 0.0, false)) shouldBe EstadoRendimiento.EN_PROCESO
    }

    test("un resultado con buen promedio sigue en proceso y no se llama Refuerzo") {
        val estado = estadoRendimiento(aprobacion(1, 80.0, false))

        estado shouldBe EstadoRendimiento.EN_PROCESO
        estado.etiqueta shouldBe "En proceso (aún sin resultados suficientes)"
    }

    test("con menos de 2 resultados la etiqueta explica que aun no hay resultados suficientes") {
        estadoRendimiento(aprobacion(0, 0.0, false)).etiqueta shouldBe "En proceso (aún sin resultados suficientes)"
        estadoRendimiento(aprobacion(1, 90.0, true)).etiqueta shouldBe "En proceso (aún sin resultados suficientes)"
    }

    test("con 2 intentos y aprobado esta logrado") {
        estadoRendimiento(aprobacion(2, 75.0, true)) shouldBe EstadoRendimiento.LOGRADO
    }

    test("con 2 o mas intentos y no aprobado necesita refuerzo") {
        estadoRendimiento(aprobacion(2, 40.0, false)) shouldBe EstadoRendimiento.REFUERZO
        estadoRendimiento(aprobacion(4, 55.0, false)) shouldBe EstadoRendimiento.REFUERZO
    }
})
