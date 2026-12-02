package com.example.campusfix.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color

/** 64-bit average perceptual hash (aHash) to detect reused/spam photos without server code. */
object ImageHash {

    fun aHash(bytes: ByteArray): String? {
        val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val small = Bitmap.createScaledBitmap(src, 8, 8, true)
        val lum = IntArray(64)
        var sum = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val p = small.getPixel(x, y)
                val gray = (Color.red(p) * 30 + Color.green(p) * 59 + Color.blue(p) * 11) / 100
                lum[y * 8 + x] = gray
                sum += gray
            }
        }
        val avg = sum / 64
        var bits = 0L
        for (i in 0 until 64) {
            if (lum[i] >= avg) bits = bits or (1L shl i)
        }
        return bits.toULong().toString(16).padStart(16, '0')
    }

    /** Hamming distance <= 2 means practically the same photo. */
    fun isSimilar(h1: String, h2: String): Boolean {
        val a = h1.toULongOrNull(16) ?: return false
        val b = h2.toULongOrNull(16) ?: return false
        return (a xor b).countOneBits() <= 2
    }
}