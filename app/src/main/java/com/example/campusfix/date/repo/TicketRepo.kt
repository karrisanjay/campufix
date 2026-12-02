package com.example.campusfix.data.repo

import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Paths
import com.example.campusfix.data.model.Priority
import com.example.campusfix.data.model.SlaSettings
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.model.TicketComment
import com.example.campusfix.data.model.TicketPhoto
import com.example.campusfix.data.model.TicketStatus
import com.example.campusfix.data.model.TimelineEntry
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.safeCall
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import com.example.campusfix.data.model.TicketFeedback

data class TicketDraft(
    val categoryId: String,
    val categoryName: String,
    val subCategoryId: String,
    val subCategoryName: String,
    val blockId: String,
    val blockName: String,
    val floor: Int,
    val roomNo: String,
    val isCommonArea: Boolean,
    val description: String,
    val photos: List<ByteArray>,
    val priority: String = Priority.MEDIUM,
    val aiCategory: String = "",
    val aiPriority: String = "",
    val aiConfidence: Double = 0.0,
    val aiReason: String = "",
    val isEmergency: Boolean = false,
    val roomId: String = "",
    val photoHashes: List<String> = emptyList(),
)

data class CreatedTicket(
    val ticketId: String,
    val ticketNo: String,
    val pin: String,
    val photosFailed: Boolean
)

class TicketRepo(private val db: FirebaseFirestore) {

    companion object {
        const val MAX_PER_DAY = 5
        const val MAX_PHOTOS = 4
        const val REOPEN_WINDOW_MS = 48L * 60 * 60 * 1000
        const val MAX_SOS_PER_DAY = 3
    }


    // ------------------------------------------------------------------ create

