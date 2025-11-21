package com.example.repcount.domain

import com.example.repcount.data.DailyVolume
import javax.inject.Inject
import kotlin.math.floor

interface VolumeStrategy {
    fun calculateDailyGoal(
        history: List<DailyVolume>,
        currentStreak: Int,
        yesterdayVolume: Int,
        yesterdayGoal: Int
    ): Int
}

class MwmaVolumeStrategy @Inject constructor() : VolumeStrategy {

    override fun calculateDailyGoal(
        history: List<DailyVolume>,
        currentStreak: Int,
        yesterdayVolume: Int,
        yesterdayGoal: Int
    ): Int {
        // 1. Calculate Weighted Moving Average (10 Days)
        // Take last 10 days, sort by date descending (newest first)
        val last10Days = history.sortedByDescending { it.date }.take(10)
        
        if (last10Days.isEmpty()) return 10 // Default start value

        var weightedSum = 0.0
        var weightTotal = 0
        
        // Weights: 10, 9, 8... for newest to oldest
        last10Days.forEachIndexed { index, dailyVolume ->
            val weight = 10 - index
            weightedSum += dailyVolume.volume * weight
            weightTotal += weight
        }

        val wma = if (weightTotal > 0) weightedSum / weightTotal else 0.0

        // 2. Consistency Multiplier
        val consistencyMultiplier = if (currentStreak >= 5) 1.05 else 1.0

        // 3. Performance Bonus
        val performanceBonus = if (yesterdayGoal > 0 && yesterdayVolume > yesterdayGoal * 1.2) 5 else 0

        // Formula: floor( (WMA * Consistency) + Bonus )
        return floor((wma * consistencyMultiplier) + performanceBonus).toInt()
    }
}
