package com.example.campusfix

import com.example.campusfix.data.ai.KeywordClassifier
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Priority
import com.example.campusfix.data.model.Residency
import com.example.campusfix.data.seed.SeedData
import com.example.campusfix.domain.RoomAccess
import com.example.campusfix.domain.RoomOwnership
import com.example.campusfix.util.RegNoMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {

    private val hostelStudent = AppUser(
        uid = "u1", regNo = "12345678", name = "Test Student",
        residencyType = Residency.HOSTEL, blockId = "b_a", blockName = "Block A", roomNo = "104"
    )
    private val dayScholar = AppUser(
        uid = "u2", regNo = "87654321", name = "Day Scholar",
        residencyType = Residency.DAY_SCHOLAR
    )

    @Test
    fun qrCommonArea_allowedForAnyStudent() {
        assertTrue(RoomOwnership.canReport(hostelStudent, "b_other", "Corridor", true) is RoomAccess.Allowed)
        assertTrue(RoomOwnership.canReport(dayScholar, "b_a", "Washroom 1", true) is RoomAccess.Allowed)
    }

    @Test
    fun qrPrivateRoom_allowedOnlyForResident() {
        assertTrue(RoomOwnership.canReport(hostelStudent, "b_a", "104", false) is RoomAccess.Allowed)
        assertTrue(RoomOwnership.canReport(hostelStudent, "b_a", " 104 ", false) is RoomAccess.Allowed)
        assertTrue(RoomOwnership.canReport(hostelStudent, "b_a", "105", false) is RoomAccess.Denied)
        assertTrue(RoomOwnership.canReport(hostelStudent, "b_b", "104", false) is RoomAccess.Denied)
        assertTrue(RoomOwnership.canReport(dayScholar, "b_a", "104", false) is RoomAccess.Denied)
    }

    @Test
    fun keywordSafetyFloor_neverDowngradesCritical() {
        val floored = KeywordClassifier.applyFloor(Priority.LOW, "Sparks coming out of switchboard")
        assertEquals(Priority.CRITICAL, floored)
    }

    @Test
    fun regNoMapper_validatesAndNormalizes() {
        assertTrue(RegNoMapper.isValid(" 12304567 "))
        assertEquals("12304567@lpufix.app", RegNoMapper.toEmail("12304567"))
        assertFalse(RegNoMapper.isValid("bad@reg!"))
    }

    @Test
    fun seedCategories_nonEmpty() {
        assertTrue(SeedData.categories.size >= 10)
    }

    @Test
    fun qrRoundTrip() {
        val text = RoomOwnership.encodeQr("blk_1", "corridor_f1")
        val loc = RoomOwnership.parseQr(text)
        assertEquals("blk_1", loc?.blockId)
        assertEquals("corridor_f1", loc?.roomId)
        assertEquals(null, RoomOwnership.parseQr("https://example.com"))
    }
}