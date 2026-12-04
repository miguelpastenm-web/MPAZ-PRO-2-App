package cl.duoc.mpazpro.viewmodel.student

import android.app.Application
import cl.duoc.mpazpro.data.local.preferences.PerfilEstudianteManager
import cl.duoc.mpazpro.data.local.preferences.contextoConPreferenciasEnMemoria
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.unmockkAll
import io.mockk.verify

/** El curso del estudiante es fijo ("2.° Básico") y no se puede editar. */
class ProfileViewModelTest : FunSpec({

    beforeTest {
        mockkObject(PerfilEstudianteManager)
        every { PerfilEstudianteManager.obtenerNombre(any()) } returns "Ana"
        every { PerfilEstudianteManager.obtenerApellido(any()) } returns "Mora"
        every { PerfilEstudianteManager.guardarPerfil(any(), any(), any()) } just runs
    }

    afterTest { unmockkAll() }

    fun crearViewModel() = ProfileViewModel(mockk<Application>(relaxed = true))

    test("el perfil muestra siempre el curso fijo") {
        crearViewModel().uiState.value.curso shouldBe "2.° Básico"
    }

    test("el ViewModel no ofrece ninguna operacion para cambiar el curso") {
        val metodos = ProfileViewModel::class.java.methods.map { it.name.lowercase() }

        metodos.none { it.contains("curso") } shouldBe true
    }

    test("guardar el perfil solo envia nombre y apellido") {
        val viewModel = crearViewModel()
        viewModel.onNombreChange("Luis")

        viewModel.guardarPerfil()

        verify { PerfilEstudianteManager.guardarPerfil(any(), "Luis", "Mora") }
        viewModel.uiState.value.curso shouldBe "2.° Básico"
    }

    test("el curso guardado en una instalacion anterior se ignora") {
        io.mockk.unmockkAll()
        val contexto = contextoConPreferenciasEnMemoria()

        PerfilEstudianteManager.obtenerCurso(contexto) shouldBe "2.° Básico"
    }
})
