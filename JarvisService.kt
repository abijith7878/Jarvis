package com.godcutlate.jarvis

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import java.util.Locale

class JarvisService : LifecycleService() {

    companion object {
        const val TAG = "JarvisService"
        const val ACTION_START = "START_JARVIS"
        const val ACTION_STOP = "STOP_JARVIS"
        const val ACTION_SPEAK = "SPEAK_COMMAND"
        const val EXTRA_TEXT = "text_to_speak"
        var isRunning = false
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val commandProcessor by lazy { CommandProcessor(this) }
    private val handler = Handler(Looper.getMainLooper())
    private val broadcaster by lazy { LocalBroadcastManager.getInstance(this) }

    private var isTtsSpeaking = false
    private var isRecognizing = false
    private var awaitingCommand = false
    private var restartPending = false

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        initTts()
        startForegroundNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            else -> {
                if (speechRecognizer == null) initSpeechRecognizer()
                startListening()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        isRecognizing = false
        speechRecognizer?.destroy()
        speechRecognizer = null
        tts?.shutdown()
        tts = null
        handler.removeCallbacksAndMessages(null)
        broadcastStatus("Jarvis offline")
    }

    // ── TTS ──────────────────────────────────────────────────────────────────

    private fun initTts() {
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setSpeechRate(0.95f)
                tts?.setPitch(0.85f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) { isTtsSpeaking = true }
                    override fun onDone(id: String?) {
                        isTtsSpeaking = false
                        handler.postDelayed({ resumeListening() }, 500)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        isTtsSpeaking = false
                        handler.postDelayed({ resumeListening() }, 500)
                    }
                })
                // Startup greeting
                handler.postDelayed({
                    speak("Jarvis online. How may I assist you, Sir?")
                }, 1000)
            }
        }
    }

    fun speak(text: String) {
        isTtsSpeaking = true
        stopListeningTemporarily()
        broadcastLog(text, isUser = false)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_${System.currentTimeMillis()}")
    }

    // ── Speech Recognition ───────────────────────────────────────────────────

    private fun initSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            broadcastStatus("Speech recognition unavailable")
            return
        }
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(createRecognitionListener())
    }

    private fun startListening() {
        if (isTtsSpeaking || isRecognizing) return
        isRecognizing = true
        broadcastStatus(if (awaitingCommand) "Listening for command..." else "Listening for 'Jarvis'...")

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                if (awaitingCommand) 2000L else 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                if (awaitingCommand) 1500L else 1000L)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            isRecognizing = false
            scheduleRestart(1500)
        }
    }

    private fun stopListeningTemporarily() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {}
        isRecognizing = false
    }

    private fun resumeListening() {
        if (!isTtsSpeaking && isRunning) {
            handler.postDelayed({
                if (!isTtsSpeaking) startListening()
            }, 300)
        }
    }

    private fun scheduleRestart(delayMs: Long = 1000L) {
        if (restartPending) return
        restartPending = true
        handler.postDelayed({
            restartPending = false
            if (!isTtsSpeaking && isRunning) {
                if (speechRecognizer == null) initSpeechRecognizer()
                startListening()
            }
        }, delayMs)
    }

    private fun createRecognitionListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()?.lowercase() ?: return

            // Detect wake word in partial results for faster response
            if (!awaitingCommand && partial.contains("jarvis")) {
                awaitingCommand = true
                broadcastStatus("Wake word detected! Listening for command...")
            }
        }

        override fun onResults(results: Bundle?) {
            isRecognizing = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?: run { scheduleRestart(); return }

            val topResult = matches.firstOrNull()?.lowercase()?.trim() ?: run { scheduleRestart(); return }

            Log.d(TAG, "Heard: $topResult | awaitingCommand=$awaitingCommand")

            when {
                awaitingCommand -> {
                    // Extract command (remove "jarvis" if present)
                    val command = topResult
                        .replace(Regex("^(jarvis\\s*,?\\s*|hey\\s+jarvis\\s*,?\\s*)"), "")
                        .trim()
                    awaitingCommand = false

                    if (command.isNotBlank()) {
                        broadcastLog(command, isUser = true)
                        broadcastStatus("Processing: $command")
                        processCommand(command)
                    } else {
                        speak("Yes, Sir? I'm listening.")
                        scheduleRestart(300)
                    }
                }

                topResult.contains("jarvis") -> {
                    // Wake word in final result
                    val afterWake = topResult
                        .substringAfter("jarvis")
                        .replace(Regex("^[,\\s]+"), "")
                        .trim()

                    if (afterWake.isNotBlank()) {
                        broadcastLog(afterWake, isUser = true)
                        broadcastStatus("Processing: $afterWake")
                        processCommand(afterWake)
                    } else {
                        broadcastStatus("Wake word detected!")
                        speak("Yes, Sir? I'm listening.")
                        awaitingCommand = true
                        scheduleRestart(300)
                    }
                }

                else -> {
                    // Not the wake word, keep listening
                    scheduleRestart(200)
                }
            }
        }

        override fun onError(error: Int) {
            isRecognizing = false
            awaitingCommand = false
            val delay = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> 300L
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 500L
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 1500L
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    broadcastStatus("Microphone permission denied")
                    return
                }
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> 2000L
                SpeechRecognizer.ERROR_CLIENT -> {
                    // Recreate recognizer
                    handler.postDelayed({ initSpeechRecognizer() }, 1000)
                    return
                }
                else -> 1000L
            }
            scheduleRestart(delay)
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun processCommand(command: String) {
        commandProcessor.process(command) { response ->
            speak(response)
        }
    }

    // ── Notification ─────────────────────────────────────────────────────────

    private fun startForegroundNotification() {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, JarvisService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, JarvisApplication.CHANNEL_ID)
            .setContentTitle("⚡ Jarvis AI — Active")
            .setContentText("Say 'Jarvis' to activate")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_delete, "Stop", stopIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        startForeground(JarvisApplication.NOTIFICATION_ID, notification)
    }

    // ── Broadcasting ─────────────────────────────────────────────────────────

    private fun broadcastStatus(status: String) {
        broadcaster.sendBroadcast(Intent(JarvisApplication.ACTION_STATUS_UPDATE).apply {
            putExtra(JarvisApplication.EXTRA_STATUS, status)
        })
    }

    private fun broadcastLog(text: String, isUser: Boolean) {
        broadcaster.sendBroadcast(Intent(JarvisApplication.ACTION_COMMAND_LOG).apply {
            putExtra(JarvisApplication.EXTRA_LOG, text)
            putExtra(JarvisApplication.EXTRA_IS_USER, isUser)
        })
    }
}
