package com.example.repcount

import android.content.Intent
import android.net.Uri
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import com.example.repcount.data.ActivityType
import com.example.repcount.data.ExerciseCategory
import com.example.repcount.data.ExerciseCategoryDao
import com.example.repcount.data.WorkoutSet
import com.example.repcount.data.WorkoutSetDao
import com.example.repcount.data.UserProgressDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.text.Charsets

@AndroidEntryPoint
class NfcDispatcherActivity : ComponentActivity() {

    @Inject
    lateinit var exerciseCategoryDao: ExerciseCategoryDao

    @Inject
    lateinit var workoutSetDao: WorkoutSetDao

    @Inject
    lateinit var userProgressDao: UserProgressDao

    private val NOTIFICATION_ID = 1

    companion object {
        const val EXTRA_START_TIMER_CATEGORY_ID = "com.example.repcount.START_TIMER_CATEGORY_ID"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch(Dispatchers.IO) {
            handleIntent(intent)
        }
        finish()
    }

    private suspend fun handleIntent(intent: Intent?) {
        if (intent == null || NfcAdapter.ACTION_NDEF_DISCOVERED != intent.action) {
            return
        }

        Log.d("NfcDispatcherActivity", "NDEF Tag entdeckt!")
        val (action, categoryId) = extractActionAndIdFromIntent(intent)

        if (action != null && categoryId != null) {
            Log.d("NfcDispatcherActivity", "Aktion: $action, Gefundene Category ID: $categoryId")
            val category = exerciseCategoryDao.getCategoryById(categoryId).firstOrNull()

            if (category != null) {
                when (action) {
                    "addset" -> { 
                        Log.d("NfcDispatcherActivity", "Aktion 'addset' für Kategorie: ${category.name}")
                        val progress = userProgressDao.getProgressForCategorySync(category.id)
                        
                        if (progress != null && progress.currentVariationId != null) {
                            val newSet = WorkoutSet(
                                variationId = progress.currentVariationId,
                                valueCompleted = progress.repsPerSet,
                                weightUsed = if (category.activityType == ActivityType.WEIGHTED) progress.targetWeight else null,
                                timestamp = System.currentTimeMillis()
                            )
                            workoutSetDao.insert(newSet)
                            Log.d("NfcDispatcherActivity", "WorkoutSet eingefügt.")
                            withContext(Dispatchers.Main) {
                                vibrate(this@NfcDispatcherActivity)
                                showNotification(this@NfcDispatcherActivity, category, newSet)
                            }
                        } else {
                            Log.w("NfcDispatcherActivity", "Kein Fortschritt oder Variation für Kategorie ${category.name} gefunden.")
                            withContext(Dispatchers.Main) {
                                Toast.makeText(this@NfcDispatcherActivity, "Keine aktive Variation gefunden.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    "starttimer" -> { 
                        Log.d("NfcDispatcherActivity", "Aktion 'starttimer' für Kategorie: ${category.name}")
                        if (category.activityType == ActivityType.TIME) {
                            val mainActivityIntent = Intent(this@NfcDispatcherActivity, MainActivity::class.java).apply {
                                this.action = Intent.ACTION_VIEW
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(EXTRA_START_TIMER_CATEGORY_ID, categoryId)
                            }
                            startActivity(mainActivityIntent)
                            Log.d("NfcDispatcherActivity", "MainActivity gestartet mit Timer-Anforderung für ID $categoryId")
                            
                        } else {
                            Log.w("NfcDispatcherActivity", "Kategorie ${category.name} (ID $categoryId) ist keine Zeit-Aktivität.")
                            withContext(Dispatchers.Main) {
                                Toast.makeText(this@NfcDispatcherActivity, "Kann Timer nur für Zeit-Aktivitäten starten.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    else -> {
                         Log.w("NfcDispatcherActivity", "Unbekannte Aktion '$action' im Tag gefunden.")
                         withContext(Dispatchers.Main) {
                            Toast.makeText(this@NfcDispatcherActivity, "Unbekannte NFC Aktion", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            } else {
                 Log.w("NfcDispatcherActivity", "Keine Kategorie mit ID $categoryId gefunden.")
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@NfcDispatcherActivity, "Aktivität nicht gefunden (ID: $categoryId)", Toast.LENGTH_LONG).show()
                }
            }
        } else {
            Log.w("NfcDispatcherActivity", "Keine gültige RepCount URI im Tag gefunden.")
            withContext(Dispatchers.Main) {
                Toast.makeText(this@NfcDispatcherActivity, "Ungültiger NFC Tag", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun extractActionAndIdFromIntent(intent: Intent): Pair<String?, Int?> {
        val rawMessages: Array<android.os.Parcelable>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, android.os.Parcelable::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
        }

         if (rawMessages != null) {
            for (message in rawMessages) {
                if (message is NdefMessage) {
                    for (record in message.records) {
                        try {
                            val payloadBytes = record.payload
                            val textEncoding = if ((payloadBytes[0].toInt() and 128) == 0) Charsets.UTF_8 else Charsets.UTF_16
                            val languageCodeLength = payloadBytes[0].toInt() and 63
                            val textStartIndex = 1 + languageCodeLength
                            if (textStartIndex < payloadBytes.size) {
                                val text = String(payloadBytes, textStartIndex, payloadBytes.size - textStartIndex, textEncoding)
                                Log.d("NfcDispatcherActivity", "Gelesener Text vom Tag: $text")
                                val uri = Uri.parse(text)
                                if ("repcount".equals(uri.scheme, ignoreCase = true) &&
                                    ("addset".equals(uri.host, ignoreCase = true) || "starttimer".equals(uri.host, ignoreCase = true))) { 
                                    val idStr = uri.getQueryParameter("id")
                                    val action = uri.host
                                    return Pair(action?.lowercase(), idStr?.toIntOrNull())
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("NfcDispatcherActivity", "Fehler beim Parsen des NDEF Records", e)
                        }
                    }
                }
            }
        }
        return Pair(null, null)
    }

    private fun vibrate(context: android.content.Context) {
        val duration = 200L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager?
            vibratorManager?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as Vibrator?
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

    private fun showNotification(context: android.content.Context, category: ExerciseCategory, addedSet: WorkoutSet) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (NotificationManagerCompat.from(context).areNotificationsEnabled().not()) {
                Log.w("NfcDispatcherActivity", "Notifications sind deaktiviert.")
            }
        }

        val contentText = when (category.activityType) {
            ActivityType.TIME -> "${addedSet.valueCompleted} Sek. zu '${category.name}' hinzugefügt."
            ActivityType.WEIGHTED -> "${addedSet.valueCompleted} Wdh. @ ${addedSet.weightUsed ?: "-"} kg zu '${category.name}' hinzugefügt."
            ActivityType.REPETITION -> "${addedSet.valueCompleted} Wdh. zu '${category.name}' hinzugefügt."
        }

        val builder = NotificationCompat.Builder(context, RepCountApplication.NFC_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Satz hinzugefügt")
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
            Log.d("NfcDispatcherActivity", "Benachrichtigung gesendet.")
        } catch (e: SecurityException) {
            Log.e("NfcDispatcherActivity", "Fehlende Berechtigung zum Senden von Benachrichtigungen", e)
        }
    }
}