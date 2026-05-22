package com.example.data.api

import android.util.Log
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

object GeminiTutorService {
    private const val TAG = "GeminiTutorService"
    private const val MODEL = "gemini-3.5-flash"
    
    // Configured with higher timeout (30s) to handle complex reasoning tasks stably
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun getExplanationOfQuestion(
        category: String,
        passage: String?,
        question: String,
        options: List<String>,
        userAnswer: String,
        correctAnswer: String
    ): String = withContext(Dispatchers.IO) {
        // Load the key via reflection to bypass clean compile-time placeholder issues
        val apiKey = try {
            val field = BuildConfig::class.java.getField("GEMINI_API_KEY")
            field.get(null) as String
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey.contains("placeholder", ignoreCase = true)) {
            return@withContext "AI Coach Offline: No active Gemini API key configured. Please configure your GEMINI_API_KEY in the AI Studio secrets panel to unlock live interactive tutoring."
        }

        val prompt = buildPrompt(category, passage, question, options, userAnswer, correctAnswer)

        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=$apiKey"
            
            // Construct the REST JSON request body
            val root = JSONObject()
            val contents = JSONArray()
            val contentObj = JSONObject()
            val parts = JSONArray()
            val partObj = JSONObject()
            partObj.put("text", prompt)
            parts.put(partObj)
            contentObj.put("parts", parts)
            contents.put(contentObj)
            root.put("contents", contents)

            // Inject expert context system instruction
            val systemInstruction = JSONObject()
            val sysParts = JSONArray()
            val sysPartObj = JSONObject()
            sysPartObj.put("text", "You are an elite, helpful, extremely encouraging medical tutor preparing students for the UCAT (University Clinical Aptitude Test). Break down concepts step-by-step with clinical logic, helpful academic tips, and clear encouragement. Keep explanations structured using rich markdown bullet points.")
            sysParts.put(sysPartObj)
            systemInstruction.put("parts", sysParts)
            root.put("systemInstruction", systemInstruction)

            val requestBody = root.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext "Error from AI Coach (Status ${response.code}): Unable to fetch dynamic tutoring insights. Please refer to the local expert explanation below!"
            }

            val bodyString = response.body?.string() ?: return@withContext "Empty response from AI Coach."
            val jsonResponse = JSONObject(bodyString)
            val candidates = jsonResponse.getJSONArray("candidates")
            val firstCandidate = candidates.getJSONObject(0)
            val responseContent = firstCandidate.getJSONObject("content")
            val responseParts = responseContent.getJSONArray("parts")
            val text = responseParts.getJSONObject(0).getString("text")
            
            text ?: "Unable to parse AI Coach response."
        } catch (e: Exception) {
            Log.e(TAG, "Error calling Gemini API", e)
            "Unable to connect to AI Coach: ${e.localizedMessage}. Feel free to use the built-in, pre-populated offline Expert Explanation below!"
        }
    }

    private fun buildPrompt(
        category: String,
        passage: String?,
        question: String,
        options: List<String>,
        userAnswer: String,
        correctAnswer: String
    ): String {
        return """
            Hi tutor, I am preparing for my UCAT exam and need guidance on a practice question.
            
            [SECTION]: $category
            
            ${passage?.let { "[PASSAGE/CONTEXT]:\n$it\n" } ?: ""}
            
            [QUESTION]:
            $question
            
            [OPTIONS AVAILABLE]:
            ${options.mapIndexed { i, opt -> "${('A' + i)}: $opt" }.joinToString("\n")}
            
            [MY SELECTION]: $userAnswer
            [CORRECT ANSWER]: $correctAnswer
            
            Could you explain:
            1. Why the selected correct answer is indeed correct, breakdown the clinical/logic.
            2. If I was wrong, why my selected option is incorrect or a trap card.
            3. A high-yield prep tip or strategy specifically for this UCAT section ($category).
            
            Make your review clear, encouraging, structured, and easy to read.
        """.trimIndent()
    }
}
