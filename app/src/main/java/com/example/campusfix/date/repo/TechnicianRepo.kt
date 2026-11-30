package com.example.campusfix.data.repo

import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Paths
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.model.TicketStatus
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.safeCall
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class TechnicianRepo(
    private val db: FirebaseFirestore,
    private val notes: NotificationRepo
) {

    /** All tickets assigned to this technician (live). */
    fun observeAssigned(uid: String): Flow<AppResult<List<Ticket>>> =
        callbackFlow<AppResult<List<Ticket>>> {
            val reg = db.collection(Paths.TICKETS)
                .whereEqualTo("assignedTo", uid)
                .limit(300)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(AppResult.Error(err.message ?: "Could not load tasks", err))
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

    suspend fun setAvailable(uid: String, available: Boolean): AppResult<Unit> = safeCall {
        db.collection(Paths.USERS).document(uid).update("isAvailable", available).await()
        Unit
    }

    private fun ref(id: String): DocumentReference = db.collection(Paths.TICKETS).document(id)

    private fun timeline(action: String, tech: AppUser, note: String): Map<String, Any> = mapOf(
        "action" to action,
        "byUid" to tech.uid,
        "byName" to tech.name,
        "note" to note,
        "at" to FieldValue.serverTimestamp()
    )

    /** Assigned / Reopened / On Hold -> In Progress. */
    suspend fun start(t: Ticket, tech: AppUser): AppResult<Unit> = safeCall {
        val b = db.batch()
        b.update(ref(t.id), mapOf("status" to TicketStatus.IN_PROGRESS, "updatedAt" to FieldValue.serverTimestamp()))
        b.set(ref(t.id).collection(Paths.TIMELINE).document(), timeline("In Progress", tech, "${tech.name} started work"))
        notes.addTo(b, t.createdBy, "Work started", "${tech.name} started working on ${t.ticketNo}.", "progress", t.id)
        b.commit().await()
        Unit
    }

    /** In Progress -> On Hold (waiting for material, vendor, access...). */
    suspend fun hold(t: Ticket, tech: AppUser, reason: String): AppResult<Unit> = safeCall {
        val b = db.batch()
        b.update(
            ref(t.id),
            mapOf(
                "status" to TicketStatus.ON_HOLD,
                "holdReason" to reason.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        b.set(ref(t.id).collection(Paths.TIMELINE).document(), timeline("On Hold", tech, reason.trim()))
        notes.addTo(b, t.createdBy, "Work paused", "${t.ticketNo}: ${reason.trim()}", "hold", t.id)
        b.commit().await()
        Unit
    }

    /** A progress note. Saved as a timeline entry (technicians cannot edit the ticket document freely). */
    suspend fun addUpdate(t: Ticket, tech: AppUser, note: String): AppResult<Unit> = safeCall {
        ref(t.id).collection(Paths.TIMELINE).add(timeline("Update", tech, note.trim())).await()
        Unit
    }

    /** In Progress -> Resolved: work is done but the student's code was not entered. Admin closes with override. */
    suspend fun finishWithoutCode(t: Ticket, tech: AppUser, note: String): AppResult<Unit> = safeCall {
        val b = db.batch()
        b.update(
            ref(t.id),
            mapOf(
                "status" to TicketStatus.RESOLVED,
                "resolvedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        b.set(
            ref(t.id).collection(Paths.TIMELINE).document(),
            timeline("Resolved", tech, note.trim().ifBlank { "Work finished. Waiting for the student's code." })
        )
        notes.addTo(
            b, t.createdBy, "Work finished",
            "${t.ticketNo}: the technician finished. Share your code to close the ticket.", "resolved", t.id
        )
        b.commit().await()
        Unit
    }

    /**
     * In Progress / Resolved -> Closed. The server rules accept this only when [pin] matches the student's code.
     * A rejected write is reported as "wrong code".
     */
    suspend fun closeWithCode(t: Ticket, tech: AppUser, pin: String): AppResult<Unit> {
        return try {
            val data = mutableMapOf<String, Any>(
                "status" to TicketStatus.CLOSED,
                "enteredPin" to pin,
                "closedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (t.resolvedAt == null) data["resolvedAt"] = FieldValue.serverTimestamp()

            val b = db.batch()
            b.update(ref(t.id), data)
            b.set(
                ref(t.id).collection(Paths.TIMELINE).document(),
                timeline("Closed", tech, "Verified with the student's code")
            )
            notes.addTo(
                b, t.createdBy, "Ticket closed",
                "${t.ticketNo} was closed. Please rate the work.", "closed", t.id
            )
            b.commit().await()
            AppResult.Success(Unit)
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                AppResult.Error("Wrong code. Ask the student to check the code on their ticket page.", e)
            } else {
                AppResult.Error(e.message ?: "Could not close the ticket.", e)
            }
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Could not close the ticket.", e)
        }
    }

    /** kind = "before" or "after". */
    suspend fun addPhoto(t: Ticket, tech: AppUser, bytes: ByteArray, kind: String): AppResult<Unit> = safeCall {
        val b = db.batch()
        b.set(
            ref(t.id).collection(Paths.PHOTOS).document(),
            mapOf(
                "data" to Blob.fromBytes(bytes),
                "kind" to kind,
                "order" to (System.currentTimeMillis() / 1000).toInt(),
                "byUid" to tech.uid,
                "at" to FieldValue.serverTimestamp()
            )
        )
        b.set(ref(t.id).collection(Paths.TIMELINE).document(), timeline("Photo added", tech, "$kind photo"))
        b.commit().await()
        Unit
    }
}