    /**
     * 1) Transaction: counter + ticket + closure PIN + first timeline entry (all or nothing).
     * 2) Photos are written afterwards in one batch. A photo failure never loses the ticket.
     */
    suspend fun createTicket(draft: TicketDraft, user: AppUser, sla: SlaSettings): AppResult<CreatedTicket> {
        return try {
            val ticketRef = db.collection(Paths.TICKETS).document()
            val counterRef = db.collection(Paths.COUNTERS).document(Paths.TICKET_COUNTER_DOC)
            val pin = "%06d".format(SecureRandom().nextInt(1_000_000))
            val priority = draft.priority
            val dueAt = Timestamp(Date(System.currentTimeMillis() + sla.hoursFor(priority) * 3_600_000L))
            val year = Calendar.getInstance().get(Calendar.YEAR)

            val ticketNo: String = db.runTransaction { tx ->
                val counter = tx.get(counterRef)
                if (!counter.exists()) {
                    throw IllegalStateException("The system is not set up yet. Please ask the admin to finish setup.")
                }
                val next = (counter.getLong("ticketSeq") ?: 0L) + 1L
                tx.update(counterRef, "ticketSeq", next)
                val no = "LPU-$year-" + next.toString().padStart(6, '0')

                tx.set(ticketRef, ticketMap(no, draft, user, priority, dueAt))
                tx.set(ticketRef.collection(Paths.PRIVATE).document(Paths.PIN_DOC), mapOf("pin" to pin))
                tx.set(
                    ticketRef.collection(Paths.TIMELINE).document(),
                    timelineMap("Submitted", user, "Ticket created")
                )
                no
            }.await()

            var photosFailed = false
            if (draft.photos.isNotEmpty()) {
                try {
                    val batch = db.batch()
                    draft.photos.forEachIndexed { index, bytes ->
                        batch.set(
                            ticketRef.collection(Paths.PHOTOS).document(),
                            mapOf(
                                "data" to Blob.fromBytes(bytes),
                                "kind" to "report",
                                "order" to index,
                                "byUid" to user.uid,
                                "at" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                } catch (e: Exception) {
                    photosFailed = true
                    runCatching {
                        ticketRef.update(
                            mapOf("photoCount" to 0, "updatedAt" to FieldValue.serverTimestamp())
                        ).await()
                    }
                }
            }
            AppResult.Success(CreatedTicket(ticketRef.id, ticketNo, pin, photosFailed))
        } catch (e: Exception) {
            AppResult.Error(errorText(e), e)
        }
    }

    private fun ticketMap(
        no: String, d: TicketDraft, user: AppUser, priority: String, due: Timestamp
    ): Map<String, Any?> = mapOf(
        "ticketNo" to no,
        "createdBy" to user.uid,
        "createdByName" to user.name,
        "categoryId" to d.categoryId,
        "subCategoryId" to d.subCategoryId,
        "categoryName" to d.categoryName,
        "subCategoryName" to d.subCategoryName,
        "blockId" to d.blockId,
        "blockName" to d.blockName,
        "floor" to d.floor,
        "roomNo" to d.roomNo,
        "isCommonArea" to d.isCommonArea,
        "description" to d.description.trim(),
        "photoCount" to d.photos.size,
        "status" to TicketStatus.SUBMITTED,
        "priority" to priority,
        "aiCategory" to d.aiCategory,
        "aiPriority" to d.aiPriority,
        "aiConfidence" to d.aiConfidence,
        "aiReason" to d.aiReason,
        "isEmergency" to d.isEmergency,
        "roomId" to d.roomId,
        "photoHashes" to d.photoHashes,
        "assignedTo" to null,
        "assignedToName" to "",
        "assignedAt" to null,
        "slaDueAt" to due,
        "isOverdue" to false,
        "affectedCount" to 1,
        "reporters" to listOf(user.uid),
        "parentTicketId" to null,
        "enteredPin" to null,
        "holdReason" to "",
        "progressNote" to "",
        "reopenReason" to "",
        "resolvedAt" to null,
        "closedAt" to null,
        "rating" to null,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun timelineMap(action: String, user: AppUser, note: String): Map<String, Any> = mapOf(
        "action" to action,
        "byUid" to user.uid,
        "byName" to user.name,
        "note" to note,
        "at" to FieldValue.serverTimestamp()
    )

    /** Number of this student's last tickets created since [sinceMillis] (looks at the newest MAX_PER_DAY). */
    suspend fun countTicketsSince(uid: String, sinceMillis: Long): AppResult<Int> = safeCall {
        val snap = db.collection(Paths.TICKETS)
            .whereEqualTo("createdBy", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(MAX_PER_DAY.toLong())
            .get().await()
        snap.documents.count { doc ->
            val created = doc.getTimestamp("createdAt")?.toDate()?.time ?: Long.MAX_VALUE
            created >= sinceMillis
        }
    }

    /** Instant Critical emergency ticket (skips the stepper and the 5-per-day limit; SOS has its own cap). */
    suspend fun createSosTicket(
        hazard: String,
        note: String,
        categoryId: String,
        categoryName: String,
        subCategoryId: String,
        subCategoryName: String,
        blockId: String,
        blockName: String,
        floor: Int,
        roomId: String,
        roomNo: String,
        isCommonArea: Boolean,
        user: AppUser,
        sla: SlaSettings
    ): AppResult<CreatedTicket> {
        val desc = buildString {
            append("EMERGENCY SOS: $hazard.")
            if (note.isNotBlank()) append(" ${note.trim()}")
        }.take(500)
        val draft = TicketDraft(
            categoryId = categoryId,
            categoryName = categoryName,
            subCategoryId = subCategoryId,
            subCategoryName = subCategoryName,
            blockId = blockId,
            blockName = blockName,
            floor = floor,
            roomId = roomId,
            roomNo = roomNo,
            isCommonArea = isCommonArea,
            description = desc,
            photos = emptyList(),
            priority = Priority.CRITICAL,
            aiCategory = "SOS: $hazard",
            aiPriority = Priority.CRITICAL,
            aiConfidence = 1.0,
            aiReason = "Student pressed the Emergency SOS button.",
            isEmergency = true
        )
        return createTicket(draft, user, sla)
    }

    /** How many SOS tickets this student sent since [sinceMillis] (looks at the newest 10 tickets). */
    suspend fun countSosSince(uid: String, sinceMillis: Long): AppResult<Int> = safeCall {
        db.collection(Paths.TICKETS)
            .whereEqualTo("createdBy", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(10)
            .get().await()
            .toObjects(Ticket::class.java)
            .count {
                it.aiCategory.startsWith("SOS:") &&
                        (it.createdAt?.toDate()?.time ?: Long.MAX_VALUE) >= sinceMillis
            }
    }

    /** Recent photo hashes from this student's last 10 tickets (spam reuse guard). */
    suspend fun recentPhotoHashes(uid: String): AppResult<List<String>> = safeCall {
        db.collection(Paths.TICKETS)
            .whereEqualTo("createdBy", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(10)
            .get().await()
            .toObjects(Ticket::class.java)
            .flatMap { it.photoHashes }
    }

    // ---------------------------------------------------------------- observe

    fun observeMyTickets(uid: String): Flow<AppResult<List<Ticket>>> =
        callbackFlow<AppResult<List<Ticket>>> {
            val reg = db.collection(Paths.TICKETS)
                .whereEqualTo("createdBy", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(AppResult.Error(errorText(err), err))
                        return@addSnapshotListener
                    }
                    if (snap != null) {
                        trySend(
                            AppResult.Success(
                                snap.toObjects(Ticket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            )
                        )
                    }
                }
            awaitClose { reg.remove() }
        }

    fun observeTicket(ticketId: String): Flow<AppResult<Ticket?>> =
        callbackFlow<AppResult<Ticket?>> {
            val reg = db.collection(Paths.TICKETS).document(ticketId)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(AppResult.Error(errorText(err), err))
                        return@addSnapshotListener
                    }
                    if (snap != null) {
                        trySend(
                            AppResult.Success(
                                snap.toObject(Ticket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            )
                        )
                    }
                }
            awaitClose { reg.remove() }
        }

    fun observeTimeline(ticketId: String): Flow<AppResult<List<TimelineEntry>>> =
        callbackFlow<AppResult<List<TimelineEntry>>> {
            val reg = db.collection(Paths.TICKETS).document(ticketId).collection(Paths.TIMELINE)
                .orderBy("at")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(AppResult.Error(errorText(err), err))
                        return@addSnapshotListener
                    }
                    if (snap != null) {
                        trySend(
                            AppResult.Success(
                                snap.toObjects(
                                    TimelineEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                )
                            )
                        )
                    }
                }
            awaitClose { reg.remove() }
        }

    fun observeComments(ticketId: String): Flow<AppResult<List<TicketComment>>> =
        callbackFlow<AppResult<List<TicketComment>>> {
            val reg = db.collection(Paths.TICKETS).document(ticketId).collection(Paths.COMMENTS)
                .orderBy("at")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(AppResult.Error(errorText(err), err))
                        return@addSnapshotListener
                    }
                    if (snap != null) {
                        trySend(
                            AppResult.Success(
                                snap.toObjects(
                                    TicketComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                )
                            )
                        )
                    }
                }
            awaitClose { reg.remove() }
        }

    // ------------------------------------------------------------------ reads

    /** The closure PIN. Only the ticket owner and admins are allowed to read it (rules). */
    suspend fun getPin(ticketId: String): AppResult<String> = safeCall {
        db.collection(Paths.TICKETS).document(ticketId)
            .collection(Paths.PRIVATE).document(Paths.PIN_DOC)
            .get().await().getString("pin")
            ?: throw IllegalStateException("No code found.")
    }

    suspend fun getPhotoBytes(ticketId: String): AppResult<List<ByteArray>> = safeCall {
        db.collection(Paths.TICKETS).document(ticketId).collection(Paths.PHOTOS)
            .orderBy("order").get().await()
            .toObjects(TicketPhoto::class.java)
            .mapNotNull { it.data?.toBytes() }
    }

    // ----------------------------------------------------------------- actions

    suspend fun addComment(ticketId: String, user: AppUser, text: String): AppResult<Unit> = safeCall {
        db.collection(Paths.TICKETS).document(ticketId).collection(Paths.COMMENTS).add(
            mapOf(
                "byUid" to user.uid,
                "byName" to user.name,
                "role" to user.role,
                "text" to text.trim(),
                "at" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    suspend fun cancelTicket(ticketId: String, user: AppUser): AppResult<Unit> = safeCall {
        val ref = db.collection(Paths.TICKETS).document(ticketId)
        val batch = db.batch()
        batch.update(ref, mapOf("status" to TicketStatus.CANCELLED, "updatedAt" to FieldValue.serverTimestamp()))
        batch.set(ref.collection(Paths.TIMELINE).document(), timelineMap("Cancelled", user, "Cancelled by the student"))
        batch.commit().await()
        Unit
    }

    suspend fun editDescription(ticketId: String, user: AppUser, text: String): AppResult<Unit> = safeCall {
        val ref = db.collection(Paths.TICKETS).document(ticketId)
        val batch = db.batch()
        batch.update(ref, mapOf("description" to text.trim(), "updatedAt" to FieldValue.serverTimestamp()))
        batch.set(ref.collection(Paths.TIMELINE).document(), timelineMap("Edited", user, "Description updated"))
        batch.commit().await()
        Unit
    }

    /** Allowed by the rules only within 48 hours of closure. */
    suspend fun reopenTicket(ticketId: String, user: AppUser, reason: String): AppResult<Unit> = safeCall {
        val ref = db.collection(Paths.TICKETS).document(ticketId)
        val batch = db.batch()
        batch.update(
            ref,
            mapOf(
                "status" to TicketStatus.REOPENED,
                "reopenReason" to reason.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            ref.collection(Paths.TIMELINE).document(),
            timelineMap("Reopened", user, reason.trim())
        )
        batch.commit().await()
        Unit
    }
    // --------------------------------------------------------------- duplicates

    /** Open tickets in the same block + floor, in one of [categoryIds], created in the last 7 days. */
    suspend fun findSimilarOpen(
        blockId: String, floor: Int, categoryIds: Set<String>
    ): AppResult<List<Ticket>> = safeCall {
        val since = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        val all = coroutineScope {
            TicketStatus.OPEN.map { status ->
                async {
                    db.collection(Paths.TICKETS)
                        .whereEqualTo("blockId", blockId)
                        .whereEqualTo("floor", floor)
                        .whereEqualTo("status", status)
                        .get().await()
                        .toObjects(Ticket::class.java)
                }
            }.awaitAll().flatten()
        }
        all.filter {
            it.categoryId in categoryIds &&
                    (it.createdAt?.toDate()?.time ?: Long.MAX_VALUE) >= since
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    /** "Me too": joins another student's open ticket. The rules allow exactly +1 and only once per student. */
    suspend fun addMeToo(ticketId: String, uid: String): AppResult<Unit> = safeCall {
        db.collection(Paths.TICKETS).document(ticketId).update(
            mapOf(
                "affectedCount" to FieldValue.increment(1),
                "reporters" to FieldValue.arrayUnion(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    // ------------------------------------------------------------------ feedback

    /** Rating + feedback document + timeline entry + technician notification, in one batch. */
    suspend fun submitFeedback(
        t: Ticket, user: AppUser, rating: Int, tags: List<String>, comment: String, fixed: Boolean
    ): AppResult<Unit> = safeCall {
        require(rating in 1..5) { "Choose 1 to 5 stars." }
        val ref = db.collection(Paths.TICKETS).document(t.id)
        val b = db.batch()
        b.update(ref, mapOf("rating" to rating, "updatedAt" to FieldValue.serverTimestamp()))
        b.set(
            ref.collection(Paths.FEEDBACK).document(Paths.FEEDBACK_DOC),
            mapOf(
                "rating" to rating,
                "tags" to tags,
                "comment" to comment.trim(),
                "fixed" to fixed,
                "at" to FieldValue.serverTimestamp()
            )
        )
        b.set(
            ref.collection(Paths.TIMELINE).document(),
            timelineMap("Rated", user, "$rating of 5" + if (fixed) "" else " (not fixed)")
        )
        t.assignedTo?.let { techUid ->
            b.set(
                db.collection(Paths.NOTIFICATIONS).document(techUid).collection(Paths.ITEMS).document(),
                mapOf(
                    "title" to "New rating",
                    "body" to "${t.ticketNo} was rated $rating/5.",
                    "type" to "rating",
                    "ticketId" to t.id,
                    "read" to false,
                    "at" to FieldValue.serverTimestamp()
                )
            )
        }
        b.commit().await()
        Unit
    }

    suspend fun getFeedback(ticketId: String): AppResult<TicketFeedback?> = safeCall {
        db.collection(Paths.TICKETS).document(ticketId)
            .collection(Paths.FEEDBACK).document(Paths.FEEDBACK_DOC)
            .get().await()
            .toObject(TicketFeedback::class.java)
    }

    // ------------------------------------------------------------------ errors

    private fun errorText(e: Exception): String =
        if (e is FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "No internet connection. Please connect and try again."
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Permission denied by the server. Make sure the latest Firestore rules are published."
                else -> e.message ?: "Server error (${e.code.name})."
            }
        } else {
            e.message ?: "Something went wrong."
        }


}