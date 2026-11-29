package com.example.campusfix.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

data class Room(
    @DocumentId val id: String = "",
    val roomNo: String = "",
    val floor: Int = 0,
    @get:PropertyName("isCommonArea") @set:PropertyName("isCommonArea")
    var isCommonArea: Boolean = false
)