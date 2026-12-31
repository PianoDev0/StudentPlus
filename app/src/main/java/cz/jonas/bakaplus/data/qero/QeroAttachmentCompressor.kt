package cz.jonas.bakaplus.data.qero

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.annotation.OptIn
import androidx.exifinterface.media.ExifInterface
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class PreparedAttachment(
    val bytes: ByteArray? = null,
    val file: File? = null,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val originalSizeBytes: Long,
    val wasCompressed: Boolean,
    val isTempFile: Boolean = false
) {
    fun deleteTempFile() {
        if (isTempFile) {
            runCatching { file?.delete() }
        }
    }
}

/**
 * Prepares picked images, videos, and files on the client:
 * - Compresses large raster images (max 1920px, JPEG q82, preserves EXIF metadata) unless originalQuality (HD) is enabled.
 * - Compresses videos (> 6 MB or non-MP4) using hardware-accelerated Media3 Transformer (max 720p, H.264/AAC).
 * - Streams videos from disk to avoid high memory usage during upload.
 */
object QeroAttachmentCompressor {

    const val MAX_UPLOAD_BYTES: Long = 15L * 1024L * 1024L
    const val MAX_IMAGE_ORIGINAL_BYTES: Long = 15L * 1024L * 1024L
    private const val MAX_IMAGE_DIM_PX = 1920
    private const val JPEG_QUALITY = 82
    private const val MAX_RAW_READ_BYTES = 55L * 1024L * 1024L
    private const val VIDEO_COMPRESS_THRESHOLD_BYTES = 6L * 1024L * 1024L
    private const val VIDEO_MAX_SHORT_SIDE_PX = 720
    private const val VIDEO_TARGET_BITRATE_BPS = 1_800_000

    private val RISKY_EXTENSIONS = setOf(
        "html", "htm", "svg", "xml", "js", "mjs", "cjs",
        "exe", "bat", "cmd", "sh", "ps1", "msi", "apk",
        "jar", "vbs", "scr", "com", "appimage", "deb", "rpm", "dmg", "pkg"
    )
    private val COMPRESSIBLE_IMAGE_MIMES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

    suspend fun prepareForUpload(
        context: Context,
        uri: Uri,
        maxBytes: Long = MAX_UPLOAD_BYTES,
        originalQuality: Boolean = false
    ): Result<PreparedAttachment> = runCatching {
        val (rawName, rawMime) = withContext(Dispatchers.IO) { peekMeta(context, uri) }
        val declaredSize = withContext(Dispatchers.IO) { resolveSize(context, uri) }

        val isVideo = isVideoMime(rawMime, rawName) && !isRiskyFile(rawName)
        if (isVideo) {
            return@runCatching prepareVideoForUpload(
                context = context,
                uri = uri,
                rawName = rawName,
                rawMime = rawMime,
                declaredSize = declaredSize,
                maxBytes = maxBytes
            )
        }

        val isCompressibleImage = rawMime in COMPRESSIBLE_IMAGE_MIMES
        val effectiveLimit = if (originalQuality && isCompressibleImage) {
            minOf(maxBytes, MAX_IMAGE_ORIGINAL_BYTES)
        } else {
            maxBytes
        }
        if ((originalQuality || !isCompressibleImage) && declaredSize > effectiveLimit) {
            error(
                if (originalQuality && isCompressibleImage) {
                    "HD obrázek je moc velký (max ${effectiveLimit / (1024 * 1024)} MB)."
                } else {
                    "Soubor je moc velký (max ${effectiveLimit / (1024 * 1024)} MB)."
                }
            )
        }
        if (declaredSize > MAX_RAW_READ_BYTES) {
            error("Soubor je příliš velký pro zpracování v aplikaci.")
        }

        val originalBytes = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } ?: error("Soubor se nepodařilo přečíst.")
        if (originalBytes.isEmpty()) {
            error("Vybraný soubor je prázdný.")
        }

        val origSize = originalBytes.size.toLong()
        if (isCompressibleImage && !originalQuality) {
            val compressed = withContext(Dispatchers.IO) { compressImageBytes(context, originalBytes) }
            if (compressed != null && compressed.size < originalBytes.size) {
                if (compressed.size.toLong() > maxBytes) {
                    error("Obrázek je i po zmenšení moc velký (max ${maxBytes / (1024 * 1024)} MB).")
                }
                val baseName = rawName.substringBeforeLast('.', rawName).ifBlank { "obrazek" }
                return@runCatching PreparedAttachment(
                    bytes = compressed,
                    fileName = "$baseName.jpg",
                    mimeType = "image/jpeg",
                    sizeBytes = compressed.size.toLong(),
                    originalSizeBytes = origSize,
                    wasCompressed = true
                )
            }
        }

