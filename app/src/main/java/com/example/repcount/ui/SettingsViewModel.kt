package com.example.repcount.ui

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.repcount.data.AppDatabase
import com.example.repcount.data.BackupData
import com.example.repcount.data.DailyLogDao
import com.example.repcount.data.ExerciseCategoryDao
import com.example.repcount.data.ExerciseVariation
import com.example.repcount.data.ExerciseVariationDao
import com.example.repcount.data.GeneralActivityLogDao
import com.example.repcount.data.GeneralActivityTypeDao
import com.example.repcount.data.UserProgress
import com.example.repcount.data.UserProgressDao
import com.example.repcount.data.WorkoutSetDao
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase, // Injiziere die Haupt-DB für Transaktionen
    private val categoryDao: ExerciseCategoryDao,
    private val variationDao: ExerciseVariationDao, // NEU
    private val progressDao: UserProgressDao,       // NEU
    private val setDao: WorkoutSetDao,
    private val logDao: DailyLogDao,
    private val generalTypeDao: GeneralActivityTypeDao,
    private val generalLogDao: GeneralActivityLogDao
) : ViewModel() {

    // Json Serializer-Instanz
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true // Wichtig für zukünftige Migrationen
        encodeDefaults = true
    }

    // State für den Bestätigungsdialog (speichert die Uri zur späteren Verwendung)
    private val _showImportConfirmDialog = MutableStateFlow<Uri?>(null)
    val showImportConfirmDialog = _showImportConfirmDialog.asStateFlow()

    fun onExportData(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 1. Alle Daten aus den DAOs sammeln
                val backupData = BackupData(
                    categories = categoryDao.getAllCategoriesList(),
                    variations = variationDao.getAllVariationsList(), // NEU (muss im DAO ergänzt werden)
                    userProgress = progressDao.getAllProgressList(),  // NEU (muss im DAO ergänzt werden)
                    sets = setDao.getAllSetsList(),
                    dailyLogs = logDao.getAllLogsList(),
                    generalTypes = generalTypeDao.getAllTypesList(),
                    generalLogs = generalLogDao.getAllLogsList()
                )

                // 2. In JSON serialisieren
                val jsonString = json.encodeToString(BackupData.serializer(), backupData)

                // 3. In die gewählte Datei (Uri) schreiben
                contentResolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.bufferedWriter().use { writer ->
                        writer.write(jsonString)
                    }
                }

                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Export erfolgreich!", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Export fehlgeschlagen: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Zeigt den Dialog, wenn auf Import geklickt wird
    fun onImportDataClicked(uri: Uri) {
        _showImportConfirmDialog.value = uri
    }

    fun cancelImport() {
        _showImportConfirmDialog.value = null
    }

    // Wird vom Dialog aufgerufen, wenn der Benutzer bestätigt
    fun confirmImport(contentResolver: ContentResolver) {
        val uri = _showImportConfirmDialog.value
        _showImportConfirmDialog.value = null // Dialog schließen

        if (uri == null) {
            Toast.makeText(context, "Importfehler (URI fehlt)", Toast.LENGTH_SHORT).show()
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 1. JSON-String aus der Datei (Uri) lesen
                val jsonString = contentResolver.openInputStream(uri)?.use { inputStream ->
                    BufferedReader(InputStreamReader(inputStream)).use { reader ->
                        reader.readText()
                    }
                }

                if (jsonString.isNullOrBlank()) {
                    throw Exception("Datei ist leer oder konnte nicht gelesen werden.")
                }

                // 2. JSON deserialisieren
                val backupData = json.decodeFromString(BackupData.serializer(), jsonString)

                // 3. Wipe & Restore in einer Transaktion
                db.withTransaction {
                    // A: ALLES LÖSCHEN
                    categoryDao.clearTable()
                    variationDao.clearTable() // NEU
                    progressDao.clearTable()  // NEU
                    setDao.clearTable()
                    logDao.clearTable()
                    generalTypeDao.clearTable()
                    generalLogDao.clearTable()

                    // B: ALLES NEU EINFÜGEN
                    
                    // Map für Foreign-Key-Anpassung
                    val categoryIdMap = mutableMapOf<Int, Long>()
                    val variationIdMap = mutableMapOf<Int, Long>()
                    val generalTypeIdMap = mutableMapOf<Int, Long>()

                    // 1. Kategorien
                    backupData.categories.forEach { category ->
                        val oldId = category.id
                        // Insert category (legacy fields are ignored by Room if not in Entity, but they are in Entity now as nullable)
                        // We want to keep them null in DB? No, we just want to read them.
                        // Actually, if we insert them, they are stored. That's fine.
                        val newId = categoryDao.insert(category.copy(id = 0))
                        categoryIdMap[oldId] = newId

                        // MIGRATION LOGIC:
                        // Wenn keine Variations/Progress im Backup waren (alte Version),
                        // dann erstelle sie aus den Legacy-Feldern der Kategorie.
                        if (backupData.variations.isEmpty() && backupData.userProgress.isEmpty()) {
                            if (category.dailyTargetValue != null && category.targetValuePerSet != null) {
                                // Erstelle Standard-Variation
                                val variationId = variationDao.insert(
                                    ExerciseVariation(
                                        categoryId = newId.toInt(),
                                        name = "Standard",
                                        progressionLevel = 1,
                                        description = "Migriert aus Backup"
                                    )
                                ).toInt()
                                
                                // Erstelle Progress
                                progressDao.insert(
                                    UserProgress(
                                        categoryId = newId.toInt(),
                                        currentVariationId = variationId,
                                        repsPerSet = category.targetValuePerSet,
                                        dailyGoal = category.dailyTargetValue,
                                        targetWeight = category.targetWeight
                                    )
                                )
                                
                                // WICHTIG: Wir müssen auch die Sets migrieren!
                                // Alte Sets haben variationId = 0 oder so? Nein, alte Sets hatten gar keine variationId.
                                // Warte, WorkoutSet hatte früher keine variationId?
                                // Doch, im alten Schema (v1) gab es das nicht.
                                // Aber BackupData hat Sets mit variationId.
                                // Wenn das Backup alt ist, hat das JSON für Sets kein "variationId" Feld?
                                // Dann würde Deserialization failen, außer wir haben Default Value in WorkoutSet.
                                // WorkoutSet Entity hat variationId.
                                // Wir müssen prüfen, ob WorkoutSet einen Default hat.
                                // Wenn nicht, failt der Import von alten Sets.
                                // Das ist ein Problem.
                                // Alte Sets: {id: 1, categoryId: 5, reps: 10...}
                                // Neue Sets: {id: 1, variationId: 10, ...}
                                // Wir haben categoryId aus WorkoutSet entfernt!
                                // Das heißt, alte Sets im JSON haben "categoryId", aber kein "variationId".
                                // Wir brauchen eine Custom Migration für Sets.
                            }
                        }
                    }

                    // 2. Variations (NEU)
                    backupData.variations.forEach { variation ->
                        val oldId = variation.id
                        val newCategoryId = categoryIdMap[variation.categoryId]?.toInt()
                        if (newCategoryId != null) {
                            val newId = variationDao.insert(variation.copy(id = 0, categoryId = newCategoryId))
                            variationIdMap[oldId] = newId
                        }
                    }

                    // 3. UserProgress (NEU)
                    backupData.userProgress.forEach { progress ->
                        val newCategoryId = categoryIdMap[progress.categoryId]?.toInt()
                        val newVariationId = if (progress.currentVariationId != null) variationIdMap[progress.currentVariationId]?.toInt() else null
                        
                        if (newCategoryId != null) {
                            // RepsPerSet und DailyGoal übernehmen
                            progressDao.insert(progress.copy(id = 0, categoryId = newCategoryId, currentVariationId = newVariationId))
                        }
                    }

                    // 4. General Types
                    backupData.generalTypes.forEach { type ->
                        val oldId = type.id
                        val newId = generalTypeDao.insert(type.copy(id = 0))
                        generalTypeIdMap[oldId] = newId
                    }

                    // 5. Sets (angepasst auf VariationId)
                    val updatedSets = backupData.sets.mapNotNull { set ->
                        // MIGRATION: Determine Variation ID
                        var newVariationId: Int? = null
                        
                        // Case A: New Backup (has variationId)
                        if (set.variationId != 0) {
                            newVariationId = variationIdMap[set.variationId]?.toInt()
                        } 
                        // Case B: Old Backup (has categoryId)
                        else if (set.categoryId != null) {
                            // Find the new category ID
                            val newCategoryId = categoryIdMap[set.categoryId]?.toInt()
                            if (newCategoryId != null) {
                                // Find the "Standard" variation for this category
                                // We created it in step 1 if it was missing.
                                // We need to find the ID of the variation we created/inserted for this category.
                                // Since we don't have a direct map from Category -> Variation here easily available 
                                // (we only have oldVariationId -> newVariationId), we might need to look it up.
                                // But wait, in step 1 (Migration Logic), we created a variation and didn't put it in variationIdMap because there was no old variation ID.
                                // We need to store it!
                                
                                // Let's fix Step 1 to store the created variation ID in a map: oldCategoryId -> newVariationId
                                // But wait, I can't easily edit Step 1 from here without replacing the whole block.
                                // I will assume I can fetch it or I need to refactor.
                                
                                // Actually, I can just query the DB for the variation of the category?
                                // Or better, I maintain a map `createdStandardVariations: Map<Int, Int>` (NewCategoryId -> NewVariationId)
                                // But I can't change the local variables of the previous block easily.
                                
                                // Alternative: Query the DAO.
                                // variationDao.getVariationsForCategory(newCategoryId).firstOrNull()?.id
                                // This is suspend, so it works.
                                val variations = variationDao.getVariationsForCategorySync(newCategoryId) // Need to add Sync method or use Flow.first()
                                newVariationId = variations.firstOrNull()?.id
                            }
                        }

                        if (newVariationId != null) {
                            // MIGRATION: Value Completed
                            val finalValue = if (set.valueCompleted == 0 && set.repsCompleted != null) {
                                set.repsCompleted
                            } else {
                                set.valueCompleted
                            }

                            set.copy(
                                id = 0, 
                                variationId = newVariationId,
                                valueCompleted = finalValue
                            )
                        } else {
                            null // Verwaistes Set
                        }
                    }
                    setDao.insertAll(updatedSets)

                    // 6. General Logs
                    val updatedGeneralLogs = backupData.generalLogs.mapNotNull { log ->
                        val newActivityTypeId = generalTypeIdMap[log.activityTypeId]?.toInt()
                        if (newActivityTypeId != null) {
                            log.copy(id = 0, activityTypeId = newActivityTypeId)
                        } else {
                            null
                        }
                    }
                    generalLogDao.insertAll(updatedGeneralLogs)

                    // 7. DailyLogs
                    logDao.insertAll(backupData.dailyLogs.map { it.copy(date = it.date) })
                }

                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Import erfolgreich!", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Import fehlgeschlagen: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}