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
import com.example.repcount.data.ActivityType
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.ExerciseCategoryDao
import com.example.repcount.data.UserProgress // NEU
import com.example.repcount.data.UserProgressDao // NEU
import com.example.repcount.data.WorkoutSet
import com.example.repcount.data.WorkoutSetDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate // HINZUGEFÜGT
import java.time.ZoneId // HINZUGEFÜGT
import java.time.format.DateTimeFormatter // HINZUGEFÜGT
import java.time.format.FormatStyle // HINZUGEFÜGT
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exerciseCategoryDao: ExerciseCategoryDao,
    private val userProgressDao: UserProgressDao, // NEU
    private val workoutSetDao: WorkoutSetDao
) : ViewModel() {

    val categoryId: Int = savedStateHandle.get<Int>("categoryId") ?: 0

    // --- START DER ÄNDERUNG ---
    private val dateString: String = savedStateHandle.get<String>("date") ?: LocalDate.now().toString()
    val selectedDate: LocalDate = LocalDate.parse(dateString)

    val category: StateFlow<ExerciseCategory?> = 
        exerciseCategoryDao.getCategoryById(categoryId)
            .filterNotNull()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val workoutSets: StateFlow<List<WorkoutSet>> = 
        workoutSetDao.getSetsForDay(
            categoryId = categoryId,
            startTime = getStartOfDay(selectedDate),
            endTime = getEndOfDay(selectedDate)
        )
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // NEU: Progress Flow
    val progress: StateFlow<UserProgress?> =
        userProgressDao.getProgressForCategory(categoryId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    // --- ENDE DER ÄNDERUNG ---

    fun updateCategoryAndProgress(
        name: String, 
        dailyTarget: String, 
        valuePerSet: String, 
        weight: String?, 
        repetitionRate: String
    ) {
        viewModelScope.launch {
            val currentCategory = category.value ?: return@launch
            val currentProgress = progress.value
            
            // NEU: Rate parsen (Fallback auf alte Rate, wenn ungültig)
            val rate = repetitionRate.toIntOrNull() ?: currentCategory.repetitionRateInDays
            
            val updatedCategory = currentCategory.copy(
                name = name,
                repetitionRateInDays = if (rate < 0) currentCategory.repetitionRateInDays else rate
            )
            exerciseCategoryDao.update(updatedCategory)

            // NEU: Progress updaten
            if (currentProgress != null) {
                val updatedProgress = currentProgress.copy(
                    dailyGoal = dailyTarget.toIntOrNull() ?: currentProgress.dailyGoal,
                    repsPerSet = valuePerSet.toIntOrNull() ?: currentProgress.repsPerSet,
                    targetWeight = if (currentCategory.activityType == ActivityType.WEIGHTED) {
                        weight?.toFloatOrNull() ?: currentProgress.targetWeight
                    } else {
                        null
                    }
                )
                userProgressDao.update(updatedProgress)
            }
        }
    }

    fun updateWorkoutSet(workoutSet: WorkoutSet, newValue: String, newWeight: String?) {
        viewModelScope.launch {
            val value = newValue.toIntOrNull() ?: workoutSet.valueCompleted
            val weight = if (category.value?.activityType == ActivityType.WEIGHTED) {
                newWeight?.toFloatOrNull() ?: workoutSet.weightUsed
            } else {
                null
            }

            workoutSetDao.update(
                workoutSet.copy(
                    valueCompleted = value,
                    weightUsed = weight
                )
            )
        }
    }

    fun deleteWorkoutSet(workoutSet: WorkoutSet) {
        viewModelScope.launch {
            workoutSetDao.delete(workoutSet)
        }
    }

    // --- HILFSFUNKTIONEN (Kopiert aus DashboardViewModel) ---
    private fun getStartOfDay(date: LocalDate): Long {
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun getEndOfDay(date: LocalDate): Long {
        return date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DetailScreen(
    categoryId: Int,
    dateString: String?, // HINZUGEFÜGT
    navController: NavController,
    viewModel: DetailViewModel = hiltViewModel()
) {
    val category by viewModel.category.collectAsState()
    val sets by viewModel.workoutSets.collectAsState()
    val progress by viewModel.progress.collectAsState() // NEU

    // --- START DER ÄNDERUNG ---
    // Hole das Datum vom ViewModel (dort wurde es bereits geparst)
    val selectedDate = viewModel.selectedDate 
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val displayDate = if (selectedDate == LocalDate.now()) "Heute" else selectedDate.format(dateFormatter)
    // --- ENDE DER ÄNDERUNG ---

    var showEditCategoryDialog by remember { mutableStateOf(false) }
    var showEditSetDialog by remember { mutableStateOf<WorkoutSet?>(null) }
    var showDeleteConfirmationDialog by remember { mutableStateOf<WorkoutSet?>(null) }

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val categoryValue = category

    if (showEditCategoryDialog && categoryValue != null) {
        EditActivityDialog(
            category = categoryValue,
            progress = progress, // NEU
            onDismiss = { showEditCategoryDialog = false },
            onConfirm = { name, dailyTarget, valuePerSet, weight, repetitionRate ->
                viewModel.updateCategoryAndProgress(name, dailyTarget, valuePerSet, weight, repetitionRate) // NEU
                showEditCategoryDialog = false
            }
        )
    }

    if (showEditSetDialog != null && categoryValue != null) { // Stelle sicher, dass Kategorie nicht null ist
        EditSetDialog(
            workoutSet = showEditSetDialog!!,
            categoryType = categoryValue.activityType, // Typ übergeben
            onDismiss = { showEditSetDialog = null },
            onConfirm = { newValue, newWeight -> // Parameter angepasst
                viewModel.updateWorkoutSet(showEditSetDialog!!, newValue, newWeight) // Aufruf angepasst
                showEditSetDialog = null
            }
        )
    }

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
                // Titel angepasst, um Datum einzuschließen (optional, aber hilfreich)
                title = { Text(category?.name ?: "Details") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) {padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (categoryValue == null) { // categoryValue hier verwenden
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { showEditCategoryDialog = true },
                                onLongPress = {
                                    val nfcUri = "repcount://addset?id=${categoryValue.id}"
                                    clipboardManager.setText(AnnotatedString(nfcUri))
                                    Toast.makeText(
                                        context,
                                        "NFC Adresse kopiert:\n$nfcUri",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        },
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column( modifier = Modifier.padding(16.dp)) {
                        Text(
                            categoryValue.name, // categoryValue verwenden
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            val targetSuffix = when (categoryValue.activityType) {
                                ActivityType.TIME -> " Sek." else -> " Wdh."
                            }
                            val setSuffix = when (categoryValue.activityType) {
                                 ActivityType.TIME -> " Sek./Satz" else -> " Wdh./Satz"
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Tagesziel", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${progress?.dailyGoal ?: 0}$targetSuffix", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold) // NEU: aus Progress
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                 Text("Pro Satz", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                 Text("${progress?.repsPerSet ?: 0}$setSuffix", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold) // NEU: aus Progress
                            }
                            if(categoryValue.activityType == ActivityType.WEIGHTED && progress?.targetWeight != null) {
                                 Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                     Text("Zielgewicht", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                     Text("${progress?.targetWeight} kg", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                 }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // --- START DER ÄNDERUNG ---
                Text(
                    "Protokollierte Sätze für $displayDate", // Text angepasst
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                // --- ENDE DER ÄNDERUNG ---
                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    items(sets, key = { it.id }) { workoutSet ->
                        WorkoutSetItem(
                            workoutSet = workoutSet,
                            categoryType = categoryValue.activityType,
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
        text = { Text("Möchtest du den Satz vom ${dateFormat.format(workoutSet.timestamp)} mit ${workoutSet.valueCompleted} Wiederholungen wirklich löschen?") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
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
    categoryType: ActivityType, // Typ hinzugefügt
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    val valueSuffix = when (categoryType) {
        ActivityType.TIME -> " Sek."
        else -> " Wdh."
    }

    Card(
       modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick() }
                )
            },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    dateFormat.format(workoutSet.timestamp).split(" ")[0],
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    dateFormat.format(workoutSet.timestamp).split(" ")[1],
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) { // Row für Wert und Gewicht
                 Text(
                    "${workoutSet.valueCompleted}${valueSuffix.trim()}", // Angepasst
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                if (categoryType == ActivityType.WEIGHTED && workoutSet.weightUsed != null) {
                    Text(
                        " @ ${workoutSet.weightUsed} kg", // Gewicht hinzugefügt
                        style = MaterialTheme.typography.bodyMedium, // Etwas kleiner
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
    }
}