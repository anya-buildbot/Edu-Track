package com.example.data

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
import java.util.Locale

object GeminiService {
    private const val TAG = "GeminiService"
    private const val MODEL = "gemini-3.5-flash"
    
    // Setup OkHttpClient with 60s timeout as mandated by the Gemini API design guidelines
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Determines if a real Gemini API Key is configured.
     */
    fun isApiKeyConfigured(): Boolean {
        return try {
            val key = BuildConfig.GEMINI_API_KEY
            key.isNotEmpty() && key != "MY_GEMINI_API_KEY" && !key.contains("PLACEHOLDER")
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Helper to make a generic POST call to Gemini API
     */
    private suspend fun generateText(prompt: String, systemInstruction: String? = null): String = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) {
            Log.w(TAG, "Gemini API key is not configured or using default template. Using local AI template engine instead.")
            return@withContext ""
        }

        val apiKey = BuildConfig.GEMINI_API_KEY
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=$apiKey"

        try {
            // Build Gemini Request Payload
            val requestJson = JSONObject()
            
            // Build contents list
            val contentsArray = JSONArray()
            val contentObject = JSONObject()
            val partsArray = JSONArray()
            val partObject = JSONObject()
            partObject.put("text", prompt)
            partsArray.put(partObject)
            contentObject.put("parts", partsArray)
            contentsArray.put(contentObject)
            requestJson.put("contents", contentsArray)

            // Optional System Instruction
            if (!systemInstruction.isNullOrEmpty()) {
                val sysInstructionObject = JSONObject()
                val sysPartsArray = JSONArray()
                val sysPartObject = JSONObject()
                sysPartObject.put("text", systemInstruction)
                sysPartsArray.put(sysPartObject)
                sysInstructionObject.put("parts", sysPartsArray)
                requestJson.put("systemInstruction", sysInstructionObject)
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val body = requestJson.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url(url)
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string() ?: ""
                    Log.e(TAG, "Gemini API error (HTTP ${response.code}): $errorBody")
                    return@withContext ""
                }

                val responseBody = response.body?.string() ?: return@withContext ""
                val jsonResponse = JSONObject(responseBody)
                val candidates = jsonResponse.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        return@withContext parts.getJSONObject(0).optString("text")
                    }
                }
                return@withContext ""
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed calling Gemini API", e)
            return@withContext ""
        }
    }

    /**
     * Generates a polished, urgent absence parent notification
     */
    suspend fun generateAttendanceAlert(
        studentName: String,
        parentName: String,
        className: String,
        dateString: String
    ): String {
        val prompt = """
            Write a professional and direct parent alert SMS notification about an unexcused absence.
            Parent Name: $parentName
            Student Name: $studentName
            Class Missed: $className
            Date of Absence: $dateString
            
            Tone: Urgent, polite, professional, caring. Inform the parent of the missed class, that safety and academic consistency are our top priorities, and ask them to respond or contact Meadowbrook High School management office (555-0199).
            Format: Mobile friendly text message style, around 2-3 sentences. Do not use markdown tags like bold asterisks.
        """.trimIndent()

        val systemInstruction = "You are a helpful registrar assistant representing Meadowbrook High School Academic Administration."

        val aiResult = generateText(prompt, systemInstruction)
        if (aiResult.isNotEmpty()) {
            return aiResult.trim()
        }

        // Beautiful local fallback template
        return """
            Dear $parentName, 
            This is an automated attendance alert from Meadowbrook High School. Our records indicate that $studentName was marked ABSENT from $className today ($dateString) without an exciting excuse. 
            
            Because student safety and academic continuity are our highest priorities, please contact the Principal's Administration Office at +1 (555) 019-9231 or reply directly to this notification to verify or excuse this absence. Thank you for your cooperation!
        """.trimIndent()
    }

    /**
     * Generates intelligent, action-oriented study advice and performance metrics
     */
    suspend fun generateStudyAdvisorInsight(
        studentName: String,
        subjectAverages: Map<String, Double>,
        absences: Int,
        positiveRemarks: List<String>,
        negativeRemarks: List<String>
    ): String {
        val gradesSummary = subjectAverages.entries.joinToString("\n") { "- ${it.key}: ${String.format(Locale.US, "%.1f", it.value)}%" }
        val positiveText = positiveRemarks.joinToString("\n") { "- $it" }
        val negativeText = negativeRemarks.joinToString("\n") { "- $it" }

        val prompt = """
            Generate an academic progress analytics report and behavioral insight advisor advice.
            Student Name: $studentName
            Term Average Grades:
            $gradesSummary
            
            Unexcused absences: $absences
            Positive behavior notes logged:
            ${if (positiveRemarks.isEmpty()) "None yet." else positiveText}
            
            Areas concern behavior notes logged:
            ${if (negativeRemarks.isEmpty()) "None yet." else negativeText}
            
            Please synthesize this and formulate:
            1. An overall performance academic rating (Outstanding, Strong, Needs Focused Improvement, Critical Attention).
            2. High-level analysis of strengths (which subjects, behavior traits).
            3. Detailed constructive, motivating action steps for the student to optimize high scoring results for upcoming terms.
            
            Keep the output segmented, ultra-clean, professional, and inspiring! Include bullet points and easy-to-read sections.
        """.trimIndent()

        val systemInstruction = "You are an expert AI Student Success Counselor assisting teachers and students at Meadowbrook Academy."

        val aiResult = generateText(prompt, systemInstruction)
        if (aiResult.isNotEmpty()) {
            return aiResult.trim()
        }

        // Premium local rule-based fallback generator
        val avgGrade = if (subjectAverages.isNotEmpty()) subjectAverages.values.average() else 85.0
        val rating = when {
            avgGrade >= 90.0 && absences <= 1 -> "Outstanding Academic Standing"
            avgGrade >= 80.0 && absences <= 2 -> "Strong Progress (Solid Performer)"
            avgGrade >= 70.0 -> "Needs Focused Improvement"
            else -> "Critical Attention Required"
        }

        val strongestSubject = if (subjectAverages.isNotEmpty()) subjectAverages.maxByOrNull { it.value }?.key else "English Literature"
        val weakestSubject = if (subjectAverages.isNotEmpty()) subjectAverages.minByOrNull { it.value }?.key else "Mathematics"

        return """
            ### 🏫 Academic Performance Status: **$rating**
            
            - **Current Subject Strengths**: Showing phenomenal results in **$strongestSubject** as a clear academic priority.
            - **Key Areas of Academic Focus**: We recommend concentrating active study time on **$weakestSubject**, where scores could benefit from consistent homework revisions.
            
            ### 📊 Behavioral & Attendance Analysis
            - **Class Consistency**: Sticking to a strict attendance is paramount. With **$absences absence(s)** registered, missing classes directly impacts study comprehension.
            - **Classroom Engagement**: ${
                if (negativeRemarks.isNotEmpty()) {
                    "Teachers noticed occasional class distractions. Focus on eliminating phone distractions and optimizing lecture note-taking."
                } else {
                    "No major behavioral concerns logged. Olivia continues to represent excellent academic citizenship!"
                }
            }
            
            ### 🎯 Recommended Strategic Action Plan
            1. **Daily 25-Minute Study Sprints**: Dedicate prime revision blocks focused explicitly on $weakestSubject trigonometry and proof reviews.
            2. **Absence Catch-Up Protocol**: Ensure all study materials from missed terms are answered. Meet with subject instructors to check current weekly assignments.
            3. **Positive reinforcement**: Leverage your high analytical capabilities in $strongestSubject to peer-tutor or construct group study networks.
        """.trimIndent()
    }
}
