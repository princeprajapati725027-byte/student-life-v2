package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

object ImageHelper {

    /**
     * Reads an image selected via the zero-permission Android Photo Picker,
     * validates JPEG/PNG/WEBP MIME type, downscales and compresses it into a compact
     * Base64 string safe for Firestore document storage (< ~140 KB).
     */
    suspend fun encodeUriToCompactBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 512,
        quality: Int = 68,
        maxBase64Chars: Int = 140_000
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
            if (mime.isNotBlank() && mime !in listOf("image/jpeg", "image/jpg", "image/png", "image/webp")) {
                return@withContext Result.failure(IllegalArgumentException("Please select a PNG, JPG, or WEBP image."))
            }

            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected image."))

            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid or corrupted image file."))

            val largest = max(decoded.width, decoded.height)
            val scaled = if (largest > maxDimension) {
                val ratio = maxDimension.toFloat() / largest.toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).roundToInt().coerceAtLeast(1),
                    (decoded.height * ratio).roundToInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            var currentQuality = quality
            var encoded: String
            do {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, currentQuality, out)
                encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                currentQuality -= 10
            } while (encoded.length > maxBase64Chars && currentQuality >= 25)

            if (scaled !== decoded) decoded.recycle()
            scaled.recycle()

            if (encoded.length > maxBase64Chars) {
                Result.failure(IllegalArgumentException("Image is too large even after compression. Try a smaller image."))
            } else {
                Result.success(encoded)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun formatInr(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            "₹${amount.toLong()}"
        } else {
            String.format(Locale.US, "₹%.2f", amount)
        }
    }

    fun formatShortDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
        return sdf.format(Date(millis))
    }

    fun isValidUtr(utr: String): Boolean = utr.trim().matches(Regex("^[0-9]{12}$"))
}
