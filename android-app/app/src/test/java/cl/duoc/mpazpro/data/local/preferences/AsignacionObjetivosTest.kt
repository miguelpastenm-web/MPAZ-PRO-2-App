package cl.duoc.mpazpro.data.local.preferences

import android.content.Context
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

/**
 * Pruebas de la asignación de objetivos por asignatura.
 * SharedPreferences no existe en JVM: se simula con un mapa en memoria (PreferenciasEnMemoria).
 */
class AsignacionObjetivosTest : FunSpec({

    fun contextoConAlmacenEnMemoria(): Context = contextoConPreferenciasEnMemoria()

    test("lo guardado para una asignatura se lee de vuelta") {
        val contexto = contextoConAlmacenEnMemoria()

        ConfiguracionEvaluacion.guardarObjetivosAsignados(contexto, "Matemática", setOf(3, 5))

        ConfiguracionEvaluacion.obtenerObjetivosAsignados(contexto, "Matemática") shouldBe setOf(3, 5)
    }

    test("cada asignatura guarda su propio conjunto") {
        val contexto = contextoConAlmacenEnMemoria()

        ConfiguracionEvaluacion.guardarObjetivosAsignados(contexto, "Matemática", setOf(3))
        ConfiguracionEvaluacion.guardarObjetivosAsignados(contexto, "Ciencias Naturales", setOf(9))

        ConfiguracionEvaluacion.obtenerObjetivosAsignados(contexto, "Matemática") shouldBe setOf(3)
        ConfiguracionEvaluacion.obtenerObjetivosAsignados(contexto, "Ciencias Naturales") shouldBe setOf(9)
        ConfiguracionEvaluacion.obtenerObjetivosAsignados(contexto, "Lenguaje y Comunicación") shouldBe emptySet()
    }

    test("guardar de nuevo reemplaza la asignación anterior") {
        val contexto = contextoConAlmacenEnMemoria()

        ConfiguracionEvaluacion.guardarObjetivosAsignados(contexto, "Matemática", setOf(3, 5))
        ConfiguracionEvaluacion.guardarObjetivosAsignados(contexto, "Matemática", setOf(5))

        ConfiguracionEvaluacion.obtenerObjetivosAsignados(contexto, "Matemática") shouldBe setOf(5)
    }
})
