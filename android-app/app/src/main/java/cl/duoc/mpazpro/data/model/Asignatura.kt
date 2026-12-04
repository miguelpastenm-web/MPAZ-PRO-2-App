package cl.duoc.mpazpro.data.model

/** Asignatura de 2.° Básico. El id coincide con el asignaturaId que guarda ms-contenidos. */
data class Asignatura(val id: Int, val nombre: String)

object Asignaturas {
    val todas = listOf(
        Asignatura(1, "Lenguaje y Comunicación"),
        Asignatura(2, "Matemática"),
        Asignatura(3, "Ciencias Naturales"),
        Asignatura(4, "Historia y Geografía")
    )

    fun nombreDe(id: Int): String = todas.firstOrNull { it.id == id }?.nombre ?: "Asignatura desconocida"
}
