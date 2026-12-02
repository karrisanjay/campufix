package com.example.campusfix.ui.student

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Block
import com.example.campusfix.data.model.Category
import com.example.campusfix.data.model.Residency
import com.example.campusfix.data.model.Room
import com.example.campusfix.data.model.SlaSettings
import com.example.campusfix.data.repo.CreatedTicket
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.data.repo.TicketRepo
import com.example.campusfix.ui.common.DropdownField
import com.example.campusfix.ui.common.floorLabel
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Each hazard is stored under the category a technician would expect, so skills and statistics are right. */
data class SosHazard(val label: String, val categoryId: String, val subId: String)

val sosHazards = listOf(
    SosHazard("Fire / Smoke", "security_safety", "fire_safety_equipment"),
    SosHazard("Electrical Sparks / Shock", "electrical", "sparking_short_circuit"),
    SosHazard("Gas Leak", "other", "anything_else"),
    SosHazard("Severe Water Flooding", "plumbing", "water_leakage"),
    SosHazard("Stuck in Lift", "appliances", "lift"),
    SosHazard("Security Threat", "security_safety", "suspicious_activity")
)

data class SosUiState(
    val blocks: List<Block> = emptyList(),
    val areas: List<Room> = emptyList(),
    val areasLoading: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val created: CreatedTicket? = null
)

private data class Place(
    val blockId: String, val blockName: String, val floor: Int,
    val roomId: String, val roomNo: String, val isCommon: Boolean
)

