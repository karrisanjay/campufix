package com.example.campusfix.ui.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Block
import com.example.campusfix.data.model.Role
import com.example.campusfix.data.repo.CreatedAccount
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.data.repo.NewAdmin
import com.example.campusfix.data.repo.UserAdminRepo
import com.example.campusfix.ui.common.AppTextField
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.RegNoMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Checkbox list of blocks (used when creating or editing an admin). */
@Composable
fun BlockPicker(blocks: List<Block>, selected: Set<String>, onToggle: (String) -> Unit) {
    Column {
        if (blocks.isEmpty()) Text("No blocks exist yet. Add blocks first.", style = MaterialTheme.typography.bodySmall)
        blocks.forEach { b ->
            Row(
                Modifier.fillMaxWidth().clickable { onToggle(b.id) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = b.id in selected, onCheckedChange = { onToggle(b.id) })
                Text("${b.name} (${blockTypeLabel(b.type)})")
            }
        }
    }
}

// ===================================================================== list

data class AdminsUiState(
    val admins: List<AppUser> = emptyList(),
    val blocks: List<Block> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null
)

class AdminsViewModel(
    private val users: UserAdminRepo,
    private val master: MasterDataRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(AdminsUiState())
    val ui: StateFlow<AdminsUiState> = _ui.asStateFlow()

    fun refresh() {
        _ui.update { it.copy(loading = it.admins.isEmpty(), error = null) }
        viewModelScope.launch {
            val blocks = (master.getAllBlocks() as? AppResult.Success)?.data.orEmpty().filter { it.isActive }
            when (val r = users.getUsers(Role.ADMIN)) {
                is AppResult.Success -> _ui.update { it.copy(admins = r.data, blocks = blocks, loading = false) }
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    fun toggleActive(admin: AppUser, active: Boolean) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            val r = users.setActive(admin.uid, active)
            _ui.update {
                it.copy(
                    busy = false,
                    message = if (r is AppResult.Error) r.message
                    else if (active) "${admin.name} activated." else "${admin.name} deactivated."
                )
            }
            refresh()
        }
    }

    fun saveEdit(uid: String, name: String, phone: String, designation: String, blockIds: List<String>, onOk: () -> Unit) {
        if (_ui.value.busy) return
        if (blockIds.isEmpty()) {
            _ui.update { it.copy(message = "Assign at least one block.") }
            return
        }
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = users.updateAdmin(uid, name, phone, designation, blockIds)) {
                is AppResult.Success -> {
                    _ui.update { it.copy(busy = false, message = "Admin updated.") }
                    onOk()
                    refresh()
                }
                is AppResult.Error -> _ui.update { it.copy(busy = false, message = r.message) }
            }
        }
    }
}

