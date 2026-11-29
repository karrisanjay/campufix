package com.example.campusfix.data.repo

import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Paths
import com.example.campusfix.data.model.Role
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.RegNoMapper
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await

data class RegisterForm(
    val regNo: String,
    val name: String,
    val phone: String,
    val password: String,
    val residencyType: String,
    val blockId: String,
    val blockName: String,
    val roomNo: String
)

class AuthRepo(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) {

    val currentUid: String? get() = auth.currentUser?.uid

    /** Reg no + password. Returns the profile; signs out again if the profile is missing. */
    suspend fun login(regNo: String, password: String): AppResult<AppUser> {
        return try {
            val result = auth
                .signInWithEmailAndPassword(RegNoMapper.toEmail(regNo), password)
                .await()
            val uid = result.user?.uid ?: return AppResult.Error("Login failed. Please try again.")
            val profile = loadProfile(uid)
            if (profile is AppResult.Error) auth.signOut()
            profile
        } catch (e: Exception) {
            AppResult.Error(friendlyError(e), e)
        }
    }

    /** Self-registration. Always creates role = student. */
    suspend fun registerStudent(form: RegisterForm): AppResult<AppUser> {
        val regNo = RegNoMapper.normalize(form.regNo)
        val email = RegNoMapper.toEmail(regNo)
        return try {
            val result = auth.createUserWithEmailAndPassword(email, form.password).await()
            val fbUser = result.user ?: return AppResult.Error("Registration failed. Please try again.")

            val data = hashMapOf<String, Any>(
                "regNo" to regNo,
                "name" to form.name.trim(),
                "email" to email,
                "phone" to form.phone.trim(),
                "role" to Role.STUDENT,
                "isActive" to true,
                "mustChangePassword" to false,
                "photoUrl" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "residencyType" to form.residencyType,
                "blockId" to form.blockId,
                "blockName" to form.blockName,
                "roomNo" to form.roomNo.trim()
            )
            try {
                db.collection(Paths.USERS).document(fbUser.uid).set(data).await()
            } catch (e: Exception) {
                // Do not leave an Auth account without a profile.
                runCatching { fbUser.delete().await() }
                throw e
            }
            loadProfile(fbUser.uid)
        } catch (e: Exception) {
            AppResult.Error(friendlyError(e), e)
        }
    }

    suspend fun loadProfile(uid: String): AppResult<AppUser> {
        return try {
            val snap = db.collection(Paths.USERS).document(uid).get().await()
            val user = snap.toObject(AppUser::class.java)
            if (user == null) {
                AppResult.Error("Your profile was not found. Please contact the hostel office.")
            } else {
                AppResult.Success(user)
            }
        } catch (e: Exception) {
            AppResult.Error(friendlyError(e), e)
        }
    }

    /** Re-authenticates, changes the password and clears the mustChangePassword flag. */
    suspend fun changePassword(current: String, new: String): AppResult<Unit> {
        return try {
            val user = auth.currentUser ?: return AppResult.Error("You are not signed in.")
            val email = user.email ?: return AppResult.Error("Account has no email.")
            user.reauthenticate(EmailAuthProvider.getCredential(email, current)).await()
            user.updatePassword(new).await()
            db.collection(Paths.USERS).document(user.uid).update("mustChangePassword", false).await()
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(friendlyError(e), e)
        }
    }

    fun logout() {
        auth.signOut()
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is FirebaseNetworkException -> "No internet connection. Check your network and try again."
        is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a few minutes."
        is FirebaseAuthUserCollisionException ->
            "This registration number is already registered. Please log in instead."
        is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters."
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException -> "Wrong registration number or password."
        is FirebaseFirestoreException ->
            "Server error (${e.code.name}). If this says PERMISSION_DENIED, the Firestore rules are not published."
        else -> e.message ?: "Something went wrong. Please try again."
    }
}