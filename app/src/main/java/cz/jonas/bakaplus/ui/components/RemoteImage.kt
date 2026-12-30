package cz.jonas.bakaplus.ui.components

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import cz.jonas.bakaplus.studentApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.nio.ByteBuffer

private const val MAX_IMAGE_DIM_PX = 1024

private fun decodeSampledBitmap(bytes: ByteArray, maxDimPx: Int = MAX_IMAGE_DIM_PX): ImageBitmap? {
    val decoded = runCatching {
        val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val srcW = info.size.width
            val srcH = info.size.height
            val longest = maxOf(srcW, srcH)
            if (longest > maxDimPx && srcW > 0 && srcH > 0) {
                val scale = maxDimPx.toFloat() / longest.toFloat()
                val targetW = (srcW * scale).toInt().coerceAtLeast(1)
                val targetH = (srcH * scale).toInt().coerceAtLeast(1)
                decoder.setTargetSize(targetW, targetH)
            }
        }
    }.getOrNull()

    if (decoded != null) {
        return decoded.asImageBitmap()
    }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sampleSize = 1
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    if (longest > maxDimPx) {
        while (longest / (sampleSize * 2) >= maxDimPx) {
            sampleSize *= 2
        }
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
}

internal object RemoteImageCache {
    private val cache = object : LruCache<String, ImageBitmap>(48) {}

    fun key(url: String, maxDimPx: Int): String =
        if (maxDimPx == MAX_IMAGE_DIM_PX) url else "$url#$maxDimPx"

    fun get(url: String, maxDimPx: Int = MAX_IMAGE_DIM_PX): ImageBitmap? =
        cache.get(key(url, maxDimPx))

    fun put(url: String, bitmap: ImageBitmap, maxDimPx: Int = MAX_IMAGE_DIM_PX) {
        cache.put(key(url, maxDimPx), bitmap)
    }

    fun evict(url: String) {
        val clean = url.trim()
        if (clean.isEmpty()) return
        val prefix = "$clean#"
        val snapshot = cache.snapshot()
        snapshot.keys.forEach { k ->
            if (k == clean || k.startsWith(prefix)) {
                cache.remove(k)
            }
        }
    }
}

/**
 * Lightweight dependency-free image loader (avatars, Qero banners) on top of the existing OkHttpClient + LRU cache.
 * Uses ImageDecoder (API 31+) for automatic EXIF orientation correction and WebP/HEIF/AVIF support.
 */
@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxDimPx: Int = MAX_IMAGE_DIM_PX,
    authToken: String? = null,
    fallback: @Composable () -> Unit = {}
) {
    val cleanUrl = remember(url) { url?.trim().orEmpty() }
    var bitmap by remember(cleanUrl, maxDimPx, authToken) {
        mutableStateOf(if (cleanUrl.isNotEmpty()) RemoteImageCache.get(cleanUrl, maxDimPx) else null)
    }

    LaunchedEffect(cleanUrl, maxDimPx, authToken) {
        if (cleanUrl.isEmpty() || !cleanUrl.startsWith("http", ignoreCase = true)) {
            bitmap = null
            return@LaunchedEffect
        }
        val cached = RemoteImageCache.get(cleanUrl, maxDimPx)
        if (cached != null) {
            bitmap = cached
            return@LaunchedEffect
        }
        if (!studentApp.networkMonitor.checkOnlineNow()) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val reqBuilder = Request.Builder().url(cleanUrl).get()
                if (!authToken.isNullOrBlank()) {
                    reqBuilder.header("Authorization", "Bearer $authToken")
                }
                val req = reqBuilder.build()
                studentApp.httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val bytes = resp.body.bytes()
                    decodeSampledBitmap(bytes, maxDimPx)
                }
            }.getOrNull()
        }
        if (loaded != null) {
            RemoteImageCache.put(cleanUrl, loaded, maxDimPx)
            bitmap = loaded
        }
    }

    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = contentScale,
            filterQuality = FilterQuality.Medium,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            fallback()
        }
    }
}
