package cz.jonas.bakaplus.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import cz.jonas.bakaplus.studentApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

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
    val wasInitiallyCached = remember(cleanUrl) { cleanUrl.isNotEmpty() && RemoteImageCache.get(cleanUrl) != null }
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
                    val bytes = resp.body?.bytes() ?: return@use null
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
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
        if (wasInitiallyCached) {
            Image(
                bitmap = bmp,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        } else {
            val alpha by animateFloatAsState(targetValue = 1f, animationSpec = tween(150), label = "imgFade")
            Image(
                bitmap = bmp,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier.graphicsLayer { this.alpha = alpha }
            )
        }
    } else {
        Box(modifier = modifier) {
            fallback()
        }
    }
}
