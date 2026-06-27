package com.godcutlate.jarvis

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class JarvisApplication : Application() {

    companion object {
        const val CHANNEL_ID = "jarvis_service_channel"
        const val NOTIFICATION_ID = 1001
        const val DEVELOPER = "GOD CUTLATE"
        const val AI_NAME = "Jarvis"
        const val WAKE_WORD = "jarvis"

        // Broadcast Actions
        const val ACTION_STATUS_UPDATE = "com.godcutlate.jarvis.STATUS_UPDATE"
        const val ACTION_COMMAND_LOG = "com.godcutlate.jarvis.COMMAND_LOG"
        const val EXTRA_STATUS = "status"
        const val EXTRA_LOG = "log"
        const val EXTRA_IS_USER = "is_user"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Jarvis AI Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Jarvis voice assistant background service"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }
}
