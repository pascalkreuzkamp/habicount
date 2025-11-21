package com.example.repcount.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.CardDefaults
import androidx.navigation.NavController
import com.example.repcount.data.ActivityType
import com.example.repcount.data.ExerciseCategory
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

import androidx.compose.foundation.layout.ExperimentalLayoutApi // Für FlowRow
import androidx.compose.foundation.layout.FlowRow               // Für FlowRow
import androidx.compose.material3.FilterChip                   // Für Chips
// ChipColors and ChipDefaults are unused, commented out
// import androidx.compose.material3.ChipColors                    // Optional für Styling
// import androidx.compose.material3.ChipDefaults                  // Optional für Styling
// rememberCoroutineScope is unused, commented out
// import androidx.compose.runtime.rememberCoroutineScope           // Für Dialoge
import com.example.repcount.data.GeneralActivityType           // Für Datenmodell
// Delete Icon is unused, commented out
// import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.LinearProgressIndicator // NEU
import androidx.compose.foundation.shape.RoundedCornerShape // NEU
import androidx.compose.ui.draw.clip // NEU
import androidx.activity.compose.BackHandler // NEU
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.FitnessCenter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class) // Added ExperimentalLayoutApi
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    navController: NavController
) {
    val dashboardItems by viewModel.dashboardItems.collectAsState()
    val currentDate by viewModel.currentDate.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var showDeactivateActivityDialog by remember { mutableStateOf<ExerciseCategory?>(null) } // Für ExerciseCategory

    // NEU: States für General Activities
    val generalTypes by viewModel.generalActivityTypes.collectAsState()
    val toggledTypes by viewModel.toggledGeneralActivities.collectAsState()
    var showAddGeneralActivityDialog by remember { mutableStateOf(false) }
    var showDeleteGeneralActivityDialog by remember { mutableStateOf<GeneralActivityType?>(null) }

    // NEU: Wochenfortschritt sammeln
    val weeklyProgress by viewModel.weeklyProgress.collectAsState()

    val timerState by viewModel.timerState.collectAsState()
    val countdownRemaining by viewModel.countdownRemainingSeconds.collectAsState()
    val timerRemaining by viewModel.timerRemainingSeconds.collectAsState()
    val timerTarget by viewModel.timerTargetSeconds.collectAsState()

    // General Stats
    val weeklySetsCount by viewModel.weeklySetsCount.collectAsState()
    val weeklySetCounts by viewModel.weeklySetCounts.collectAsState()
    val globalHeatmapData by viewModel.globalHeatmapData.collectAsState()
    val globalStreak by viewModel.globalStreak.collectAsState()

    // Back Handler: If not today, go back to today
    BackHandler(enabled = currentDate != LocalDate.now()) {
        viewModel.setCurrentDate(LocalDate.now())
    }

    // Remove Pager related code
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Activity")
                }
            },
            floatingActionButtonPosition = FabPosition.End
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // 1. Datum Navigation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { viewModel.navigateToPreviousDay() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Vorheriger Tag")
                    }
                    Text(
                        text = if (currentDate == LocalDate.now()) "Heute" else currentDate.format(dateFormatter),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { viewModel.navigateToNextDay() }) {
                        Icon(Icons.Default.ArrowForward, contentDescription = "Nächster Tag")
                    }
                }

                // 2. Große Aktivitäten (Fixed)
                androidx.compose.foundation.lazy.LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(generalTypes) { activity ->
                        val isSelected = toggledTypes.contains(activity.id)
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.onGeneralActivityToggled(activity.id, !isSelected) },
                            label = { Text(activity.name) },
                            modifier = Modifier.pointerInput(Unit) {
                                detectTapGestures(onLongPress = {
                                    showDeleteGeneralActivityDialog = activity
                                })
                            }
                        )
                    }
                    item {
                        androidx.compose.material3.FilledTonalIconButton(
                            onClick = { showAddGeneralActivityDialog = true }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Neue allgemeine Aktivität hinzufügen")
                        }
                    }
                }

                // 3. Scrollable Content Area
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 80.dp)
                ) {
                    // Trainingsaktivitäten
                    items(dashboardItems, key = { it.category.id }) { item ->
                        DashboardItemView(
                            item = item,
                            onAddSet = viewModel::addWorkoutSet,
                            onStartTimeSet = { dashboardItem -> viewModel.startTimerFlow(dashboardItem.category) },
                            onClickItem = {
                                val dateString = currentDate.toString()
                                navController.navigate("detail/${item.category.id}/$dateString")
                            },
                            onLongClick = { dashboardItem ->
                                showDeactivateActivityDialog = dashboardItem.category
                            }
                        )
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }

                    // Wochenziel
                    item {
                        val (currentDays, goalDays) = weeklyProgress
                        WeeklyProgressBar(
                            currentDays = currentDays,
                            goalDays = goalDays
                        )
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }

                    // Statistiken aller Aktivitäten
                    item {
                        GeneralStatsCard(
                            weeklySetsCount = weeklySetsCount,
                            weeklySetCounts = weeklySetCounts,
                            globalHeatmapData = globalHeatmapData,
                            globalStreak = globalStreak,
                            currentDate = currentDate,
                            onDateClick = { date -> viewModel.setCurrentDate(date) }
                        )
                    }

                    item { Spacer(modifier = Modifier.height(32.dp)) }

                    // Einstellungen Button
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Button(
                                onClick = { navController.navigate("settings") },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Einstellungen")
                            }
                        }
                    }
                }
            }
        }

        // --- Dialogs ---
        if (showAddDialog) {
            AddActivityDialog(
                onDismiss = { showAddDialog = false },
                onConfirm = { name, type, dailyTarget, valuePerSet, weight, repetitionRate ->
                    viewModel.addActivity(name, type, dailyTarget, valuePerSet, weight, repetitionRate)
                    showAddDialog = false
                }
            )
        }

        if (showDeactivateActivityDialog != null) {
            DeactivateActivityConfirmationDialog(
                category = showDeactivateActivityDialog!!,
                onDismiss = { showDeactivateActivityDialog = null },
                onConfirm = {
                    viewModel.deactivateActivityFromDate(showDeactivateActivityDialog!!, currentDate)
                    showDeactivateActivityDialog = null
                }
            )
        }

        if (showAddGeneralActivityDialog) {
            AddGeneralActivityDialog(
                onDismiss = { showAddGeneralActivityDialog = false },
                onConfirm = { name ->
                    viewModel.addGeneralActivity(name)
                    showAddGeneralActivityDialog = false
                }
            )
        }

        if (showDeleteGeneralActivityDialog != null) {
            DeleteGeneralActivityDialog(
                activityType = showDeleteGeneralActivityDialog!!,
                onDismiss = { showDeleteGeneralActivityDialog = null },
                onConfirm = {
                    viewModel.deleteGeneralActivity(showDeleteGeneralActivityDialog!!)
                    showDeleteGeneralActivityDialog = null
                }
            )
        }

        val showReadinessDialog by viewModel.showReadinessDialog.collectAsState()
        if (showReadinessDialog) {
            DailyReadinessDialog(
                onOptionSelected = { readiness ->
                    viewModel.onReadinessSelected(readiness)
                },
                onDismiss = {
                    viewModel.dismissReadinessDialog()
                }
            )
        }

        TimerOverlay(
            timerState = timerState,
            countdownRemainingSeconds = countdownRemaining,
            timerRemainingSeconds = timerRemaining,
            timerTargetSeconds = timerTarget,
            onCancel = viewModel::cancelTimer
        )

    } // Ende Box
}