@Composable
fun AdminsScreen(vm: AdminsViewModel, onBack: () -> Unit, onAdd: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<AppUser?>(null) }

    LaunchedEffect(Unit) { vm.refresh() }
    MessageEffect(ui.message, host, vm::consumeMessage)

    ScreenScaffold(
        title = "Admins & blocks", onBack = onBack, snackbarHostState = host,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
                text = { Text("Add admin") }
            )
        }
    ) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null && ui.admins.isEmpty() -> MessageBox(ui.error!!, "Retry", vm::refresh, Modifier.padding(padding))
            ui.admins.isEmpty() -> MessageBox("No admins yet. Tap \"Add admin\".", modifier = Modifier.padding(padding))
            else -> {
                val names = remember(ui.blocks) { ui.blocks.associate { it.id to it.name } }
                LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                    item {
                        val covered = ui.admins.filter { it.isActive }.flatMap { it.blockIds }.toSet()
                        val missing = ui.blocks.filter { it.id !in covered }
                        if (missing.isNotEmpty()) {
                            Text(
                                "Blocks without an active admin: " + missing.joinToString { it.name },
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    items(ui.admins, key = { it.uid }) { a ->
                        ListItem(
                            headlineContent = { Text(a.name) },
                            supportingContent = {
                                Text(
                                    "Login: ${a.regNo} | Blocks: " +
                                            (if (a.blockIds.isEmpty()) "NONE (sees nothing)"
                                            else a.blockIds.joinToString { names[it] ?: it }) +
                                            (if (!a.isActive) " | INACTIVE" else "")
                                )
                            },
                            trailingContent = {
                                Row {
                                    IconButton(onClick = { editing = a }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit admin")
                                    }
                                    Switch(
                                        checked = a.isActive,
                                        onCheckedChange = { vm.toggleActive(a, it) },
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

    editing?.let { admin ->
        var name by remember(admin.uid) { mutableStateOf(admin.name) }
        var phone by remember(admin.uid) { mutableStateOf(admin.phone) }
        var designation by remember(admin.uid) { mutableStateOf(admin.designation) }
        var chosen by remember(admin.uid) { mutableStateOf(admin.blockIds.toSet()) }
        AlertDialog(
            onDismissRequest = { if (!ui.busy) editing = null },
            title = { Text("Edit admin") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Login ID: ${admin.regNo} (cannot be changed)", style = MaterialTheme.typography.bodySmall)
                    AppTextField(name, { name = it }, "Full name")
                    AppTextField(phone, { phone = it }, "Phone", keyboardType = KeyboardType.Phone)
                    AppTextField(designation, { designation = it }, "Designation (e.g. Warden)", imeAction = ImeAction.Done)
                    Text("Blocks this admin manages", style = MaterialTheme.typography.labelLarge)
                    BlockPicker(ui.blocks, chosen) { id -> chosen = if (id in chosen) chosen - id else chosen + id }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { vm.saveEdit(admin.uid, name, phone, designation, chosen.toList()) { editing = null } },
                    enabled = !ui.busy
                ) { Text(if (ui.busy) "Saving..." else "Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }, enabled = !ui.busy) { Text("Cancel") } }
        )
    }
}

// ==================================================================== create

data class CreateAdminUiState(
    val loginId: String = "",
    val name: String = "",
    val phone: String = "",
    val designation: String = "Warden",
    val blocks: List<Block> = emptyList(),
    val selected: Set<String> = emptySet(),
    val saving: Boolean = false,
    val error: String? = null,
    val created: CreatedAccount? = null
)

class CreateAdminViewModel(
    private val users: UserAdminRepo,
    private val master: MasterDataRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(CreateAdminUiState())
    val ui: StateFlow<CreateAdminUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val b = (master.getAllBlocks() as? AppResult.Success)?.data.orEmpty().filter { it.isActive }
            _ui.update { it.copy(blocks = b) }
        }
    }

    fun onLoginId(v: String) = _ui.update { it.copy(loginId = v.trim().lowercase(), error = null) }
    fun onName(v: String) = _ui.update { it.copy(name = v, error = null) }
    fun onPhone(v: String) = _ui.update { it.copy(phone = v, error = null) }
    fun onDesignation(v: String) = _ui.update { it.copy(designation = v, error = null) }
    fun toggleBlock(id: String) = _ui.update {
        it.copy(selected = if (id in it.selected) it.selected - id else it.selected + id, error = null)
    }
    fun dismissCreated() = _ui.update { it.copy(created = null) }

    fun submit() {
        val s = _ui.value
        if (s.saving) return
        val problem: String? = when {
            !RegNoMapper.isValid(s.loginId) -> "Login ID must be 4-20 letters or digits (for example warden01)."
            s.name.trim().length < 2 -> "Enter the admin's full name."
            s.selected.isEmpty() -> "Assign at least one block."
            else -> null
        }
        if (problem != null) {
            _ui.update { it.copy(error = problem) }
            return
        }
        _ui.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            when (val r = users.createAdmin(NewAdmin(s.loginId, s.name, s.phone, s.designation, s.selected.toList()))) {
                is AppResult.Success -> _ui.update { it.copy(saving = false, created = r.data) }
                is AppResult.Error -> _ui.update { it.copy(saving = false, error = r.message) }
            }
        }
    }
}

@Composable
fun CreateAdminScreen(vm: CreateAdminViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    ScreenScaffold(title = "New admin", onBack = onBack) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
                .imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "The admin gets a temporary password and must choose their own at the first login. " +
                        "They will see tickets, students, surveys and statistics of the blocks you tick below, and nothing else.",
                style = MaterialTheme.typography.bodyMedium
            )
            AppTextField(ui.loginId, vm::onLoginId, "Login ID (e.g. warden01)", enabled = !ui.saving)
            AppTextField(ui.name, vm::onName, "Full name", enabled = !ui.saving)
            AppTextField(ui.phone, vm::onPhone, "Phone (optional)", keyboardType = KeyboardType.Phone, enabled = !ui.saving)
            AppTextField(ui.designation, vm::onDesignation, "Designation", imeAction = ImeAction.Done, enabled = !ui.saving)
            Text("Blocks this admin manages", style = MaterialTheme.typography.titleSmall)
            BlockPicker(ui.blocks, ui.selected, vm::toggleBlock)
            if (ui.error != null) Text(ui.error!!, color = MaterialTheme.colorScheme.error)
            Button(onClick = vm::submit, enabled = !ui.saving, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(if (ui.saving) "Creating..." else "Create admin")
            }
        }
    }

    ui.created?.let { account ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Admin created") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Give these details to the admin. The password is shown only once.")
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Login ID: ${account.loginId}", fontFamily = FontFamily.Monospace)
                            Text("Temporary password: ${account.tempPassword}", fontFamily = FontFamily.Monospace)
                        }
                    }
                    Text("Long-press the text to copy it.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { vm.dismissCreated(); onBack() }) { Text("Done") } }
        )
    }
}