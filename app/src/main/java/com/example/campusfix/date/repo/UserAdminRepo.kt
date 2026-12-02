package com.example.campusfix.data.repo

import android.content.Context
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Paths
import com.example.campusfix.data.model.Role
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.PasswordGenerator
import com.example.campusfix.util.RegNoMapper
import com.example.campusfix.util.safeCall
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await

data class NewTechnician(
    val loginId: String,
    val name: String,
    val phone: String,
    val employeeId: String,
    val skills: List<String>
)

data class CreatedAccount(val loginId: String, val tempPassword: String)

class UserAdminRepo(
    private val appContext: Context,
    private val db: FirebaseFirestore,
    private val audit: AuditRepo
) {

    suspend fun getUsers(role: String, limit: Long = 300): AppResult<List<AppUser>> = safeCall {
        db.collection(Paths.USERS).whereEqualTo("role", role).limit(limit).get().await()
            .toObjects(AppUser::class.java)
            .sortedBy { it.name.lowercase() }
    }

    suspend fun setActive(uid: String, active: Boolean): AppResult<Unit> = safeCall {
        db.collection(Paths.USERS).document(uid).update("isActive", active).await()
        audit.log(if (active) "user.activate" else "user.deactivate", "users/$uid")
    }

    /** Issues an official spam/abuse warning. At 3 warnings, automatically deactivates the account. */
    suspend fun warnStudent(uid: String, reason: String, currentWarnings: Int): AppResult<Boolean> = safeCall {
        val next = currentWarnings + 1
        val autoBan = next >= 3
        val batch = db.batch()
        val userRef = db.collection(Paths.USERS).document(uid)
        val updates = mutableMapOf<String, Any>(
            "warningCount" to next,
            "lastWarning" to reason.trim()
        )
        if (autoBan) updates["isActive"] = false
        batch.update(userRef, updates)
        batch.set(
            db.collection(Paths.NOTIFICATIONS).document(uid).collection(Paths.ITEMS).document(),
            mapOf(
                "title" to if (autoBan) "Account deactivated (3 warnings)" else "Warning from hostel office ($next/3)",
                "body" to reason.trim(),
                "type" to "warning",
                "ticketId" to "",
                "read" to false,
                "at" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        audit.log(if (autoBan) "user.auto_ban" else "user.warn", "users/$uid", after = "$next: ${reason.trim()}")
        autoBan
    }

    suspend fun updateTechnician(
        uid: String, name: String, phone: String, employeeId: String, skills: List<String>
    ): AppResult<Unit> = safeCall {
        require(name.trim().length >= 2) { "Enter the technician's name." }
        db.collection(Paths.USERS).document(uid).update(
            mapOf(
                "name" to name.trim(),
                "phone" to phone.trim(),
                "employeeId" to employeeId.trim(),
                "skills" to skills
            )
        ).await()
        audit.log("technician.update", "users/$uid", after = name.trim())
    }

    /**
     * Creates a technician login without Cloud Functions.
     * The Auth account is created on a SECOND FirebaseApp instance so the admin stays logged in.
     * The Firestore profile is written with the admin's own session.
     */
    suspend fun createTechnician(t: NewTechnician): AppResult<CreatedAccount> {
        val loginId = RegNoMapper.normalize(t.loginId)
        val tempPassword = PasswordGenerator.generate()
        val secondaryAuth = FirebaseAuth.getInstance(secondaryApp())
        var created: FirebaseUser? = null
        return try {
            val result = secondaryAuth
                .createUserWithEmailAndPassword(RegNoMapper.toEmail(loginId), tempPassword)
                .await()
            val fbUser = result.user ?: return AppResult.Error("Could not create the login.")
            created = fbUser

            val data = hashMapOf<String, Any>(
                "regNo" to loginId,
                "name" to t.name.trim(),
                "email" to RegNoMapper.toEmail(loginId),
                "phone" to t.phone.trim(),
                "role" to Role.TECHNICIAN,
                "isActive" to true,
                "mustChangePassword" to true,
                "photoUrl" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "skills" to t.skills,
                "isAvailable" to true,
                "employeeId" to t.employeeId.trim(),
                "ratingAvg" to 0.0,
                "ratingCount" to 0,
                "resolvedCount" to 0
            )
            db.collection(Paths.USERS).document(fbUser.uid).set(data).await()
            audit.log("technician.create", "users/${fbUser.uid}", after = loginId)
            AppResult.Success(CreatedAccount(loginId, tempPassword))
        } catch (e: Exception) {
            runCatching { created?.delete()?.await() }
            AppResult.Error(friendlyError(e), e)
        } finally {
            secondaryAuth.signOut()
        }
    }

    suspend fun updateStudentRoom(
        uid: String, blockId: String, blockName: String, roomNo: String
    ): AppResult<Unit> = safeCall {
        db.collection(Paths.USERS).document(uid).update(
            mapOf(
                "blockId" to blockId,
                "blockName" to blockName,
                "roomNo" to roomNo.trim(),
                "residencyType" to if (blockId.isBlank()) "day_scholar" else "hostel"
            )
        ).await()
        audit.log("student.room", "users/$uid", after = "$blockName ${roomNo.trim()}")
    }

    suspend fun getUser(uid: String): AppResult<AppUser> = safeCall {
        db.collection(Paths.USERS).document(uid).get().await().toObject(AppUser::class.java)
            ?: throw IllegalStateException("User not found.")
    }

    private fun secondaryApp(): FirebaseApp =
        try {
            FirebaseApp.getInstance(SECONDARY)
        } catch (e: IllegalStateException) {
            FirebaseApp.initializeApp(appContext, FirebaseApp.getInstance().options, SECONDARY)
        }

    private fun friendlyError(e: Exception): String = when (e) {
        is FirebaseAuthUserCollisionException ->
            "That login ID is already in use. Choose a different one."
        is FirebaseNetworkException -> "No internet connection."
        is FirebaseFirestoreException -> "Server error (${e.code.name}). Check that you are logged in as admin."
        else -> e.message ?: "Something went wrong."
    }

    private companion object {
        const val SECONDARY = "secondary"
    }
}