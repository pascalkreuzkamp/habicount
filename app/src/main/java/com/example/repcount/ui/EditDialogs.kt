package com.example.repcount.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.WorkoutSet

 @Composable
fun EditActivityDialog(
    category: ExerciseCategory,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(category.name) }
    var dailyGoal by remember { mutableStateOf(category.dailyGoal.toString()) }
    var repsPerSet by remember { mutableStateOf(category.repsPerSet.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Aktivität bearbeiten") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = dailyGoal,
                    onValueChange = { dailyGoal = it },
                    label = { Text("Tagesziel") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = repsPerSet,
                    onValueChange = { repsPerSet = it },
                    label = { Text("Wdh. pro Satz") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name, dailyGoal, repsPerSet) }) {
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
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reps by remember { mutableStateOf(workoutSet.repsCompleted.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Satz bearbeiten") },
        text = {
            Column {
                OutlinedTextField(
                    value = reps,
                    onValueChange = { reps = it },
                    label = { Text("Wiederholungen") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(reps) }) {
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