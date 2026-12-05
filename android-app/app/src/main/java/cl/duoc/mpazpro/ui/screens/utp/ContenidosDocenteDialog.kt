package cl.duoc.mpazpro.ui.screens.utp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.mpazpro.data.model.Asignaturas
import cl.duoc.mpazpro.data.remote.dto.ActividadRequest
import cl.duoc.mpazpro.data.remote.dto.ObjetivoRequest
import cl.duoc.mpazpro.viewmodel.utp.ContenidosDocenteViewModel
import cl.duoc.mpazpro.viewmodel.utp.actividadValida
import cl.duoc.mpazpro.viewmodel.utp.descripcionCorta
import cl.duoc.mpazpro.viewmodel.utp.mensajeAmigable
import cl.duoc.mpazpro.viewmodel.utp.validarObjetivo

/**
 * Gestión de objetivos de aprendizaje de una asignatura (perfil UTP).
 * La lista se carga al abrir y se actualiza sola tras guardar, editar o eliminar.
 */
@Composable
internal fun ContenidosDocenteDialog(
    asignaturaId: Int,
    onCerrar: () -> Unit,
    contenidosViewModel: ContenidosDocenteViewModel = viewModel()
) {
    val estado by contenidosViewModel.estado.collectAsStateWithLifecycle()
    val objetivo = estado.objetivoSeleccionado
    var editarObjetivo by remember { mutableStateOf<ObjetivoRequest?>(null) }
    var editarActividad by remember { mutableStateOf<ActividadRequest?>(null) }
    var idEdicion by remember { mutableStateOf<Int?>(null) }
    var eliminar by remember { mutableStateOf<(() -> Unit)?>(null) }
    var preguntaEliminar by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf<String?>(null) }
    var tocoCodigo by remember { mutableStateOf(false) }
    var tocoDescripcion by remember { mutableStateOf(false) }
    val editando = editarObjetivo != null || editarActividad != null
    val scrollState = remember(objetivo?.id, editando, eliminar != null) { ScrollState(0) }

    val errores = editarObjetivo?.let { validarObjetivo(it.codigoMineduc, it.descripcion) }
    val formularioValido = when {
        editarObjetivo != null -> errores?.esValido == true
        editarActividad != null -> editarActividad?.let { actividadValida(it) } == true
        else -> false
    }

    LaunchedEffect(Unit) { contenidosViewModel.cargarObjetivos() }

    AlertDialog(
        onDismissRequest = { if (!estado.cargando) onCerrar() },
        title = {
            Column {
                Text(
                    when {
                        editarObjetivo != null -> if (idEdicion == null) "Nuevo objetivo" else "Editar objetivo"
                        editarActividad != null -> if (idEdicion == null) "Nueva actividad" else "Editar actividad"
                        objetivo != null -> objetivo.codigoMineduc
                        else -> "Objetivos de aprendizaje"
                    }
                )
                Text(Asignaturas.nombreDe(asignaturaId), style = MaterialTheme.typography.bodyMedium)
            }
        },
        text = {
            Column(
                Modifier.heightIn(max = 430.dp).verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (estado.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
                estado.error?.let { Text(mensajeAmigable(it), color = MaterialTheme.colorScheme.error) }
                confirmacion?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                val solicitudObjetivo = editarObjetivo
                val solicitudActividad = editarActividad
                when {
                    eliminar != null -> Text(preguntaEliminar)
                    solicitudObjetivo != null -> {
                        CampoContenido(
                            etiqueta = "Código",
                            valor = solicitudObjetivo.codigoMineduc,
                            ayuda = "Ej: LE02 OA 01",
                            error = if (tocoCodigo) errores?.codigo else null
                        ) {
                            tocoCodigo = true
                            editarObjetivo = solicitudObjetivo.copy(codigoMineduc = it)
                        }
                        CampoContenido(
                            etiqueta = "Descripción",
                            valor = solicitudObjetivo.descripcion,
                            ayuda = "Qué debe lograr el estudiante, en una frase corta",
                            error = if (tocoDescripcion) errores?.descripcion else null
                        ) {
                            tocoDescripcion = true
                            editarObjetivo = solicitudObjetivo.copy(descripcion = it)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = solicitudObjetivo.autorizado,
                                onCheckedChange = { editarObjetivo = solicitudObjetivo.copy(autorizado = it) }
                            )
                            Text("Autorizar para docentes")
                        }
                        Text(
                            "Si no lo autorizas queda en borrador y el docente no lo verá.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    solicitudActividad != null -> {
                        CampoContenido("Título", solicitudActividad.titulo, "Obligatorio") {
                            editarActividad = solicitudActividad.copy(titulo = it)
                        }
                        CampoContenido("Tipo de desafío", solicitudActividad.tipoDesafio, "Obligatorio") {
                            editarActividad = solicitudActividad.copy(tipoDesafio = it)
                        }
                        CampoContenido("Pregunta", solicitudActividad.pregunta, "Obligatorio") {
                            editarActividad = solicitudActividad.copy(pregunta = it)
                        }
                        CampoContenido("Respuesta correcta", solicitudActividad.respuestaCorrecta, "Obligatorio") {
                            editarActividad = solicitudActividad.copy(respuestaCorrecta = it)
                        }
                        CampoContenido("Alternativa incorrecta 1", solicitudActividad.alternativaIncorrecta1) {
                            editarActividad = solicitudActividad.copy(alternativaIncorrecta1 = it)
                        }
                        CampoContenido("Alternativa incorrecta 2", solicitudActividad.alternativaIncorrecta2) {
                            editarActividad = solicitudActividad.copy(alternativaIncorrecta2 = it)
                        }
                        CampoContenido("Alternativa incorrecta 3", solicitudActividad.alternativaIncorrecta3) {
                            editarActividad = solicitudActividad.copy(alternativaIncorrecta3 = it)
                        }
                    }
                    objetivo == null -> {
                        val objetivos = estado.objetivos.filter { it.asignaturaId == asignaturaId }
                        if (objetivos.isEmpty() && !estado.cargando && estado.error == null) {
                            Text("No hay objetivos para esta asignatura.")
                        }
                        objetivos.forEach {
                            OutlinedButton(
                                onClick = {
                                    confirmacion = null
                                    contenidosViewModel.seleccionarObjetivo(it)
                                },
                                enabled = !estado.cargando,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(it.codigoMineduc, fontWeight = FontWeight.Bold)
                                    Text(descripcionCorta(it.descripcion), style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        if (it.autorizado) "Autorizado" else "Borrador",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (it.autorizado) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                        TextButton(
                            onClick = {
                                confirmacion = null
                                contenidosViewModel.limpiarError()
                                tocoCodigo = false
                                tocoDescripcion = false
                                idEdicion = null
                                editarObjetivo = ObjetivoRequest(asignaturaId, "", "", false)
                            },
                            enabled = !estado.cargando
                        ) { Text("Nuevo objetivo") }
                    }
                    else -> {
                        Text(objetivo.descripcion)
                        Text(if (objetivo.autorizado) "Autorizado" else "Borrador (el docente no lo ve)")
                        Row {
                            TextButton(
                                onClick = {
                                    confirmacion = null
                                    contenidosViewModel.limpiarError()
                                    tocoCodigo = false
                                    tocoDescripcion = false
                                    idEdicion = objetivo.id
                                    editarObjetivo = ObjetivoRequest(
                                        objetivo.asignaturaId, objetivo.codigoMineduc,
                                        objetivo.descripcion, objetivo.autorizado
                                    )
                                },
                                enabled = !estado.cargando
                            ) { Text("Editar objetivo") }
                            TextButton(
                                onClick = {
                                    confirmacion = null
                                    preguntaEliminar = "¿Eliminar este objetivo?"
                                    eliminar = { contenidosViewModel.eliminarObjetivo(objetivo.id) }
                                },
                                enabled = !estado.cargando
                            ) { Text("Eliminar") }
                        }
                        HorizontalDivider()
                        Text("Actividades", style = MaterialTheme.typography.titleSmall)
                        if (estado.actividades.isEmpty() && !estado.cargando && estado.error == null) {
                            Text("No hay actividades para este objetivo.")
                        }
                        estado.actividades.forEach { actividad ->
                            Text(actividad.titulo, style = MaterialTheme.typography.bodyLarge)
                            Text(actividad.pregunta)
                            Row {
                                TextButton(
                                    onClick = {
                                        confirmacion = null
                                        contenidosViewModel.limpiarError()
                                        idEdicion = actividad.id
                                        editarActividad = actividad.aSolicitud()
                                    },
                                    enabled = !estado.cargando
                                ) { Text("Editar") }
                                TextButton(
                                    onClick = {
                                        confirmacion = null
                                        preguntaEliminar = "¿Eliminar esta actividad?"
                                        eliminar = { contenidosViewModel.eliminarActividad(actividad.id) }
                                    },
                                    enabled = !estado.cargando
                                ) { Text("Eliminar") }
                            }
                        }
                        TextButton(
                            onClick = {
                                confirmacion = null
                                contenidosViewModel.limpiarError()
                                idEdicion = null
                                editarActividad = ActividadRequest(objetivo.id, "", "opcion", "", "", "", "", "")
                            },
                            enabled = !estado.cargando
                        ) { Text("Nueva actividad") }
                    }
                }
            }
        },
        confirmButton = {
            when {
                eliminar != null -> Button(
                    enabled = !estado.cargando,
                    onClick = {
                        eliminar?.invoke()
                        eliminar = null
                    }
                ) { Text("Eliminar") }
                editando -> Button(
                    enabled = formularioValido && !estado.cargando,
                    onClick = {
                        editarObjetivo?.let {
                            contenidosViewModel.guardarObjetivo(idEdicion, it) {
                                editarObjetivo = null
                                confirmacion = "Objetivo guardado"
                            }
                        }
                        editarActividad?.let {
                            contenidosViewModel.guardarActividad(idEdicion, it) {
                                editarActividad = null
                                confirmacion = "Actividad guardada"
                            }
                        }
                    }
                ) { Text("Guardar") }
                // En el detalle, "Cerrar" vuelve a la lista; en la lista cierra el diálogo.
                objetivo != null -> TextButton(
                    enabled = !estado.cargando,
                    onClick = { contenidosViewModel.seleccionarObjetivo(null) }
                ) { Text("Cerrar") }
                else -> TextButton(enabled = !estado.cargando, onClick = onCerrar) { Text("Cerrar") }
            }
        },
        dismissButton = {
            if (editando || eliminar != null) {
                TextButton(
                    enabled = !estado.cargando,
                    onClick = {
                        editarObjetivo = null
                        editarActividad = null
                        eliminar = null
                    }
                ) { Text("Cancelar") }
            }
        }
    )
}

@Composable
private fun CampoContenido(
    etiqueta: String,
    valor: String,
    ayuda: String? = null,
    error: String? = null,
    onCambio: (String) -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        isError = error != null,
        supportingText = (error ?: ayuda)?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth()
    )
}
