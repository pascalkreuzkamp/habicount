package com.example.repcount

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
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
        const val NFC_NOTIFICATION_CHANNEL_ID = "repcount_nfc_channel"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        // Notification channels exist from API 26 on
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "NFC Set Added" // shown in the system settings
            val descriptionText = "Notifications shown when a set is added via NFC"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(NFC_NOTIFICATION_CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            // Registering an existing channel again is a no-op
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}