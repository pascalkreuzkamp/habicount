package com.example.repcount.ui

// Unbenötigte Imports entfernen (Calendar, Box, background, etc.)
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn // Hinzugefügt
import androidx.compose.foundation.lazy.items // Hinzugefügt
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController // Hinzugefügt
import com.example.repcount.data.ExerciseCategory // Hinzugefügt

 @OptIn(ExperimentalMaterial3Api::class) // Für TopAppBar
 @Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel = hiltViewModel(),
    navController: NavController // Hinzugefügt
) {
    // weeklyVolume entfernt
    // heatmapData entfernt
    val categories by viewModel.categories.collectAsState() // Geändert

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Statistiken") }) // Titel hinzugefügt
        }
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues)) { // Column statt direkt LazyColumn für Padding
            if (categories.isEmpty()) {
                Text(
                    text = "Füge zuerst Aktivitäten im Dashboard hinzu.",
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.padding(top = 8.dp)) { // Padding oben für Abstand zur AppBar
                    items(categories) { category ->
                        CategoryStatsItem(
                            category = category,
                            onClick = {
                                navController.navigate("activity_stats/${category.id}") // Navigation zur neuen Route
                            }
                        )
                    }
                }
            }
        }
    }
}

 @Composable
fun CategoryStatsItem(
    category: ExerciseCategory,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp) // Angepasstes Padding
            .clickable { onClick() }
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMedium // Angepasster Style
            )
            // Hier könnten später noch Mini-Infos hin (z.B. Gesamt-Reps)
        }
    }
}

// CalendarHeatmap und Day Composables entfernt