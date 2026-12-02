package com.example.campusfix.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.model.TicketStatus
import com.example.campusfix.data.repo.AdminTicketRepo
import com.example.campusfix.domain.AdminScope
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminFilters(
    val status: String? = null,
    val priority: String? = null,
    val categoryId: String? = null,
    val blockId: String? = null,
    val query: String = ""
)

data class AdminTicketsUiState(
    val tickets: List<Ticket> = emptyList(),
    val submitted: List<Ticket> = emptyList(),
    val limit: Long = 100,
    val loading: Boolean = true,
    val error: String? = null,
    val filters: AdminFilters = AdminFilters(),
    val busy: Boolean = false,
    val message: String? = null
)

fun List<Ticket>.applyFilters(f: AdminFilters): List<Ticket> {
    val q = f.query.trim()
    return filter { t ->
        (f.status == null || t.status == f.status) &&
                (f.priority == null || t.priority == f.priority) &&
                (f.categoryId == null || t.categoryId == f.categoryId) &&
                (f.blockId == null || t.blockId == f.blockId) &&
                (q.isEmpty() || listOf(
                    t.ticketNo, t.createdByName, t.roomNo, t.blockName, t.description,
                    t.categoryName, t.subCategoryName, t.assignedToName
                ).any { it.contains(q, ignoreCase = true) })
    }
}

/** Groups of 2+ open tickets for the same block, floor and category that are not merged yet. */
fun duplicateGroups(tickets: List<Ticket>): List<List<Ticket>> =
    tickets
        .filter { it.status in TicketStatus.OPEN && it.parentTicketId == null }
        .groupBy { Triple(it.blockId, it.floor, it.categoryId) }
        .values
        .filter { it.size >= 2 }
        .map { g -> g.sortedBy { it.createdAt?.toDate()?.time ?: 0L } }

class AdminTicketsViewModel(
    private val admin: AppUser,
    private val repo: AdminTicketRepo,
    private val scope: AdminScope
) : ViewModel() {

    private val _ui = MutableStateFlow(AdminTicketsUiState())
    val ui: StateFlow<AdminTicketsUiState> = _ui.asStateFlow()

    private var latestJob: Job? = null
    private var submittedJob: Job? = null

    init {
        startLatest()
        startSubmitted()
    }

    private fun startLatest() {
        latestJob?.cancel()
        _ui.update { it.copy(loading = it.tickets.isEmpty(), error = null) }
        latestJob = viewModelScope.launch {
            repo.observeLatest(scope, _ui.value.limit).collect { r ->
                when (r) {
                    is AppResult.Success -> _ui.update { it.copy(tickets = r.data, loading = false, error = null) }
                    is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                }
            }
        }
    }

    private fun startSubmitted() {
        submittedJob?.cancel()
        submittedJob = viewModelScope.launch {
            repo.observeByStatus(scope, TicketStatus.SUBMITTED).collect { r ->
                if (r is AppResult.Success) _ui.update { it.copy(submitted = r.data) }
            }
        }
    }

    fun retry() {
        startLatest()
        startSubmitted()
    }

    fun loadMore() {
        _ui.update { it.copy(limit = it.limit + 100) }
        startLatest()
    }

    fun setFilters(f: AdminFilters) = _ui.update { it.copy(filters = f) }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    fun merge(parent: Ticket, group: List<Ticket>) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            val r = repo.merge(parent, group, admin)
            _ui.update {
                it.copy(
                    busy = false,
                    message = if (r is AppResult.Error) r.message else "Merged into ${parent.ticketNo}."
                )
            }
        }
    }
}