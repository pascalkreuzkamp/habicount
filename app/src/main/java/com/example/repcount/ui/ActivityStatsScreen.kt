package com.example.repcount.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.repcount.data.ActivityType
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
import java.time.temporal.ChronoUnit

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
    val maxWeight by viewModel.maxWeight.collectAsState()
    val currentStreak by viewModel.currentStreak.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(category?.name ?: "Statistik") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (category == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // 1. Key Metrics Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCard(
                        title = "Streak",
                        value = "$currentStreak Tage",
                        icon = Icons.Default.LocalFireDepartment,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Max Gewicht",
                        value = "${maxWeight.toInt()} kg",
                        icon = Icons.Default.FitnessCenter,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                StatCard(
                    title = "Gesamtvolumen",
                    value = "$totalVolume ${if (category!!.activityType == ActivityType.TIME) "Sek." else "Wdh."}",
                    icon = Icons.Default.Timeline,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                // 2. Heatmap
                Text(
                    "Aktivität (Letzte 3 Monate)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                HeatmapGrid(heatmapData = heatmapData)

                Spacer(modifier = Modifier.height(24.dp))

                // 3. Trend Chart
                Text(
                    "Verlauf",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                if (heatmapData.isNotEmpty()) {
                    TrendChart(heatmapData = heatmapData)
                } else {
                    Text("Keine Daten verfügbar", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                }
                
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(text = title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun HeatmapGrid(heatmapData: Map<LocalDate, Int>) {
    // Generate last 90 days
    val today = LocalDate.now()
    val days = (0..90).map { today.minusDays(it.toLong()) }.reversed()

    // Determine max value for color scaling
    val maxVal = heatmapData.values.maxOrNull() ?: 1

    LazyHorizontalGrid(
        rows = GridCells.Fixed(7),
        modifier = Modifier
            .height(160.dp) // 7 * 20dp + spacing
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(days) { date ->
            val value = heatmapData[date] ?: 0
            val intensity = if (value == 0) 0f else (value.toFloat() / maxVal).coerceIn(0.2f, 1f)
            
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (value > 0) MaterialTheme.colorScheme.primary.copy(alpha = intensity)
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
            )
        }
    }
}

@Composable
fun TrendChart(heatmapData: Map<LocalDate, Int>) {
    val sortedEntries = heatmapData.entries.sortedBy { it.key }.takeLast(14) // Show last 14 entries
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

    Chart(
        chart = columnChart(),
        model = chartEntryModel,
        startAxis = rememberStartAxis(),
        bottomAxis = rememberBottomAxis(valueFormatter = horizontalAxisValueFormatter),
        modifier = Modifier
            .height(200.dp)
            .fillMaxWidth()
    )
}