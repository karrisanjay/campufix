package com.example.campusfix.ui.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.campusfix.data.model.Priority
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.model.TicketStatus
import com.example.campusfix.ui.common.AppTextField
import com.example.campusfix.ui.common.ConfirmDialog
import com.example.campusfix.ui.common.DropdownField
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.PriorityTag
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.StatusChip
import com.example.campusfix.ui.common.floorLabel
import com.example.campusfix.ui.common.isActive
import kotlin.math.abs

/** (label, isOverdue). Empty label when the ticket is finished or has no deadline. */
fun slaLabel(t: Ticket, now: Long = System.currentTimeMillis()): Pair<String, Boolean> {
    val due = t.slaDueAt?.toDate()?.time ?: return "" to false
    if (!t.isActive()) return "" to false
    val diff = due - now
    val hours = abs(diff) / 3_600_000L
    val text = when {
        hours >= 48 -> "${hours / 24}d"
        hours >= 1 -> "${hours}h"
        else -> "${abs(diff) / 60_000L}m"
    }
    return if (diff < 0) "Overdue by $text" to true else "Due in $text" to false
}

fun Ticket.isOverdueNow(now: Long = System.currentTimeMillis()): Boolean =
    isActive() && (slaDueAt?.toDate()?.time ?: Long.MAX_VALUE) < now

@Composable
fun AdminTicketRow(ticket: Ticket, onClick: () -> Unit) {
    val (sla, overdue) = slaLabel(ticket)
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    ticket.ticketNo, style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f)
                )
                StatusChip(ticket.status)
            }
            Text("${ticket.categoryName} › ${ticket.subCategoryName}", style = MaterialTheme.typography.titleSmall)
            Text(
                "${ticket.createdByName} • ${ticket.blockName}, ${floorLabel(ticket.floor)}, ${ticket.roomNo}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(ticket.description, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PriorityTag(ticket.priority)
                if (ticket.affectedCount > 1) Text("${ticket.affectedCount} affected", style = MaterialTheme.typography.labelMedium)
                if (ticket.assignedToName.isNotBlank()) {
                    Text(ticket.assignedToName, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    sla, modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun AdminTicketsScreen(vm: AdminTicketsViewModel, onOpenTicket: (String) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var tab by remember { mutableIntStateOf(0) }
    var mergeTarget by remember { mutableStateOf<Pair<Ticket, List<Ticket>>?>(null) }

    MessageEffect(ui.message, host, vm::consumeMessage)

    val triage = remember(ui.submitted) {
        ui.submitted.sortedWith(
            compareBy<Ticket>({ Priority.ALL.indexOf(it.priority) }, { it.createdAt?.toDate()?.time ?: 0L })
        )
    }
    val filtered = remember(ui.tickets, ui.filters) { ui.tickets.applyFilters(ui.filters) }
    val overdue = remember(ui.tickets) {
        ui.tickets.filter { it.isOverdueNow() }.sortedBy { it.slaDueAt?.toDate()?.time ?: 0L }
    }
    val groups = remember(ui.tickets) { duplicateGroups(ui.tickets) }

    ScreenScaffold(title = "Tickets", snackbarHostState = host) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                listOf("Triage ${triage.size}", "All", "Overdue ${overdue.size}", "Dupes ${groups.size}")
                    .forEachIndexed { i, label ->
                        Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label, maxLines = 1) })
                    }
            }
            when {
                ui.loading -> LoadingBox()
                ui.error != null && ui.tickets.isEmpty() -> MessageBox(ui.error!!, "Retry", vm::retry)
                else -> when (tab) {
                    0 -> TicketList(triage, "Nothing waiting for triage.", onOpenTicket)
                    1 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item { FiltersPanel(ui.tickets, ui.filters, vm::setFilters) }
                        if (filtered.isEmpty()) item { Text("No tickets match.", style = MaterialTheme.typography.bodyMedium) }
                        items(filtered, key = { it.id }) { t -> AdminTicketRow(t) { onOpenTicket(t.id) } }
                        if (ui.tickets.size >= ui.limit) {
                            item {
                                OutlinedButton(onClick = vm::loadMore, modifier = Modifier.fillMaxWidth()) {
                                    Text("Load 100 more")
                                }
                            }
                        }
                    }
                    2 -> TicketList(overdue, "No overdue tickets. Nice.", onOpenTicket)
                    else -> DuplicatesTab(groups, onOpenTicket) { parent, group -> mergeTarget = parent to group }
                }
            }
        }
    }

    mergeTarget?.let { (parent, group) ->
        ConfirmDialog(
            title = "Merge into ${parent.ticketNo}?",
            text = "The other ${group.size - 1} ticket(s) will be closed as duplicates and their reporters " +
                    "will follow ${parent.ticketNo}. This cannot be undone.",
            confirmLabel = "Merge",
            onConfirm = { vm.merge(parent, group); mergeTarget = null },
            onDismiss = { mergeTarget = null }
        )
    }
}

