package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Global image compression & base64 data-URI builder for all ImageKit uploads
 * (avatars, support chat attachments, reviews, etc.).
 */
object QuickiImageUploader {

    private const val MAX_DIMENSION_PX = 1080
    private const val JPEG_QUALITY = 78

    /**
     * Reads an image [Uri], downsamples it to at most [MAX_DIMENSION_PX] on the longest side,
     * compresses to JPEG ([JPEG_QUALITY]), and returns a `data:image/jpeg;base64,...` URI.
     */
    fun compressImageUriToDataUri(context: Context, uri: Uri): String? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            val raw = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            if (raw.isEmpty() || raw.size > 4_000_000) return null
            return "data:image/jpeg;base64," + Base64.encodeToString(raw, Base64.NO_WRAP)
        }

        val maxSide = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxSide / sampleSize > MAX_DIMENSION_PX * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val scaled = if (max(decoded.width, decoded.height) > MAX_DIMENSION_PX) {
            val ratio = MAX_DIMENSION_PX.toFloat() / max(decoded.width, decoded.height).toFloat()
            val w = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
            val h = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, w, h, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        scaled.recycle()
        val bytes = out.toByteArray()
        if (bytes.isEmpty()) return null
        return "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
