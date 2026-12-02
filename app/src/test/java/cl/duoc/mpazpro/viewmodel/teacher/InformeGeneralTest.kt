package cl.duoc.mpazpro.viewmodel.teacher

import cl.duoc.mpazpro.data.remote.dto.ObjetivoDto
import cl.duoc.mpazpro.data.remote.dto.ResultadoDto
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

/** Informe pedagógico general: cobertura, puntaje global y clasificación por regla simple. */
class InformeGeneralTest : FunSpec({

    // Catálogo: 1 y 2 de Lenguaje (1), 10 y 11 de Matemática (2), 20 de Ciencias (3).
    val catalogo = listOf(
        ObjetivoDto(1, 1, "LE02 OA 01", "Leer palabras", true),
        ObjetivoDto(2, 1, "LE02 OA 02", "Comprender textos", true),
        ObjetivoDto(10, 2, "MA02 OA 01", "Sumar", true),
        ObjetivoDto(11, 2, "MA02 OA 02", "Restar", true),
        ObjetivoDto(20, 3, "CN02 OA 01", "Partes de las plantas", true)
    )

    fun resultado(oaId: Int, puntaje: Int) = ResultadoDto(
        estudianteFicticioId = 1, oaId = oaId, puntaje = puntaje, intentosUsados = 1, fechaRegistro = 1L
    )

    // 1: 2 resultados, promedio 75 -> Logrado    2: 1 resultado -> En proceso
    // 10: 2 resultados, promedio 40 -> Refuerzo   11: 2 resultados, promedio 60 -> Logrado
    // 20: 3 resultados, promedio 50 -> Refuerzo
    val resultados = listOf(
        resultado(1, 70), resultado(1, 80),
        resultado(2, 100),
        resultado(10, 30), resultado(10, 50),
        resultado(11, 50), resultado(11, 70),
        resultado(20, 40), resultado(20, 50), resultado(20, 60)
    )

    test("cubre todas las asignaturas y ubica cada objetivo en la suya") {
        val informe = construirInforme(resultados, catalogo)

        informe.asignaturas.map { it.nombre } shouldBe
            listOf("Lenguaje y Comunicación", "Matemática", "Ciencias Naturales", "Historia y Geografía")
        informe.asignaturas[0].objetivos.map { it.codigo } shouldBe listOf("LE02 OA 01", "LE02 OA 02")
        informe.asignaturas[1].objetivos.map { it.codigo } shouldBe listOf("MA02 OA 01", "MA02 OA 02")
        informe.asignaturas[2].objetivos.map { it.codigo } shouldBe listOf("CN02 OA 01")
        informe.asignaturas[3].objetivos shouldBe emptyList()
    }

    test("cada objetivo muestra resultados registrados, promedio y estado") {
        val informe = construirInforme(resultados, catalogo)

        val matematica = informe.asignaturas[1].objetivos
        matematica[0].resultadosRegistrados shouldBe 2
        matematica[0].promedio shouldBe 40.0
        matematica[0].estado shouldBe EstadoRendimiento.REFUERZO
        informe.asignaturas[0].objetivos[1].estado shouldBe EstadoRendimiento.EN_PROCESO
    }

    test("el puntaje global es el promedio de todos los resultados") {
        val informe = construirInforme(resultados, catalogo)

        informe.totalResultados shouldBe 10
        informe.puntajeGlobal shouldBe 60.0 // (70+80+100+30+50+50+70+40+50+60) / 10
    }

    test("fortalezas son los objetivos logrados, con 60 de promedio incluido") {
        val informe = construirInforme(resultados, catalogo)

        informe.fortalezas shouldBe listOf(
            "Lenguaje y Comunicación · LE02 OA 01 – Leer palabras",
            "Matemática · MA02 OA 02 – Restar"
        )
    }

    test("areas de refuerzo son los objetivos con 2 o mas resultados no aprobados") {
        val informe = construirInforme(resultados, catalogo)

        informe.areasRefuerzo shouldBe listOf(
            "Matemática · MA02 OA 01 – Sumar",
            "Ciencias Naturales · CN02 OA 01 – Partes de las plantas"
        )
    }

    test("un objetivo con un solo resultado no es fortaleza ni refuerzo aunque el puntaje sea extremo") {
        val informe = construirInforme(listOf(resultado(1, 100), resultado(2, 0)), catalogo)

        informe.fortalezas shouldBe emptyList()
        informe.areasRefuerzo shouldBe emptyList()
    }

    test("el informe no depende de la asignatura elegida: incluye todas aunque solo una tenga resultados") {
        val soloMatematica = resultados.filter { it.oaId in listOf(10, 11) }

        val informe = construirInforme(soloMatematica, catalogo)

        informe.asignaturas.size shouldBe 4
        informe.asignaturas.filter { it.objetivos.isNotEmpty() }.map { it.nombre } shouldBe listOf("Matemática")
        // Lo mismo con otra asignatura: el resultado solo depende de los datos, no de una selección.
        construirInforme(resultados, catalogo) shouldBe construirInforme(resultados, catalogo)
    }

    test("un objetivo que ya no esta en el catalogo se agrupa aparte") {
        val informe = construirInforme(listOf(resultado(99, 80), resultado(99, 90)), catalogo)

        informe.asignaturas.last().nombre shouldBe "Otros objetivos"
        informe.asignaturas.last().objetivos.single().codigo shouldBe "OA 99"
    }

    test("sin resultados el puntaje global es 0 y no hay fortalezas ni refuerzo") {
        val informe = construirInforme(emptyList(), catalogo)

        informe.puntajeGlobal shouldBe 0.0
        informe.totalResultados shouldBe 0
        informe.fortalezas shouldBe emptyList()
        informe.areasRefuerzo shouldBe emptyList()
        informe.asignaturas.size shouldBe 4
    }
})
