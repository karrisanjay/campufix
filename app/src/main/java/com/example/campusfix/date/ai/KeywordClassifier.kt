package com.example.campusfix.data.ai

import com.example.campusfix.data.model.Category
import com.example.campusfix.data.model.Priority

data class TriageResult(
    val categoryId: String,
    val subCategoryId: String,
    val priority: String,
    val confidence: Double,
    val reason: String,
    val isEmergency: Boolean,
    val source: String,          // "gemini" or "keywords"
    val note: String = ""
)

/** Works with no internet. Sub-category IDs match the default seed data (slug of the names). */
object KeywordClassifier {

    private class Rule(
        val categoryId: String,
        val words: List<String>,
        val subs: List<Pair<String, List<String>>>
    )

    private val rules = listOf(
        Rule("plumbing",
            listOf("water", "leak", "tap", "flush", "toilet", "pipe", "drain", "shower", "geyser",
                "sink", "basin", "overflow", "seepage", "commode", "bathroom", "ro "),
            listOf(
                "water_leakage" to listOf("leak", "drip", "seep", "overflow"),
                "tap_shower_fault" to listOf("tap", "shower"),
                "flush_toilet_issue" to listOf("flush", "toilet", "commode"),
                "blocked_drain" to listOf("block", "clog", "drain"),
                "no_water_supply" to listOf("no water", "water not coming", "water supply"),
                "low_water_pressure" to listOf("pressure"),
                "water_cooler_ro_fault" to listOf("cooler", "ro "),
                "geyser_issue" to listOf("geyser")
            )),
        Rule("electrical",
            listOf("light", "fan", "bulb", "switch", "socket", "power", "electric", "wire", "spark",
                "short circuit", "inverter", "tube", "mcb", "voltage", "current"),
            listOf(
                "sparking_short_circuit" to listOf("spark", "short circuit", "shock"),
                "power_failure_floor_block" to listOf("floor", "block", "wing", "whole", "entire"),
                "no_power_in_room" to listOf("no power", "no electricity", "power cut"),
                "fan_not_working" to listOf("fan"),
                "tube_light_bulb" to listOf("tube", "bulb", "light"),
                "switch_socket_fault" to listOf("switch", "socket", "plug"),
                "inverter_backup_fault" to listOf("inverter", "backup")
            )),
        Rule("wifi_network",
            listOf("wifi", "wi-fi", "internet", "router", "network", "lan", "broadband", "signal", "login"),
            listOf(
                "no_connectivity" to listOf("no internet", "not connect", "no wifi", "no connectivity"),
                "slow_speed" to listOf("slow", "speed"),
                "router_access_point_down" to listOf("router", "access point"),
                "lan_port_fault" to listOf("lan", "port"),
                "login_authentication_issue" to listOf("login", "password", "authentication")
            )),
        Rule("housekeeping",
            listOf("clean", "dust", "garbage", "trash", "dirty", "sweep", "mop", "pest", "cockroach",
                "rat ", "mosquito", "bedsheet", "linen", "smell", "insect", "bug"),
            listOf(
                "pest_control" to listOf("pest", "cockroach", "rat ", "mosquito", "insect", "bug"),
                "garbage_not_collected" to listOf("garbage", "trash", "dustbin"),
                "washroom_cleaning" to listOf("washroom", "toilet", "bathroom"),
                "corridor_common_area_dirty" to listOf("corridor", "common", "stair"),
                "bedding_linen" to listOf("bedsheet", "linen", "pillow", "blanket"),
                "room_not_cleaned" to listOf("room", "clean")
            )),
        Rule("carpentry_furniture",
            listOf("door", "window", "bed", "cot", "table", "chair", "cupboard", "locker", "drawer",
                "hinge", "latch", "curtain", "wood", "shelf", "furniture", "handle"),
            listOf(
                "door_lock_latch" to listOf("lock", "latch", "bolt"),
                "door_window" to listOf("door", "window", "hinge"),
                "bed_cot" to listOf("bed", "cot", "mattress"),
                "study_table_chair" to listOf("table", "chair", "desk"),
                "cupboard_locker" to listOf("cupboard", "locker", "drawer", "wardrobe"),
                "curtain_rod_fittings" to listOf("curtain", "rod")
            )),
        Rule("civil_structural",
            listOf("wall", "ceiling", "crack", "plaster", "tile", "paint", "roof", "terrace", "floor",
                "damp", "concrete", "brick", "seepage"),
            listOf(
                "ceiling_leakage_plaster" to listOf("ceiling", "plaster"),
                "wall_crack_seepage" to listOf("crack", "damp", "seepage", "wall"),
                "flooring_tiles" to listOf("tile", "floor"),
                "paint" to listOf("paint"),
                "roof_terrace" to listOf("roof", "terrace")
            )),
        Rule("appliances",
            listOf("ac ", "air conditioner", "fridge", "refrigerator", "washing machine", "heater",
                "lift", "elevator", "purifier", "microwave", "cooler"),
            listOf(
                "ac" to listOf("ac ", "air conditioner"),
                "refrigerator" to listOf("fridge", "refrigerator"),
                "washing_machine" to listOf("washing machine"),
                "heater_geyser" to listOf("heater"),
                "lift" to listOf("lift", "elevator"),
                "water_purifier" to listOf("purifier")
            )),
        Rule("mess_food",
            listOf("mess", "food", "meal", "dining", "canteen", "breakfast", "lunch", "dinner", "stale"),
            listOf(
                "hygiene" to listOf("hygiene", "dirty", "insect", "hair"),
                "quality" to listOf("quality", "stale", "taste", "bad"),
                "quantity" to listOf("quantity", "less", "portion"),
                "equipment" to listOf("equipment", "stove", "burner")
            )),
        Rule("security_safety",
            listOf("security", "cctv", "theft", "stolen", "harass", "fight", "intruder", "unsafe",
                "fire extinguisher", "street light", "dark"),
            listOf(
                "broken_lock_cctv" to listOf("cctv", "camera", "lock"),
                "suspicious_activity" to listOf("suspicious", "intruder", "stranger", "theft", "stolen"),
                "fire_safety_equipment" to listOf("fire extinguisher", "alarm", "fire"),
                "lighting_outdoors" to listOf("street light", "dark", "outside light")
            ))
    )

