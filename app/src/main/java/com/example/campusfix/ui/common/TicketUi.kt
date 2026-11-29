package com.example.campusfix.ui.common

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.campusfix.data.model.Priority
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.model.TicketStatus
import com.example.campusfix.data.repo.TicketRepo
import com.example.campusfix.ui.theme.PriorityCritical
import com.example.campusfix.ui.theme.PriorityHigh
import com.example.campusfix.ui.theme.PriorityLow
import com.example.campusfix.ui.theme.PriorityMedium
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

fun statusColor(status: String): Color = when (status) {
    TicketStatus.SUBMITTED -> Color(0xFF1976D2)
    TicketStatus.TRIAGED -> Color(0xFF0097A7)
    TicketStatus.ASSIGNED -> Color(0xFF6A1B9A)
    TicketStatus.IN_PROGRESS -> Color(0xFFE8590C)
    TicketStatus.ON_HOLD -> Color(0xFFB8860B)
    TicketStatus.RESOLVED, TicketStatus.CLOSED -> Color(0xFF2E7D32)
    TicketStatus.REOPENED -> Color(0xFFB3261E)
    else -> Color(0xFF757575)   // Rejected, Cancelled
}

fun priorityColor(priority: String): Color = when (priority) {
    Priority.CRITICAL -> PriorityCritical
    Priority.HIGH -> PriorityHigh
    Priority.MEDIUM -> PriorityMedium
    else -> PriorityLow
}

fun floorLabel(floor: Int): String = if (floor == 0) "Ground floor" else "Floor $floor"

/** Active = not finished yet (including Resolved, which still waits for the closure code). */
fun Ticket.isActive(): Boolean = status in TicketStatus.OPEN || status == TicketStatus.RESOLVED

fun Ticket.canReopen(nowMs: Long = System.currentTimeMillis()): Boolean {
    val closed = closedAt?.toDate()?.time ?: return false
    return status == TicketStatus.CLOSED && nowMs - closed < TicketRepo.REOPEN_WINDOW_MS
}

fun timeAgo(ts: Timestamp?): String {
    val millis = ts?.toDate()?.time ?: return "Just now"
    return DateUtils.getRelativeTimeSpanString(
        millis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
    ).toString()
}

fun dateTimeText(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "Just now"
    return SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(date)
}

@Composable
fun StatusChip(status: String, modifier: Modifier = Modifier) {
    val color = statusColor(status)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.15f)
    ) {
        Text(
            status,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PriorityTag(priority: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(
            Modifier.size(10.dp).clip(CircleShape).background(priorityColor(priority))
        )
        Spacer(Modifier.width(6.dp))
        Text(priority, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun TicketCard(ticket: Ticket, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    ticket.ticketNo,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(ticket.status)
            }
            Text(
                "${ticket.categoryName} › ${ticket.subCategoryName}",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                "${ticket.blockName} • ${floorLabel(ticket.floor)} • ${ticket.roomNo}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                ticket.description,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                PriorityTag(ticket.priority)
                Spacer(Modifier.weight(1f))
                Text(timeAgo(ticket.createdAt), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}