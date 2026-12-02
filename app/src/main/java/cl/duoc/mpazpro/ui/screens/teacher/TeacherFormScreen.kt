package cl.duoc.mpazpro.ui.screens.teacher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import android.app.DatePickerDialog
import java.util.Calendar
import androidx.compose.material.icons.filled.Event
import cl.duoc.mpazpro.ui.components.CustomValidatedField
import cl.duoc.mpazpro.viewmodel.teacher.TeacherFormViewModel
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import cl.duoc.mpazpro.data.model.Asignaturas
import cl.duoc.mpazpro.ui.theme.AzulInstitucional

/**
 * Pantalla de Formulario Docente con validacion desacoplada y soporte visual.
 *
 * MVVM: La pantalla solo interactúa con TeacherFormViewModel, sin acceso directo
 * a ConfiguracionEvaluacion, AppDatabase o AppRepository.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherFormScreen(
    asignaturaId: Int,
    onBack: () -> Unit,
    viewModel: TeacherFormViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val nombreAsignatura = Asignaturas.nombreDe(asignaturaId)

    // El docente solo configura la asignatura que eligió al entrar.
    LaunchedEffect(asignaturaId) {
        if (uiState.asignatura != nombreAsignatura) viewModel.iniciarParaAsignatura(nombreAsignatura)
    }
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // Selector interactivo de fecha nativo de Android
    val calendario = remember { Calendar.getInstance() }
    val datePickerDialog = remember(context) {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val fechaFormateada = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth)
                viewModel.onFechaLimiteChange(fechaFormateada)
            },
            calendario.get(Calendar.YEAR),
            calendario.get(Calendar.MONTH),
            calendario.get(Calendar.DAY_OF_MONTH)
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Parámetros · $nombreAsignatura") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver al menu"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AzulInstitucional,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Parámetros de Segundo Básico",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Estos parámetros aplican solo a $nombreAsignatura.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Campo Nombre Docente
            CustomValidatedField(
                value = uiState.nombreDocente,
                onValueChange = { viewModel.onNombreDocenteChange(it) },
                label = "Nombre del Docente",
                placeholder = "Ej. Marcela Paz",
                leadingIcon = Icons.Default.Person,
                errorMessage = uiState.nombreDocenteError
            )

            // 2. Campo Codigo Docente / Correo Ficticio
            CustomValidatedField(
                value = uiState.codigoDocente,
                onValueChange = { viewModel.onCodigoDocenteChange(it) },
                label = "Código o Correo Institucional",
                placeholder = "Ej. DOC-102 o docente@marcelapaz.cl",
                leadingIcon = Icons.Default.Badge,
                errorMessage = uiState.codigoDocenteError
            )

            // 3. Campo Maximo de Intentos (1 a 5)
            CustomValidatedField(
                value = uiState.maxIntentos,
                onValueChange = { viewModel.onMaxIntentosChange(it) },
                label = "Máximo de Intentos Permitidos (1 - 5)",
                placeholder = "Ej. 3",
                leadingIcon = Icons.Default.FormatListNumbered,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                errorMessage = uiState.maxIntentosError
            )

            // 4. Campo Fecha Limite (con selector interactivo de calendario)
            CustomValidatedField(
                value = uiState.fechaLimite,
                onValueChange = { viewModel.onFechaLimiteChange(it) },
                label = "Fecha Límite de Rendición",
                placeholder = "AAAA-MM-DD (Ej. 2026-11-30)",
                leadingIcon = Icons.Default.CalendarToday,
                trailingCustomIcon = {
                    IconButton(onClick = { datePickerDialog.show() }) {
                        Icon(
                            imageVector = Icons.Default.Event,
                            contentDescription = "Seleccionar fecha en calendario",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                errorMessage = uiState.fechaLimiteError
            )

            // 6. Checkbox: Confirmación obligatoria de parámetros antes de guardar
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (uiState.confirmarParametrosError != null) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = uiState.confirmarParametros,
                            onCheckedChange = { viewModel.onConfirmarParametrosChange(it) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Confirmo que los parámetros de evaluación han sido revisados y autorizados para el curso.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Mensaje de error visual para el checkbox
                    AnimatedVisibility(
                        visible = uiState.confirmarParametrosError != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = uiState.confirmarParametrosError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Feedback visual animado ante guardado exitoso
            AnimatedVisibility(
                visible = uiState.isSuccess,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = uiState.successMessage ?: "Parámetros registrados con éxito.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    uiState.avisoSinObjetivos?.let { aviso ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = aviso,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Boton Principal de Guardar - toda la persistencia la maneja el ViewModel
            Button(
                onClick = { viewModel.validarYGuardar() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
