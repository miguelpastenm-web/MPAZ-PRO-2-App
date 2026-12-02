package cl.duoc.mpazpro.viewmodel.utp

import cl.duoc.mpazpro.data.remote.dto.ActividadRequest
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

/** Validación del formulario de objetivos y mensajes simples para la UTP. */
class ObjetivoFormularioTest : FunSpec({

    test("un formulario vacío no es válido y señala ambos campos") {
        val errores = validarObjetivo("", "")

        errores.esValido shouldBe false
        errores.codigo shouldBe "El código es obligatorio"
        errores.descripcion shouldBe "La descripción es obligatoria"
    }

    test("solo espacios cuenta como vacío") {
        validarObjetivo("   ", "  ").esValido shouldBe false
    }

    test("con código y descripción el formulario es válido") {
        validarObjetivo("LE02 OA 01", "Leer palabras sencillas").esValido shouldBe true
    }

    test("falta solo uno de los campos y se marca ese") {
        val errores = validarObjetivo("LE02 OA 01", "")

        errores.codigo shouldBe null
        errores.descripcion shouldBe "La descripción es obligatoria"
    }

    test("una actividad sin pregunta no se puede guardar") {
        val completa = ActividadRequest(1, "Sumas", "opcion", "¿2+2?", "4", "", "", "")

        actividadValida(completa) shouldBe true
        actividadValida(completa.copy(pregunta = "")) shouldBe false
        actividadValida(completa.copy(respuestaCorrecta = " ")) shouldBe false
    }

    test("la descripción larga se acorta y la corta queda igual") {
        descripcionCorta("Sumar") shouldBe "Sumar"
        descripcionCorta("a".repeat(100)).length shouldBe 61
        descripcionCorta("a".repeat(100)).endsWith("…") shouldBe true
    }

    test("los errores de conexión se muestran sin nombres técnicos") {
        mensajeAmigable("No se pudo conectar con ms-contenidos.") shouldBe "No se pudo conectar. Intenta de nuevo."
    }

    test("los mensajes no muestran el código HTTP") {
        mensajeAmigable("Revisa los datos ingresados. (HTTP 400)") shouldBe "Revisa los datos ingresados."
        mensajeAmigable("El objetivo tiene actividades (HTTP 400)") shouldBe "El objetivo tiene actividades"
        mensajeAmigable("Error de ms-contenidos. (HTTP 500)") shouldBe "No se pudo completar la operación. Intenta de nuevo."
    }
})
