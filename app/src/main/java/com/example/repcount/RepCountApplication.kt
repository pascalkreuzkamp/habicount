package com.example.repcount

import android.app.Application
import android.app.NotificationChannel // Import hinzufügen
import android.app.NotificationManager // Import hinzufügen
import android.content.Context // Import hinzufügen
import android.os.Build // Import hinzufügen
import dagger.hilt.android.HiltAndroidApp

import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import javax.inject.Inject

@HiltAndroidApp
class RepCountApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    companion object {
        const val NFC_NOTIFICATION_CHANNEL_ID = "repcount_nfc_channel" // ID für den Channel
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel() // Channel beim App-Start erstellen
    }

    private fun createNotificationChannel() {
        // Erstelle den NotificationChannel, aber nur auf API 26+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "NFC Set Added" // Name im System-UI sichtbar
            val descriptionText = "Notifications shown when a set is added via NFC"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(NFC_NOTIFICATION_CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            // Registriere den Channel beim System; erneutes Registrieren hat keine Auswirkung
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}