package com.example.campusfix.data.repo

import com.example.campusfix.data.model.Paths
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.WriteBatch

/** No Cloud Functions, so the app writes in-app notifications itself. The notification centre UI comes in Phase 12. */
class NotificationRepo(private val db: FirebaseFirestore) {

    fun addTo(batch: WriteBatch, toUid: String, title: String, body: String, type: String, ticketId: String) {
        if (toUid.isBlank()) return
        batch.set(
            db.collection(Paths.NOTIFICATIONS).document(toUid).collection(Paths.ITEMS).document(),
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
}