package com.example.campusfix.util

/** Firebase Auth needs an email, so a registration number is mapped to a hidden email. */
object RegNoMapper {
    private const val DOMAIN = "lpufix.app"

    fun normalize(regNo: String): String = regNo.trim().lowercase()

    fun toEmail(regNo: String): String = "${normalize(regNo)}@$DOMAIN"

    /** Registration numbers: letters/digits only, 4 to 20 characters. */
    fun isValid(regNo: String): Boolean = normalize(regNo).matches(Regex("^[a-z0-9]{4,20}$"))
}