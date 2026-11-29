package com.example.campusfix.data.repo

import com.example.campusfix.data.model.Paths
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class AuditRepo(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) {
    /** Fire-and-forget: a failed log entry never blocks the real action. */
    fun log(action: String, targetPath: String, before: String = "", after: String = "") {
        val uid = auth.currentUser?.uid ?: return
        db.collection(Paths.AUDIT_LOGS).add(
            mapOf(
                "action" to action,
                "byUid" to uid,
                "targetPath" to targetPath,
                "before" to before,
                "after" to after,
                "at" to FieldValue.serverTimestamp()
            )
        )
    }
}