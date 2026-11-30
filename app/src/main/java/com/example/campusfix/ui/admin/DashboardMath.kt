package com.example.campusfix.ui.admin

import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.model.TicketStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class LeaderRow(val name: String, val closed: Int, val avgRating: Double?, val onTimePercent: Int?)
data class ChronicRow(val place: String, val category: String, val count: Int)

data class DashboardData(
    val open: Int,
    val overdue: Int,
    val critical: Int,
    val unassigned: Int,
    val emergencies: Int,
    val resolvedToday: Int,
    val created30: Int,
    val slaPercent: Int?,
    val avgResolutionHours: Double?,
    val avgRating: Double?,
    val ratingCount: Int,
    val byCategory: List<Pair<String, Int>>,
    val byBlock: List<Pair<String, Int>>,
    val trend: List<Int>,
    val leaders: List<LeaderRow>,
    val chronic: List<ChronicRow>
)

private const val DAY = 86_400_000L

private fun ms(t: com.google.firebase.Timestamp?): Long? = t?.toDate()?.time

fun computeDashboard(last30: List<Ticket>, active: List<Ticket>, now: Long = System.currentTimeMillis()): DashboardData {
    val startOfToday = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val closed = last30.filter { it.status == TicketStatus.CLOSED }
    val withDeadline = closed.filter { ms(it.closedAt) != null && ms(it.slaDueAt) != null }
    val onTime = withDeadline.count { ms(it.closedAt)!! <= ms(it.slaDueAt)!! }
    val hours = closed.mapNotNull { t ->
        val end = ms(t.closedAt) ?: return@mapNotNull null
        val start = ms(t.createdAt) ?: return@mapNotNull null
        (end - start) / 3_600_000.0
    }
    val ratings = closed.mapNotNull { it.rating }

    val trend = (29 downTo 0).map { offset ->
        val from = startOfToday - offset * DAY
        last30.count { (ms(it.createdAt) ?: 0L) in from until (from + DAY) }
    }

    val leaders = closed.filter { it.assignedToName.isNotBlank() }
        .groupBy { it.assignedToName }
        .map { (name, list) ->
            val dl = list.filter { ms(it.closedAt) != null && ms(it.slaDueAt) != null }
            LeaderRow(
                name = name,
                closed = list.size,
                avgRating = list.mapNotNull { it.rating }.takeIf { it.isNotEmpty() }?.average(),
                onTimePercent = dl.takeIf { it.isNotEmpty() }
                    ?.let { d -> d.count { ms(it.closedAt)!! <= ms(it.slaDueAt)!! } * 100 / d.size }
            )
        }
        .sortedByDescending { it.closed }
        .take(5)

    val chronic = last30
        .groupBy { Triple(it.blockId, it.roomNo.lowercase(Locale.ROOT), it.categoryId) }
        .filter { it.value.size >= 3 }
        .map { (_, l) -> ChronicRow("${l[0].blockName} • ${l[0].roomNo}", l[0].categoryName, l.size) }
        .sortedByDescending { it.count }

    return DashboardData(
        open = active.size,
        overdue = active.count { it.isOverdueNow(now) },
        critical = active.count { it.priority == "Critical" },
        unassigned = active.count {
            it.assignedTo.isNullOrBlank() && (it.status == TicketStatus.SUBMITTED || it.status == TicketStatus.TRIAGED)
        },
        emergencies = active.count { it.isEmergency },
        resolvedToday = closed.count { (ms(it.closedAt) ?: 0L) >= startOfToday },
        created30 = last30.size,
        slaPercent = withDeadline.takeIf { it.isNotEmpty() }?.let { onTime * 100 / it.size },
        avgResolutionHours = hours.takeIf { it.isNotEmpty() }?.average(),
        avgRating = ratings.takeIf { it.isNotEmpty() }?.average(),
        ratingCount = ratings.size,
        byCategory = last30.groupBy { it.categoryName }.map { it.key to it.value.size }
            .sortedByDescending { it.second }.take(6),
        byBlock = last30.groupBy { it.blockName }.map { it.key to it.value.size }
            .sortedByDescending { it.second }.take(6),
        trend = trend,
        leaders = leaders,
        chronic = chronic
    )
}

fun csvOfTickets(tickets: List<Ticket>): String {
    fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    fun date(t: com.google.firebase.Timestamp?) = t?.toDate()?.let { fmt.format(it) }.orEmpty()
    val head = listOf(
        "Ticket", "Status", "Priority", "Category", "Sub-category", "Block", "Floor", "Room", "Reported by",
        "Technician", "Created", "Due", "Closed", "Rating", "Students affected", "Description"
    ).joinToString(",") { esc(it) }
    val rows = tickets.map { t ->
        listOf(
            t.ticketNo, t.status, t.priority, t.categoryName, t.subCategoryName, t.blockName, t.floor.toString(),
            t.roomNo, t.createdByName, t.assignedToName, date(t.createdAt), date(t.slaDueAt), date(t.closedAt),
            t.rating?.toString().orEmpty(), t.affectedCount.toString(), t.description
        ).joinToString(",") { esc(it) }
    }
    return (listOf(head) + rows).joinToString("\n")
}