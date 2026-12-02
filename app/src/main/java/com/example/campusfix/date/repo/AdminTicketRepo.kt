package com.example.campusfix.data.repo

import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Paths
import com.example.campusfix.data.model.Priority
import com.example.campusfix.data.model.SlaSettings
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.model.TicketStatus
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.safeCall
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date
import com.example.campusfix.domain.AdminScope
//import com.google.firebase.firestore.Query


/** Everything the admin does to tickets. Each action = ticket update + timeline + notifications in ONE batch. */
class AdminTicketRepo(
    private val db: FirebaseFirestore,
    private val audit: AuditRepo,
    private val notes: NotificationRepo
) {

    // ---------------------------------------------------------------- streams

    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    /**
     * Master: one global query. Admin: one query per assigned block, merged into one live list.
     * [build] adds the filters to a query that is already restricted to one block.
     */
    private fun scopedStream(
        scope: AdminScope,
        limit: Int = Int.MAX_VALUE,
        build: (Query) -> Query
    ): Flow<AppResult<List<Ticket>>> {
        val col = db.collection(Paths.TICKETS)
        val queries: List<Query> =
            if (scope.isMaster) listOf(build(col))
            else scope.blockIds.map { blockId -> build(col.whereEqualTo("blockId", blockId)) }
        return mergedStream(queries, limit)
    }

    private fun mergedStream(queries: List<Query>, limit: Int): Flow<AppResult<List<Ticket>>> =
        callbackFlow<AppResult<List<Ticket>>> {
            if (queries.isEmpty()) {
                trySend(AppResult.Success(emptyList()))   // an admin with no assigned blocks
                awaitClose()
                return@callbackFlow
            }
            val parts = HashMap<Int, List<Ticket>>()
            val registrations = queries.mapIndexed { index, query ->
                query.addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(AppResult.Error(err.message ?: "Could not load tickets", err))
                        return@addSnapshotListener
                    }
                    if (snap != null) {
                        parts[index] = snap.toObjects(Ticket::class.java, estimate)
                        if (parts.size == queries.size) {      // wait until every block has answered once
                            val merged = parts.values.flatten()
                                .distinctBy { it.id }
                                .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                                .take(limit)
                            trySend(AppResult.Success(merged))
                        }
                    }
                }
            }
            awaitClose { registrations.forEach { it.remove() } }
        }

    /** Newest [limit] tickets (per block for admins). */
    fun observeLatest(scope: AdminScope, limit: Long): Flow<AppResult<List<Ticket>>> =
        scopedStream(scope, limit.toInt()) { it.orderBy("createdAt", Query.Direction.DESCENDING).limit(limit) }

    fun observeByStatus(scope: AdminScope, status: String): Flow<AppResult<List<Ticket>>> =
        scopedStream(scope) { it.whereEqualTo("status", status) }

    /** Tickets created in the last [days] days. Needs the (blockId, createdAt) composite index for admins. */
    fun observeSince(scope: AdminScope, days: Int, limit: Long = 1000): Flow<AppResult<List<Ticket>>> {
        val since = Timestamp(Date(System.currentTimeMillis() - days * 86_400_000L))
        return scopedStream(scope) {
            it.whereGreaterThanOrEqualTo("createdAt", since)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
        }
    }

    /** Every unfinished ticket, whatever its age. */
    fun observeActive(scope: AdminScope): Flow<AppResult<List<Ticket>>> = scopedStream(scope) {
        it.whereIn(
            "status",
            listOf(
                TicketStatus.SUBMITTED, TicketStatus.TRIAGED, TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS,
                TicketStatus.ON_HOLD, TicketStatus.RESOLVED, TicketStatus.REOPENED
            )
        ).limit(500)
    }

    /** technician uid -> tickets they are working on, counted inside the caller's scope only. */
    suspend fun workload(scope: AdminScope): AppResult<Map<String, Int>> = safeCall {
        val statuses = listOf(TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.ON_HOLD, TicketStatus.REOPENED)
        val col = db.collection(Paths.TICKETS)
        val queries: List<Query> =
            if (scope.isMaster) listOf(col.whereIn("status", statuses))
            else scope.blockIds.map { col.whereEqualTo("blockId", it).whereIn("status", statuses) }
        queries.flatMap { it.get().await().toObjects(Ticket::class.java) }
            .distinctBy { it.id }
            .mapNotNull { it.assignedTo }
            .groupingBy { it }
            .eachCount()
    }

    // ---------------------------------------------------------------- helpers

    private fun ref(id: String): DocumentReference = db.collection(Paths.TICKETS).document(id)

    private fun timeline(action: String, admin: AppUser, note: String): Map<String, Any> = mapOf(
        "action" to action,
        "byUid" to admin.uid,
        "byName" to admin.name,
        "note" to note,
        "at" to FieldValue.serverTimestamp()
    )

    // ---------------------------------------------------------------- actions

    suspend fun confirmTriage(t: Ticket, admin: AppUser): AppResult<Unit> = safeCall {
        val b = db.batch()
        b.update(ref(t.id), mapOf("status" to TicketStatus.TRIAGED, "updatedAt" to FieldValue.serverTimestamp()))
        b.set(ref(t.id).collection(Paths.TIMELINE).document(), timeline("Triaged", admin, "Reviewed by ${admin.name}"))
        notes.addTo(b, t.createdBy, "Report reviewed", "${t.ticketNo} was reviewed by the hostel office.", "triaged", t.id)
        b.commit().await()
        audit.log("ticket.triage", "tickets/${t.id}")
    }

    suspend fun assign(t: Ticket, tech: AppUser, admin: AppUser): AppResult<Unit> = safeCall {
        val b = db.batch()
        b.update(
            ref(t.id),
            mapOf(
                "assignedTo" to tech.uid,
                "assignedToName" to tech.name,
                "assignedAt" to FieldValue.serverTimestamp(),
                "status" to TicketStatus.ASSIGNED,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        b.set(ref(t.id).collection(Paths.TIMELINE).document(), timeline("Assigned", admin, "Assigned to ${tech.name}"))
        notes.addTo(
            b, tech.uid, "New task ${t.ticketNo}",
            "${t.categoryName} › ${t.subCategoryName} at ${t.blockName}, ${t.roomNo}", "assigned", t.id
        )
        notes.addTo(b, t.createdBy, "Technician assigned", "${tech.name} will handle ${t.ticketNo}.", "assigned", t.id)
        b.commit().await()
        audit.log("ticket.assign", "tickets/${t.id}", before = t.assignedToName, after = tech.name)
    }

    /** Changing priority recalculates the SLA deadline from the creation time. */
    suspend fun setPriority(t: Ticket, priority: String, sla: SlaSettings, admin: AppUser): AppResult<Unit> = safeCall {
        val base = t.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        val due = Timestamp(Date(base + sla.hoursFor(priority) * 3_600_000L))
        val b = db.batch()
        b.update(
            ref(t.id),
            mapOf(
                "priority" to priority,
                "slaDueAt" to due,
                "isEmergency" to (priority == Priority.CRITICAL),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        b.set(
            ref(t.id).collection(Paths.TIMELINE).document(),
            timeline("Priority changed", admin, "${t.priority} → $priority")
        )
        b.commit().await()
        audit.log("ticket.priority", "tickets/${t.id}", before = t.priority, after = priority)
    }

    suspend fun setOnHold(t: Ticket, reason: String, admin: AppUser): AppResult<Unit> = safeCall {
        val b = db.batch()
        b.update(
            ref(t.id),
            mapOf(
                "status" to TicketStatus.ON_HOLD,
                "holdReason" to reason.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        b.set(ref(t.id).collection(Paths.TIMELINE).document(), timeline("On Hold", admin, reason.trim()))
        notes.addTo(b, t.createdBy, "Ticket on hold", "${t.ticketNo}: ${reason.trim()}", "hold", t.id)
        b.commit().await()
        audit.log("ticket.hold", "tickets/${t.id}", after = reason.trim())
    }

    suspend fun reject(t: Ticket, reason: String, admin: AppUser): AppResult<Unit> = safeCall {
        val b = db.batch()
        b.update(
            ref(t.id),
            mapOf(
                "status" to TicketStatus.REJECTED,
                "progressNote" to reason.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        b.set(ref(t.id).collection(Paths.TIMELINE).document(), timeline("Rejected", admin, reason.trim()))
        notes.addTo(b, t.createdBy, "Ticket rejected", "${t.ticketNo}: ${reason.trim()}", "rejected", t.id)
        b.commit().await()
        audit.log("ticket.reject", "tickets/${t.id}", after = reason.trim())
    }

    /**
     * Merges duplicate tickets into [parent]: the parent absorbs the children's reporters and counts,
     * every child is marked Rejected with a pointer to the parent.
     */
    suspend fun merge(parent: Ticket, children: List<Ticket>, admin: AppUser): AppResult<Unit> = safeCall {
        val kids = children.filter { it.id != parent.id }
        require(kids.isNotEmpty()) { "Nothing to merge." }
        val b = db.batch()

        val extraCount = kids.sumOf { it.affectedCount }
        val extraReporters = kids.flatMap { it.reporters }.distinct()
        b.update(
            ref(parent.id),
            mapOf(
                "affectedCount" to FieldValue.increment(extraCount.toLong()),
                "reporters" to FieldValue.arrayUnion(*extraReporters.toTypedArray()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        b.set(
            ref(parent.id).collection(Paths.TIMELINE).document(),
            timeline("Duplicates merged", admin, "${kids.joinToString { it.ticketNo }} merged into this ticket")
        )
        kids.forEach { k ->
            b.update(
                ref(k.id),
                mapOf(
                    "parentTicketId" to parent.id,
                    "status" to TicketStatus.REJECTED,
                    "progressNote" to "Merged into ${parent.ticketNo}",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            b.set(
                ref(k.id).collection(Paths.TIMELINE).document(),
                timeline("Merged", admin, "Merged into ${parent.ticketNo} (same problem)")
            )
            notes.addTo(
                b, k.createdBy, "Report merged",
                "${k.ticketNo} is the same problem as ${parent.ticketNo}. You will get updates there.", "merged", parent.id
            )
        }
        b.commit().await()
        audit.log("ticket.merge", "tickets/${parent.id}", after = kids.joinToString { it.ticketNo })
    }
    /** Admin closes a ticket without the student's code (student unavailable, dispute...). Always logged. */
    suspend fun forceClose(t: Ticket, reason: String, admin: AppUser): AppResult<Unit> = safeCall {
        val data = mutableMapOf<String, Any>(
            "status" to TicketStatus.CLOSED,
            "closedAt" to FieldValue.serverTimestamp(),
            "progressNote" to "Closed by admin: ${reason.trim()}",
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (t.resolvedAt == null) data["resolvedAt"] = FieldValue.serverTimestamp()
        val b = db.batch()
        b.update(ref(t.id), data)
        b.set(
            ref(t.id).collection(Paths.TIMELINE).document(),
            timeline("Closed (admin override)", admin, reason.trim())
        )
        notes.addTo(b, t.createdBy, "Ticket closed", "${t.ticketNo} was closed by the office. Please rate the work.", "closed", t.id)
        t.assignedTo?.let { notes.addTo(b, it, "Ticket closed", "${t.ticketNo} was closed by the office.", "closed", t.id) }
        b.commit().await()
        audit.log("ticket.override_close", "tickets/${t.id}", after = reason.trim())
    }

}