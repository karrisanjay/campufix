package com.example.campusfix.ui.technician

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.TicketStatus
import com.example.campusfix.ui.admin.AdminTicketRow
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.ScreenScaffold
import java.util.Locale

@Composable
fun TechnicianTasksTab(user: AppUser, vm: TechnicianTasksViewModel, onOpen: (String) -> Unit,actions: @Composable RowScope.() -> Unit = {}) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    MessageEffect(ui.message, host, vm::consumeMessage)
    val tasks = remember(ui.tickets) { sortTasks(ui.tickets.filter { it.status in TECH_ACTIVE_STATUSES }) }


    ScreenScaffold(title = "My tasks", snackbarHostState = host,actions = actions) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null && ui.tickets.isEmpty() ->
                MessageBox(ui.error!!, "Retry", vm::start, Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Hello, ${user.name.substringBefore(' ')}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary)
                                Text(
                                    if (ui.available) "On duty: the office can assign you tasks"
                                    else "Off duty: you are shown as unavailable",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Switch(checked = ui.available, onCheckedChange = vm::setAvailable)
                        }
                    }
                }
                item { Text("${tasks.size} active task(s)", style = MaterialTheme.typography.titleMedium) }
                if (tasks.isEmpty()) {
                    item { Text("Nothing assigned right now.", style = MaterialTheme.typography.bodyMedium) }
                }
                items(tasks, key = { it.id }) { t -> AdminTicketRow(t) { onOpen(t.id) } }
            }
        }
    }
}

@Composable
fun TechnicianHistoryTab(vm: TechnicianTasksViewModel, onOpen: (String) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val done = remember(ui.tickets) {
        ui.tickets.filter { it.status !in TECH_ACTIVE_STATUSES }
            .sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
    }
    ScreenScaffold(title = "History") { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            done.isEmpty() -> MessageBox("Finished tasks will appear here.", modifier = Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(done, key = { it.id }) { t ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AdminTicketRow(t) { onOpen(t.id) }
                        if (t.status == TicketStatus.CLOSED) {
                            Text(
                                if (t.rating != null) "Student rating: ${t.rating}/5" else "Not rated yet",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TechnicianStatsTab(vm: TechnicianTasksViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val s = remember(ui.tickets) { computeStats(ui.tickets) }

    ScreenScaffold(title = "My stats") { padding ->
        if (ui.loading) {
            LoadingBox(Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatBox("Active", s.active.toString(), Modifier.weight(1f))
                        StatBox("Closed", s.closed.toString(), Modifier.weight(1f))
                        StatBox("This week", s.closedThisWeek.toString(), Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatBox(
                            "Avg time",
                            s.avgResolutionHours?.let { String.format(Locale.US, "%.1f h", it) } ?: "–",
                            Modifier.weight(1f)
                        )
                        StatBox("On time", s.onTimePercent?.let { "$it%" } ?: "–", Modifier.weight(1f))
                        StatBox(
                            "Rating",
                            s.avgRating?.let { String.format(Locale.US, "%.1f / 5", it) } ?: "–",
                            Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Ratings (${s.ratingCount})", style = MaterialTheme.typography.titleSmall)
                            val max = (s.distribution.maxOrNull() ?: 0).coerceAtLeast(1)
                            for (star in 5 downTo 1) {
                                val count = s.distribution[star - 1]
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("$star★", Modifier.width(36.dp), style = MaterialTheme.typography.labelMedium)
                                    Box(Modifier.weight(1f).height(10.dp)) {
                                        Box(
                                            Modifier.fillMaxHeight().fillMaxWidth(count / max.toFloat())
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                    Text("  $count", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}