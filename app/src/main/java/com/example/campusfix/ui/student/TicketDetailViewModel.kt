package com.example.campusfix.ui.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.model.TicketComment
import com.example.campusfix.data.model.TicketFeedback
import com.example.campusfix.data.model.TimelineEntry
import com.example.campusfix.data.repo.TicketRepo
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TicketDetailUiState(
    val ticket: Ticket? = null,
    val loaded: Boolean = false,
    val error: String? = null,
    val timeline: List<TimelineEntry> = emptyList(),
    val comments: List<TicketComment> = emptyList(),
    val photos: List<ByteArray> = emptyList(),
    val photosLoading: Boolean = false,
    val pin: String? = null,
    val feedback: TicketFeedback? = null,
    val commentText: String = "",
    val busy: Boolean = false,
    val message: String? = null
)

class TicketDetailViewModel(
    private val ticketId: String,
    private val user: AppUser,
    private val repo: TicketRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(TicketDetailUiState())
    val ui: StateFlow<TicketDetailUiState> = _ui.asStateFlow()

    private var photosLoadedFor = -1
    private var photoEntriesSeen = 0
    private var feedbackRequested = false

    init {
        viewModelScope.launch {
            repo.observeTicket(ticketId).collect { r ->
                when (r) {
                    is AppResult.Success -> {
                        _ui.update { it.copy(ticket = r.data, loaded = true, error = null) }
                        val count = r.data?.photoCount ?: 0
                        if (count != photosLoadedFor) {
                            photosLoadedFor = count
                            if (count > 0) loadPhotos(count)
                        }
                        if (r.data?.rating != null && !feedbackRequested) {
                            feedbackRequested = true
                            loadFeedback()
                        }
                    }
                    is AppResult.Error -> _ui.update { it.copy(loaded = true, error = r.message) }
                }
            }
        }
        viewModelScope.launch {
            repo.observeTimeline(ticketId).collect { r ->
                if (r is AppResult.Success) {
                    _ui.update { it.copy(timeline = r.data) }
                    val n = r.data.count { it.action == "Photo added" }
                    if (n != photoEntriesSeen) {
                        photoEntriesSeen = n
                        loadPhotos(1)
                    }
                }
            }
        }
        viewModelScope.launch {
            repo.observeComments(ticketId).collect { r ->
                if (r is AppResult.Success) _ui.update { it.copy(comments = r.data) }
            }
        }
        viewModelScope.launch {
            val p = repo.getPin(ticketId)
            if (p is AppResult.Success) _ui.update { it.copy(pin = p.data) }
        }
    }

    private fun loadPhotos(count: Int) {
        if (count == 0) return
        _ui.update { it.copy(photosLoading = true) }
        viewModelScope.launch {
            when (val r = repo.getPhotoBytes(ticketId)) {
                is AppResult.Success -> _ui.update { it.copy(photos = r.data, photosLoading = false) }
                is AppResult.Error -> _ui.update { it.copy(photosLoading = false, message = r.message) }
            }
        }
    }

    private fun loadFeedback() {
        viewModelScope.launch {
            val r = repo.getFeedback(ticketId)
            if (r is AppResult.Success) _ui.update { it.copy(feedback = r.data) }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    private fun toast(text: String) = _ui.update { it.copy(message = text) }

    private fun perform(okMessage: String, onOk: () -> Unit = {}, call: suspend () -> AppResult<Unit>) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = call()) {
                is AppResult.Success -> {
                    _ui.update { it.copy(busy = false, message = okMessage) }
                    onOk()
                }
                is AppResult.Error -> _ui.update { it.copy(busy = false, message = r.message) }
            }
        }
    }

    fun cancelTicket(onOk: () -> Unit) =
        perform("Ticket cancelled.", onOk) { repo.cancelTicket(ticketId, user) }

    fun editDescription(text: String, onOk: () -> Unit) {
        if (text.trim().length < 10) {
            toast("Describe the problem in at least 10 characters.")
            return
        }
        perform("Description updated.", onOk) { repo.editDescription(ticketId, user, text) }
    }

    fun reopen(reason: String, onOk: () -> Unit) {
        if (reason.trim().length < 5) {
            toast("Please explain what is still wrong.")
            return
        }
        perform("Ticket reopened.", onOk) { repo.reopenTicket(ticketId, user, reason) }
    }

    /** Rating after closure. If the student says "not fixed" the ticket is reopened as well. */
    fun submitFeedback(ticket: Ticket, rating: Int, tags: List<String>, comment: String, fixed: Boolean) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = repo.submitFeedback(ticket, user, rating, tags, comment, fixed)) {
                is AppResult.Error -> _ui.update { it.copy(busy = false, message = r.message) }
                is AppResult.Success -> {
                    var text = "Thank you for your feedback!"
                    if (!fixed) {
                        val reason = "Not fixed: " + comment.trim().ifBlank { "the problem is still there" }
                        text = when (val rr = repo.reopenTicket(ticket.id, user, reason)) {
                            is AppResult.Success -> "Thanks. The ticket was reopened."
                            is AppResult.Error -> "Rating saved, but reopening failed: ${rr.message}"
                        }
                    }
                    feedbackRequested = true
                    loadFeedback()
                    _ui.update { it.copy(busy = false, message = text) }
                }
            }
        }
    }

    fun onCommentChange(v: String) = _ui.update { it.copy(commentText = v.take(300)) }

    fun sendComment() {
        val text = _ui.value.commentText.trim()
        if (text.isEmpty() || _ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = repo.addComment(ticketId, user, text)) {
                is AppResult.Success -> _ui.update { it.copy(busy = false, commentText = "") }
                is AppResult.Error -> _ui.update { it.copy(busy = false, message = r.message) }
            }
        }
    }
}