package com.godcutlate.jarvis

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = context.getSharedPreferences("jarvis_settings", Context.MODE_PRIVATE)
            if (prefs.getBoolean("start_on_boot", false)) {
                val serviceIntent = Intent(context, JarvisService::class.java).apply {
                    action = JarvisService.ACTION_START
                }
                ContextCompat.startForegroundService(context, serviceIntent)
            }
        }
    }
}
