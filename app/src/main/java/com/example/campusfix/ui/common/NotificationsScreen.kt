package com.example.campusfix.ui.common

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppNotification
import com.example.campusfix.data.repo.NotificationRepo
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.LocalNotifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.ui.unit.dp

data class NotificationsUiState(
    val items: List<AppNotification> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null
) {
    val unreadCount: Int get() = items.count { !it.read }
}

class NotificationsViewModel(
    private val appContext: Context,
    private val uid: String,
    private val repo: NotificationRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(NotificationsUiState())
    val ui: StateFlow<NotificationsUiState> = _ui.asStateFlow()

    private var seenIds: Set<String>? = null

    init {
        viewModelScope.launch {
            repo.observeFor(uid).collect { r ->
                when (r) {
                    is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
                    is AppResult.Success -> {
                        val prev = seenIds
                        if (prev != null) {
                            r.data.filter { !it.read && it.id !in prev }.forEach { n ->
                                LocalNotifier.show(appContext, n.id.hashCode(), n.title, n.body)
                            }
                        }
                        seenIds = r.data.map { it.id }.toSet()
                        _ui.update { it.copy(items = r.data, loading = false, error = null) }
                    }
                }
            }
        }
    }

    fun markRead(id: String) {
        viewModelScope.launch { repo.markRead(uid, id) }
    }

    fun markAllRead() {
        val unread = _ui.value.items.filter { !it.read }.map { it.id }
        viewModelScope.launch { repo.markAllRead(uid, unread) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repo.delete(uid, id) }
    }
}

@Composable
fun NotificationBellAction(unreadCount: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        BadgedBox(
            badge = {
                if (unreadCount > 0) {
                    Badge { Text(if (unreadCount > 9) "9+" else unreadCount.toString()) }
                }
            }
        ) {
            Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
        }
    }
}

@Composable
fun NotificationsScreen(
    vm: NotificationsViewModel,
    onBack: () -> Unit,
    onOpenTicket: (String) -> Unit
) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    ScreenScaffold(
        title = "Notifications",
        onBack = onBack,
        actions = {
            if (ui.unreadCount > 0) {
                IconButton(onClick = vm::markAllRead) {
                    Icon(Icons.Filled.DoneAll, contentDescription = "Mark all read")
                }
            }
        }
    ) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null && ui.items.isEmpty() -> MessageBox(ui.error!!, modifier = Modifier.padding(padding))
            ui.items.isEmpty() -> MessageBox("No notifications yet.", modifier = Modifier.padding(padding))
            else -> LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                items(ui.items, key = { it.id }) { n ->
                    ListItem(
                        headlineContent = { Text(n.title) },
                        supportingContent = { Text("${n.body}\n${timeAgo(n.at)}") },
                        colors = ListItemDefaults.colors(
                            containerColor = if (n.read) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        ),
                        trailingContent = {
                            IconButton(
                                onClick = { vm.delete(n.id) },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete notification")
                            }
                        },
                        modifier = Modifier.clickable {
                            if (!n.read) vm.markRead(n.id)
                            if (n.ticketId.isNotBlank()) onOpenTicket(n.ticketId)
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}