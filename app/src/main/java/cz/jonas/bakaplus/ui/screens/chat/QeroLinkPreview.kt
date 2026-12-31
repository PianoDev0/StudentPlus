package cz.jonas.bakaplus.ui.screens.chat

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.util.LruCache
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import cz.jonas.bakaplus.studentApp
import cz.jonas.bakaplus.ui.components.RemoteImage
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import java.net.URI
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

private enum class TrustedLinkPlatform(
    val displayName: String,
    val accentColor: Color,
    val isVideo: Boolean = false
) {
    YOUTUBE("YouTube", Color(0xFFFF0000), isVideo = true),
    INSTAGRAM("Instagram", Color(0xFFE1306C), isVideo = false),
    TIKTOK("TikTok", Color(0xFF00F2EA), isVideo = true),
    SPOTIFY("Spotify", Color(0xFF1DB954), isVideo = false),
    TWITTER("X", Color(0xFF94A3B8), isVideo = false),
    GITHUB("GitHub", Color(0xFF94A3B8), isVideo = false)
}

@Immutable
private data class QeroLinkPreview(
    val url: String,
    val platform: TrustedLinkPlatform,
    val title: String,
    val subtitle: String? = null,
    val thumbnailUrl: String? = null
)

private val previewUrlRegex = Regex("https://\\S+")
private val trailingUrlPunctRegex = Regex("[.,;:!?)]+$")

private val linkPreviewCache = LruCache<String, QeroLinkPreview>(64)
private val linkPreviewFailed = HashSet<String>()

private val YOUTUBE_HOSTS = setOf(
    "youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com", "youtu.be", "youtube-nocookie.com"
)
private val INSTAGRAM_HOSTS = setOf("instagram.com", "www.instagram.com", "instagr.am")
private val TIKTOK_HOSTS = setOf("tiktok.com", "www.tiktok.com", "m.tiktok.com", "vm.tiktok.com", "vt.tiktok.com")
private val SPOTIFY_HOSTS = setOf("open.spotify.com")
private val TWITTER_HOSTS = setOf("x.com", "www.x.com", "twitter.com", "www.twitter.com", "mobile.twitter.com")
private val GITHUB_HOSTS = setOf("github.com", "www.github.com")

private val TRUSTED_THUMB_SUFFIXES = listOf(
    "ytimg.com",
    "youtube.com",
    "ggpht.com",
    "tiktokcdn.com",
    "tiktokcdn-us.com",
    "tiktokcdn-eu.com",
    "scdn.co",
    "cdninstagram.com",
    "fbcdn.net",
    "githubusercontent.com",
    "githubassets.com"
)

private fun isTrustedThumbUrl(raw: String?): Boolean {
    val clean = raw?.trim().orEmpty()
    if (!clean.startsWith("https://", ignoreCase = true)) return false
    val uri = runCatching { URI(clean) }.getOrNull() ?: return false
    val host = uri.host?.lowercase(Locale.ROOT) ?: return false
    return uri.userInfo == null && TRUSTED_THUMB_SUFFIXES.any { host == it || host.endsWith(".$it") }
}

private fun classifyTrustedUrl(rawUrl: String): Pair<String, TrustedLinkPlatform>? {
    val clean = rawUrl.trim().replace(trailingUrlPunctRegex, "")
    val uri = runCatching { URI(clean) }.getOrNull() ?: return null
    if (!"https".equals(uri.scheme, ignoreCase = true)) return null
    if (uri.userInfo != null) return null
    if (uri.port != -1 && uri.port != 443) return null
    val host = uri.host?.lowercase(Locale.ROOT) ?: return null
    val platform = when {
        host in YOUTUBE_HOSTS || host.endsWith(".youtube.com") -> TrustedLinkPlatform.YOUTUBE
        host in INSTAGRAM_HOSTS || host.endsWith(".instagram.com") -> TrustedLinkPlatform.INSTAGRAM
        host in TIKTOK_HOSTS || host.endsWith(".tiktok.com") -> TrustedLinkPlatform.TIKTOK
        host in SPOTIFY_HOSTS -> TrustedLinkPlatform.SPOTIFY
        host in TWITTER_HOSTS -> TrustedLinkPlatform.TWITTER
        host in GITHUB_HOSTS -> TrustedLinkPlatform.GITHUB
        else -> return null
    }
    return clean to platform
}

