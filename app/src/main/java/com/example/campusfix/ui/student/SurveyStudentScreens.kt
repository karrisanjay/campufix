package com.example.campusfix.ui.student

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.QuestionType
import com.example.campusfix.data.model.Survey
import com.example.campusfix.data.model.SurveyQuestion
import com.example.campusfix.data.repo.SurveyRepo
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.LongTextDialog
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.StarRow
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ============================================================ list tab

data class SurveyItem(val survey: Survey, val done: Boolean)

data class SurveysTabUiState(
    val items: List<SurveyItem> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val sending: Boolean = false,
    val message: String? = null
)

class SurveysTabViewModel(
    private val user: AppUser,
    private val repo: SurveyRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(SurveysTabUiState())
    val ui: StateFlow<SurveysTabUiState> = _ui.asStateFlow()

    fun refresh() {
        _ui.update { it.copy(loading = it.items.isEmpty(), error = null) }
        viewModelScope.launch {
            when (val r = repo.getActiveFor(user)) {
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                is AppResult.Success -> {
                    val items = r.data.map { s ->
                        val done = (repo.hasResponded(s.id, user.uid) as? AppResult.Success)?.data ?: false
                        SurveyItem(s, done)
                    }.sortedBy { it.done }
                    _ui.update { it.copy(items = items, loading = false) }
                }
            }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    fun sendFeedback(text: String, onOk: () -> Unit) {
        if (_ui.value.sending) return
        _ui.update { it.copy(sending = true) }
        viewModelScope.launch {
            when (val r = repo.sendOfficeFeedback(user, text)) {
                is AppResult.Success -> {
                    _ui.update { it.copy(sending = false, message = "Thank you. Your message was sent to the office.") }
                    onOk()
                }
                is AppResult.Error -> _ui.update { it.copy(sending = false, message = r.message) }
            }
        }
    }
}

@Composable
fun SurveysTab(vm: SurveysTabViewModel, onOpenSurvey: (String) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var showSend by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.refresh() }
    MessageEffect(ui.message, host, vm::consumeMessage)

    ScreenScaffold(title = "Feedback & surveys", snackbarHostState = host) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tell the hostel office", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Suggestions, compliments or concerns that are not a repair request.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(onClick = { showSend = true }, modifier = Modifier.fillMaxWidth()) { Text("Write a message") }
                    }
                }
            }
            item { Text("Surveys for you", style = MaterialTheme.typography.titleMedium) }
            when {
                ui.loading -> item { LoadingBox(Modifier.height(100.dp)) }
                ui.error != null -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(ui.error!!, color = MaterialTheme.colorScheme.error)
                        OutlinedButton(onClick = vm::refresh) { Text("Retry") }
                    }
                }
                ui.items.isEmpty() -> item { Text("No surveys right now.", style = MaterialTheme.typography.bodyMedium) }
                else -> items(ui.items, key = { it.survey.id }) { item ->
                    Card(
                        Modifier.fillMaxWidth().clickable(enabled = !item.done) { onOpenSurvey(item.survey.id) }
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.survey.title, style = MaterialTheme.typography.titleSmall)
                            if (item.survey.description.isNotBlank()) {
                                Text(item.survey.description, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                (if (item.done) "Completed" else "Pending • ${item.survey.questions.size} questions") +
                                        (if (item.survey.anonymous) " • anonymous" else ""),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSend) {
        LongTextDialog(
            title = "Message to the hostel office", label = "Your message", confirmLabel = "Send",
            minLength = 10, maxLength = 500, busy = ui.sending, onDismiss = { showSend = false },
            onConfirm = { vm.sendFeedback(it) { showSend = false } }
        )
    }
}

// ============================================================ take survey

data class TakeSurveyUiState(
    val survey: Survey? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val alreadyDone: Boolean = false,
    val answers: Map<String, Any> = emptyMap(),
    val busy: Boolean = false,
    val message: String? = null
)

class TakeSurveyViewModel(
    private val surveyId: String,
    private val user: AppUser,
    private val repo: SurveyRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(TakeSurveyUiState())
    val ui: StateFlow<TakeSurveyUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val done = (repo.hasResponded(surveyId, user.uid) as? AppResult.Success)?.data ?: false
            when (val r = repo.getSurvey(surveyId)) {
                is AppResult.Success -> _ui.update { it.copy(survey = r.data, loading = false, alreadyDone = done) }
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    fun setValue(qid: String, value: Any) = _ui.update { it.copy(answers = it.answers + (qid to value)) }

    fun toggleMulti(qid: String, option: String) = _ui.update {
        val current = (it.answers[qid] as? List<*>)?.map { v -> v.toString() }.orEmpty()
        val next = if (option in current) current - option else current + option
        it.copy(answers = it.answers + (qid to next))
    }

    private fun answered(q: SurveyQuestion, answers: Map<String, Any>): Boolean = when (q.type) {
        QuestionType.RATING -> (answers[q.id] as? Int ?: 0) in 1..5
        QuestionType.SINGLE -> (answers[q.id] as? String).orEmpty().isNotBlank()
        QuestionType.MULTI -> (answers[q.id] as? List<*>).orEmpty().isNotEmpty()
        else -> (answers[q.id] as? String).orEmpty().isNotBlank()
    }

    fun submit(onDone: () -> Unit) {
        val s = _ui.value
        val survey = s.survey ?: return
        if (s.busy) return
        val missing = survey.questions.firstOrNull { it.required && !answered(it, s.answers) }
        if (missing != null) {
            _ui.update { it.copy(message = "Please answer: ${missing.text}") }
            return
        }
        // keep only answered questions
        val cleaned = survey.questions.filter { answered(it, s.answers) }.associate { it.id to (s.answers[it.id] as Any) }
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = repo.submit(survey, user, cleaned)) {
                is AppResult.Success -> {
                    _ui.update { it.copy(busy = false, message = "Thank you for your answers!") }
                    onDone()
                }
                is AppResult.Error -> _ui.update { it.copy(busy = false, message = r.message) }
            }
        }
    }
}

