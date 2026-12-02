package com.example.campusfix.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

data class Ticket(
    @DocumentId val id: String = "",
    val ticketNo: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    val categoryId: String = "",
    val subCategoryId: String = "",
    val categoryName: String = "",
    val subCategoryName: String = "",
    val blockId: String = "",
    val blockName: String = "",
    val floor: Int = 0,
    val roomNo: String = "",
    val roomId: String = "",
    @get:PropertyName("isCommonArea") @set:PropertyName("isCommonArea")
    var isCommonArea: Boolean = false,
    val description: String = "",
    val photoCount: Int = 0,
    val photoHashes: List<String> = emptyList(),
    val status: String = TicketStatus.SUBMITTED,
    val priority: String = Priority.MEDIUM,
    val aiCategory: String = "",
    val aiPriority: String = "",
    val aiConfidence: Double = 0.0,
    val aiReason: String = "",
    @get:PropertyName("isEmergency") @set:PropertyName("isEmergency")
    var isEmergency: Boolean = false,
    val assignedTo: String? = null,
    val assignedToName: String = "",
    val assignedAt: Timestamp? = null,
    val slaDueAt: Timestamp? = null,
    @get:PropertyName("isOverdue") @set:PropertyName("isOverdue")
    var isOverdue: Boolean = false,
    val affectedCount: Int = 1,
    val reporters: List<String> = emptyList(),
    val parentTicketId: String? = null,
    val enteredPin: String? = null,
    val holdReason: String = "",
    val progressNote: String = "",
    val reopenReason: String = "",
    val resolvedAt: Timestamp? = null,
    val closedAt: Timestamp? = null,
    val rating: Int? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class TimelineEntry(
    @DocumentId val id: String = "",
    val action: String = "",
    val byUid: String = "",
    val byName: String = "",
    val note: String = "",
    @ServerTimestamp val at: Timestamp? = null
)

data class TicketComment(
    @DocumentId val id: String = "",
    val byUid: String = "",
    val byName: String = "",
    val role: String = "",
    val text: String = "",
    @ServerTimestamp val at: Timestamp? = null
)

/** One compressed JPEG (<= 150 KB) stored in Firestore, because Firebase Storage needs the paid plan. */
data class TicketPhoto(
    @DocumentId val id: String = "",
    val data: Blob? = null,
    val kind: String = "report",   // report | before | after
    val order: Int = 0,
    val byUid: String = "",
    @ServerTimestamp val at: Timestamp? = null
)

data class TicketFeedback(
    val rating: Int = 0,
    val tags: List<String> = emptyList(),
    val comment: String = "",
    val fixed: Boolean = true,
    @ServerTimestamp val at: Timestamp? = null
)