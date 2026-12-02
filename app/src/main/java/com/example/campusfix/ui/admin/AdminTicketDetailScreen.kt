package com.example.campusfix.ui.admin

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Priority
import com.example.campusfix.data.model.Role
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.model.TicketStatus
import com.example.campusfix.ui.common.FeedbackSection
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.LongTextDialog
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.PhotoViewerDialog
import com.example.campusfix.ui.common.PriorityTag
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.StatusChip
import com.example.campusfix.ui.common.dateTimeText
import com.example.campusfix.ui.common.floorLabel
import com.example.campusfix.ui.common.isActive
import com.example.campusfix.ui.common.statusColor
import com.example.campusfix.ui.common.toImageBitmap
import com.example.campusfix.ui.student.TicketDetailViewModel

@Composable
fun AdminTicketDetailScreen(
    detailVm: TicketDetailViewModel,
    actionsVm: AdminTicketActionsViewModel,
    admin: AppUser,
    onBack: () -> Unit
) {
    val d by detailVm.ui.collectAsStateWithLifecycle()
    val a by actionsVm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var showAssign by remember { mutableStateOf(false) }
    var showPriority by remember { mutableStateOf(false) }
    var showHold by remember { mutableStateOf(false) }
    var showReject by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf<ImageBitmap?>(null) }
    var showOverride by remember { mutableStateOf(false) }
    var showWarn by remember { mutableStateOf(false) }

    MessageEffect(d.message, host, detailVm::consumeMessage)
    MessageEffect(a.message, host, actionsVm::consumeMessage)

    ScreenScaffold(title = d.ticket?.ticketNo ?: "Ticket", onBack = onBack, snackbarHostState = host) { padding ->
        val t = d.ticket
        when {
            !d.loaded -> LoadingBox(Modifier.padding(padding))
            t == null -> MessageBox(d.error ?: "Ticket not found.", modifier = Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().imePadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ------------------------------------------------ summary
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${t.categoryName} › ${t.subCategoryName}",
                                    style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f)
                                )
                                StatusChip(t.status)
                            }
                            Text("${t.blockName} • ${floorLabel(t.floor)} • ${t.roomNo}")
                            Text("Reported by ${t.createdByName} • ${dateTimeText(t.createdAt)}",
                                style = MaterialTheme.typography.bodySmall)
                            Text(t.description, style = MaterialTheme.typography.bodyLarge)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                PriorityTag(t.priority)
                                val (sla, overdue) = slaLabel(t)
                                if (sla.isNotBlank()) {
                                    Text(sla, style = MaterialTheme.typography.labelMedium,
                                        color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            if (t.affectedCount > 1) {
                                Text("${t.affectedCount} students affected", style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary)
                            }
                            if (t.assignedToName.isNotBlank()) {
                                Text("Technician: ${t.assignedToName}", style = MaterialTheme.typography.bodyMedium)
                            }
                            if (t.holdReason.isNotBlank() && t.status == TicketStatus.ON_HOLD) {
                                Text("On hold: ${t.holdReason}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (t.progressNote.isNotBlank() && t.status == TicketStatus.REJECTED) {
                                Text("Rejected: ${t.progressNote}", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                item { FeedbackSection(t.rating, d.feedback, false, false) { _, _, _, _ -> } }

                // ------------------------------------------------ smart triage (AI said vs final)
                if (t.aiCategory.isNotBlank()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Smart triage said", style = MaterialTheme.typography.labelLarge)
                                Text("${t.aiCategory} • ${t.aiPriority} • ${(t.aiConfidence * 100).toInt()}% sure",
                                    style = MaterialTheme.typography.bodyMedium)
                                if (t.aiReason.isNotBlank()) Text(t.aiReason, style = MaterialTheme.typography.bodySmall)
                                if (t.aiPriority.isNotBlank() && t.aiPriority != t.priority) {
                                    Text("Priority was changed by the office to ${t.priority}.",
                                        style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // ------------------------------------------------ photos
                if (t.photoCount > 0 || d.photos.isNotEmpty() || d.photosLoading) {
                    item {
                        if (d.photosLoading) {
                            LoadingBox(Modifier.size(90.dp))
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(d.photos.size) { i ->
                                    val bmp = remember(d.photos[i]) { d.photos[i].toImageBitmap() }
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp, contentDescription = "Photo ${i + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(110.dp).clip(RoundedCornerShape(10.dp))
                                                .clickable { viewing = bmp }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ------------------------------------------------ admin actions
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Admin actions", style = MaterialTheme.typography.titleSmall)
                            val finished = !t.isActive()
                            if (t.status == TicketStatus.SUBMITTED) {
                                Button(
                                    onClick = { actionsVm.confirmTriage(t) },
                                    enabled = !a.busy, modifier = Modifier.fillMaxWidth()
                                ) { Text("Confirm triage") }
                            }
                            Button(
                                onClick = { showAssign = true },
                                enabled = !a.busy && !finished, modifier = Modifier.fillMaxWidth()
                            ) { Text(if (t.assignedTo.isNullOrBlank()) "Assign technician" else "Reassign technician") }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { showPriority = true },
                                    enabled = !a.busy && !finished, modifier = Modifier.weight(1f)
                                ) { Text("Priority") }
                                OutlinedButton(
                                    onClick = { showHold = true },
                                    enabled = !a.busy && !finished, modifier = Modifier.weight(1f)
                                ) { Text("Hold") }
                                OutlinedButton(
                                    onClick = { showReject = true },
                                    enabled = !a.busy && !finished, modifier = Modifier.weight(1f)
                                ) { Text("Reject") }
                            }
                            if (t.status == TicketStatus.RESOLVED || t.status == TicketStatus.IN_PROGRESS ||
                                t.status == TicketStatus.ASSIGNED || t.status == TicketStatus.ON_HOLD
                            ) {
                                OutlinedButton(
                                    onClick = { showOverride = true },
                                    enabled = !a.busy, modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (t.status == TicketStatus.RESOLVED) "Technician finished: close (override)"
                                        else "Close with override"
                                    )
                                }
                            }
                            TextButton(
                                onClick = { showWarn = true },
                                enabled = !a.busy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Warn reporter (spam/abuse)", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                // ------------------------------------------------ timeline
                item { Text("Progress", style = MaterialTheme.typography.titleMedium) }
                items(d.timeline, key = { it.id }) { e ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Spacer(Modifier.padding(top = 6.dp).size(12.dp).clip(CircleShape).background(statusColor(e.action)))
                        Column {
                            Text(e.action, style = MaterialTheme.typography.titleSmall)
                            if (e.note.isNotBlank()) Text(e.note, style = MaterialTheme.typography.bodyMedium)
                            Text("${e.byName} • ${dateTimeText(e.at)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // ------------------------------------------------ comments
                item {
                    HorizontalDivider()
                    Text("Comments", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
                }
                items(d.comments, key = { it.id }) { c ->
                    val mine = c.byUid == admin.uid
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(
                                if (mine) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            ).padding(12.dp)
                    ) {
                        val who = when (c.role) {
                            Role.MASTER -> " (Master)"
                            Role.ADMIN -> " (Admin)"
                            Role.TECHNICIAN -> " (Technician)"
                            else -> " (Student)"
                        }
                        Text((if (mine) "You" else c.byName) + who, style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary)
                        Text(c.text, style = MaterialTheme.typography.bodyMedium)
                        Text(dateTimeText(c.at), style = MaterialTheme.typography.labelSmall)
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = d.commentText, onValueChange = detailVm::onCommentChange,
                            label = { Text("Reply to the student") }, maxLines = 3, modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = detailVm::sendComment, enabled = !d.busy && d.commentText.isNotBlank()) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------- dialogs
    val t = d.ticket
    if (t != null) {
        if (showAssign) {
            AssignDialog(
                ticket = t, technicians = a.technicians, workload = a.workload, busy = a.busy,
                onDismiss = { showAssign = false },
                onPick = { tech -> actionsVm.assign(t, tech) { showAssign = false } }
            )
        }
        if (showPriority) {
            PriorityDialog(
                current = t.priority, busy = a.busy, onDismiss = { showPriority = false },
                onPick = { p -> actionsVm.setPriority(t, p) { showPriority = false } }
            )
        }
        if (showHold) {
            LongTextDialog(
                title = "Put on hold", label = "Reason (the student will see it)", confirmLabel = "Hold",
                minLength = 5, maxLength = 200, busy = a.busy, onDismiss = { showHold = false },
                onConfirm = { actionsVm.hold(t, it) { showHold = false } }
            )
        }
        if (showReject) {
            LongTextDialog(
                title = "Reject ticket", label = "Reason (the student will see it)", confirmLabel = "Reject",
                minLength = 5, maxLength = 200, busy = a.busy, onDismiss = { showReject = false },
                onConfirm = { actionsVm.reject(t, it) { showReject = false } }
            )
        }
        if (showOverride) {
            LongTextDialog(
                title = "Close with override",
                label = "Reason (logged in the audit log)", confirmLabel = "Close ticket",
                minLength = 8, maxLength = 200, busy = a.busy, onDismiss = { showOverride = false },
                onConfirm = { actionsVm.forceClose(t, it) { showOverride = false } }
            )
        }
        if (showWarn) {
            LongTextDialog(
                title = "Warn ${t.createdByName}",
                label = "Reason (3 warnings automatically deactivate the account)",
                confirmLabel = "Issue warning",
                minLength = 5, maxLength = 200, busy = a.busy, onDismiss = { showWarn = false },
                onConfirm = { actionsVm.warnReporter(t, it) { showWarn = false } }
            )
        }
    }
    viewing?.let { PhotoViewerDialog(it) { viewing = null } }
}

@Composable
private fun AssignDialog(
    ticket: Ticket,
    technicians: List<AppUser>,
    workload: Map<String, Int>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onPick: (AppUser) -> Unit
) {
    val sorted = remember(technicians, workload, ticket.categoryId) {
        technicians.sortedWith(
            compareByDescending<AppUser> { ticket.categoryId in it.skills }
                .thenByDescending { it.isAvailable }
                .thenBy { workload[it.uid] ?: 0 }
        )
    }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Assign technician") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (sorted.isEmpty()) {
                    Text("No active technicians. Add one under Manage → Technicians.")
                }
                sorted.forEachIndexed { index, tech ->
                    val match = ticket.categoryId in tech.skills
                    ListItem(
                        headlineContent = { Text(tech.name) },
                        supportingContent = {
                            Text(
                                (if (match) "Skill match • " else "") +
                                        "${workload[tech.uid] ?: 0} active tasks" +
                                        (if (!tech.isAvailable) " • Off duty" else "") +
                                        (if (index == 0 && match) " • Recommended" else "")
                            )
                        },
                        modifier = Modifier.clickable(enabled = !busy) { onPick(tech) }
                    )
                    HorizontalDivider()
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } }
    )
}

@Composable
private fun PriorityDialog(current: String, busy: Boolean, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var selected by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Change priority") },
        text = {
            Column {
                Priority.ALL.forEach { p ->
                    Row(
                        Modifier.fillMaxWidth().clickable { selected = p },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == p, onClick = { selected = p })
                        PriorityTag(p)
                    }
                }
                Text("The SLA deadline is recalculated from the time the ticket was created.",
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(selected) }, enabled = !busy && selected != current) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } }
    )
}