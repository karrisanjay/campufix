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
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.AuditLog
import com.example.campusfix.data.repo.AuditRepo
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

data class AuditUiState(
    val logs: List<AuditLog> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null
)

class AuditLogViewModel(private val repo: AuditRepo,private val admin: AppUser) : ViewModel() {
    private val _ui = MutableStateFlow(AuditUiState())
    val ui: StateFlow<AuditUiState> = _ui.asStateFlow()

    init {
        load()
    }

    fun load() {
        _ui.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val r = repo.latest(admin, 100)) {
                is AppResult.Success -> _ui.update { it.copy(logs = r.data, loading = false) }
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
            }
        }
    }
}

@Composable
fun AuditLogScreen(vm: AuditLogViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    ScreenScaffold(title = "Audit log", onBack = onBack) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null -> MessageBox(ui.error!!, "Retry", vm::load, Modifier.padding(padding))
            ui.logs.isEmpty() -> MessageBox("No admin actions recorded yet.", modifier = Modifier.padding(padding))
            else -> LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                items(ui.logs, key = { it.id }) { log ->
                    ListItem(
                        headlineContent = { Text(log.action) },
                        supportingContent = {
                            Text(
                                log.targetPath +
                                        (if (log.before.isNotBlank() || log.after.isNotBlank())
                                            "\n${log.before} → ${log.after}" else "") +
                                        "\nby ${log.byUid.take(6)}… • ${dateTimeText(log.at)}"
                            )
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}