package com.example.campusfix.domain


import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Residency

data class QrLocation(val blockId: String, val roomId: String)

sealed interface RoomAccess {
    object Allowed : RoomAccess
    data class Denied(val reason: String) : RoomAccess
}

/**
 * Single source of truth for room-level complaint access and QR payload encoding/parsing.
 * Rule: any student may complain about a common area; private rooms can only be reported
 * by the hostel resident assigned to that exact block and room.
 */
object RoomOwnership {

    private const val SCHEME = "campusfix"
    private const val HOST = "room"

    fun isOwnRoom(user: AppUser, blockId: String, roomNo: String): Boolean {
        if (user.residencyType != Residency.HOSTEL) return false
        if (user.blockId.isBlank() || user.roomNo.isBlank()) return false
        return user.blockId == blockId &&
                user.roomNo.trim().equals(roomNo.trim(), ignoreCase = true)
    }

    fun canReport(
        user: AppUser,
        blockId: String,
        roomNo: String,
        isCommonArea: Boolean
    ): RoomAccess {
        if (isCommonArea) return RoomAccess.Allowed
        if (isOwnRoom(user, blockId, roomNo)) return RoomAccess.Allowed

        val detail = if (user.residencyType == Residency.HOSTEL && user.roomNo.isNotBlank()) {
            "Your registered room is ${user.blockName}, room ${user.roomNo}."
        } else {
            "You are registered as a day scholar without an assigned hostel room."
        }
        return RoomAccess.Denied(
            "You can only report issues for common areas or your own room. $detail"
        )
    }

    fun encodeQr(blockId: String, roomId: String): String =
        "campusfix://room?b=${java.net.URLEncoder.encode(blockId, "UTF-8")}&r=${java.net.URLEncoder.encode(roomId, "UTF-8")}"

    private val QR_PATTERN = Regex("^campusfix://room\\?b=([^&]+)&r=([^&]+)$")

    fun parseQr(raw: String): QrLocation? {
        val m = QR_PATTERN.matchEntire(raw.trim()) ?: return null
        val blockId = java.net.URLDecoder.decode(m.groupValues[1], "UTF-8").trim()
        val roomId = java.net.URLDecoder.decode(m.groupValues[2], "UTF-8").trim()
        if (blockId.isEmpty() || roomId.isEmpty()) return null
        return QrLocation(blockId, roomId)
    }
}