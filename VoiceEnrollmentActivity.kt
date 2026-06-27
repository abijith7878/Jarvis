package com.godcutlate.jarvis

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import kotlin.math.abs
import kotlin.math.sqrt

class VoiceEnrollmentActivity : AppCompatActivity() {

    private val prefs by lazy { getSharedPreferences("jarvis_settings", Context.MODE_PRIVATE) }
    private var recordingJob: Job? = null
    private var sampleCount = 0
    private val MAX_SAMPLES = 5
    private val handler = Handler(Looper.getMainLooper())
    private val amplitudeSamples = mutableListOf<Double>()

    private lateinit var instructionText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var recordBtn: Button
    private lateinit var statusText: TextView
    private lateinit var waveView: VoiceWaveView
    private lateinit var sampleIndicators: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.title = "Master Voice Setup"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        buildUi()
    }

    private fun buildUi() {
        val dp = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050A0F"))
            setPadding((24 * dp).toInt(), (24 * dp).toInt(), (24 * dp).toInt(), (24 * dp).toInt())
            gravity = android.view.Gravity.CENTER_HORIZONTAL
        }
        setContentView(root)

        // Title
        root.addView(TextView(this).apply {
            text = "MASTER VOICE ENROLLMENT"
            textSize = 16f
            setTextColor(Color.parseColor("#00D4FF"))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = 0.2f
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, (8 * dp).toInt()) }
        })

        // Description
        root.addView(TextView(this).apply {
            text = "Train Jarvis to recognize your voice.\nSay 'Hey Jarvis' clearly ${MAX_SAMPLES} times."
            textSize = 13f
            setTextColor(Color.parseColor("#546E7A"))
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, (24 * dp).toInt()) }
        })

        // Sample indicators
        sampleIndicators = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, (24 * dp).toInt()) }
        }
        repeat(MAX_SAMPLES) {
            val dot = android.view.View(this).apply {
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(Color.parseColor("#1A3A4A"))
                    setSize((16 * dp).toInt(), (16 * dp).toInt())
                }
                layoutParams = LinearLayout.LayoutParams(
                    (16 * dp).toInt(), (16 * dp).toInt()
                ).apply { setMargins((6 * dp).toInt(), 0, (6 * dp).toInt(), 0) }
            }
            sampleIndicators.addView(dot)
        }
        root.addView(sampleIndicators)

        // Voice wave visualizer
        waveView = VoiceWaveView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (120 * dp).toInt()
            ).apply { setMargins(0, 0, 0, (24 * dp).toInt()) }
        }
        root.addView(waveView)

        // Instruction
        instructionText = TextView(this).apply {
            text = "Press the button and say\n\"Hey Jarvis\""
            textSize = 15f
            setTextColor(Color.parseColor("#90A4AE"))
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, (20 * dp).toInt()) }
        }
        root.addView(instructionText)

        // Record button
        recordBtn = Button(this).apply {
            text = "🎤  RECORD SAMPLE ${sampleCount + 1}/$MAX_SAMPLES"
            textSize = 14f
            setTextColor(Color.parseColor("#050A0F"))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.parseColor("#00D4FF"))
                cornerRadius = 32 * dp
            }
            layoutParams = LinearLayout.LayoutParams(
                (220 * dp).toInt(), (56 * dp).toInt()
            ).apply { setMargins(0, 0, 0, (16 * dp).toInt()) }
        }
        root.addView(recordBtn)

        // Status
        statusText = TextView(this).apply {
            text = ""
            textSize = 13f
            setTextColor(Color.parseColor("#00D4FF"))
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, (24 * dp).toInt()) }
        }
        root.addView(statusText)

        // Reset button
        val resetBtn = Button(this).apply {
            text = "RESET VOICE PROFILE"
            textSize = 12f
            setTextColor(Color.parseColor("#546E7A"))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                setStroke((1 * dp).toInt(), Color.parseColor("#1A3A4A"))
                cornerRadius = 24 * dp
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding((20 * dp).toInt(), (8 * dp).toInt(), (20 * dp).toInt(), (8 * dp).toInt())
        }
        root.addView(resetBtn)

        recordBtn.setOnClickListener { startRecordingSample() }
        resetBtn.setOnClickListener { resetProfile() }

        // Load existing sample count
        sampleCount = prefs.getInt("voice_samples_count", 0)
        updateSampleIndicators()
        if (sampleCount >= MAX_SAMPLES) {
            instructionText.text = "✅ Voice profile complete!\nJarvis will recognize your voice."
            recordBtn.text = "✅ PROFILE COMPLETE"
            recordBtn.isEnabled = false
        }
    }

    private fun startRecordingSample() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Microphone permission required", Toast.LENGTH_SHORT).show()
            return
        }

        recordBtn.isEnabled = false
        recordBtn.text = "🔴 RECORDING..."
        instructionText.text = "Listening... Say \"Hey Jarvis\" clearly"
        statusText.text = ""

        recordingJob = CoroutineScope(Dispatchers.IO).launch {
            val sampleRate = 16000
            val bufferSize = AudioRecord.getMinBufferSize(
                sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            ) * 4

            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, bufferSize
            )

            recorder.startRecording()
            val data = ShortArray(bufferSize)
            val energySamples = mutableListOf<Double>()
            val recordDuration = 3000L // 3 seconds
            val startTime = System.currentTimeMillis()

            while (System.currentTimeMillis() - startTime < recordDuration) {
                val read = recorder.read(data, 0, bufferSize)
                if (read > 0) {
                    val rms = sqrt(data.take(read).sumOf { it.toLong() * it.toLong() }.toDouble() / read)
                    energySamples.add(rms)
                    withContext(Dispatchers.Main) {
                        waveView.updateAmplitude((rms / 3000f).coerceIn(0f, 1f).toFloat())
                    }
                }
            }

            recorder.stop()
            recorder.release()

            // Store average energy as voice fingerprint feature
            val avgEnergy = energySamples.average()
            val maxEnergy = energySamples.maxOrNull() ?: 0.0

            withContext(Dispatchers.Main) {
                waveView.updateAmplitude(0f)
                val currentCount = prefs.getInt("voice_samples_count", 0)
                val newCount = currentCount + 1

                // Store voice metrics (simplified voice profile)
                prefs.edit().apply {
                    putInt("voice_samples_count", newCount)
                    putFloat("voice_avg_energy_$currentCount", avgEnergy.toFloat())
                    putFloat("voice_max_energy_$currentCount", maxEnergy.toFloat())
                    apply()
                }

                sampleCount = newCount
                updateSampleIndicators()

                if (newCount >= MAX_SAMPLES) {
                    instructionText.text = "✅ Voice profile complete!\nJarvis will recognize your voice."
                    statusText.text = "Voice profile saved successfully!"
                    recordBtn.text = "✅ PROFILE COMPLETE"
                    recordBtn.isEnabled = false
                    prefs.edit().putBoolean("voice_profile_set", true).apply()
                } else {
                    val remaining = MAX_SAMPLES - newCount
                    instructionText.text = "Great! $remaining more sample${if (remaining > 1) "s" else ""} needed."
                    statusText.text = "Sample $newCount/$MAX_SAMPLES recorded ✓"
                    recordBtn.text = "🎤  RECORD SAMPLE ${newCount + 1}/$MAX_SAMPLES"
                    recordBtn.isEnabled = true
                }
            }
        }
    }

    private fun updateSampleIndicators() {
        for (i in 0 until sampleIndicators.childCount) {
            val dot = sampleIndicators.getChildAt(i)
            (dot.background as? android.graphics.drawable.GradientDrawable)?.apply {
                setColor(if (i < sampleCount) Color.parseColor("#00D4FF") else Color.parseColor("#1A3A4A"))
            }
        }
    }

    private fun resetProfile() {
        prefs.edit().apply {
            remove("voice_samples_count")
            remove("voice_profile_set")
            for (i in 0 until MAX_SAMPLES) {
                remove("voice_avg_energy_$i")
                remove("voice_max_energy_$i")
            }
            apply()
        }
        sampleCount = 0
        updateSampleIndicators()
        instructionText.text = "Press the button and say\n\"Hey Jarvis\""
        recordBtn.text = "🎤  RECORD SAMPLE 1/$MAX_SAMPLES"
        recordBtn.isEnabled = true
        statusText.text = "Profile reset."
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        recordingJob?.cancel()
    }
}

