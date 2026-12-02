package com.example.campusfix.ui.admin

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.QuestionType
import com.example.campusfix.data.model.Survey
import com.example.campusfix.data.model.SurveyQuestion
import com.example.campusfix.data.model.SurveyResponse
import com.example.campusfix.data.model.SurveyStatus
import com.example.campusfix.data.repo.SurveyRepo
import com.example.campusfix.ui.common.ConfirmDialog
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.dateTimeText
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

// =================================================================== list

data class SurveysUiState(
    val surveys: List<Survey> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null
)

class SurveysViewModel(private val repo: SurveyRepo, private val admin: AppUser) : ViewModel() {
    private val _ui = MutableStateFlow(SurveysUiState())
    val ui: StateFlow<SurveysUiState> = _ui.asStateFlow()

    fun refresh() {
        _ui.update { it.copy(loading = it.surveys.isEmpty(), error = null) }
        viewModelScope.launch {
            when (val r = repo.getAll(admin)) {
                is AppResult.Success -> _ui.update { it.copy(surveys = r.data, loading = false) }
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
            }
        }
    }
}

@Composable
fun SurveysScreen(vm: SurveysViewModel, onBack: () -> Unit, onCreate: () -> Unit, onOpen: (String) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.refresh() }

    ScreenScaffold(
        title = "Surveys", onBack = onBack,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreate,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("New survey") }
            )
        }
    ) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null && ui.surveys.isEmpty() -> MessageBox(ui.error!!, "Retry", vm::refresh, Modifier.padding(padding))
            ui.surveys.isEmpty() -> MessageBox("No surveys yet. Tap \"New survey\".", modifier = Modifier.padding(padding))
            else -> LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                items(ui.surveys, key = { it.id }) { s ->
                    ListItem(
                        headlineContent = { Text(s.title) },
                        supportingContent = {
                            Text(
                                s.status.uppercase() + " • ${s.questions.size} questions • " +
                                        (if (s.audience == "all") "all students" else "${s.blockIds.size} block(s)") +
                                        (if (s.anonymous) " • anonymous" else "")
                            )
                        },
                        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                        modifier = Modifier.clickable { onOpen(s.id) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

// ================================================================ results

data class QuestionStats(
    val question: SurveyQuestion,
    val answered: Int,
    val average: Double?,
    val counts: List<Pair<String, Int>>,
    val texts: List<String>
)

fun aggregate(survey: Survey, responses: List<SurveyResponse>): List<QuestionStats> =
    survey.questions.map { q ->
        val values = responses.mapNotNull { it.answers[q.id] }
        when (q.type) {
            QuestionType.RATING -> {
                val nums = values.mapNotNull { (it as? Number)?.toInt() }
                QuestionStats(
                    q, nums.size, nums.takeIf { it.isNotEmpty() }?.average(),
                    (1..5).map { star -> "$star★" to nums.count { it == star } }, emptyList()
                )
            }
            QuestionType.SINGLE -> {
                val picked = values.map { it.toString() }
                QuestionStats(q, picked.size, null, q.options.map { o -> o to picked.count { it == o } }, emptyList())
            }
            QuestionType.MULTI -> {
                val picked = values.map { v -> (v as? List<*>)?.map { it.toString() }.orEmpty() }
                QuestionStats(
                    q, picked.count { it.isNotEmpty() }, null,
                    q.options.map { o -> o to picked.count { o in it } }, emptyList()
                )
            }
            else -> {
                val texts = values.map { it.toString() }.filter { it.isNotBlank() }
                QuestionStats(q, texts.size, null, emptyList(), texts)
            }
        }
    }

fun csvOf(survey: Survey, responses: List<SurveyResponse>): String {
    fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
    val head = buildList {
        if (!survey.anonymous) { add("Name"); add("Reg no") }
        survey.questions.forEach { add(it.text) }
    }.joinToString(",") { esc(it) }
    val rows = responses.map { r ->
        buildList {
            if (!survey.anonymous) { add(r.name); add(r.regNo) }
            survey.questions.forEach { q ->
                add(
                    when (val v = r.answers[q.id]) {
                        null -> ""
                        is List<*> -> v.joinToString("; ")
                        else -> v.toString()
                    }
                )
            }
        }.joinToString(",") { esc(it) }
    }
    return (listOf(head) + rows).joinToString("\n")
}

data class ResultsUiState(
    val survey: Survey? = null,
    val responses: List<SurveyResponse> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null
)

class SurveyResultsViewModel(
    private val surveyId: String,
    private val admin: AppUser,
    private val repo: SurveyRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(ResultsUiState())
    val ui: StateFlow<ResultsUiState> = _ui.asStateFlow()

    init {
        load()
    }

    fun load() {
        _ui.update { it.copy(loading = it.survey == null, error = null) }
        viewModelScope.launch {
            val s = repo.getSurvey(surveyId)
            val r = repo.getResponses(surveyId)
            if (s is AppResult.Error) {
                _ui.update { it.copy(loading = false, error = s.message) }
            } else {
                _ui.update {
                    it.copy(
                        loading = false,
                        survey = (s as AppResult.Success).data,
                        responses = (r as? AppResult.Success)?.data ?: it.responses
                    )
                }
            }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    private fun <T> perform(okMessage: String, onOk: () -> Unit = {}, call: suspend () -> AppResult<T>) {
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

    fun publish() = perform("Survey published.") { repo.setStatus(surveyId, SurveyStatus.ACTIVE) }
    fun close() = perform("Survey closed.") { repo.setStatus(surveyId, SurveyStatus.CLOSED) }
    fun duplicate(onOk: () -> Unit) {
        val s = _ui.value.survey ?: return
        perform("Copy created as a draft.", onOk) { repo.duplicate(s, admin) }
    }
    fun delete(onOk: () -> Unit) = perform("Survey deleted.", onOk) { repo.delete(surveyId) }
}

@Composable
fun SurveyResultsScreen(vm: SurveyResultsViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    MessageEffect(ui.message, host, vm::consumeMessage)

    ScreenScaffold(title = ui.survey?.title ?: "Survey", onBack = onBack, snackbarHostState = host) { padding ->
        val s = ui.survey
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            s == null -> MessageBox(ui.error ?: "Survey not found.", "Retry", vm::load, Modifier.padding(padding))
            else -> {
                val stats = remember(s, ui.responses) { aggregate(s, ui.responses) }
                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(s.status.uppercase() + " • ${ui.responses.size} response(s)",
                                    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                if (s.description.isNotBlank()) Text(s.description, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    (if (s.audience == "all") "Audience: all students" else "Audience: ${s.blockIds.size} block(s)") +
                                            (if (s.anonymous) " • anonymous" else ""),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (s.endAt != null) Text("Closes: ${dateTimeText(s.endAt)}", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (s.status == SurveyStatus.DRAFT) {
                                        Button(onClick = vm::publish, enabled = !ui.busy, modifier = Modifier.weight(1f)) { Text("Publish") }
                                    }
                                    if (s.status == SurveyStatus.ACTIVE) {
                                        Button(onClick = vm::close, enabled = !ui.busy, modifier = Modifier.weight(1f)) { Text("Close survey") }
                                    }
                                    OutlinedButton(onClick = { vm.duplicate(onBack) }, enabled = !ui.busy, modifier = Modifier.weight(1f)) {
                                        Text("Duplicate")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, s.title)
                                                putExtra(Intent.EXTRA_TEXT, csvOf(s, ui.responses))
                                            }
                                            context.startActivity(Intent.createChooser(send, "Share results (CSV text)"))
                                        },
                                        enabled = ui.responses.isNotEmpty(), modifier = Modifier.weight(1f)
                                    ) { Text("Share CSV") }
                                    if (s.status == SurveyStatus.DRAFT) {
                                        OutlinedButton(onClick = { confirmDelete = true }, enabled = !ui.busy, modifier = Modifier.weight(1f)) {
                                            Text("Delete draft")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(stats, key = { it.question.id }) { st -> QuestionResultCard(st) }
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete this draft?", text = "This cannot be undone.", confirmLabel = "Delete",
            onConfirm = { confirmDelete = false; vm.delete(onBack) }, onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun QuestionResultCard(st: QuestionStats) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(st.question.text, style = MaterialTheme.typography.titleSmall)
            Text("${st.answered} answer(s)", style = MaterialTheme.typography.labelMedium)
            st.average?.let {
                Text(String.format(Locale.US, "Average: %.2f / 5", it), style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary)
            }
            val max = (st.counts.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
            st.counts.forEach { (label, count) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, Modifier.width(96.dp), style = MaterialTheme.typography.labelMedium, maxLines = 2)
                    Box(Modifier.weight(1f).height(10.dp)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(count / max.toFloat()).background(MaterialTheme.colorScheme.primary))
                    }
                    Text("  $count", style = MaterialTheme.typography.labelMedium)
                }
            }
            st.texts.take(30).forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
            if (st.texts.size > 30) Text("…and ${st.texts.size - 30} more (use Share CSV)", style = MaterialTheme.typography.labelSmall)
        }
    }
}