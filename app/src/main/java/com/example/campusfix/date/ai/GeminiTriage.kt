package com.example.campusfix.data.ai

import android.graphics.BitmapFactory
import android.util.Log
import com.example.campusfix.data.model.Category
import com.example.campusfix.data.model.Priority
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/** Calls Gemini through Firebase AI Logic (no API key in the app). Returns null if anything fails. */
class GeminiTriage {

    var lastError: String = ""
        private set

    suspend fun classify(
        categories: List<Category>,
        description: String,
        location: String,
        photo: ByteArray?,
        labelHints: List<String>
    ): TriageResult? {
        if (categories.isEmpty()) return null
        val bitmap = photo?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        val prompt = buildPrompt(categories, description, location, bitmap != null, labelHints)

        for (modelName in MODELS) {
            try {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = modelName,
                    generationConfig = generationConfig {
                        responseMimeType = "application/json"
                        temperature = 0.2f
                    }
                )
                val input = content {
                    if (bitmap != null) image(bitmap)
                    text(prompt)
                }
                val response = withTimeout(15_000) { model.generateContent(input) }
                val parsed = parse(response.text.orEmpty(), categories)
                if (parsed != null) {
                    lastError = ""
                    return parsed
                }
                lastError = "The AI reply could not be understood."
            } catch (e: TimeoutCancellationException) {
                lastError = "The AI request timed out."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e.message ?: "AI error"
                Log.w(TAG, "Model $modelName failed: ${e.message}")
            }
        }
        return null
    }

    private fun buildPrompt(
        categories: List<Category>,
        description: String,
        location: String,
        hasPhoto: Boolean,
        hints: List<String>
    ): String {
        val catalog = categories.joinToString("\n") { c ->
            "- ${c.id} (${c.name}): " + c.subCategories.joinToString(", ") { "${it.id} (${it.name})" }
        }
        return buildString {
            appendLine("You are a maintenance triage assistant for a university campus and hostels in India.")
            appendLine("Pick exactly ONE category and ONE sub-category for the complaint, using the IDs below.")
            appendLine(catalog)
            appendLine()
            appendLine("Priority rules:")
            appendLine("- Critical: sparks, short circuit, electric shock, burning smell, smoke, gas smell, flooding, " +
                    "person trapped in a lift, power failure for a whole floor or block, any safety or security threat.")
            appendLine("- High: active water leakage, no water, no power in a room, no internet for a whole wing, " +
                    "broken door lock or window of an occupied room, pests in a room.")
            appendLine("- Medium: dripping tap, fan or light not working, slow Wi-Fi, AC not cooling, routine repairs.")
            appendLine("- Low: cosmetic or minor wear and tear (paint, scratches, loose handle).")
            appendLine()
            appendLine("Reply with ONLY this JSON, nothing else:")
            appendLine("""{"categoryId":"...","subCategoryId":"...","priority":"Critical|High|Medium|Low","confidence":0.0,"reason":"max 20 words"}""")
            appendLine()
            appendLine("Complaint: \"${description.trim()}\"")
            appendLine("Location: $location")
            if (hasPhoto) appendLine("A photo of the problem is attached. Use it as evidence.")
            if (hints.isNotEmpty()) appendLine("Objects detected in the photo: ${hints.joinToString(", ")}")
        }
    }

    private fun parse(raw: String, categories: List<Category>): TriageResult? {
        val cleaned = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        return try {
            val o = JSONObject(cleaned)
            val category = categories.firstOrNull { it.id == o.optString("categoryId") } ?: return null
            val sub = category.subCategories.firstOrNull { it.id == o.optString("subCategoryId") }
                ?: category.subCategories.firstOrNull()
            val priority = Priority.ALL.firstOrNull { it.equals(o.optString("priority"), ignoreCase = true) }
                ?: Priority.MEDIUM
            TriageResult(
                categoryId = category.id,
                subCategoryId = sub?.id.orEmpty(),
                priority = priority,
                confidence = o.optDouble("confidence", 0.7).coerceIn(0.0, 1.0),
                reason = o.optString("reason").take(160),
                isEmergency = priority == Priority.CRITICAL,
                source = "gemini"
            )
        } catch (e: Exception) {
            null
        }
    }

    private companion object {
        const val TAG = "GeminiTriage"
        // Tried in order. Replace with a model listed in your Firebase AI Logic console if both fail.
        val MODELS = listOf("gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.5-flash-lite")
    }
}