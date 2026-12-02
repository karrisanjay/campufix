package com.example.campusfix.domain

import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Role

/** What a management user may see: the master sees every block, an admin only the assigned ones. */
data class AdminScope(val isMaster: Boolean, val blockIds: List<String>) {

    fun allows(blockId: String): Boolean = isMaster || blockId in blockIds

    companion object {
        fun of(user: AppUser) = AdminScope(user.role == Role.MASTER, user.blockIds)
    }
}