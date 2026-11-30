package com.example.campusfix.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

object QuestionType {
    const val RATING = "rating"
    const val SINGLE = "single"
    const val MULTI = "multi"
    const val TEXT = "text"
}

object SurveyStatus {
    const val DRAFT = "draft"
    const val ACTIVE = "active"
    const val CLOSED = "closed"
}

data class SurveyQuestion(
    val id: String = "",
    val type: String = QuestionType.RATING,
    val text: String = "",
    val options: List<String> = emptyList(),
    val required: Boolean = true
)

data class Survey(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val audience: String = "all",          // all | block
    val blockIds: List<String> = emptyList(),
    val anonymous: Boolean = false,
    val questions: List<SurveyQuestion> = emptyList(),
    val status: String = SurveyStatus.DRAFT,
    val startAt: Timestamp? = null,
    val endAt: Timestamp? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SurveyResponse(
    val answers: Map<String, Any> = emptyMap(),
    val name: String = "",       // empty when the survey is anonymous
    val regNo: String = "",
    @ServerTimestamp val at: Timestamp? = null
)

data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "",
    val ticketId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val at: Timestamp? = null
)

data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "notice",             // "notice" or "outage"
    val blockIds: List<String> = emptyList(),   // empty = every block
    val expiresAt: Timestamp? = null,
    val byUid: String = "",
    @ServerTimestamp val at: Timestamp? = null
)

data class AuditLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val byUid: String = "",
    val targetPath: String = "",
    val before: String = "",
    val after: String = "",
    @ServerTimestamp val at: Timestamp? = null
)