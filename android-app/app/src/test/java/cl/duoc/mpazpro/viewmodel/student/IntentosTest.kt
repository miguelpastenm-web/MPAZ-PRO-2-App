package cl.duoc.mpazpro.viewmodel.student

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

/** Textos de intentos que ve el estudiante: siempre cantidades, nunca puntajes ni promedios. */
class IntentosTest : FunSpec({

    test("el intento actual es los ya registrados mas uno") {
        textoIntentoActual(usados = 0, maximo = 3) shouldBe "Intento 1 de 3"
        textoIntentoActual(usados = 1, maximo = 3) shouldBe "Intento 2 de 3"
        textoIntentoActual(usados = 2, maximo = 3) shouldBe "Intento 3 de 3"
    }

    test("los intentos usados se muestran como K de M") {
        textoIntentosUsados(usados = 0, maximo = 3) shouldBe "Intentos usados: 0 de 3"
        textoIntentosUsados(usados = 2, maximo = 3) shouldBe "Intentos usados: 2 de 3"
    }

    test("los intentos usados nunca superan el maximo del docente") {
        textoIntentosUsados(usados = 5, maximo = 3) shouldBe "Intentos usados: 3 de 3"
        textoIntentosUsados(usados = -1, maximo = 3) shouldBe "Intentos usados: 0 de 3"
    }

    test("si el docente baja el maximo por debajo de los usados se muestra max de max") {
        textoIntentosUsados(usados = 3, maximo = 2) shouldBe "Intentos usados: 2 de 2"
    }

    test("IntentoActual arma su texto con los intentos previos y el maximo") {
        IntentoActual(usados = 1, maximo = 4).texto shouldBe "Intento 2 de 4"
    }

    test("el intento que ve el estudiante no tiene promedio ni puntaje") {
        val campos = IntentoActual::class.java.declaredFields.map { it.name.lowercase() }

        listOf("promedio", "puntaje", "aprobacion").forEach { palabra ->
            campos.none { it.contains(palabra) } shouldBe true
        }
    }
})
