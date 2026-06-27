package com.godcutlate.jarvis

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager

class MainActivity : AppCompatActivity() {

    private lateinit var jarvisView: JarvisAnimationView
    private lateinit var toggleSwitch: Switch
    private lateinit var statusText: TextView
    private lateinit var logContainer: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var btnSettings: Button
    private lateinit var btnVoice: Button
    private lateinit var developerText: TextView

    private val PERMISSIONS_REQUEST = 1001
    private val requiredPermissions = mutableListOf(
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.SEND_SMS,
        Manifest.permission.CAMERA,
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }.toTypedArray()

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                JarvisApplication.ACTION_STATUS_UPDATE -> {
                    val status = intent.getStringExtra(JarvisApplication.EXTRA_STATUS) ?: return
                    runOnUiThread { updateStatus(status) }
                }
                JarvisApplication.ACTION_COMMAND_LOG -> {
                    val log = intent.getStringExtra(JarvisApplication.EXTRA_LOG) ?: return
                    val isUser = intent.getBooleanExtra(JarvisApplication.EXTRA_IS_USER, true)
                    runOnUiThread { addLogEntry(log, isUser) }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        requestPermissionsIfNeeded()
        registerReceivers()
        syncToggleState()
    }

    private fun buildUi() {
        // Root layout
        val root = android.widget.RelativeLayout(this).apply {
            setBackgroundColor(Color.parseColor("#050A0F"))
            layoutParams = android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        setContentView(root)

        val screenWidth = resources.displayMetrics.widthPixels
        val dp = resources.displayMetrics.density

        // ── Header bar ─────────────────────────────────────────────────────
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#0A1520"))
            id = View.generateViewId()
            layoutParams = android.widget.RelativeLayout.LayoutParams(
                android.widget.RelativeLayout.LayoutParams.MATCH_PARENT,
                (56 * dp).toInt()
            ).apply { addRule(android.widget.RelativeLayout.ALIGN_PARENT_TOP) }
            setPadding((16 * dp).toInt(), 0, (16 * dp).toInt(), 0)
            gravity = android.view.Gravity.CENTER_VERTICAL
        }

        val appTitle = TextView(this).apply {
            text = "J.A.R.V.I.S"
            textSize = 18f
            setTextColor(Color.parseColor("#00D4FF"))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = 0.3f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        btnSettings = Button(this).apply {
            text = "⚙"
            textSize = 18f
            setTextColor(Color.parseColor("#00D4FF"))
            setBackgroundColor(Color.TRANSPARENT)
            layoutParams = LinearLayout.LayoutParams(
                (48 * dp).toInt(), (48 * dp).toInt()
            )
        }

        header.addView(appTitle)
        header.addView(btnSettings)
        root.addView(header)
        val headerId = header.id

        // ── Jarvis animation circle ─────────────────────────────────────────
        jarvisView = JarvisAnimationView(this).apply {
            id = View.generateViewId()
            layoutParams = android.widget.RelativeLayout.LayoutParams(
                screenWidth, (screenWidth * 0.85).toInt()
            ).apply {
                addRule(android.widget.RelativeLayout.BELOW, headerId)
                addRule(android.widget.RelativeLayout.CENTER_HORIZONTAL)
            }
        }
        root.addView(jarvisView)
        val jarvisId = jarvisView.id

        // ── Status text ─────────────────────────────────────────────────────
        statusText = TextView(this).apply {
            id = View.generateViewId()
            text = "OFFLINE"
            textSize = 13f
            setTextColor(Color.parseColor("#607D8B"))
            gravity = android.view.Gravity.CENTER
            letterSpacing = 0.2f
            layoutParams = android.widget.RelativeLayout.LayoutParams(
                android.widget.RelativeLayout.LayoutParams.MATCH_PARENT,
                android.widget.RelativeLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                addRule(android.widget.RelativeLayout.BELOW, jarvisId)
                setMargins(0, (-(20 * dp)).toInt(), 0, (8 * dp).toInt())
            }
        }
        root.addView(statusText)
        val statusId = statusText.id

        // ── Toggle switch ───────────────────────────────────────────────────
        val toggleLayout = LinearLayout(this).apply {
            id = View.generateViewId()
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
            layoutParams = android.widget.RelativeLayout.LayoutParams(
                android.widget.RelativeLayout.LayoutParams.MATCH_PARENT,
                android.widget.RelativeLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                addRule(android.widget.RelativeLayout.BELOW, statusId)
                setMargins(0, (8 * dp).toInt(), 0, 0)
            }
        }

        val offLabel = TextView(this).apply {
            text = "OFF"
            textSize = 13f
            setTextColor(Color.parseColor("#546E7A"))
            setPadding(0, 0, (12 * dp).toInt(), 0)
        }

        toggleSwitch = Switch(this).apply {
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#00D4FF"))
            trackTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A3A4A"))
        }

        val onLabel = TextView(this).apply {
            text = "ON"
            textSize = 13f
            setTextColor(Color.parseColor("#00D4FF"))
            setPadding((12 * dp).toInt(), 0, 0, 0)
        }

        toggleLayout.addView(offLabel)
        toggleLayout.addView(toggleSwitch)
        toggleLayout.addView(onLabel)
        root.addView(toggleLayout)
        val toggleId = toggleLayout.id

        // ── Voice enrollment button ─────────────────────────────────────────
        btnVoice = Button(this).apply {
            id = View.generateViewId()
            text = "🎤  SET MASTER VOICE"
            textSize = 12f
            setTextColor(Color.parseColor("#00D4FF"))
            setBackgroundResource(android.R.drawable.btn_default_small)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.parseColor("#0A2030"))
                setStroke((1 * dp).toInt(), Color.parseColor("#00D4FF"))
                cornerRadius = 24 * dp
            }
            layoutParams = android.widget.RelativeLayout.LayoutParams(
                android.widget.RelativeLayout.LayoutParams.WRAP_CONTENT,
                (40 * dp).toInt()
            ).apply {
                addRule(android.widget.RelativeLayout.BELOW, toggleId)
                addRule(android.widget.RelativeLayout.CENTER_HORIZONTAL)
                setMargins(0, (12 * dp).toInt(), 0, 0)
            }
            setPadding((24 * dp).toInt(), 0, (24 * dp).toInt(), 0)
        }
        root.addView(btnVoice)
        val voiceId = btnVoice.id

