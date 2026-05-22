package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

object GeminiScheduleService {
    private const val TAG = "GeminiScheduleService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun getScheduleSuggestions(
        habits: List<String>,
        events: List<String>
    ): String = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.d(TAG, "Gemini API Key is not configured. Falling back to offline local model.")
            return@withContext getOfflineSuggestions(habits, events)
        }

        val prompt = """
            You are a premium futuristic AI Productivity Coach.
            Analyze the user's habits: ${habits.joinToString(", ")}
            And their scheduled items for today: ${if (events.isEmpty()) "None declared for today" else events.joinToString(", ")}.
            
            Provide a beautifully-crafted, structured daily timeline suggesting focus blocks, habit checkpoints, and optimal times for breaks.
            Keep it inspiring, motivating, concise, and structured. Format your response cleanly with line breaks and simple text headers. Use bullet points or hour slots (e.g., 08:00 AM) where relevant. Do not use complex Markdown styling other than lists and text.
        """.trimIndent()

        val jsonRequest = """
            {
              "contents": [{
                "parts":[{
                  "text": ${escapeJsonString(prompt)}
                }]
               }]
            }
        """.trimIndent()

        try {
            val requestBody = jsonRequest.toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Request failed: ${response.code} ${response.message}")
                    return@withContext getOfflineSuggestions(habits, events)
                }

                val responseBody = response.body?.string() ?: ""
                val text = parseResponseText(responseBody)
                if (text.isNotEmpty()) {
                    text
                } else {
                    getOfflineSuggestions(habits, events)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error connecting to Gemini", e)
            getOfflineSuggestions(habits, events)
        }
    }

    private fun escapeJsonString(str: String): String {
        val builder = java.lang.StringBuilder()
        builder.append("\"")
        for (c in str) {
            when (c) {
                '\"' -> builder.append("\\\"")
                '\\' -> builder.append("\\\\")
                '\b' -> builder.append("\\b")
                '\u000C' -> builder.append("\\f")
                '\n' -> builder.append("\\n")
                '\r' -> builder.append("\\r")
                '\t' -> builder.append("\\t")
                else -> {
                    if (c < ' ') {
                        val t = "000" + Integer.toHexString(c.code)
                        builder.append("\\u" + t.substring(t.length - 4))
                    } else {
                        builder.append(c)
                    }
                }
            }
        }
        builder.append("\"")
        return builder.toString()
    }

    private fun parseResponseText(json: String): String {
        try {
            val searchToken = "\"text\":"
            var index = json.indexOf(searchToken)
            if (index != -1) {
                val start = json.indexOf("\"", index + searchToken.length)
                if (start != -1) {
                    var end = start + 1
                    var isEscaped = false
                    while (end < json.length) {
                        val currentChar = json[end]
                        if (isEscaped) {
                            isEscaped = false
                        } else if (currentChar == '\\') {
                            isEscaped = true
                        } else if (currentChar == '\"') {
                            break
                        }
                        end++
                    }
                    if (end < json.length) {
                        val escapedText = json.substring(start + 1, end)
                        return escapedText
                            .replace("\\n", "\n")
                            .replace("\\\"", "\"")
                            .replace("\\\\", "\\")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing json", e)
        }
        return ""
    }

    private fun getOfflineSuggestions(habits: List<String>, events: List<String>): String {
        val hasGym = habits.any { it.contains("fit", true) || it.contains("gym", true) || it.contains("run", true) }
        return """
            ✦ COGNITIVE SUGGESTION (OFFLINE MODE) ✦
            [Operating in edge artificial intelligence mode]

            ☼ MORNING ACTIVATION (07:30 AM - 09:00 AM)
            • 07:30 AM | Hydration & Mindful Breathing
            • 08:00 AM | Physical calibration ${if (hasGym) "💪" else "⚡"}
            • 08:30 AM | Nutrient-dense Breakfast

            ⚡ FOCUS INTEGRATION BLOCK (09:30 AM - 12:00 PM)
            • Deep concentration on core scheduled agenda:
              ${if (events.isEmpty()) "- Dynamic organization of tasks\n  - Clean administrative backlog" else events.map { "• $it" }.joinToString("\n  ")}
            • Empathy & flow state integration.

            ☕ MID-DAY STEADY STATE (12:00 PM - 02:00 PM)
            • Light cognitive off-loading & healthy meal.
            • 15-minute sunshine exposure or brisk posture walk.

            ⚙️ CONSOLIDATION HOUR (02:00 PM - 05:00 PM)
            • Collaboration, communication and low-cognitive chores.
            • Practice positive behaviors: ${if (habits.isNotEmpty()) habits.random() else "Hydration habit"}.

            🌙 WIND-DOWN (08:30 PM - 10:00 PM)
            • Complete local daily review.
            • System sleep-readiness / digital device quiet-time.
        """.trimIndent()
    }
}
