package cl.duoc.mpazpro.viewmodel.student

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import cl.duoc.mpazpro.data.local.preferences.PerfilEstudianteManager
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.unmockkAll
import java.nio.file.Files

/** Mensajes de estado del perfil: permisos de cámara, foto capturada o cancelada y edición de datos. */
class ProfileViewModelEstadosTest : FunSpec({

    val carpeta = Files.createTempDirectory("perfil").toFile()

    fun crear(): ProfileViewModel {
        val contexto = mockk<Context>(relaxed = true)
        every { contexto.filesDir } returns carpeta
        val aplicacion = mockk<Application>(relaxed = true)
        every { aplicacion.applicationContext } returns contexto
        return ProfileViewModel(aplicacion)
    }

    beforeTest {
        mockkObject(PerfilEstudianteManager)
        every { PerfilEstudianteManager.obtenerNombre(any()) } returns "Ana"
        every { PerfilEstudianteManager.obtenerApellido(any()) } returns "Mora"
        every { PerfilEstudianteManager.guardarPerfil(any(), any(), any()) } just runs
    }

    afterTest { unmockkAll() }

    test("carga el nombre y el apellido guardados") {
        val estado = crear().uiState.value

        estado.nombre shouldBe "Ana"
        estado.apellido shouldBe "Mora"
        estado.fotoBitmap shouldBe null
    }

    test("editar el apellido actualiza el estado") {
        val viewModel = crear()

        viewModel.onApellidoChange("Rojas")

        viewModel.uiState.value.apellido shouldBe "Rojas"
    }

    test("guardar sin nombre ni apellido usa el nombre generico en el mensaje") {
        val viewModel = crear()
        viewModel.onNombreChange("")
        viewModel.onApellidoChange("")

        viewModel.guardarPerfil()

        viewModel.uiState.value.mensajeEstado!! shouldContain "Estudiante"
        viewModel.uiState.value.esError shouldBe false
    }

    test("permiso de camara concedido invita a abrir la camara") {
        val viewModel = crear()

        viewModel.onPermisoResultado(true)

        viewModel.uiState.value.mensajeEstado!! shouldContain "concedido"
        viewModel.uiState.value.esError shouldBe false
    }

    test("permiso de camara denegado se informa como error") {
        val viewModel = crear()

        viewModel.onPermisoResultado(false)

        viewModel.uiState.value.mensajeEstado!! shouldContain "denegado"
        viewModel.uiState.value.esError shouldBe true
    }

    test("una captura cancelada solo informa y conserva la foto") {
        val viewModel = crear()

        viewModel.onFotoCapturada(null)

        viewModel.uiState.value.mensajeEstado!! shouldContain "cancelada"
        viewModel.uiState.value.fotoBitmap shouldBe null
    }

    test("una foto capturada se muestra y se guarda como avatar") {
        val foto = mockk<Bitmap>(relaxed = true)
        val viewModel = crear()

        viewModel.onFotoCapturada(foto)

        viewModel.uiState.value.fotoBitmap shouldBe foto
        viewModel.uiState.value.mensajeEstado!! shouldContain "capturada"
        viewModel.uiState.value.esError shouldBe false
    }
})
