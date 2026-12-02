package com.example.campusfix.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Block
import com.example.campusfix.data.model.Role
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.data.repo.UserAdminRepo
import com.example.campusfix.ui.common.AppTextField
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
import com.example.campusfix.domain.AdminScope

data class StudentsUiState(
    val students: List<AppUser> = emptyList(),
    val hostelBlocks: List<Block> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null
)

class StudentsViewModel(
    private val users: UserAdminRepo,
    private val master: MasterDataRepo,
    private val scope: AdminScope
) : ViewModel() {

    private val _ui = MutableStateFlow(StudentsUiState())
    val ui: StateFlow<StudentsUiState> = _ui.asStateFlow()

    fun refresh() {
        _ui.update { it.copy(loading = it.students.isEmpty(), error = null) }
        viewModelScope.launch {
            val blocks = (master.getBlocks(hostelOnly = true) as? AppResult.Success)?.data.orEmpty()
                .filter { scope.allows(it.id) }
            when (val r = users.getStudents(scope, 500)) {
                is AppResult.Success -> _ui.update { it.copy(students = r.data, hostelBlocks = blocks, loading = false) }
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    fun toggleActive(user: AppUser, active: Boolean) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            val r = users.setActive(user.uid, active)
            _ui.update {
                it.copy(
                    busy = false,
                    message = if (r is AppResult.Error) r.message
                    else if (active) "${user.name} activated." else "${user.name} deactivated."
                )
            }
            refresh()
        }
    }

    /** block = null means day scholar (no room). */
    fun saveRoom(student: AppUser, block: Block?, roomNo: String, onOk: () -> Unit) {
        if (block != null && roomNo.isBlank()) {
            _ui.update { it.copy(message = "Enter the room number.") }
            return
        }
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            val r = users.updateStudentRoom(
                student.uid, block?.id.orEmpty(), block?.name.orEmpty(), if (block == null) "" else roomNo
            )
            _ui.update {
                it.copy(busy = false, message = if (r is AppResult.Error) r.message else "Room updated for ${student.name}.")
            }
            if (r is AppResult.Success) {
                onOk()
                refresh()
            }
        }
    }
}

@Composable
fun StudentsScreen(vm: StudentsViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<AppUser?>(null) }

    LaunchedEffect(Unit) { vm.refresh() }
    MessageEffect(ui.message, host, vm::consumeMessage)

    ScreenScaffold(title = "Students", onBack = onBack, snackbarHostState = host) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null && ui.students.isEmpty() ->
                MessageBox(ui.error!!, "Retry", vm::refresh, Modifier.padding(padding))
            else -> Column(Modifier.padding(padding).fillMaxSize().padding(top = 8.dp)) {
                AppTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = "Search by name or registration number",
                    imeAction = ImeAction.Search,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                val shown = remember(ui.students, query) {
                    val q = query.trim()
                    if (q.isEmpty()) ui.students
                    else ui.students.filter {
                        it.name.contains(q, ignoreCase = true) || it.regNo.contains(q, ignoreCase = true)
                    }
                }
                if (shown.isEmpty()) {
                    MessageBox(if (ui.students.isEmpty()) "No students have registered yet." else "No matches.")
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(shown, key = { it.uid }) { s ->
                            ListItem(
                                headlineContent = { Text(s.name) },
                                supportingContent = {
                                    Text(
                                        s.regNo +
                                                (if (s.blockName.isNotBlank()) " | ${s.blockName}, room ${s.roomNo}"
                                                else " | Day scholar") +
                                                (if (s.warningCount > 0) " | ${s.warningCount} warning(s)" else "") +
                                                (if (!s.isActive) " | INACTIVE" else "")
                                    )
                                },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = { editing = s }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit room")
                                        }
                                        Switch(
                                            checked = s.isActive,
                                            onCheckedChange = { vm.toggleActive(s, it) },
                                            enabled = !ui.busy
                                        )
                                    }
                                }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }

    editing?.let { student ->
        EditRoomDialog(
            student = student, blocks = ui.hostelBlocks, busy = ui.busy,
            onDismiss = { editing = null },
            onSave = { block, room -> vm.saveRoom(student, block, room) { editing = null } }
        )
    }
}

@Composable
private fun EditRoomDialog(
    student: AppUser,
    blocks: List<Block>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Block?, String) -> Unit
) {
    // index 0 = day scholar, 1.. = blocks
    var choice by remember { mutableIntStateOf(blocks.indexOfFirst { it.id == student.blockId } + 1) }
    var room by remember { mutableStateOf(student.roomNo) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Room of ${student.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Students can report problems only for their own room and for common areas. " +
                            "Set the real hostel block and room here.",
                    style = MaterialTheme.typography.bodySmall
                )
                DropdownField(
                    label = "Hostel block",
                    selectedText = if (choice == 0) "Day scholar (no room)" else blocks[choice - 1].name,
                    options = listOf("Day scholar (no room)") + blocks.map { it.name },
                    onSelected = { choice = it }
                )
                if (choice > 0) AppTextField(room, { room = it.take(20) }, "Room number")
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(blocks.getOrNull(choice - 1), room) }, enabled = !busy) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } }
    )
}