package cl.duoc.mpazpro.ui.screens.student

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.mpazpro.viewmodel.student.ExplorarPerrosUiState
import cl.duoc.mpazpro.viewmodel.student.ExplorarPerrosViewModel

/**
 * Recurso interactivo de Ciencias Naturales: una foto de perro (Dog CEO) para observar y describir.
 * Si la API falla muestra un mensaje y permite reintentar; la actividad sigue funcionando.
 */
@Composable
fun ExplorarPerrosRecurso(
    viewModel: ExplorarPerrosViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Observa y describe", style = MaterialTheme.typography.titleLarge)
        when (val actual = estado) {
            ExplorarPerrosUiState.Cargando -> {
                Box(Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Buscando una foto…")
                    }
                }
            }
            is ExplorarPerrosUiState.Foto -> {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Image(
                        bitmap = actual.imagen.asImageBitmap(),
                        contentDescription = "Fotografía de Dog CEO para observar cómo es un perro",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp)
                    )
                }
                Text("¿De qué color es su pelo? ¿Cómo son sus orejas?")
                Text("Los perros usan el olfato para conocer lo que hay a su alrededor. ¿Qué parte de su cuerpo usan para oler?")
                Text("Fotos de Dog CEO", style = MaterialTheme.typography.bodySmall)
                Button(onClick = viewModel::consultar, modifier = Modifier.fillMaxWidth()) {
                    Text("Ver otro perro")
                }
            }
            ExplorarPerrosUiState.Error -> {
                Text(
                    "No pudimos mostrar la foto. Revisa tu conexión e inténtalo otra vez.",
                    color = MaterialTheme.colorScheme.error
                )
                Button(onClick = viewModel::consultar, modifier = Modifier.fillMaxWidth()) {
                    Text("Volver a consultar")
                }
            }
        }
    }
}