class SosViewModel(
    private val user: AppUser,
    private val master: MasterDataRepo,
    private val tickets: TicketRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(SosUiState())
    val ui: StateFlow<SosUiState> = _ui.asStateFlow()
    private var categories: List<Category> = emptyList()

    fun load() {
        viewModelScope.launch {
            val b = (master.getBlocks() as? AppResult.Success)?.data.orEmpty()
            categories = (master.getCategories() as? AppResult.Success)?.data.orEmpty()
            _ui.update { it.copy(blocks = b) }
        }
    }

    /** Only real, admin-registered common areas can be chosen (the server rules require it). */
    fun loadAreas(block: Block) {
        _ui.update { it.copy(areas = emptyList(), areasLoading = true) }
        viewModelScope.launch {
            val rooms = (master.getRooms(block.id) as? AppResult.Success)?.data.orEmpty()
                .filter { it.isCommonArea }
                .sortedWith(compareBy<Room>({ it.floor }, { it.roomNo }))
            _ui.update { it.copy(areas = rooms, areasLoading = false) }
        }
    }

    fun clear() = _ui.update { it.copy(error = null, created = null, busy = false) }

    fun send(hazard: SosHazard, note: String, useOwnRoom: Boolean, block: Block?, area: Room?) {
        if (_ui.value.busy) return
        val ownRoomOk = useOwnRoom && user.residencyType == Residency.HOSTEL &&
                user.blockId.isNotBlank() && user.roomNo.isNotBlank()
        if (!ownRoomOk && (block == null || area == null)) {
            _ui.update { it.copy(error = "Choose the block and the common area from the list.") }
            return
        }
        _ui.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val since = System.currentTimeMillis() - 24L * 60 * 60 * 1000
            val used = (tickets.countSosSince(user.uid, since) as? AppResult.Success)?.data ?: 0
            if (used >= TicketRepo.MAX_SOS_PER_DAY) {
                _ui.update {
                    it.copy(
                        busy = false,
                        error = "You already sent ${TicketRepo.MAX_SOS_PER_DAY} SOS alerts in 24 hours. Please call the helpline."
                    )
                }
                return@launch
            }
            val cat = categories.firstOrNull { it.id == hazard.categoryId } ?: categories.firstOrNull()
            val sub = cat?.subCategories?.firstOrNull { it.id == hazard.subId } ?: cat?.subCategories?.firstOrNull()
            if (cat == null || sub == null) {
                _ui.update { it.copy(busy = false, error = "The system is not set up yet. Please call the helpline.") }
                return@launch
            }

            val place = if (ownRoomOk) {
                val mine = (master.getRooms(user.blockId) as? AppResult.Success)?.data.orEmpty()
                    .firstOrNull { !it.isCommonArea && it.roomNo.equals(user.roomNo, ignoreCase = true) }
                Place(user.blockId, user.blockName, mine?.floor ?: 0, "", user.roomNo, false)
            } else {
                Place(block!!.id, block.name, area!!.floor, area.id, area.roomNo, true)
            }

            val sla = (master.getSla() as? AppResult.Success)?.data ?: SlaSettings()
            when (val r = tickets.createSosTicket(
                hazard = hazard.label, note = note,
                categoryId = cat.id, categoryName = cat.name,
                subCategoryId = sub.id, subCategoryName = sub.name,
                blockId = place.blockId, blockName = place.blockName, floor = place.floor,
                roomId = place.roomId, roomNo = place.roomNo, isCommonArea = place.isCommon,
                user = user, sla = sla
            )) {
                is AppResult.Success -> _ui.update { it.copy(busy = false, created = r.data) }
                is AppResult.Error -> _ui.update { it.copy(busy = false, error = r.message) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SosDialog(
    user: AppUser,
    vm: SosViewModel,
    onDismiss: () -> Unit,
    onOpenTicket: (String) -> Unit
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hasOwnRoom = user.residencyType == Residency.HOSTEL && user.blockId.isNotBlank() && user.roomNo.isNotBlank()

    var hazard by remember { mutableStateOf(sosHazards.first()) }
    var useOwnRoom by remember { mutableStateOf(hasOwnRoom) }
    var selectedBlock by remember { mutableStateOf<Block?>(null) }
    var selectedArea by remember { mutableStateOf<Room?>(null) }
    var note by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { vm.load() }

    ui.created?.let { created ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Emergency SOS sent", color = MaterialTheme.colorScheme.error) },
            text = {
                Text(
                    "Critical ticket ${created.ticketNo} is now at the top of the hostel office queue.\n\n" +
                            "Closure PIN: ${created.pin.chunked(3).joinToString(" ")}\n\n" +
                            "If anyone is in immediate danger, evacuate and call campus security now."
                )
            },
            confirmButton = {
                Button(onClick = { vm.clear(); onOpenTicket(created.ticketId) }) { Text("View ticket") }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = { if (!ui.busy) { vm.clear(); onDismiss() } },
        title = { Text("Emergency SOS", color = MaterialTheme.colorScheme.error) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Use only for urgent safety hazards. False alarms are recorded and can lead to warnings.",
                    style = MaterialTheme.typography.bodySmall
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sosHazards.forEach { h ->
                        FilterChip(selected = hazard == h, onClick = { hazard = h }, label = { Text(h.label) })
                    }
                }
                if (hasOwnRoom) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = useOwnRoom, onClick = { useOwnRoom = true },
                            label = { Text("My room (${user.roomNo})") }
                        )
                        FilterChip(
                            selected = !useOwnRoom, onClick = { useOwnRoom = false },
                            label = { Text("Common area") }
                        )
                    }
                }
                if (!useOwnRoom) {
                    DropdownField(
                        label = "Block / building",
                        selectedText = selectedBlock?.name.orEmpty(),
                        options = ui.blocks.map { it.name },
                        onSelected = { i ->
                            selectedBlock = ui.blocks[i]
                            selectedArea = null
                            vm.loadAreas(ui.blocks[i])
                        }
                    )
                    if (selectedBlock != null) {
                        if (!ui.areasLoading && ui.areas.isEmpty()) {
                            Text(
                                "No common areas are registered for this block. Please call the helpline.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            DropdownField(
                                label = "Common area",
                                selectedText = selectedArea?.let { "${it.roomNo} (${floorLabel(it.floor)})" }.orEmpty(),
                                options = ui.areas.map { "${it.roomNo} (${floorLabel(it.floor)})" },
                                onSelected = { i -> selectedArea = ui.areas[i] }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = note, onValueChange = { note = it.take(200) },
                    label = { Text("Extra detail (optional)") }, maxLines = 3, modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        // Replace 112 with the real LPU campus security helpline number
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Call emergency helpline (112)") }
                if (ui.error != null) Text(ui.error!!, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(
                onClick = { vm.send(hazard, note, useOwnRoom, selectedBlock, selectedArea) },
                enabled = !ui.busy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) { Text(if (ui.busy) "Sending..." else "Send SOS") }
        },
        dismissButton = {
            TextButton(onClick = { vm.clear(); onDismiss() }, enabled = !ui.busy) { Text("Cancel") }
        }
    )
}