fun extractFirstTrustedLinkUrl(text: String): String? {
    if (text.isBlank() || !text.contains("https://", ignoreCase = true)) return null
    for (match in previewUrlRegex.findAll(text)) {
        val candidate = classifyTrustedUrl(match.value)
        if (candidate != null) return candidate.first
    }
    return null
}

private fun extractYoutubeVideoId(rawUrl: String): String? {
    val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return null
    val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
    val path = uri.path.orEmpty()
    val candidate = when {
        host == "youtu.be" -> path.trimStart('/').substringBefore('/')
        path.startsWith("/shorts/") -> path.removePrefix("/shorts/").substringBefore('/')
        path.startsWith("/embed/") -> path.removePrefix("/embed/").substringBefore('/')
        path.startsWith("/live/") -> path.removePrefix("/live/").substringBefore('/')
        else -> {
            uri.rawQuery?.split('&')?.firstOrNull { it.startsWith("v=") }?.substringAfter("v=")
        }
    }
    return candidate?.takeIf { it.matches(Regex("^[A-Za-z0-9_-]{11}$")) }
}

private fun buildStaticFallback(url: String, platform: TrustedLinkPlatform): QeroLinkPreview {
    val uri = runCatching { URI(url) }.getOrNull()
    val segments = uri?.path.orEmpty().split('/').filter { it.isNotBlank() }
    return when (platform) {
        TrustedLinkPlatform.YOUTUBE -> {
            val vid = extractYoutubeVideoId(url)
            QeroLinkPreview(
                url = url,
                platform = platform,
                title = "YouTube video",
                subtitle = if (url.contains("/shorts/")) "YouTube Shorts" else "youtube.com",
                thumbnailUrl = vid?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }
            )
        }
        TrustedLinkPlatform.INSTAGRAM -> {
            val label = when (segments.firstOrNull()?.lowercase(Locale.ROOT)) {
                "reel", "reels" -> "Instagram Reel"
                "p" -> "Příspěvek na Instagramu"
                "stories" -> "Instagram Story"
                "tv" -> "Instagram video"
                else -> segments.firstOrNull()?.let { "@$it" } ?: "Instagram"
            }
            QeroLinkPreview(url = url, platform = platform, title = label, subtitle = "instagram.com")
        }
        TrustedLinkPlatform.TIKTOK -> QeroLinkPreview(
            url = url,
            platform = platform,
            title = "TikTok video",
            subtitle = segments.firstOrNull()?.takeIf { it.startsWith("@") } ?: "tiktok.com"
        )
        TrustedLinkPlatform.SPOTIFY -> {
            val kind = when (segments.firstOrNull()?.lowercase(Locale.ROOT)) {
                "track" -> "Skladba na Spotify"
                "album" -> "Album na Spotify"
                "playlist" -> "Playlist na Spotify"
                "episode" -> "Podcast na Spotify"
                "artist" -> "Interpret na Spotify"
                else -> "Spotify"
            }
            QeroLinkPreview(url = url, platform = platform, title = kind, subtitle = "open.spotify.com")
        }
        TrustedLinkPlatform.TWITTER -> {
            val handle = segments.firstOrNull()?.takeIf { it.isNotBlank() && it != "i" }
            QeroLinkPreview(
                url = url,
                platform = platform,
                title = if (handle != null) "@$handle na X" else "Příspěvek na X",
                subtitle = "x.com"
            )
        }
        TrustedLinkPlatform.GITHUB -> {
            val repo = if (segments.size >= 2) "${segments[0]}/${segments[1]}" else segments.firstOrNull() ?: "GitHub"
            val sub = when {
                segments.size >= 4 && segments[2] == "pull" -> "Pull Request #${segments[3]}"
                segments.size >= 4 && segments[2] == "issues" -> "Issue #${segments[3]}"
                else -> "github.com"
            }
            QeroLinkPreview(
                url = url,
                platform = platform,
                title = repo,
                subtitle = sub,
                thumbnailUrl = if (segments.size >= 2) "https://opengraph.githubassets.com/1/${segments[0]}/${segments[1]}" else null
            )
        }
    }
}

