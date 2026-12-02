package com.example.campusfix.ui.admin

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.repo.AdminTicketRepo
import com.example.campusfix.domain.AdminScope
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.LocalNotifier
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val last30: List<Ticket> = emptyList(),
    val active: List<Ticket> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null
)

class AdminDashboardViewModel(
    private val appContext: Context,
    private val repo: AdminTicketRepo,
    private val scope: AdminScope
) : ViewModel() {

    private val _ui = MutableStateFlow(DashboardUiState())
    val ui: StateFlow<DashboardUiState> = _ui.asStateFlow()
    private var jobs: List<Job> = emptyList()
    private var seenEmergencies: Set<String>? = null

    init {
        start()
    }

    fun start() {
        jobs.forEach { it.cancel() }
        _ui.update { it.copy(loading = it.last30.isEmpty() && it.active.isEmpty(), error = null) }
        jobs = listOf(
            viewModelScope.launch {
                repo.observeSince(scope, 30).collect { r ->
                    when (r) {
                        is AppResult.Success -> _ui.update { it.copy(last30 = r.data, loading = false) }
                        is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                    }
                }
            },
            viewModelScope.launch {
                repo.observeActive(scope).collect { r ->
                    when (r) {
                        is AppResult.Success -> {
                            notifyNewEmergencies(r.data)
                            _ui.update { it.copy(active = r.data, loading = false) }
                        }
                        is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                    }
                }
            }
        )
    }

    /** Local alert for emergencies in THIS admin's blocks that appear while the app is open. */
    private fun notifyNewEmergencies(active: List<Ticket>) {
        val emergencies = active.filter { it.isEmergency }
        val prev = seenEmergencies
        if (prev != null) {
            emergencies.filter { it.id !in prev }.forEach { t ->
                val sos = t.aiCategory.startsWith("SOS:")
                LocalNotifier.show(
                    context = appContext,
                    id = t.id.hashCode(),
                    title = (if (sos) "EMERGENCY SOS: " else "URGENT: ") + t.ticketNo,
                    body = "${t.blockName} - ${t.roomNo}: ${t.description}",
                    emergency = true
                )
            }
        }
        seenEmergencies = emergencies.map { it.id }.toSet()
    }
}