        if (origSize > effectiveLimit) {
            error(
                if (originalQuality && isCompressibleImage) {
                    "HD obrázek je moc velký (max ${effectiveLimit / (1024 * 1024)} MB)."
                } else {
                    "Soubor je moc velký (max ${effectiveLimit / (1024 * 1024)} MB)."
                }
            )
        }

        PreparedAttachment(
            bytes = originalBytes,
            fileName = rawName,
            mimeType = if (rawMime == "image/jpg") "image/jpeg" else rawMime,
            sizeBytes = origSize,
            originalSizeBytes = origSize,
            wasCompressed = false
        )
    }

    private suspend fun prepareVideoForUpload(
        context: Context,
        uri: Uri,
        rawName: String,
        rawMime: String,
        declaredSize: Long,
        maxBytes: Long
    ): PreparedAttachment {
        val uploadDir = File(context.cacheDir, "qero_upload_tmp").apply { mkdirs() }
        val baseName = rawName.substringBeforeLast('.', rawName).ifBlank { "video" }
        val isMp4 = rawMime == "video/mp4" || rawName.lowercase(Locale.ROOT).endsWith(".mp4")
        val shouldCompress = !isMp4 || declaredSize <= 0L || declaredSize > VIDEO_COMPRESS_THRESHOLD_BYTES

        if (shouldCompress) {
            val outFile = File(uploadDir, "cmp_${System.nanoTime()}.mp4")
            val compressedOk = runCatching {
                compressVideoWithTransformer(context, uri, outFile)
            }.isSuccess && outFile.exists() && outFile.length() > 0L

            if (compressedOk) {
                val compressedSize = outFile.length()
                val smallerOrFits = declaredSize <= 0L || compressedSize < declaredSize || declaredSize > maxBytes
                if (smallerOrFits) {
                    if (compressedSize > maxBytes) {
                        outFile.delete()
                        error("Video je i po kompresi moc velké (max ${maxBytes / (1024 * 1024)} MB).")
                    }
                    return PreparedAttachment(
                        file = outFile,
                        fileName = "$baseName.mp4",
                        mimeType = "video/mp4",
                        sizeBytes = compressedSize,
                        originalSizeBytes = if (declaredSize > 0L) declaredSize else compressedSize,
                        wasCompressed = declaredSize <= 0L || compressedSize < declaredSize,
                        isTempFile = true
                    )
                }
            }
            runCatching { outFile.delete() }
        }

        // Fallback or small MP4: copy stream directly to temp file without loading into RAM
        if (declaredSize > maxBytes) {
            error("Video je moc velké a komprese selhala (max ${maxBytes / (1024 * 1024)} MB).")
        }
        val rawCopy = withContext(Dispatchers.IO) {
            val ext = rawName.substringAfterLast('.', "").lowercase(Locale.ROOT).ifBlank { "mp4" }
            val temp = File(uploadDir, "raw_${System.nanoTime()}.$ext")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    temp.outputStream().use { output -> input.copyTo(output, bufferSize = 32 * 1024) }
                } ?: error("Video se nepodařilo přečíst.")
                temp
            } catch (e: Exception) {
                temp.delete()
                throw e
            }
        }
        val actualSize = rawCopy.length()
        if (actualSize <= 0L) {
            rawCopy.delete()
            error("Vybrané video je prázdné.")
        }
        if (actualSize > maxBytes) {
            rawCopy.delete()
            error("Video je moc velké (max ${maxBytes / (1024 * 1024)} MB).")
        }
        return PreparedAttachment(
            file = rawCopy,
            fileName = rawName,
            mimeType = if (rawMime.startsWith("video/")) rawMime else "video/mp4",
            sizeBytes = actualSize,
            originalSizeBytes = actualSize,
            wasCompressed = false,
            isTempFile = true
        )
    }

    @OptIn(UnstableApi::class)
    private suspend fun compressVideoWithTransformer(
        context: Context,
        uri: Uri,
        outputFile: File
    ) {
        val shortSide = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                if (w > 0 && h > 0) minOf(w, h) else 0
            } catch (_: Exception) {
                0
            } finally {
                runCatching { retriever.release() }
            }
        }

        val videoEffects: List<Effect> = if (shortSide > VIDEO_MAX_SHORT_SIDE_PX) {
            listOf(Presentation.createForShortSide(VIDEO_MAX_SHORT_SIDE_PX))
        } else {
            emptyList()
        }

        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine<Unit> { cont ->
                val encoderFactory = DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder()
                            .setBitrate(VIDEO_TARGET_BITRATE_BPS)
                            .build()
                    )
                    .build()
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .setEncoderFactory(encoderFactory)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (cont.isActive) cont.resume(Unit)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            if (cont.isActive) cont.resumeWithException(exportException)
                        }
                    })
                    .build()
                val edited = EditedMediaItem.Builder(MediaItem.fromUri(uri))
                    .setEffects(Effects(emptyList(), videoEffects))
                    .build()
                cont.invokeOnCancellation {
                    transformer.cancel()
                    runCatching { outputFile.delete() }
                }
                transformer.start(edited, outputFile.absolutePath)
            }
        }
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

    fun decodeLocalVideoPreview(context: Context, uri: Uri, maxDimPx: Int): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val raw = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return null
            val longest = maxOf(raw.width, raw.height)
            if (longest <= maxDimPx || raw.width <= 0 || raw.height <= 0) {
                raw
            } else {
                val scale = maxDimPx.toFloat() / longest.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== raw) raw.recycle()
                scaled
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun isCompressibleImageMime(contentType: String?): Boolean {
        val clean = contentType?.lowercase(Locale.ROOT)?.substringBefore(';')?.trim().orEmpty()
        return clean in COMPRESSIBLE_IMAGE_MIMES
    }

    private val PRESERVED_EXIF_TAGS = arrayOf(
        ExifInterface.TAG_ARTIST,
        ExifInterface.TAG_COPYRIGHT,
        ExifInterface.TAG_DATETIME,
        ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_DATETIME_ORIGINAL,
        ExifInterface.TAG_EXPOSURE_TIME,
        ExifInterface.TAG_FLASH,
        ExifInterface.TAG_FOCAL_LENGTH,
        ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM,
        ExifInterface.TAG_F_NUMBER,
        ExifInterface.TAG_GPS_ALTITUDE,
        ExifInterface.TAG_GPS_ALTITUDE_REF,
        ExifInterface.TAG_GPS_DATESTAMP,
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_PROCESSING_METHOD,
        ExifInterface.TAG_GPS_TIMESTAMP,
        ExifInterface.TAG_IMAGE_DESCRIPTION,
        ExifInterface.TAG_MAKE,
        ExifInterface.TAG_MODEL,
        ExifInterface.TAG_OFFSET_TIME,
        ExifInterface.TAG_OFFSET_TIME_DIGITIZED,
        ExifInterface.TAG_OFFSET_TIME_ORIGINAL,
        ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
        ExifInterface.TAG_SOFTWARE,
        ExifInterface.TAG_SUBSEC_TIME,
        ExifInterface.TAG_SUBSEC_TIME_DIGITIZED,
        ExifInterface.TAG_SUBSEC_TIME_ORIGINAL,
        ExifInterface.TAG_USER_COMMENT,
        ExifInterface.TAG_WHITE_BALANCE,
        ExifInterface.TAG_COLOR_SPACE,
        ExifInterface.TAG_EXPOSURE_BIAS_VALUE,
        ExifInterface.TAG_EXPOSURE_MODE,
        ExifInterface.TAG_EXPOSURE_PROGRAM,
        ExifInterface.TAG_LENS_MAKE,
        ExifInterface.TAG_LENS_MODEL,
        ExifInterface.TAG_METERING_MODE,
        ExifInterface.TAG_SCENE_CAPTURE_TYPE
    )

    private fun copyExifMetadata(context: Context, originalBytes: ByteArray, jpegBytes: ByteArray): ByteArray {
        val tempFile = File(
            File(context.cacheDir, "qero_upload_tmp").apply { mkdirs() },
            "exif_${System.nanoTime()}.jpg"
        )
        return try {
            val srcExif = ExifInterface(ByteArrayInputStream(originalBytes))
            tempFile.writeBytes(jpegBytes)
            val dstExif = ExifInterface(tempFile.absolutePath)
            var copied = false
            for (tag in PRESERVED_EXIF_TAGS) {
                val value = srcExif.getAttribute(tag)
                if (!value.isNullOrEmpty()) {
                    dstExif.setAttribute(tag, value)
                    copied = true
                }
            }
            if (!copied) return jpegBytes
            // ImageDecoder already applies rotation to bitmap pixels, so keep orientation normal
            dstExif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
            dstExif.saveAttributes()
            tempFile.readBytes()
        } catch (_: Exception) {
            jpegBytes
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun compressImageBytes(context: Context, bytes: ByteArray): ByteArray? = runCatching {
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
        val jpegBytes = try {
            val out = ByteArrayOutputStream(bytes.size / 2)
            val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            if (ok) out.toByteArray() else null
        } finally {
            bitmap.recycle()
        }
        jpegBytes?.let { copyExifMetadata(context, bytes, it) }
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

    fun isGifMime(contentType: String?, fileName: String? = null): Boolean {
        val clean = contentType?.lowercase(Locale.ROOT)?.substringBefore(';')?.trim().orEmpty()
        if (clean == "image/gif") return true
        val ext = fileName?.substringAfterLast('.', "")?.lowercase(Locale.ROOT).orEmpty()
        return ext == "gif"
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
