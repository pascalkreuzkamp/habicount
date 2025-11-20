package com.example.repcount.ui

// import androidx.compose.foundation.background // Auskommentieren oder entfernen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
// import androidx.compose.foundation.layout.aspectRatio // Auskommentieren oder entfernen
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
// import androidx.compose.ui.graphics.Color // Auskommentieren oder entfernen
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.compose.foundation.layout.fillMaxWidth
import com.example.repcount.data.ActivityType
import com.patrykandpatrick.vico.compose.axis.horizontal.bottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.startAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.core.entry.entryModelOf
import com.patrykandpatrick.vico.core.entry.entryOf
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter

// Kalender-Imports auskommentieren oder entfernen:
// import com.kizitonwose.calendar.compose.HorizontalCalendar
// import com.kizitonwose.calendar.compose.rememberCalendarState
// import com.kizitonwose.calendar.core.CalendarDay
// import com.kizitonwose.calendar.core.firstDayOfWeekFromLocale
// import java.time.LocalDate // Wird noch vom ViewModel verwendet
// import java.time.YearMonth // Auskommentieren oder entfernen


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityStatsScreen(
    categoryId: Int,
    navController: NavController,
    viewModel: ActivityStatsViewModel = hiltViewModel()
) {
    val category by viewModel.category.collectAsState()
    val heatmapData by viewModel.heatmapData.collectAsState()
    val totalVolume by viewModel.totalVolume.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(category?.name ?: "Statistik") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zurück")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            if (category == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                val unitSuffix = when (category!!.activityType) {
                    ActivityType.TIME -> "Sekunden"
                    else -> "Wiederholungen"
                }

                Text(
                    "Gesamtvolumen: $totalVolume $unitSuffix",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(16.dp))

                // --- Kalender auskommentiert ---
                /*
                Text(
                    "Tägliche $unitSuffix (Heatmap):",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Heatmap für diese Kategorie anzeigen
                CategoryCalendarHeatmap(heatmapData = heatmapData)
                */
                // --- Bis hier ---

                Text(
                    "Tägliche $unitSuffix:",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (heatmapData.isNotEmpty()) {
                    val sortedEntries = heatmapData.entries.sortedBy { it.key }
                    val chartEntryModel = entryModelOf(
                        sortedEntries.mapIndexed { index, entry ->
                            entryOf(index.toFloat(), entry.value.toFloat())
                        }
                    )

                    val horizontalAxisValueFormatter = AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
                        val index = value.toInt()
                        if (index in sortedEntries.indices) {
                            val date = sortedEntries[index].key
                            date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM"))
                        } else {
                            ""
                        }
                    }

                    Chart(
                        chart = columnChart(),
                        model = chartEntryModel,
                        startAxis = startAxis(),
                        bottomAxis = bottomAxis(valueFormatter = horizontalAxisValueFormatter),
                        modifier = Modifier.height(200.dp).fillMaxWidth()
                    )
                } else {
                     Text("Keine Daten verfügbar")
                }
            }
        }
    }
}

/*
// Gesamte Funktion auskommentieren oder löschen
 @Composable
fun CategoryCalendarHeatmap(heatmapData: Map<LocalDate, Int>) {
    // ... (Implementierung) ...
}
*/

/*
// Gesamte Funktion auskommentieren oder löschen
 @Composable
fun CategoryHeatmapDay(day: CalendarDay, reps: Int) {
    // ... (Implementierung) ...
}
*/