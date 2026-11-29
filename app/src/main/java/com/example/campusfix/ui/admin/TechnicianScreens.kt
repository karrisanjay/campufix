package com.example.campusfix.ui.admin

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Category
import com.example.campusfix.data.model.Role
import com.example.campusfix.data.repo.CreatedAccount
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.data.repo.NewTechnician
import com.example.campusfix.data.repo.UserAdminRepo
import com.example.campusfix.ui.common.AppTextField
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.SkillPicker
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.RegNoMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ===================================================================== list

data class TechniciansUiState(
    val technicians: List<AppUser> = emptyList(),
    val categories: List<Category> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null
)

class TechniciansViewModel(
    private val users: UserAdminRepo,
    private val master: MasterDataRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(TechniciansUiState())
    val ui: StateFlow<TechniciansUiState> = _ui.asStateFlow()

    fun refresh() {
        _ui.update { it.copy(loading = it.technicians.isEmpty(), error = null) }
        viewModelScope.launch {
            val t = users.getUsers(Role.TECHNICIAN)
            val c = master.getAllCategories()
            when (t) {
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = t.message) }
                is AppResult.Success -> _ui.update {
                    it.copy(
                        technicians = t.data,
                        categories = (c as? AppResult.Success)?.data ?: it.categories,
                        loading = false
                    )
                }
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

    fun saveEdit(uid: String, name: String, phone: String, employeeId: String,
                 skills: List<String>, onOk: () -> Unit) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = users.updateTechnician(uid, name, phone, employeeId, skills)) {
                is AppResult.Success -> {
                    _ui.update { it.copy(busy = false, message = "Technician updated.") }
                    onOk()
                    refresh()
                }
                is AppResult.Error -> _ui.update { it.copy(busy = false, message = r.message) }
            }
        }
    }
}

@Composable
fun TechniciansScreen(vm: TechniciansViewModel, onBack: () -> Unit, onAdd: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<AppUser?>(null) }

    LaunchedEffect(Unit) { vm.refresh() }
    MessageEffect(ui.message, host, vm::consumeMessage)

    ScreenScaffold(
        title = "Technicians",
        onBack = onBack,
        snackbarHostState = host,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
                text = { Text("Add technician") }
            )
        }
    ) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null && ui.technicians.isEmpty() ->
                MessageBox(ui.error!!, "Retry", vm::refresh, Modifier.padding(padding))
            ui.technicians.isEmpty() ->
                MessageBox("No technicians yet. Tap \"Add technician\" to create the first login.",
                    modifier = Modifier.padding(padding))
            else -> {
                val names = remember(ui.categories) { ui.categories.associate { it.id to it.name } }
                LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                    items(ui.technicians, key = { it.uid }) { t ->
                        ListItem(
                            headlineContent = { Text(t.name) },
                            supportingContent = {
                                Text(
                                    "Login: ${t.regNo}" +
                                            (if (t.skills.isNotEmpty())
                                                " • " + t.skills.joinToString { names[it] ?: it } else "") +
                                            (if (!t.isActive) " • INACTIVE" else "")
                                )
                            },
                            trailingContent = {
                                Row {
                                    IconButton(onClick = { editing = t }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit")
                                    }
                                    Switch(
                                        checked = t.isActive,
                                        onCheckedChange = { vm.toggleActive(t, it) },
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

    editing?.let { tech ->
        TechnicianEditDialog(
            tech = tech,
            categories = ui.categories,
            busy = ui.busy,
            onDismiss = { editing = null },
            onSave = { name, phone, emp, skills ->
                vm.saveEdit(tech.uid, name, phone, emp, skills) { editing = null }
            }
        )
    }
}

@Composable
private fun TechnicianEditDialog(
    tech: AppUser,
    categories: List<Category>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, employeeId: String, skills: List<String>) -> Unit
) {
    var name by remember { mutableStateOf(tech.name) }
    var phone by remember { mutableStateOf(tech.phone) }
    var emp by remember { mutableStateOf(tech.employeeId) }
    var skills by remember { mutableStateOf(tech.skills.toSet()) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Edit technician") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Login ID: ${tech.regNo} (cannot be changed)", style = MaterialTheme.typography.bodySmall)
                AppTextField(name, { name = it }, "Full name")
                AppTextField(phone, { phone = it }, "Phone", keyboardType = KeyboardType.Phone)
                AppTextField(emp, { emp = it }, "Employee ID (optional)", imeAction = ImeAction.Done)
                Text("Skills", style = MaterialTheme.typography.labelLarge)
                SkillPicker(categories, skills) { id ->
                    skills = if (id in skills) skills - id else skills + id
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, phone, emp, skills.toList()) }, enabled = !busy) {
                Text(if (busy) "Saving..." else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } }
    )
}

// ================================================================== create

data class CreateTechUiState(
    val loginId: String = "",
    val name: String = "",
    val phone: String = "",
    val employeeId: String = "",
    val skills: Set<String> = emptySet(),
    val categories: List<Category> = emptyList(),
    val saving: Boolean = false,
    val error: String? = null,
    val created: CreatedAccount? = null
)

class CreateTechnicianViewModel(
    private val users: UserAdminRepo,
    private val master: MasterDataRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(CreateTechUiState())
    val ui: StateFlow<CreateTechUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val c = (master.getAllCategories() as? AppResult.Success)?.data.orEmpty()
            _ui.update { it.copy(categories = c) }
        }
    }

    fun onLoginId(v: String) = _ui.update { it.copy(loginId = v.trim().lowercase(), error = null) }
    fun onName(v: String) = _ui.update { it.copy(name = v, error = null) }
    fun onPhone(v: String) = _ui.update { it.copy(phone = v, error = null) }
    fun onEmployeeId(v: String) = _ui.update { it.copy(employeeId = v, error = null) }
    fun toggleSkill(id: String) = _ui.update {
        it.copy(skills = if (id in it.skills) it.skills - id else it.skills + id)
    }
    fun dismissCreated() = _ui.update { it.copy(created = null) }

    fun submit() {
        val s = _ui.value
        if (s.saving) return
        val problem: String? = when {
            !RegNoMapper.isValid(s.loginId) ->
                "Login ID must be 4–20 letters or digits (for example tech02 or an employee number)."
            s.name.trim().length < 2 -> "Enter the technician's full name."
            else -> null
        }
        if (problem != null) {
            _ui.update { it.copy(error = problem) }
            return
        }
        _ui.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val r = users.createTechnician(
                NewTechnician(s.loginId, s.name, s.phone, s.employeeId, s.skills.toList())
            )
            when (r) {
                is AppResult.Success -> _ui.update { it.copy(saving = false, created = r.data) }
                is AppResult.Error -> _ui.update { it.copy(saving = false, error = r.message) }
            }
        }
    }
}