@Composable
fun TakeSurveyScreen(vm: TakeSurveyViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    MessageEffect(ui.message, host, vm::consumeMessage)

    ScreenScaffold(title = ui.survey?.title ?: "Survey", onBack = onBack, snackbarHostState = host) { padding ->
        val survey = ui.survey
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            survey == null -> MessageBox(ui.error ?: "This survey is not available.", modifier = Modifier.padding(padding))
            ui.alreadyDone -> MessageBox("You already completed this survey. Thank you!", modifier = Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().imePadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (survey.description.isNotBlank()) item { Text(survey.description, style = MaterialTheme.typography.bodyMedium) }
                if (survey.anonymous) item {
                    Text("This survey is anonymous: your name is not shown with your answers.",
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                items(survey.questions, key = { it.id }) { q ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(q.text + if (q.required) " *" else "", style = MaterialTheme.typography.titleSmall)
                            when (q.type) {
                                QuestionType.RATING -> StarRow(ui.answers[q.id] as? Int ?: 0) { vm.setValue(q.id, it) }
                                QuestionType.SINGLE -> q.options.forEach { o ->
                                    Row(
                                        Modifier.fillMaxWidth().clickable { vm.setValue(q.id, o) },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected = ui.answers[q.id] == o, onClick = { vm.setValue(q.id, o) })
                                        Text(o)
                                    }
                                }
                                QuestionType.MULTI -> {
                                    val chosen = (ui.answers[q.id] as? List<*>)?.map { it.toString() }.orEmpty()
                                    q.options.forEach { o ->
                                        Row(
                                            Modifier.fillMaxWidth().clickable { vm.toggleMulti(q.id, o) },
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(checked = o in chosen, onCheckedChange = { vm.toggleMulti(q.id, o) })
                                            Text(o)
                                        }
                                    }
                                }
                                else -> OutlinedTextField(
                                    value = ui.answers[q.id] as? String ?: "",
                                    onValueChange = { vm.setValue(q.id, it.take(300)) },
                                    label = { Text("Your answer") }, minLines = 2, maxLines = 5,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
                item {
                    Button(
                        onClick = { vm.submit(onBack) },
                        enabled = !ui.busy,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text(if (ui.busy) "Sending..." else "Submit") }
                }
            }
        }
    }
}