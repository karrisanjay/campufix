package com.example.campusfix.ui.admin

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.ScreenScaffold
import java.util.Locale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

@Composable
fun AdminDashboardScreen(
    vm: AdminDashboardViewModel,
    adminName: String,
    title: String,
    isMaster: Boolean,
    onOpenTickets: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    noBlocks: Boolean = false
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val data = remember(ui.last30, ui.active) { computeDashboard(ui.last30, ui.active, blockLimit = if (isMaster) 25 else 6) }
    ScreenScaffold(title = title, actions = actions) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null && ui.last30.isEmpty() && ui.active.isEmpty() ->
                MessageBox(ui.error!!, "Retry", vm::start, Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (noBlocks) {
                    item {
                        Card(
                            Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Text(
                                "No blocks are assigned to you yet. Ask the master to assign your hostel blocks.",
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                item {
                    Text(
                        "Welcome, ${adminName.substringBefore(' ')}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                item {
                    Text(
                        if (isMaster) "Showing all blocks combined." else "Showing only the blocks assigned to you.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (data.emergencies > 0) {
                    item {
                        Card(
                            Modifier.fillMaxWidth().clickable(onClick = onOpenTickets),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Text(
                                "${data.emergencies} EMERGENCY ticket(s) open. Tap to review.",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Kpi("Open", data.open.toString(), Modifier.weight(1f))
                        Kpi("Overdue", data.overdue.toString(), Modifier.weight(1f), warn = data.overdue > 0)
                        Kpi("Critical", data.critical.toString(), Modifier.weight(1f), warn = data.critical > 0)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Kpi("Unassigned", data.unassigned.toString(), Modifier.weight(1f), warn = data.unassigned > 0)
                        Kpi("Done today", data.resolvedToday.toString(), Modifier.weight(1f))
                        Kpi("SLA met", data.slaPercent?.let { "$it%" } ?: "–", Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Kpi(
                            "Avg time",
                            data.avgResolutionHours?.let { String.format(Locale.US, "%.1f h", it) } ?: "–",
                            Modifier.weight(1f)
                        )
                        Kpi(
                            "Rating (${data.ratingCount})",
                            data.avgRating?.let { String.format(Locale.US, "%.1f / 5", it) } ?: "–",
                            Modifier.weight(1f)
                        )
                        Kpi("New (30 d)", data.created30.toString(), Modifier.weight(1f))
                    }
                }
                item {
                    ChartCard("New tickets per day (last 30 days)") {
                        LineChart(data.trend, Modifier.fillMaxWidth().height(120.dp))
                    }
                }
                item { BarCard("By category (30 days)", data.byCategory) }
                item { BarCard(if (isMaster) "By block, all blocks (30 days)" else "By block (30 days)", data.byBlock) }
                item {
                    ChartCard("Technician leaderboard") {
                        if (data.leaders.isEmpty()) Text("No closed tickets yet.", style = MaterialTheme.typography.bodySmall)
                        data.leaders.forEachIndexed { i, l ->
                            Text(
                                "${i + 1}. ${l.name} — ${l.closed} closed" +
                                        (l.avgRating?.let { " • ${String.format(Locale.US, "%.1f", it)}★" } ?: "") +
                                        (l.onTimePercent?.let { " • $it% on time" } ?: ""),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                item {
                    ChartCard("Chronic problems (3+ tickets in 30 days)") {
                        if (data.chronic.isEmpty()) Text("None. Great.", style = MaterialTheme.typography.bodySmall)
                        data.chronic.take(8).forEach {
                            Text("• ${it.place}: ${it.category} ×${it.count}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (data.chronic.isNotEmpty()) {
                            Text(
                                "Repeated failures in one place usually mean the root cause was not fixed. Consider a proper repair or replacement.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "LPU FixIt tickets (last 30 days)")
                                putExtra(Intent.EXTRA_TEXT, csvOfTickets(ui.last30))
                            }
                            context.startActivity(Intent.createChooser(send, "Share tickets as CSV text"))
                        },
                        enabled = ui.last30.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Export last 30 days (CSV)") }
                }
            }
        }
    }
}

@Composable
private fun Kpi(label: String, value: String, modifier: Modifier = Modifier, warn: Boolean = false) {
    Card(modifier) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                value, style = MaterialTheme.typography.titleLarge,
                color = if (warn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun ChartCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

@Composable
private fun BarCard(title: String, data: List<Pair<String, Int>>) {
    ChartCard(title) {
        if (data.isEmpty()) Text("No data yet.", style = MaterialTheme.typography.bodySmall)
        val max = (data.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
        data.forEach { (label, count) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.width(110.dp), style = MaterialTheme.typography.labelMedium, maxLines = 2)
                Box(Modifier.weight(1f).height(12.dp)) {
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

@Composable
private fun LineChart(values: List<Int>, modifier: Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val max = (values.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
        val stepX = size.width / (values.size - 1)
        drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2f)
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - (v / max) * size.height
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(width = 5f))
    }
}