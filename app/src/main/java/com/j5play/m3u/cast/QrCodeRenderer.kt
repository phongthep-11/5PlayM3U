package com.j5play.m3u.cast

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

data class QrMatrix(
    val size: Int,
    val modules: BooleanArray
) {
    fun get(x: Int, y: Int): Boolean = modules[y * size + x]
}

/**
 * Generates standards-compliant ISO/IEC 18004 QR codes (Error Correction M) that scan reliably
 * on iPhone and Android cameras even in a dim car cabin.
 */
object QrCodeRenderer {

    fun generateMatrix(content: String): QrMatrix? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2
            )
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val size = minOf(width, height)
            val modules = BooleanArray(size * size)
            for (y in 0 until size) {
                for (x in 0 until size) {
                    modules[y * size + x] = bitMatrix.get(x, y)
                }
            }
            QrMatrix(size = size, modules = modules)
        }.getOrNull()
    }

    fun renderBitmap(content: String, targetPixels: Int = 512): Bitmap? {
        val matrix = generateMatrix(content) ?: return null
        val scale = (targetPixels / matrix.size).coerceAtLeast(4)
        val outSize = matrix.size * scale
        val pixels = IntArray(outSize * outSize)
        for (my in 0 until matrix.size) {
            for (mx in 0 until matrix.size) {
                val color = if (matrix.get(mx, my)) Color.BLACK else Color.WHITE
                val startY = my * scale
                val startX = mx * scale
                for (dy in 0 until scale) {
                    val rowOffset = (startY + dy) * outSize + startX
                    for (dx in 0 until scale) {
                        pixels[rowOffset + dx] = color
                    }
                }
            }
        }
        return Bitmap.createBitmap(outSize, outSize, Bitmap.Config.RGB_565).apply {
            setPixels(pixels, 0, outSize, 0, 0, outSize, outSize)
        }
    }
}
