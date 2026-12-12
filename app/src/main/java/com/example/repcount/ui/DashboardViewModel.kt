package com.example.repcount.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.repcount.data.ActivityType
import com.example.repcount.data.DailyLog
import com.example.repcount.data.DailyLogDao
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.ExerciseCategoryDao
import com.example.repcount.data.ExerciseVariation
import com.example.repcount.data.ExerciseVariationDao
import com.example.repcount.data.UserProgress
import com.example.repcount.data.UserProgressDao
import com.example.repcount.data.WorkoutSet
import com.example.repcount.data.WorkoutSetDao
import com.example.repcount.data.GeneralActivityLog
import com.example.repcount.data.GeneralActivityLogDao
import com.example.repcount.data.GeneralActivityType
import com.example.repcount.data.GeneralActivityTypeDao
import com.example.repcount.domain.ReadinessStrategy
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.LocalTime
import java.time.DayOfWeek
import java.time.Instant
import javax.inject.Inject

enum class TimerState {
    IDLE, COUNTDOWN, RUNNING, FINISHED
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val exerciseCategoryDao: ExerciseCategoryDao,
    private val workoutSetDao: WorkoutSetDao,
    private val dailyLogDao: DailyLogDao,
    private val generalActivityTypeDao: GeneralActivityTypeDao,
    private val generalActivityLogDao: GeneralActivityLogDao,
    private val exerciseVariationDao: ExerciseVariationDao,
    private val userProgressDao: UserProgressDao,
    private val readinessStrategy: ReadinessStrategy,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val WEEKLY_ACTIVITY_GOAL = 5

    // Currently selected date
    private val _currentDate = MutableStateFlow(LocalDate.now())
    val currentDate: StateFlow<LocalDate> = _currentDate.asStateFlow()

    // Timer state
    private val _timerState = MutableStateFlow(TimerState.IDLE)
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _timerTargetSeconds = MutableStateFlow(0)
    val timerTargetSeconds: StateFlow<Int> = _timerTargetSeconds.asStateFlow()

    private val _timerRemainingSeconds = MutableStateFlow(0f)
    val timerRemainingSeconds: StateFlow<Float> = _timerRemainingSeconds.asStateFlow()

    private val _countdownRemainingSeconds = MutableStateFlow(0)
    val countdownRemainingSeconds: StateFlow<Int> = _countdownRemainingSeconds.asStateFlow()

    private var timerJob: Job? = null
    private var currentTimerCategory: ExerciseCategory? = null

