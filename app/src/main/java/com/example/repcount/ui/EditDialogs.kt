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
    onConfirm: (String, String, String, String?, String, Int?) -> Unit
) {
    var name by remember { mutableStateOf(category.name) }
    var dailyTarget by remember { mutableStateOf(progress?.dailyGoal?.toString() ?: "0") }
    var valuePerSet by remember { mutableStateOf(progress?.repsPerSet?.toString() ?: "0") }
    var weight by remember { mutableStateOf(progress?.targetWeight?.toString() ?: "") }
    var repetitionRate by remember { mutableStateOf(category.repetitionRateInDays.toString()) }
    val selectedType = category.activityType

    // A weekday mask means weekday mode, no mask means interval mode.
    var isIntervalMode by remember { mutableStateOf(category.scheduledDayMask == null) }
    var selectedWeekdays by remember { mutableStateOf(category.scheduledDayMask ?: 0) }

    val dailyTargetLabel = when (selectedType) {
        ActivityType.TIME -> "Daily goal (s)"
        else -> "Daily goal (reps)"
    }
    val valuePerSetLabel = when (selectedType) {
        ActivityType.TIME -> "Duration per set (s)"
        else -> "Reps per set"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Edit activity") },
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
                    label = { Text("Activity type") },
                    leadingIcon = { Icon(Icons.Default.Category, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text("Schedule", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isIntervalMode) "Interval mode" else "Weekday mode",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = isIntervalMode,
                        onCheckedChange = { isIntervalMode = it }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (isIntervalMode) {
                    OutlinedTextField(
                        value = repetitionRate,
                        onValueChange = { repetitionRate = it },
                        label = { Text("Repeat every (days)") },
                        leadingIcon = { Icon(Icons.Default.Repeat, contentDescription = null) },
                        placeholder = { Text("0 = once") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text("Choose weekdays:", style = MaterialTheme.typography.bodySmall)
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
                        label = { Text("Weight (kg)") },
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
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditSetDialog(
    workoutSet: WorkoutSet,
    categoryType: ActivityType,
    onDismiss: () -> Unit,
    onConfirm: (String, String?) -> Unit
) {
    var value by remember { mutableStateOf(workoutSet.valueCompleted.toString()) }
    var weight by remember { mutableStateOf(if (categoryType == ActivityType.WEIGHTED) workoutSet.weightUsed?.toString() ?: "" else "") }

    val valueLabel = when (categoryType) {
        ActivityType.TIME -> "Duration (s)"
        else -> "Repetitions"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Edit set") },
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
                if (categoryType == ActivityType.WEIGHTED) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("Weight (kg)") },
                        leadingIcon = { Icon(Icons.Default.FitnessCenter, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(value, if (categoryType == ActivityType.WEIGHTED) weight else null) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}