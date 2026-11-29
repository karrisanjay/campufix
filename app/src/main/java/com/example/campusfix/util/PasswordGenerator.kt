package com.example.campusfix.util

import java.security.SecureRandom

object PasswordGenerator {
    // No look-alike characters (0/O, 1/l/I) so it is easy to read out loud.
    private const val CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789"

    fun generate(length: Int = 10): String {
        val random = SecureRandom()
        return (1..length).map { CHARS[random.nextInt(CHARS.length)] }.joinToString("")
    }
}