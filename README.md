# J.A.R.V.I.S — AI Voice Assistant
**Developer: GOD CUTLATE**

## Overview
Jarvis is an advanced AI voice assistant for Android that can control your phone and answer questions using multiple free AI backends running in parallel.

---

## Features
- 🎙️ **Wake word detection** — say "Jarvis" to activate
- 🤖 **Multiple AI backends** (Pollinations, Groq, HuggingFace, OpenRouter) running in parallel
- 📱 **Full device control** — volume, brightness, flashlight, WiFi, Bluetooth, calls, SMS, alarms, media
- 🎤 **Master voice enrollment** — train Jarvis to recognize your voice
- ⚡ **Iron Man-style animated UI** with real-time status
- 🔔 **Foreground service** — keeps listening in the background
- 🚀 **Boot on startup** option

---

## Build Instructions

### Prerequisites
- Android Studio (Hedgehog or newer)
- Java 17+
- Android SDK (API 26+)

### Steps
1. Open Android Studio
2. Choose **Open** → select the `JarvisApp` folder
3. Let Gradle sync complete
4. Connect your Android device (enable USB Debugging)
5. Click **Run ▶**

### Or build APK from terminal:
```bash
cd JarvisApp
./gradlew assembleDebug
# APK will be at: app/build/outputs/apk/debug/app-debug.apk
```

---

## AI Setup (Free APIs)

### Built-in (No key needed)
- **Pollinations AI** — completely free, works out of the box

### Optional (More power, still free)
| Service | Free Tier | Get Key |
|---------|-----------|---------|
| Groq | 14,400 req/day | console.groq.com |
| HuggingFace | Free inference | huggingface.co/settings/tokens |
| OpenRouter | Free models | openrouter.ai |

Add keys in: **App → ⚙️ Settings → AI Backends**

---

## Voice Commands Examples

### Device Control
- "Jarvis, turn up the volume"
- "Jarvis, set brightness to 50 percent"
- "Jarvis, turn on the flashlight"
- "Jarvis, toggle Bluetooth"
- "Jarvis, set alarm for 7 AM"
- "Jarvis, set timer for 5 minutes"
- "Jarvis, open YouTube"
- "Jarvis, play music"
- "Jarvis, what time is it"
- "Jarvis, battery level"
- "Jarvis, silent mode"

### AI Queries (anything else)
- "Jarvis, what's the weather like today?"
- "Jarvis, how do I fix a bug in Python?"
- "Jarvis, tell me a joke"
- "Jarvis, translate hello to French"

---

## Permissions Required
- `RECORD_AUDIO` — voice recognition
- `INTERNET` — AI APIs
- `FOREGROUND_SERVICE` — background listening
- `CALL_PHONE` — make calls
- `SEND_SMS` — send messages
- `CAMERA` — flashlight control
- `READ_CONTACTS` — contact lookup
- `BLUETOOTH_CONNECT` — Bluetooth control
- `WRITE_SETTINGS` — brightness control

---

## Architecture
```
JarvisService (Foreground Service)
    └── SpeechRecognizer (continuous loop)
        ├── Wake word: "Jarvis" detected
        └── CommandProcessor
            ├── Local commands → DeviceController
            └── AI queries → AIManager (parallel)
                ├── Pollinations AI (free, no key)
                ├── Groq API (free tier)
                ├── HuggingFace (free)
                └── OpenRouter (free models)
```

---

*Developer: GOD CUTLATE | J.A.R.V.I.S v1.0*
