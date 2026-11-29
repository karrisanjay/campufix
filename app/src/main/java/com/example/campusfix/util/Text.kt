package com.example.campusfix.util

/** "Water cooler/RO fault" -> "water_cooler_ro_fault". Used for document IDs. */
fun slugify(s: String): String =
    s.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')