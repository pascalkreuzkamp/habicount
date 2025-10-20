package com.example.repcount.ui

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.ExerciseCategoryDao
import com.example.repcount.data.WorkoutSet
import com.example.repcount.data.WorkoutSetDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exerciseCategoryDao: ExerciseCategoryDao,
    private val workoutSetDao: WorkoutSetDao
) : ViewModel() {

    val categoryId: Int = savedStateHandle.get<Int>("categoryId") ?: 0

    val category: StateFlow<ExerciseCategory?> =
        exerciseCategoryDao.getCategoryById(categoryId)
            .filterNotNull()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val workoutSets: StateFlow<List<WorkoutSet>> =
        workoutSetDao.getSetsForCategory(categoryId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateCategory(name: String, dailyGoal: String, repsPerSet: String) {
        viewModelScope.launch {
            val currentCategory = category.value ?: return@launch
            val updatedCategory = currentCategory.copy(
                name = name,
                dailyGoal = dailyGoal.toIntOrNull() ?: currentCategory.dailyGoal,
                repsPerSet = repsPerSet.toIntOrNull() ?: currentCategory.repsPerSet
            )
            exerciseCategoryDao.update(updatedCategory)
        }
    }

    fun updateWorkoutSet(workoutSet: WorkoutSet, newReps: String) {
        viewModelScope.launch {
            val reps = newReps.toIntOrNull() ?: workoutSet.repsCompleted
            workoutSetDao.update(workoutSet.copy(repsCompleted = reps))
        }
    }

    fun deleteWorkoutSet(workoutSet: WorkoutSet) { // Hinzugefügt
        viewModelScope.launch {
            workoutSetDao.delete(workoutSet)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class) // ExperimentalFoundationApi für detectTapGestures hinzufügen
@Composable
fun DetailScreen(
    categoryId: Int,
    navController: NavController,
    viewModel: DetailViewModel = hiltViewModel()
) {
    val category by viewModel.category.collectAsState()
    val sets by viewModel.workoutSets.collectAsState()

    var showEditCategoryDialog by remember { mutableStateOf(false) }
    var showEditSetDialog by remember { mutableStateOf<WorkoutSet?>(null) }
    var showDeleteConfirmationDialog by remember { mutableStateOf<WorkoutSet?>(null) }

    // ClipboardManager und Context holen
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    if (showEditCategoryDialog && category != null) {
        EditActivityDialog(
            category = category!!,
            onDismiss = { showEditCategoryDialog = false },
            onConfirm = { name, goal, reps ->
                viewModel.updateCategory(name, goal, reps)
                showEditCategoryDialog = false
            }
        )
    }

    if (showEditSetDialog != null) {
        EditSetDialog(
            workoutSet = showEditSetDialog!!,
            onDismiss = { showEditSetDialog = null },
            onConfirm = { reps ->
                viewModel.updateWorkoutSet(showEditSetDialog!!, reps)
                showEditSetDialog = null
            }
        )
    }

    // Bestätigungsdialog für Löschen hinzufügen
    if (showDeleteConfirmationDialog != null) {
        DeleteConfirmationDialog(
            workoutSet = showDeleteConfirmationDialog!!,
            onDismiss = { showDeleteConfirmationDialog = null },
            onConfirm = {
                viewModel.deleteWorkoutSet(showDeleteConfirmationDialog!!)
                showDeleteConfirmationDialog = null
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(category?.name ?: "Details") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (category == null) {
                // Ladeanzeige zentrieren (optional)
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                // --- Header in einer Card ---
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        // Ersetze .clickable durch .pointerInput mit detectTapGestures
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { showEditCategoryDialog = true }, // Bisherige Klick-Aktion
                                onLongPress = { // Aktion für langes Drücken
                                    val nfcUri = "repcount://addset?id=${category!!.id}"
                                    clipboardManager.setText(AnnotatedString(nfcUri))
                                    // Zeige eine Bestätigung
                                    Toast
                                        .makeText(
                                            context,
                                            "NFC Adresse kopiert:\n$nfcUri",
                                            Toast.LENGTH_SHORT
                                        )
                                        .show()
                                }
                            )
                        },
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp) // Innenabstand der Karte
                    ) {
                        Text(
                            category!!.name,
                            style = MaterialTheme.typography.headlineMedium, // Etwas kleiner als Large
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp)) // Mehr Abstand
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround // Verteilt die Ziele
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Tagesziel", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${category!!.dailyGoal}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Wdh. / Satz", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${category!!.repsPerSet}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp)) // Abstand zwischen Header und Liste

                // --- Liste der Sätze ---
                Text(
                    "Protokollierte Sätze",
                    style = MaterialTheme.typography.titleMedium, // Passende Überschrift
                    modifier = Modifier.padding(horizontal = 16.dp) // Padding für die Überschrift
                )
                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp) // Padding für die Liste
                ) {
                    items(sets, key = { it.id }) { workoutSet -> // key hinzufügen für bessere Performance
                        WorkoutSetItem(
                            workoutSet = workoutSet,
                            onClick = { showEditSetDialog = workoutSet },
                            onLongClick = { showDeleteConfirmationDialog = workoutSet }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeleteConfirmationDialog(
    workoutSet: WorkoutSet,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Satz löschen?") },
        text = { Text("Möchtest du den Satz vom ${dateFormat.format(workoutSet.timestamp)} mit ${workoutSet.repsCompleted} Wiederholungen wirklich löschen?") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error) // Rote Farbe für Löschen
            ) {
                Text("Löschen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkoutSetItem(
    workoutSet: WorkoutSet,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp) // Etwas mehr vertikaler Abstand
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick() }
                )
            },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp) // Sehr leichter Schatten
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp), // Innenabstand angepasst
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column { // Zeit und Datum untereinander (optional)
                Text(
                    dateFormat.format(workoutSet.timestamp).split(" ")[0], // Nur Datum
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    dateFormat.format(workoutSet.timestamp).split(" ")[1], // Nur Uhrzeit
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "${workoutSet.repsCompleted} Wdh.",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold // Beibehalten
            )
        }
    }
}