    // General activities
    val generalActivityTypes: StateFlow<List<GeneralActivityType>> =
        generalActivityTypeDao.getAllTypes()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val toggledGeneralActivities: StateFlow<Set<Int>> = _currentDate.flatMapLatest { date ->
        val startOfDay = getStartOfDay(date)
        generalActivityLogDao.getLogsForDay(startOfDay)
            .map { logs -> logs.map { it.activityTypeId }.toSet() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // Number of days this week on which every planned activity was completed
    @OptIn(ExperimentalCoroutinesApi::class)
    val weeklyProgress: StateFlow<Pair<Int, Int>> = _currentDate.flatMapLatest { currentDate ->
        val startOfWeek = currentDate.with(DayOfWeek.MONDAY)
        val endOfWeek = currentDate.with(DayOfWeek.SUNDAY)
        val startTs = getStartOfDay(startOfWeek)
        val endTs = getEndOfDay(endOfWeek)

        combine(
            generalActivityLogDao.getLogsForPeriod(startTs, endTs),
            workoutSetDao.getSetsForPeriod(startTs, endTs),
            exerciseCategoryDao.getAllCategories(),
            userProgressDao.getAllProgress(),
            exerciseVariationDao.getAllVariations()
        ) { logs, sets, categories, progressList, variations ->
            val activeDays = mutableSetOf<LocalDate>()

            // Map VariationId -> CategoryId
            val variationToCategoryMap = variations.associate { it.id to it.categoryId }

            // Map CategoryId -> Progress (Daily Goal)
            val progressMap = progressList.associateBy { it.categoryId }

            var currentDay = startOfWeek
            while (!currentDay.isAfter(endOfWeek)) {
                val dayStart = getStartOfDay(currentDay)
                val dayEnd = getEndOfDay(currentDay)

                // A logged general activity makes the day count as active
                val hasGeneralActivity = logs.any { it.date in dayStart..dayEnd }
                if (hasGeneralActivity) {
                    activeDays.add(currentDay)
                } else {
                    // Otherwise all exercises planned for that day must reach their goal
                    val scheduledCategories = categories.filter { category ->
                         isCategoryScheduled(category, currentDay)
                    }

                    if (scheduledCategories.isNotEmpty()) {
                        val allGoalsMet = scheduledCategories.all { category ->
                            val progress = progressMap[category.id]
                            val dailyGoal = progress?.dailyGoal ?: 0

                            if (dailyGoal <= 0) true // no goal counts as done
                            else {
                                val repsForCategory = sets.filter { set ->
                                    set.timestamp in dayStart..dayEnd &&
                                    variationToCategoryMap[set.variationId] == category.id
                                }.sumOf { it.valueCompleted }

                                repsForCategory >= dailyGoal
                            }
                        }

                        if (allGoalsMet) {
                            activeDays.add(currentDay)
                        }
                    }
                }
                currentDay = currentDay.plusDays(1)
            }

            val countInWeek = activeDays.size
            Pair(countInWeek, WEEKLY_ACTIVITY_GOAL)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Pair(0, WEEKLY_ACTIVITY_GOAL))

    // General statistics
    val weeklySetsCount: StateFlow<Int> = _currentDate.flatMapLatest { currentDate ->
        val startOfWeek = currentDate.with(DayOfWeek.MONDAY)
        val endOfWeek = currentDate.with(DayOfWeek.SUNDAY)
        val startTs = getStartOfDay(startOfWeek)
        val endTs = getEndOfDay(endOfWeek)
        workoutSetDao.countSetsBetween(startTs, endTs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val weeklySetCounts: StateFlow<List<com.example.repcount.data.DailySetCount>> = _currentDate.flatMapLatest { currentDate ->
        val startOfWeek = currentDate.with(DayOfWeek.MONDAY)
        val endOfWeek = currentDate.with(DayOfWeek.SUNDAY)
        val startTs = getStartOfDay(startOfWeek)
        val endTs = getEndOfDay(endOfWeek)
        workoutSetDao.getDailySetCounts(startTs, endTs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Global stats (heatmap, streak)
    val globalHeatmapData: StateFlow<Map<LocalDate, Int>> = combine(
        workoutSetDao.getDailySetCounts(getStartOfDay(LocalDate.now().minusDays(365)), getEndOfDay(LocalDate.now())),
        generalActivityLogDao.getLogsForPeriod(getStartOfDay(LocalDate.now().minusDays(365)), getEndOfDay(LocalDate.now()))
    ) { setCounts, logs ->
        val map = mutableMapOf<LocalDate, Int>()

        setCounts.forEach {
            val date = timestampToLocalDate(it.date)
            map[date] = (map[date] ?: 0) + it.count
        }

        logs.forEach {
            val date = timestampToLocalDate(it.date)
            map[date] = (map[date] ?: 0) + 1
        }
        map
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val globalStreak: StateFlow<Int> = globalHeatmapData.map { heatmap ->
        var current = LocalDate.now()
        // If nothing was logged today yet, the streak is counted from yesterday
        if ((heatmap[current] ?: 0) == 0) {
             current = current.minusDays(1)
        }

        var s = 0
        while ((heatmap[current] ?: 0) > 0) {
            s++
            current = current.minusDays(1)
        }
        s
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Dashboard items
    val dashboardItems: StateFlow<List<DashboardItem>> = combine(
        exerciseCategoryDao.getAllCategories(),
        userProgressDao.getAllProgressWithVariation(),
        _currentDate
    ) { categories, progressList, date -> Triple(categories, progressList, date) }
        .flatMapLatest { (categories, progressList, date) ->

            val filteredCategories = categories.filter { category ->
                isCategoryScheduled(category, date)
            }

            if (filteredCategories.isEmpty()) {
                MutableStateFlow(emptyList())
            } else {
                val categoryProgressFlows: List<Flow<DashboardItem>> = filteredCategories.map { category ->
                    val startOfDay = getStartOfDay(date)
                    val endOfDay = getEndOfDay(date)
                    val progressWithVariation = progressList.find { it.progress.categoryId == category.id }

                    // All sets of the category count towards the daily goal, regardless of variation.
                    val setsFlow: Flow<List<WorkoutSet>> = workoutSetDao.getSetsForDay(category.id, startOfDay, endOfDay)

                    setsFlow.map { sets ->
                        val valueToday = sets.sumOf { it.valueCompleted }
                        val weightToday = if (category.activityType == ActivityType.WEIGHTED && sets.isNotEmpty()) {
                            sets.mapNotNull { it.weightUsed }.average().toFloat()
                        } else {
                            null
                        }

                        DashboardItem(
                            category = category,
                            currentVariation = progressWithVariation?.variation,
                            userProgress = progressWithVariation?.progress,
                            valueToday = valueToday,
                            weightToday = weightToday
                        )
                    }
                }
                combine(categoryProgressFlows) { itemsArray ->
                    itemsArray.toList()
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Date navigation
    fun navigateToPreviousDay() {
        _currentDate.value = _currentDate.value.minusDays(1)
    }

    fun navigateToNextDay() {
        _currentDate.value = _currentDate.value.plusDays(1)
    }

    fun setCurrentDate(date: LocalDate) {
        if (date != _currentDate.value) {
            _currentDate.value = date
        }
    }

    fun addWorkoutSet(item: DashboardItem) {
        val progress = item.userProgress
        if (progress != null && progress.currentVariationId != null) {
             addWorkoutSetInternal(item.category, progress.currentVariationId, progress.repsPerSet, progress.targetWeight)
        } else {
            Log.w("DashboardViewModel", "Cannot add set: no UserProgress or variation for ${item.category.name}")
        }
    }

    private fun addWorkoutSetInternal(category: ExerciseCategory, variationId: Int, reps: Int, weight: Float?) {
         viewModelScope.launch {
            // Use the selected day with the current time of day, so sets can be added to past days.

            val selectedDate = _currentDate.value

            val currentTime = LocalTime.now()

            val combinedDateTime = selectedDate.atTime(currentTime)

            val newTimestamp = combinedDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

            val newSet = WorkoutSet(
                variationId = variationId,
                valueCompleted = reps,
                weightUsed = weight,
                timestamp = newTimestamp
            )
            workoutSetDao.insert(newSet)
        }
    }

    fun onGeneralActivityToggled(activityTypeId: Int, isNowToggled: Boolean) {
        viewModelScope.launch {
            val startOfDay = getStartOfDay(_currentDate.value)
            if (isNowToggled) {
                // The unique index on (activityTypeId, date) prevents duplicates
                try {
                     generalActivityLogDao.insert(
                         GeneralActivityLog(activityTypeId = activityTypeId, date = startOfDay)
                     )
                } catch (e: Exception) {
                    Log.w("DashboardViewModel", "Insert conflict for GeneralActivityLog likely, ignoring: ${e.message}")
                }
            } else {
                generalActivityLogDao.deleteLog(typeId = activityTypeId, date = startOfDay)
            }
        }
    }

    // Hides the activity from the selected day on. Past entries are kept.
    fun deactivateActivityFromDate(category: ExerciseCategory, deactivationStartDate: LocalDate) {
        viewModelScope.launch {
            val deactivationTimestamp = getStartOfDay(deactivationStartDate)

            // Only update if not deactivated yet or if the new date is earlier
            if (category.deactivationDate == null || deactivationTimestamp < category.deactivationDate!!) {
                exerciseCategoryDao.update(
                    category.copy(deactivationDate = deactivationTimestamp)
                )
            }
        }
    }

    fun addGeneralActivity(name: String) {
        if (name.isNotBlank()) {
            viewModelScope.launch {
                generalActivityTypeDao.insert(GeneralActivityType(name = name))
            }
        }
    }

    fun deleteGeneralActivity(activityType: GeneralActivityType) {
        viewModelScope.launch {
            generalActivityTypeDao.delete(activityType)
            // Logs are removed by the CASCADE foreign key
        }
    }

    fun startTimerFlow(category: ExerciseCategory) {
        viewModelScope.launch {
            val progress = userProgressDao.getProgressForCategorySync(category.id)
            if (progress == null || _timerState.value != TimerState.IDLE || category.activityType != ActivityType.TIME || progress.repsPerSet <= 0) {
                return@launch
            }

            currentTimerCategory = category
            _timerTargetSeconds.value = progress.repsPerSet
            _timerRemainingSeconds.value = progress.repsPerSet.toFloat()
            _countdownRemainingSeconds.value = 3

            timerJob = launch {
                _timerState.value = TimerState.COUNTDOWN
                for (i in 3 downTo 1) {
                    _countdownRemainingSeconds.value = i
                    delay(1000)
                }

                _timerState.value = TimerState.RUNNING
                val target = progress.repsPerSet
                val updateIntervalMs = 100L
                val totalSteps = (target * 1000 / updateIntervalMs).toInt()

                for (step in totalSteps downTo 0) {
                    _timerRemainingSeconds.value = step * updateIntervalMs / 1000f
                    delay(updateIntervalMs)
                }

                if (progress.currentVariationId != null) {
                    addWorkoutSetInternal(category, progress.currentVariationId, progress.repsPerSet, progress.targetWeight)
                }
                vibrate(context)
                _timerState.value = TimerState.FINISHED
                delay(1000)
                _timerState.value = TimerState.IDLE
                currentTimerCategory = null
            }
        }
    }

    fun cancelTimer() {
       timerJob?.cancel()
        timerJob = null
        _timerState.value = TimerState.IDLE
        currentTimerCategory = null
        _timerRemainingSeconds.value = 0f
        _countdownRemainingSeconds.value = 0
        _timerTargetSeconds.value = 0
    }

    private fun vibrate(context: Context) {
       val duration = 200L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager?
            vibratorManager?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator?
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(duration)
                }
            }
        }
    }

    suspend fun startTimerFromNfc(categoryId: Int) {
        val category = exerciseCategoryDao.getCategoryById(categoryId).firstOrNull()
        if (category != null) {
            Log.d("DashboardViewModel", "Starting timer via NFC for category: ${category.name}")
            startTimerFlow(category)
        } else {
            Log.w("DashboardViewModel", "Could not start timer via NFC, category ID $categoryId not found.")
        }
    }

    fun addActivity(
        name: String,
        type: ActivityType,
        dailyTarget: String,
        valuePerSet: String,
        weight: String?,
        repetitionRate: String,
        scheduledDayMask: Int?
    ) {
       viewModelScope.launch {
            val target = dailyTarget.toIntOrNull() ?: 0
            val value = valuePerSet.toIntOrNull() ?: 0
            val weightFloat = if (type == ActivityType.WEIGHTED) weight?.toFloatOrNull() else null

            val rate = repetitionRate.toIntOrNull() ?: 1

            // The schedule anchor is the selected day
            val anchorDate = getStartOfDay(_currentDate.value)

            if (name.isNotBlank()) {
                val newCategory = ExerciseCategory(
                    name = name,
                    activityType = type,
                    repetitionRateInDays = if (rate < 0) 1 else rate,
                    scheduleAnchorDate = if (rate > 1) System.currentTimeMillis() else 0L,
                    deactivationDate = null,
                    scheduledDayMask = scheduledDayMask
                )
                val categoryId = exerciseCategoryDao.insert(newCategory).toInt()

                // Every new category starts with one standard variation
                val variationId = exerciseVariationDao.insert(
                    ExerciseVariation(
                        categoryId = categoryId,
                        name = "Standard",
                        progressionLevel = 1,
                        description = "Standard"
                    )
                ).toInt()

                userProgressDao.insert(
                    UserProgress(
                        categoryId = categoryId,
                        currentVariationId = variationId,
                        repsPerSet = value,
                        dailyGoal = target,
                        targetWeight = weightFloat
                    )
                )
            }
        }
    }

    // Daily readiness
    private val _showReadinessDialog = MutableStateFlow(false)
    val showReadinessDialog: StateFlow<Boolean> = _showReadinessDialog.asStateFlow()

    init {
        checkReadinessForToday()
    }

    private fun checkReadinessForToday() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val startOfDay = getStartOfDay(today)
            val existingLog = dailyLogDao.getLogForDateSync(startOfDay)

            if (existingLog == null) {
                // Short delay so the dialog does not pop up during app start
                delay(1000)
                _showReadinessDialog.value = true
            }
        }
    }

    fun onReadinessSelected(readiness: String) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val startOfDay = getStartOfDay(today)

            dailyLogDao.insert(DailyLog(date = startOfDay, readiness = readiness))
            _showReadinessDialog.value = false

            val allProgress = userProgressDao.getAllProgressList()
            allProgress.forEach { progress ->
                val newGoal = readinessStrategy.adjustDailyGoal(progress.dailyGoal, readiness)
                if (newGoal != progress.dailyGoal) {
                    userProgressDao.update(progress.copy(dailyGoal = newGoal))
                }
            }
        }
    }

    fun dismissReadinessDialog() {
        _showReadinessDialog.value = false
    }

    private fun getStartOfDay(date: LocalDate): Long {
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun getEndOfDay(date: LocalDate): Long {
        return date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
    }

    private fun timestampToLocalDate(timestamp: Long): LocalDate {
        return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
    }

    private fun isCategoryScheduled(category: ExerciseCategory, date: LocalDate): Boolean {
        val currentTimestamp = getStartOfDay(date)
        if (category.deactivationDate != null && currentTimestamp >= category.deactivationDate!!) {
            return false
        }

        // Weekday mask: Monday = 1 shl 0 ... Sunday = 1 shl 6
        if (category.scheduledDayMask != null) {
            val dayBit = 1 shl (date.dayOfWeek.value - 1)
            return (category.scheduledDayMask!! and dayBit) != 0
        }

        // Interval schedule
        val rate = category.repetitionRateInDays
        return if (category.scheduleAnchorDate == 0L) {
            rate == 1
        } else {
            val anchorDate = java.time.Instant.ofEpochMilli(category.scheduleAnchorDate)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            val daysDifference = ChronoUnit.DAYS.between(anchorDate, date)

            if (daysDifference < 0) {
                false
            } else {
                when (rate) {
                    0 -> daysDifference == 0L
                    1 -> true
                    else -> (daysDifference % rate == 0L)
                }
            }
        }
    }
}