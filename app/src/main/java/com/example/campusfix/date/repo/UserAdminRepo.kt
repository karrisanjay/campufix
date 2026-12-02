package com.example.campusfix.data.repo

import android.content.Context
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Paths
import com.example.campusfix.data.model.Role
import com.example.campusfix.domain.AdminScope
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
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

data class NewTechnician(
    val loginId: String,
    val name: String,
    val phone: String,
    val employeeId: String,
    val skills: List<String>
)

data class NewAdmin(
    val loginId: String,
    val name: String,
    val phone: String,
    val designation: String,
    val blockIds: List<String>
)

data class CreatedAccount(val loginId: String, val tempPassword: String)

/** User management. Creating admins and technicians is allowed by the rules for the master only. */
class UserAdminRepo(
    private val appContext: Context,
    private val db: FirebaseFirestore,
    private val audit: AuditRepo
) {

    // ------------------------------------------------------------------ reads

    suspend fun getUsers(role: String, limit: Long = 300): AppResult<List<AppUser>> = safeCall {
        db.collection(Paths.USERS).whereEqualTo("role", role).limit(limit).get().await()
            .toObjects(AppUser::class.java)
            .sortedBy { it.name.lowercase() }
    }

    /** Master: every student. Admin: students of the assigned blocks (one query per block). */
    suspend fun getStudents(scope: AdminScope, limit: Long = 500): AppResult<List<AppUser>> = safeCall {
        val col = db.collection(Paths.USERS)
        val queries: List<Query> =
            if (scope.isMaster) listOf(col.whereEqualTo("role", Role.STUDENT).limit(limit))
            else scope.blockIds.map { col.whereEqualTo("role", Role.STUDENT).whereEqualTo("blockId", it).limit(limit) }
        queries.flatMap { it.get().await().toObjects(AppUser::class.java) }
            .distinctBy { it.uid }
            .sortedBy { it.name.lowercase() }
    }

    suspend fun getUser(uid: String): AppResult<AppUser> = safeCall {
        db.collection(Paths.USERS).document(uid).get().await().toObject(AppUser::class.java)
            ?: throw IllegalStateException("User not found.")
    }

    // ----------------------------------------------------------------- updates

    suspend fun setActive(uid: String, active: Boolean): AppResult<Unit> = safeCall {
        db.collection(Paths.USERS).document(uid).update("isActive", active).await()
        audit.log(if (active) "user.activate" else "user.deactivate", "users/$uid")
    }

    /** Issues an official warning. At 3 warnings the account is deactivated automatically. */
    suspend fun warnStudent(uid: String, reason: String, currentWarnings: Int): AppResult<Boolean> = safeCall {
        val next = currentWarnings + 1
        val autoBan = next >= 3
        val batch = db.batch()
        val userRef = db.collection(Paths.USERS).document(uid)
        val updates = mutableMapOf<String, Any>("warningCount" to next, "lastWarning" to reason.trim())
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

    /** Master only: change an admin's details and the blocks they manage. */
    suspend fun updateAdmin(
        uid: String, name: String, phone: String, designation: String, blockIds: List<String>
    ): AppResult<Unit> = safeCall {
        require(name.trim().length >= 2) { "Enter the admin's name." }
        db.collection(Paths.USERS).document(uid).update(
            mapOf(
                "name" to name.trim(),
                "phone" to phone.trim(),
                "designation" to designation.trim(),
                "blockIds" to blockIds
            )
        ).await()
        audit.log("admin.update", "users/$uid", after = "blocks: ${blockIds.joinToString()}")
    }

    // ---------------------------------------------------------- account creation

    suspend fun createTechnician(t: NewTechnician): AppResult<CreatedAccount> {
        val result = createAccount(t.loginId) { email, loginId ->
            hashMapOf<String, Any>(
                "regNo" to loginId,
                "name" to t.name.trim(),
                "email" to email,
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
        }
        if (result is AppResult.Success) audit.log("technician.create", "users/${result.data.loginId}", after = result.data.loginId)
        return result
    }

    suspend fun createAdmin(a: NewAdmin): AppResult<CreatedAccount> {
        if (a.name.trim().length < 2) return AppResult.Error("Enter the admin's name.")
        if (a.blockIds.isEmpty()) return AppResult.Error("Assign at least one block.")
        val result = createAccount(a.loginId) { email, loginId ->
            hashMapOf<String, Any>(
                "regNo" to loginId,
                "name" to a.name.trim(),
                "email" to email,
                "phone" to a.phone.trim(),
                "role" to Role.ADMIN,
                "isActive" to true,
                "mustChangePassword" to true,
                "photoUrl" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "designation" to a.designation.trim(),
                "blockIds" to a.blockIds
            )
        }
        if (result is AppResult.Success) {
            audit.log("admin.create", "users/${result.data.loginId}", after = "blocks: ${a.blockIds.joinToString()}")
        }
        return result
    }

    /**
     * Creates the Auth login on a SECOND FirebaseApp instance (so the master stays logged in)
     * and writes the Firestore profile with the master's own session.
     */
    private suspend fun createAccount(
        loginIdRaw: String,
        buildProfile: (email: String, loginId: String) -> Map<String, Any>
    ): AppResult<CreatedAccount> {
        val loginId = RegNoMapper.normalize(loginIdRaw)
        if (!RegNoMapper.isValid(loginId)) {
            return AppResult.Error("Login ID must be 4-20 letters or digits.")
        }
        val tempPassword = PasswordGenerator.generate()
        val secondaryAuth = FirebaseAuth.getInstance(secondaryApp())
        var created: FirebaseUser? = null
        return try {
            val email = RegNoMapper.toEmail(loginId)
            val result = secondaryAuth.createUserWithEmailAndPassword(email, tempPassword).await()
            val fbUser = result.user ?: return AppResult.Error("Could not create the login.")
            created = fbUser
            db.collection(Paths.USERS).document(fbUser.uid).set(buildProfile(email, loginId)).await()
            AppResult.Success(CreatedAccount(loginId, tempPassword))
        } catch (e: Exception) {
            runCatching { created?.delete()?.await() }      // roll back the Auth account
            AppResult.Error(friendlyError(e), e)
        } finally {
            secondaryAuth.signOut()
        }
    }

    private fun secondaryApp(): FirebaseApp =
        try {
            FirebaseApp.getInstance(SECONDARY)
        } catch (e: IllegalStateException) {
            FirebaseApp.initializeApp(appContext, FirebaseApp.getInstance().options, SECONDARY)
        }

    private fun friendlyError(e: Exception): String = when (e) {
        is FirebaseAuthUserCollisionException -> "That login ID is already in use. Choose a different one."
        is FirebaseNetworkException -> "No internet connection."
        is FirebaseFirestoreException ->
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
                "Permission denied. Only the master can create admin and technician accounts."
            else "Server error (${e.code.name})."
        else -> e.message ?: "Something went wrong."
    }

    private companion object {
        const val SECONDARY = "secondary"
    }
}