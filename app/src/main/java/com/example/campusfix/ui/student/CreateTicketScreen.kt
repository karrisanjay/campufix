package com.example.campusfix.ui.student

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.campusfix.data.ai.TriageResult
import com.example.campusfix.data.model.Category
import com.example.campusfix.data.repo.TicketRepo
import com.example.campusfix.ui.admin.categoryIcon
import com.example.campusfix.ui.common.AppTextField
import com.example.campusfix.ui.common.DropdownField
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.PriorityTag
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.floorLabel
import com.example.campusfix.ui.common.timeAgo
import com.example.campusfix.ui.common.toImageBitmap
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton

private val stepTitles = listOf("Category", "Location", "Details & photos", "Review")

@Composable
fun CreateTicketScreen(
    vm: CreateTicketViewModel,
    onClose: () -> Unit,
    onViewTicket: (String) -> Unit,
    onScan: () -> Unit
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    MessageEffect(ui.draftMessage, host, vm::consumeDraftMessage)

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(TicketRepo.MAX_PHOTOS)
    ) { uris -> vm.addPhotos(uris) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok -> vm.onCameraResult(ok) }

    BackHandler(enabled = ui.step > 0 && !ui.submitting) { vm.back() }

    ScreenScaffold(
        title = "Report an issue",
        onBack = { if (ui.step > 0 && !ui.submitting) vm.back() else onClose() },
        snackbarHostState = host,
        actions = {
            if (!ui.qrLocked) {
                TextButton(onClick = vm::saveDraft, enabled = !ui.submitting) {
                    Text("Save draft")
                }
            }
        }
    ) { padding ->
        when {
            ui.loadingMaster -> LoadingBox(Modifier.padding(padding))
            ui.masterError != null -> MessageBox(ui.masterError!!, "Retry", vm::loadMaster, Modifier.padding(padding))
            ui.categories.isEmpty() -> MessageBox(
                "No categories are set up yet. Please ask the admin to load the default categories.",
                modifier = Modifier.padding(padding)
            )
            else -> Column(Modifier.padding(padding).fillMaxSize().imePadding()) {
                LinearProgressIndicator(
                    progress = { (ui.step + 1) / TOTAL_STEPS.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Step ${ui.step + 1} of $TOTAL_STEPS · ${stepTitles[ui.step]}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (ui.step == 0 && ui.hasDraft) {
                        Card(
                            Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Saved draft available",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = vm::resumeDraft) { Text("Resume") }
                                TextButton(onClick = vm::discardDraft) { Text("Discard") }
                            }
                        }
                    }

                    when (ui.step) {
                        0 -> CategoryStep(ui, vm)
                        1 -> LocationStep(ui, vm, onScan)
                        2 -> DetailsStep(
                            ui = ui,
                            vm = vm,
                            onCamera = {
                                try {
                                    cameraLauncher.launch(vm.prepareCameraUri())
                                } catch (e: Exception) {
                                    vm.reportError("Could not open the camera.")
                                }
                            },
                            onGallery = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        else -> ReviewStep(ui, vm)
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (ui.error != null) {
                    Text(
                        ui.error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (ui.step > 0) {
                        OutlinedButton(
                            onClick = vm::back,
                            enabled = !ui.submitting,
                            modifier = Modifier.weight(1f).height(52.dp)
                        ) { Text("Back") }
                    }
                    Button(
                        onClick = { if (ui.step == TOTAL_STEPS - 1) vm.submit() else vm.next() },
                        enabled = !ui.submitting && !ui.photoBusy && ui.canProceed,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        if (ui.submitting) {
                            CircularProgressIndicator(
                                Modifier.size(22.dp), strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(if (ui.step == TOTAL_STEPS - 1) "Submit" else "Next")
                        }
                    }
                }
            }
        }
    }

    ui.created?.let { created ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Issue reported") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Your ticket number is ${created.ticketNo}.")
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Your secret closure code", style = MaterialTheme.typography.labelLarge)
                            Text(
                                created.pin.chunked(3).joinToString(" "),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        "Share this code with the technician ONLY when the work is finished. " +
                                "A repair cannot be closed without it. You can see it again on the ticket page.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (created.photosFailed) {
                        Text(
                            "Your ticket was saved, but the photos could not be uploaded.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { onViewTicket(created.ticketId) }) { Text("View ticket") } }
        )
    }
    ui.meTooDone?.let { target ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Added to the existing report") },
            text = {
                Text(
                    "Thanks. You were added to ticket ${target.ticketNo}, so the office can see that more " +
                            "students are affected. No new ticket was created."
                )
            },
            confirmButton = { TextButton(onClick = onClose) { Text("Done") } }
        )
    }
    ui.photoReuseWarning?.let { msg ->
        AlertDialog(
            onDismissRequest = vm::dismissPhotoReuse,
            title = { Text("Photo already used?") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = vm::confirmPhotoReuse) { Text("Use anyway") } },
            dismissButton = { TextButton(onClick = vm::dismissPhotoReuse) { Text("Change photo") } }
        )
    }
}

// ----------------------------------------------------------------- step 1

@Composable
private fun CategoryStep(ui: CreateTicketUiState, vm: CreateTicketViewModel) {
    Text("What is the problem about?", style = MaterialTheme.typography.titleMedium)
    ui.categories.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEach { c ->
                CategoryCard(
                    category = c,
                    selected = c.id == ui.categoryId,
                    onClick = { vm.selectCategory(c.id) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    val cat = ui.categories.firstOrNull { it.id == ui.categoryId }
    if (cat != null) {
        DropdownField(
            label = "Sub-category (what exactly?)",
            selectedText = cat.subCategories.firstOrNull { it.id == ui.subCategoryId }?.name.orEmpty(),
            options = cat.subCategories.map { it.name },
            onSelected = { i -> vm.selectSub(cat.subCategories[i].id) }
        )
    }
}

@Composable
private fun CategoryCard(
    category: Category,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(categoryIcon(category.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(category.name, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
        }
    }
}

// ----------------------------------------------------------------- step 2

@Composable
private fun LocationStep(ui: CreateTicketUiState, vm: CreateTicketViewModel, onScan: () -> Unit) {
    Text("Where is the problem?", style = MaterialTheme.typography.titleMedium)

    if (ui.qrLocked) {
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Location verified via QR code", style = MaterialTheme.typography.titleSmall)
                Text(ui.qrLabel, style = MaterialTheme.typography.bodyLarge)
                Text("Tap Next to continue.", style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = vm::unlockLocation) { Text("Change location") }
            }
        }
        return
    }

    OutlinedButton(onClick = onScan, modifier = Modifier.fillMaxWidth()) { Text("Scan a room or area QR code") }

    val block = ui.blocks.firstOrNull { it.id == ui.blockId }
    DropdownField(
        label = "Block / building",
        selectedText = block?.name.orEmpty(),
        options = ui.blocks.map { it.name },
        onSelected = { i -> vm.selectBlock(ui.blocks[i].id) }
    )
    if (ui.blocks.isEmpty()) {
        Text("No blocks have been added yet. Please ask the admin.", color = MaterialTheme.colorScheme.error)
    }

    if (block != null) {
        if (ui.roomsLoading) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        } else {
            val floors = remember(block, ui.rooms) { floorOptions(block, ui.rooms) }
            DropdownField(
                label = "Floor",
                selectedText = ui.floor?.let { floorLabel(it) }.orEmpty(),
                options = floors.map { floorLabel(it) },
                onSelected = { i -> vm.selectFloor(floors[i]) }
            )
        }
    }

    if (block != null && ui.floor != null && !ui.roomsLoading) {
        val onFloor = ui.roomsOnFloor.filter { vm.isRoomSelectable(block.id, it) }
        val ownRoomLabel = "My room is not listed"
        if (onFloor.isNotEmpty()) {
            val selected = onFloor.firstOrNull { it.id == ui.roomId }
            DropdownField(
                label = "Room / area",
                selectedText = when {
                    ui.manualRoom -> ownRoomLabel
                    selected != null -> selected.roomNo + if (selected.isCommonArea) " (common area)" else " (your room)"
                    else -> ""
                },
                options = onFloor.map { it.roomNo + if (it.isCommonArea) " (common area)" else " (your room)" } +
                        ownRoomLabel,
                onSelected = { i ->
                    if (i == onFloor.size) vm.enableManualRoom() else vm.selectRoom(onFloor[i].id)
                }
            )
        }
        if (ui.isManualRoom) {
            AppTextField(
                value = ui.roomText,
                onValueChange = vm::onRoomText,
                label = "Your own room number",
                imeAction = ImeAction.Done
            )
            Text(
                "Type your own room number only if the office has not listed it yet. " +
                        "Common areas must be chosen from the list. If one is missing, ask the office to add it.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

// ----------------------------------------------------------------- step 3

@Composable
private fun DetailsStep(
    ui: CreateTicketUiState,
    vm: CreateTicketViewModel,
    onCamera: () -> Unit,
    onGallery: () -> Unit
) {
    Text("Describe the problem", style = MaterialTheme.typography.titleMedium)
    OutlinedTextField(
        value = ui.description,
        onValueChange = vm::onDescription,
        label = { Text("What is wrong? When did it start?") },
        minLines = 4,
        maxLines = 8,
        supportingText = { Text("${ui.description.trim().length}/500 (minimum 10)") },
        modifier = Modifier.fillMaxWidth()
    )

    Text(
        "Photos (optional, up to ${TicketRepo.MAX_PHOTOS}) help the technician a lot.",
        style = MaterialTheme.typography.bodyMedium
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = onCamera,
            enabled = !ui.photoBusy && ui.photos.size < TicketRepo.MAX_PHOTOS,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.PhotoCamera, contentDescription = null)
            Text("  Camera")
        }
        OutlinedButton(
            onClick = onGallery,
            enabled = !ui.photoBusy && ui.photos.size < TicketRepo.MAX_PHOTOS,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
            Text("  Gallery")
        }
    }
    if (ui.photoBusy) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            Text("Preparing photo...", style = MaterialTheme.typography.bodySmall)
        }
    }
    if (ui.photos.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ui.photos.forEach { p ->
                val bmp = remember(p.id) { p.bytes.toImageBitmap() }
                Box(Modifier.size(84.dp)) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Attached photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                        )
                    }
                    IconButton(
                        onClick = { vm.removePhoto(p.id) },
                        modifier = Modifier.align(Alignment.TopEnd).sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove photo")
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------- step 4

@Composable
private fun ReviewStep(ui: CreateTicketUiState, vm: CreateTicketViewModel) {
    val cat = ui.categories.firstOrNull { it.id == ui.categoryId }
    val sub = cat?.subCategories?.firstOrNull { it.id == ui.subCategoryId }
    val block = ui.blocks.firstOrNull { it.id == ui.blockId }
    val room = ui.rooms.firstOrNull { it.id == ui.roomId }
    val roomText = if (ui.isManualRoom) ui.roomText.trim() else room?.roomNo.orEmpty()

    Text("Check and submit", style = MaterialTheme.typography.titleMedium)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ReviewRow("Category", "${cat?.name.orEmpty()} › ${sub?.name.orEmpty()}")
            ReviewRow("Location", "${block?.name.orEmpty()}, ${ui.floor?.let { floorLabel(it) }.orEmpty()}, $roomText")
            ReviewRow("Problem", ui.description.trim())
            ReviewRow("Photos", if (ui.photos.isEmpty()) "None" else "${ui.photos.size} attached")
        }
    }

    if (ui.triaging) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            Text("Smart check is analysing your report...", style = MaterialTheme.typography.bodyMedium)
        }
    }
    ui.triage?.let { TriageCard(ui, it, vm) }
    if (ui.duplicates.isNotEmpty() && !ui.duplicatesDismissed) DuplicatesCard(ui, vm)

    Text(
        "After you submit you will get a secret closure code. The hostel office reviews the ticket " +
                "and assigns a technician.",
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun TriageCard(ui: CreateTicketUiState, t: TriageResult, vm: CreateTicketViewModel) {
    val suggestedCat = ui.categories.firstOrNull { it.id == t.categoryId }
    val suggestedSub = suggestedCat?.subCategories?.firstOrNull { it.id == t.subCategoryId }
    val differs = suggestedCat != null &&
            (t.categoryId != ui.categoryId || t.subCategoryId != ui.subCategoryId)

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (t.isEmergency) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Smart check", style = MaterialTheme.typography.titleSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Priority: ", style = MaterialTheme.typography.bodyMedium)
                PriorityTag(t.priority)
                Text("  (set automatically)", style = MaterialTheme.typography.bodySmall)
            }
            if (t.isEmergency) {
                Text(
                    "This looks urgent. The hostel office will see it first. If anyone is in danger, " +
                            "call security or the hostel office right now.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (t.reason.isNotBlank()) Text(t.reason, style = MaterialTheme.typography.bodySmall)
            if (differs) {
                Text(
                    "Suggested category: ${suggestedCat?.name.orEmpty()} › ${suggestedSub?.name.orEmpty()}",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedButton(onClick = vm::applySuggestedCategory) { Text("Use suggested category") }
            }
            if (t.note.isNotBlank()) Text(t.note, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun DuplicatesCard(ui: CreateTicketUiState, vm: CreateTicketViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Similar problems were already reported here", style = MaterialTheme.typography.titleSmall)
            Text(
                "If it is the same problem, add yourself to that report instead of creating a new ticket. " +
                        "It helps the technician see how many people are affected.",
                style = MaterialTheme.typography.bodySmall
            )
            ui.duplicates.forEach { d ->
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${d.ticketNo} • ${d.subCategoryName}", style = MaterialTheme.typography.labelLarge)
                        Text(d.description.take(120), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${d.affectedCount} reported • ${timeAgo(d.createdAt)} • ${d.status}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        if (d.createdBy == vm.uid) {
                            Text("This is your own report.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Button(
                                onClick = { vm.addMeToo(d.id) },
                                enabled = !ui.meTooBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (ui.meTooBusy) "Adding..." else "Same issue – add me too") }
                        }
                    }
                }
            }
            OutlinedButton(onClick = vm::dismissDuplicates, modifier = Modifier.fillMaxWidth()) {
                Text("Mine is a different issue – continue")
            }
        }
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}