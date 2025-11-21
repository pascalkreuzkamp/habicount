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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate // HINZUGEFÜGT
import java.time.ZoneId // HINZUGEFÜGT
import java.time.format.DateTimeFormatter // HINZUGEFÜGT
import java.time.format.FormatStyle // HINZUGEFÜGT
import java.util.Locale
import javax.inject.Inject
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.entry.entryModelOf
import com.patrykandpatrick.vico.core.entry.entryOf
import java.time.temporal.ChronoUnit

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exerciseCategoryDao: ExerciseCategoryDao,
    private val userProgressDao: UserProgressDao,
    private val workoutSetDao: WorkoutSetDao,
    private val repository: com.example.repcount.data.repository.WorkoutRepository // NEU
) : ViewModel() {

    val categoryId: Int = savedStateHandle.get<Int>("categoryId") ?: 0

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

    val progress: StateFlow<UserProgress?> =
        userProgressDao.getProgressForCategory(categoryId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // --- Stats Logic ---
    val heatmapData: StateFlow<Map<LocalDate, Int>> = repository.getDailyVolumeForCategory(categoryId)
        .map { volumes ->
            volumes.associate { daily ->
                java.time.Instant.ofEpochMilli(daily.date).atZone(ZoneId.systemDefault()).toLocalDate() to daily.volume.toInt()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val totalVolume: StateFlow<Int> = heatmapData.map { data ->
        data.values.sum()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val maxWeight: StateFlow<Float> = repository.getMaxWeightForCategory(categoryId)
        .map { it ?: 0f }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    val currentStreak: StateFlow<Int> = heatmapData.map { data ->
        calculateStreak(data)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private fun calculateStreak(data: Map<LocalDate, Int>): Int {
        var streak = 0
        var date = LocalDate.now()
        if (data.containsKey(date)) {
            streak++
            date = date.minusDays(1)
        } else if (data.containsKey(date.minusDays(1))) {
             date = date.minusDays(1)
        } else {
            return 0
        }

        while (data.containsKey(date)) {
            streak++
            date = date.minusDays(1)
        }
        return streak
    }

    fun updateCategoryAndProgress(
        name: String, 
        dailyTarget: String, 
        valuePerSet: String, 
        weight: String?, 
        repetitionRate: String,
        scheduledDayMask: Int? // Added scheduledDayMask
    ) {
        viewModelScope.launch {
            val currentCategory = category.value ?: return@launch
            val currentProgress = progress.value
            
            val rate = repetitionRate.toIntOrNull() ?: currentCategory.repetitionRateInDays
            
            val updatedCategory = currentCategory.copy(
                name = name,
                repetitionRateInDays = if (rate < 0) currentCategory.repetitionRateInDays else rate,
                scheduledDayMask = scheduledDayMask // Save scheduledDayMask
            )
            exerciseCategoryDao.update(updatedCategory)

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
    dateString: String?,
    navController: NavController,
    viewModel: DetailViewModel = hiltViewModel()
) {
    val category by viewModel.category.collectAsState()
    val sets by viewModel.workoutSets.collectAsState()
    val progress by viewModel.progress.collectAsState()

    // Stats
    val heatmapData by viewModel.heatmapData.collectAsState()
    val totalVolume by viewModel.totalVolume.collectAsState()
    val maxWeight by viewModel.maxWeight.collectAsState()
    val currentStreak by viewModel.currentStreak.collectAsState()

    val selectedDate = viewModel.selectedDate 
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val displayDate = if (selectedDate == LocalDate.now()) "Heute" else selectedDate.format(dateFormatter)

    var showEditCategoryDialog by remember { mutableStateOf(false) }
    var showEditSetDialog by remember { mutableStateOf<WorkoutSet?>(null) }
    var showDeleteConfirmationDialog by remember { mutableStateOf<WorkoutSet?>(null) }

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val categoryValue = category

    if (showEditCategoryDialog && categoryValue != null) {
        EditActivityDialog(
            category = categoryValue,
            progress = progress,
            onDismiss = { showEditCategoryDialog = false },
            onConfirm = { name, dailyTarget, valuePerSet, weight, repetitionRate, scheduledDayMask ->
                viewModel.updateCategoryAndProgress(name, dailyTarget, valuePerSet, weight, repetitionRate, scheduledDayMask)
                showEditCategoryDialog = false
            }
        )
    }

    if (showEditSetDialog != null && categoryValue != null) {
        EditSetDialog(
            workoutSet = showEditSetDialog!!,
            categoryType = categoryValue.activityType,
            onDismiss = { showEditSetDialog = null },
            onConfirm = { newValue, newWeight ->
                viewModel.updateWorkoutSet(showEditSetDialog!!, newValue, newWeight)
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
                title = { Text(category?.name ?: "Details") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (categoryValue == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // 1. Header Card
                item {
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
                                categoryValue.name,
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
                                    Text("${progress?.dailyGoal ?: 0}$targetSuffix", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                     Text("Pro Satz", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                     Text("${progress?.repsPerSet ?: 0}$setSuffix", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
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
                }

                // 2. Stats Section
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            "Statistiken",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatCard(
                                title = "Streak",
                                value = "$currentStreak Tage",
                                icon = Icons.Default.LocalFireDepartment,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = "Max Gewicht",
                                value = "${maxWeight.toInt()} kg",
                                icon = Icons.Default.FitnessCenter,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        StatCard(
                            title = "Gesamtvolumen",
                            value = "$totalVolume ${if (categoryValue.activityType == ActivityType.TIME) "Sek." else "Wdh."}",
                            icon = Icons.Default.Timeline,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            "Aktivität (Letzte 3 Monate)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HeatmapGrid(
                            heatmapData = heatmapData,
                            selectedDate = try { LocalDate.parse(dateString) } catch (e: Exception) { LocalDate.now() },
                            onDateClick = { date -> navController.navigate("detail/$categoryId/$date") }
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            "Verlauf",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (heatmapData.isNotEmpty()) {
                            TrendChart(heatmapData = heatmapData)
                        } else {
                            Text("Keine Daten verfügbar", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }

                // 3. Sets Title
                item {
                    Text(
                        "Protokollierte Sätze für $displayDate",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                
                // 4. Sets List
                items(sets, key = { it.id }) { workoutSet ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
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