private suspend fun fetchTrustedLinkPreview(url: String, platform: TrustedLinkPlatform): QeroLinkPreview {
    linkPreviewCache.get(url)?.let { return it }
    val fallback = buildStaticFallback(url, platform)
    synchronized(linkPreviewFailed) {
        if (url in linkPreviewFailed) return fallback
    }
    val oembedUrl = when (platform) {
        TrustedLinkPlatform.YOUTUBE -> "https://www.youtube.com/oembed?url=${URLEncoder.encode(url, "UTF-8")}&format=json"
        TrustedLinkPlatform.TIKTOK -> "https://www.tiktok.com/oembed?url=${URLEncoder.encode(url, "UTF-8")}"
        TrustedLinkPlatform.SPOTIFY -> "https://open.spotify.com/oembed?url=${URLEncoder.encode(url, "UTF-8")}"
        else -> null
    } ?: run {
        linkPreviewCache.put(url, fallback)
        return fallback
    }

    return withContext(Dispatchers.IO) {
        val fetched = runCatching {
            val client = studentApp.httpClient.newBuilder()
                .connectTimeout(4, TimeUnit.SECONDS)
                .readTimeout(4, TimeUnit.SECONDS)
                .callTimeout(5, TimeUnit.SECONDS)
                .build()
            val req = Request.Builder()
                .url(oembedUrl)
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val json = JSONObject(resp.body.string())
                val title = json.optString("title").trim().takeIf { it.isNotBlank() } ?: fallback.title
                val author = json.optString("author_name").trim().takeIf { it.isNotBlank() } ?: fallback.subtitle
                val thumb = json.optString("thumbnail_url").trim().takeIf { isTrustedThumbUrl(it) } ?: fallback.thumbnailUrl
                QeroLinkPreview(
                    url = url,
                    platform = platform,
                    title = title,
                    subtitle = author,
                    thumbnailUrl = thumb
                )
            }
        }.getOrNull()
        if (fetched != null) {
            linkPreviewCache.put(url, fetched)
            fetched
        } else {
            synchronized(linkPreviewFailed) { linkPreviewFailed.add(url) }
            fallback
        }
    }
}

