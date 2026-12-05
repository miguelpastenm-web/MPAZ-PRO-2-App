package cl.duoc.mpazpro.viewmodel.student

import cl.duoc.mpazpro.data.model.Asignaturas

/** Id de Ciencias Naturales, la única asignatura con material de aprendizaje por ahora. */
private val ASIGNATURA_CON_MATERIAL = Asignaturas.todas.first { it.nombre == "Ciencias Naturales" }.id

const val TEXTO_MATERIAL = "Material de aprendizaje"
const val TEXTO_MATERIAL_PROXIMAMENTE = "Material de aprendizaje: disponible próximamente"

fun tieneMaterialDeAprendizaje(asignaturaId: Int): Boolean = asignaturaId == ASIGNATURA_CON_MATERIAL

fun textoBotonMaterial(asignaturaId: Int): String =
    if (tieneMaterialDeAprendizaje(asignaturaId)) TEXTO_MATERIAL else TEXTO_MATERIAL_PROXIMAMENTE
