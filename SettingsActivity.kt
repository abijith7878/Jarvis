package com.godcutlate.jarvis

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("jarvis_settings", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.title = "Settings"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        buildUi()
    }

    private fun buildUi() {
        val dp = resources.displayMetrics.density
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050A0F"))
            setPadding((16 * dp).toInt(), (16 * dp).toInt(), (16 * dp).toInt(), (24 * dp).toInt())
        }
        scroll.addView(root)
        setContentView(scroll)

        // Title
        root.addView(sectionHeader("AI BACKENDS", dp))
        root.addView(infoText("Pollinations AI is built-in and free — no key needed.\nAdd keys below to enable more AI backends working in parallel.", dp))

        // Groq
        root.addView(sectionHeader("Groq API (Free Tier)", dp))
        root.addView(infoText("Get free key at: console.groq.com\nModels: llama3-8b-8192 (fast & free)", dp))
        val groqInput = addKeyInput(root, "Groq API Key", prefs.getString("groq_api_key", "") ?: "", dp)

        // HuggingFace
        root.addView(sectionHeader("HuggingFace (Free)", dp))
        root.addView(infoText("Get free token at: huggingface.co/settings/tokens\nModel: Mistral-7B-Instruct", dp))
        val hfInput = addKeyInput(root, "HuggingFace Token", prefs.getString("hf_api_key", "") ?: "", dp)

        // OpenRouter
        root.addView(sectionHeader("OpenRouter (Free Models)", dp))
        root.addView(infoText("Get key at: openrouter.ai — free models available\nModel: mistral-7b-instruct:free", dp))
        val orInput = addKeyInput(root, "OpenRouter API Key", prefs.getString("openrouter_api_key", "") ?: "", dp)

        // Behavior settings
        root.addView(sectionHeader("BEHAVIOR", dp))

        val bootSwitch = addSwitch(root, "Start Jarvis on boot",
            prefs.getBoolean("start_on_boot", false), dp)

        val voiceVerifySwitch = addSwitch(root, "Master voice verification",
            prefs.getBoolean("voice_verify", false), dp)

        // Wake word
        root.addView(sectionHeader("WAKE WORD", dp))
        root.addView(infoText("Currently: 'Jarvis' (fixed in this version)", dp))

        // About
        root.addView(sectionHeader("ABOUT", dp))
        root.addView(infoText("App: J.A.R.V.I.S AI Assistant v1.0\nDeveloper: ${JarvisApplication.DEVELOPER}\nAI: Pollinations • Groq • HuggingFace • OpenRouter", dp))

        // Save button
        val saveBtn = Button(this).apply {
            text = "SAVE SETTINGS"
            setTextColor(Color.parseColor("#050A0F"))
            textSize = 14f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.parseColor("#00D4FF"))
                cornerRadius = 28 * dp
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (52 * dp).toInt()
            ).apply { setMargins(0, (24 * dp).toInt(), 0, 0) }
        }
        root.addView(saveBtn)

        saveBtn.setOnClickListener {
            prefs.edit().apply {
                putString("groq_api_key", groqInput.text.toString().trim())
                putString("hf_api_key", hfInput.text.toString().trim())
                putString("openrouter_api_key", orInput.text.toString().trim())
                putBoolean("start_on_boot", bootSwitch.isChecked)
                putBoolean("voice_verify", voiceVerifySwitch.isChecked)
                apply()
            }
            Toast.makeText(this, "Settings saved!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sectionHeader(title: String, dp: Float): TextView {
        return TextView(this).apply {
            text = title
            textSize = 11f
            setTextColor(Color.parseColor("#00D4FF"))
            letterSpacing = 0.3f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, (20 * dp).toInt(), 0, (4 * dp).toInt()) }
        }
    }

    private fun infoText(text: String, dp: Float): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 12f
            setTextColor(Color.parseColor("#546E7A"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, (8 * dp).toInt()) }
        }
    }

    private fun addKeyInput(parent: LinearLayout, hint: String, current: String, dp: Float): EditText {
        val et = EditText(this).apply {
            this.hint = hint
            setText(current)
            textSize = 13f
            setTextColor(Color.parseColor("#B0BEC5"))
            setHintTextColor(Color.parseColor("#37474F"))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.parseColor("#0A1520"))
                setStroke((1 * dp).toInt(), Color.parseColor("#1A3A4A"))
                cornerRadius = 8 * dp
            }
            setPadding((12 * dp).toInt(), (10 * dp).toInt(), (12 * dp).toInt(), (10 * dp).toInt())
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, (4 * dp).toInt(), 0, (4 * dp).toInt()) }
        }
        parent.addView(et)
        return et
    }

    private fun addSwitch(parent: LinearLayout, label: String, current: Boolean, dp: Float): Switch {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (48 * dp).toInt()
            )
        }
        val tv = TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(Color.parseColor("#90A4AE"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val sw = Switch(this).apply {
            isChecked = current
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#00D4FF"))
            trackTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A3A4A"))
        }
        row.addView(tv)
        row.addView(sw)
        parent.addView(row)
        return sw
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