@Composable
internal fun QeroTrustedLinkPreviewCard(
    url: String,
    isMine: Boolean,
    modifier: Modifier = Modifier
) {
    val classified = remember(url) { classifyTrustedUrl(url) } ?: return
    val (cleanUrl, platform) = classified
    val sem = LocalStudentColors.current
    val context = LocalContext.current

    var preview by remember(cleanUrl) {
        mutableStateOf(linkPreviewCache.get(cleanUrl) ?: buildStaticFallback(cleanUrl, platform))
    }
    var showYoutubePlayer by remember(cleanUrl) { mutableStateOf(false) }
    val youtubeVideoId = remember(cleanUrl, platform) {
        if (platform == TrustedLinkPlatform.YOUTUBE) extractYoutubeVideoId(cleanUrl) else null
    }
    LaunchedEffect(cleanUrl) {
        if (linkPreviewCache.get(cleanUrl) == null && studentApp.networkMonitor.checkOnlineNow()) {
            preview = fetchTrustedLinkPreview(cleanUrl, platform)
        }
    }

    val cardBg = if (isMine) Color.Black.copy(alpha = 0.22f) else if (sem.isDark) Color(0xFF141418) else Color(0xFFF4F4F5)
    val cardBorder = if (isMine) Color.White.copy(alpha = 0.16f) else if (sem.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val primaryText = if (isMine) Color.White else if (sem.isDark) Color.White else Color(0xFF111827)
    val secondaryText = if (isMine) Color.White.copy(alpha = 0.72f) else if (sem.isDark) Color(0xFFA1A1AA) else Color(0xFF6B7280)

    Column(
        modifier = modifier
            .widthIn(max = 264.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg, RoundedCornerShape(14.dp))
            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
            .clickable {
                if (youtubeVideoId != null) {
                    showYoutubePlayer = true
                } else {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)))
                    }
                }
            }
    ) {
        val thumb = preview.thumbnailUrl?.takeIf { isTrustedThumbUrl(it) }
        if (thumb != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .background(Color.Black.copy(alpha = 0.35f))
            ) {
                RemoteImage(
                    url = thumb,
                    contentDescription = preview.title,
                    contentScale = ContentScale.Crop,
                    maxDimPx = 720,
                    modifier = Modifier.fillMaxSize()
                )
                if (platform.isVideo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.62f))
                            .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Přehrát",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(4.dp, 28.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(platform.accentColor)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = platform.displayName,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isMine) Color.White.copy(alpha = 0.85f) else platform.accentColor
                    )
                    if (!preview.subtitle.isNullOrBlank()) {
                        Text(
                            text = "· ${preview.subtitle}",
                            fontSize = 10.sp,
                            color = secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = preview.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (thumb != null) Icons.AutoMirrored.Rounded.OpenInNew else Icons.Rounded.Link,
                contentDescription = "Otevřít",
                tint = secondaryText,
                modifier = Modifier.size(15.dp)
            )
        }
    }

    if (showYoutubePlayer && youtubeVideoId != null) {
        QeroYoutubePlayerDialog(
            videoId = youtubeVideoId,
            title = preview.title,
            watchUrl = cleanUrl,
            onDismiss = { showYoutubePlayer = false }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun QeroYoutubePlayerDialog(
    videoId: String,
    title: String,
    watchUrl: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val playerOrigin = "https://baka.hyperlandia.cz"
    val embedUrl = remember(videoId) {
        "https://www.youtube-nocookie.com/embed/$videoId?autoplay=1&playsinline=1&rel=0&modestbranding=1&origin=$playerOrigin"
    }
    val embedHtml = remember(embedUrl) {
        """
        <!doctype html>
        <html>
          <head>
            <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
            <style>
              html, body { margin:0; padding:0; width:100%; height:100%; background:#000; overflow:hidden; }
              iframe { position:fixed; inset:0; width:100%; height:100%; border:0; }
            </style>
          </head>
          <body>
            <iframe
              src="$embedUrl"
              title="YouTube video player"
              referrerpolicy="strict-origin-when-cross-origin"
              allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
              allowfullscreen>
            </iframe>
          </body>
        </html>
        """.trimIndent()
    }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                loadUrl("about:blank")
                onPause()
                destroy()
            }
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Zavřít", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl)))
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Otevřít v YouTube",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text("YouTube", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(android.graphics.Color.BLACK)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val target = request?.url ?: return false
                                    val h = target.host?.lowercase(Locale.ROOT).orEmpty()
                                    val isAllowed = h == "youtube-nocookie.com" || h.endsWith(".youtube-nocookie.com") ||
                                        h == "youtube.com" || h.endsWith(".youtube.com") ||
                                        h == "googlevideo.com" || h.endsWith(".googlevideo.com")
                                    if (isAllowed) return false
                                    runCatching {
                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, target))
                                    }
                                    return true
                                }
                            }
                            // YouTube rejects direct WebView embed loads lacking a Referer header with Error 153
                            loadDataWithBaseURL("$playerOrigin/", embedHtml, "text/html", "utf-8", null)
                            webViewRef = this
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                )
            }
        }
    }
}
