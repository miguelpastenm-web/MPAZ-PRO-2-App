package cl.duoc.mpazpro.viewmodel.teacher

import cl.duoc.mpazpro.data.model.Asignaturas
import cl.duoc.mpazpro.data.remote.dto.AprobacionDto
import cl.duoc.mpazpro.data.remote.dto.ObjetivoDto
import cl.duoc.mpazpro.data.remote.dto.ResultadoDto

/** Rendimiento de un objetivo de aprendizaje con resultados. */
data class ObjetivoInforme(
    val oaId: Int,
    val codigo: String,
    val descripcion: String,
    val resultadosRegistrados: Int,
    val promedio: Double,
    val estado: EstadoRendimiento
)

data class AsignaturaInforme(val nombre: String, val objetivos: List<ObjetivoInforme>)

/**
 * Informe pedagógico general del estudiante: cubre todas las asignaturas,
 * sin depender de la que el docente eligió al entrar.
 */
data class InformeGeneral(
    val asignaturas: List<AsignaturaInforme>,
    val puntajeGlobal: Double,
    val totalResultados: Int,
    val fortalezas: List<String>,
    val areasRefuerzo: List<String>
)

private const val MINIMO_RESULTADOS = 2
private const val PROMEDIO_APROBACION = 60.0
private const val OTROS_OBJETIVOS = "Otros objetivos"

private fun redondear(valor: Double) = Math.round(valor * 10.0) / 10.0

/**
 * Arma el informe con una regla simple (la misma de /aprobacion): un objetivo con menos de 2
 * resultados está en proceso; con 2 o más, está logrado si el promedio es 60 o más y, si no,
 * necesita refuerzo. Fortalezas = objetivos logrados; áreas de refuerzo = objetivos con refuerzo.
 */
fun construirInforme(resultados: List<ResultadoDto>, objetivos: List<ObjetivoDto>): InformeGeneral {
    val catalogo = objetivos.associateBy { it.id }

    val porObjetivo = resultados.groupBy { it.oaId }.map { (oaId, lista) ->
        val promedio = lista.map { it.puntaje }.average()
        val aprobado = lista.size >= MINIMO_RESULTADOS && promedio >= PROMEDIO_APROBACION
        val estado = estadoRendimiento(AprobacionDto(0, oaId, lista.size, promedio, aprobado))
        val objetivo = catalogo[oaId]
        val asignatura = Asignaturas.todas.firstOrNull { it.id == objetivo?.asignaturaId }?.nombre ?: OTROS_OBJETIVOS
        asignatura to ObjetivoInforme(
            oaId = oaId,
            codigo = objetivo?.codigoMineduc ?: "OA $oaId",
            descripcion = objetivo?.descripcion.orEmpty(),
            resultadosRegistrados = lista.size,
            promedio = redondear(promedio),
            estado = estado
        )
    }

    val nombres = Asignaturas.todas.map { it.nombre } + OTROS_OBJETIVOS
    val asignaturas = nombres.map { nombre ->
        AsignaturaInforme(nombre, porObjetivo.filter { it.first == nombre }.map { it.second }.sortedBy { it.codigo })
    }.filter { it.nombre != OTROS_OBJETIVOS || it.objetivos.isNotEmpty() }

    fun lineas(estado: EstadoRendimiento) = asignaturas.flatMap { asignatura ->
        asignatura.objetivos.filter { it.estado == estado }.map {
            "${asignatura.nombre} · ${it.codigo}" + if (it.descripcion.isBlank()) "" else " – ${it.descripcion}"
        }
    }

    return InformeGeneral(
        asignaturas = asignaturas,
        puntajeGlobal = if (resultados.isEmpty()) 0.0 else redondear(resultados.map { it.puntaje }.average()),
        totalResultados = resultados.size,
        fortalezas = lineas(EstadoRendimiento.LOGRADO),
        areasRefuerzo = lineas(EstadoRendimiento.REFUERZO)
    )
}
