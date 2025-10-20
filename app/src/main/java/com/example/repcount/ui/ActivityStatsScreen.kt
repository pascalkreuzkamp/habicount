package com.example.repcount.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.firstDayOfWeekFromLocale
import java.time.LocalDate
import java.time.YearMonth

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
                .padding(16.dp) // Zusätzliches Padding für den Inhalt
        ) {
            if (category == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Text(
                    "Gesamtvolumen: $totalVolume Wiederholungen",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    "Tägliche Wiederholungen (Heatmap):",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Heatmap für diese Kategorie anzeigen
                CategoryCalendarHeatmap(heatmapData = heatmapData)

                // Hier könnten weitere Grafiken hin (z.B. Liniendiagramm)
            }
        }
    }
}

// Kopiert von StatisticsScreen.kt und umbenannt, um Namenskonflikte zu vermeiden
 @Composable
fun CategoryCalendarHeatmap(heatmapData: Map<LocalDate, Int>) {
    val currentMonth = YearMonth.now()
    // Zeige die letzten 6 Monate oder passe es an
    val startMonth = currentMonth.minusMonths(6)
    val endMonth = currentMonth
    val firstDayOfWeek = firstDayOfWeekFromLocale()

    val state = rememberCalendarState(
        startMonth = startMonth,
        endMonth = endMonth,
        firstVisibleMonth = currentMonth,
        firstDayOfWeek = firstDayOfWeek
    )

    HorizontalCalendar(
        state = state,
        dayContent = { day ->
            val reps = heatmapData[day.date] ?: 0
            CategoryHeatmapDay(day, reps) // Eigene Day-Composable verwenden
        },
        // Optional: Monatstitel hinzufügen
        // monthHeader = { month -> ... }
    )
}

// Kopiert von StatisticsScreen.kt und umbenannt
 @Composable
fun CategoryHeatmapDay(day: CalendarDay, reps: Int) {
    // Simple visuelle Darstellung, kann beliebig angepasst werden
    val color = when {
        reps == 0 -> Color.LightGray.copy(alpha = 0.3f) // Leichter für inaktive Tage
        reps < 5 -> Color(0xFFC6E48B) // Beispielhafte Schwellenwerte
        reps < 10 -> Color(0xFF7BC96F)
        reps < 20 -> Color(0xFF239A3B)
        else -> Color(0xFF196127)
    }
    // Zeige nur Tage des aktuellen Monats farbig an (optional)
    val displayColor = if (day.position == com.kizitonwose.calendar.core.DayPosition.MonthDate) color else Color.Transparent

    Box(
        modifier = Modifier
            .aspectRatio(1f) // Quadratisch
            .padding(1.dp) // Kleiner Abstand
            .background(displayColor),
        contentAlignment = Alignment.Center
    ) {
        if (day.position == com.kizitonwose.calendar.core.DayPosition.MonthDate && reps > 0) {
             // Optional: Zeige die Reps-Zahl im Kasten an, wenn Platz ist
             // Text(text = reps.toString(), fontSize = 8.sp, color = Color.Black)
        } else if (day.position == com.kizitonwose.calendar.core.DayPosition.MonthDate) {
             // Optional: Zeige Tag des Monats an für leere Tage
             // Text(text = day.date.dayOfMonth.toString(), fontSize = 8.sp, color = Color.Gray)
        }
    }
}