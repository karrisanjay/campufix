package com.example.campusfix

import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Role
import com.example.campusfix.domain.AdminScope
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminScopeTest {

    @Test fun master_sees_every_block() {
        val s = AdminScope(isMaster = true, blockIds = emptyList())
        assertTrue(s.allows("anything"))
    }

    @Test fun admin_sees_only_assigned_blocks() {
        val s = AdminScope(isMaster = false, blockIds = listOf("a", "b"))
        assertTrue(s.allows("a"))
        assertTrue(s.allows("b"))
        assertFalse(s.allows("c"))
    }

    @Test fun admin_without_blocks_sees_nothing() {
        assertFalse(AdminScope(false, emptyList()).allows("a"))
    }

    @Test fun scope_is_built_from_the_profile() {
        val admin = AppUser(uid = "1", role = Role.ADMIN, blockIds = listOf("a"))
        val master = AppUser(uid = "2", role = Role.MASTER)
        assertTrue(AdminScope.of(admin).allows("a"))
        assertFalse(AdminScope.of(admin).allows("z"))
        assertTrue(AdminScope.of(master).allows("z"))
    }
}