        // ── Conversation log ────────────────────────────────────────────────
        val logCard = LinearLayout(this).apply {
            id = View.generateViewId()
            orientation = LinearLayout.VERTICAL
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.parseColor("#0A1520"))
                setStroke((1 * dp).toInt(), Color.parseColor("#1A3A4A"))
                cornerRadius = 12 * dp
            }
            layoutParams = android.widget.RelativeLayout.LayoutParams(
                android.widget.RelativeLayout.LayoutParams.MATCH_PARENT,
                (0).toInt()
            ).apply {
                addRule(android.widget.RelativeLayout.BELOW, voiceId)
                addRule(android.widget.RelativeLayout.ABOVE, android.widget.RelativeLayout.TRUE)
                setMargins((12 * dp).toInt(), (12 * dp).toInt(), (12 * dp).toInt(), (60 * dp).toInt())
                // Match parent bottom
                addRule(android.widget.RelativeLayout.ALIGN_PARENT_BOTTOM)
            }
        }

        val logTitle = TextView(this).apply {
            text = "COMMAND LOG"
            textSize = 10f
            setTextColor(Color.parseColor("#546E7A"))
            letterSpacing = 0.3f
            setPadding((12 * dp).toInt(), (8 * dp).toInt(), (12 * dp).toInt(), (4 * dp).toInt())
        }

        scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }

        logContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((12 * dp).toInt(), 0, (12 * dp).toInt(), (8 * dp).toInt())
        }

        scrollView.addView(logContainer)
        logCard.addView(logTitle)
        logCard.addView(scrollView)
        root.addView(logCard)

        // ── Developer footer ─────────────────────────────────────────────────
        developerText = TextView(this).apply {
            text = "DEV: ${JarvisApplication.DEVELOPER}"
            textSize = 9f
            setTextColor(Color.parseColor("#263238"))
            gravity = android.view.Gravity.CENTER
            letterSpacing = 0.3f
            layoutParams = android.widget.RelativeLayout.LayoutParams(
                android.widget.RelativeLayout.LayoutParams.MATCH_PARENT,
                android.widget.RelativeLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                addRule(android.widget.RelativeLayout.ALIGN_PARENT_BOTTOM)
                setMargins(0, 0, 0, (8 * dp).toInt())
            }
        }
        root.addView(developerText)

        // ── Click listeners ──────────────────────────────────────────────────
        toggleSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) startJarvis() else stopJarvis()
        }

        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        btnVoice.setOnClickListener {
            startActivity(Intent(this, VoiceEnrollmentActivity::class.java))
        }
    }

    private fun startJarvis() {
        val serviceIntent = Intent(this, JarvisService::class.java).apply {
            action = JarvisService.ACTION_START
        }
        ContextCompat.startForegroundService(this, serviceIntent)
        jarvisView.startAnimation()
        updateStatus("Starting Jarvis...")
    }

    private fun stopJarvis() {
        val serviceIntent = Intent(this, JarvisService::class.java).apply {
            action = JarvisService.ACTION_STOP
        }
        startService(serviceIntent)
        jarvisView.stopAnimation()
        updateStatus("OFFLINE")
    }

    private fun syncToggleState() {
        val running = JarvisService.isRunning
        toggleSwitch.isChecked = running
        if (running) {
            jarvisView.startAnimation()
            updateStatus("Online — say 'Jarvis'")
        }
    }

    private fun updateStatus(msg: String) {
        statusText.text = msg.uppercase()
        val color = when {
            msg.contains("Processing", ignoreCase = true) -> Color.parseColor("#FFD700")
            msg.contains("Listening", ignoreCase = true) -> Color.parseColor("#00FF88")
            msg.contains("Wake word", ignoreCase = true) -> Color.parseColor("#FF6B35")
            msg.contains("offline", ignoreCase = true) -> Color.parseColor("#546E7A")
            else -> Color.parseColor("#00D4FF")
        }
        statusText.setTextColor(color)
    }

    private fun addLogEntry(text: String, isUser: Boolean) {
        val dp = resources.displayMetrics.density
        val entry = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, (4 * dp).toInt(), 0, (4 * dp).toInt())
        }

        val label = TextView(this).apply {
            this.text = if (isUser) "YOU" else "JARVIS"
            textSize = 9f
            setTextColor(if (isUser) Color.parseColor("#546E7A") else Color.parseColor("#00A0C0"))
            letterSpacing = 0.3f
        }

        val bubble = TextView(this).apply {
            this.text = text
            textSize = 13f
            setTextColor(if (isUser) Color.parseColor("#B0BEC5") else Color.parseColor("#E0F7FA"))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(if (isUser) Color.parseColor("#0D1F2D") else Color.parseColor("#0A2535"))
                setStroke((1 * dp).toInt(), if (isUser) Color.parseColor("#1A3A4A") else Color.parseColor("#005577"))
                cornerRadius = 8 * dp
            }
            setPadding((10 * dp).toInt(), (6 * dp).toInt(), (10 * dp).toInt(), (6 * dp).toInt())
        }

        entry.addView(label)
        entry.addView(bubble)
        logContainer.addView(entry)

        // Auto-scroll to bottom
        scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }

        // Limit log entries
        while (logContainer.childCount > 30) {
            logContainer.removeViewAt(0)
        }
    }

    private fun requestPermissionsIfNeeded() {
        val denied = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (denied.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, denied.toTypedArray(), PERMISSIONS_REQUEST)
        }
    }

    private fun registerReceivers() {
        val filter = IntentFilter().apply {
            addAction(JarvisApplication.ACTION_STATUS_UPDATE)
            addAction(JarvisApplication.ACTION_COMMAND_LOG)
        }
        LocalBroadcastManager.getInstance(this).registerReceiver(statusReceiver, filter)
    }

    override fun onResume() {
        super.onResume()
        syncToggleState()
    }

    override fun onDestroy() {
        super.onDestroy()
        LocalBroadcastManager.getInstance(this).unregisterReceiver(statusReceiver)
    }
}
