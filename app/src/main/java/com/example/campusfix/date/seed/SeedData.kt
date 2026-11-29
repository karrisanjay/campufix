package com.example.campusfix.data.seed

/** Default categories (Section 5 of the bible). Admin can edit them later. */
object SeedData {

    data class SeedCategory(
        val id: String,
        val name: String,
        val icon: String,
        val subs: List<String>
    )

    private fun slug(s: String): String =
        s.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

    val categories: List<SeedCategory> = listOf(
        SeedCategory("plumbing", "Plumbing", "plumbing", listOf(
            "Water leakage", "Tap/Shower fault", "Flush/Toilet issue", "Blocked drain",
            "No water supply", "Low water pressure", "Water cooler/RO fault", "Geyser issue")),
        SeedCategory("electrical", "Electrical", "electrical", listOf(
            "No power in room", "Fan not working", "Tube light/Bulb", "Switch/Socket fault",
            "Sparking/Short circuit", "Power failure (floor/block)", "Inverter/Backup fault")),
        SeedCategory("wifi_network", "Wi-Fi/Network", "wifi", listOf(
            "No connectivity", "Slow speed", "Router/Access point down", "LAN port fault",
            "Login/Authentication issue")),
        SeedCategory("housekeeping", "Housekeeping", "housekeeping", listOf(
            "Room not cleaned", "Washroom cleaning", "Corridor/Common area dirty",
            "Garbage not collected", "Pest control", "Bedding/Linen")),
        SeedCategory("carpentry_furniture", "Carpentry/Furniture", "carpentry", listOf(
            "Bed/Cot", "Study table/Chair", "Cupboard/Locker", "Door/Window",
            "Door lock/Latch", "Curtain rod/Fittings")),
        SeedCategory("civil_structural", "Civil/Structural", "civil", listOf(
            "Wall crack/Seepage", "Ceiling leakage/Plaster", "Flooring/Tiles", "Paint", "Roof/Terrace")),
        SeedCategory("appliances", "Appliances", "appliances", listOf(
            "AC", "Refrigerator", "Washing machine", "Heater/Geyser", "Lift", "Water purifier")),
        SeedCategory("mess_food", "Mess/Food", "mess", listOf(
            "Hygiene", "Quality", "Quantity", "Equipment")),
        SeedCategory("security_safety", "Security/Safety", "security", listOf(
            "Broken lock/CCTV", "Suspicious activity", "Fire safety equipment", "Lighting outdoors")),
        SeedCategory("other", "Other", "other", listOf("Anything else"))
    )

    fun categoryMap(c: SeedCategory, order: Int): Map<String, Any> = mapOf(
        "name" to c.name,
        "icon" to c.icon,
        "order" to order,
        "isActive" to true,
        "subCategories" to c.subs.map { mapOf("id" to slug(it), "name" to it) }
    )

    val slaDefaults: Map<String, Int> = mapOf(
        "critical" to 4, "high" to 24, "medium" to 72, "low" to 168
    )
}