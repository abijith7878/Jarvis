package com.godcutlate.jarvis

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import android.telephony.SmsManager
import android.view.KeyEvent
import androidx.core.content.ContextCompat

class DeviceController(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var flashlightOn = false
    private var cameraId: String? = null

    init {
        try {
            cameraId = cameraManager.cameraIdList.firstOrNull()
        } catch (_: Exception) {}
    }

    // ── Volume ───────────────────────────────────────────────────────────────

    fun volumeUp(): String {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_RAISE,
            AudioManager.FLAG_SHOW_UI
        )
        return "Volume increased, Sir."
    }

    fun volumeDown(): String {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
        return "Volume decreased, Sir."
    }

    fun setVolume(percent: Int): String {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = (maxVol * percent / 100.0).toInt().coerceIn(0, maxVol)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
        return "Volume set to $percent percent, Sir."
    }

    fun mute(): String {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_MUTE,
            AudioManager.FLAG_SHOW_UI
        )
        return "Device muted, Sir."
    }

    fun unmute(): String {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_UNMUTE,
            AudioManager.FLAG_SHOW_UI
        )
        return "Device unmuted, Sir."
    }

    fun getRingerMode(): String {
        return when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "silent"
            AudioManager.RINGER_MODE_VIBRATE -> "vibrate"
            else -> "normal"
        }
    }

    fun setSilentMode(): String {
        audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
        return "Switched to silent mode, Sir."
    }

    fun setVibrateMode(): String {
        audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
        return "Switched to vibrate mode, Sir."
    }

    fun setNormalMode(): String {
        audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
        return "Switched to normal sound mode, Sir."
    }

    // ── Brightness ───────────────────────────────────────────────────────────

    fun setBrightness(percent: Int): String {
        return try {
            if (Settings.System.canWrite(context)) {
                val value = (255 * percent / 100.0).toInt().coerceIn(0, 255)
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    value
                )
                "Brightness set to $percent percent, Sir."
            } else {
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                "Please grant Write Settings permission to control brightness, Sir."
            }
        } catch (e: Exception) {
            "Unable to change brightness, Sir. ${e.message}"
        }
    }

    fun getBrightnessPercent(): Int {
        return try {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            (raw * 100 / 255.0).toInt()
        } catch (_: Exception) { 50 }
    }

    // ── Flashlight ───────────────────────────────────────────────────────────

    fun toggleFlashlight(): String {
        return try {
            flashlightOn = !flashlightOn
            cameraId?.let { cameraManager.setTorchMode(it, flashlightOn) }
            if (flashlightOn) "Flashlight activated, Sir." else "Flashlight deactivated, Sir."
        } catch (e: Exception) {
            "Unable to control flashlight, Sir."
        }
    }

    fun setFlashlight(on: Boolean): String {
        return try {
            flashlightOn = on
            cameraId?.let { cameraManager.setTorchMode(it, on) }
            if (on) "Flashlight on, Sir." else "Flashlight off, Sir."
        } catch (e: Exception) {
            "Unable to control flashlight, Sir."
        }
    }

    // ── WiFi ─────────────────────────────────────────────────────────────────

    fun openWifiSettings(): String {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        return "Opening Wi-Fi settings, Sir. Android 10+ requires manual toggle."
    }

    @Suppress("DEPRECATION")
    fun toggleWifi(): String {
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val wifiManager =
                context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val newState = !wifiManager.isWifiEnabled
            wifiManager.isWifiEnabled = newState
            if (newState) "Wi-Fi enabled, Sir." else "Wi-Fi disabled, Sir."
        } else {
            openWifiSettings()
        }
    }

    // ── Bluetooth ────────────────────────────────────────────────────────────

    fun toggleBluetooth(): String {
        return try {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val adapter = bm.adapter ?: return "Bluetooth is not available on this device, Sir."
            if (adapter.isEnabled) {
                @Suppress("DEPRECATION")
                adapter.disable()
                "Bluetooth disabled, Sir."
            } else {
                val intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                "Requesting to enable Bluetooth, Sir."
            }
        } catch (e: Exception) {
            "Unable to toggle Bluetooth, Sir."
        }
    }

    // ── Media controls ────────────────────────────────────────────────────────

    fun playMedia(): String {
        sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        return "Toggling media playback, Sir."
    }

    fun nextTrack(): String {
        sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        return "Skipping to next track, Sir."
    }

    fun previousTrack(): String {
        sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        return "Going to previous track, Sir."
    }

    private fun sendMediaKey(keyCode: Int) {
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    // ── Apps ─────────────────────────────────────────────────────────────────

    fun openApp(appName: String): String {
        val pm = context.packageManager
        val packages = pm.getInstalledApplications(0)
        val appNameLower = appName.lowercase().trim()

        val match = packages.firstOrNull { app ->
            pm.getApplicationLabel(app).toString().lowercase().contains(appNameLower)
        }

        return if (match != null) {
            val launchIntent = pm.getLaunchIntentForPackage(match.packageName)
            if (launchIntent != null) {
                launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(launchIntent)
                "Opening ${pm.getApplicationLabel(match)}, Sir."
            } else {
                "Cannot launch $appName, Sir."
            }
        } else {
            "I couldn't find $appName on your device, Sir."
        }
    }

    // ── Calls ────────────────────────────────────────────────────────────────

    fun makeCall(number: String): String {
        return try {
            val intent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$number")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Calling $number now, Sir."
        } catch (e: Exception) {
            "Unable to make call, Sir. CALL_PHONE permission may be needed."
        }
    }

    // ── SMS ──────────────────────────────────────────────────────────────────

    fun sendSms(number: String, message: String): String {
        return try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            smsManager?.sendTextMessage(number, null, message, null, null)
            "Message sent to $number, Sir."
        } catch (e: Exception) {
            "Unable to send SMS, Sir. ${e.message}"
        }
    }

    // ── Alarm & Timer ────────────────────────────────────────────────────────

    fun setAlarm(hour: Int, minute: Int, label: String = "Jarvis Alarm"): String {
        val intent = Intent(android.provider.AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(android.provider.AlarmClock.EXTRA_HOUR, hour)
            putExtra(android.provider.AlarmClock.EXTRA_MINUTES, minute)
            putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, label)
            putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        val amPm = if (hour < 12) "AM" else "PM"
        val h = if (hour > 12) hour - 12 else if (hour == 0) 12 else hour
        val m = minute.toString().padStart(2, '0')
        return "Alarm set for $h:$m $amPm, Sir."
    }

    fun setTimer(seconds: Int): String {
        val intent = Intent(android.provider.AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(android.provider.AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, "Jarvis Timer")
            putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        return when {
            seconds >= 3600 -> "Timer set for ${seconds / 3600} hour(s), Sir."
            seconds >= 60 -> "Timer set for ${seconds / 60} minute(s), Sir."
            else -> "Timer set for $seconds second(s), Sir."
        }
    }

    // ── Screen/Lock ──────────────────────────────────────────────────────────

    fun lockScreen(): String {
        // Requires Device Admin — open admin settings if not granted
        val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        return "To lock screen automatically, please enable Jarvis as a device administrator, Sir."
    }

    // ── Settings shortcuts ───────────────────────────────────────────────────

    fun openSettings(): String {
        val intent = Intent(Settings.ACTION_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        context.startActivity(intent)
        return "Opening device settings, Sir."
    }

    fun openDisplaySettings(): String {
        val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        context.startActivity(intent)
        return "Opening display settings, Sir."
    }

    fun openBatterySettings(): String {
        val intent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        context.startActivity(intent)
        return "Opening battery settings, Sir."
    }

    fun openBluetoothSettings(): String {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        context.startActivity(intent)
        return "Opening Bluetooth settings, Sir."
    }
}
