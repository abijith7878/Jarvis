package com.godcutlate.jarvis

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class CommandProcessor(private val context: Context) {

    private val deviceController = DeviceController(context)
    private val aiManager = AIManager(context)
    private val scope = CoroutineScope(Dispatchers.Main)

    fun process(command: String, onResponse: (String) -> Unit) {
        val cmd = command.lowercase().trim()

        // Try local device commands first
        val localResponse = handleDeviceCommand(cmd)
        if (localResponse != null) {
            onResponse(localResponse)
            return
        }

        // Otherwise send to AI
        scope.launch {
            val response = aiManager.getResponse(command)
            onResponse(response)
        }
    }

    private fun handleDeviceCommand(cmd: String): String? {

        // ── Volume ────────────────────────────────────────────────────────────
        if (cmd.contains("volume up") || cmd.contains("increase volume") || cmd.contains("turn up the volume") || cmd.contains("louder"))
            return deviceController.volumeUp()

        if (cmd.contains("volume down") || cmd.contains("decrease volume") || cmd.contains("turn down the volume") || cmd.contains("quieter") || cmd.contains("lower the volume"))
            return deviceController.volumeDown()

        if (cmd.contains("mute") && !cmd.contains("unmute"))
            return deviceController.mute()

        if (cmd.contains("unmute") || cmd.contains("turn off mute"))
            return deviceController.unmute()

        if (cmd.contains("silent mode") || cmd.contains("no sound") || cmd.contains("silence"))
            return deviceController.setSilentMode()

        if (cmd.contains("vibrate mode") || cmd.contains("vibration mode"))
            return deviceController.setVibrateMode()

        if (cmd.contains("normal sound") || cmd.contains("normal mode") || cmd.contains("ring mode"))
            return deviceController.setNormalMode()

        // "set volume to X percent"
        val volPercentRegex = Regex("(?:set|put)\\s+(?:the\\s+)?volume\\s+(?:to\\s+)?(\\d+)(?:\\s*%|\\s+percent)?")
        volPercentRegex.find(cmd)?.let {
            val pct = it.groupValues[1].toIntOrNull() ?: return@let
            return deviceController.setVolume(pct.coerceIn(0, 100))
        }

        // ── Brightness ────────────────────────────────────────────────────────
        val brightRegex = Regex("(?:set|put|change)\\s+(?:the\\s+)?brightness\\s+(?:to\\s+)?(\\d+)(?:\\s*%|\\s+percent)?")
        brightRegex.find(cmd)?.let {
            val pct = it.groupValues[1].toIntOrNull() ?: return@let
            return deviceController.setBrightness(pct.coerceIn(0, 100))
        }

        if (cmd.contains("max brightness") || cmd.contains("full brightness") || cmd.contains("brightest"))
            return deviceController.setBrightness(100)

        if (cmd.contains("min brightness") || cmd.contains("lowest brightness") || cmd.contains("dim screen"))
            return deviceController.setBrightness(10)

        // ── Flashlight ────────────────────────────────────────────────────────
        if ((cmd.contains("turn on") || cmd.contains("enable") || cmd.contains("activate") || cmd.contains("switch on")) && cmd.contains("flash"))
            return deviceController.setFlashlight(true)

        if ((cmd.contains("turn off") || cmd.contains("disable") || cmd.contains("deactivate") || cmd.contains("switch off")) && cmd.contains("flash"))
            return deviceController.setFlashlight(false)

        if (cmd.contains("flashlight") || cmd.contains("torch"))
            return deviceController.toggleFlashlight()

        // ── WiFi ──────────────────────────────────────────────────────────────
        if (cmd.contains("wifi") || cmd.contains("wi-fi") || cmd.contains("wireless")) {
            if (cmd.contains("open") || cmd.contains("settings"))
                return deviceController.openWifiSettings()
            return deviceController.toggleWifi()
        }

        // ── Bluetooth ─────────────────────────────────────────────────────────
        if (cmd.contains("bluetooth")) {
            if (cmd.contains("settings"))
                return deviceController.openBluetoothSettings()
            return deviceController.toggleBluetooth()
        }

        // ── Media controls ────────────────────────────────────────────────────
        if (cmd.contains("play music") || cmd.contains("resume music") || cmd.contains("play song") || cmd.contains("start music"))
            return deviceController.playMedia()

        if (cmd.contains("pause music") || cmd.contains("stop music") || cmd.contains("pause song"))
            return deviceController.playMedia()

        if (cmd.contains("next song") || cmd.contains("next track") || cmd.contains("skip song") || cmd.contains("forward"))
            return deviceController.nextTrack()

        if (cmd.contains("previous song") || cmd.contains("previous track") || cmd.contains("go back") || cmd.contains("last song"))
            return deviceController.previousTrack()

        // ── Alarm ─────────────────────────────────────────────────────────────
        val alarmRegex = Regex("(?:set|wake me|alarm).*?(?:at|for)\\s+(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?", RegexOption.IGNORE_CASE)
        alarmRegex.find(cmd)?.let { match ->
            var hour = match.groupValues[1].toIntOrNull() ?: return@let
            val minute = match.groupValues[2].toIntOrNull() ?: 0
            val meridiem = match.groupValues[3].lowercase()
            if (meridiem == "pm" && hour < 12) hour += 12
            if (meridiem == "am" && hour == 12) hour = 0
            return deviceController.setAlarm(hour, minute)
        }

        // ── Timer ─────────────────────────────────────────────────────────────
        val timerRegex = Regex("(?:set|start)\\s+(?:a\\s+)?timer\\s+(?:for\\s+)?(\\d+)\\s*(second|minute|hour|sec|min|hr)s?", RegexOption.IGNORE_CASE)
        timerRegex.find(cmd)?.let { match ->
            val value = match.groupValues[1].toIntOrNull() ?: return@let
            val unit = match.groupValues[2].lowercase()
            val seconds = when {
                unit.startsWith("h") -> value * 3600
                unit.startsWith("m") -> value * 60
                else -> value
            }
            return deviceController.setTimer(seconds)
        }

        // ── Open apps ─────────────────────────────────────────────────────────
        val openAppRegex = Regex("(?:open|launch|start)\\s+(.+)", RegexOption.IGNORE_CASE)
        openAppRegex.find(cmd)?.let { match ->
            val appName = match.groupValues[1].trim()
            // Exclude settings-related matches already handled
            if (!appName.contains("setting") && !appName.contains("bluetooth") &&
                !appName.contains("wifi") && !appName.contains("display"))
                return deviceController.openApp(appName)
        }

        // ── Calls ─────────────────────────────────────────────────────────────
        val callRegex = Regex("(?:call|phone|dial)\\s+(.+)", RegexOption.IGNORE_CASE)
        callRegex.find(cmd)?.let { match ->
            val target = match.groupValues[1].trim()
            // If looks like a number
            if (target.replace("[+\\-\\s]".toRegex(), "").all { it.isDigit() }) {
                return deviceController.makeCall(target)
            }
            // Try to find in contacts (simplified - just open dialer)
            val intent = android.content.Intent(android.content.Intent.ACTION_DIAL).apply {
                data = android.net.Uri.parse("tel:")
                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            return "Opening dialer for $target, Sir."
        }

        // ── Settings shortcuts ────────────────────────────────────────────────
        if (cmd.contains("open settings") || cmd.contains("device settings"))
            return deviceController.openSettings()

        if (cmd.contains("display settings") || cmd.contains("screen settings"))
            return deviceController.openDisplaySettings()

        if (cmd.contains("battery") && cmd.contains("settings") || cmd.contains("battery usage"))
            return deviceController.openBatterySettings()

        // ── What time is it / date ─────────────────────────────────────────────
        if (cmd.contains("what time") || cmd.contains("current time") || cmd.contains("the time")) {
            val cal = Calendar.getInstance()
            val h = cal.get(Calendar.HOUR)
            val m = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
            val ap = if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"
            return "The current time is ${if (h == 0) 12 else h}:$m $ap, Sir."
        }

        if (cmd.contains("what date") || cmd.contains("today's date") || cmd.contains("what day")) {
            val cal = Calendar.getInstance()
            val days = arrayOf("Sunday","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday")
            val months = arrayOf("January","February","March","April","May","June",
                "July","August","September","October","November","December")
            val day = days[cal.get(Calendar.DAY_OF_WEEK) - 1]
            val month = months[cal.get(Calendar.MONTH)]
            val date = cal.get(Calendar.DAY_OF_MONTH)
            val year = cal.get(Calendar.YEAR)
            return "Today is $day, $month $date, $year, Sir."
        }

        // ── Battery level ─────────────────────────────────────────────────────
        if (cmd.contains("battery") && (cmd.contains("level") || cmd.contains("percent") || cmd.contains("how much") || cmd.contains("charge"))) {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
            val level = bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val charging = bm.isCharging
            return "Battery is at $level percent${if (charging) " and charging" else ""}, Sir."
        }

        // ── Screen/Lock ───────────────────────────────────────────────────────
        if (cmd.contains("lock screen") || cmd.contains("lock the phone") || cmd.contains("lock device"))
            return deviceController.lockScreen()

        // No local match → delegate to AI
        return null
    }
}
