package cl.duoc.mpazpro.data.local.preferences

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

/** Los parámetros de evaluación se guardan por asignatura: guardar una no cambia las otras. */
class ParametrosPorAsignaturaTest : FunSpec({

    fun config(asignatura: String, intentos: Int, docente: String) = EvaluacionConfig(
        asignatura = asignatura,
        docente = docente,
        codigoDocente = "DOC-101",
        maxIntentos = intentos,
        fechaLimite = "2030-01-01",
        permitirPistas = true
    )

    test("guardar una asignatura deja las demás sin configurar") {
        val contexto = contextoConPreferenciasEnMemoria()

        ConfiguracionEvaluacion.guardarParametros(contexto, config("Matemática", 3, "Marta Soto"))

        ConfiguracionEvaluacion.obtenerParametros(contexto, "Matemática")?.maxIntentos shouldBe 3
        ConfiguracionEvaluacion.obtenerParametros(contexto, "Lenguaje y Comunicación") shouldBe null
        ConfiguracionEvaluacion.obtenerParametros(contexto, "Ciencias Naturales") shouldBe null
    }

    test("guardar en una asignatura no modifica lo ya guardado en otra") {
        val contexto = contextoConPreferenciasEnMemoria()
        ConfiguracionEvaluacion.guardarParametros(contexto, config("Matemática", 3, "Marta Soto"))

        ConfiguracionEvaluacion.guardarParametros(contexto, config("Ciencias Naturales", 5, "Luis Rojas"))

        val matematica = ConfiguracionEvaluacion.obtenerParametros(contexto, "Matemática")
        matematica?.maxIntentos shouldBe 3
        matematica?.docente shouldBe "Marta Soto"
        val ciencias = ConfiguracionEvaluacion.obtenerParametros(contexto, "Ciencias Naturales")
        ciencias?.maxIntentos shouldBe 5
        ciencias?.docente shouldBe "Luis Rojas"
    }

    test("la asignación de objetivos de una asignatura no afecta sus parámetros ni los de otra") {
        val contexto = contextoConPreferenciasEnMemoria()
        ConfiguracionEvaluacion.guardarParametros(contexto, config("Matemática", 3, "Marta Soto"))

        ConfiguracionEvaluacion.guardarObjetivosAsignados(contexto, "Matemática", setOf(10))

        ConfiguracionEvaluacion.obtenerParametros(contexto, "Matemática")?.maxIntentos shouldBe 3
        ConfiguracionEvaluacion.obtenerObjetivosAsignados(contexto, "Ciencias Naturales") shouldBe emptySet()
    }
})
