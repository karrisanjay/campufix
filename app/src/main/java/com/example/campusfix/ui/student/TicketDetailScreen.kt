package com.example.campusfix.ui.student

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.campusfix.data.model.Role
import com.example.campusfix.data.model.TicketStatus
import com.example.campusfix.ui.common.ConfirmDialog
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.LongTextDialog
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.PhotoViewerDialog
import com.example.campusfix.ui.common.PriorityTag
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.StatusChip
import com.example.campusfix.ui.common.canReopen
import com.example.campusfix.ui.common.dateTimeText
import com.example.campusfix.ui.common.floorLabel
import com.example.campusfix.ui.common.isActive
import com.example.campusfix.ui.common.statusColor
import com.example.campusfix.ui.common.toImageBitmap
import com.example.campusfix.ui.common.FeedbackSection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

@Composable
fun TicketDetailScreen(
    vm: TicketDetailViewModel,
    user: AppUser,
    onBack: () -> Unit
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var showEdit by remember { mutableStateOf(false) }
    var showCancel by remember { mutableStateOf(false) }
    var showReopen by remember { mutableStateOf(false) }
    var pinRevealed by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf<ImageBitmap?>(null) }

    MessageEffect(ui.message, host, vm::consumeMessage)

    ScreenScaffold(
        title = ui.ticket?.ticketNo ?: "Ticket",
        onBack = onBack,
        snackbarHostState = host
    ) { padding ->
        val ticket = ui.ticket
        when {
            !ui.loaded -> LoadingBox(Modifier.padding(padding))
            ticket == null -> MessageBox(
                ui.error ?: "This ticket was not found.",
                modifier = Modifier.padding(padding)
            )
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
                                    "${ticket.categoryName} › ${ticket.subCategoryName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusChip(ticket.status)
                            }
                            Text(
                                "${ticket.blockName} • ${floorLabel(ticket.floor)} • ${ticket.roomNo}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(ticket.description, style = MaterialTheme.typography.bodyLarge)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PriorityTag(ticket.priority)
                                Spacer(Modifier.weight(1f))
                                Text(dateTimeText(ticket.createdAt), style = MaterialTheme.typography.labelSmall)
                            }
                            if (ticket.affectedCount > 1) {
                                Text(
                                    "${ticket.affectedCount} students reported this same issue.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (ticket.assignedToName.isNotBlank()) {
                                Text(
                                    "Technician: ${ticket.assignedToName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (ticket.reopenReason.isNotBlank() && ticket.status == TicketStatus.REOPENED) {
                                Text(
                                    "Reopened: ${ticket.reopenReason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                // ------------------------------------------------ photos
                if (ticket.photoCount > 0 || ui.photos.isNotEmpty() || ui.photosLoading) {
                    item {
                        Text("Photos", style = MaterialTheme.typography.titleMedium)
                    }
                    item {
                        if (ui.photosLoading) {
                            LoadingBox(Modifier.size(80.dp))
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ui.photos.size) { index ->
                                    val bmp = remember(ui.photos[index]) { ui.photos[index].toImageBitmap() }
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = "Photo ${index + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(110.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { viewing = bmp }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ------------------------------------------------ closure code
                if (ui.pin != null && ticket.isActive() && ticket.createdBy == user.uid) {
                    item {
                        Card(
                            Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(
                                Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Your secret closure code", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    if (pinRevealed) ui.pin!!.chunked(3).joinToString(" ") else "••• •••",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(onClick = { pinRevealed = !pinRevealed }) {
                                    Text(if (pinRevealed) "Hide code" else "Show code")
                                }
                                Text(
                                    "Give this code to the technician only after the work is done and you are satisfied.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                if (ticket.createdBy == user.uid && (ticket.rating != null || ticket.status == TicketStatus.CLOSED)) {
                    item {
                        FeedbackSection(
                            rating = ticket.rating,
                            feedback = ui.feedback,
                            canRate = ticket.status == TicketStatus.CLOSED,
                            busy = ui.busy
                        ) { r, tags, c, f -> vm.submitFeedback(ticket, r, tags, c, f) }
                    }
                }

                // ------------------------------------------------ actions
                if (ticket.status == TicketStatus.SUBMITTED && ticket.createdBy == user.uid) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = { showEdit = true },
                                enabled = !ui.busy,
                                modifier = Modifier.weight(1f)
                            ) { Text("Edit description") }
                            OutlinedButton(
                                onClick = { showCancel = true },
                                enabled = !ui.busy,
                                modifier = Modifier.weight(1f)
                            ) { Text("Cancel ticket") }
                        }
                    }
                }
                if (ticket.canReopen() && ticket.createdBy == user.uid) {
                    item {
                        Button(
                            onClick = { showReopen = true },
                            enabled = !ui.busy,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Problem not fixed? Reopen") }
                    }
                }

                // ------------------------------------------------ timeline
                // ------------------------------------------------ timeline
                item {
                    Text(
                        "Progress",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                if (ui.timeline.isEmpty()) {
                    item { Text("No updates yet.", style = MaterialTheme.typography.bodySmall) }
                }
                items(ui.timeline, key = { it.id }) { entry ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Spacer(
                            Modifier
                                .padding(top = 6.dp)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(statusColor(entry.action))
                        )
                        Column {
                            Text(entry.action, style = MaterialTheme.typography.titleSmall)
                            if (entry.note.isNotBlank()) {
                                Text(entry.note, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(
                                "${entry.byName} • ${dateTimeText(entry.at)}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                // ------------------------------------------------ comments
                // ------------------------------------------------ comments
                item {
                    HorizontalDivider()
                    Text(
                        "Comments",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 12.dp).semantics { heading() }
                    )
                }
                if (ui.comments.isEmpty()) {
                    item { Text("No comments yet.", style = MaterialTheme.typography.bodySmall) }
                }
                items(ui.comments, key = { it.id }) { c ->
                    val mine = c.byUid == user.uid
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (mine) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            (if (mine) "You" else c.byName) + roleSuffix(c.role),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(c.text, style = MaterialTheme.typography.bodyMedium)
                        Text(dateTimeText(c.at), style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (ticket.status != TicketStatus.CANCELLED) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = ui.commentText,
                                onValueChange = vm::onCommentChange,
                                label = { Text("Add a comment") },
                                maxLines = 3,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = vm::sendComment,
                                enabled = !ui.busy && ui.commentText.isNotBlank()
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send comment")
                            }
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------- dialogs
    if (showEdit) {
        LongTextDialog(
            title = "Edit description",
            label = "Description",
            initial = ui.ticket?.description.orEmpty(),
            minLength = 10,
            busy = ui.busy,
            onDismiss = { showEdit = false },
            onConfirm = { vm.editDescription(it) { showEdit = false } }
        )
    }
    if (showCancel) {
        ConfirmDialog(
            title = "Cancel this ticket?",
            text = "Use this if the problem is already solved or was reported by mistake.",
            confirmLabel = "Cancel ticket",
            onConfirm = { showCancel = false; vm.cancelTicket {} },
            onDismiss = { showCancel = false }
        )
    }
    if (showReopen) {
        LongTextDialog(
            title = "Reopen ticket",
            label = "What is still wrong?",
            confirmLabel = "Reopen",
            minLength = 5,
            maxLength = 300,
            busy = ui.busy,
            onDismiss = { showReopen = false },
            onConfirm = { vm.reopen(it) { showReopen = false } }
        )
    }
    viewing?.let { PhotoViewerDialog(it) { viewing = null } }
}

private fun roleSuffix(role: String): String = when (role) {
    Role.MASTER -> " (Master)"
    Role.ADMIN -> " (Admin)"
    Role.TECHNICIAN -> " (Technician)"
    else -> ""
}