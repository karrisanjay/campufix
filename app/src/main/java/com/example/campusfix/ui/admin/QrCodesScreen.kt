package com.example.campusfix.ui.admin

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.Block
import com.example.campusfix.data.model.Room
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.domain.RoomOwnership
import com.example.campusfix.ui.common.DropdownField
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.floorLabel
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.QrBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material3.OutlinedButton
import com.example.campusfix.domain.AdminScope

data class QrAdminUiState(
    val blocks: List<Block> = emptyList(),
    val selectedBlock: Block? = null,
    val rooms: List<Room> = emptyList(),
    val loading: Boolean = true,
    val roomsLoading: Boolean = false,
    val error: String? = null
)

class QrCodesViewModel(private val master: MasterDataRepo, private val scope: AdminScope) : ViewModel() {

    private val _ui = MutableStateFlow(QrAdminUiState())
    val ui: StateFlow<QrAdminUiState> = _ui.asStateFlow()

    init {
        loadBlocks()
    }

    fun loadBlocks() {
        _ui.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val r = master.getAllBlocks()) {
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                is AppResult.Success -> {
                    val active = r.data.filter { it.isActive && scope.allows(it.id) }
                    _ui.update { it.copy(blocks = active, loading = false) }
                    active.firstOrNull()?.let { selectBlock(it) }
                }
            }
        }
    }

    fun selectBlock(block: Block) {
        _ui.update { it.copy(selectedBlock = block, roomsLoading = true, rooms = emptyList()) }
        viewModelScope.launch {
            val rooms = (master.getRooms(block.id) as? AppResult.Success)?.data.orEmpty()
                .sortedWith(compareBy<Room>({ !it.isCommonArea }, { it.floor }, { it.roomNo }))
            _ui.update { s -> if (s.selectedBlock?.id == block.id) s.copy(rooms = rooms, roomsLoading = false) else s }
        }
    }
}

@Composable
fun QrCodesScreen(vm: QrCodesViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var preview by remember { mutableStateOf<Pair<Block, Room>?>(null) }
    val scope = rememberCoroutineScope()
    var sharingAll by remember { mutableStateOf(false) }
    ScreenScaffold(title = "Room QR codes", onBack = onBack) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null -> MessageBox(ui.error!!, "Retry", vm::loadBlocks, Modifier.padding(padding))
            ui.blocks.isEmpty() -> MessageBox("Add blocks and rooms first under Manage → Blocks & areas.", modifier = Modifier.padding(padding))
            else -> Column(Modifier.padding(padding).fillMaxSize()) {
                DropdownField(
                    label = "Block / building",
                    selectedText = ui.selectedBlock?.name.orEmpty(),
                    options = ui.blocks.map { it.name },
                    onSelected = { i -> vm.selectBlock(ui.blocks[i]) },
                    modifier = Modifier.padding(16.dp)
                )
                OutlinedButton(
                    onClick = {
                        val block = ui.selectedBlock ?: return@OutlinedButton
                        val rooms = ui.rooms.take(60)
                        scope.launch {
                            sharingAll = true
                            val uris = withContext(Dispatchers.Default) {
                                rooms.map { r ->
                                    val bmp = QrBitmap.generatePoster(
                                        payload = RoomOwnership.encodeQr(block.id, r.id),
                                        title = "${block.name} - ${r.roomNo}",
                                        subtitle = floorLabel(r.floor),
                                        badge = if (r.isCommonArea) "Common Area" else "Resident Only"
                                    )
                                    QrBitmap.saveForShare(context, bmp, "${block.name}_${r.roomNo}")
                                }
                            }
                            sharingAll = false
                            val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                type = "image/png"
                                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(send, "Share or print QR codes"))
                        }
                    },
                    enabled = !sharingAll && ui.rooms.isNotEmpty(),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) { Text(if (sharingAll) "Preparing..." else "Share all QR codes of this block (max 60)") }
                when {
                    ui.roomsLoading -> LoadingBox()
                    ui.rooms.isEmpty() -> MessageBox("No rooms in this block yet. Add rooms under Blocks & areas.")
                    else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(ui.rooms, key = { it.id }) { room ->
                            ListItem(
                                headlineContent = { Text(room.roomNo) },
                                supportingContent = {
                                    Text(
                                        "${floorLabel(room.floor)} • " +
                                                if (room.isCommonArea) "Common area (any student can scan)"
                                                else "Private room (only its resident can scan)"
                                    )
                                },
                                trailingContent = { Icon(Icons.Filled.QrCode2, contentDescription = "View QR") },
                                modifier = Modifier.clickable { ui.selectedBlock?.let { b -> preview = b to room } }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }

    preview?.let { (block, room) ->
        val badge = if (room.isCommonArea) "Common Area" else "Resident Only"
        val bmp: Bitmap = remember(block.id, room.id) {
            QrBitmap.generatePoster(
                payload = RoomOwnership.encodeQr(block.id, room.id),
                title = "${block.name} • ${room.roomNo}",
                subtitle = floorLabel(room.floor),
                badge = badge
            )
        }
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text("${block.name} — ${room.roomNo}") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "QR code for ${room.roomNo}",
                        modifier = Modifier.size(260.dp)
                    )
                    Text(
                        if (room.isCommonArea) "Any student can scan this common area code to file a complaint."
                        else "Only the student registered to ${block.name}, room ${room.roomNo} can use this code.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val uri = QrBitmap.saveForShare(context, bmp, "${block.name}_${room.roomNo}")
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "LPU FixIt QR: ${block.name} ${room.roomNo}")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share or print QR code"))
                }) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Text("  Share / Print")
                }
            },
            dismissButton = { TextButton(onClick = { preview = null }) { Text("Close") } }
        )
    }
}