package com.example.campusfix.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

data class AppUser(
    @DocumentId val uid: String = "",
    val regNo: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = Role.STUDENT,
    @get:PropertyName("isActive") @set:PropertyName("isActive")
    var isActive: Boolean = true,
    val mustChangePassword: Boolean = false,
    val photoUrl: String = "",
    val createdAt: Timestamp? = null,
    // student
    val residencyType: String = "",
    val blockId: String = "",
    val blockName: String = "",
    val roomNo: String = "",
    // technician
    val skills: List<String> = emptyList(),
    @get:PropertyName("isAvailable") @set:PropertyName("isAvailable")
    var isAvailable: Boolean = true,
    val employeeId: String = "",
    val ratingAvg: Double = 0.0,
    val ratingCount: Int = 0,
    val resolvedCount: Int = 0,
    // admin
    val designation: String = "",
    val blockIds: List<String> = emptyList(),
    // moderation / spam guard
    val warningCount: Int = 0,
    val lastWarning: String = ""
)