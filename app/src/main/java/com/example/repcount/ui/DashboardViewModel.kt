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
import com.example.repcount.data.DailyLogDao
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.ExerciseCategoryDao
import com.example.repcount.data.WorkoutSet
import com.example.repcount.data.WorkoutSetDao
import com.example.repcount.data.GeneralActivityLog
import com.example.repcount.data.GeneralActivityLogDao
import com.example.repcount.data.GeneralActivityType
import com.example.repcount.data.GeneralActivityTypeDao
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
    private val generalActivityTypeDao: GeneralActivityTypeDao, // NEU
    private val generalActivityLogDao: GeneralActivityLogDao,   // NEU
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
        // Korrektur: endTs muss das Ende des letzten Wochentages sein
        val endTs = getEndOfDay(endOfWeek)

        // b. Daten-Flows kombinieren
        combine(
            generalActivityLogDao.getLogsForPeriod(startTs, endTs),
            workoutSetDao.getSetsForPeriod(startTs, endTs),
            exerciseCategoryDao.getAllCategories() // Hole alle Kategorien für Zielwerte
        ) { logs, sets, categories ->
            // c. "Aktive Tage" berechnen
            val activeDays = mutableSetOf<LocalDate>()
            val categoryMap = categories.associateBy { it.id } // Map für schnellen Zugriff auf Ziele

            // Kriterium 1: Allgemeine Aktivitäten hinzufügen
            logs.forEach { log ->
                activeDays.add(timestampToLocalDate(log.date))
            }

            // Kriterium 2: Erreichte Trainingsziele hinzufügen
            // Gruppiere Sätze nach Tag
            val dailySets = sets.groupBy { timestampToLocalDate(it.timestamp) }

            dailySets.forEach { (day, setsForDay) ->
                // Gruppiere die Sätze des Tages nach Kategorie und summiere die Werte
                val categoryTotalsForDay = setsForDay.groupBy { it.categoryId }
                    .mapValues { catEntry -> catEntry.value.sumOf { it.valueCompleted } }

                // Prüfe, ob für diesen Tag *irgendein* aktives Ziel erreicht wurde
                val goalMetOnDay = categoryTotalsForDay.any { (catId, totalValue) ->
                    val category = categoryMap[catId]
                    // Prüfe, ob die Kategorie existiert, aktiv ist und ein Ziel > 0 hat
                    category != null && category.deactivationDate == null // Oder deine Logik für Aktivität
                            && category.dailyTargetValue > 0
                            && totalValue >= category.dailyTargetValue
                }

                if (goalMetOnDay) {
                    activeDays.add(day)
                }
            }

            // d. Ergebnis: Zähle aktive Tage innerhalb der definierten Woche
            // (Filterung auf Woche ist eigentlich durch die DB-Queries schon erfolgt,
            // aber zur Sicherheit doppelt prüfen)
            val countInWeek = activeDays.count { !it.isBefore(startOfWeek) && !it.isAfter(endOfWeek) }
            Pair(countInWeek, WEEKLY_ACTIVITY_GOAL)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Pair(0, WEEKLY_ACTIVITY_GOAL)) // Initialwert


    // --- Dashboard Items anpassen ---
    val dashboardItems: StateFlow<List<DashboardItem>> = combine(
        exerciseCategoryDao.getAllCategories(),
        _currentDate
    ) { categories, date -> Pair(categories, date) }
        .flatMapLatest { (categories, date) ->

            // Aktuellen Tag als Long für Vergleiche holen
            val currentTimestamp = getStartOfDay(date)

            val filteredCategories = categories.filter { category ->

                // 1. Prüfen, ob die Aktivität bereits deaktiviert wurde *vor* oder *an* diesem Tag
                if (category.deactivationDate != null && currentTimestamp >= category.deactivationDate!!) {
                    false // Aktivität ist für diesen Tag (und folgende) deaktiviert
                } else {
                    // 2. Prüfen, ob die Aktivität an diesem Tag überhaupt aktiv ist (AnchorDate + Rate)
                    val rate = category.repetitionRateInDays

                    // Fallback für Altdaten (wo Ankerdatum 0L ist - sollten durch Migration nicht mehr oft vorkommen)
                    if (category.scheduleAnchorDate == 0L) {
                         rate == 1 // Nur anzeigen, wenn täglich
                    } else {
                        val anchorDate = java.time.Instant.ofEpochMilli(category.scheduleAnchorDate)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                        val currentDate = date // 'date' ist _currentDate.value
                        val daysDifference = ChronoUnit.DAYS.between(anchorDate, currentDate)

                        // Aktivität darf nie vor ihrem Ankerdatum angezeigt werden
                        if (daysDifference < 0) {
                            false
                        } else {
                            // Logik basierend auf der Rate
                            when (rate) {
                                0 -> daysDifference == 0L // Einmalig am Ankerdatum
                                1 -> true               // Täglich ab Ankerdatum
                                else -> (daysDifference % rate == 0L) // Geplant alle X Tage
                            }
                        }
                    }
                }
            }

            // ... (Rest der Logik mit categoryProgressFlows bleibt gleich) ...
            if (filteredCategories.isEmpty()) { // Verwende filteredCategories
                MutableStateFlow(emptyList())
            } else {
                val categoryProgressFlows: List<Flow<DashboardItem>> = filteredCategories.map { category -> // Verwende filteredCategories
                    val startOfDay = getStartOfDay(date) // 'date' verwenden, nicht currentTimestamp
                    val endOfDay = getEndOfDay(date)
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
       addWorkoutSetInternal(item.category)
    }

    private fun addWorkoutSetInternal(category: ExerciseCategory) {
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
                categoryId = category.id,
                valueCompleted = category.targetValuePerSet,
                weightUsed = if (category.activityType == ActivityType.WEIGHTED) category.targetWeight else null,
                timestamp = newTimestamp // Verwende den neu berechneten Timestamp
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
        if (_timerState.value != TimerState.IDLE || category.activityType != ActivityType.TIME || category.targetValuePerSet <= 0) {
            return
        }
        
        currentTimerCategory = category
        _timerTargetSeconds.value = category.targetValuePerSet
        _timerRemainingSeconds.value = category.targetValuePerSet.toFloat()
        _countdownRemainingSeconds.value = 3

        timerJob = viewModelScope.launch {
            _timerState.value = TimerState.COUNTDOWN
            for (i in 3 downTo 1) {
                _countdownRemainingSeconds.value = i
                delay(1000)
            }

            _timerState.value = TimerState.RUNNING
            val target = category.targetValuePerSet
            val updateIntervalMs = 100L
            val totalSteps = (target * 1000 / updateIntervalMs).toInt()

            for (step in totalSteps downTo 0) {
                _timerRemainingSeconds.value = step * updateIntervalMs / 1000f
                delay(updateIntervalMs)
            }

            currentTimerCategory?.let { addWorkoutSetInternal(it) }
            vibrate(context)
            _timerState.value = TimerState.FINISHED
            delay(1000)
            _timerState.value = TimerState.IDLE
            currentTimerCategory = null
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
        repetitionRate: String
    ) {
       viewModelScope.launch {
            val target = dailyTarget.toIntOrNull() ?: 0
            val value = valuePerSet.toIntOrNull() ?: 0
            val weightFloat = if (type == ActivityType.WEIGHTED) weight?.toFloatOrNull() else null
            
            val rate = repetitionRate.toIntOrNull() ?: 1

            // NEU: Ankerdatum ist das aktuell im Dashboard ausgewählte Datum
            val anchorDate = getStartOfDay(_currentDate.value)

            if (name.isNotBlank()) {
                exerciseCategoryDao.insert(
                    ExerciseCategory(
                        name = name,
                        activityType = type,
                        dailyTargetValue = target,
                        targetValuePerSet = value,
                        targetWeight = weightFloat,
                        repetitionRateInDays = if (rate < 0) 1 else rate,
                        scheduleAnchorDate = anchorDate,
                        deactivationDate = null // NEU: Explizit null setzen
                        // Entfernt: isActive = true
                    )
                )
            }
        }
    }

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
} // Ende der ViewModel-Klasse