package com.example.campusfix.ui.technician

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Priority
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.model.TicketStatus
import com.example.campusfix.data.repo.TechnicianRepo
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

val TECH_ACTIVE_STATUSES = listOf(
    TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.ON_HOLD,
    TicketStatus.REOPENED, TicketStatus.RESOLVED
)

data class TechnicianUiState(
    val tickets: List<Ticket> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val available: Boolean = true,
    val message: String? = null
)

class TechnicianTasksViewModel(
    private val tech: AppUser,
    private val repo: TechnicianRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(TechnicianUiState(available = tech.isAvailable))
    val ui: StateFlow<TechnicianUiState> = _ui.asStateFlow()
    private var job: Job? = null

    init {
        start()
    }

    fun start() {
        job?.cancel()
        _ui.update { it.copy(loading = it.tickets.isEmpty(), error = null) }
        job = viewModelScope.launch {
            repo.observeAssigned(tech.uid).collect { r ->
                when (r) {
                    is AppResult.Success -> _ui.update { it.copy(tickets = r.data, loading = false, error = null) }
                    is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                }
            }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    fun setAvailable(value: Boolean) {
        _ui.update { it.copy(available = value) }
        viewModelScope.launch {
            val r = repo.setAvailable(tech.uid, value)
            if (r is AppResult.Error) {
                _ui.update { it.copy(available = !value, message = r.message) }
            }
        }
    }
}

data class TechStats(
    val active: Int,
    val closed: Int,
    val closedThisWeek: Int,
    val avgResolutionHours: Double?,
    val onTimePercent: Int?,
    val avgRating: Double?,
    val ratingCount: Int,
    val distribution: List<Int>      // index 0 = 1 star ... index 4 = 5 stars
)

fun computeStats(tickets: List<Ticket>): TechStats {
    val closed = tickets.filter { it.status == TicketStatus.CLOSED }
    val weekAgo = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
    val hours = closed.mapNotNull { t ->
        val end = t.closedAt?.toDate()?.time ?: return@mapNotNull null
        val start = (t.assignedAt ?: t.createdAt)?.toDate()?.time ?: return@mapNotNull null
        (end - start) / 3_600_000.0
    }
    val withDeadline = closed.filter { it.closedAt != null && it.slaDueAt != null }
    val onTime = withDeadline.count { it.closedAt!!.toDate().time <= it.slaDueAt!!.toDate().time }
    val ratings = closed.mapNotNull { it.rating }
    return TechStats(
        active = tickets.count { it.status in TECH_ACTIVE_STATUSES },
        closed = closed.size,
        closedThisWeek = closed.count { (it.closedAt?.toDate()?.time ?: 0L) >= weekAgo },
        avgResolutionHours = hours.takeIf { it.isNotEmpty() }?.average(),
        onTimePercent = withDeadline.takeIf { it.isNotEmpty() }?.let { onTime * 100 / it.size },
        avgRating = ratings.takeIf { it.isNotEmpty() }?.average(),
        ratingCount = ratings.size,
        distribution = (1..5).map { star -> ratings.count { it == star } }
    )
}

/** Most urgent first, then earliest deadline. */
fun sortTasks(tickets: List<Ticket>): List<Ticket> = tickets.sortedWith(
    compareBy<Ticket>(
        { Priority.ALL.indexOf(it.priority) },
        { it.slaDueAt?.toDate()?.time ?: Long.MAX_VALUE }
    )
)