@Composable
fun CreateTechnicianScreen(vm: CreateTechnicianViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    ScreenScaffold(title = "New technician", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "A login is created with a temporary password. The technician must choose their own " +
                        "password the first time they log in.",
                style = MaterialTheme.typography.bodyMedium
            )
            AppTextField(ui.loginId, vm::onLoginId, "Login ID (e.g. tech02)", enabled = !ui.saving)
            AppTextField(ui.name, vm::onName, "Full name", enabled = !ui.saving)
            AppTextField(ui.phone, vm::onPhone, "Phone (optional)",
                keyboardType = KeyboardType.Phone, enabled = !ui.saving)
            AppTextField(ui.employeeId, vm::onEmployeeId, "Employee ID (optional)",
                imeAction = ImeAction.Done, enabled = !ui.saving)

            Text("Skills", style = MaterialTheme.typography.labelLarge)
            if (ui.categories.isEmpty()) {
                Text("No categories exist yet. Load the default categories first (Manage → Categories), " +
                        "then add skills by editing the technician.",
                    style = MaterialTheme.typography.bodySmall)
            } else {
                SkillPicker(ui.categories, ui.skills, vm::toggleSkill)
            }

            if (ui.error != null) {
                Text(ui.error!!, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = vm::submit,
                enabled = !ui.saving,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(if (ui.saving) "Creating..." else "Create technician") }
        }
    }

    ui.created?.let { account ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Technician created") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Give these details to the technician. The password is shown only once.")
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Login ID: ${account.loginId}", fontFamily = FontFamily.Monospace)
                            Text("Temporary password: ${account.tempPassword}", fontFamily = FontFamily.Monospace)
                        }
                    }
                    Text("Long-press the text to copy it.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.dismissCreated(); onBack() }) { Text("Done") }
            }
        )
    }
}