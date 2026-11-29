package com.example.campusfix.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

data class Block(
    @DocumentId val id: String = "",
    val name: String = "",
    val type: String = BlockType.HOSTEL_BOYS,
    val floors: Int = 1,
    @get:PropertyName("isActive") @set:PropertyName("isActive")
    var isActive: Boolean = true
)

data class SubCategory(
    val id: String = "",
    val name: String = ""
)

data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val icon: String = "",
    val order: Int = 0,
    @get:PropertyName("isActive") @set:PropertyName("isActive")
    var isActive: Boolean = true,
    val subCategories: List<SubCategory> = emptyList()
)

/** Hours allowed to resolve a ticket, per priority. */
data class SlaSettings(
    val critical: Int = 4,
    val high: Int = 24,
    val medium: Int = 72,
    val low: Int = 168
) {
    fun hoursFor(priority: String): Int = when (priority) {
        Priority.CRITICAL -> critical
        Priority.HIGH -> high
        Priority.MEDIUM -> medium
        else -> low
    }
}