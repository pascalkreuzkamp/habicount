package com.example.repcount.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.entry.entryModelOf
import com.patrykandpatrick.vico.core.entry.entryOf
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.YearMonth
import java.time.DayOfWeek
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
import com.example.repcount.data.DailySetCount
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.IconButton

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}



@Composable
fun HeatmapGrid(
    heatmapData: Map<LocalDate, Int>,
    selectedDate: LocalDate,
    onDateClick: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val days = (0..76).map { today.minusDays(it.toLong()) }.reversed()
    val maxVal = heatmapData.values.maxOrNull() ?: 1

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val cellSize = 32.dp
        val spacing = 4.dp
        
        LazyHorizontalGrid(
            rows = GridCells.Fixed(7),
            modifier = Modifier
                .height(250.dp) 
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            items(days) { date ->
                val value = heatmapData[date] ?: 0
                val intensity = if (value == 0) 0f else (value.toFloat() / maxVal).coerceIn(0.3f, 1f)
                val isSelected = date == selectedDate
                
                Box(
                    modifier = Modifier
                        .size(cellSize)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                isSelected -> MaterialTheme.colorScheme.tertiary
                                value > 0 -> MaterialTheme.colorScheme.primary.copy(alpha = intensity)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        )
                        .clickable { onDateClick(date) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${date.dayOfMonth}",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (isSelected) MaterialTheme.colorScheme.onTertiary 
                                else if (value > 0) MaterialTheme.colorScheme.onPrimary 
                                else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun CalendarView(
    heatmapData: Map<LocalDate, Int>,
    selectedDate: LocalDate,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentYearMonth = YearMonth.now()
    val initialPage = Int.MAX_VALUE / 2
    val pagerState = rememberPagerState(initialPage = initialPage) { Int.MAX_VALUE }
    
    // Calculate the month for the current selected date to scroll to it initially?
    // Or just start at current month. User asked for "monatsweise".
    // Let's sync pager to selectedDate if it changes externally?
    // For now, just let user swipe.
    
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().wrapContentHeight()
        ) { page ->
            val pageOffset = page - initialPage
            val yearMonth = currentYearMonth.plusMonths(pageOffset.toLong())
            
            MonthView(
                yearMonth = yearMonth,
                heatmapData = heatmapData,
                selectedDate = selectedDate,
                onDateClick = onDateClick
            )
        }
    }
}

@Composable
fun MonthView(
    yearMonth: YearMonth,
    heatmapData: Map<LocalDate, Int>,
    selectedDate: LocalDate,
    onDateClick: (LocalDate) -> Unit
) {
    val daysInMonth = yearMonth.lengthOfMonth()
    val firstDayOfMonth = yearMonth.atDay(1)
    val dayOfWeekOffset = firstDayOfMonth.dayOfWeek.value - 1 // Mon = 0, Sun = 6
    
    val maxVal = heatmapData.values.maxOrNull() ?: 1
    
    Column(modifier = Modifier.padding(horizontal = 8.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        
        // Days Grid
        val totalCells = daysInMonth + dayOfWeekOffset
        val rows = (totalCells + 6) / 7
        
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // Weekday Headers
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So").forEach { day ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(text = day, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            for (row in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (col in 0..6) {
                        val cellIndex = row * 7 + col
                        val dayOfMonth = cellIndex - dayOfWeekOffset + 1
                        
                        if (dayOfMonth in 1..daysInMonth) {
                            val date = yearMonth.atDay(dayOfMonth)
                            val value = heatmapData[date] ?: 0
                            val intensity = if (value == 0) 0f else (value.toFloat() / maxVal).coerceIn(0.3f, 1f)
                            val isSelected = date == selectedDate
                            val isToday = date == LocalDate.now()
                            
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.tertiary
                                            value > 0 -> MaterialTheme.colorScheme.primary.copy(alpha = intensity)
                                            isToday -> MaterialTheme.colorScheme.surfaceContainerHighest // Highlight today if no activity
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    )
                                    .clickable { onDateClick(date) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$dayOfMonth",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onTertiary
                                            else if (value > 0) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyBarChart(
    weeklySetCounts: List<DailySetCount>,
    modifier: Modifier = Modifier
) {
    val maxCount = weeklySetCounts.maxOfOrNull { it.count } ?: 1
    val today = LocalDate.now()
    val startOfWeek = today.with(java.time.DayOfWeek.MONDAY)
    
    Row(
        modifier = modifier.fillMaxWidth().height(100.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        for (dayIndex in 0..6) {
            val dayDate = startOfWeek.plusDays(dayIndex.toLong())
            val dayTimestamp = dayDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val count = weeklySetCounts.find { it.date == dayTimestamp }?.count ?: 0
            
            val heightFraction = if (maxCount > 0) count.toFloat() / maxCount else 0f
            val isToday = dayDate == today
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.fillMaxHeight()
            ) {
                if (count > 0) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .weight(if (heightFraction == 0f) 0.01f else heightFraction, fill = false) // Use weight for height relative to max
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(
                            if (isToday) MaterialTheme.colorScheme.primary 
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dayDate.format(DateTimeFormatter.ofPattern("EE")), // Mo, Di, etc.
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun TrendChart(heatmapData: Map<LocalDate, Int>) {
    val sortedEntries = heatmapData.entries.sortedBy { it.key }.takeLast(14)
    val chartEntryModel = entryModelOf(
        sortedEntries.mapIndexed { index, entry ->
            entryOf(index.toFloat(), entry.value.toFloat())
        }
    )

    val horizontalAxisValueFormatter = AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
        val index = value.toInt()
        if (index in sortedEntries.indices) {
            val date = sortedEntries[index].key
            date.format(DateTimeFormatter.ofPattern("dd.MM"))
        } else {
            ""
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    
    Chart(
        chart = columnChart(
            columns = listOf(
                com.patrykandpatrick.vico.core.component.shape.LineComponent(
                    color = primaryColor.toArgb(),
                    thicknessDp = 16f,
                    shape = com.patrykandpatrick.vico.core.component.shape.Shapes.roundedCornerShape(
                        topLeftPercent = 50,
                        topRightPercent = 50,
                        bottomLeftPercent = 0,
                        bottomRightPercent = 0
                    )
                )
            )
        ),
        model = chartEntryModel,
        startAxis = rememberStartAxis(),
        bottomAxis = rememberBottomAxis(valueFormatter = horizontalAxisValueFormatter),
        modifier = Modifier
            .height(200.dp)
            .fillMaxWidth()
    )
}
