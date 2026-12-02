package com.example.campusfix.data.repo

import com.example.campusfix.data.model.AppNotification
import com.example.campusfix.data.model.Paths
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.safeCall
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Spark-safe notifications stored at notifications/{uid}/items. */
class NotificationRepo(private val db: FirebaseFirestore) {

    private fun itemsRef(uid: String) =
        db.collection(Paths.NOTIFICATIONS).document(uid).collection(Paths.ITEMS)

    fun addTo(batch: WriteBatch, toUid: String, title: String, body: String, type: String, ticketId: String) {
        if (toUid.isBlank()) return
        batch.set(
            itemsRef(toUid).document(),
            mapOf(
                "title" to title,
                "body" to body,
                "type" to type,
                "ticketId" to ticketId,
                "read" to false,
                "at" to FieldValue.serverTimestamp()
            )
        )
    }

    /** Live stream of newest 50 notifications for [uid]. */
    fun observeFor(uid: String): Flow<AppResult<List<AppNotification>>> = callbackFlow {
        val reg = itemsRef(uid)
            .orderBy("at", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(AppResult.Error(err.message ?: "Could not load notifications", err))
                    return@addSnapshotListener
                }
                if (snap != null) {
                    trySend(
                        AppResult.Success(
                            snap.toObjects(
                                AppNotification::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        )
                    )
                }
            }
        awaitClose { reg.remove() }
    }

    suspend fun markRead(uid: String, id: String): AppResult<Unit> = safeCall {
        itemsRef(uid).document(id).update("read", true).await()
        Unit
    }

    suspend fun markAllRead(uid: String, ids: List<String>): AppResult<Unit> = safeCall {
        if (ids.isEmpty()) return@safeCall
        val batch = db.batch()
        ids.take(400).forEach { id -> batch.update(itemsRef(uid).document(id), "read", true) }
        batch.commit().await()
        Unit
    }

    suspend fun delete(uid: String, id: String): AppResult<Unit> = safeCall {
        itemsRef(uid).document(id).delete().await()
        Unit
    }
}