// Simple voice waveform visualizer
class VoiceWaveView @JvmOverloads constructor(
    context: Context,
    attrs: android.util.AttributeSet? = null
) : android.view.View(context, attrs) {

    private var amplitude = 0f
    private val bars = 30
    private val barAmplitudes = FloatArray(bars) { 0f }
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#00D4FF")
        style = android.graphics.Paint.Style.FILL
    }

    fun updateAmplitude(amp: Float) {
        amplitude = amp
        barAmplitudes.copyInto(barAmplitudes, 1, 0, bars - 1)
        barAmplitudes[0] = amp + (Math.random() * 0.1f).toFloat()
        invalidate()
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val barW = w / (bars * 2)
        val cx = w / 2f

        for (i in 0 until bars) {
            val amp = barAmplitudes[i].coerceIn(0f, 1f)
            val barH = (amp * h * 0.85f).coerceAtLeast(4f)
            val x = cx + i * barW * 2
            val x2 = cx - i * barW * 2
            paint.alpha = (255 * (1f - i.toFloat() / bars)).toInt()

            canvas.drawRoundRect(
                android.graphics.RectF(x, h / 2f - barH / 2f, x + barW * 1.2f, h / 2f + barH / 2f),
                4f, 4f, paint
            )
            if (i > 0) canvas.drawRoundRect(
                android.graphics.RectF(x2 - barW * 1.2f, h / 2f - barH / 2f, x2, h / 2f + barH / 2f),
                4f, 4f, paint
            )
        }
    }
}
