package cz.jonas.bakaplus.data.qero

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.Locale

data class PreparedAttachment(
    val bytes: ByteArray,
    val fileName: String,
    val mimeType: String,
    val originalSizeBytes: Long,
    val wasCompressed: Boolean
)

/**
 * Reads a picked document/image URI on the client, compresses large raster images
 * (downscaling to max 1920px, JPEG quality 82, stripping EXIF/GPS metadata),
 * and validates size/type limits before uploading.
 */
object QeroAttachmentCompressor {

    const val MAX_UPLOAD_BYTES: Long = 15L * 1024L * 1024L
    private const val MAX_IMAGE_DIM_PX = 1920
    private const val JPEG_QUALITY = 82
    private const val MAX_RAW_READ_BYTES = 45L * 1024L * 1024L

    private val RISKY_EXTENSIONS = setOf(
        "html", "htm", "svg", "xml", "js", "mjs", "cjs",
        "exe", "bat", "cmd", "sh", "ps1", "msi", "apk",
        "jar", "vbs", "scr", "com", "appimage", "deb", "rpm", "dmg", "pkg"
    )
    private val COMPRESSIBLE_IMAGE_MIMES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

    fun prepareForUpload(
        context: Context,
        uri: Uri,
        maxBytes: Long = MAX_UPLOAD_BYTES,
        originalQuality: Boolean = false
    ): Result<PreparedAttachment> =
        runCatching {
            val resolver = context.contentResolver
            val (rawName, rawMime) = peekMeta(context, uri)

            val declaredSize = resolveSize(context, uri)
            val isCompressibleImage = rawMime in COMPRESSIBLE_IMAGE_MIMES
            if ((originalQuality || !isCompressibleImage) && declaredSize > maxBytes) {
                error(
                    if (originalQuality && isCompressibleImage) {
                        "Originální obrázek je moc velký (max ${maxBytes / (1024 * 1024)} MB)."
                    } else {
                        "Soubor je moc velký (max ${maxBytes / (1024 * 1024)} MB)."
                    }
                )
            }
            if (declaredSize > MAX_RAW_READ_BYTES) {
                error("Soubor je příliš velký pro zpracování v aplikaci.")
            }

            val originalBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Soubor se nepodařilo přečíst.")
            if (originalBytes.isEmpty()) {
                error("Vybraný soubor je prázdný.")
            }

            val origSize = originalBytes.size.toLong()
            if (isCompressibleImage && !originalQuality) {
                val compressed = compressImageBytes(originalBytes)
                if (compressed != null && compressed.size < originalBytes.size) {
                    if (compressed.size.toLong() > maxBytes) {
                        error("Obrázek je i po zmenšení moc velký (max ${maxBytes / (1024 * 1024)} MB).")
                    }
                    val baseName = rawName.substringBeforeLast('.', rawName).ifBlank { "obrazek" }
                    return@runCatching PreparedAttachment(
                        bytes = compressed,
                        fileName = "$baseName.jpg",
                        mimeType = "image/jpeg",
                        originalSizeBytes = origSize,
                        wasCompressed = true
                    )
                }
            }

            if (origSize > maxBytes) {
                error(
                    if (originalQuality && isCompressibleImage) {
                        "Originální obrázek je moc velký (max ${maxBytes / (1024 * 1024)} MB)."
                    } else {
                        "Soubor je moc velký (max ${maxBytes / (1024 * 1024)} MB)."
                    }
                )
            }

            PreparedAttachment(
                bytes = originalBytes,
                fileName = rawName,
                mimeType = if (rawMime == "image/jpg") "image/jpeg" else rawMime,
                originalSizeBytes = origSize,
                wasCompressed = false
            )
        }

    fun peekMeta(context: Context, uri: Uri): Pair<String, String> {
        val rawName = resolveDisplayName(context, uri)
        val ext = rawName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val isRisky = ext in RISKY_EXTENSIONS
        val rawMime = if (isRisky) {
            "application/octet-stream"
        } else {
            context.contentResolver.getType(uri)?.lowercase(Locale.ROOT)?.substringBefore(';')?.trim()
                ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)?.lowercase(Locale.ROOT)
                ?: "application/octet-stream"
        }
        return rawName to rawMime
    }

    fun decodeLocalPreview(context: Context, uri: Uri, maxDimPx: Int): Bitmap? = runCatching {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val w = info.size.width
            val h = info.size.height
            val longest = maxOf(w, h)
            if (longest > maxDimPx && w > 0 && h > 0) {
                val scale = maxDimPx.toFloat() / longest.toFloat()
                decoder.setTargetSize(
                    (w * scale).toInt().coerceAtLeast(1),
                    (h * scale).toInt().coerceAtLeast(1)
                )
            }
        }
    }.getOrNull()

    fun isCompressibleImageMime(contentType: String?): Boolean {
        val clean = contentType?.lowercase(Locale.ROOT)?.substringBefore(';')?.trim().orEmpty()
        return clean in COMPRESSIBLE_IMAGE_MIMES
    }

    private fun compressImageBytes(bytes: ByteArray): ByteArray? = runCatching {
        val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val w = info.size.width
            val h = info.size.height
            val longest = maxOf(w, h)
            if (longest > MAX_IMAGE_DIM_PX && w > 0 && h > 0) {
                val scale = MAX_IMAGE_DIM_PX.toFloat() / longest.toFloat()
                decoder.setTargetSize(
                    (w * scale).toInt().coerceAtLeast(1),
                    (h * scale).toInt().coerceAtLeast(1)
                )
            }
        }
        try {
            val out = ByteArrayOutputStream(bytes.size / 2)
            val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            if (ok) out.toByteArray() else null
        } finally {
            bitmap.recycle()
        }
    }.getOrNull()

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = c.getString(idx)?.trim()
                        if (!name.isNullOrEmpty()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "soubor"
    }

    private fun resolveSize(context: Context, uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !c.isNull(idx)) return@runCatching c.getLong(idx)
                }
            }
            -1L
        }.getOrDefault(-1L)
    }

    fun formatSize(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> "${(bytes / 1024L).coerceAtLeast(1L)} KB"
            else -> "$bytes B"
        }
    }

    fun isInlineImageMime(contentType: String?): Boolean {
        val clean = contentType?.lowercase(Locale.ROOT)?.substringBefore(';')?.trim().orEmpty()
        return clean == "image/jpeg" || clean == "image/jpg" || clean == "image/png" || clean == "image/webp" || clean == "image/gif"
    }

    fun isVideoMime(contentType: String?, fileName: String? = null): Boolean {
        val clean = contentType?.lowercase(Locale.ROOT)?.substringBefore(';')?.trim().orEmpty()
        if (clean == "video/mp4" || clean == "video/webm") return true
        val ext = fileName?.substringAfterLast('.', "")?.lowercase(Locale.ROOT).orEmpty()
        return ext == "mp4" || ext == "webm"
    }

    fun isAudioMime(contentType: String?, fileName: String? = null): Boolean {
        val clean = contentType?.lowercase(Locale.ROOT)?.substringBefore(';')?.trim().orEmpty()
        if (clean.startsWith("audio/")) return true
        val ext = fileName?.substringAfterLast('.', "")?.lowercase(Locale.ROOT).orEmpty()
        return ext == "mp3" || ext == "ogg" || ext == "m4a" || ext == "wav"
    }

    fun isRiskyFile(fileName: String?): Boolean {
        val ext = fileName?.substringAfterLast('.', "")?.lowercase(Locale.ROOT).orEmpty()
        return ext in RISKY_EXTENSIONS
    }
}
