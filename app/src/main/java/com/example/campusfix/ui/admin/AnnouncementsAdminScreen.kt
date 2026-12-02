package com.example.campusfix.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.Announcement
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Block
import com.example.campusfix.data.repo.AnnouncementRepo
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.domain.AdminScope
import com.example.campusfix.ui.common.*
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnnouncementsUiState(
    val items: List<Announcement> = emptyList(),
    val blocks: List<Block> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null
)

class AnnouncementsAdminViewModel(
    private val admin: AppUser,
    private val repo: AnnouncementRepo,
    private val master: MasterDataRepo,
    private val scope: AdminScope
) : ViewModel() {

    private val _ui = MutableStateFlow(AnnouncementsUiState())
    val ui: StateFlow<AnnouncementsUiState> = _ui.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            val b = (master.getAllBlocks() as? AppResult.Success)?.data.orEmpty()
                .filter { it.isActive && scope.allows(it.id) }
            _ui.update { it.copy(blocks = b) }
        }
    }

    fun refresh() {
        _ui.update { it.copy(loading = it.items.isEmpty(), error = null) }
        viewModelScope.launch {
            when (val r = repo.getAll(admin)) {
                is AppResult.Success -> _ui.update { it.copy(items = r.data, loading = false) }
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    fun create(title: String, body: String, type: String, blockId: String?, hours: Int, onOk: () -> Unit) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = repo.create(admin, title, body, type, blockId, hours)) {
                is AppResult.Success -> {
                    _ui.update { it.copy(busy = false, message = "Posted.") }
                    onOk()
                    refresh()
                }
                is AppResult.Error -> _ui.update { it.copy(busy = false, message = r.message) }
            }
        }
    }

    fun delete(a: Announcement) {
        viewModelScope.launch {
            val r = repo.delete(a.id)
            _ui.update { it.copy(message = if (r is AppResult.Error) r.message else "Deleted.") }
            refresh()
        }
    }
}

@Composable
fun AnnouncementsAdminScreen(
    vm: AnnouncementsAdminViewModel,
    onBack: () -> Unit,
    canAll: Boolean
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var showNew by remember { mutableStateOf(false) }
    MessageEffect(ui.message, host, vm::consumeMessage)
    val now = System.currentTimeMillis()

    ScreenScaffold(
        title = "Notices & outages", onBack = onBack, snackbarHostState = host,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNew = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Post notice") }
            )
        }
    ) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null && ui.items.isEmpty() -> MessageBox(ui.error!!, "Retry", vm::refresh, Modifier.padding(padding))
            ui.items.isEmpty() -> MessageBox("Nothing posted yet.", modifier = Modifier.padding(padding))
            else -> LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                items(ui.items, key = { it.id }) { a ->
                    val expired = (a.expiresAt?.toDate()?.time ?: Long.MAX_VALUE) <= now
                    ListItem(
                        headlineContent = { Text((if (a.type == "outage") "OUTAGE: " else "") + a.title) },
                        supportingContent = {
                            Text(
                                a.body + "\n" +
                                        (if (a.blockIds.isEmpty()) "All blocks" else "${ui.blocks.firstOrNull { it.id == a.blockIds[0] }?.name ?: "1 block"}") +
                                        " • " + (if (expired) "expired" else "until ${dateTimeText(a.expiresAt)}")
                            )
                        },
                        trailingContent = {
                            IconButton(onClick = { vm.delete(a) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete")
                            }
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    if (showNew) {
        NewAnnouncementDialog(
            blocks = ui.blocks,
            busy = ui.busy,
            canAll = canAll,
            onDismiss = { showNew = false },
            onPost = { t, b, ty, blk, h -> vm.create(t, b, ty, blk, h) { showNew = false } }
        )
    }
}

@Composable
private fun NewAnnouncementDialog(
    blocks: List<Block>,
    busy: Boolean,
    canAll: Boolean,
    onDismiss: () -> Unit,
    onPost: (title: String, body: String, type: String, blockId: String?, hours: Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var outage by remember { mutableStateOf(false) }
    var blockIndex by remember { mutableIntStateOf(if (canAll) -1 else 0) }
    var hours by remember { mutableStateOf("24") }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Post a notice") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(title, { title = it.take(60) }, "Title (e.g. Water supply off)")
                OutlinedTextField(
                    value = body, onValueChange = { body = it.take(300) },
                    label = { Text("Message") }, minLines = 2, maxLines = 5, modifier = Modifier.fillMaxWidth()
                )
                DropdownField(
                    "Type", if (outage) "Outage (shown in red)" else "Notice",
                    listOf("Notice", "Outage (shown in red)"), { outage = it == 1 }
                )
                DropdownField(
                    "Audience",
                    if (blockIndex < 0) "All blocks" else blocks.getOrNull(blockIndex)?.name.orEmpty(),
                    (if (canAll) listOf("All blocks") else emptyList()) + blocks.map { it.name },
                    { i -> blockIndex = if (canAll) i - 1 else i }
                )
                AppTextField(
                    hours, { hours = it.filter(Char::isDigit).take(3) }, "Visible for (hours)",
                    keyboardType = KeyboardType.Number
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onPost(
                        title,
                        body,
                        if (outage) "outage" else "notice",
                        blocks.getOrNull(blockIndex)?.id,
                        hours.toIntOrNull() ?: 24
                    )
                },
                enabled = !busy
            ) { Text(if (busy) "Posting..." else "Post") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } }
    )
}