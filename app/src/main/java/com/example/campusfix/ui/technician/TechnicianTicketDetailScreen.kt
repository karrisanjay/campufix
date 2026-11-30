package com.example.campusfix.ui.technician

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.model.TicketStatus
import com.example.campusfix.ui.admin.slaLabel
import com.example.campusfix.ui.common.DropdownField
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.LongTextDialog
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.PhotoViewerDialog
import com.example.campusfix.ui.common.PriorityTag
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.StatusChip
import com.example.campusfix.ui.common.commentItems
import com.example.campusfix.ui.common.dateTimeText
import com.example.campusfix.ui.common.floorLabel
import com.example.campusfix.ui.common.timelineItems
import com.example.campusfix.ui.common.toImageBitmap
import com.example.campusfix.ui.student.TicketDetailViewModel
import com.example.campusfix.ui.common.FeedbackSection

@Composable
fun TechnicianTicketDetailScreen(
    detailVm: TicketDetailViewModel,
    actionsVm: TechnicianActionsViewModel,
    tech: AppUser,
    onBack: () -> Unit
) {
    val d by detailVm.ui.collectAsStateWithLifecycle()
    val a by actionsVm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var showUpdate by remember { mutableStateOf(false) }
    var showHold by remember { mutableStateOf(false) }
    var showFinish by remember { mutableStateOf(false) }
    var showClose by remember { mutableStateOf(false) }
    var showPhoto by remember { mutableStateOf(false) }
    var photoKind by remember { mutableStateOf("after") }
    var viewing by remember { mutableStateOf<ImageBitmap?>(null) }

    MessageEffect(d.message, host, detailVm::consumeMessage)
    MessageEffect(a.message, host, actionsVm::consumeMessage)

    val ticket = d.ticket
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris -> if (ticket != null) actionsVm.uploadPhotos(ticket, uris, photoKind) }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok -> if (ticket != null) actionsVm.onCameraResult(ticket, ok) }

    ScreenScaffold(title = ticket?.ticketNo ?: "Task", onBack = onBack, snackbarHostState = host) { padding ->
        when {
            !d.loaded -> LoadingBox(Modifier.padding(padding))
            ticket == null -> MessageBox(d.error ?: "Task not found.", modifier = Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().imePadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Summary(ticket) }
                item { FeedbackSection(ticket.rating, d.feedback, false, false) { _, _, _, _ -> } }

                if (d.photos.isNotEmpty() || d.photosLoading) {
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

                item {
                    ActionsCard(
                        ticket = ticket, busy = a.busy,
                        onStart = { actionsVm.start(ticket) },
                        onUpdate = { showUpdate = true },
                        onPhoto = { showPhoto = true },
                        onHold = { showHold = true },
                        onClose = { showClose = true },
                        onFinish = { showFinish = true }
                    )
                }

                timelineItems(d.timeline)
                commentItems(
                    comments = d.comments, myUid = tech.uid, text = d.commentText,
                    onTextChange = detailVm::onCommentChange, onSend = detailVm::sendComment,
                    busy = d.busy, inputLabel = "Message the student or office"
                )
            }
        }
    }

    if (ticket != null) {
        if (showUpdate) {
            LongTextDialog(
                title = "Add progress update", label = "What did you do?", confirmLabel = "Add",
                minLength = 3, maxLength = 300, busy = a.busy, onDismiss = { showUpdate = false },
                onConfirm = { actionsVm.addUpdate(ticket, it) { showUpdate = false } }
            )
        }
        if (showHold) {
            LongTextDialog(
                title = "Put on hold", label = "Why? (material, access, vendor...)", confirmLabel = "Hold",
                minLength = 5, maxLength = 200, busy = a.busy, onDismiss = { showHold = false },
                onConfirm = { actionsVm.hold(ticket, it) { showHold = false } }
            )
        }
        if (showFinish) {
            LongTextDialog(
                title = "Student not available?",
                label = "What was fixed? (the office will confirm the closure)", confirmLabel = "Mark finished",
                minLength = 5, maxLength = 300, busy = a.busy, onDismiss = { showFinish = false },
                onConfirm = { actionsVm.finishWithoutCode(ticket, it) { showFinish = false } }
            )
        }
        if (showClose) {
            CodeDialog(
                busy = a.busy, onDismiss = { showClose = false },
                onSubmit = { pin -> actionsVm.closeWithCode(ticket, pin) { showClose = false } }
            )
        }
        if (showPhoto) {
            AlertDialog(
                onDismissRequest = { showPhoto = false },
                title = { Text("Add photo") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DropdownField(
                            label = "Type", selectedText = if (photoKind == "before") "Before the work" else "After the work",
                            options = listOf("Before the work", "After the work"),
                            onSelected = { i -> photoKind = if (i == 0) "before" else "after" }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    showPhoto = false
                                    try {
                                        cameraLauncher.launch(actionsVm.prepareCameraUri(photoKind))
                                    } catch (e: Exception) { /* camera not available */ }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Camera") }
                            OutlinedButton(
                                onClick = {
                                    showPhoto = false
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Gallery") }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = { showPhoto = false }) { Text("Close") } }
            )
        }
    }
    viewing?.let { PhotoViewerDialog(it) { viewing = null } }
}

@Composable
private fun Summary(t: Ticket) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${t.categoryName} › ${t.subCategoryName}",
                    style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f)
                )
                StatusChip(t.status)
            }
            Text("${t.blockName} • ${floorLabel(t.floor)} • ${t.roomNo}", style = MaterialTheme.typography.bodyLarge)
            Text(t.description, style = MaterialTheme.typography.bodyMedium)
            Text("Reported by ${t.createdByName} • ${dateTimeText(t.createdAt)}", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                PriorityTag(t.priority)
                val (sla, overdue) = slaLabel(t)
                if (sla.isNotBlank()) {
                    Text(
                        sla, style = MaterialTheme.typography.labelMedium,
                        color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (t.affectedCount > 1) {
                Text("${t.affectedCount} students affected", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge)
            }
            if (t.status == TicketStatus.REOPENED && t.reopenReason.isNotBlank()) {
                Text("Reopened: ${t.reopenReason}", color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }
            if (t.status == TicketStatus.ON_HOLD && t.holdReason.isNotBlank()) {
                Text("On hold: ${t.holdReason}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ActionsCard(
    ticket: Ticket,
    busy: Boolean,
    onStart: () -> Unit,
    onUpdate: () -> Unit,
    onPhoto: () -> Unit,
    onHold: () -> Unit,
    onClose: () -> Unit,
    onFinish: () -> Unit
) {
    val status = ticket.status
    val canStart = status == TicketStatus.ASSIGNED || status == TicketStatus.REOPENED || status == TicketStatus.ON_HOLD
    val working = status == TicketStatus.IN_PROGRESS
    val resolved = status == TicketStatus.RESOLVED
    if (!canStart && !working && !resolved) return

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("What would you like to do?", style = MaterialTheme.typography.titleSmall)
            if (canStart) {
                Button(onClick = onStart, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(if (status == TicketStatus.ON_HOLD) "Resume work" else "Start work")
                }
            }
            if (working) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onUpdate, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Add update") }
                    OutlinedButton(onClick = onPhoto, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Add photo") }
                }
                OutlinedButton(onClick = onHold, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Put on hold") }
            }
            if (working || resolved) {
                Button(onClick = onClose, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text("Close with the student's code")
                }
            }
            if (working) {
                TextButton(onClick = onFinish, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text("Student not available? Mark as finished")
                }
            }
            if (resolved) {
                Text(
                    "Marked as finished. The ticket closes when the student gives you their code, " +
                            "or when the office approves it.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun CodeDialog(busy: Boolean, onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Enter the student's code") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Ask the student for the 6-digit code shown on their ticket page, after they confirm the work is done.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(6) },
                    label = { Text("6-digit code") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(pin) }, enabled = !busy && pin.length == 6) { Text("Close ticket") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } }
    )
}