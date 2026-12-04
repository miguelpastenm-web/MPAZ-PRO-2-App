package cl.duoc.mpazpro.ui.screens.teacher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.mpazpro.data.model.Asignaturas
import cl.duoc.mpazpro.data.remote.dto.AprobacionDto
import cl.duoc.mpazpro.ui.theme.AzulInstitucional
import cl.duoc.mpazpro.viewmodel.teacher.ObjetivosDocenteUiState
import cl.duoc.mpazpro.viewmodel.teacher.ObjetivosDocenteViewModel
import cl.duoc.mpazpro.viewmodel.teacher.estadoRendimiento

/**
 * Objetivos de aprendizaje de la asignatura del docente (solo lectura del catálogo).
 * El docente marca cuáles asigna al curso. No crea ni edita objetivos: eso es de UTP.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObjetivosAprendizajeScreen(
    asignaturaId: Int,
    onBack: () -> Unit,
    viewModel: ObjetivosDocenteViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(asignaturaId) { viewModel.cargar(asignaturaId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Objetivos de aprendizaje") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AzulInstitucional,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text(Asignaturas.nombreDe(asignaturaId), style = MaterialTheme.typography.titleLarge)
            when (val estado = uiState) {
                ObjetivosDocenteUiState.Cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is ObjetivosDocenteUiState.Error -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(estado.mensaje, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { viewModel.cargar(asignaturaId) }) { Text("Reintentar") }
                }
                is ObjetivosDocenteUiState.Exito -> {
                    if (estado.objetivos.isEmpty()) {
                        Text("UTP aún no autoriza objetivos para esta asignatura.")
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(estado.objetivos, key = { it.objetivo.id }) { item ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(item.objetivo.codigoMineduc, fontWeight = FontWeight.Bold)
                                    Text(item.objetivo.descripcion)
                                    RendimientoObjetivo(item.aprobacion)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = item.asignado,
                                            onCheckedChange = { viewModel.alternarAsignacion(item.objetivo.id) }
                                        )
                                        Text("Asignar al curso")
                                    }
                                }
                            }
                        }
                    }
                    if (estado.sinGuardar) {
                        Text("Cambios sin guardar", color = MaterialTheme.colorScheme.error)
                    }
                    estado.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                    Button(
                        onClick = viewModel::guardarAsignacion,
                        enabled = estado.sinGuardar,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Guardar asignación") }
                }
            }
        }
    }
}

/** Rendimiento del objetivo para el docente: intentos, promedio y estado (En proceso, Logrado o Refuerzo). */
@Composable
private fun RendimientoObjetivo(aprobacion: AprobacionDto?) {
    val estado = estadoRendimiento(aprobacion)
    if (aprobacion == null) {
        Text(estado.etiqueta, style = MaterialTheme.typography.bodySmall)
    } else {
        Text(
            "Resultados registrados: ${aprobacion.intentos} · Promedio: ${"%.1f".format(aprobacion.promedio)} · ${estado.etiqueta}",
            fontWeight = FontWeight.SemiBold
        )
    }
}