@Composable
fun DeactivateActivityConfirmationDialog( // Umbenannt
    category: ExerciseCategory,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aktivität deaktivieren?") }, // Titel angepasst
        // Text angepasst, um die Auswirkung zu erklären
        text = { Text("Möchtest du die Aktivität '${category.name}' ab dem aktuell ausgewählten Tag deaktivieren? Sie wird an diesem und zukünftigen Tagen nicht mehr angezeigt. Vergangene Einträge bleiben erhalten.") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                // Farbe ggf. anpassen (nicht mehr Error, vielleicht Primary oder Default)
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Deaktivieren") // Button-Text angepasst
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddGeneralActivityDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Neue allgemeine Aktivität") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name (z.B. Bouldern)") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    onConfirm(name)
                }
                onDismiss() // Close dialog after confirm button press regardless of input
            }) {
                Text("Hinzufügen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

@Composable
fun DeleteGeneralActivityDialog(
    activityType: GeneralActivityType,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aktivität löschen?") },
        text = { Text("Möchtest du '${activityType.name}' wirklich löschen? Alle zugehörigen Log-Einträge werden ebenfalls entfernt.") },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddActivityDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, ActivityType, String, String, String?, String) -> Unit // NEU: String für repetitionRate
) {
    var name by remember { mutableStateOf("") }
    var dailyTarget by remember { mutableStateOf("") }
    var valuePerSet by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf<String?>(null) }
    var repetitionRate by remember { mutableStateOf("1") } // NEU: State hinzufügen
    var selectedType by remember { mutableStateOf(ActivityType.REPETITION) }
    var isDropdownExpanded by remember { mutableStateOf(false) }
    val activityTypes = ActivityType.entries.toTypedArray() // Use entries for Enum

    val dailyTargetLabel = when (selectedType) {
        ActivityType.TIME -> "Tagesziel (Sek.)"
        else -> "Tagesziel (Wdh.)"
    }
    val valuePerSetLabel = when (selectedType) {
        ActivityType.TIME -> "Dauer pro Satz (Sek.)"
        else -> "Wdh. pro Satz"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Neue Aktivität hinzufügen") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                ExposedDropdownMenuBox(
                    expanded = isDropdownExpanded,
                    onExpandedChange = { isDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedType.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Aktivitätstyp") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isDropdownExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = isDropdownExpanded,
                        onDismissRequest = { isDropdownExpanded = false }
                    ) {
                        activityTypes.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.name) },
                                onClick = {
                                    selectedType = type
                                    isDropdownExpanded = false
                                    if (type != ActivityType.WEIGHTED) {
                                        weight = null
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = dailyTarget,
                    onValueChange = { dailyTarget = it },
                    label = { Text(dailyTargetLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = valuePerSet,
                    onValueChange = { valuePerSet = it },
                    label = { Text(valuePerSetLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                // NEU: Eingabefeld hinzufügen
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = repetitionRate,
                    onValueChange = { repetitionRate = it },
                    label = { Text("Wiederholen alle (Tage, 0=einmalig)") }, // Label angepasst
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedType == ActivityType.WEIGHTED) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = weight ?: "",
                        onValueChange = { weight = it.ifBlank { null } },
                        label = { Text("Gewicht (z.B. kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(
                    name,
                    selectedType,
                    dailyTarget,
                    valuePerSet,
                    weight,
                    repetitionRate // NEU: Parameter übergeben
                )
                onDismiss() // Close dialog after confirm button press
            }) {
                Text("Hinzufügen")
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
fun DashboardItemView(
    item: DashboardItem,
    onAddSet: (DashboardItem) -> Unit,
    onStartTimeSet: (DashboardItem) -> Unit,
    onClickItem: () -> Unit,
    onLongClick: (DashboardItem) -> Unit
) {
    val category = item.category
    val progress = item.userProgress
    val variation = item.currentVariation

    // Fallback values if progress is missing (e.g. old data)
    val dailyTarget = progress?.dailyGoal ?: 0
    val targetPerSet = progress?.repsPerSet ?: 0
    val variationName = variation?.name ?: "Standard"

    val valueSuffix = when (category.activityType) {
        ActivityType.TIME -> " Sek."
        else -> " Wdh."
    }
    val targetValuePerSetSuffix = when (category.activityType) {
        ActivityType.TIME -> " Sek./Satz"
        ActivityType.WEIGHTED -> " Wdh./Satz @ ${progress?.targetWeight ?: "-"} kg"
        else -> " Wdh./Satz"
    }

    val goalReached = item.valueToday >= dailyTarget && dailyTarget > 0
    val indicatorColor = if (goalReached) {
        Color(0xFF4CAF50)
    } else {
        MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp) // Increased padding
            .defaultMinSize(minHeight = 100.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onClickItem() },
                    onLongPress = { onLongClick(item) }
                )
            },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp), // Increased elevation
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                Text(
                    text = item.category.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (variation != null) {
                    Text(
                        text = variation.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ziel: ${dailyTarget}${valueSuffix}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${targetPerSet}${targetValuePerSetSuffix}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(end = 16.dp)) {
                val progressValue = if (dailyTarget > 0) {
                    (item.valueToday.toFloat() / dailyTarget.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }

                CircularProgressIndicator(
                    progress = { progressValue },
                    modifier = Modifier.size(64.dp),
                    color = indicatorColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeWidth = 6.dp
                )
                Text(
                    text = "${item.valueToday}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (goalReached) indicatorColor else MaterialTheme.colorScheme.onSurface
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (item.category.activityType == ActivityType.TIME) {
                    androidx.compose.material3.FilledTonalIconButton(
                        onClick = { onStartTimeSet(item) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Start Timer")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                
                androidx.compose.material3.FilledTonalIconButton(
                    onClick = { onAddSet(item) },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Set")
                }
            }
        }
    }
}

@Composable
fun WeeklyProgressBar(
    currentDays: Int,
    goalDays: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Wochenziel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$currentDays / $goalDays Tage",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            val progress = if (goalDays > 0) {
                (currentDays.toFloat() / goalDays.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val isGoalMet = currentDays >= goalDays
            val barColor = if (isGoalMet) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
fun GeneralStatsCard(
    weeklySetsCount: Int,
    weeklySetCounts: List<com.example.repcount.data.DailySetCount>,
    globalHeatmapData: Map<LocalDate, Int>,
    globalStreak: Int,
    currentDate: LocalDate,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Statistiken",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            // 1. Streak & Total Sets Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatCard(
                    title = "Streak",
                    value = "$globalStreak Tage",
                    icon = androidx.compose.material.icons.Icons.Filled.Whatshot,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Sätze (Woche)",
                    value = "$weeklySetsCount",
                    icon = androidx.compose.material.icons.Icons.Filled.FitnessCenter,
                    modifier = Modifier.weight(1f)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 2. Weekly Bar Chart (Wochenverlauf)
            Text(
                text = "Wochenverlauf",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            WeeklyBarChart(weeklySetCounts = weeklySetCounts)

            Spacer(modifier = Modifier.height(16.dp))
            
            // 3. Heatmap
            Text(
                text = "Aktivität (letzte 11 Wochen)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            HeatmapGrid(
                heatmapData = globalHeatmapData,
                selectedDate = currentDate,
                onDateClick = onDateClick
            )
        }
    }
}