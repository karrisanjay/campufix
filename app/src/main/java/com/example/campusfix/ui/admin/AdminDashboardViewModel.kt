package com.example.campusfix.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.repo.AdminTicketRepo
import com.example.campusfix.util.AppResult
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

class AdminDashboardViewModel(private val repo: AdminTicketRepo) : ViewModel() {

    private val _ui = MutableStateFlow(DashboardUiState())
    val ui: StateFlow<DashboardUiState> = _ui.asStateFlow()
    private var jobs: List<Job> = emptyList()

    init {
        start()
    }

    fun start() {
        jobs.forEach { it.cancel() }
        _ui.update { it.copy(loading = it.last30.isEmpty() && it.active.isEmpty(), error = null) }
        jobs = listOf(
            viewModelScope.launch {
                repo.observeSince(30).collect { r ->
                    when (r) {
                        is AppResult.Success -> _ui.update { it.copy(last30 = r.data, loading = false) }
                        is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                    }
                }
            },
            viewModelScope.launch {
                repo.observeActive().collect { r ->
                    when (r) {
                        is AppResult.Success -> _ui.update { it.copy(active = r.data, loading = false) }
                        is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                    }
                }
            }
        )
    }
}