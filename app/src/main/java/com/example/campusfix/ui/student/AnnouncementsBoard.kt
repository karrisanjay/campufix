package com.example.campusfix.ui.student

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.Announcement
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.repo.AnnouncementRepo
import com.example.campusfix.ui.common.timeAgo
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

class AnnouncementsViewModel(
    private val user: AppUser,
    private val repo: AnnouncementRepo
) : ViewModel() {
    private val _items = MutableStateFlow<List<Announcement>>(emptyList())
    val items: StateFlow<List<Announcement>> = _items.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val r = repo.getFor(user)
            if (r is AppResult.Success) _items.update { r.data }
        }
    }
}

@Composable
fun AnnouncementsBoard(items: List<Announcement>) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Notices & outages",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }
        )
        items.take(3).forEach { a ->
            val outage = a.type == "outage"
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (outage) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        (if (outage) "OUTAGE • " else "") + a.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (outage) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(a.body, style = MaterialTheme.typography.bodyMedium)
                    Text(timeAgo(a.at), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (items.any { it.type == "outage" }) {
            Text(
                "An outage is already known. You do not need to report it again.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}