package cl.duoc.mpazpro.viewmodel.teacher

import cl.duoc.mpazpro.data.remote.dto.ObjetivoDto
import cl.duoc.mpazpro.data.remote.dto.ResultadoDto
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pruebas del JSON del informe general. Se parsea el texto generado para comprobar
 * que es JSON válido y que contiene cada sección del informe.
 */
class InformeGeneralJsonTest : FunSpec({

    val catalogo = listOf(
        ObjetivoDto(1, 1, "LE02 OA 01", "Leer palabras", true),
        ObjetivoDto(10, 2, "MA02 OA 01", "Sumar", true),
        ObjetivoDto(11, 2, "MA02 OA 02", "Restar", true)
    )

    fun resultado(oaId: Int, puntaje: Int) = ResultadoDto(
        estudianteFicticioId = 1, oaId = oaId, puntaje = puntaje, intentosUsados = 1, fechaRegistro = 1L
    )

    // OA 1: 2 resultados, promedio 75 -> Logrado. OA 10: 2 resultados, promedio 40 -> Refuerzo.
    // OA 11: 1 resultado -> En proceso.
    val resultados = listOf(
        resultado(1, 70), resultado(1, 80),
        resultado(10, 30), resultado(10, 50),
        resultado(11, 90)
    )
    val informe = construirInforme(resultados, catalogo)

    fun generar(observacion: String = "Buen avance", base: InformeGeneral = informe) =
        JSONObject(base.aJson("Ana Mora", "2.° Básico", observacion))

    fun JSONArray.textos() = (0 until length()).map { getString(it) }

    test("contiene el puntaje global y el total de resultados") {
        val resumen = generar().getJSONObject("resumenGlobal")

        resumen.getDouble("puntajeGlobal") shouldBe informe.puntajeGlobal
        resumen.getDouble("puntajeGlobal") shouldBe 64.0 // (70+80+30+50+90) / 5 = 320 / 5
        resumen.getInt("totalResultados") shouldBe 5
    }

    test("contiene al estudiante y el curso") {
        val json = generar()

        json.getJSONObject("estudiante").getString("nombreCompleto") shouldBe "Ana Mora"
        json.getJSONObject("estudiante").getString("curso") shouldBe "2.° Básico"
        json.getJSONObject("institucion").getString("curso") shouldBe "2.° Básico"
    }

    test("contiene las 4 asignaturas con sus objetivos, resultados, promedio y estado") {
        val asignaturas = generar().getJSONArray("desglosePorAsignatura")

        (0 until asignaturas.length()).map { asignaturas.getJSONObject(it).getString("asignatura") } shouldBe
            listOf("Lenguaje y Comunicación", "Matemática", "Ciencias Naturales", "Historia y Geografía")

        val matematica = asignaturas.getJSONObject(1).getJSONArray("objetivos")
        matematica.length() shouldBe 2
        val sumar = matematica.getJSONObject(0)
        sumar.getString("codigoOA") shouldBe "MA02 OA 01"
        sumar.getString("descripcion") shouldBe "Sumar"
        sumar.getInt("resultadosRegistrados") shouldBe 2
        sumar.getDouble("promedio") shouldBe 40.0
        sumar.getString("estado") shouldBe "Refuerzo"
        matematica.getJSONObject(1).getString("estado") shouldBe "En proceso (aún sin resultados suficientes)"
        asignaturas.getJSONObject(0).getJSONArray("objetivos").getJSONObject(0).getString("estado") shouldBe "Logrado"
        asignaturas.getJSONObject(3).getJSONArray("objetivos").length() shouldBe 0
    }

    test("contiene las fortalezas y las areas de refuerzo") {
        val json = generar()

        json.getJSONArray("fortalezas").textos() shouldBe
            listOf("Lenguaje y Comunicación · LE02 OA 01 – Leer palabras")
        json.getJSONArray("areasRefuerzo").textos() shouldBe
            listOf("Matemática · MA02 OA 01 – Sumar")
    }

    test("contiene la observacion del docente") {
        generar("Debe reforzar las sumas").getString("observacionDocente") shouldBe "Debe reforzar las sumas"
    }

    test("con la observacion vacia el JSON es valido y el campo queda vacio") {
        val json = generar("")

        json.has("observacionDocente") shouldBe true
        json.getString("observacionDocente") shouldBe ""
        json.getJSONArray("desglosePorAsignatura").length() shouldBe 4
    }

    test("con tildes, enie, comillas y barras el JSON sigue siendo valido y conserva el texto") {
        val observacion = "Muy \"bien\": ñandú, canción y Pérez\\Soto / línea\nnueva\ttab"

        generar(observacion).getString("observacionDocente") shouldBe observacion
    }

    test("las comillas y tildes en los datos de los objetivos tambien se conservan") {
        val catalogoEspecial = listOf(ObjetivoDto(1, 1, "LE02 OA 01", "Leer \"palabras\" con acentuación", true))
        val informeEspecial = construirInforme(listOf(resultado(1, 80), resultado(1, 90)), catalogoEspecial)

        val json = JSONObject(informeEspecial.aJson("María Núñez \"Mari\"", "2.° Básico", ""))

        json.getJSONObject("estudiante").getString("nombreCompleto") shouldBe "María Núñez \"Mari\""
        json.getJSONArray("fortalezas").textos() shouldBe
            listOf("Lenguaje y Comunicación · LE02 OA 01 – Leer \"palabras\" con acentuación")
    }

    test("un informe sin resultados genera un JSON valido con listas vacias") {
        val json = generar(base = construirInforme(emptyList(), catalogo))

        json.getJSONObject("resumenGlobal").getDouble("puntajeGlobal") shouldBe 0.0
        json.getJSONObject("resumenGlobal").getInt("totalResultados") shouldBe 0
        json.getJSONArray("fortalezas").length() shouldBe 0
        json.getJSONArray("areasRefuerzo").length() shouldBe 0
    }
})
