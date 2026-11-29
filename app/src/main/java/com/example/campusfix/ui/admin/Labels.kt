package com.example.campusfix.ui.admin

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Carpenter
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.Foundation
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.campusfix.data.model.BlockType

val blockTypeOptions: List<Pair<String, String>> = listOf(
    BlockType.HOSTEL_BOYS to "Boys hostel",
    BlockType.HOSTEL_GIRLS to "Girls hostel",
    BlockType.ACADEMIC to "Academic block",
    BlockType.MESS to "Mess",
    BlockType.OTHER to "Other area"
)

fun blockTypeLabel(type: String): String =
    blockTypeOptions.firstOrNull { it.first == type }?.second ?: type

val categoryIconKeys: List<String> = listOf(
    "plumbing", "electrical", "wifi", "housekeeping", "carpentry",
    "civil", "appliances", "mess", "security", "other"
)

/** If any of these icons is unresolved in your Compose version, replace it with Icons.Filled.Build. */
fun categoryIcon(key: String): ImageVector = when (key) {
    "plumbing" -> Icons.Filled.Plumbing
    "electrical" -> Icons.Filled.ElectricalServices
    "wifi" -> Icons.Filled.Wifi
    "housekeeping" -> Icons.Filled.CleaningServices
    "carpentry" -> Icons.Filled.Carpenter
    "civil" -> Icons.Filled.Foundation
    "appliances" -> Icons.Filled.Kitchen
    "mess" -> Icons.Filled.Restaurant
    "security" -> Icons.Filled.Security
    else -> Icons.Filled.MoreHoriz
}