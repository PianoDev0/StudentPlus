package cz.jonas.bakaplus.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import cz.jonas.bakaplus.studentApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

private const val MAX_IMAGE_DIM_PX = 1024

private fun decodeSampledBitmap(bytes: ByteArray, maxDimPx: Int = MAX_IMAGE_DIM_PX): ImageBitmap? {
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

private object RemoteImageCache {
    private val cache = object : LruCache<String, ImageBitmap>(40) {}

    fun get(url: String): ImageBitmap? = cache.get(url)
    fun put(url: String, bitmap: ImageBitmap) {
        cache.put(url, bitmap)
    }
}

/**
 * Lehký bez-závislostní loader obrázků (profilovky, bannery v Qeru) nad existujícím OkHttpClientem + LRU cache.
 */
@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable () -> Unit = {}
) {
    val cleanUrl = remember(url) { url?.trim().orEmpty() }
    var bitmap by remember(cleanUrl) { mutableStateOf(if (cleanUrl.isNotEmpty()) RemoteImageCache.get(cleanUrl) else null) }

    LaunchedEffect(cleanUrl) {
        if (cleanUrl.isEmpty() || !cleanUrl.startsWith("http", ignoreCase = true)) {
            bitmap = null
            return@LaunchedEffect
        }
        val cached = RemoteImageCache.get(cleanUrl)
        if (cached != null) {
            bitmap = cached
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url(cleanUrl).get().build()
                studentApp.httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val bytes = resp.body.bytes()
                    decodeSampledBitmap(bytes)
                }
            }.getOrNull()
        }
        if (loaded != null) {
            RemoteImageCache.put(cleanUrl, loaded)
            bitmap = loaded
        }
    }

    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier) {
            fallback()
        }
    }
}
