package com.example.campusfix.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Shrinks a photo to a JPEG of at most ~150 KB so it can be stored in a Firestore document. */
object ImageCompressor {

    private const val TARGET_BYTES = 150_000
    private const val HARD_LIMIT_BYTES = 195_000   // Firestore rules reject >= 200,000
    private val DIMENSIONS = intArrayOf(800, 640, 480)
    private val QUALITIES = intArrayOf(70, 55, 40)

    /** Blocking. Call from a background dispatcher. Returns null if the image cannot be read. */
    fun compress(context: Context, uri: Uri): ByteArray? {
        val resolver = context.contentResolver
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (maxSide / (sample * 2) >= 1000) sample *= 2

            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return null

            val rotation = resolver.openInputStream(uri)?.use { exifRotation(it) } ?: 0
            val upright = rotate(decoded, rotation)

            var last: ByteArray? = null
            for (dim in DIMENSIONS) {
                val scaled = scaleDown(upright, dim)
                for (quality in QUALITIES) {
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    val bytes = out.toByteArray()
                    last = bytes
                    if (bytes.size <= TARGET_BYTES) return bytes
                }
            }
            last?.takeIf { it.size < HARD_LIMIT_BYTES }
        } catch (e: Exception) {
            null
        }
    }

    private fun exifRotation(stream: InputStream): Int =
        when (ExifInterface(stream).getAttributeInt(
            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
        )) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }

    private fun rotate(src: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return src
        val m = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    }

    private fun scaleDown(src: Bitmap, maxDim: Int): Bitmap {
        val longest = maxOf(src.width, src.height)
        if (longest <= maxDim) return src
        val ratio = maxDim.toFloat() / longest
        return Bitmap.createScaledBitmap(
            src, (src.width * ratio).toInt().coerceAtLeast(1), (src.height * ratio).toInt().coerceAtLeast(1), true
        )
    }
}