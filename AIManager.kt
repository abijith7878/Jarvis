package com.godcutlate.jarvis

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class AIManager(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("jarvis_settings", Context.MODE_PRIVATE)

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val JSON = "application/json; charset=utf-8".toMediaType()

    private val systemPrompt = """You are Jarvis, an advanced AI assistant. 
You are helping your master control their Android device and answer questions.
Be concise, helpful, and speak like Tony Stark's AI assistant Jarvis.
Keep responses short — 1-3 sentences unless more detail is needed.
Always refer to the user as 'Sir' or 'Ma'am'."""

    suspend fun getResponse(userQuery: String): String {
        return withContext(Dispatchers.IO) {
            // Launch all AIs in parallel and return the first successful response
            val results = mutableListOf<Deferred<String?>>()

            // 1. Pollinations AI (always free, no key needed)
            results.add(async { tryPollinations(userQuery) })

            // 2. Groq (free tier, needs key)
            val groqKey = prefs.getString("groq_api_key", "") ?: ""
            if (groqKey.isNotBlank()) {
                results.add(async { tryGroq(userQuery, groqKey) })
            }

            // 3. HuggingFace (free, needs token)
            val hfKey = prefs.getString("hf_api_key", "") ?: ""
            if (hfKey.isNotBlank()) {
                results.add(async { tryHuggingFace(userQuery, hfKey) })
            }

            // 4. OpenRouter (free models available)
            val orKey = prefs.getString("openrouter_api_key", "") ?: ""
            if (orKey.isNotBlank()) {
                results.add(async { tryOpenRouter(userQuery, orKey) })
            }

            // Return first non-null result
            var response: String? = null
            for (deferred in results) {
                try {
                    val res = withTimeoutOrNull(20000L) { deferred.await() }
                    if (!res.isNullOrBlank()) {
                        response = res
                        // Cancel remaining
                        results.forEach { if (!it.isCompleted) it.cancel() }
                        break
                    }
                } catch (e: Exception) {
                    // try next
                }
            }

            response ?: "I'm sorry, Sir. I'm unable to reach my AI servers right now. Please check your internet connection."
        }
    }

    // ── Pollinations AI (100% free, no key) ─────────────────────────────────
    private fun tryPollinations(query: String): String? {
        return try {
            val fullPrompt = "$systemPrompt\n\nUser: $query\nJarvis:"
            val encoded = URLEncoder.encode(fullPrompt, "UTF-8")
            val url = "https://text.pollinations.ai/$encoded?model=openai&seed=42"

            val request = Request.Builder()
                .url(url)
                .get()
                .addHeader("Accept", "text/plain")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string()?.trim()
                    if (!body.isNullOrBlank() && body.length > 3) body else null
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    // ── Groq API (free tier) ─────────────────────────────────────────────────
    private fun tryGroq(query: String, apiKey: String): String? {
        return try {
            val body = JSONObject().apply {
                put("model", "llama3-8b-8192")
                put("max_tokens", 200)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", systemPrompt)
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", query)
                    })
                })
            }.toString()

            val request = Request.Builder()
                .url("https://api.groq.com/openai/v1/chat/completions")
                .post(body.toRequestBody(JSON))
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val json = JSONObject(response.body?.string() ?: "")
                    json.getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content")
                        .trim()
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    // ── HuggingFace Inference API (free) ─────────────────────────────────────
    private fun tryHuggingFace(query: String, token: String): String? {
        return try {
            val inputs = "<s>[INST] <<SYS>>\n$systemPrompt\n<</SYS>>\n\n$query [/INST]"
            val body = JSONObject().apply {
                put("inputs", inputs)
                put("parameters", JSONObject().apply {
                    put("max_new_tokens", 200)
                    put("temperature", 0.7)
                    put("return_full_text", false)
                })
            }.toString()

            val request = Request.Builder()
                .url("https://api-inference.huggingface.co/models/mistralai/Mistral-7B-Instruct-v0.1")
                .post(body.toRequestBody(JSON))
                .addHeader("Authorization", "Bearer $token")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val json = JSONArray(response.body?.string() ?: "[]")
                    json.getJSONObject(0).getString("generated_text").trim()
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    // ── OpenRouter (free models: mistral, llama, etc.) ───────────────────────
    private fun tryOpenRouter(query: String, apiKey: String): String? {
        return try {
            val body = JSONObject().apply {
                put("model", "mistralai/mistral-7b-instruct:free")
                put("max_tokens", 200)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", systemPrompt)
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", query)
                    })
                })
            }.toString()

            val request = Request.Builder()
                .url("https://openrouter.ai/api/v1/chat/completions")
                .post(body.toRequestBody(JSON))
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("HTTP-Referer", "https://godcutlate.jarvis")
                .addHeader("X-Title", "Jarvis AI")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val json = JSONObject(response.body?.string() ?: "")
                    json.getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content")
                        .trim()
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }
}
