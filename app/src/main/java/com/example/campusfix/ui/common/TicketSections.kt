package com.example.campusfix.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.campusfix.data.model.Role
import com.example.campusfix.data.model.TicketComment
import com.example.campusfix.data.model.TimelineEntry

fun LazyListScope.timelineItems(entries: List<TimelineEntry>) {
    item { Text("Progress", style = MaterialTheme.typography.titleMedium) }
    if (entries.isEmpty()) item { Text("No updates yet.", style = MaterialTheme.typography.bodySmall) }
    items(entries, key = { it.id }) { e ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Spacer(Modifier.padding(top = 6.dp).size(12.dp).clip(CircleShape).background(statusColor(e.action)))
            Column {
                Text(e.action, style = MaterialTheme.typography.titleSmall)
                if (e.note.isNotBlank()) Text(e.note, style = MaterialTheme.typography.bodyMedium)
                Text("${e.byName} • ${dateTimeText(e.at)}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

fun LazyListScope.commentItems(
    comments: List<TicketComment>,
    myUid: String,
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    busy: Boolean,
    inputLabel: String = "Add a comment"
) {
    item {
        HorizontalDivider()
        Text("Comments", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
    }
    items(comments, key = { it.id }) { c ->
        val mine = c.byUid == myUid
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(
                    if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ).padding(12.dp)
        ) {
            val who = when (c.role) {
                Role.MASTER -> " (Master)"
                Role.ADMIN -> " (Admin)"
                Role.TECHNICIAN -> " (Technician)"
                else -> " (Student)"
            }
            Text(
                (if (mine) "You" else c.byName) + who,
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary
            )
            Text(c.text, style = MaterialTheme.typography.bodyMedium)
            Text(dateTimeText(c.at), style = MaterialTheme.typography.labelSmall)
        }
    }
    item {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text, onValueChange = onTextChange, label = { Text(inputLabel) },
                maxLines = 3, modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = onSend, enabled = !busy && text.isNotBlank()) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
            }
        }
    }
}