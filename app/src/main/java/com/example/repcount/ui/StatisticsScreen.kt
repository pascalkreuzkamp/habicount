package com.example.repcount.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.firstDayOfWeekFromLocale
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun StatisticsScreen(viewModel: StatisticsViewModel = hiltViewModel()) {
    val weeklyVolume by viewModel.weeklyVolume.collectAsState()
    // val levelUpHistory by viewModel.levelUpHistory.collectAsState() // Entfernt
    val heatmapData by viewModel.heatmapData.collectAsState()

    Column {
        Text(text = "Weekly Volume: $weeklyVolume")
        // Text(text = "Level Up History:") // Entfernt
        // levelUpHistory.forEach { ... } // Entfernt

        CalendarHeatmap(heatmapData = heatmapData)
    }
}

@Composable
fun CalendarHeatmap(heatmapData: Map<LocalDate, Int>) {
    val currentMonth = YearMonth.now()
    val startMonth = currentMonth.minusMonths(12)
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
            Day(day, reps)
        },
    )
}

@Composable
fun Day(day: CalendarDay, reps: Int) {
    Box(
        modifier = Modifier
            .aspectRatio(1f) // This is important for square-sizing
            .padding(2.dp)
            .background(
                color = when {
                    reps == 0 -> Color.LightGray
                    reps < 50 -> Color(0xFFC6E48B)
                    reps < 100 -> Color(0xFF7BC96F)
                    reps < 200 -> Color(0xFF239A3B)
                    else -> Color(0xFF196127)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(text = day.date.dayOfMonth.toString())
    }
}
