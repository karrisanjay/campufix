package com.example.campusfix.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.campusfix.data.model.TicketFeedback
import androidx.compose.foundation.layout.sizeIn

private val tagRows = listOf(listOf("Quick", "Polite", "Clean work"), listOf("Late", "Incomplete"))

@Composable
fun StarRow(rating: Int, onRate: ((Int) -> Unit)? = null) {
    Row {
        for (i in 1..5) {
            val icon = if (i <= rating) Icons.Filled.Star else Icons.Filled.StarBorder
            if (onRate != null) {
                IconButton(
                    onClick = { onRate(i) },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(icon, contentDescription = "$i stars", tint = MaterialTheme.colorScheme.primary)
                }
            } else {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/**
 * Shows the given rating if there is one. Otherwise, if [canRate], shows the rating form.
 * Used read-only (canRate = false) on admin and technician pages: it then draws nothing until a rating exists.
 */
@Composable
fun FeedbackSection(
    rating: Int?,
    feedback: TicketFeedback?,
    canRate: Boolean,
    busy: Boolean,
    onSubmit: (rating: Int, tags: List<String>, comment: String, fixed: Boolean) -> Unit
) {
    if (rating != null) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Student rating", style = MaterialTheme.typography.titleSmall)
                StarRow(rating)
                if (feedback != null) {
                    if (feedback.tags.isNotEmpty()) {
                        Text(feedback.tags.joinToString(" • "), style = MaterialTheme.typography.labelLarge)
                    }
                    if (feedback.comment.isNotBlank()) {
                        Text("“${feedback.comment}”", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!feedback.fixed) {
                        Text("The student said the problem was NOT fixed.",
                            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        return
    }
    if (!canRate) return

    var stars by remember { mutableIntStateOf(0) }
    var tags by remember { mutableStateOf(setOf<String>()) }
    var comment by remember { mutableStateOf("") }
    var fixed by remember { mutableStateOf(true) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("How was the repair?", style = MaterialTheme.typography.titleMedium)
            StarRow(stars) { stars = it }
            tagRows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { tag ->
                        FilterChip(
                            selected = tag in tags,
                            onClick = { tags = if (tag in tags) tags - tag else tags + tag },
                            label = { Text(tag) }
                        )
                    }
                }
            }
            Text("Was the problem actually fixed?", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = fixed, onClick = { fixed = true }, label = { Text("Yes, fixed") })
                FilterChip(selected = !fixed, onClick = { fixed = false }, label = { Text("No, still a problem") })
            }
            OutlinedTextField(
                value = comment, onValueChange = { comment = it.take(300) },
                label = { Text(if (fixed) "Comment (optional)" else "What is still wrong?") },
                minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSubmit(stars, tags.toList(), comment, fixed) },
                enabled = !busy && stars > 0 && (fixed || comment.trim().length >= 5),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (fixed) "Submit feedback" else "Submit and reopen ticket") }
        }
    }
}