    private val criticalWords = listOf(
        "spark", "short circuit", "electric shock", "got a shock", "burning smell", "smell of burning",
        "smoke", "on fire", "caught fire", "gas leak", "gas smell", "flooding", "flooded", "electrocut",
        "stuck in lift", "lift stuck", "trapped", "exposed wire", "live wire", "injur", "bleeding",
        "ceiling fell", "ceiling collapse", "wall collapse", "intruder", "harass", "threat"
    )
    private val wholeAreaWords = listOf("whole", "entire", "all rooms", "everyone", "floor", "block", "wing", "hostel")
    private val highWords = listOf(
        "no power", "power cut", "power failure", "no electricity", "no water", "water not coming",
        "leak", "overflow", "blocked", "clog", "no internet", "wifi not working", "not connecting",
        "lock broken", "broken lock", "not locking", "window broken", "broken window", "snake", "bed bug", "rat "
    )
    private val lowWords = listOf(
        "paint", "scratch", "minor", "small crack", "loose handle", "faded", "cosmetic",
        "chipped", "peeling", "slightly"
    )

    fun rank(priority: String): Int = when (priority) {
        Priority.CRITICAL -> 3
        Priority.HIGH -> 2
        Priority.MEDIUM -> 1
        else -> 0
    }

    /** Returns (priority, short reason). Pure keyword logic. */
    fun priorityOf(text: String): Pair<String, String> {
        val t = text.lowercase()
        criticalWords.firstOrNull { t.contains(it) }?.let {
            return Priority.CRITICAL to "Mentions \"$it\", which is a safety risk."
        }
        val powerProblem = t.contains("power") &&
                (t.contains("cut") || t.contains("fail") || t.contains("outage") || t.contains("no power"))
        if (powerProblem && wholeAreaWords.any { t.contains(it) }) {
            return Priority.CRITICAL to "Power failure affecting a whole area."
        }
        highWords.firstOrNull { t.contains(it) }?.let {
            return Priority.HIGH to "Service is down or something is leaking."
        }
        if (lowWords.any { t.contains(it) }) return Priority.LOW to "Looks like minor wear and tear."
        return Priority.MEDIUM to "Routine issue."
    }

    /** The AI can raise a priority but never lower it below what dangerous keywords demand. */
    fun applyFloor(aiPriority: String, text: String): String {
        val kw = priorityOf(text).first
        return when {
            kw == Priority.CRITICAL -> Priority.CRITICAL
            kw == Priority.HIGH && rank(aiPriority) < rank(Priority.HIGH) -> Priority.HIGH
            else -> aiPriority
        }
    }

    fun classify(categories: List<Category>, text: String): TriageResult {
        val t = text.lowercase()
        val best = rules.map { it to it.words.count { w -> t.contains(w) } }.maxByOrNull { it.second }
        val rule = best?.takeIf { it.second > 0 }?.first
        val score = best?.second ?: 0

        val category = categories.firstOrNull { it.id == rule?.categoryId }
            ?: categories.firstOrNull { it.id == "other" }
            ?: categories.firstOrNull()
        val preferredSub = rule?.subs?.firstOrNull { (_, ws) -> ws.any { t.contains(it) } }?.first
        val sub = category?.subCategories?.firstOrNull { it.id == preferredSub }
            ?: category?.subCategories?.firstOrNull()

        val (priority, why) = priorityOf(text)
        return TriageResult(
            categoryId = category?.id.orEmpty(),
            subCategoryId = sub?.id.orEmpty(),
            priority = priority,
            confidence = if (rule == null) 0.3 else (0.5 + 0.1 * score).coerceAtMost(0.85),
            reason = why,
            isEmergency = priority == Priority.CRITICAL,
            source = "keywords"
        )
    }
}