package com.example.campusfix.ui.student

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.campusfix.data.model.Announcement
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.TicketCard
import com.example.campusfix.ui.common.isActive
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

@Composable
fun StudentHomeTab(
    user: AppUser,
    vm: MyTicketsViewModel,
    onNewTicket: () -> Unit,
    onScanQr: () -> Unit,
    onOpenTicket: (String) -> Unit,
    onSeeAll: () -> Unit,
    announcements: List<Announcement>,
    actions: @Composable RowScope.() -> Unit = {},
    onSos: () -> Unit
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val active = ui.tickets.filter { it.isActive() }

    ScreenScaffold(title = "LPU FixIt", actions = actions) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Hello, ${user.name.substringBefore(' ')}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            if (user.blockName.isNotBlank()) "${user.blockName}, room ${user.roomNo}" else "Day scholar",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            if (user.warningCount > 0) {
                item {
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Text(
                            text = "Notice: You have ${user.warningCount}/3 office warning(s): ${user.lastWarning}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
            item { AnnouncementsBoard(announcements) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onNewTicket, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text("  Report a new issue")
                    }
                    OutlinedButton(onClick = onScanQr, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                        Text("  Scan room QR")
                    }
                    Button(
                        onClick = onSos,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Emergency SOS")
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Active", active.size.toString(), Modifier.weight(1f))
                    StatCard("Completed", (ui.tickets.size - active.size).toString(), Modifier.weight(1f))
                }
            }
            item {
                Text(
                    "Your active tickets",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }
                )
            }
            when {
                ui.loading -> item { LoadingBox(Modifier.height(120.dp)) }
                ui.error != null -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(ui.error!!, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = vm::start) { Text("Retry") }
                    }
                }
                active.isEmpty() -> item {
                    Text("No active tickets. When something breaks, report it above.",
                        style = MaterialTheme.typography.bodyMedium)
                }
                else -> {
                    items(active.take(3), key = { it.id }) { t ->
                        TicketCard(t, onClick = { onOpenTicket(t.id) })
                    }
                    if (ui.tickets.size > 3) {
                        item { TextButton(onClick = onSeeAll) { Text("See all my tickets") } }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun MyTicketsTab(
    vm: MyTicketsViewModel,
    onNewTicket: () -> Unit,
    onOpenTicket: (String) -> Unit
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val shown = when (ui.filter) {
        TicketFilter.ALL -> ui.tickets
        TicketFilter.ACTIVE -> ui.tickets.filter { it.isActive() }
        TicketFilter.DONE -> ui.tickets.filter { !it.isActive() }
    }

    ScreenScaffold(
        title = "My tickets",
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewTicket,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Report issue") }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TicketFilter.entries.forEach { f ->
                    FilterChip(
                        selected = ui.filter == f,
                        onClick = { vm.setFilter(f) },
                        label = { Text(f.label) }
                    )
                }
            }
            when {
                ui.loading -> LoadingBox()
                ui.error != null -> MessageBox(ui.error!!, "Retry", vm::start)
                shown.isEmpty() -> MessageBox(
                    if (ui.tickets.isEmpty()) "You have not reported anything yet." else "No tickets in this filter."
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(shown, key = { it.id }) { t ->
                        TicketCard(t, onClick = { onOpenTicket(t.id) })
                    }
                }
            }
        }
    }
}