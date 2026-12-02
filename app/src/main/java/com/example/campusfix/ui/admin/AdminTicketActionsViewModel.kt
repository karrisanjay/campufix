package com.example.campusfix.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Role
import com.example.campusfix.data.model.SlaSettings
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.repo.AdminTicketRepo
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.data.repo.UserAdminRepo
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.example.campusfix.domain.AdminScope

data class AdminActionsUiState(
    val technicians: List<AppUser> = emptyList(),
    val workload: Map<String, Int> = emptyMap(),
    val sla: SlaSettings = SlaSettings(),
    val busy: Boolean = false,
    val message: String? = null
)

class AdminTicketActionsViewModel(
    private val admin: AppUser,
    private val repo: AdminTicketRepo,
    private val users: UserAdminRepo,
    private val master: MasterDataRepo,
    private val scope: AdminScope
) : ViewModel() {

    private val _ui = MutableStateFlow(AdminActionsUiState())
    val ui: StateFlow<AdminActionsUiState> = _ui.asStateFlow()


    init {
        loadSupport()
    }

    fun loadSupport() {
        viewModelScope.launch {
            val techs = (users.getUsers(Role.TECHNICIAN) as? AppResult.Success)?.data.orEmpty().filter { it.isActive }
            val load = (repo.workload(scope) as? AppResult.Success)?.data.orEmpty()
            val sla = (master.getSla() as? AppResult.Success)?.data ?: SlaSettings()
            _ui.update { it.copy(technicians = techs, workload = load, sla = sla) }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    private fun perform(okMessage: String, onOk: () -> Unit = {}, call: suspend () -> AppResult<Unit>) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = call()) {
                is AppResult.Success -> {
                    _ui.update { it.copy(busy = false, message = okMessage) }
                    onOk()
                    loadSupport()
                }
                is AppResult.Error -> _ui.update { it.copy(busy = false, message = r.message) }
            }
        }
    }

    fun confirmTriage(t: Ticket) = perform("Marked as triaged.") { repo.confirmTriage(t, admin) }

    fun assign(t: Ticket, tech: AppUser, onOk: () -> Unit) =
        perform("Assigned to ${tech.name}.", onOk) { repo.assign(t, tech, admin) }

    fun setPriority(t: Ticket, priority: String, onOk: () -> Unit) =
        perform("Priority set to $priority.", onOk) { repo.setPriority(t, priority, _ui.value.sla, admin) }

    fun hold(t: Ticket, reason: String, onOk: () -> Unit) =
        perform("Ticket put on hold.", onOk) { repo.setOnHold(t, reason, admin) }

    fun reject(t: Ticket, reason: String, onOk: () -> Unit) =
        perform("Ticket rejected.", onOk) { repo.reject(t, reason, admin) }

    fun forceClose(t: Ticket, reason: String, onOk: () -> Unit) =
        perform("Ticket closed by override.", onOk) { repo.forceClose(t, reason, admin) }

    fun warnReporter(t: Ticket, reason: String, onOk: () -> Unit) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            val count = (users.getUser(t.createdBy) as? AppResult.Success)?.data?.warningCount ?: 0
            when (val r = users.warnStudent(t.createdBy, reason, count)) {
                is AppResult.Success -> {
                    _ui.update {
                        it.copy(
                            busy = false,
                            message = if (r.data) "Warning #3 issued — account automatically deactivated."
                            else "Warning issued to ${t.createdByName}."
                        )
                    }
                    onOk()
                }
                is AppResult.Error -> _ui.update {
                    it.copy(
                        busy = false,
                        message = if (r.message.contains("PERMISSION", ignoreCase = true) ||
                            r.message.contains("permission", ignoreCase = true))
                            "This student belongs to another block. Only the master can warn them."
                        else r.message
                    )
                }
            }
        }
    }
}