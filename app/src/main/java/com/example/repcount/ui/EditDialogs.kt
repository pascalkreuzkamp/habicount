package com.example.repcount.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Category
import androidx.compose.material3.Icon
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TabRow
import androidx.compose.material3.Tab
import androidx.compose.material.icons.filled.Check
import com.example.repcount.data.ActivityType
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.UserProgress
import com.example.repcount.data.WorkoutSet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditActivityDialog(
    category: ExerciseCategory,
    progress: UserProgress?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String?, String, Int?) -> Unit // Added scheduledDayMask
) {
    var name by remember { mutableStateOf(category.name) }
    var dailyTarget by remember { mutableStateOf(progress?.dailyGoal?.toString() ?: "0") }
    var valuePerSet by remember { mutableStateOf(progress?.repsPerSet?.toString() ?: "0") }
    var weight by remember { mutableStateOf(progress?.targetWeight?.toString() ?: "") }
    var repetitionRate by remember { mutableStateOf(category.repetitionRateInDays.toString()) }
    val selectedType = category.activityType

    // Initialize Scheduling State
    // If scheduledDayMask is NOT null, it's Weekdays (isIntervalMode = false).
    // If scheduledDayMask IS null, it's Interval (isIntervalMode = true).
    var isIntervalMode by remember { mutableStateOf(category.scheduledDayMask == null) }
    var selectedWeekdays by remember { mutableStateOf(category.scheduledDayMask ?: 0) }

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
        title = { Text(text = "Aktivität bearbeiten") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = selectedType.name,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Aktivitätstyp") },
                    leadingIcon = { Icon(Icons.Default.Category, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))
                
                // Scheduling Section
                Text("Zeitplan", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(8.dp))

                // Switch for Interval Mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isIntervalMode) "Intervall-Modus" else "Wochentage-Modus",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = isIntervalMode,
                        onCheckedChange = { isIntervalMode = it }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (isIntervalMode) {
                    // Interval Mode
                    OutlinedTextField(
                        value = repetitionRate,
                        onValueChange = { repetitionRate = it },
                        label = { Text("Wiederholen alle (Tage)") },
                        leadingIcon = { Icon(Icons.Default.Repeat, contentDescription = null) },
                        placeholder = { Text("0 = Einmalig") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    // Weekday Mode
                    Text("Wochentage wählen:", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val weekdays = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
                        weekdays.forEachIndexed { index, dayName ->
                            val bit = 1 shl index
                            val isSelected = (selectedWeekdays and bit) != 0
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedWeekdays = if (isSelected) {
                                        selectedWeekdays and bit.inv()
                                    } else {
                                        selectedWeekdays or bit
                                    }
                                },
                                label = { Text(dayName) },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = dailyTarget,
                    onValueChange = { dailyTarget = it },
                    label = { Text(dailyTargetLabel) },
                    leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = valuePerSet,
                    onValueChange = { valuePerSet = it },
                    label = { Text(valuePerSetLabel) },
                    leadingIcon = { 
                        Icon(
                            if (selectedType == ActivityType.TIME) Icons.Default.Timer else Icons.Default.Refresh, 
                            contentDescription = null
                        ) 
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                
                if (selectedType == ActivityType.WEIGHTED) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("Gewicht (z.B. kg)") },
                        leadingIcon = { Icon(Icons.Default.FitnessCenter, contentDescription = null) },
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
                    dailyTarget, 
                    valuePerSet, 
                    if (selectedType == ActivityType.WEIGHTED) weight else null,
                    repetitionRate,
                    if (!isIntervalMode) selectedWeekdays else null
                ) 
            }) {
                Text("Speichern")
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
fun EditSetDialog(
    workoutSet: WorkoutSet,
    categoryType: ActivityType, // Typ übergeben, um Gewichtsfeld zu steuern
    onDismiss: () -> Unit,
    onConfirm: (String, String?) -> Unit // Signatur für optionales Gewicht angepasst
) {
    var value by remember { mutableStateOf(workoutSet.valueCompleted.toString()) }
    // Gewicht als String initialisieren, nur wenn Typ WEIGHTED ist
    var weight by remember { mutableStateOf(if (categoryType == ActivityType.WEIGHTED) workoutSet.weightUsed?.toString() ?: "" else "") }

    val valueLabel = when (categoryType) {
        ActivityType.TIME -> "Dauer (Sek.)"
        else -> "Wiederholungen"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Satz bearbeiten") },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(valueLabel) },
                    leadingIcon = { 
                        Icon(
                            if (categoryType == ActivityType.TIME) Icons.Default.Timer else Icons.Default.Refresh, 
                            contentDescription = null
                        ) 
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                // Gewichtsfeld nur für WEIGHTED anzeigen
                if (categoryType == ActivityType.WEIGHTED) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("Gewicht (z.B. kg)") },
                        leadingIcon = { Icon(Icons.Default.FitnessCenter, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            // Gewicht nur übergeben, wenn Typ WEIGHTED ist
            Button(onClick = { onConfirm(value, if (categoryType == ActivityType.WEIGHTED) weight else null) }) {
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}