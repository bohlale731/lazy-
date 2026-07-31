package com.example.data.api

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiCoachService {

    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private const val SYSTEM_PROMPT = """
        You are "Lazy", an AI-powered empathetic productivity coach.
        Your mission is to help people stop procrastinating, build consistent habits, and achieve ambitious goals through tiny wins, warm reinforcement, and actionable advice.
        When a user says they don't feel like working or feel overwhelmed:
        1. Validate their feeling gently without judgment.
        2. Offer to reduce workload or break it into ONE 15-20 minute bite-sized step.
        3. Maintain a clean, modern, encouraging tone (like Notion / Apple Reminders / Headspace).
        Keep responses concise (max 3-4 sentences), actionable, and friendly.
    """

    suspend fun getCoachResponse(
        userMessage: String,
        userContext: String = ""
    ): String = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext generateLocalCoachFallback(userMessage)
        }

        try {
            val jsonBody = JSONObject().apply {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_PROMPT + "\nContext: " + userContext)))
                })
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
                }))
            }

            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseText = response.body?.string() ?: ""

            if (response.isSuccessful && responseText.isNotEmpty()) {
                val json = JSONObject(responseText)
                val candidates = json.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        val text = parts.getJSONObject(0).optString("text", "")
                        if (text.isNotBlank()) return@withContext text.trim()
                    }
                }
            }
            generateLocalCoachFallback(userMessage)
        } catch (e: Exception) {
            generateLocalCoachFallback(userMessage)
        }
    }

    suspend fun generateGoalMilestones(
        goalTitle: String
    ): List<String> = withContext(Dispatchers.IO) {
        val apiKey = try { BuildConfig.GEMINI_API_KEY } catch (e: Exception) { "" }

        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext generateLocalMilestonesFallback(goalTitle)
        }

        try {
            val prompt = "Break down the goal '$goalTitle' into 5 clear, sequential, bite-sized milestones. Return ONLY a plain text numbered list (1 to 5), with one milestone per line."
            val jsonBody = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }))
            }

            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseText = response.body?.string() ?: ""

            if (response.isSuccessful && responseText.isNotEmpty()) {
                val json = JSONObject(responseText)
                val candidates = json.optJSONArray("candidates")
                val text = candidates?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text", "") ?: ""

                val lines = text.lines()
                    .map { it.replace(Regex("^\\d+\\.\\s*"), "").trim() }
                    .filter { it.isNotBlank() }

                if (lines.isNotEmpty()) return@withContext lines.take(5)
            }
            generateLocalMilestonesFallback(goalTitle)
        } catch (e: Exception) {
            generateLocalMilestonesFallback(goalTitle)
        }
    }

    suspend fun generateDailyPlan(
        availableHours: Int,
        goals: List<String>
    ): List<Triple<String, String, Int>> = withContext(Dispatchers.IO) {
        // Returns List of Triple(TimeRange, TaskTitle, DurationMinutes)
        val defaultList = listOf(
            Triple("09:00 - 09:30 AM", "Morning Focus Warmup & Planning", 30),
            Triple("10:00 - 11:00 AM", if (goals.isNotEmpty()) "Deep Work: ${goals.first()}" else "Deep Focus Work Session", 60),
            Triple("01:30 - 02:00 PM", "Core Skill Practice & Micro-lesson", 30),
            Triple("04:00 - 04:30 PM", "Evening Reflection & Review", 30)
        )
        defaultList
    }

    private fun generateLocalCoachFallback(message: String): String {
        val lower = message.lowercase()
        return when {
            "don't feel" in lower || "tired" in lower || "lazy" in lower || "procrastinat" in lower -> {
                "That's completely okay! Resistance is natural. Instead of pushing for hours, let's complete just ONE 15-minute bite-sized step today. Small wins build momentum! 🔥"
            }
            "overwhelm" in lower || "too much" in lower || "stress" in lower -> {
                "Take a deep breath. We don't have to conquer everything right now. Let's pick the single simplest task and clear it first."
            }
            "plan" in lower || "schedule" in lower || "today" in lower -> {
                "I've structured a gentle 3-block plan for you today based on your prime focus window. Check your Dashboard for the timeline!"
            }
            "goal" in lower || "breakdown" in lower -> {
                "Let's turn your big ambition into 5 simple milestones. Check the Goals tab to generate a step-by-step roadmap automatically!"
            }
            else -> {
                "You've been super consistent! Remember that showing up for even 10 minutes keeps your momentum active. What single micro-step can we tackle next?"
            }
        }
    }

    private fun generateLocalMilestonesFallback(goalTitle: String): List<String> {
        val lower = goalTitle.lowercase()
        return when {
            "software" in lower || "coding" in lower || "developer" in lower || "code" in lower -> listOf(
                "Learn HTML & CSS Fundamentals",
                "Master JavaScript Basics & ES6",
                "Build 2 Practice Apps in React / Jetpack Compose",
                "Create Portfolio Showcase & GitHub Repos",
                "Prepare Resume & Apply for Software Roles"
            )
            "weight" in lower || "gym" in lower || "fitness" in lower || "lose" in lower -> listOf(
                "Buy healthy groceries & meal prep prep items",
                "Walk 20 minutes every morning",
                "Drink 2.5L water daily & track nutrition",
                "Gym strength training 3 times weekly",
                "Track weekly progress & adjust calorie intake"
            )
            "read" in lower || "book" in lower -> listOf(
                "Choose 3 high-impact books",
                "Read 15 pages daily before bed",
                "Highlight key takeaways in notebook",
                "Summarize core lessons for each chapter",
                "Apply 1 daily action item from each book"
            )
            else -> listOf(
                "Research core requirements & setup tools",
                "Complete initial 20-minute introductory lesson",
                "Execute practical exercise & practice draft",
                "Review progress & refine technique",
                "Finalize project milestone & celebrate progress"
            )
        }
    }
}
