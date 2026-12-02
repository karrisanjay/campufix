package com.example.campusfix.data.repo

import com.example.campusfix.data.model.Announcement
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Paths
import com.example.campusfix.data.model.Role
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.safeCall
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.util.Date

class AnnouncementRepo(
    private val db: FirebaseFirestore,
    private val audit: AuditRepo
) {
    private fun latest() = db.collection(Paths.ANNOUNCEMENTS)
        .orderBy("at", Query.Direction.DESCENDING).limit(40).get()

    /** Not expired, and meant for this user's block (admins and technicians see everything). */
    suspend fun getFor(user: AppUser): AppResult<List<Announcement>> = safeCall {
        val now = System.currentTimeMillis()
        latest().await()
            .toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { a ->
                (a.expiresAt?.toDate()?.time ?: Long.MAX_VALUE) > now &&
                        (user.role != Role.STUDENT || a.blockIds.isEmpty() || user.blockId in a.blockIds)
            }
    }

    suspend fun getAll(admin: AppUser): AppResult<List<Announcement>> = safeCall {
        if (admin.role == Role.MASTER) {
            latest().await()
                .toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else {
            db.collection(Paths.ANNOUNCEMENTS).whereEqualTo("byUid", admin.uid).get().await()
                .toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.at?.toDate()?.time ?: 0L }
        }
    }

    suspend fun create(
        admin: AppUser, title: String, body: String, type: String, blockId: String?, hours: Int
    ): AppResult<Unit> = safeCall {
        require(title.trim().length >= 3) { "Enter a title." }
        require(body.trim().length >= 5) { "Write the message." }
        require(hours in 1..720) { "Duration must be 1 to 720 hours." }
        if (admin.role != Role.MASTER) {
            require(blockId != null && blockId in admin.blockIds) { "Choose one of your own blocks." }
        }
        val ref = db.collection(Paths.ANNOUNCEMENTS).document()
        ref.set(
            mapOf(
                "title" to title.trim(),
                "body" to body.trim(),
                "type" to type,
                "blockIds" to listOfNotNull(blockId),
                "expiresAt" to Timestamp(Date(System.currentTimeMillis() + hours * 3_600_000L)),
                "byUid" to admin.uid,
                "at" to FieldValue.serverTimestamp()
            )
        ).await()
        audit.log("announcement.create", "announcements/${ref.id}", after = title.trim())
    }

    suspend fun delete(id: String): AppResult<Unit> = safeCall {
        db.collection(Paths.ANNOUNCEMENTS).document(id).delete().await()
        audit.log("announcement.delete", "announcements/$id")
    }
}