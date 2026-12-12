package com.example.repcount.domain

import javax.inject.Inject
import kotlin.math.roundToInt

interface ReadinessStrategy {
    fun adjustDailyGoal(baseGoal: Int, readiness: String): Int
}

class SimpleReadinessStrategy @Inject constructor() : ReadinessStrategy {
    override fun adjustDailyGoal(baseGoal: Int, readiness: String): Int {
        return when (readiness) {
            "STRONG" -> (baseGoal * 1.10).roundToInt()
            "TIRED" -> (baseGoal * 0.85).roundToInt()
            else -> baseGoal // NORMAL
        }
    }
}
