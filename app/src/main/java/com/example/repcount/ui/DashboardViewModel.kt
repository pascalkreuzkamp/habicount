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
import java.time.LocalTime // NEU
import java.time.DayOfWeek // NEU
import java.time.Instant   // NEU (für timestampToLocalDate)
import javax.inject.Inject

// Enum für den Timer-Status (bleibt gleich)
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
    private val exerciseVariationDao: ExerciseVariationDao, // NEU
    private val userProgressDao: UserProgressDao,           // NEU
    private val readinessStrategy: ReadinessStrategy,       // NEU
    @ApplicationContext private val context: Context
) : ViewModel() {

    // NEU: Wochenziel-Konstante
    private val WEEKLY_ACTIVITY_GOAL = 5

    // --- State für aktuelles Datum ---
    private val _currentDate = MutableStateFlow(LocalDate.now())
    val currentDate: StateFlow<LocalDate> = _currentDate.asStateFlow()

    // --- Timer States (bleiben gleich) ---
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

    // --- General Activity States ---
    val generalActivityTypes: StateFlow<List<GeneralActivityType>> =
        generalActivityTypeDao.getAllTypes()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class) // Sicherstellen, dass die Annotation da ist
    val toggledGeneralActivities: StateFlow<Set<Int>> = _currentDate.flatMapLatest { date ->
        val startOfDay = getStartOfDay(date)
        generalActivityLogDao.getLogsForDay(startOfDay)
            .map { logs -> logs.map { it.activityTypeId }.toSet() } // Wandelt die Log-Liste in ein Set von IDs um
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet()) // Default ist ein leeres Set

    // NEU: StateFlow für Wochenfortschritt
    @OptIn(ExperimentalCoroutinesApi::class)
    val weeklyProgress: StateFlow<Pair<Int, Int>> = _currentDate.flatMapLatest { currentDate ->
        // a. Woche definieren
        val startOfWeek = currentDate.with(DayOfWeek.MONDAY)
        val endOfWeek = currentDate.with(DayOfWeek.SUNDAY)
        val startTs = getStartOfDay(startOfWeek)
        val endTs = getEndOfDay(endOfWeek)

        // b. Daten-Flows kombinieren
        combine(
            generalActivityLogDao.getLogsForPeriod(startTs, endTs),
            workoutSetDao.getSetsForPeriod(startTs, endTs),
            exerciseCategoryDao.getAllCategories(),
            userProgressDao.getAllProgress(),
            exerciseVariationDao.getAllVariations() // NEU: Variations laden
        ) { logs, sets, categories, progressList, variations ->
            // c. "Aktive Tage" berechnen
            val activeDays = mutableSetOf<LocalDate>()
            
            // Map VariationId -> CategoryId
            val variationToCategoryMap = variations.associate { it.id to it.categoryId }
            
            // Map CategoryId -> Progress (Daily Goal)
            val progressMap = progressList.associateBy { it.categoryId }

            // Iteriere über jeden Tag der Woche
            var currentDay = startOfWeek
            while (!currentDay.isAfter(endOfWeek)) {
                val dayStart = getStartOfDay(currentDay)
                val dayEnd = getEndOfDay(currentDay)
                
                // 1. Check General Activities (Major Activities)
                val hasGeneralActivity = logs.any { it.date in dayStart..dayEnd }
                if (hasGeneralActivity) {
                    activeDays.add(currentDay)
                } else {
                    // 2. Check Training Exercises
                    // Finde alle Kategorien, die für diesen Tag geplant sind
                    val scheduledCategories = categories.filter { category ->
                         isCategoryScheduled(category, currentDay)
                    }

                    if (scheduledCategories.isNotEmpty()) {
                        // Prüfe, ob ALLE geplanten Kategorien erfüllt sind
                        val allGoalsMet = scheduledCategories.all { category ->
                            val progress = progressMap[category.id]
                            val dailyGoal = progress?.dailyGoal ?: 0
                            
                            if (dailyGoal <= 0) true // Kein Ziel -> als erfüllt betrachten (oder ignorieren?)
                            else {
                                // Berechne Reps für diese Category an diesem Tag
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

    // --- General Statistics ---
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

    // --- Global Stats (Heatmap, Streak) ---
    val globalHeatmapData: StateFlow<Map<LocalDate, Int>> = combine(
        workoutSetDao.getDailySetCounts(getStartOfDay(LocalDate.now().minusDays(365)), getEndOfDay(LocalDate.now())),
        generalActivityLogDao.getLogsForPeriod(getStartOfDay(LocalDate.now().minusDays(365)), getEndOfDay(LocalDate.now()))
    ) { setCounts, logs ->
        val map = mutableMapOf<LocalDate, Int>()
        
        // Add sets
        setCounts.forEach {
            val date = timestampToLocalDate(it.date)
            map[date] = (map[date] ?: 0) + it.count
        }
        
        // Add logs
        logs.forEach {
            val date = timestampToLocalDate(it.date)
            map[date] = (map[date] ?: 0) + 1
        }
        map
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val globalStreak: StateFlow<Int> = globalHeatmapData.map { heatmap ->
        var current = LocalDate.now()
        // Wenn heute noch nichts gemacht wurde, schauen wir ab gestern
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


    // --- Dashboard Items anpassen ---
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
                    // Finde den passenden Progress für diese Kategorie
                    val progressWithVariation = progressList.find { it.progress.categoryId == category.id }
                    
                    // Sets holen (jetzt basierend auf VariationId? Nein, wir wollen alle Sets der Kategorie für den Tag anzeigen, 
                    // egal welche Variation, um das Gesamtvolumen zu sehen? 
                    // Oder nur Sets der aktuellen Variation? 
                    // Dashboard zeigt "Heute: 30 / 50". Das Ziel ist meist für die aktuelle Variation.
                    // Aber wenn ich morgens Variation A mache und abends B, sollte beides zählen?
                    // Der Plan sagt: "UserProgress... dailyGoal".
                    // WorkoutSetDao.getSetsForDay filtert jetzt nach CategoryId (via Join). Das ist gut.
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

    // --- Navigationsfunktionen ---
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
        // Wir brauchen das UserProgress Objekt, um die Variation und Reps zu kennen
        val progress = item.userProgress
        if (progress != null && progress.currentVariationId != null) {
             addWorkoutSetInternal(item.category, progress.currentVariationId, progress.repsPerSet, progress.targetWeight) // NEU: targetWeight übergeben
        } else {
            Log.w("DashboardViewModel", "Kann Set nicht hinzufügen: Kein UserProgress oder Variation gefunden für ${item.category.name}")
            // Fallback oder Fehlerbehandlung? Für jetzt nichts tun.
        }
    }

    private fun addWorkoutSetInternal(category: ExerciseCategory, variationId: Int, reps: Int, weight: Float?) { // NEU: weight Parameter
         viewModelScope.launch {
            // --- START DER ÄNDERUNG ---

            // 1. Hole das aktuell im Dashboard ausgewählte Datum
            val selectedDate = _currentDate.value // Typ: LocalDate

            // 2. Hole die aktuelle Uhrzeit
            val currentTime = LocalTime.now()

            // 3. Kombiniere das ausgewählte Datum mit der aktuellen Uhrzeit
            val combinedDateTime = selectedDate.atTime(currentTime)

            // 4. Konvertiere dies in einen Long-Timestamp
            val newTimestamp = combinedDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

            // --- ENDE DER ÄNDERUNG ---

            val newSet = WorkoutSet(
                variationId = variationId,
                valueCompleted = reps,
                weightUsed = weight, // NEU: Verwende übergebenes Gewicht (aus UserProgress)
                timestamp = newTimestamp
            )
            workoutSetDao.insert(newSet)
        }
    }

    fun onGeneralActivityToggled(activityTypeId: Int, isNowToggled: Boolean) {
        viewModelScope.launch {
            val startOfDay = getStartOfDay(_currentDate.value) // Verwende das aktuell im ViewModel gesetzte Datum
            if (isNowToggled) {
                // Füge hinzu (ignoriert Fehler, falls schon vorhanden dank UNIQUE Index)
                try {
                     generalActivityLogDao.insert(
                         GeneralActivityLog(activityTypeId = activityTypeId, date = startOfDay)
                     )
                } catch (e: Exception) {
                    // Ignoriere Insert-Konflikte, falls der Eintrag schon existiert
                    Log.w("DashboardViewModel", "Insert conflict for GeneralActivityLog likely, ignoring: ${e.message}")
                }
            } else {
                // Entferne
                generalActivityLogDao.deleteLog(typeId = activityTypeId, date = startOfDay)
            }
        }
    }

    // Umbenannt von deleteActivity und Parameter hinzugefügt
    fun deactivateActivityFromDate(category: ExerciseCategory, deactivationStartDate: LocalDate) {
        viewModelScope.launch {
            // Hol den Start des Tages als Long-Timestamp
            val deactivationTimestamp = getStartOfDay(deactivationStartDate)

            // Nur updaten, wenn noch nicht deaktiviert oder das neue Datum früher ist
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
            // Zugehörige Logs werden durch CASCADE automatisch gelöscht
        }
    }

    fun startTimerFlow(category: ExerciseCategory) {
        // Wir brauchen den Progress für das Ziel
        viewModelScope.launch {
            val progress = userProgressDao.getProgressForCategorySync(category.id)
            if (progress == null || _timerState.value != TimerState.IDLE || category.activityType != ActivityType.TIME || progress.repsPerSet <= 0) {
                return@launch
            }
            
            currentTimerCategory = category
            _timerTargetSeconds.value = progress.repsPerSet // Ziel aus Progress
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

                // Set hinzufügen mit Variation und Reps aus Progress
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
            Log.d("DashboardViewModel", "Starte Timer via NFC für Kategorie: ${category.name}")
            startTimerFlow(category)
        } else {
            Log.w("DashboardViewModel", "Konnte Timer via NFC nicht starten, Kategorie ID $categoryId nicht gefunden.")
        }
    }

    fun addActivity(
        name: String,
        type: ActivityType,
        dailyTarget: String,
        valuePerSet: String,
        weight: String?,
        repetitionRate: String,
        scheduledDayMask: Int? // Added scheduledDayMask
    ) {
       viewModelScope.launch {
            val target = dailyTarget.toIntOrNull() ?: 0
            val value = valuePerSet.toIntOrNull() ?: 0
            val weightFloat = if (type == ActivityType.WEIGHTED) weight?.toFloatOrNull() else null
            
            val rate = repetitionRate.toIntOrNull() ?: 1

            // NEU: Ankerdatum ist das aktuell im Dashboard ausgewählte Datum
            val anchorDate = getStartOfDay(_currentDate.value)

            if (name.isNotBlank()) {
                // 1. Kategorie erstellen
                val newCategory = ExerciseCategory(
                    name = name,
                    activityType = type,
                    repetitionRateInDays = if (rate < 0) 1 else rate,
                    scheduleAnchorDate = if (rate > 1) System.currentTimeMillis() else 0L, // Changed logic
                    deactivationDate = null,
                    scheduledDayMask = scheduledDayMask // Save scheduledDayMask
                )
                val categoryId = exerciseCategoryDao.insert(newCategory).toInt()

                // 2. Standard-Variation erstellen
                val variationId = exerciseVariationDao.insert(
                    ExerciseVariation(
                        categoryId = categoryId,
                        name = "Standard", // Default Name
                        progressionLevel = 1,
                        description = "Standard Ausführung"
                    )
                ).toInt()

                // 3. UserProgress erstellen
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

    // --- Readiness Logic ---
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
                // Wait a bit to not show immediately on app launch (optional, but good UX)
                delay(1000)
                _showReadinessDialog.value = true
            }
        }
    }

    fun onReadinessSelected(readiness: String) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val startOfDay = getStartOfDay(today)

            // 1. Save Log
            dailyLogDao.insert(DailyLog(date = startOfDay, readiness = readiness))
            _showReadinessDialog.value = false

            // 2. Adjust Goals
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

    // ... existing helper methods ...

    private fun getStartOfDay(date: LocalDate): Long {
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun getEndOfDay(date: LocalDate): Long {
        return date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
    }

    // NEU: Hilfsfunktion Timestamp zu LocalDate
    private fun timestampToLocalDate(timestamp: Long): LocalDate {
        return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
    }

    private fun isCategoryScheduled(category: ExerciseCategory, date: LocalDate): Boolean {
        val currentTimestamp = getStartOfDay(date)
        if (category.deactivationDate != null && currentTimestamp >= category.deactivationDate!!) {
            return false
        }

        // 1. Check Weekday Mask
        if (category.scheduledDayMask != null) {
            // Monday=1 (1 shl 0), Tuesday=2 (1 shl 1), ... Sunday=64 (1 shl 6)
            // DayOfWeek.MONDAY.value is 1, SUNDAY is 7.
            // Shift amount = value - 1.
            val dayBit = 1 shl (date.dayOfWeek.value - 1)
            return (category.scheduledDayMask!! and dayBit) != 0
        }

        // 2. Check Interval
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
} // Ende der ViewModel-Klasse