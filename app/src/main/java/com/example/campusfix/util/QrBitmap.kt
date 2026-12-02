package com.example.campusfix.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream

/** Generates a crisp QR poster bitmap (QR + label) and writes it to cache for sharing/printing. */
object QrBitmap {

    fun generatePoster(
        payload: String,
        title: String,
        subtitle: String,
        badge: String,
        qrSizePx: Int = 640
    ): Bitmap {
        val hints = mapOf(EncodeHintType.MARGIN to 2)
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, qrSizePx, qrSizePx, hints)
        val qr = Bitmap.createBitmap(qrSizePx, qrSizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until qrSizePx) {
            for (y in 0 until qrSizePx) {
                qr.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }

        val pad = 48
        val width = qrSizePx + pad * 2
        val height = qrSizePx + pad * 2 + 210
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8590C")
            textSize = 44f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 34f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText("LPU FixIt — Scan to Report", width / 2f, 64f, titlePaint)
        canvas.drawBitmap(qr, pad.toFloat(), 88f, null)
        canvas.drawText(title, width / 2f, qrSizePx + 140f, bodyPaint)
        canvas.drawText("$subtitle • $badge", width / 2f, qrSizePx + 186f, subPaint)
        return out
    }

    fun saveForShare(context: Context, bitmap: Bitmap, filename: String): Uri {
        val dir = File(context.cacheDir, "qr").apply { mkdirs() }
        val safe = filename.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(dir, "qr_$safe.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}