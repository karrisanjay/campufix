package com.example.campusfix.ui.admin

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.repo.OfficeFeedback
import com.example.campusfix.data.repo.SurveyRepo
import com.example.campusfix.domain.AdminScope
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.dateTimeText
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OfficeFeedbackUiState(
    val items: List<OfficeFeedback> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null
)

class OfficeFeedbackViewModel(private val repo: SurveyRepo, private val scope: AdminScope) : ViewModel() {
    private val _ui = MutableStateFlow(OfficeFeedbackUiState())
    val ui: StateFlow<OfficeFeedbackUiState> = _ui.asStateFlow()

    init {
        load()
    }

    fun load() {
        _ui.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val r = repo.getOfficeFeedback(scope)) {
                is AppResult.Success -> _ui.update { it.copy(items = r.data, loading = false) }
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
            }
        }
    }
}

@Composable
fun OfficeFeedbackScreen(vm: OfficeFeedbackViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    ScreenScaffold(title = "Student feedback", onBack = onBack) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null -> MessageBox(ui.error!!, "Retry", vm::load, Modifier.padding(padding))
            ui.items.isEmpty() -> MessageBox("No feedback received yet.", modifier = Modifier.padding(padding))
            else -> LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                items(ui.items, key = { it.id }) { f ->
                    ListItem(
                        headlineContent = { Text(f.text) },
                        supportingContent = {
                            Text("${f.createdByName} (${f.regNo})" +
                                    (if (f.blockName.isNotBlank()) " • ${f.blockName}" else "") +
                                    " • ${dateTimeText(f.at)}")
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}