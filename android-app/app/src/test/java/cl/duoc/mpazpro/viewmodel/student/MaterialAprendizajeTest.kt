package cl.duoc.mpazpro.viewmodel.student

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaterialAprendizajeTest {
    @Test
    fun cienciasNaturalesTieneMaterialYSuBotonEstaHabilitado() {
        assertTrue(tieneMaterialDeAprendizaje(3))
        assertEquals("Material de aprendizaje", textoBotonMaterial(3))
    }

    @Test
    fun lasDemasAsignaturasTienenElBotonDeshabilitadoConAvisoProximamente() {
        listOf(1, 2, 4).forEach { id ->
            assertFalse(tieneMaterialDeAprendizaje(id))
            assertEquals("Material de aprendizaje: disponible próximamente", textoBotonMaterial(id))
        }
    }
}
