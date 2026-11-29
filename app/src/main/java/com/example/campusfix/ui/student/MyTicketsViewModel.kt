package com.example.campusfix.ui.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.repo.TicketRepo
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TicketFilter(val label: String) {
    ALL("All"), ACTIVE("Active"), DONE("Completed")
}

data class MyTicketsUiState(
    val tickets: List<Ticket> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val filter: TicketFilter = TicketFilter.ALL
)

/** Live list of the student's own tickets. Shared by the Home and My tickets tabs. */
class MyTicketsViewModel(
    private val uid: String,
    private val repo: TicketRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(MyTicketsUiState())
    val ui: StateFlow<MyTicketsUiState> = _ui.asStateFlow()

    private var job: Job? = null

    init {
        start()
    }

    fun start() {
        job?.cancel()
        _ui.update { it.copy(loading = it.tickets.isEmpty(), error = null) }
        job = viewModelScope.launch {
            repo.observeMyTickets(uid).collect { r ->
                when (r) {
                    is AppResult.Success -> _ui.update { it.copy(tickets = r.data, loading = false, error = null) }
                    is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                }
            }
        }
    }

    fun setFilter(filter: TicketFilter) = _ui.update { it.copy(filter = filter) }
}