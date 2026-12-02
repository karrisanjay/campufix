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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Block
import com.example.campusfix.data.model.QuestionType
import com.example.campusfix.data.model.SurveyQuestion
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.data.repo.SurveyInput
import com.example.campusfix.data.repo.SurveyRepo
import com.example.campusfix.domain.AdminScope
import com.example.campusfix.ui.common.AppTextField
import com.example.campusfix.ui.common.DropdownField
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val typeOptions = listOf(
    QuestionType.RATING to "Rating (1 to 5 stars)",
    QuestionType.SINGLE to "Single choice",
    QuestionType.MULTI to "Multiple choice",
    QuestionType.TEXT to "Short text"
)
private fun typeLabel(t: String) = typeOptions.firstOrNull { it.first == t }?.second ?: t

data class CreateSurveyUiState(
    val title: String = "",
    val description: String = "",
    val allStudents: Boolean = true,
    val blocks: List<Block> = emptyList(),
    val selectedBlocks: Set<String> = emptySet(),
    val anonymous: Boolean = false,
    val endDays: String = "",
    val questions: List<SurveyQuestion> = emptyList(),
    val saving: Boolean = false,
    val error: String? = null,
    val done: Boolean = false
)

class CreateSurveyViewModel(
    private val admin: AppUser,
    private val repo: SurveyRepo,
    private val master: MasterDataRepo,
    private val scope: AdminScope
) : ViewModel() {

    private val _ui = MutableStateFlow(CreateSurveyUiState())
    val ui: StateFlow<CreateSurveyUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val b = (master.getAllBlocks() as? AppResult.Success)?.data.orEmpty()
                .filter { it.isActive && scope.allows(it.id) }
            _ui.update { it.copy(blocks = b, allStudents = scope.isMaster) }
        }
    }

    fun onTitle(v: String) = _ui.update { it.copy(title = v.take(80), error = null) }
    fun onDescription(v: String) = _ui.update { it.copy(description = v.take(300)) }
    fun onAudienceAll(v: Boolean) = _ui.update { it.copy(allStudents = v, error = null) }
    fun toggleBlock(id: String) = _ui.update {
        it.copy(selectedBlocks = if (id in it.selectedBlocks) it.selectedBlocks - id else it.selectedBlocks + id)
    }
    fun onAnonymous(v: Boolean) = _ui.update { it.copy(anonymous = v) }
    fun onEndDays(v: String) = _ui.update { it.copy(endDays = v.filter(Char::isDigit).take(3)) }

    fun addQuestion(q: SurveyQuestion) = _ui.update { it.copy(questions = it.questions + q, error = null) }
    fun replaceQuestion(index: Int, q: SurveyQuestion) = _ui.update {
        it.copy(questions = it.questions.mapIndexed { i, old -> if (i == index) q else old })
    }
    fun removeQuestion(index: Int) = _ui.update { it.copy(questions = it.questions.filterIndexed { i, _ -> i != index }) }

    fun save(publish: Boolean) {
        val s = _ui.value
        if (s.saving) return
        _ui.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val input = SurveyInput(
                title = s.title, description = s.description,
                audience = if (s.allStudents && scope.isMaster) "all" else "block",
                blockIds = if (s.allStudents && scope.isMaster) emptyList() else s.selectedBlocks.toList(),
                anonymous = s.anonymous,
                questions = s.questions.mapIndexed { i, q -> q.copy(id = "q${i + 1}") },
                endAfterDays = s.endDays.toIntOrNull()?.takeIf { it > 0 }
            )
            when (val r = repo.create(input, publish, admin)) {
                is AppResult.Success -> _ui.update { it.copy(saving = false, done = true) }
                is AppResult.Error -> _ui.update { it.copy(saving = false, error = r.message) }
            }
        }
    }
}

