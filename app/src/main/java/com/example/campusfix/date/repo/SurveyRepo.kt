package com.example.campusfix.data.repo

import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Paths
import com.example.campusfix.data.model.Survey
import com.example.campusfix.data.model.SurveyQuestion
import com.example.campusfix.data.model.SurveyResponse
import com.example.campusfix.data.model.SurveyStatus
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.safeCall
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.tasks.await
import java.util.Date
import com.example.campusfix.data.model.Role
import com.example.campusfix.domain.AdminScope

data class SurveyInput(
    val title: String,
    val description: String,
    val audience: String,            // "all" or "block"
    val blockIds: List<String>,
    val anonymous: Boolean,
    val questions: List<SurveyQuestion>,
    val endAfterDays: Int?
)

data class OfficeFeedback(
    @DocumentId val id: String = "",
    val createdByName: String = "",
    val regNo: String = "",
    val blockName: String = "",
    val text: String = "",
    @ServerTimestamp val at: Timestamp? = null
)

class SurveyRepo(
    private val db: FirebaseFirestore,
    private val audit: AuditRepo
) {
    private val surveys get() = db.collection(Paths.SURVEYS)
    private val ESTIMATE = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun questionMaps(qs: List<SurveyQuestion>): List<Map<String, Any>> = qs.map {
        mapOf("id" to it.id, "type" to it.type, "text" to it.text, "options" to it.options, "required" to it.required)
    }

    // ------------------------------------------------------------------ admin

    /** Master: every survey. Admin: only the surveys that admin created. */
    suspend fun getAll(admin: AppUser): AppResult<List<Survey>> = safeCall {
        if (admin.role == Role.MASTER) {
            surveys.orderBy("createdAt", Query.Direction.DESCENDING).get().await()
                .toObjects(Survey::class.java, ESTIMATE)
        } else {
            surveys.whereEqualTo("createdBy", admin.uid).get().await()
                .toObjects(Survey::class.java, ESTIMATE)
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
    }

    suspend fun getSurvey(id: String): AppResult<Survey> = safeCall {
        surveys.document(id).get().await().toObject(Survey::class.java, ESTIMATE)
            ?: throw IllegalStateException("Survey not found.")
    }

    suspend fun create(input: SurveyInput, publish: Boolean, admin: AppUser): AppResult<String> = safeCall {
        require(input.title.trim().length >= 3) { "Enter a survey title." }
        require(input.questions.isNotEmpty()) { "Add at least one question." }
        if (admin.role != Role.MASTER) {
            require(input.audience == "block") { "Admins can run surveys only for their own blocks." }
            require(input.blockIds.all { it in admin.blockIds }) { "You can only choose blocks assigned to you." }
        }
        require(input.audience != "block" || input.blockIds.isNotEmpty()) { "Choose at least one block." }
        val now = System.currentTimeMillis()
        val ref = surveys.document()
        ref.set(
            mapOf(
                "title" to input.title.trim(),
                "description" to input.description.trim(),
                "audience" to input.audience,
                "blockIds" to input.blockIds,
                "anonymous" to input.anonymous,
                "questions" to questionMaps(input.questions),
                "status" to if (publish) SurveyStatus.ACTIVE else SurveyStatus.DRAFT,
                "startAt" to if (publish) Timestamp(Date(now)) else null,
                "endAt" to if (publish && input.endAfterDays != null)
                    Timestamp(Date(now + input.endAfterDays * 86_400_000L)) else null,
                "createdBy" to admin.uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        audit.log("survey.create", "surveys/${ref.id}", after = input.title.trim())
        ref.id
    }

    suspend fun setStatus(id: String, status: String): AppResult<Unit> = safeCall {
        val data = mutableMapOf<String, Any>("status" to status)
        if (status == SurveyStatus.ACTIVE) data["startAt"] = Timestamp.now()
        surveys.document(id).update(data).await()
        audit.log("survey.$status", "surveys/$id")
    }

    suspend fun duplicate(s: Survey, admin: AppUser): AppResult<String> = safeCall {
        val ref = surveys.document()
        ref.set(
            mapOf(
                "title" to "Copy of ${s.title}",
                "description" to s.description,
                "audience" to s.audience,
                "blockIds" to s.blockIds,
                "anonymous" to s.anonymous,
                "questions" to questionMaps(s.questions),
                "status" to SurveyStatus.DRAFT,
                "startAt" to null,
                "endAt" to null,
                "createdBy" to admin.uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        audit.log("survey.duplicate", "surveys/${ref.id}", after = s.title)
        ref.id
    }

    suspend fun delete(id: String): AppResult<Unit> = safeCall {
        surveys.document(id).delete().await()
        audit.log("survey.delete", "surveys/$id")
    }

    suspend fun getResponses(id: String): AppResult<List<SurveyResponse>> = safeCall {
        surveys.document(id).collection(Paths.RESPONSES).get().await()
            .toObjects(SurveyResponse::class.java, ESTIMATE)
    }

    /** Master: all feedback. Admin: feedback sent by students of the assigned blocks. */
    suspend fun getOfficeFeedback(scope: AdminScope, limit: Long = 100): AppResult<List<OfficeFeedback>> = safeCall {
        val col = db.collection(OFFICE_FEEDBACK)
        val all = if (scope.isMaster) {
            col.orderBy("at", Query.Direction.DESCENDING).limit(limit).get().await()
                .toObjects(OfficeFeedback::class.java, ESTIMATE)
        } else {
            scope.blockIds.flatMap { b ->
                col.whereEqualTo("blockId", b).limit(limit).get().await()
                    .toObjects(OfficeFeedback::class.java, ESTIMATE)
            }
        }
        all.sortedByDescending { it.at?.toDate()?.time ?: 0L }.take(limit.toInt())
    }

    // ---------------------------------------------------------------- student

    /** Active surveys for this student (audience and date window checked here). */
    suspend fun getActiveFor(user: AppUser): AppResult<List<Survey>> = safeCall {
        val now = System.currentTimeMillis()
        surveys.whereEqualTo("status", SurveyStatus.ACTIVE).get().await()
            .toObjects(Survey::class.java, ESTIMATE)
            .filter { s ->
                (s.audience == "all" || user.blockId in s.blockIds) &&
                        (s.startAt?.toDate()?.time ?: 0L) <= now &&
                        (s.endAt?.toDate()?.time ?: Long.MAX_VALUE) >= now
            }
    }

    suspend fun hasResponded(surveyId: String, uid: String): AppResult<Boolean> = safeCall {
        surveys.document(surveyId).collection(Paths.RESPONSES).document(uid).get().await().exists()
    }

    /** One response per student: the document id is the student's uid and the rules forbid updates. */
    suspend fun submit(survey: Survey, user: AppUser, answers: Map<String, Any>): AppResult<Unit> = safeCall {
        surveys.document(survey.id).collection(Paths.RESPONSES).document(user.uid).set(
            mapOf(
                "answers" to answers,
                "name" to if (survey.anonymous) "" else user.name,
                "regNo" to if (survey.anonymous) "" else user.regNo,
                "at" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    suspend fun sendOfficeFeedback(user: AppUser, text: String): AppResult<Unit> = safeCall {
        db.collection(OFFICE_FEEDBACK).add(
            mapOf(
                "createdBy" to user.uid,
                "createdByName" to user.name,
                "regNo" to user.regNo,
                "blockName" to user.blockName,
                "text" to text.trim(),
                "blockId" to user.blockId,
                "at" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    private companion object {
        const val OFFICE_FEEDBACK = "officeFeedback"
    }
}