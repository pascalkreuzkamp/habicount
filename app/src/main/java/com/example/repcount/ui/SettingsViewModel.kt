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
import com.example.repcount.data.GeneralActivityLogDao
import com.example.repcount.data.GeneralActivityTypeDao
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
                    setDao.clearTable()
                    logDao.clearTable()
                    generalTypeDao.clearTable()
                    generalLogDao.clearTable()

                    // B: ALLES NEU EINFÜGEN
                    // (Ignoriere IDs aus dem Backup, lass Room neue generieren)
                    // Hinweis: Da wir Listen einfügen, müssen wir die IDs der importierten
                    // Objekte auf 0 setzen, damit autoGenerate funktioniert.

                    // Map für Foreign-Key-Anpassung (WICHTIG!)
                    val categoryIdMap = mutableMapOf<Int, Long>()
                    val generalTypeIdMap = mutableMapOf<Int, Long>()

                    // Kategorien einfügen und ID-Änderungen mappen
                    backupData.categories.forEach { category ->
                        val oldId = category.id
                        val newId = categoryDao.insert(category.copy(id = 0)) // Neue ID wird generiert
                        categoryIdMap[oldId] = newId
                    }

                    // General Types einfügen und ID-Änderungen mappen
                    backupData.generalTypes.forEach { type ->
                        val oldId = type.id
                        val newId = generalTypeDao.insert(type.copy(id = 0))
                        generalTypeIdMap[oldId] = newId
                    }

                    // Sets mit angepassten Foreign Keys einfügen
                    val updatedSets = backupData.sets.mapNotNull { set ->
                        val newCategoryId = categoryIdMap[set.categoryId]?.toInt()
                        if (newCategoryId != null) {
                            set.copy(id = 0, categoryId = newCategoryId)
                        } else {
                            null // Verwaistes Set, nicht importieren
                        }
                    }
                    setDao.insertAll(updatedSets)

                    // General Logs mit angepassten Foreign Keys einfügen
                    val updatedGeneralLogs = backupData.generalLogs.mapNotNull { log ->
                        val newActivityTypeId = generalTypeIdMap[log.activityTypeId]?.toInt()
                        if (newActivityTypeId != null) {
                            log.copy(id = 0, activityTypeId = newActivityTypeId)
                        } else {
                            null // Verwaister Log, nicht importieren
                        }
                    }
                    generalLogDao.insertAll(updatedGeneralLogs)

                    // DailyLogs (haben keine FKs, einfach einfügen)
                    logDao.insertAll(backupData.dailyLogs.map { it.copy(date = it.date) }) // 'date' ist PK, kein autoGenerate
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