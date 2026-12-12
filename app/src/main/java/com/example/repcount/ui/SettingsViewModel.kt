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
    private val db: AppDatabase, // used for the restore transaction
    private val categoryDao: ExerciseCategoryDao,
    private val variationDao: ExerciseVariationDao,
    private val progressDao: UserProgressDao,
    private val setDao: WorkoutSetDao,
    private val logDao: DailyLogDao,
    private val generalTypeDao: GeneralActivityTypeDao,
    private val generalLogDao: GeneralActivityLogDao
) : ViewModel() {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true // keeps imports working when fields are added later
        encodeDefaults = true
    }

    // Holds the selected file until the user confirms the import
    private val _showImportConfirmDialog = MutableStateFlow<Uri?>(null)
    val showImportConfirmDialog = _showImportConfirmDialog.asStateFlow()

    fun onExportData(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val backupData = BackupData(
                    categories = categoryDao.getAllCategoriesList(),
                    variations = variationDao.getAllVariationsList(),
                    userProgress = progressDao.getAllProgressList(),
                    sets = setDao.getAllSetsList(),
                    dailyLogs = logDao.getAllLogsList(),
                    generalTypes = generalTypeDao.getAllTypesList(),
                    generalLogs = generalLogDao.getAllLogsList()
                )

                val jsonString = json.encodeToString(BackupData.serializer(), backupData)

                contentResolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.bufferedWriter().use { writer ->
                        writer.write(jsonString)
                    }
                }

                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Export finished", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun onImportDataClicked(uri: Uri) {
        _showImportConfirmDialog.value = uri
    }

    fun cancelImport() {
        _showImportConfirmDialog.value = null
    }

    // Called when the user confirms the import
    fun confirmImport(contentResolver: ContentResolver) {
        val uri = _showImportConfirmDialog.value
        _showImportConfirmDialog.value = null

        if (uri == null) {
            Toast.makeText(context, "Import failed (missing URI)", Toast.LENGTH_SHORT).show()
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val jsonString = contentResolver.openInputStream(uri)?.use { inputStream ->
                    BufferedReader(InputStreamReader(inputStream)).use { reader ->
                        reader.readText()
                    }
                }

                if (jsonString.isNullOrBlank()) {
                    throw Exception("The file is empty or could not be read.")
                }

                val backupData = json.decodeFromString(BackupData.serializer(), jsonString)

                // Wipe and restore in a single transaction
                db.withTransaction {
                    categoryDao.clearTable()
                    variationDao.clearTable()
                    progressDao.clearTable()
                    setDao.clearTable()
                    logDao.clearTable()
                    generalTypeDao.clearTable()
                    generalLogDao.clearTable()

                    // Old ID to new ID, used to remap foreign keys
                    val categoryIdMap = mutableMapOf<Int, Long>()
                    val variationIdMap = mutableMapOf<Int, Long>()
                    val generalTypeIdMap = mutableMapOf<Int, Long>()

                    // 1. Categories
                    backupData.categories.forEach { category ->
                        val oldId = category.id
                        val newId = categoryDao.insert(category.copy(id = 0))
                        categoryIdMap[oldId] = newId

                        // Backups from older versions have no variations or progress.
                        // Create them from the legacy fields of the category.
                        if (backupData.variations.isEmpty() && backupData.userProgress.isEmpty()) {
                            if (category.dailyTargetValue != null && category.targetValuePerSet != null) {
                                val variationId = variationDao.insert(
                                    ExerciseVariation(
                                        categoryId = newId.toInt(),
                                        name = "Standard",
                                        progressionLevel = 1,
                                        description = "Migrated from backup"
                                    )
                                ).toInt()

                                progressDao.insert(
                                    UserProgress(
                                        categoryId = newId.toInt(),
                                        currentVariationId = variationId,
                                        repsPerSet = category.targetValuePerSet,
                                        dailyGoal = category.dailyTargetValue,
                                        targetWeight = category.targetWeight
                                    )
                                )

                            }
                        }
                    }

                    // 2. Variations
                    backupData.variations.forEach { variation ->
                        val oldId = variation.id
                        val newCategoryId = categoryIdMap[variation.categoryId]?.toInt()
                        if (newCategoryId != null) {
                            val newId = variationDao.insert(variation.copy(id = 0, categoryId = newCategoryId))
                            variationIdMap[oldId] = newId
                        }
                    }

                    // 3. User progress
                    backupData.userProgress.forEach { progress ->
                        val newCategoryId = categoryIdMap[progress.categoryId]?.toInt()
                        val newVariationId = if (progress.currentVariationId != null) variationIdMap[progress.currentVariationId]?.toInt() else null

                        if (newCategoryId != null) {
                            progressDao.insert(progress.copy(id = 0, categoryId = newCategoryId, currentVariationId = newVariationId))
                        }
                    }

                    // 4. General Types
                    backupData.generalTypes.forEach { type ->
                        val oldId = type.id
                        val newId = generalTypeDao.insert(type.copy(id = 0))
                        generalTypeIdMap[oldId] = newId
                    }

                    // 5. Sets, remapped to the new variation IDs
                    val updatedSets = backupData.sets.mapNotNull { set ->
                        var newVariationId: Int? = null

                        // New backups reference a variation
                        if (set.variationId != 0) {
                            newVariationId = variationIdMap[set.variationId]?.toInt()
                        }
                        // Old backups only reference a category. Use the variation created for it in step 1.
                        else if (set.categoryId != null) {
                            val newCategoryId = categoryIdMap[set.categoryId]?.toInt()
                            if (newCategoryId != null) {

                                val variations = variationDao.getVariationsForCategorySync(newCategoryId)
                                newVariationId = variations.firstOrNull()?.id
                            }
                        }

                        if (newVariationId != null) {
                            // Old backups store the value in legacy fields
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
                            null // orphaned set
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
                    Toast.makeText(context, "Import finished", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Import failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}