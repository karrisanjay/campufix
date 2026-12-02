package com.example.campusfix.data.repo

import com.example.campusfix.data.model.AuditLog
import com.example.campusfix.data.model.Paths
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.safeCall
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Role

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

    /** Master: everything. Admin: only their own actions. */
    suspend fun latest(admin: AppUser, limit: Long = 100): AppResult<List<AuditLog>> = safeCall {
        val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        if (admin.role == Role.MASTER) {
            db.collection(Paths.AUDIT_LOGS).orderBy("at", Query.Direction.DESCENDING).limit(limit).get().await()
                .toObjects(AuditLog::class.java, est)
        } else {
            db.collection(Paths.AUDIT_LOGS).whereEqualTo("byUid", admin.uid).limit(limit).get().await()
                .toObjects(AuditLog::class.java, est)
                .sortedByDescending { it.at?.toDate()?.time ?: 0L }
        }
    }
}