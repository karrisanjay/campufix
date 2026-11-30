package com.example.campusfix.data.ai

import com.example.campusfix.data.model.Category
import com.example.campusfix.data.model.Priority

class TriageService(private val gemini: GeminiTriage) {

    /** Gemini first; if it fails, offline keywords (plus photo hints). Never throws, never blocks submission. */
    suspend fun triage(
        categories: List<Category>,
        description: String,
        location: String,
        photo: ByteArray?
    ): TriageResult {
        val keyword = KeywordClassifier.classify(categories, description)
        val labels = if (photo != null) ImageHints.labels(photo) else emptyList()

        val ai = gemini.classify(categories, description, location, photo, labels)
        if (ai != null) {
            val priority = KeywordClassifier.applyFloor(ai.priority, description)
            return ai.copy(priority = priority, isEmergency = priority == Priority.CRITICAL)
        }

        val labelCategory = ImageHints.categoryFromLabels(labels, categories)
        val base = if (labelCategory != null && keyword.confidence < 0.5) {
            val cat = categories.first { it.id == labelCategory }
            keyword.copy(
                categoryId = cat.id,
                subCategoryId = cat.subCategories.firstOrNull()?.id.orEmpty(),
                confidence = 0.5,
                reason = "The photo looks like a ${cat.name} problem."
            )
        } else keyword
        return base.copy(note = "Smart AI was unavailable, so offline rules were used.")
    }
}