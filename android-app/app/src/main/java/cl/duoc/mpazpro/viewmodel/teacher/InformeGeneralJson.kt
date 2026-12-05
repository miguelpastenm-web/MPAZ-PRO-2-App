package cl.duoc.mpazpro.viewmodel.teacher

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/** Convierte el informe general al JSON que se guarda o exporta. */
fun InformeGeneral.aJson(nombreEstudiante: String, curso: String, observacionDocente: String): String {
    val root = JSONObject()
    root.put("institucion", JSONObject().apply {
        put("escuela", "Escuela Escritora Marcela Paz")
        put("comuna", "San Bernardo")
        put("nivelEducativo", "Segundo Básico")
        put("curso", curso)
    })
    root.put("estudiante", JSONObject().apply {
        put("nombreCompleto", nombreEstudiante)
        put("curso", curso)
    })
    root.put("resumenGlobal", JSONObject().apply {
        put("puntajeGlobal", puntajeGlobal)
        put("escalaPorcentual", "0% a 100%")
        put("totalResultados", totalResultados)
        put("criterio", "Logrado: 2 o más resultados y promedio de 60 o más. " +
            "Refuerzo: 2 o más resultados y promedio menor a 60. En proceso: menos de 2 resultados.")
    })
    root.put("desglosePorAsignatura", JSONArray().apply {
        asignaturas.forEach { asignatura ->
            put(JSONObject().apply {
                put("asignatura", asignatura.nombre)
                put("objetivos", JSONArray().apply {
                    asignatura.objetivos.forEach { objetivo ->
                        put(JSONObject().apply {
                            put("codigoOA", objetivo.codigo)
                            put("descripcion", objetivo.descripcion)
                            put("resultadosRegistrados", objetivo.resultadosRegistrados)
                            put("promedio", objetivo.promedio)
                            put("estado", objetivo.estado.etiqueta)
                        })
                    }
                })
            })
        }
    })
    root.put("fortalezas", JSONArray(fortalezas))
    root.put("areasRefuerzo", JSONArray(areasRefuerzo))
    root.put("observacionDocente", observacionDocente)
    root.put("registroInstitucional", JSONObject().apply {
        put("sistema", "MPAZ PRO 2.0")
        put("tipoReporte", "Informe pedagógico general del estudiante")
        put("fechaEmision", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
    })
    return root.toString(2)
}