@Composable
private fun TicketList(items: List<Ticket>, emptyText: String, onOpen: (String) -> Unit) {
    if (items.isEmpty()) {
        MessageBox(emptyText)
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items, key = { it.id }) { t -> AdminTicketRow(t) { onOpen(t.id) } }
    }
}

@Composable
private fun DuplicatesTab(
    groups: List<List<Ticket>>,
    onOpen: (String) -> Unit,
    onMerge: (Ticket, List<Ticket>) -> Unit
) {
    if (groups.isEmpty()) {
        MessageBox("No duplicate groups. When several students report the same problem, they appear here.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(groups, key = { g -> g.first().id }) { group ->
            val first = group.first()
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${first.categoryName} • ${first.blockName}, ${floorLabel(first.floor)} • ${group.size} tickets",
                        style = MaterialTheme.typography.titleSmall
                    )
                    group.forEach { t ->
                        AdminTicketRow(t) { onOpen(t.id) }
                        TextButton(onClick = { onMerge(t, group) }) { Text("Merge the others into ${t.ticketNo}") }
                    }
                }
            }
        }
    }
}

@Composable
private fun FiltersPanel(tickets: List<Ticket>, f: AdminFilters, onChange: (AdminFilters) -> Unit) {
    val cats = remember(tickets) { tickets.map { it.categoryId to it.categoryName }.distinct().sortedBy { it.second } }
    val blocks = remember(tickets) { tickets.map { it.blockId to it.blockName }.distinct().sortedBy { it.second } }
    val statuses = listOf(
        TicketStatus.SUBMITTED, TicketStatus.TRIAGED, TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS,
        TicketStatus.ON_HOLD, TicketStatus.RESOLVED, TicketStatus.CLOSED, TicketStatus.REOPENED,
        TicketStatus.REJECTED, TicketStatus.CANCELLED
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTextField(
            value = f.query,
            onValueChange = { onChange(f.copy(query = it)) },
            label = "Search ticket no, name, room, text",
            imeAction = ImeAction.Search
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DropdownField(
                label = "Status", selectedText = f.status ?: "All",
                options = listOf("All") + statuses,
                onSelected = { i -> onChange(f.copy(status = if (i == 0) null else statuses[i - 1])) },
                modifier = Modifier.weight(1f)
            )
            DropdownField(
                label = "Priority", selectedText = f.priority ?: "All",
                options = listOf("All") + Priority.ALL,
                onSelected = { i -> onChange(f.copy(priority = if (i == 0) null else Priority.ALL[i - 1])) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DropdownField(
                label = "Category",
                selectedText = cats.firstOrNull { it.first == f.categoryId }?.second ?: "All",
                options = listOf("All") + cats.map { it.second },
                onSelected = { i -> onChange(f.copy(categoryId = if (i == 0) null else cats[i - 1].first)) },
                modifier = Modifier.weight(1f)
            )
            DropdownField(
                label = "Block",
                selectedText = blocks.firstOrNull { it.first == f.blockId }?.second ?: "All",
                options = listOf("All") + blocks.map { it.second },
                onSelected = { i -> onChange(f.copy(blockId = if (i == 0) null else blocks[i - 1].first)) },
                modifier = Modifier.weight(1f)
            )
        }
        TextButton(onClick = { onChange(AdminFilters()) }) { Text("Clear filters") }
    }
}