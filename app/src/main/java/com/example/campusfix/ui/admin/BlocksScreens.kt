package com.example.campusfix.ui.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.Block
import com.example.campusfix.data.model.BlockType
import com.example.campusfix.data.model.Room
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.domain.AdminScope
import com.example.campusfix.ui.common.AppTextField
import com.example.campusfix.ui.common.ConfirmDialog
import com.example.campusfix.ui.common.DropdownField
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ===================================================================== list

data class BlocksUiState(
    val blocks: List<Block> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val saving: Boolean = false,
    val message: String? = null
)

class BlocksViewModel(
    private val repo: MasterDataRepo,
    private val scope: AdminScope
) : ViewModel() {

    private val _ui = MutableStateFlow(BlocksUiState())
    val ui: StateFlow<BlocksUiState> = _ui.asStateFlow()

    fun refresh() {
        _ui.update { it.copy(loading = it.blocks.isEmpty(), error = null) }
        viewModelScope.launch {
            when (val r = repo.getAllBlocks()) {
                is AppResult.Success -> _ui.update {
                    it.copy(blocks = r.data.filter { b -> scope.allows(b.id) }, loading = false)
                }
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    fun create(name: String, type: String, floorsText: String, onOk: () -> Unit) {
        val floors = floorsText.trim().toIntOrNull()
        if (name.trim().length < 2) {
            _ui.update { it.copy(message = "Enter a block name.") }
            return
        }
        if (floors == null || floors !in 1..60) {
            _ui.update { it.copy(message = "Floors must be a number between 1 and 60.") }
            return
        }
        if (_ui.value.saving) return
        _ui.update { it.copy(saving = true) }
        viewModelScope.launch {
            when (val r = repo.createBlock(name, type, floors)) {
                is AppResult.Success -> {
                    _ui.update { it.copy(saving = false, message = "Block added.") }
                    onOk()
                    refresh()
                }
                is AppResult.Error -> _ui.update { it.copy(saving = false, message = r.message) }
            }
        }
    }
}

@Composable
fun BlocksScreen(
    vm: BlocksViewModel,
    onBack: () -> Unit,
    onOpenBlock: (String) -> Unit,
    canAdd: Boolean
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var showAdd by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.refresh() }
    MessageEffect(ui.message, host, vm::consumeMessage)

    ScreenScaffold(
        title = "Blocks & areas",
        onBack = onBack,
        snackbarHostState = host,
        floatingActionButton = {
            if (canAdd) {
                ExtendedFloatingActionButton(
                    onClick = { showAdd = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add block") }
                )
            }
        }
    ) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null && ui.blocks.isEmpty() ->
                MessageBox(ui.error!!, "Retry", vm::refresh, Modifier.padding(padding))
            ui.blocks.isEmpty() ->
                MessageBox(
                    if (canAdd) "No blocks yet. Tap \"Add block\" to create your first hostel block."
                    else "No blocks are assigned to you yet. Ask the master.",
                    modifier = Modifier.padding(padding)
                )
            else -> LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                items(ui.blocks, key = { it.id }) { b ->
                    ListItem(
                        headlineContent = { Text(b.name) },
                        supportingContent = {
                            Text(
                                blockTypeLabel(b.type) + " • ${b.floors} floors" +
                                        if (!b.isActive) " • INACTIVE" else ""
                            )
                        },
                        trailingContent = {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                        },
                        modifier = Modifier.clickable { onOpenBlock(b.id) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    if (canAdd && showAdd) {
        BlockFormDialog(
            title = "Add block",
            initial = null,
            saving = ui.saving,
            onDismiss = { showAdd = false },
            onSubmit = { n, t, f -> vm.create(n, t, f) { showAdd = false } }
        )
    }
}

@Composable
fun BlockFormDialog(
    title: String,
    initial: Block?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (name: String, type: String, floors: String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var type by remember { mutableStateOf(initial?.type ?: BlockType.HOSTEL_BOYS) }
    var floors by remember { mutableStateOf(initial?.floors?.toString() ?: "4") }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppTextField(name, { name = it }, "Block name (e.g. Hostel Block A)")
                DropdownField(
                    label = "Type",
                    selectedText = blockTypeLabel(type),
                    options = blockTypeOptions.map { it.second },
                    onSelected = { i -> type = blockTypeOptions[i].first }
                )
                AppTextField(
                    floors, { floors = it.filter(Char::isDigit) }, "Number of floors",
                    keyboardType = KeyboardType.Number, imeAction = ImeAction.Done
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(name, type, floors) }, enabled = !saving) {
                Text(if (saving) "Saving..." else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } }
    )
}

// =================================================================== detail

data class BlockDetailUiState(
    val block: Block? = null,
    val rooms: List<Room> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null
)

class BlockDetailViewModel(
    private val blockId: String,
    private val repo: MasterDataRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(BlockDetailUiState())
    val ui: StateFlow<BlockDetailUiState> = _ui.asStateFlow()

    fun load() {
        _ui.update { it.copy(loading = it.block == null, error = null) }
        viewModelScope.launch {
            val b = repo.getBlock(blockId)
            val r = repo.getRooms(blockId)
            if (b is AppResult.Error) {
                _ui.update { it.copy(loading = false, error = b.message) }
            } else {
                val block = (b as AppResult.Success).data
                _ui.update { s ->
                    s.copy(
                        loading = false,
                        block = block,
                        rooms = (r as? AppResult.Success)?.data ?: s.rooms,
                        message = (r as? AppResult.Error)?.message ?: s.message
                    )
                }
            }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    private fun toast(text: String) = _ui.update { it.copy(message = text) }

    private fun <T> perform(
        okMessage: String,
        onOk: () -> Unit = {},
        call: suspend () -> AppResult<T>
    ) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = call()) {
                is AppResult.Success -> {
                    _ui.update { it.copy(busy = false, message = okMessage) }
                    onOk()
                    load()
                }
                is AppResult.Error -> _ui.update { it.copy(busy = false, message = r.message) }
            }
        }
    }

    fun saveBlock(name: String, type: String, floorsText: String, onOk: () -> Unit) {
        val floors = floorsText.trim().toIntOrNull()
        if (name.trim().length < 2) { toast("Enter a block name."); return }
        if (floors == null || floors !in 1..60) { toast("Floors must be between 1 and 60."); return }
        perform("Block updated.", onOk) { repo.updateBlock(blockId, name, type, floors) }
    }

    fun setActive(active: Boolean) {
        perform(if (active) "Block is now active." else "Block hidden from students.") {
            repo.setBlockActive(blockId, active)
        }
    }

    fun addRange(floorText: String, fromText: String, toText: String, prefix: String, onOk: () -> Unit) {
        val floor = floorText.trim().toIntOrNull()
        val from = fromText.trim().toIntOrNull()
        val to = toText.trim().toIntOrNull()
        if (floor == null || from == null || to == null) {
            toast("Enter numbers for floor, from and to.")
            return
        }
        perform("Rooms added.", onOk) { repo.addRoomRange(blockId, floor, from, to, prefix) }
    }

    fun addCommonArea(name: String, floorText: String, onOk: () -> Unit) {
        val floor = floorText.trim().toIntOrNull()
        if (floor == null) { toast("Enter the floor number."); return }
        perform("Common area added.", onOk) { repo.addCommonArea(blockId, name, floor) }
    }

    fun deleteRoom(room: Room) {
        perform("Room deleted.") { repo.deleteRoom(blockId, room.id) }
    }
}

@Composable
fun BlockDetailScreen(
    vm: BlockDetailViewModel,
    onBack: () -> Unit,
    canEditBlock: Boolean
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var showEdit by remember { mutableStateOf(false) }
    var showRange by remember { mutableStateOf(false) }
    var showCommon by remember { mutableStateOf(false) }
    var roomToDelete by remember { mutableStateOf<Room?>(null) }

    LaunchedEffect(Unit) { vm.load() }
    MessageEffect(ui.message, host, vm::consumeMessage)

    ScreenScaffold(title = ui.block?.name ?: "Block", onBack = onBack, snackbarHostState = host) { padding ->
        val block = ui.block
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            block == null ->
                MessageBox(ui.error ?: "Block not found.", "Retry", vm::load, Modifier.padding(padding))
            else -> {
                val grouped = remember(ui.rooms) { ui.rooms.groupBy { it.floor }.toSortedMap() }
                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Card(Modifier.fillMaxWidth().padding(16.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(block.name, style = MaterialTheme.typography.headlineSmall)
                                Text("${blockTypeLabel(block.type)} • ${block.floors} floors")
                                if (canEditBlock) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Active (visible to students)", Modifier.weight(1f))
                                        Switch(
                                            checked = block.isActive,
                                            onCheckedChange = { vm.setActive(it) },
                                            enabled = !ui.busy
                                        )
                                    }
                                    OutlinedButton(onClick = { showEdit = true }) { Text("Edit block details") }
                                } else {
                                    Text(
                                        "Only the master can rename or deactivate a block. You can add rooms and common areas.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = { showRange = true }, modifier = Modifier.weight(1f)) {
                                Text("Add rooms")
                            }
                            OutlinedButton(onClick = { showCommon = true }, modifier = Modifier.weight(1f)) {
                                Text("Common area")
                            }
                        }
                    }
                    item {
                        Text(
                            "Rooms and areas (${ui.rooms.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    if (ui.rooms.isEmpty()) {
                        item {
                            Text(
                                "Nothing added yet. Use \"Add rooms\" to generate a range such as 201 to 220.",
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                    grouped.forEach { (floor, rooms) ->
                        item(key = "floor-$floor") {
                            Text(
                                if (floor == 0) "Ground floor" else "Floor $floor",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        items(rooms, key = { it.id }) { room ->
                            ListItem(
                                headlineContent = { Text(room.roomNo) },
                                supportingContent = { if (room.isCommonArea) Text("Common area") },
                                trailingContent = {
                                    IconButton(onClick = { roomToDelete = room }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete room")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (canEditBlock && showEdit && ui.block != null) {
        BlockFormDialog(
            title = "Edit block",
            initial = ui.block,
            saving = ui.busy,
            onDismiss = { showEdit = false },
            onSubmit = { n, t, f -> vm.saveBlock(n, t, f) { showEdit = false } }
        )
    }
    if (showRange) {
        RoomRangeDialog(
            busy = ui.busy,
            onDismiss = { showRange = false },
            onSubmit = { floor, from, to, prefix -> vm.addRange(floor, from, to, prefix) { showRange = false } }
        )
    }
    if (showCommon) {
        CommonAreaDialog(
            busy = ui.busy,
            onDismiss = { showCommon = false },
            onSubmit = { name, floor -> vm.addCommonArea(name, floor) { showCommon = false } }
        )
    }
    roomToDelete?.let { room ->
        ConfirmDialog(
            title = "Delete ${room.roomNo}?",
            text = "Existing tickets keep their text, but this room will no longer be selectable.",
            confirmLabel = "Delete",
            onConfirm = { vm.deleteRoom(room); roomToDelete = null },
            onDismiss = { roomToDelete = null }
        )
    }
}

@Composable
private fun RoomRangeDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (floor: String, from: String, to: String, prefix: String) -> Unit
) {
    var floor by remember { mutableStateOf("") }
    var from by remember { mutableStateOf("") }
    var to by remember { mutableStateOf("") }
    var prefix by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Add rooms") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Example: floor 2, from 201 to 220 creates rooms 201, 202 ... 220. " +
                            "Running it again never creates duplicates.",
                    style = MaterialTheme.typography.bodySmall
                )
                AppTextField(floor, { floor = it.filter(Char::isDigit) }, "Floor (0 = ground)",
                    keyboardType = KeyboardType.Number)
                AppTextField(from, { from = it.filter(Char::isDigit) }, "From room number",
                    keyboardType = KeyboardType.Number)
                AppTextField(to, { to = it.filter(Char::isDigit) }, "To room number",
                    keyboardType = KeyboardType.Number)
                AppTextField(prefix, { prefix = it }, "Prefix (optional, e.g. A-)",
                    imeAction = ImeAction.Done)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(floor, from, to, prefix) }, enabled = !busy) {
                Text(if (busy) "Adding..." else "Add")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } }
    )
}

@Composable
private fun CommonAreaDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (name: String, floor: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var floor by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Add common area") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Corridors, washrooms, reading room, mess hall and so on.",
                    style = MaterialTheme.typography.bodySmall)
                AppTextField(name, { name = it }, "Name (e.g. Corridor, Washroom)")
                AppTextField(floor, { floor = it.filter(Char::isDigit) }, "Floor (0 = ground)",
                    keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(name, floor) }, enabled = !busy) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } }
    )
}