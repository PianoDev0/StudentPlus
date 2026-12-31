package cz.jonas.bakaplus.ui.screens.chat

import android.content.ContentUris
import android.content.Context
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.MediaStore
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import cz.jonas.bakaplus.BuildConfig
import cz.jonas.bakaplus.StudentNativeApp
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private const val PREF_GIPHY_KEY = "qero_giphy_api_key"
private const val PREF_TENOR_KEY = "qero_tenor_api_key"

private object QeroGifCache {
    private val fetchSemaphore = Semaphore(3)

    private fun keyFor(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }

    private fun cacheDir(context: Context): File = File(context.cacheDir, "qero_gifs").apply { mkdirs() }

    suspend fun fetchToFile(context: Context, url: String, authToken: String?): File? =
        withContext(Dispatchers.IO) {
            fetchSemaphore.withPermit {
                val file = File(cacheDir(context), "${keyFor(url)}.gif")
                if (file.exists() && file.length() > 0L) return@withPermit file
                val temp = File(cacheDir(context), "${keyFor(url)}.part")
                try {
                    val base = (context.applicationContext as? StudentNativeApp)?.httpClient ?: OkHttpClient()
                    val client = base.newBuilder()
                        .connectTimeout(6, TimeUnit.SECONDS)
                        .readTimeout(20, TimeUnit.SECONDS)
                        .callTimeout(30, TimeUnit.SECONDS)
                        .build()
                    val reqBuilder = Request.Builder().url(url).get()
                    if (!authToken.isNullOrBlank()) {
                        reqBuilder.header("Authorization", "Bearer $authToken")
                    }
                    client.newCall(reqBuilder.build()).execute().use { resp ->
                        if (!resp.isSuccessful) return@withPermit null
                        resp.body.byteStream().use { input ->
                            FileOutputStream(temp).use { output -> input.copyTo(output, 16 * 1024) }
                        }
                    }
                    if (temp.length() <= 0L) {
                        temp.delete()
                        return@withPermit null
                    }
                    if (file.exists()) file.delete()
                    if (!temp.renameTo(file)) {
                        temp.copyTo(file, overwrite = true)
                        temp.delete()
                    }
                    file
                } catch (_: Exception) {
                    temp.delete()
                    null
                }
            }
        }
}

/**
 * Hardware-accelerated looping GIF renderer backed by Android ImageDecoder + AnimatedImageDrawable.
 * Supports both remote URLs (cached to disk, optional Bearer auth) and local content:// URIs.
 */
