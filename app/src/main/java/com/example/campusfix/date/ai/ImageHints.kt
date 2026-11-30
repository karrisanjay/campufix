package com.example.campusfix.data.ai

import android.graphics.BitmapFactory
import com.example.campusfix.data.model.Category
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/** Generic image labels (tap, door, wall...) turned into a likely category. Never required, only a hint. */
object ImageHints {

    private val map: List<Pair<String, List<String>>> = listOf(
        "plumbing" to listOf("tap", "faucet", "plumbing", "pipe", "toilet", "sink", "bathroom", "shower", "drain", "water"),
        "electrical" to listOf("light", "lamp", "bulb", "wire", "cable", "electrical", "switch", "socket", "fan", "extension"),
        "wifi_network" to listOf("router", "modem", "network"),
        "carpentry_furniture" to listOf("furniture", "table", "chair", "desk", "door", "window", "cupboard", "wood", "drawer", "bed", "shelf"),
        "civil_structural" to listOf("wall", "ceiling", "tile", "crack", "paint", "brick", "floor", "roof"),
        "appliances" to listOf("refrigerator", "air conditioner", "washing machine", "home appliance", "kitchen appliance", "microwave"),
        "housekeeping" to listOf("trash", "garbage", "waste", "dust", "bin", "insect", "cockroach")
    )

    suspend fun labels(bytes: ByteArray): List<String> {
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return emptyList()
        val labeler = ImageLabeling.getClient(
            ImageLabelerOptions.Builder().setConfidenceThreshold(0.6f).build()
        )
        return try {
            labeler.process(InputImage.fromBitmap(bitmap, 0)).await().map { it.text }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        } finally {
            labeler.close()
        }
    }

    fun categoryFromLabels(labels: List<String>, categories: List<Category>): String? {
        val lower = labels.map { it.lowercase() }
        val best = map
            .map { (id, words) -> id to lower.count { label -> words.any { label.contains(it) } } }
            .maxByOrNull { it.second }
        return best?.takeIf { it.second > 0 && categories.any { c -> c.id == it.first } }?.first
    }
}