@Composable
fun CreateSurveyScreen(
    vm: CreateSurveyViewModel,
    onBack: () -> Unit,
    canTargetAll: Boolean
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Int?>(null) }     // -1 = adding
    if (ui.done) {
        onBack()
        return
    }

    ScreenScaffold(title = "New survey", onBack = onBack) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
                .imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppTextField(ui.title, vm::onTitle, "Survey title", enabled = !ui.saving)
            OutlinedTextField(
                value = ui.description, onValueChange = vm::onDescription,
                label = { Text("Description (optional)") }, minLines = 2, maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Who should answer?", style = MaterialTheme.typography.titleSmall)
            if (canTargetAll) {
                Row(Modifier.fillMaxWidth().clickable { vm.onAudienceAll(true) }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = ui.allStudents, onClick = { vm.onAudienceAll(true) })
                    Text("All students")
                }
                Row(Modifier.fillMaxWidth().clickable { vm.onAudienceAll(false) }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !ui.allStudents, onClick = { vm.onAudienceAll(false) })
                    Text("Specific blocks")
                }
            } else {
                Text("Only the students of the blocks you manage.", style = MaterialTheme.typography.bodySmall)
            }
            if (!ui.allStudents || !canTargetAll) {
                ui.blocks.forEach { b ->
                    Row(Modifier.fillMaxWidth().clickable { vm.toggleBlock(b.id) }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = b.id in ui.selectedBlocks, onCheckedChange = { vm.toggleBlock(b.id) })
                        Text(b.name)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Anonymous", style = MaterialTheme.typography.titleSmall)
                    Text("Names are hidden in the app and in the CSV.", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = ui.anonymous, onCheckedChange = vm::onAnonymous)
            }
            AppTextField(
                ui.endDays, vm::onEndDays, "Close automatically after N days (optional)",
                keyboardType = KeyboardType.Number, enabled = !ui.saving,
                supportingText = "Used when you publish immediately."
            )

            Text("Questions (${ui.questions.size})", style = MaterialTheme.typography.titleSmall)
            ui.questions.forEachIndexed { i, q ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${i + 1}. ${q.text}", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                typeLabel(q.type) + (if (q.options.isNotEmpty()) " • ${q.options.size} options" else "") +
                                        (if (q.required) " • required" else ""),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        IconButton(onClick = { editing = i }) { Icon(Icons.Filled.Edit, contentDescription = "Edit") }
                        IconButton(onClick = { vm.removeQuestion(i) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete") }
                    }
                }
            }
            OutlinedButton(onClick = { editing = -1 }, modifier = Modifier.fillMaxWidth()) { Text("Add question") }

            if (ui.error != null) Text(ui.error!!, color = MaterialTheme.colorScheme.error)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { vm.save(false) }, enabled = !ui.saving, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text("Save draft")
                }
                Button(onClick = { vm.save(true) }, enabled = !ui.saving, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text(if (ui.saving) "Saving..." else "Publish now")
                }
            }
        }
    }

    editing?.let { index ->
        QuestionDialog(
            initial = ui.questions.getOrNull(index),
            onDismiss = { editing = null },
            onSave = { q ->
                if (index == -1) vm.addQuestion(q) else vm.replaceQuestion(index, q)
                editing = null
            }
        )
    }
}

@Composable
private fun QuestionDialog(initial: SurveyQuestion?, onDismiss: () -> Unit, onSave: (SurveyQuestion) -> Unit) {
    var type by remember { mutableStateOf(initial?.type ?: QuestionType.RATING) }
    var text by remember { mutableStateOf(initial?.text.orEmpty()) }
    var options by remember { mutableStateOf(initial?.options?.joinToString("\n").orEmpty()) }
    var required by remember { mutableStateOf(initial?.required ?: true) }
    var error by remember { mutableStateOf<String?>(null) }
    val needsOptions = type == QuestionType.SINGLE || type == QuestionType.MULTI

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add question" else "Edit question") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownField("Type", typeLabel(type), typeOptions.map { it.second }, { i -> type = typeOptions[i].first })
                AppTextField(text, { text = it.take(150) }, "Question")
                if (needsOptions) {
                    OutlinedTextField(
                        value = options, onValueChange = { options = it },
                        label = { Text("Options (one per line)") }, minLines = 3, maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Required", Modifier.weight(1f))
                    Switch(checked = required, onCheckedChange = { required = it })
                }
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val opts = options.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                when {
                    text.trim().length < 3 -> error = "Write the question."
                    needsOptions && opts.size < 2 -> error = "Give at least 2 options."
                    else -> onSave(
                        SurveyQuestion(
                            id = initial?.id.orEmpty(), type = type, text = text.trim(),
                            options = if (needsOptions) opts else emptyList(), required = required
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}