@Composable
fun QeroAnimatedGifImage(
    urlOrUri: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    authToken: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable () -> Unit = {}
) {
    val context = LocalContext.current
    var drawable by remember(urlOrUri, authToken) { mutableStateOf<Drawable?>(null) }
    var loadFailed by remember(urlOrUri, authToken) { mutableStateOf(false) }

    LaunchedEffect(urlOrUri, authToken) {
        loadFailed = false
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                val source = if (urlOrUri.startsWith("http://", ignoreCase = true) ||
                    urlOrUri.startsWith("https://", ignoreCase = true)
                ) {
                    val file = QeroGifCache.fetchToFile(context, urlOrUri, authToken) ?: return@runCatching null
                    ImageDecoder.createSource(file)
                } else {
                    ImageDecoder.createSource(context.contentResolver, Uri.parse(urlOrUri))
                }
                ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                    val w = info.size.width
                    val h = info.size.height
                    val maxDim = 900
                    val longest = maxOf(w, h)
                    if (longest > maxDim && w > 0 && h > 0) {
                        val scale = maxDim.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
        }
        if (decoded != null) {
            drawable = decoded
        } else {
            loadFailed = true
        }
    }

    val currentDrawable = drawable
    DisposableEffect(currentDrawable) {
        if (currentDrawable is AnimatedImageDrawable) {
            currentDrawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            currentDrawable.start()
        }
        onDispose {
            if (currentDrawable is AnimatedImageDrawable) {
                currentDrawable.stop()
            }
        }
    }

    if (currentDrawable != null) {
        val scaleType = when (contentScale) {
            ContentScale.Fit -> ImageView.ScaleType.FIT_CENTER
            ContentScale.Crop -> ImageView.ScaleType.CENTER_CROP
            else -> ImageView.ScaleType.CENTER_CROP
        }
        AndroidView(
            factory = { ctx ->
                ImageView(ctx).apply {
                    this.scaleType = scaleType
                    this.contentDescription = contentDescription
                    setImageDrawable(currentDrawable)
                }
            },
            update = { view ->
                view.scaleType = scaleType
                view.contentDescription = contentDescription
                if (view.drawable !== currentDrawable) {
                    view.setImageDrawable(currentDrawable)
                }
                if (currentDrawable is AnimatedImageDrawable && !currentDrawable.isRunning) {
                    currentDrawable.start()
                }
            },
            modifier = modifier
        )
    } else if (loadFailed) {
        fallback()
    } else {
        Box(
            modifier = modifier.background(MiuixTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private data class RemoteGifItem(
    val id: String,
    val previewUrl: String,
    val fullUrl: String,
    val title: String
)

private fun queryDeviceGifs(context: Context, maxItems: Int = 60): List<Uri> {
    val result = ArrayList<Uri>(maxItems)
    runCatching {
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_MODIFIED),
            "${MediaStore.Images.Media.MIME_TYPE} = ?",
            arrayOf("image/gif"),
            "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            var count = 0
            while (c.moveToNext() && count < maxItems) {
                val id = c.getLong(idCol)
                result.add(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id))
                count++
            }
        }
    }
    return result
}

private suspend fun fetchOnlineGifs(
    context: Context,
    query: String,
    giphyKey: String,
    tenorKey: String
): List<RemoteGifItem> = withContext(Dispatchers.IO) {
    val base = (context.applicationContext as? StudentNativeApp)?.httpClient ?: OkHttpClient()
    val client = base.newBuilder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    val cleanQuery = query.trim()
    val encoded = URLEncoder.encode(cleanQuery, "UTF-8")

    if (giphyKey.isNotBlank()) {
        val url = if (cleanQuery.isEmpty()) {
            "https://api.giphy.com/v1/gifs/trending?api_key=$giphyKey&limit=24&rating=pg-13"
        } else {
            "https://api.giphy.com/v1/gifs/search?api_key=$giphyKey&q=$encoded&limit=24&rating=pg-13"
        }
        return@withContext runCatching {
            client.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val data = JSONObject(resp.body.string()).optJSONArray("data") ?: return@use emptyList()
                buildList {
                    for (i in 0 until data.length()) {
                        val obj = data.optJSONObject(i) ?: continue
                        val imgs = obj.optJSONObject("images") ?: continue
                        val preview = imgs.optJSONObject("fixed_width")?.optString("url").orEmpty()
                        val full = imgs.optJSONObject("downsized_medium")?.optString("url")
                            ?.takeIf { it.isNotBlank() }
                            ?: imgs.optJSONObject("original")?.optString("url")
                            ?: preview
                        if (preview.isNotBlank() && full.isNotBlank()) {
                            add(RemoteGifItem(obj.optString("id"), preview, full, obj.optString("title")))
                        }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    if (tenorKey.isNotBlank()) {
        val url = if (cleanQuery.isEmpty()) {
            "https://tenor.googleapis.com/v2/featured?key=$tenorKey&limit=24&media_filter=tinygif,gif"
        } else {
            "https://tenor.googleapis.com/v2/search?key=$tenorKey&q=$encoded&limit=24&media_filter=tinygif,gif"
        }
        return@withContext runCatching {
            client.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val results = JSONObject(resp.body.string()).optJSONArray("results") ?: return@use emptyList()
                buildList {
                    for (i in 0 until results.length()) {
                        val obj = results.optJSONObject(i) ?: continue
                        val formats = obj.optJSONObject("media_formats") ?: continue
                        val preview = formats.optJSONObject("tinygif")?.optString("url").orEmpty()
                        val full = formats.optJSONObject("gif")?.optString("url")?.takeIf { it.isNotBlank() } ?: preview
                        if (preview.isNotBlank() && full.isNotBlank()) {
                            add(RemoteGifItem(obj.optString("id"), preview, full, obj.optString("content_description")))
                        }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    emptyList()
}

/**
 * In-app GIF picker sheet with:
 * - Autoplaying local gallery GIFs (works out of the box, no API key needed).
 * - Direct .gif URL import.
 * - Online trending & search via Giphy or Tenor (key from BuildConfig or saved in prefs).
 */
@Composable
fun QeroGifPickerSheet(
    show: Boolean,
    onPickGifUri: (Uri) -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val scope = rememberCoroutineScope()
    val cardBorder = if (sem.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
    val prefs = remember { context.applicationContext.getSharedPreferences("BakaPlusPrefs", Context.MODE_PRIVATE) }

    var giphyKey by remember {
        mutableStateOf(
            prefs.getString(PREF_GIPHY_KEY, null)?.takeIf { it.isNotBlank() } ?: BuildConfig.GIPHY_API_KEY
        )
    }
    var tenorKey by remember {
        mutableStateOf(
            prefs.getString(PREF_TENOR_KEY, null)?.takeIf { it.isNotBlank() } ?: BuildConfig.TENOR_API_KEY
        )
    }
    val hasApiKey = giphyKey.isNotBlank() || tenorKey.isNotBlank()

    var activeTab by remember(show) { mutableStateOf(if (hasApiKey) 0 else 1) } // 0 = online, 1 = local, 2 = url
    var showKeyConfig by remember { mutableStateOf(false) }
    var keyDraftGiphy by remember { mutableStateOf(giphyKey) }
    var keyDraftTenor by remember { mutableStateOf(tenorKey) }

    var searchQuery by remember { mutableStateOf("") }
    var onlineGifs by remember { mutableStateOf<List<RemoteGifItem>>(emptyList()) }
    var onlineLoading by remember { mutableStateOf(false) }
    var localGifs by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var urlDraft by remember { mutableStateOf("") }
    var downloadingId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(show, activeTab) {
        if (!show) return@LaunchedEffect
        if (activeTab == 1) {
            localGifs = withContext(Dispatchers.IO) { queryDeviceGifs(context) }
        }
    }

    LaunchedEffect(show, activeTab, searchQuery, giphyKey, tenorKey) {
        if (!show || activeTab != 0 || !hasApiKey) return@LaunchedEffect
        if (searchQuery.isNotBlank()) delay(350L)
        onlineLoading = true
        onlineGifs = fetchOnlineGifs(context, searchQuery, giphyKey, tenorKey)
        onlineLoading = false
    }

    OverlayBottomSheet(
        show = show,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.GifBox, contentDescription = null, tint = sem.accentBlue, modifier = Modifier.size(22.dp))
                    Text("Vybrat GIF", fontSize = 16.sp, fontWeight = FontWeight.Black)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                            .clickable {
                                keyDraftGiphy = giphyKey
                                keyDraftTenor = tenorKey
                                showKeyConfig = !showKeyConfig
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Nastavit API klíč",
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Zavřít", modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (showKeyConfig) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("API klíč pro online vyhledávání (Giphy nebo Tenor)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    SimpleFieldBox(keyDraftGiphy, { keyDraftGiphy = it }, "Giphy API key (volitelné)", cardBorder)
                    SimpleFieldBox(keyDraftTenor, { keyDraftTenor = it }, "Tenor API key (volitelné)", cardBorder)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(sem.accentBlue)
                            .clickable {
                                val g = keyDraftGiphy.trim()
                                val t = keyDraftTenor.trim()
                                prefs.edit()
                                    .putString(PREF_GIPHY_KEY, g)
                                    .putString(PREF_TENOR_KEY, t)
                                    .apply()
                                giphyKey = g
                                tenorKey = t
                                showKeyConfig = false
                                if (g.isNotBlank() || t.isNotBlank()) activeTab = 0
                                onNotify("GIF klíč uložen.", false)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Uložit", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            // Tab pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainer)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Hledat" to 0, "Moje GIFy" to 1, "URL" to 2).forEach { (label, idx) ->
                    val sel = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (sel) sem.accentBlue else Color.Transparent)
                            .clickable { activeTab = idx }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    if (!hasApiKey) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Pro online vyhledávání GIFů přidej bezplatný Giphy nebo Tenor API klíč (ikonka nastavení vpravo nahoře). Mezi tím můžeš hned posílat GIFy ze záložky „Moje GIFy“ nebo přes URL.",
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(sem.accentBlue)
                                    .clickable { showKeyConfig = true }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text("Zadat API klíč", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.size(18.dp))
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 13.5.sp),
                                cursorBrush = SolidColor(sem.accentBlue),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (searchQuery.isEmpty()) {
                                        Text("Hledat GIFy…", fontSize = 13.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f))
                                    }
                                    inner()
                                }
                            )
                        }
                        if (onlineLoading && onlineGifs.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = sem.accentBlue, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 330.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(onlineGifs, key = { it.id }) { gif ->
                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(1.3f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MiuixTheme.colorScheme.surfaceContainer)
                                            .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                            .clickable(enabled = downloadingId == null) {
                                                haptic("tick")
                                                downloadingId = gif.id
                                                scope.launch {
                                                    val file = QeroGifCache.fetchToFile(context, gif.fullUrl, null)
                                                    downloadingId = null
                                                    if (file != null) {
                                                        onDismiss()
                                                        onPickGifUri(Uri.fromFile(file))
                                                    } else {
                                                        onNotify("GIF se nepodařilo stáhnout.", true)
                                                    }
                                                }
                                            }
                                    ) {
                                        QeroAnimatedGifImage(
                                            urlOrUri = gif.previewUrl,
                                            contentDescription = gif.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (downloadingId == gif.id) {
                                            Box(
                                                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (localGifs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "V galerii nemáš žádné uložené GIFy.",
                                fontSize = 12.5.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 330.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(localGifs, key = { it.toString() }) { uri ->
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1.3f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MiuixTheme.colorScheme.surfaceContainer)
                                        .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptic("tick")
                                            onDismiss()
                                            onPickGifUri(uri)
                                        }
                                ) {
                                    QeroAnimatedGifImage(
                                        urlOrUri = uri.toString(),
                                        contentDescription = "GIF",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.size(18.dp))
                            BasicTextField(
                                value = urlDraft,
                                onValueChange = { urlDraft = it },
                                singleLine = true,
                                textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 13.sp),
                                cursorBrush = SolidColor(sem.accentBlue),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (urlDraft.isEmpty()) {
                                        Text("https://.../animace.gif", fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f))
                                    }
                                    inner()
                                }
                            )
                        }
                        val validUrl = urlDraft.trim().let { it.startsWith("https://") || it.startsWith("http://") }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (validUrl && downloadingId == null) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh)
                                .clickable(enabled = validUrl && downloadingId == null) {
                                    val clean = urlDraft.trim()
                                    downloadingId = "url"
                                    scope.launch {
                                        val file = QeroGifCache.fetchToFile(context, clean, null)
                                        downloadingId = null
                                        if (file != null) {
                                            urlDraft = ""
                                            onDismiss()
                                            onPickGifUri(Uri.fromFile(file))
                                        } else {
                                            onNotify("GIF z odkazu se nepodařilo stáhnout.", true)
                                        }
                                    }
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (downloadingId == "url") "Stahuji GIF…" else "Přiložit GIF",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (validUrl) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleFieldBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    border: Color
) {
    val sem = LocalStudentColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 12.5.sp),
            cursorBrush = SolidColor(sem.accentBlue),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, fontSize = 12.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f))
                }
                inner()
            }
        )
    }
}
