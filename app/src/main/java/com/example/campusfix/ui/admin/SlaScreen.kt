package com.example.campusfix.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.SlaSettings
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.ui.common.AppTextField
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SlaUiState(
    val critical: String = "",
    val high: String = "",
    val medium: String = "",
    val low: String = "",
    val loading: Boolean = true,
    val saving: Boolean = false,
    val message: String? = null
)

class SlaViewModel(private val repo: MasterDataRepo) : ViewModel() {

    private val _ui = MutableStateFlow(SlaUiState())
    val ui: StateFlow<SlaUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val sla = (repo.getSla() as? AppResult.Success)?.data ?: SlaSettings()
            _ui.update {
                it.copy(
                    critical = sla.critical.toString(), high = sla.high.toString(),
                    medium = sla.medium.toString(), low = sla.low.toString(), loading = false
                )
            }
        }
    }

    fun onCritical(v: String) = _ui.update { it.copy(critical = v.filter(Char::isDigit)) }
    fun onHigh(v: String) = _ui.update { it.copy(high = v.filter(Char::isDigit)) }
    fun onMedium(v: String) = _ui.update { it.copy(medium = v.filter(Char::isDigit)) }
    fun onLow(v: String) = _ui.update { it.copy(low = v.filter(Char::isDigit)) }
    fun consumeMessage() = _ui.update { it.copy(message = null) }

    fun save() {
        val s = _ui.value
        if (s.saving) return
        val c = s.critical.toIntOrNull()
        val h = s.high.toIntOrNull()
        val m = s.medium.toIntOrNull()
        val l = s.low.toIntOrNull()
        if (c == null || h == null || m == null || l == null) {
            _ui.update { it.copy(message = "Fill in all four values.") }
            return
        }
        if (listOf(c, h, m, l).any { it !in 1..720 }) {
            _ui.update { it.copy(message = "Each value must be between 1 and 720 hours.") }
            return
        }
        if (!(c <= h && h <= m && m <= l)) {
            _ui.update { it.copy(message = "Urgent tickets need shorter deadlines: Critical <= High <= Medium <= Low.") }
            return
        }
        _ui.update { it.copy(saving = true) }
        viewModelScope.launch {
            val text = when (val r = repo.saveSla(SlaSettings(c, h, m, l))) {
                is AppResult.Success -> "SLA settings saved."
                is AppResult.Error -> "Failed: ${r.message}"
            }
            _ui.update { it.copy(saving = false, message = text) }
        }
    }
}

@Composable
fun SlaScreen(vm: SlaViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    MessageEffect(ui.message, host, vm::consumeMessage)

    ScreenScaffold(title = "SLA settings", onBack = onBack, snackbarHostState = host) { padding ->
        if (ui.loading) {
            LoadingBox(Modifier.padding(padding))
        } else {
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
                    "How many hours a ticket may stay unresolved before it counts as overdue, " +
                            "by priority. The deadline is calculated when the ticket is created.",
                    style = MaterialTheme.typography.bodyMedium
                )
                AppTextField(ui.critical, vm::onCritical, "Critical (hours)", keyboardType = KeyboardType.Number)
                AppTextField(ui.high, vm::onHigh, "High (hours)", keyboardType = KeyboardType.Number)
                AppTextField(ui.medium, vm::onMedium, "Medium (hours)", keyboardType = KeyboardType.Number)
                AppTextField(ui.low, vm::onLow, "Low (hours)", keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done, onDone = vm::save)
                Text("168 hours = 7 days, 72 hours = 3 days.", style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = vm::save,
                    enabled = !ui.saving,
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text(if (ui.saving) "Saving..." else "Save") }
            }
        }
    }
}