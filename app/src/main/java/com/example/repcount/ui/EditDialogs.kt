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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.repcount.data.ActivityType
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.UserProgress // NEU
import com.example.repcount.data.WorkoutSet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditActivityDialog(
    category: ExerciseCategory,
    progress: UserProgress?, // NEU
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String?, String) -> Unit
) {
    var name by remember { mutableStateOf(category.name) }
    var dailyTarget by remember { mutableStateOf(progress?.dailyGoal?.toString() ?: "0") }
    var valuePerSet by remember { mutableStateOf(progress?.repsPerSet?.toString() ?: "0") }
    var weight by remember { mutableStateOf(progress?.targetWeight?.toString() ?: "") } // NEU: aus Progress
    var repetitionRate by remember { mutableStateOf(category.repetitionRateInDays.toString()) }
    val selectedType = category.activityType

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
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = selectedType.name,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Aktivitätstyp") },
                    modifier = Modifier.fillMaxWidth()
                )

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
                        value = weight,
                        onValueChange = { weight = it },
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
                    dailyTarget, 
                    valuePerSet, 
                    if (selectedType == ActivityType.WEIGHTED) weight else null,
                    repetitionRate // NEU: Parameter übergeben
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