package cz.jonas.bakaplus.ui.screens.chat

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.positionChange
import kotlin.math.abs
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.jonas.bakaplus.data.qero.QeroAttachment
import cz.jonas.bakaplus.data.qero.QeroAttachmentCompressor
import cz.jonas.bakaplus.data.qero.QeroChat
import cz.jonas.bakaplus.data.qero.QeroContact
import cz.jonas.bakaplus.data.qero.QeroManager
import cz.jonas.bakaplus.data.qero.QeroMessage
import cz.jonas.bakaplus.data.qero.QeroNotification
import cz.jonas.bakaplus.data.qero.QeroNotificationPreferences
import cz.jonas.bakaplus.data.qero.QeroPendingAttachment
import cz.jonas.bakaplus.data.qero.QeroReaction
import cz.jonas.bakaplus.data.qero.QeroStatus
import cz.jonas.bakaplus.data.qero.QeroUiState
import cz.jonas.bakaplus.data.qero.QeroWsState
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.navigation.blockPagerHorizontalDrag
import cz.jonas.bakaplus.ui.components.ContextMenuAction
import cz.jonas.bakaplus.ui.components.ContextMenuState
import cz.jonas.bakaplus.ui.components.CropPreset
import cz.jonas.bakaplus.ui.components.FastCard
import cz.jonas.bakaplus.ui.components.ImageCropDialog
import cz.jonas.bakaplus.ui.components.LocalWindowLayout
import cz.jonas.bakaplus.ui.components.RemoteImage
import cz.jonas.bakaplus.ui.components.RemoteImageCache
import cz.jonas.bakaplus.ui.components.StudentContextMenuSheet
import cz.jonas.bakaplus.ui.theme.LocalEnableBlur
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.theme.LocalTopBarInset
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val qeroTimeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm").withZone(ZoneId.systemDefault())
private val qeroDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("d. M. yyyy").withZone(ZoneId.systemDefault())

private fun formatQeroTime(raw: String): String = QeroManager.formatQeroTime(raw)

private fun formatQeroDate(raw: String): String {
    val ms = QeroManager.parseQeroTimestampMs(raw)
    if (ms <= 0L) return ""
    return qeroDateFmt.format(Instant.ofEpochMilli(ms))
}

private fun qeroDayKey(raw: String): String = QeroManager.formatQeroDayKey(raw)

private fun qeroDayLabel(raw: String): String = QeroManager.formatQeroDayLabel(raw)

private fun statusColor(status: QeroStatus): Color = when (status) {
    QeroStatus.ONLINE -> Color(0xFF22C55E)
    QeroStatus.AWAY -> Color(0xFFF59E0B)
    QeroStatus.BUSY -> Color(0xFFEF4444)
    QeroStatus.OFFLINE -> Color(0xFF64748B)
}

private fun qeroAttachmentPreviewLabel(attachments: List<QeroAttachment>): String {
    if (attachments.isEmpty()) return "Příloha"
    val first = attachments.first()
    val single = when {
        QeroAttachmentCompressor.isGifMime(first.contentType, first.fileName) -> "GIF"
        QeroAttachmentCompressor.isVideoMime(first.contentType, first.fileName) -> "Video"
        QeroAttachmentCompressor.isAudioMime(first.contentType, first.fileName) -> "Audio"
        QeroAttachmentCompressor.isInlineImageMime(first.contentType) -> "Obrázek"
        else -> first.fileName.ifBlank { "Soubor" }
    }
    return if (attachments.size == 1) single else "${attachments.size}× $single"
}

private fun qeroInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.isEmpty()) return "Q"
    if (parts.size == 1) return parts[0].take(2).uppercase()
    return "${parts[0].first()}${parts[1].first()}".uppercase()
}

private fun isEmojiOnlyQeroMessage(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty() || trimmed.length > 28) return false
    var hasEmoji = false
    var i = 0
    while (i < trimmed.length) {
        val cp = trimmed.codePointAt(i)
        val charCount = Character.charCount(cp)
        i += charCount
        if (Character.isWhitespace(cp)) continue
        // Reject letters, digits, and regular ASCII punctuation/symbols
        val type = Character.getType(cp)
        if (Character.isLetterOrDigit(cp)) return false
        val isEmojiModifierOrJoiner = cp == 0x200D || cp == 0xFE0F || cp == 0xFE0E ||
            cp in 0x1F3FB..0x1F3FF || cp in 0xE0020..0xE007F || cp == 0x20E3
        if (isEmojiModifierOrJoiner) continue
        val isEmojiCodePoint = cp in 0x1F000..0x1FAFF ||
            cp in 0x2600..0x27BF ||
            cp in 0x2300..0x23FF ||
            cp in 0x2B00..0x2BFF ||
            cp in 0x203C..0x3299 ||
            type == Character.OTHER_SYMBOL.toInt()
        if (!isEmojiCodePoint) return false
        hasEmoji = true
    }
    if (!hasEmoji) return false
    val iter = java.text.BreakIterator.getCharacterInstance()
    iter.setText(trimmed)
    var clusters = 0
    var start = iter.first()
    var end = iter.next()
    while (end != java.text.BreakIterator.DONE) {
        val seg = trimmed.substring(start, end)
        if (seg.isNotBlank()) clusters++
        start = end
        end = iter.next()
    }
    return clusters in 1..3
}

private data class QeroConfirmState(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val destructive: Boolean = true,
    val onConfirm: () -> Unit
)

private val markdownTokenRegex = Regex("(\\*\\*[^*]+\\*\\*|\\*[^*]+\\*|`[^`]+`|https?://\\S+)")

private fun formatQeroMarkdown(text: String, isMine: Boolean): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    val linkColor = if (isMine) Color(0xFFE0F2FE) else Color(0xFF60A5FA)
    val codeBg = if (isMine) Color.Black.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.12f)
    for (m in markdownTokenRegex.findAll(text)) {
        if (m.range.first > cursor) append(text.substring(cursor, m.range.first))
        val tok = m.value
        when {
            tok.startsWith("**") && tok.endsWith("**") && tok.length > 4 ->
                withStyle(SpanStyle(fontWeight = FontWeight.Black)) { append(tok.substring(2, tok.length - 2)) }
            tok.startsWith("*") && tok.endsWith("*") && tok.length > 2 ->
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(tok.substring(1, tok.length - 1)) }
            tok.startsWith("`") && tok.endsWith("`") && tok.length > 2 ->
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg)) { append(tok.substring(1, tok.length - 1)) }
            tok.startsWith("http") -> {
                val cleanHref = tok.trimEnd('.', ',', ';', ':', '!', '?', ')')
                val trailing = tok.substring(cleanHref.length)
                val linkStyle = TextLinkStyles(
                    style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
                )
                pushLink(LinkAnnotation.Url(url = cleanHref, styles = linkStyle))
                append(cleanHref)
                pop()
                if (trailing.isNotEmpty()) append(trailing)
            }
            else -> append(tok)
        }
        cursor = m.range.last + 1
    }
    if (cursor < text.length) append(text.substring(cursor))
}

@Composable
private fun QeroAvatar(
    name: String,
    avatarUrl: String?,
    size: Dp,
    status: QeroStatus? = null,
    tint: Color = Color(0xFF3B82F6),
    cornerRadius: Dp = (size.value * 0.30f).dp,
    ringColor: Color = MiuixTheme.colorScheme.surfaceContainer,
    outerBorderWidth: Dp = 0.dp,
    outerBorderColor: Color = Color.Transparent,
    onClick: (() -> Unit)? = null
) {
    val innerShape = RoundedCornerShape(cornerRadius)
    val outerShape = RoundedCornerShape(cornerRadius + outerBorderWidth)
    val totalSize = size + outerBorderWidth * 2
    Box(modifier = Modifier.size(totalSize)) {
        // Draw the outer ring behind both the avatar and the status dot so the border stroke never overlaps the dot
        if (outerBorderWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(outerBorderWidth, outerBorderColor, outerShape)
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(size)
                .clip(innerShape)
                .background(ringColor, innerShape)
                .background(tint.copy(alpha = 0.2f), innerShape)
                .border(0.75.dp, Color.White.copy(alpha = 0.10f), innerShape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        ) {
            RemoteImage(
                url = avatarUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                fallback = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ringColor)
                            .background(tint.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = qeroInitials(name),
                            fontSize = (size.value * 0.34f).sp,
                            fontWeight = FontWeight.Black,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            )
        }
        if (status != null) {
            val dotSize = (size.value * 0.28f).coerceIn(9f, 15f).dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dotSize)
                    .background(statusColor(status), CircleShape)
                    .border(2.dp, ringColor, CircleShape)
            )
        }
    }
}

@Composable
fun QeroChatScreen(
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    showHubBackButton: Boolean = false,
    onHubBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val qero by viewModel.qeroState.collectAsStateWithLifecycle()
    val manager = viewModel.qeroManager

    LaunchedEffect(Unit) {
        if (uiState.isOnline) {
            manager.retryIfPending()
        }
    }

    BackHandler(enabled = qero.activeChatId != null) {
        manager.closeChat()
    }

    val windowLayout = LocalWindowLayout.current
    var showProfileSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showChannelSheet by remember { mutableStateOf(false) }
    var editingChannel by remember { mutableStateOf<QeroChat?>(null) }
    var profileContactId by remember { mutableStateOf<String?>(null) }
    var previewImage by remember { mutableStateOf<Pair<String, String>?>(null) } // url to title
    var forwardPayload by remember { mutableStateOf<QeroForwardPayload?>(null) }
    var pendingScrollMessage by remember { mutableStateOf<Pair<String, String>?>(null) } // chatId to messageId
    val rootContext = LocalContext.current
    val rootFocusManager = LocalFocusManager.current
    val rootKeyboard = LocalSoftwareKeyboardController.current
    val anyRootModalOpen = showProfileSheet || showNotificationsSheet || profileContactId != null || showChannelSheet || qero.showFriendsPanel || previewImage != null || forwardPayload != null
    LaunchedEffect(uiState.pendingDeepLink, qero.isAuthenticated, qero.chats.size) {
        val link = uiState.pendingDeepLink ?: return@LaunchedEffect
        if (link.targetTab == "chat" && qero.isAuthenticated) {
            val targetChatId = link.chatId
            if (!targetChatId.isNullOrBlank() && qero.chats.any { it.id == targetChatId }) {
                val targetMsgId = link.messageId?.trim()?.takeIf { it.isNotBlank() }
                pendingScrollMessage = if (targetMsgId != null) targetChatId to targetMsgId else null
                manager.openChat(targetChatId)
                viewModel.consumeDeepLink()
            } else if (targetChatId.isNullOrBlank()) {
                viewModel.consumeDeepLink()
            }
        }
    }
    LaunchedEffect(anyRootModalOpen) {
        if (anyRootModalOpen) {
            rootFocusManager.clearFocus(force = true)
            rootKeyboard?.hide()
        }
    }

    val topBarInset = LocalTopBarInset.current
    Box(modifier = Modifier.fillMaxSize()) {
        if (!qero.isAuthenticated) {
            Box(modifier = Modifier.fillMaxSize().padding(top = topBarInset)) {
            when {
                qero.isOffline -> QeroOfflineCard(
                    onRetry = { manager.retryConnection() },
                    bottomPadding = bottomPadding
                )
                qero.initializing -> QeroConnectingCard(
                    bottomPadding = bottomPadding
                )
                qero.connectionError && qero.hasSavedSession -> QeroReconnectCard(
                    errorMessage = qero.authError,
                    onRetry = { manager.retryConnection() },
                    bottomPadding = bottomPadding
                )
                !qero.sessionChecked -> QeroConnectingCard(
                    bottomPadding = bottomPadding
                )
                else -> QeroAuthView(
                    qero = qero,
                    manager = manager,
                    centralUsername = uiState.centralUser?.username,
                    bottomPadding = bottomPadding
                )
            }
            }
        } else if (windowLayout.isExpandedWidth) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(if (windowLayout.isTabletWidth) 330.dp else 268.dp)
                        .fillMaxHeight()
                ) {
                    QeroHubView(
                        qero = qero,
                        manager = manager,
                        bottomPadding = bottomPadding,
                        onOpenFriends = { manager.setShowFriendsPanel(true) },
                        onOpenNotifications = {
                            manager.loadNotifications()
                            showNotificationsSheet = true
                        },
                        onOpenProfile = {
                            manager.loadSessions()
                            manager.loadNotificationSettings()
                            showProfileSheet = true
                        },
                        onOpenContactProfile = { cid -> profileContactId = cid },
                        onCreateChannel = {
                            editingChannel = null
                            showChannelSheet = true
                        },
                        onEditChannel = { ch ->
                            editingChannel = ch
                            showChannelSheet = true
                        },
                        onNotify = viewModel::notifyToast,
                        onOpenMessageResult = { cid, mid ->
                            pendingScrollMessage = cid to mid
                            manager.openChat(cid)
                        }
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.14f))
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    if (qero.activeChatId != null) {
                        val activeScrollMsgId = pendingScrollMessage
                            ?.takeIf { it.first == qero.activeChatId }
                            ?.second
                        QeroThreadView(
                            qero = qero,
                            manager = manager,
                            bottomPadding = bottomPadding,
                            applyStatusBarPadding = false,
                            showBackButton = false,
                            pendingScrollMessageId = activeScrollMsgId,
                            onConsumeScrollMessage = { pendingScrollMessage = null },
                            onNotify = viewModel::notifyToast,
                            onOpenContactProfile = { cid -> profileContactId = cid },
                            onPreviewImage = { url, title -> previewImage = url to title },
                            onForward = { payload -> forwardPayload = payload },
                            onCreateChannel = {
                                editingChannel = null
                                showChannelSheet = true
                            },
                            onEditChannel = { ch ->
                                editingChannel = ch
                                showChannelSheet = true
                            }
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Vyber konverzaci nebo kanál vlevo",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Keep last thread snapshot alive so closing slide-out stays visually intact
            var lastThreadState by remember { mutableStateOf(qero) }
            if (qero.activeChatId != null && qero.activeChat != null) {
                lastThreadState = qero
            }
            AnimatedContent(
                targetState = qero.activeChatId,
                transitionSpec = {
                    val opening = initialState == null && targetState != null
                    val closing = initialState != null && targetState == null
                    when {
                        opening -> (slideInHorizontally(
                            animationSpec = tween(230, easing = FastOutSlowInEasing),
                            initialOffsetX = { full -> full / 3 }
                        ) + fadeIn(tween(190))) togetherWith (slideOutHorizontally(
                            animationSpec = tween(230, easing = FastOutSlowInEasing),
                            targetOffsetX = { full -> -full / 5 }
                        ) + fadeOut(tween(160)))
                        closing -> (slideInHorizontally(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            initialOffsetX = { full -> -full / 5 }
                        ) + fadeIn(tween(190))) togetherWith (slideOutHorizontally(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            targetOffsetX = { full -> full / 3 }
                        ) + fadeOut(tween(160)))
                        else -> fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                    }
                },
                label = "qero_hub_thread_transition"
            ) { targetChatId ->
                if (targetChatId != null) {
                    val threadState = if (qero.activeChatId == targetChatId && qero.activeChat != null) qero else lastThreadState
                    val activeScrollMsgId = pendingScrollMessage
                        ?.takeIf { it.first == targetChatId }
                        ?.second
                    QeroThreadView(
                        qero = threadState,
                        manager = manager,
                        bottomPadding = bottomPadding,
                        applyStatusBarPadding = true,
                        showBackButton = true,
                        pendingScrollMessageId = activeScrollMsgId,
                        onConsumeScrollMessage = { pendingScrollMessage = null },
                        onNotify = viewModel::notifyToast,
                        onOpenContactProfile = { cid -> profileContactId = cid },
                        onPreviewImage = { url, title -> previewImage = url to title },
                        onForward = { payload -> forwardPayload = payload },
                        onCreateChannel = {
                            editingChannel = null
                            showChannelSheet = true
                        },
                        onEditChannel = { ch ->
                            editingChannel = ch
                            showChannelSheet = true
                        }
                    )
                } else {
                    QeroHubView(
                        qero = qero,
                        manager = manager,
                        bottomPadding = bottomPadding,
                        applyStatusBarPadding = !windowLayout.isExpandedWidth,
                        showBackButton = showHubBackButton,
                        onBack = onHubBack,
                        onOpenFriends = { manager.setShowFriendsPanel(true) },
                        onOpenNotifications = {
                            manager.loadNotifications()
                            showNotificationsSheet = true
                        },
                        onOpenProfile = {
                            manager.loadSessions()
                            manager.loadNotificationSettings()
                            showProfileSheet = true
                        },
                        onOpenContactProfile = { cid -> profileContactId = cid },
                        onCreateChannel = {
                            editingChannel = null
                            showChannelSheet = true
                        },
                        onEditChannel = { ch ->
                            editingChannel = ch
                            showChannelSheet = true
                        },
                        onNotify = viewModel::notifyToast,
                        onOpenMessageResult = { cid, mid ->
                            pendingScrollMessage = cid to mid
                            manager.openChat(cid)
                        }
                    )
                }
            }
        }
    }

    QeroFriendsSheet(
        show = qero.showFriendsPanel,
        qero = qero,
        manager = manager,
        onNotify = viewModel::notifyToast,
        onOpenContact = { cid ->
            manager.setShowFriendsPanel(false)
            profileContactId = cid
        },
        onDismiss = { manager.setShowFriendsPanel(false) }
    )

    QeroContactProfileSheet(
        contact = profileContactId?.let { id -> qero.contacts.firstOrNull { it.id == id } },
        qero = qero,
        manager = manager,
        onPreviewImage = { url, title -> previewImage = url to title },
        onOpenChat = { chatId ->
            profileContactId = null
            manager.openChat(chatId)
        },
        onCreateChannel = {
            editingChannel = null
            showChannelSheet = true
        },
        onEditChannel = { ch ->
            editingChannel = ch
            showChannelSheet = true
        },
        onDismiss = { profileContactId = null }
    )

    QeroChannelSheet(
        show = showChannelSheet,
        qero = qero,
        editing = editingChannel,
        manager = manager,
        onNotify = viewModel::notifyToast,
        onDismiss = { showChannelSheet = false }
    )

    QeroProfileSheet(
        show = showProfileSheet,
        qero = qero,
        manager = manager,
        onPreviewImage = { url, title -> previewImage = url to title },
        onNotify = viewModel::notifyToast,
        onDismiss = { showProfileSheet = false }
    )

    QeroNotificationsSheet(
        show = showNotificationsSheet,
        qero = qero,
        manager = manager,
        onOpenChat = { cid ->
            showNotificationsSheet = false
            manager.openChat(cid)
        },
        onOpenFriends = {
            showNotificationsSheet = false
            manager.setShowFriendsPanel(true)
        },
        onDismiss = { showNotificationsSheet = false }
    )

    previewImage?.let { (url, title) ->
        Dialog(
            onDismissRequest = { previewImage = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            var zoom by remember(url) { mutableFloatStateOf(1f) }
            var panX by remember(url) { mutableFloatStateOf(0f) }
            var panY by remember(url) { mutableFloatStateOf(0f) }
            var showImageMenu by remember(url) { mutableStateOf(false) }
            val safeFileName = title.ifBlank { "obrazek.jpg" }
            val guessedMime = when (safeFileName.substringAfterLast('.', "").lowercase()) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                else -> "image/jpeg"
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.96f))
                    .pointerInput(url) {
                        detectTapGestures(
                            onTap = {
                                if (zoom <= 1.05f) previewImage = null
                            },
                            onDoubleTap = {
                                if (zoom > 1.2f) {
                                    zoom = 1f
                                    panX = 0f
                                    panY = 0f
                                } else {
                                    zoom = 2.5f
                                }
                            }
                        )
                    }
                    .pointerInput(url) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                            if (nextZoom <= 1.01f) {
                                zoom = 1f
                                panX = 0f
                                panY = 0f
                            } else {
                                val maxPanX = (size.width * (nextZoom - 1f)) / 2f
                                val maxPanY = (size.height * (nextZoom - 1f)) / 2f
                                zoom = nextZoom
                                panX = (panX + pan.x).coerceIn(-maxPanX, maxPanX)
                                panY = (panY + pan.y).coerceIn(-maxPanY, maxPanY)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val isFullscreenGif = url.substringBefore('?').endsWith(".gif", ignoreCase = true) ||
                    title.endsWith(".gif", ignoreCase = true)
                val viewerMod = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 72.dp)
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = panX
                        translationY = panY
                    }
                if (isFullscreenGif) {
                    QeroAnimatedGifImage(
                        urlOrUri = url,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        authToken = manager.getCurrentAuthToken(),
                        modifier = viewerMod
                    )
                } else {
                    RemoteImage(
                        url = url,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        maxDimPx = 2048,
                        authToken = manager.getCurrentAuthToken(),
                        modifier = viewerMod
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable {
                                    manager.saveMediaToDownloads(rootContext, url, safeFileName, guessedMime)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Download,
                                contentDescription = "Stáhnout",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .clickable { showImageMenu = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = "Další možnosti",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showImageMenu,
                                onDismissRequest = { showImageMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Uložit do Stažených") },
                                    leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                    onClick = {
                                        showImageMenu = false
                                        manager.saveMediaToDownloads(rootContext, url, safeFileName, guessedMime)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Přeposlat v Qeru") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Forward, contentDescription = null) },
                                    onClick = {
                                        showImageMenu = false
                                        previewImage = null
                                        forwardPayload = QeroForwardPayload(
                                            text = "",
                                            attachmentUrl = url,
                                            fileName = safeFileName,
                                            contentType = guessedMime
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Sdílet") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                    onClick = {
                                        showImageMenu = false
                                        manager.shareRemoteMedia(rootContext, url, safeFileName, guessedMime)
                                    }
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable { previewImage = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Zavřít",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Text(
                    text = if (zoom > 1.05f) "Dvojitým klepnutím oddálíš" else "Dvojitým klepnutím nebo roztažením přiblížíš",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.5.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 18.dp)
                )
            }
        }
    }

    OverlayBottomSheet(
        show = forwardPayload != null,
        backgroundColor = LocalStudentColors.current.sheetBackground,
        onDismissRequest = { forwardPayload = null }
    ) {
        val payload = forwardPayload ?: return@OverlayBottomSheet
        val contactsById = remember(qero.contacts) { qero.contacts.associateBy { it.id } }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Přeposlat do chatu", fontSize = 17.sp, fontWeight = FontWeight.Black)
            if (payload.fileName.isNotBlank() && !payload.attachmentUrl.isNullOrBlank()) {
                Text(
                    text = payload.fileName,
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (payload.text.isNotBlank()) {
                Text(
                    text = payload.text,
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (qero.chats.isEmpty()) {
                Text(
                    text = "Zatím nemáš žádné chaty.",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    qero.chats.forEach { targetChat ->
                        val contactName = contactsById[targetChat.contactId]?.name ?: "Kontakt"
                        val label = if (targetChat.global) contactName else "$contactName · #${targetChat.name}"
                        SheetActionRow(Icons.AutoMirrored.Rounded.Chat, label) {
                            val p = payload
                            forwardPayload = null
                            manager.forwardToChat(
                                context = rootContext,
                                targetChatId = targetChat.id,
                                text = p.text,
                                attachmentUrl = p.attachmentUrl,
                                fileName = p.fileName,
                                contentType = p.contentType
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QeroOfflineCard(
    onRetry: () -> Unit,
    bottomPadding: PaddingValues
) {
    val sem = LocalStudentColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 24.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        FastCard(modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(sem.accentBlue.copy(alpha = 0.14f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = sem.accentBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text("Jsi offline", fontSize = 18.sp, fontWeight = FontWeight.Black)
                Text(
                    text = "Qero chat vyžaduje připojení k internetu. Aplikace se na pozadí automaticky pokouší znovu připojit, jakmile budeš online.",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Zkusit znovu", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun QeroConnectingCard(
    bottomPadding: PaddingValues
) {
    val sem = LocalStudentColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 24.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        FastCard(modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(30.dp),
                    color = sem.accentBlue,
                    strokeWidth = 2.8.dp
                )
                Text(
                    text = "Připojování k Qero…",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
    }
}

@Composable
private fun QeroReconnectCard(
    errorMessage: String?,
    onRetry: () -> Unit,
    bottomPadding: PaddingValues
) {
    val sem = LocalStudentColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 24.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        FastCard(modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(sem.accentBlue.copy(alpha = 0.14f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = sem.accentBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "Nepodařilo se připojit k Qero",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Text(
                    text = "Tvůj účet zůstává přihlášený. Jakmile bude server dostupný, chat se připojí automaticky.",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        fontSize = 11.5.sp,
                        color = sem.danger,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Zkusit znovu", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun QeroAuthView(
    qero: QeroUiState,
    manager: QeroManager,
    centralUsername: String? = null,
    bottomPadding: PaddingValues
) {
    val sem = LocalStudentColors.current
    val isDark = sem.isDark
    val haptic = LocalHaptic.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    var mode by remember { mutableIntStateOf(0) } // 0=Login, 1=Register, 2=Password reset
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var agreeTerms by remember { mutableStateOf(false) }
    var ageConfirmed by remember { mutableStateOf(false) }
    var forgotStep by remember { mutableIntStateOf(0) }
    var resetToken by remember { mutableStateOf("") }
    var resetPw by remember { mutableStateOf("") }
    var showResetPassword by remember { mutableStateOf(false) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var localErr by remember { mutableStateOf<String?>(null) }
    var captchaToken by remember { mutableStateOf("") }
    var captchaError by remember { mutableStateOf<String?>(null) }
    var captchaResetNonce by remember { mutableIntStateOf(0) }
    var lastObservedAuthErr by remember { mutableStateOf(qero.authError) }

    val needsCaptcha = mode == 0 || mode == 1 || (mode == 2 && forgotStep == 0)

    LaunchedEffect(qero.authError) {
        if (qero.authError != null && qero.authError != lastObservedAuthErr) {
            captchaToken = ""
            captchaResetNonce++
        }
        lastObservedAuthErr = qero.authError
    }

    val surfaceBg = if (isDark) Color(0xFF121215) else Color.White
    val borderColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val subText = if (isDark) Color.White.copy(alpha = 0.54f) else Color(0xFF71717A)
    val primaryBg = if (isDark) Color.White else Color(0xFF18181B)
    val primaryFg = if (isDark) Color(0xFF09090B) else Color.White
    val qeroAccent = Color(0xFF8B5CF6)
    val qeroAccentText = if (isDark) Color(0xFFC4B5FD) else Color(0xFF6D28D9)

    val switchMode: (Int) -> Unit = { next ->
        if (mode != next) {
            haptic("tick")
            mode = next
            infoMsg = null
            localErr = null
            forgotStep = 0
            showPassword = false
            showConfirmPassword = false
            showResetPassword = false
            captchaToken = ""
            captchaError = null
            captchaResetNonce++
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                focusManager.clearFocus()
                keyboard?.hide()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 20.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 28.dp
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero header mirroring Student+ LoginScreen
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .background(qeroAccent.copy(alpha = if (isDark) 0.18f else 0.12f), RoundedCornerShape(16.dp))
                        .border(1.dp, qeroAccent.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = null,
                        tint = qeroAccentText,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Qero",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isDark) Color.White else Color(0xFF18181B)
                    )
                    Box(
                        modifier = Modifier
                            .background(qeroAccent, RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "CHAT",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .background(
                            if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                            RoundedCornerShape(999.dp)
                        )
                        .border(1.dp, borderColor, RoundedCornerShape(999.dp))
                        .padding(horizontal = 11.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Powered by Qero",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = subText
                    )
                }

                Text(
                    text = when (mode) {
                        1 -> if (!centralUsername.isNullOrBlank()) {
                            "Vytvoř si účet v Qero – propojí se automaticky s @$centralUsername."
                        } else {
                            "Vytvoř si účet v Qero a začni psát se spolužáky."
                        }
                        2 -> if (forgotStep == 0) {
                            "Zadej e-mail svého účtu Qero a pošleme ti kód pro obnovu hesla."
                        } else {
                            "Zadej kód z e-mailu a zvol si nové heslo."
                        }
                        else -> "Přihlas se ke svému účtu Qero a pokračuj v konverzacích."
                    },
                    fontSize = 12.sp,
                    color = subText,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp,
                    modifier = Modifier.widthIn(max = 310.dp)
                )
            }

            // Sliding pill segmented switcher (Login | Register) or password reset header
            if (mode == 0 || mode == 1) {
                val trackBg = if (isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFECEEF1)
                val trackBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                val pillBg = if (isDark) Color(0xFF2D2D36) else Color.White
                val pillBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f)
                val activeLabelColor = if (isDark) Color.White else Color(0xFF18181B)
                val inactiveLabelColor = if (isDark) Color.White.copy(alpha = 0.56f) else Color(0xFF71717A)
                val loginLabelColor by animateColorAsState(
                    targetValue = if (mode == 0) activeLabelColor else inactiveLabelColor,
                    animationSpec = tween(durationMillis = 180),
                    label = "qeroLoginLabelColor"
                )
                val registerLabelColor by animateColorAsState(
                    targetValue = if (mode == 1) activeLabelColor else inactiveLabelColor,
                    animationSpec = tween(durationMillis = 180),
                    label = "qeroRegisterLabelColor"
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(trackBg, CircleShape)
                        .border(1.dp, trackBorder, CircleShape)
                        .padding(4.dp)
                ) {
                    val halfW = maxWidth / 2
                    val halfWPx = with(LocalDensity.current) { halfW.toPx() }
                    val slideState = animateFloatAsState(
                        targetValue = if (mode == 1) 1f else 0f,
                        animationSpec = spring(
                            stiffness = Spring.StiffnessMediumLow,
                            dampingRatio = 0.86f
                        ),
                        label = "qeroAuthTabSlide"
                    )
                    Box(
                        modifier = Modifier
                            .graphicsLayer { translationX = slideState.value * halfWPx }
                            .width(halfW)
                            .height(40.dp)
                            .shadow(
                                elevation = if (isDark) 4.dp else 3.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.12f),
                                spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.12f)
                            )
                            .background(pillBg, CircleShape)
                            .border(1.dp, pillBorder, CircleShape)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { switchMode(0) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Přihlášení",
                                fontSize = 13.5.sp,
                                fontWeight = if (mode == 0) FontWeight.SemiBold else FontWeight.Medium,
                                color = loginLabelColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { switchMode(1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Registrace",
                                fontSize = 13.5.sp,
                                fontWeight = if (mode == 1) FontWeight.SemiBold else FontWeight.Medium,
                                color = registerLabelColor
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(surfaceBg, RoundedCornerShape(12.dp))
                        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Obnovení hesla",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .background(
                                    if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${forgotStep + 1}/2",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = subText
                            )
                        }
                    }
                    Text(
                        text = "← Zpět",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = qeroAccentText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { switchMode(0) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            // Form fields with subtle mode transition
            AnimatedContent(
                targetState = mode to forgotStep,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInHorizontally(tween(200)) { if (targetState.first >= initialState.first) it / 8 else -it / 8 })
                        .togetherWith(fadeOut(tween(140)) + slideOutHorizontally(tween(160)) { if (targetState.first >= initialState.first) -it / 8 else it / 8 })
                },
                label = "qeroAuthFormContent",
                modifier = Modifier.fillMaxWidth()
            ) { (curMode, curForgotStep) ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!centralUsername.isNullOrBlank() && curMode == 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(qeroAccent.copy(alpha = if (isDark) 0.11f else 0.08f), RoundedCornerShape(12.dp))
                                .border(1.dp, qeroAccent.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = qeroAccentText,
                                modifier = Modifier.size(16.dp).padding(top = 1.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Automatické propojení se Student+",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFFEDE9FE) else Color(0xFF4C1D95)
                                )
                                Text(
                                    text = "Propojí se s účtem @$centralUsername – na dalších zařízeních se už nemusíš přihlašovat znovu.",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = if (isDark) Color(0xFFDDD6FE).copy(alpha = 0.78f) else Color(0xFF5B21B6).copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    when (curMode) {
                        0 -> {
                            QeroAuthInput(
                                value = email,
                                onValueChange = { email = it },
                                placeholder = "E-mail účtu Qero",
                                icon = Icons.Rounded.Email,
                                isDark = isDark,
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            )
                            QeroAuthInput(
                                value = password,
                                onValueChange = { password = it },
                                placeholder = "Heslo",
                                icon = Icons.Rounded.Lock,
                                isDark = isDark,
                                isPassword = !showPassword,
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                                trailing = {
                                    if (password.isNotEmpty()) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Zobrazit heslo",
                                            tint = subText,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { showPassword = !showPassword }
                                        )
                                    }
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "Zapomenuté heslo?",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = qeroAccentText,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { switchMode(2) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        1 -> {
                            QeroAuthInput(
                                value = name,
                                onValueChange = { name = it },
                                placeholder = "Přezdívka (3–20 znaků)",
                                icon = Icons.Rounded.Person,
                                isDark = isDark,
                                imeAction = ImeAction.Next
                            )
                            QeroAuthInput(
                                value = email,
                                onValueChange = { email = it },
                                placeholder = "E-mail",
                                icon = Icons.Rounded.Email,
                                isDark = isDark,
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            )
                            QeroAuthInput(
                                value = password,
                                onValueChange = { password = it },
                                placeholder = "Heslo (6–50 znaků, bez emoji)",
                                icon = Icons.Rounded.Lock,
                                isDark = isDark,
                                isPassword = !showPassword,
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next,
                                trailing = {
                                    if (password.isNotEmpty()) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Zobrazit heslo",
                                            tint = subText,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { showPassword = !showPassword }
                                        )
                                    }
                                }
                            )
                            QeroAuthInput(
                                value = confirmPw,
                                onValueChange = { confirmPw = it },
                                placeholder = "Potvrzení hesla",
                                icon = Icons.Rounded.Lock,
                                isDark = isDark,
                                isPassword = !showConfirmPassword,
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                                trailing = {
                                    if (confirmPw.isNotEmpty()) {
                                        Icon(
                                            imageVector = if (showConfirmPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Zobrazit heslo",
                                            tint = subText,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { showConfirmPassword = !showConfirmPassword }
                                        )
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            QeroAuthCheckboxRow(
                                checked = agreeTerms,
                                isDark = isDark,
                                onToggle = {
                                    haptic("tick")
                                    agreeTerms = !agreeTerms
                                }
                            ) {
                                val labelColor = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF52525B)
                                val linkColor = if (isDark) Color.White.copy(alpha = 0.94f) else Color(0xFF18181B)
                                val termsText = remember(labelColor, linkColor) {
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(color = labelColor)) {
                                            append("Souhlasím s ")
                                        }
                                        pushLink(
                                            LinkAnnotation.Url(
                                                url = "https://qero.chat/conditions",
                                                styles = TextLinkStyles(
                                                    style = SpanStyle(
                                                        color = linkColor,
                                                        textDecoration = TextDecoration.Underline,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                )
                                            )
                                        )
                                        append("podmínkami používání")
                                        pop()
                                    }
                                }
                                Text(
                                    text = termsText,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }

                            QeroAuthCheckboxRow(
                                checked = ageConfirmed,
                                isDark = isDark,
                                onToggle = {
                                    haptic("tick")
                                    ageConfirmed = !ageConfirmed
                                }
                            ) {
                                Text(
                                    text = "Potvrzuji, že splňuji věkovou hranici dle podmínek",
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF52525B)
                                )
                            }
                        }

                        else -> {
                            if (curForgotStep == 0) {
                                QeroAuthInput(
                                    value = email,
                                    onValueChange = { email = it },
                                    placeholder = "E-mail účtu Qero",
                                    icon = Icons.Rounded.Email,
                                    isDark = isDark,
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Done
                                )
                            } else {
                                QeroAuthInput(
                                    value = resetToken,
                                    onValueChange = { resetToken = it },
                                    placeholder = "Kód / token z e-mailu",
                                    icon = Icons.Rounded.Key,
                                    isDark = isDark,
                                    imeAction = ImeAction.Next
                                )
                                QeroAuthInput(
                                    value = resetPw,
                                    onValueChange = { resetPw = it },
                                    placeholder = "Nové heslo (6–50 znaků)",
                                    icon = Icons.Rounded.Lock,
                                    isDark = isDark,
                                    isPassword = !showResetPassword,
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done,
                                    trailing = {
                                        if (resetPw.isNotEmpty()) {
                                            Icon(
                                                imageVector = if (showResetPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "Zobrazit heslo",
                                                tint = subText,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable { showResetPassword = !showResetPassword }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (needsCaptcha) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(surfaceBg, RoundedCornerShape(12.dp))
                            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        QeroTurnstileWidget(
                            siteKey = QeroManager.QERO_TURNSTILE_SITE_KEY,
                            isDark = isDark,
                            resetNonce = captchaResetNonce,
                            onToken = { tok ->
                                captchaToken = tok
                                if (tok.isNotBlank()) captchaError = null
                            },
                            onError = { code ->
                                captchaToken = ""
                                captchaError = when (code) {
                                    "script" -> "Nepodařilo se načíst ověření proti robotům (zkontroluj síť nebo adblocker)."
                                    "110200" -> "Doména není u tohoto Turnstile klíče povolená (chyba 110200)."
                                    "110100", "400020" -> "Neplatný Turnstile site key (chyba $code)."
                                    null -> null
                                    else -> "Ověření proti robotům selhalo ($code)."
                                }
                            }
                        )
                    }
                    if (!captchaError.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(sem.danger.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                .border(1.dp, sem.danger.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = captchaError!!,
                                fontSize = 11.sp,
                                color = if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Obnovit",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = qeroAccentText,
                                modifier = Modifier
                                    .clickable {
                                        captchaError = null
                                        captchaToken = ""
                                        captchaResetNonce++
                                    }
                                    .padding(start = 10.dp, top = 2.dp, bottom = 2.dp)
                            )
                        }
                    }
                }
            }

            val err = localErr ?: qero.authError
            if (!err.isNullOrBlank()) {
                QeroAuthBanner(
                    message = err,
                    isError = true,
                    isDark = isDark
                )
            }
            if (!infoMsg.isNullOrBlank()) {
                QeroAuthBanner(
                    message = infoMsg!!,
                    isError = false,
                    isDark = isDark
                )
            }

            // Primary submit button (matches Student+ LoginScreen monochrome primary style)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (qero.authLoading) primaryBg.copy(alpha = 0.65f) else primaryBg,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable(enabled = !qero.authLoading) {
                        focusManager.clearFocus()
                        keyboard?.hide()
                        localErr = null
                        when (mode) {
                            0 -> manager.loginWithPassword(email, password, captchaToken = captchaToken)
                            1 -> {
                                if (password != confirmPw) localErr = "Hesla se neshodují."
                                else manager.register(name, email, password, agreeTerms, ageConfirmed, captchaToken = captchaToken)
                            }
                            else -> {
                                if (forgotStep == 0) {
                                    manager.forgotPassword(email, captchaToken = captchaToken) { ok, msg ->
                                        infoMsg = msg
                                        if (ok) forgotStep = 1
                                        else {
                                            captchaToken = ""
                                            captchaResetNonce++
                                        }
                                    }
                                } else {
                                    manager.resetPassword(resetToken, resetPw) { ok, msg ->
                                        infoMsg = msg
                                        if (ok) {
                                            mode = 0
                                            forgotStep = 0
                                            resetToken = ""
                                            resetPw = ""
                                        }
                                    }
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (qero.authLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = primaryFg
                        )
                    }
                    Text(
                        text = if (qero.authLoading) "Pracuji…" else when (mode) {
                            0 -> "Přihlásit se"
                            1 -> "Vytvořit účet"
                            else -> if (forgotStep == 0) "Odeslat kód pro obnovu" else "Nastavit nové heslo"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryFg
                    )
                }
            }
        }
    }
}

@Composable
private fun QeroAuthInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isDark: Boolean,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    trailing: (@Composable () -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val bg = if (isDark) Color(0xFF121215) else Color.White
    val borderTarget = when {
        focused -> if (isDark) Color.White.copy(alpha = 0.34f) else Color(0xFF18181B).copy(alpha = 0.36f)
        else -> if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)
    }
    val border by animateColorAsState(
        targetValue = borderTarget,
        animationSpec = tween(durationMillis = 150),
        label = "qeroAuthInputBorder"
    )
    val hint = if (isDark) Color.White.copy(alpha = 0.36f) else Color(0xFFA1A1AA)
    val iconTint = if (focused) {
        if (isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF18181B)
    } else hint

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg, RoundedCornerShape(12.dp))
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .padding(horizontal = 13.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = hint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = imeAction
                ),
                visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                textStyle = TextStyle(
                    color = if (isDark) Color.White else Color(0xFF18181B),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                cursorBrush = SolidColor(if (isDark) Color.White else Color(0xFF18181B)),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
            )
        }
        trailing?.invoke()
    }
}

@Composable
private fun QeroAuthCheckboxRow(
    checked: Boolean,
    isDark: Boolean,
    onToggle: () -> Unit,
    label: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(
                    if (checked) {
                        if (isDark) Color.White else Color(0xFF18181B)
                    } else Color.Transparent,
                    RoundedCornerShape(6.dp)
                )
                .border(
                    width = 1.5.dp,
                    color = if (checked) {
                        if (isDark) Color.White else Color(0xFF18181B)
                    } else {
                        if (isDark) Color.White.copy(alpha = 0.28f) else Color(0xFFA1A1AA)
                    },
                    shape = RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (isDark) Color(0xFF09090B) else Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            label()
        }
    }
}

@Composable
private fun QeroAuthBanner(
    message: String,
    isError: Boolean,
    isDark: Boolean
) {
    val accent = if (isError) Color(0xFFEF4444) else Color(0xFF10B981)
    val textColor = when {
        isError && isDark -> Color(0xFFF87171)
        isError -> Color(0xFFB91C1C)
        isDark -> Color(0xFF6EE7B7)
        else -> Color(0xFF047857)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(accent.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            textAlign = TextAlign.Center,
            lineHeight = 16.sp
        )
    }
}

private class QeroTurnstileBridge(
    private val mainHandler: Handler,
    private val onToken: (String) -> Unit,
    private val onError: (String?) -> Unit
) {
    @JavascriptInterface
    fun onVerified(token: String) {
        mainHandler.post { onToken(token) }
    }

    @JavascriptInterface
    fun onExpired() {
        mainHandler.post { onToken("") }
    }

    @JavascriptInterface
    fun onFailed(code: String) {
        mainHandler.post { onError(code) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun QeroTurnstileWidget(
    siteKey: String,
    isDark: Boolean,
    resetNonce: Int,
    onToken: (String) -> Unit,
    onError: (String?) -> Unit
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val theme = if (isDark) "dark" else "light"

    val html = remember(siteKey, theme) {
        """
        <!doctype html>
        <html>
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width,initial-scale=1" />
          <style>
            html, body {
              margin: 0; padding: 0;
              background: transparent;
              display: flex; align-items: center; justify-content: center;
              min-height: 65px; overflow: hidden;
            }
          </style>
          <script src="https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit" async defer onload="initTs()" onerror="if(window.TurnstileBridge){window.TurnstileBridge.onFailed('script');}"></script>
        </head>
        <body>
          <div id="ts"></div>
          <script>
            var widgetId = null;
            function initTs() {
              if (!window.turnstile) return;
              try {
                widgetId = window.turnstile.render('#ts', {
                  sitekey: '$siteKey',
                  theme: '$theme',
                  callback: function(tok) {
                    if (window.TurnstileBridge) window.TurnstileBridge.onVerified(tok || '');
                  },
                  'expired-callback': function() {
                    if (window.TurnstileBridge) window.TurnstileBridge.onExpired();
                  },
                  'error-callback': function(code) {
                    if (window.TurnstileBridge) window.TurnstileBridge.onFailed(code ? String(code) : 'unknown');
                    return true;
                  }
                });
              } catch (e) {
                if (window.TurnstileBridge) window.TurnstileBridge.onFailed('render');
              }
            }
            window.resetTurnstile = function() {
              if (window.turnstile && widgetId !== null) {
                try { window.turnstile.reset(widgetId); } catch (e) {}
              } else if (window.turnstile) {
                initTs();
              }
            };
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    val webView = remember(context) {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.setSupportZoom(false)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            webViewClient = WebViewClient()
            addJavascriptInterface(
                QeroTurnstileBridge(
                    mainHandler = mainHandler,
                    onToken = onToken,
                    onError = onError
                ),
                "TurnstileBridge"
            )
            tag = Pair("", -1) // (loadedHtml, lastResetNonce)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            runCatching {
                webView.removeJavascriptInterface("TurnstileBridge")
                webView.stopLoading()
                webView.destroy()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { webView },
            update = { view ->
                @Suppress("UNCHECKED_CAST")
                val state = view.tag as? Pair<String, Int> ?: Pair("", -1)
                if (state.first != html) {
                    view.tag = Pair(html, resetNonce)
                    view.loadDataWithBaseURL(
                        "https://studentplus.cz/",
                        html,
                        "text/html",
                        "UTF-8",
                        null
                    )
                } else if (state.second != resetNonce) {
                    view.tag = Pair(html, resetNonce)
                    view.evaluateJavascript("window.resetTurnstile && window.resetTurnstile();", null)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QeroHubView(
    qero: QeroUiState,
    manager: QeroManager,
    bottomPadding: PaddingValues,
    applyStatusBarPadding: Boolean = false,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    onOpenFriends: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onOpenProfile: () -> Unit,
    onOpenContactProfile: (String) -> Unit,
    onCreateChannel: () -> Unit,
    onEditChannel: (QeroChat) -> Unit = {},
    onNotify: (String, Boolean) -> Unit = { _, _ -> },
    onOpenMessageResult: (chatId: String, messageId: String) -> Unit = { cid, _ -> manager.openChat(cid) }
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var contextMenuState by remember { mutableStateOf<ContextMenuState?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isScanningOlderGlobal by remember { mutableStateOf(false) }
    var globalScanHint by remember { mutableStateOf<String?>(null) }
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            delay(80L)
            runCatching { searchFocusRequester.requestFocus() }
        } else {
            globalScanHint = null
        }
    }
    LaunchedEffect(searchQuery) {
        globalScanHint = null
    }
    val me = qero.user ?: return
    val subtleBorder = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val sortedContacts = remember(qero.contacts, qero.chats, qero.lastMessageTsByChat) {
        qero.sortedContacts
    }
    val selectedContact = remember(sortedContacts, qero.selectedContactId) {
        qero.selectedContactId?.let { id -> sortedContacts.firstOrNull { it.id == id } } ?: sortedContacts.firstOrNull()
    }
    val selectedIdx = remember(sortedContacts, selectedContact?.id) {
        if (selectedContact == null) 0
        else sortedContacts.indexOfFirst { it.id == selectedContact.id }.coerceAtLeast(0)
    }
    val hubPagerState = rememberPagerState(
        initialPage = selectedIdx,
        pageCount = { sortedContacts.size.coerceAtLeast(1) }
    )
    LaunchedEffect(selectedIdx, sortedContacts.size) {
        if (sortedContacts.isNotEmpty() && selectedIdx in sortedContacts.indices && hubPagerState.currentPage != selectedIdx && !hubPagerState.isScrollInProgress) {
            hubPagerState.animateScrollToPage(selectedIdx)
        }
    }
    LaunchedEffect(hubPagerState.settledPage, sortedContacts) {
        val pageContact = sortedContacts.getOrNull(hubPagerState.settledPage) ?: return@LaunchedEffect
        if (pageContact.id != qero.selectedContactId) {
            manager.selectContact(pageContact.id)
        }
    }
    val contactsListState = rememberLazyListState()
    LaunchedEffect(selectedContact?.id, sortedContacts.size) {
        val id = selectedContact?.id ?: return@LaunchedEffect
        val idx = sortedContacts.indexOfFirst { it.id == id }
        if (idx >= 0 && contactsListState.layoutInfo.visibleItemsInfo.none { it.index == idx }) {
            contactsListState.animateScrollToItem(idx)
        }
    }
    val trimmedQuery = searchQuery.trim()
    val matchingContacts = remember(trimmedQuery, sortedContacts) {
        if (trimmedQuery.isBlank()) emptyList()
        else {
            val q = trimmedQuery.lowercase()
            sortedContacts.filter { c ->
                val name = if (c.deleted) "smazaný uživatel" else c.name.lowercase()
                name.contains(q) || c.statusText?.lowercase()?.contains(q) == true
            }
        }
    }
    val matchingChats = remember(trimmedQuery, qero.chats, sortedContacts) {
        if (trimmedQuery.isBlank()) emptyList()
        else {
            val q = trimmedQuery.lowercase()
            qero.chats.filter { ch ->
                ch.name.lowercase().contains(q)
            }.sortedWith(compareByDescending<QeroChat> { it.global }.thenBy { it.name.lowercase() })
        }
    }
    val matchingMessages = remember(trimmedQuery, qero.messagesByChat, qero.chats, sortedContacts) {
        if (trimmedQuery.length < 2) emptyList()
        else {
            val q = trimmedQuery.lowercase()
            val results = mutableListOf<Triple<QeroChat, QeroContact?, QeroMessage>>()
            for ((cid, msgs) in qero.messagesByChat) {
                val ch = qero.chats.firstOrNull { it.id == cid } ?: continue
                val c = sortedContacts.firstOrNull { it.id == ch.contactId }
                for (m in msgs.asReversed()) {
                    if (m.text.isNotBlank() && m.text.lowercase().contains(q)) {
                        results.add(Triple(ch, c, m))
                        if (results.size >= 40) break
                    }
                }
                if (results.size >= 40) break
            }
            results.sortedByDescending { QeroManager.parseQeroTimestampMs(it.third.createdAt) }
        }
    }

    val hubEnableBlur = LocalEnableBlur.current
    val hubBgColor = MiuixTheme.colorScheme.surface
    val hubBackdrop = if (hubEnableBlur && isRuntimeShaderSupported()) {
        rememberLayerBackdrop(backgroundColor = hubBgColor)
    } else null
    val peopleDockShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    val dockBaseBg = MiuixTheme.colorScheme.surfaceContainer
    val dockBlurModifier = if (hubBackdrop != null) {
        Modifier.textureBlur(
            backdrop = hubBackdrop,
            shape = peopleDockShape,
            colors = BlurColors(
                listOf(BlendColorEntry(dockBaseBg.copy(alpha = 0.72f)))
            )
        )
    } else Modifier
    val dockSurfaceColor = if (hubBackdrop != null) Color.Transparent else dockBaseBg
    val hubDensity = LocalDensity.current
    var dockHeightPx by remember { mutableIntStateOf(0) }
    val dockHeightDp = with(hubDensity) { dockHeightPx.toDp() }.let { if (it > 0.dp) it else 112.dp + bottomPadding.calculateBottomPadding() }
    var hubTopBarHeightPx by remember { mutableIntStateOf(0) }
    val statusTopDp = if (applyStatusBarPadding) WindowInsets.statusBars.asPaddingValues().calculateTopPadding() else 0.dp
    val hubTopBarHeightDp = with(hubDensity) { hubTopBarHeightPx.toDp() }.let { if (it > 0.dp) it else statusTopDp + 56.dp }
    val hubTopBarBlurModifier = if (hubBackdrop != null) {
        Modifier.textureBlur(
            backdrop = hubBackdrop,
            shape = RectangleShape,
            colors = BlurColors(
                listOf(BlendColorEntry(hubBgColor.copy(alpha = 0.72f)))
            )
        )
    } else Modifier
    val hubTopBarSurfaceColor = if (hubBackdrop != null) Color.Transparent else hubBgColor
    val hasHubStatusBanner = qero.isOffline || !qero.wsError.isNullOrBlank()
    val hubListTopPad = if (hasHubStatusBanner) 10.dp else hubTopBarHeightDp + 10.dp

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Main area overlaid by both blurred top Qero header and blurred bottom "LIDÉ" dock
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (hubBackdrop != null) Modifier.layerBackdrop(hubBackdrop) else Modifier)
        ) {
        if (searchOpen && trimmedQuery.isNotBlank()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .overScrollVertical(),
                overscrollEffect = null,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = hubTopBarHeightDp + 10.dp, bottom = dockHeightDp + 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (matchingContacts.isEmpty() && matchingChats.isEmpty() && matchingMessages.isEmpty()) {
                    item(key = "qero_search_empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .border(1.dp, subtleBorder, RoundedCornerShape(16.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = when {
                                    trimmedQuery.length < 2 -> "Zadej alespoň 2 znaky pro hledání ve zprávách."
                                    isScanningOlderGlobal -> "Prohledávám starší zprávy…"
                                    globalScanHint != null -> globalScanHint.orEmpty()
                                    else -> "V načtených zprávách nenalezeno pro „$trimmedQuery“."
                                },
                                fontSize = 12.5.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                textAlign = TextAlign.Center
                            )
                            val canScanGlobal = trimmedQuery.length >= 2 && !isScanningOlderGlobal && qero.chats.any { ch ->
                                qero.messagesByChat[ch.id] == null || qero.hasMoreByChat[ch.id] == true
                            }
                            if (canScanGlobal) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                        val qLower = trimmedQuery.lowercase()
                                        scope.launch {
                                            isScanningOlderGlobal = true
                                            globalScanHint = null
                                            try {
                                                var foundAny = false
                                                for (ch in manager.state.value.chats) {
                                                    if (searchQuery.trim().lowercase() != qLower) break
                                                    if (manager.state.value.messagesByChat[ch.id] == null) {
                                                        manager.loadInitialMessagesIfMissing(ch.id)
                                                    }
                                                    var pages = 0
                                                    while (pages < 5 &&
                                                        manager.state.value.hasMoreByChat[ch.id] == true &&
                                                        searchQuery.trim().lowercase() == qLower
                                                    ) {
                                                        val msgsNow = manager.state.value.messagesByChat[ch.id].orEmpty()
                                                        if (msgsNow.any { it.text.lowercase().contains(qLower) }) {
                                                            foundAny = true
                                                            break
                                                        }
                                                        val loaded = manager.loadOlderMessagesPage(ch.id, showErrorToast = false)
                                                        if (!loaded) break
                                                        pages++
                                                    }
                                                    if (manager.state.value.messagesByChat[ch.id].orEmpty().any { it.text.lowercase().contains(qLower) }) {
                                                        foundAny = true
                                                    }
                                                }
                                                if (!foundAny && searchQuery.trim().lowercase() == qLower) {
                                                    globalScanHint = "Ani ve starších zprávách nenalezeno pro „$trimmedQuery“."
                                                }
                                            } finally {
                                                isScanningOlderGlobal = false
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = sem.accentBlue.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = sem.accentBlue, modifier = Modifier.size(15.dp))
                                        Text("Prohledat starší zprávy", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = sem.accentBlue)
                                    }
                                }
                            } else if (isScanningOlderGlobal) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = sem.accentBlue
                                )
                            }
                        }
                    }
                }
                if (matchingContacts.isNotEmpty()) {
                    item(key = "qero_search_contacts_hdr") {
                        Text(
                            text = "LIDÉ (${matchingContacts.size})",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    items(matchingContacts, key = { "sc_${it.id}" }) { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .border(1.dp, subtleBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    haptic("tick")
                                    manager.selectContact(c.id)
                                    val firstChat = qero.chats.firstOrNull { it.contactId == c.id && it.global }
                                        ?: qero.chats.firstOrNull { it.contactId == c.id }
                                    searchOpen = false
                                    searchQuery = ""
                                    if (firstChat != null) manager.openChat(firstChat.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QeroAvatar(
                                name = if (c.deleted) "×" else c.name,
                                avatarUrl = if (c.deleted) null else c.avatarUrl,
                                size = 34.dp,
                                cornerRadius = 17.dp,
                                status = if (c.isDisabled) null else c.status,
                                tint = sem.accentBlue,
                                ringColor = MiuixTheme.colorScheme.surfaceContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (c.deleted) "Smazaný uživatel" else c.name,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (c.isDisabled) c.lockReason else (c.statusText ?: c.status.label),
                                    fontSize = 11.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f), modifier = Modifier.size(17.dp))
                        }
                    }
                }
                if (matchingChats.isNotEmpty()) {
                    item(key = "qero_search_chats_hdr") {
                        Text(
                            text = "KANÁLY (${matchingChats.size})",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(matchingChats, key = { "sch_${it.id}" }) { ch ->
                        val owner = sortedContacts.firstOrNull { it.id == ch.contactId }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .border(1.dp, subtleBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    haptic("tick")
                                    manager.selectContact(ch.contactId)
                                    searchOpen = false
                                    searchQuery = ""
                                    manager.openChat(ch.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(sem.accentBlue.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Tag, contentDescription = null, tint = sem.accentBlue, modifier = Modifier.size(16.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ch.name, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (owner != null) {
                                    Text(owner.name, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f), modifier = Modifier.size(17.dp))
                        }
                    }
                }
                if (matchingMessages.isNotEmpty()) {
                    item(key = "qero_search_msgs_hdr") {
                        Text(
                            text = "ZPRÁVY (${matchingMessages.size})",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(matchingMessages, key = { "sm_${it.first.id}_${it.third.id}" }) { (ch, c, m) ->
                        val senderLabel = if (m.authorId == me.id) "Ty" else (c?.name ?: "Uživatel")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .border(1.dp, subtleBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    haptic("tick")
                                    manager.selectContact(ch.contactId)
                                    searchOpen = false
                                    searchQuery = ""
                                    onOpenMessageResult(ch.id, m.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QeroAvatar(
                                name = if (c?.deleted == true) "×" else (c?.name ?: ch.name),
                                avatarUrl = if (c?.deleted == true) null else c?.avatarUrl,
                                size = 32.dp,
                                cornerRadius = 16.dp,
                                tint = sem.accentBlue,
                                ringColor = MiuixTheme.colorScheme.surfaceContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${c?.name ?: ch.name} · #${ch.name}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = sem.accentBlue,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = formatQeroTime(m.createdAt),
                                        fontSize = 10.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                                Text(
                                    text = "$senderLabel: ${m.text.replace('\n', ' ')}",
                                    fontSize = 12.5.sp,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (qero.isOffline) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = hubTopBarHeightDp)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .background(Color(0xFFF59E0B).copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Offline režim – chat není připojen",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFBBF24),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF59E0B).copy(alpha = 0.20f))
                                .clickable {
                                    haptic("tick")
                                    manager.retryConnection()
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Zkusit znovu",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFFCD34D)
                            )
                        }
                    }
                } else if (!qero.wsError.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = hubTopBarHeightDp)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .background(Color(0xFFF59E0B).copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Připojení k chatu: ${qero.wsError}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFBBF24)
                        )
                    }
                }

                if (sortedContacts.isEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .overScrollVertical(),
                        overscrollEffect = null,
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = hubListTopPad, bottom = dockHeightDp + 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "qero_empty_contacts") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MiuixTheme.colorScheme.surfaceContainer)
                                    .border(1.dp, subtleBorder, RoundedCornerShape(18.dp))
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Zatím nemáš žádné přátele ani chaty.",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                                Button(
                                    onClick = onOpenFriends,
                                    colors = ButtonDefaults.buttonColorsPrimary()
                                ) {
                                    Text(
                                        text = "Přidat přítele přes kód",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                }
                                QeroPoweredBadge(context)
                            }
                        }
                    }
                } else {
                    HorizontalPager(
                        state = hubPagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .then(if (sortedContacts.size > 1) Modifier.blockPagerHorizontalDrag() else Modifier),
                        key = { idx -> sortedContacts.getOrNull(idx)?.id ?: "empty_$idx" }
                    ) { pageIdx ->
                        val pageContact = sortedContacts.getOrNull(pageIdx) ?: return@HorizontalPager
                        val pageChats = remember(qero.chats, pageContact.id) {
                            qero.chats.filter { it.contactId == pageContact.id }
                                .sortedWith(compareByDescending<QeroChat> { it.global }.thenBy { it.name.lowercase() })
                        }
                        val bannerGradient = remember {
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF2563EB).copy(alpha = 0.34f),
                                    Color(0xFF0EA5E9).copy(alpha = 0.18f),
                                    Color(0xFF9333EA).copy(alpha = 0.28f)
                                )
                            )
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .overScrollVertical(),
                            overscrollEffect = null,
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = hubListTopPad, bottom = dockHeightDp + 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "qero_selected_contact_card_${pageContact.id}") {
                                val curDisabled = pageContact.isDisabled
                                val curHasBanner = !pageContact.deleted && !pageContact.bannerUrl.isNullOrBlank()
                                val curBannerHeight = if (curHasBanner) 62.dp else 36.dp
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MiuixTheme.colorScheme.surfaceContainer)
                                        .border(1.dp, subtleBorder, RoundedCornerShape(18.dp))
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(curBannerHeight)
                                                .background(bannerGradient)
                                        ) {
                                            if (curHasBanner) {
                                                RemoteImage(
                                                    url = pageContact.bannerUrl,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 74.dp, end = 12.dp, top = 9.dp, bottom = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable {
                                                        haptic("light")
                                                        onOpenContactProfile(pageContact.id)
                                                    }
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Text(
                                                        text = if (pageContact.deleted) "Smazaný uživatel" else pageContact.name,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Black,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        color = MiuixTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (pageContact.id in qero.mutedContactIds) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.NotificationsOff,
                                                            contentDescription = "Ztlumeno",
                                                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = if (curDisabled) {
                                                        pageContact.lockReason
                                                    } else {
                                                        pageContact.statusText?.takeIf { it.isNotBlank() }
                                                            ?: "${pageContact.status.label} · zobrazit profil"
                                                    },
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                                )
                                            }
                                            if (!curDisabled) {
                                                Spacer(Modifier.width(8.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .heightIn(min = 32.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(sem.accentBlue.copy(alpha = 0.16f))
                                                        .clickable {
                                                            haptic("tick")
                                                            onCreateChannel()
                                                        }
                                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "+ Kanál",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = if (sem.isDark) Color(0xFF93C5FD) else sem.accentBlue
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 12.dp, top = curBannerHeight - 25.dp)
                                            .clickable {
                                                haptic("light")
                                                onOpenContactProfile(pageContact.id)
                                            }
                                    ) {
                                        QeroAvatar(
                                            name = if (pageContact.deleted) "×" else pageContact.name,
                                            avatarUrl = if (pageContact.deleted) null else pageContact.avatarUrl,
                                            size = 50.dp,
                                            cornerRadius = 25.dp,
                                            status = if (curDisabled) null else pageContact.status,
                                            tint = sem.accentBlue,
                                            ringColor = MiuixTheme.colorScheme.surfaceContainer,
                                            outerBorderWidth = 3.dp,
                                            outerBorderColor = MiuixTheme.colorScheme.surfaceContainer
                                        )
                                    }
                                }
                            }

                            item(key = "qero_channels_header_${pageContact.id}") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 0.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "KANÁLY",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                    Text(
                                        text = "${pageChats.size}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.7f)
                                    )
                                }
                            }

                            item(key = "qero_channels_card_${pageContact.id}") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MiuixTheme.colorScheme.surfaceContainer)
                                        .border(1.dp, subtleBorder, RoundedCornerShape(18.dp))
                                ) {
                                    pageChats.forEachIndexed { idx, ch ->
                                        val iconBg = if (ch.global) Color(0xFF3B82F6).copy(alpha = 0.15f) else Color(0xFF0EA5E9).copy(alpha = 0.15f)
                                        val iconTint = if (ch.global) Color(0xFF60A5FA) else Color(0xFF38BDF8)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .combinedClickable(
                                                    onClick = {
                                                        haptic("light")
                                                        manager.openChat(ch.id)
                                                    },
                                                    onLongClick = {
                                                        haptic("medium")
                                                        val actions = buildList {
                                                            add(
                                                                ContextMenuAction(
                                                                    label = "Otevřít kanál",
                                                                    icon = Icons.AutoMirrored.Rounded.Chat,
                                                                    primary = true,
                                                                    onSelect = { manager.openChat(ch.id) }
                                                                )
                                                            )
                                                            add(
                                                                ContextMenuAction(
                                                                    label = "Zkopírovat #${ch.name}",
                                                                    icon = Icons.Rounded.ContentCopy,
                                                                    onSelect = {
                                                                        clipboard.setText(AnnotatedString("#${ch.name}"))
                                                                        onNotify("Název kanálu zkopírován", false)
                                                                    }
                                                                )
                                                            )
                                                            if (!ch.global) {
                                                                add(
                                                                    ContextMenuAction(
                                                                        label = "Upravit kanál",
                                                                        icon = Icons.Rounded.Edit,
                                                                        onSelect = { onEditChannel(ch) }
                                                                    )
                                                                )
                                                            }
                                                        }
                                                        contextMenuState = ContextMenuState(
                                                            title = "#${ch.name}",
                                                            subtitle = if (ch.global) "Hlavní chat" else "Vedlejší kanál",
                                                            actions = actions
                                                        )
                                                    }
                                                )
                                                .padding(horizontal = 13.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(iconBg),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    val ico = ch.icon?.trim().orEmpty()
                                                    if (ico.startsWith("http://") || ico.startsWith("https://")) {
                                                        RemoteImage(
                                                            url = ico,
                                                            contentDescription = null,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .size(18.dp)
                                                                .clip(RoundedCornerShape(4.dp))
                                                        )
                                                    } else if (ico.isNotEmpty()) {
                                                        Text(ico.take(2), fontSize = 14.sp)
                                                    } else {
                                                        Text(
                                                            text = "#",
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.Black,
                                                            color = iconTint
                                                        )
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = ch.name.ifBlank { pageContact.name },
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        color = MiuixTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (ch.global) {
                                                        Box(
                                                            modifier = Modifier
                                                                .background(
                                                                    if (sem.isDark) Color(0xFF3B82F6).copy(alpha = 0.15f) else Color(0xFFDBEAFE).copy(alpha = 0.8f),
                                                                    RoundedCornerShape(6.dp)
                                                                )
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                text = "Hlavní",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (sem.isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (ch.unread > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .heightIn(min = 20.dp)
                                                            .widthIn(min = 20.dp)
                                                            .background(Color(0xFFF43F5E), CircleShape)
                                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = if (ch.unread > 99) "99+" else ch.unread.toString(),
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Black,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                                Icon(
                                                    imageVector = Icons.Rounded.ChevronRight,
                                                    contentDescription = null,
                                                    tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                        if (idx < pageChats.lastIndex) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 57.dp)
                                                    .height(1.dp)
                                                    .background(subtleBorder)
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "qero_powered_footer_${pageContact.id}") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp, bottom = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    QeroPoweredBadge(context)
                                }
                            }
                        }
                    }
                }
            }
        }

        }

        // 3. Anchored bottom "Lidé" section with rounded top corners, live blur, and circular avatars
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { dockHeightPx = it.height }
                .clip(peopleDockShape)
                .then(dockBlurModifier)
                .background(dockSurfaceColor, peopleDockShape)
                .border(1.dp, subtleBorder, peopleDockShape)
                .padding(bottom = bottomPadding.calculateBottomPadding())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 11.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIDÉ",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
                Text(
                    text = "+ Přidat",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (sem.isDark) Color(0xFF93C5FD) else sem.accentBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            haptic("tick")
                            onOpenFriends()
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            LazyRow(
                state = contactsListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .blockPagerHorizontalDrag(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(sortedContacts, key = { it.id }) { contact ->
                    val isSelected = selectedContact?.id == contact.id
                    val unread = qero.chats.filter { it.contactId == contact.id }.sumOf { it.unread.coerceAtLeast(0) }
                    val disabled = contact.isDisabled
                    Column(
                        modifier = Modifier
                            .animateItem(placementSpec = null)
                            .width(62.dp)
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    haptic("tick")
                                    manager.selectContact(contact.id)
                                    val idx = sortedContacts.indexOfFirst { it.id == contact.id }
                                    if (idx >= 0 && idx != hubPagerState.currentPage) {
                                        scope.launch { hubPagerState.animateScrollToPage(idx) }
                                    }
                                },
                                onLongClick = {
                                    haptic("medium")
                                    val globalChat = qero.chats.firstOrNull { it.contactId == contact.id && it.global }
                                        ?: qero.chats.firstOrNull { it.contactId == contact.id }
                                    val actions = buildList {
                                        val isMutedContact = contact.id in qero.mutedContactIds
                                        add(
                                            ContextMenuAction(
                                                label = "Otevřít profil kontaktu",
                                                icon = Icons.Rounded.Person,
                                                primary = true,
                                                onSelect = { onOpenContactProfile(contact.id) }
                                            )
                                        )
                                        add(
                                            ContextMenuAction(
                                                label = if (isMutedContact) "Zrušit ztlumení" else "Ztlumit notifikace",
                                                icon = if (isMutedContact) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                                                onSelect = { manager.toggleMuteContact(contact.id) }
                                            )
                                        )
                                        if (globalChat != null) {
                                            add(
                                                ContextMenuAction(
                                                    label = "Otevřít hlavní chat",
                                                    icon = Icons.AutoMirrored.Rounded.Chat,
                                                    onSelect = { manager.openChat(globalChat.id) }
                                                )
                                            )
                                        }
                                        if (!disabled) {
                                            add(
                                                ContextMenuAction(
                                                    label = "Nový kanál s přítelem",
                                                    icon = Icons.Rounded.Add,
                                                    onSelect = {
                                                        manager.selectContact(contact.id)
                                                        onCreateChannel()
                                                    }
                                                )
                                            )
                                        }
                                    }
                                    contextMenuState = ContextMenuState(
                                        title = if (contact.deleted) "Smazaný uživatel" else contact.name,
                                        subtitle = if (disabled) contact.lockReason else (contact.statusText ?: contact.status.label),
                                        actions = actions
                                    )
                                }
                            )
                            .padding(horizontal = 2.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box {
                            val avatarRadius by animateDpAsState(
                                targetValue = if (isSelected) 14.dp else 24.dp,
                                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                                label = "dock_avatar_morph"
                            )
                            val avatarBorderColor by animateColorAsState(
                                targetValue = if (isSelected) MiuixTheme.colorScheme.onSurface else subtleBorder,
                                animationSpec = tween(durationMillis = 190),
                                label = "dock_avatar_border"
                            )
                            QeroAvatar(
                                name = if (contact.deleted) "×" else contact.name,
                                avatarUrl = if (contact.deleted) null else contact.avatarUrl,
                                size = 48.dp,
                                cornerRadius = avatarRadius,
                                status = null,
                                tint = sem.accentBlue,
                                ringColor = MiuixTheme.colorScheme.surfaceContainer,
                                outerBorderWidth = if (isSelected) 2.dp else 1.dp,
                                outerBorderColor = avatarBorderColor
                            )
                            if (!disabled) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 1.dp, y = 1.dp)
                                        .size(12.dp)
                                        .background(statusColor(contact.status), CircleShape)
                                        .border(2.dp, MiuixTheme.colorScheme.surfaceContainer, CircleShape)
                                )
                            }
                            if (unread > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 3.dp, y = (-2).dp)
                                        .heightIn(min = 16.dp)
                                        .widthIn(min = 16.dp)
                                        .background(Color(0xFFF43F5E), CircleShape)
                                        .border(1.5.dp, MiuixTheme.colorScheme.surfaceContainer, CircleShape)
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (unread > 99) "99+" else unread.toString(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                }
                            } else if (contact.id in qero.mutedContactIds) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 3.dp, y = (-2).dp)
                                        .size(16.dp)
                                        .background(MiuixTheme.colorScheme.surfaceContainerHigh, CircleShape)
                                        .border(1.5.dp, MiuixTheme.colorScheme.surfaceContainer, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsOff,
                                        contentDescription = "Ztlumeno",
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(9.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (contact.deleted) "Smazaný" else contact.name,
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                item(key = "qero_dock_add") {
                    Column(
                        modifier = Modifier
                            .width(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptic("tick")
                                onOpenFriends()
                            }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                .border(1.dp, subtleBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Přidat",
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = "Přidat",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
        }

        // 1. Unified flat top header showing the active Qero account (matches MainTopBar height & padding exactly)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { hubTopBarHeightPx = it.height }
                .then(hubTopBarBlurModifier)
                .background(hubTopBarSurfaceColor)
                .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = {
                            haptic("tick")
                            onBack()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Zpět",
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    }
                }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        haptic("light")
                        onOpenProfile()
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QeroAvatar(
                    name = me.name,
                    avatarUrl = me.avatarUrl,
                    size = 34.dp,
                    cornerRadius = 17.dp,
                    status = me.status,
                    tint = sem.accentBlue,
                    ringColor = MiuixTheme.colorScheme.surface
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = me.name.ifBlank { "Qero" },
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                    Text(
                        text = me.statusText?.takeIf { it.isNotBlank() } ?: me.status.label,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptic("tick")
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = if (searchOpen) "Zavřít hledání" else "Hledat",
                        tint = if (searchOpen) sem.accentBlue else MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptic("tick")
                            onOpenFriends()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = "Přátelé",
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                    if (qero.incomingCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-2).dp, y = 4.dp)
                                .heightIn(min = 16.dp)
                                .widthIn(min = 16.dp)
                                .background(Color(0xFFF43F5E), CircleShape)
                                .border(1.5.dp, MiuixTheme.colorScheme.surface, CircleShape)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = qero.incomingCount.toString(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                    }
                }
                if (qero.notificationsSupported) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic("tick")
                                onOpenNotifications()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "Notifikace",
                            tint = if (qero.unreadNotificationsCount > 0) sem.accentBlue else MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                        if (qero.unreadNotificationsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-6).dp, y = 7.dp)
                                    .size(8.dp)
                                    .background(Color(0xFFF43F5E), CircleShape)
                                    .border(1.5.dp, MiuixTheme.colorScheme.surface, CircleShape)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptic("tick")
                            manager.refreshAll(showFeedback = true)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Obnovit",
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            }
            if (searchOpen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .border(1.dp, subtleBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Hledat lidi, kanály nebo zprávy…",
                                fontSize = 13.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f)
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 13.sp),
                            cursorBrush = SolidColor(sem.accentBlue),
                            modifier = Modifier.fillMaxWidth().focusRequester(searchFocusRequester)
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Vymazat",
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }
                    Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            )
        }
    }

    StudentContextMenuSheet(
        state = contextMenuState,
        onDismiss = { contextMenuState = null }
    )
}

@Composable
private fun QeroPoweredBadge(context: android.content.Context) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable {
                runCatching {
                    val intent = android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://qero.chat")
                    )
                    context.startActivity(intent)
                }
            }
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Powered by Qero chat",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.55f)
        )
        Box(
            modifier = Modifier
                .background(
                    MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.14f),
                    RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 4.dp, vertical = 1.dp)
        ) {
            Text(
                text = "BETA",
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f)
            )
        }
    }
}

@Immutable
private data class CachedQeroMsgFormat(
    val dayKey: String,
    val dayLabel: String,
    val metaLabel: String,
    val formattedText: AnnotatedString,
    val isEmojiOnlyRaw: Boolean,
    val trustedLinkUrl: String? = null
)

@Immutable
private data class UiQeroMessageRow(
    val msg: QeroMessage,
    val isMine: Boolean,
    val showDayDivider: Boolean,
    val dayLabel: String,
    val groupedWithPrev: Boolean,
    val groupedWithNext: Boolean,
    val metaLabel: String,
    val formattedText: AnnotatedString,
    val replyPreview: String?,
    val bubbleShape: RoundedCornerShape,
    val isEmojiOnly: Boolean = false,
    val trustedLinkUrl: String? = null
)

private val qeroMineBubbleShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
private val qeroOtherBubbleShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp)

@Composable
private fun QeroImeAutoScrollEffect(
    listState: LazyListState,
    targetIdx: Int,
    shouldAutoScroll: () -> Boolean
) {
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    val prevImeBottom = remember { mutableIntStateOf(imeBottom) }
    val wasPinnedRef = remember { mutableStateOf(true) }

    LaunchedEffect(imeBottom, targetIdx) {
        val prev = prevImeBottom.intValue
        prevImeBottom.intValue = imeBottom
        val imeResized = imeBottom != prev
        if (imeBottom == 0 && prev > 0) {
            wasPinnedRef.value = shouldAutoScroll()
        }
        val shouldStick = shouldAutoScroll() || (imeResized && wasPinnedRef.value)
        if (targetIdx >= 0 && imeBottom > 0 && shouldStick) {
            androidx.compose.runtime.withFrameNanos { }
            listState.scrollToItem(targetIdx)
        }
    }
}

private data class QeroForwardPayload(
    val text: String,
    val attachmentUrl: String? = null,
    val fileName: String = "",
    val contentType: String = ""
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QeroThreadView(
    qero: QeroUiState,
    manager: QeroManager,
    bottomPadding: PaddingValues,
    applyStatusBarPadding: Boolean = true,
    showBackButton: Boolean = true,
    pendingScrollMessageId: String? = null,
    onConsumeScrollMessage: () -> Unit = {},
    onNotify: (String, Boolean) -> Unit,
    onOpenContactProfile: (String) -> Unit,
    onPreviewImage: (String, String) -> Unit = { _, _ -> },
    onForward: (QeroForwardPayload) -> Unit = {},
    onCreateChannel: () -> Unit,
    onEditChannel: (QeroChat) -> Unit
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val replyTriggerPx = remember(density) { with(density) { 58.dp.toPx() } }
    val replyMaxPx = remember(density) { with(density) { 86.dp.toPx() } }
    val editTriggerPx = remember(density) { with(density) { 92.dp.toPx() } }
    val editMaxPx = remember(density) { with(density) { 116.dp.toPx() } }
    val replyIconStartPx = remember(density) { with(density) { 18.dp.toPx() } }
    val composerFocusRequester = remember { FocusRequester() }
    val chat = qero.activeChat ?: return
    val chatId = chat.id
    val messages = qero.messagesByChat[chatId].orEmpty()
    val pendingAttachments = qero.pendingAttachmentsByChat[chatId].orEmpty()
    val readyAttachments = remember(pendingAttachments) { pendingAttachments.mapNotNull { it.uploaded } }
    val isUploadingAttachment = pendingAttachments.any { it.uploading }
    var uploadOriginalQuality by remember(chatId) { mutableStateOf(false) }
    var pendingCameraUri by remember(chatId) { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (saved && uri != null) {
            manager.uploadAttachment(chatId, context, uri, originalQuality = uploadOriginalQuality)
        }
    }
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            manager.uploadAttachment(chatId, context, uri, originalQuality = uploadOriginalQuality)
        }
    }
    val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            manager.uploadAttachment(chatId, context, uri, originalQuality = uploadOriginalQuality)
        }
    }
    val hasMore = qero.hasMoreByChat[chatId] == true
    val typingUsers = qero.typingUsersByChat[chatId].orEmpty()
    val myId = qero.user?.id.orEmpty()
    val contact = qero.activeContact
    val contactChats = remember(qero.chats, chat.contactId) {
        qero.chats.filter { it.contactId == chat.contactId }
            .sortedWith(compareByDescending<QeroChat> { it.global }.thenBy { it.name.lowercase() })
    }

    var draft by remember(chatId) { mutableStateOf(TextFieldValue("")) }
    var replyTarget by remember(chatId) { mutableStateOf<QeroMessage?>(null) }
    var editTarget by remember(chatId) { mutableStateOf<QeroMessage?>(null) }
    var actionMessage by remember(chatId) { mutableStateOf<QeroMessage?>(null) }
    var showAttachMenu by remember(chatId) { mutableStateOf(false) }
    var showGifPicker by remember(chatId) { mutableStateOf(false) }
    var previewPendingId by remember(chatId) { mutableStateOf<String?>(null) }
    var playingAttachment by remember(chatId) { mutableStateOf<QeroAttachment?>(null) }
    var riskyConfirmAttachment by remember(chatId) { mutableStateOf<QeroAttachment?>(null) }
    var inspectingReactions by remember(chatId) { mutableStateOf<Pair<QeroMessage, String>?>(null) }
    var contextMenuState by remember(chatId) { mutableStateOf<ContextMenuState?>(null) }
    var showChannelBar by remember(chatId) { mutableStateOf(false) }
    var showOverflowMenu by remember(chatId) { mutableStateOf(false) }
    var searchOpen by remember(chatId) { mutableStateOf(false) }
    var searchQuery by remember(chatId) { mutableStateOf("") }
    var searchMatchIdx by remember(chatId) { mutableIntStateOf(0) }
    var isSearchingOlder by remember(chatId) { mutableStateOf(false) }
    var searchExhausted by remember(chatId) { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    var showReaddFriendSheet by remember(chatId) { mutableStateOf(false) }
    var readdFriendCode by remember(chatId) { mutableStateOf("") }
    var pendingConfirm by remember(chatId) { mutableStateOf<QeroConfirmState?>(null) }
    var isJumpingToMessage by remember(chatId) { mutableStateOf(false) }
    var highlightedMessageId by remember(chatId) { mutableStateOf<String?>(null) }
    var focusComposerAfterSheet by remember(chatId) { mutableStateOf(false) }
    LaunchedEffect(focusComposerAfterSheet, actionMessage) {
        if (focusComposerAfterSheet && actionMessage == null) {
            delay(140L)
            runCatching { composerFocusRequester.requestFocus() }
            keyboardController?.show()
            focusComposerAfterSheet = false
        }
    }
    val anyThreadModalOpen = actionMessage != null || showAttachMenu || showGifPicker || previewPendingId != null || contextMenuState != null || showChannelBar || showOverflowMenu || playingAttachment != null || riskyConfirmAttachment != null || inspectingReactions != null || showReaddFriendSheet || pendingConfirm != null
    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            delay(80L)
            runCatching { searchFocusRequester.requestFocus() }
        } else {
            isSearchingOlder = false
            searchExhausted = false
        }
    }
    val searchMatches = remember(searchQuery, messages) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else messages.filter { it.text.lowercase().contains(q) }.map { it.id }
    }
    LaunchedEffect(searchMatches) {
        if (searchMatches.isEmpty()) {
            searchMatchIdx = 0
        } else if (searchMatchIdx !in searchMatches.indices) {
            searchMatchIdx = searchMatches.lastIndex
        }
    }
    LaunchedEffect(anyThreadModalOpen) {
        if (anyThreadModalOpen) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }
    val listState = rememberLazyListState()
    val isLoadingOlder = qero.loadingOlderByChat[chatId] == true

    // Automatically scan older pages when the query isn't found in currently loaded messages
    LaunchedEffect(searchOpen, searchQuery, chatId) {
        val q = searchQuery.trim().lowercase()
        searchExhausted = false
        if (!searchOpen || q.length < 2) {
            isSearchingOlder = false
            return@LaunchedEffect
        }
        delay(350L)
        val initialFound = manager.state.value.messagesByChat[chatId].orEmpty()
            .filter { it.text.lowercase().contains(q) }
        if (initialFound.isNotEmpty()) {
            searchMatchIdx = initialFound.lastIndex
            return@LaunchedEffect
        }
        if (manager.state.value.hasMoreByChat[chatId] != true) {
            searchExhausted = true
            return@LaunchedEffect
        }
        isSearchingOlder = true
        try {
            var safety = 0
            while (safety < 20 && manager.state.value.hasMoreByChat[chatId] == true) {
                safety++
                val loaded = manager.loadOlderMessagesPage(chatId, showErrorToast = false)
                if (!loaded) break
                val foundNow = manager.state.value.messagesByChat[chatId].orEmpty()
                    .filter { it.text.lowercase().contains(q) }
                if (foundNow.isNotEmpty()) {
                    searchMatchIdx = foundNow.lastIndex
                    val matchId = foundNow.last().id
                    isSearchingOlder = false
                    val allNow = manager.state.value.messagesByChat[chatId].orEmpty()
                    val foundIdx = allNow.indexOfFirst { it.id == matchId }
                    if (foundIdx >= 0) {
                        val bottomOffset = if (typingUsers.isNotEmpty()) 1 else 0
                        val targetItem = (allNow.lastIndex - foundIdx) + bottomOffset
                        listState.animateScrollToItem(targetItem)
                        highlightedMessageId = matchId
                    }
                    return@LaunchedEffect
                }
            }
            if (manager.state.value.messagesByChat[chatId].orEmpty().none { it.text.lowercase().contains(q) }) {
                searchExhausted = true
            }
        } finally {
            isSearchingOlder = false
        }
    }

    LaunchedEffect(highlightedMessageId) {
        val id = highlightedMessageId ?: return@LaunchedEffect
        delay(1800L)
        if (highlightedMessageId == id) {
            highlightedMessageId = null
        }
    }

    val jumpToQuotedMessage: (String) -> Unit = { targetId ->
        if (!isJumpingToMessage) {
            haptic("tick")
            scope.launch {
                isJumpingToMessage = true
                try {
                    var foundIdx = (manager.state.value.messagesByChat[chatId].orEmpty()).indexOfFirst { it.id == targetId }
                    if (foundIdx < 0) {
                        // In reverseLayout, older messages live at higher indices.
                        val startScrollJob = launch {
                            val topIdx = (manager.state.value.messagesByChat[chatId]?.lastIndex ?: 0).coerceAtLeast(0)
                            listState.animateScrollToItem(topIdx)
                        }
                        var safety = 0
                        while (foundIdx < 0 && manager.state.value.hasMoreByChat[chatId] == true && safety < 25) {
                            safety++
                            val loaded = manager.loadOlderMessagesPage(chatId, showErrorToast = false)
                            if (!loaded) break
                            foundIdx = (manager.state.value.messagesByChat[chatId].orEmpty()).indexOfFirst { it.id == targetId }
                        }
                        startScrollJob.cancel()
                    }
                    if (foundIdx < 0) {
                        onNotify("Původní zprávu se nepodařilo dohledat.", false)
                    } else {
                        androidx.compose.runtime.withFrameNanos { }
                        androidx.compose.runtime.withFrameNanos { }
                        val allNow = manager.state.value.messagesByChat[chatId].orEmpty()
                        val bottomOffset = if (typingUsers.isNotEmpty()) 1 else 0
                        val targetItem = (allNow.lastIndex - foundIdx) + bottomOffset
                        val dist = targetItem - listState.firstVisibleItemIndex
                        if (kotlin.math.abs(dist) > 18) {
                            val approachIdx = if (dist > 0) (targetItem - 8).coerceAtLeast(0) else targetItem + 8
                            listState.scrollToItem(approachIdx)
                        }
                        listState.animateScrollToItem(targetItem)
                        highlightedMessageId = targetId
                    }
                } finally {
                    isJumpingToMessage = false
                }
            }
        }
    }

    val jumpToFirstMessage: () -> Unit = {
        if (!isJumpingToMessage) {
            haptic("tick")
            scope.launch {
                isJumpingToMessage = true
                try {
                    val hasMoreInitially = manager.state.value.hasMoreByChat[chatId] == true
                    if (hasMoreInitially) {
                        val startScrollJob = launch {
                            val topIdx = (manager.state.value.messagesByChat[chatId]?.lastIndex ?: 0).coerceAtLeast(0)
                            listState.animateScrollToItem(topIdx)
                        }
                        var safety = 0
                        while (manager.state.value.hasMoreByChat[chatId] == true && safety < 40) {
                            safety++
                            val loaded = manager.loadOlderMessagesPage(chatId, showErrorToast = false)
                            if (!loaded) break
                        }
                        startScrollJob.cancel()
                    }
                    androidx.compose.runtime.withFrameNanos { }
                    androidx.compose.runtime.withFrameNanos { }
                    val allNow = manager.state.value.messagesByChat[chatId].orEmpty()
                    val firstMsg = allNow.firstOrNull()
                    if (firstMsg != null) {
                        val bottomOffset = if (typingUsers.isNotEmpty()) 1 else 0
                        val targetItem = allNow.lastIndex + bottomOffset
                        if (targetItem - listState.firstVisibleItemIndex > 16) {
                            listState.scrollToItem((targetItem - 8).coerceAtLeast(0))
                        }
                        listState.animateScrollToItem(targetItem)
                        highlightedMessageId = firstMsg.id
                    }
                } finally {
                    isJumpingToMessage = false
                }
            }
        }
    }

    // Cache per-message regex markdown, date parsing, and emoji checks so prepending older pages never re-parses existing messages
    val rowFormatCache = remember(chatId, myId, sem.isDark) {
        HashMap<String, CachedQeroMsgFormat>()
    }
    val uiRows = remember(messages, myId, sem.isDark) {
        val msgById = messages.associateBy { it.id }
        var prevDayKey = ""
        var prevAuthorId = ""
        messages.mapIndexed { idx, msg ->
            val isMine = msg.authorId == myId
            val isPending = msg.id.startsWith("pending-")
            val cacheKey = "${msg.id}|${msg.edited}|${msg.text.hashCode()}|${msg.createdAt}|$isMine|$isPending"
            val cached = rowFormatCache[cacheKey] ?: run {
                val dk = qeroDayKey(msg.createdAt)
                val dl = if (dk.isNotEmpty()) qeroDayLabel(msg.createdAt) else ""
                val meta = buildString {
                    if (isPending) {
                        append("Odesílám…")
                    } else {
                        if (msg.edited) append("upraveno · ")
                        append(formatQeroTime(msg.createdAt))
                    }
                }
                val entry = CachedQeroMsgFormat(
                    dayKey = dk,
                    dayLabel = dl,
                    metaLabel = meta,
                    formattedText = formatQeroMarkdown(msg.text, isMine),
                    isEmojiOnlyRaw = isEmojiOnlyQeroMessage(msg.text),
                    trustedLinkUrl = extractFirstTrustedLinkUrl(msg.text)
                )
                rowFormatCache[cacheKey] = entry
                entry
            }
            val curDay = cached.dayKey
            val showDivider = prevDayKey.isEmpty() || prevDayKey != curDay
            val grouped = !showDivider && prevAuthorId == msg.authorId
            val nextMsg = messages.getOrNull(idx + 1)
            val nextDay = nextMsg?.let { nm ->
                val nk = "${nm.id}|${nm.edited}|${nm.text.hashCode()}|${nm.createdAt}|${nm.authorId == myId}|${nm.id.startsWith("pending-")}"
                rowFormatCache[nk]?.dayKey ?: qeroDayKey(nm.createdAt)
            }
            val groupedNext = nextMsg != null && nextDay == curDay && nextMsg.authorId == msg.authorId
            prevDayKey = curDay
            prevAuthorId = msg.authorId
            val replyPreviewText = msg.replyTo?.takeIf { !it.deleted }?.let { r ->
                val raw = r.text?.trim().orEmpty()
                if (raw.isNotEmpty()) {
                    raw.take(80)
                } else {
                    val targetAtts = msgById[r.id]?.attachments.orEmpty()
                    if (targetAtts.isNotEmpty()) qeroAttachmentPreviewLabel(targetAtts) else "Příloha"
                }
            }
            UiQeroMessageRow(
                msg = msg,
                isMine = isMine,
                showDayDivider = showDivider && curDay.isNotEmpty(),
                dayLabel = if (showDivider) cached.dayLabel else "",
                groupedWithPrev = grouped,
                groupedWithNext = groupedNext,
                metaLabel = cached.metaLabel,
                formattedText = cached.formattedText,
                replyPreview = replyPreviewText,
                bubbleShape = if (isMine) qeroMineBubbleShape else qeroOtherBubbleShape,
                isEmojiOnly = replyPreviewText == null && msg.attachments.isEmpty() && cached.isEmojiOnlyRaw,
                trustedLinkUrl = cached.trustedLinkUrl
            )
        }
    }

    val reversedRows = remember(uiRows) { uiRows.asReversed() }
    var initialScrolledChatId by remember(chatId) { mutableStateOf<String?>(null) }
    var lastNewestMsgId by remember(chatId) { mutableStateOf<String?>(null) }

    val showScrollDown by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 1 || listState.firstVisibleItemScrollOffset > 180
        }
    }

    // Seamless infinite scroll in reverseLayout: older messages append at the END of the list (top of screen),
    // so visible items never shift index or jump away from the user's reading position.
    val loadingInitialNow = qero.loadingMessagesByChat[chatId] == true
    LaunchedEffect(chatId, hasMore, isLoadingOlder, loadingInitialNow, initialScrolledChatId, isJumpingToMessage, isSearchingOlder) {
        if (initialScrolledChatId != chatId || !hasMore || isLoadingOlder || loadingInitialNow || isJumpingToMessage || isSearchingOlder) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVis = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVis to info.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (lastVis, total) ->
                if (total > 0 && lastVis >= total - 15 && hasMore && !isLoadingOlder && !loadingInitialNow && !isJumpingToMessage && !isSearchingOlder) {
                    manager.loadOlderMessages(chatId)
                }
            }
    }

    // Mark thread ready at index 0 (newest message at bottom in reverseLayout) and scroll to new outgoing/bottom messages.
    // Loading older messages requires zero scroll anchoring in reverseLayout!
    LaunchedEffect(chatId, messages.lastOrNull()?.id, loadingInitialNow) {
        val newest = messages.lastOrNull()
        if (initialScrolledChatId != chatId) {
            if (messages.isNotEmpty() || !loadingInitialNow) {
                initialScrolledChatId = chatId
                lastNewestMsgId = newest?.id
            }
            return@LaunchedEffect
        }
        if (isJumpingToMessage) {
            lastNewestMsgId = newest?.id
            return@LaunchedEffect
        }
        if (newest != null && newest.id != lastNewestMsgId) {
            lastNewestMsgId = newest.id
            val isOwn = newest.authorId == myId
            if (isOwn || !showScrollDown) {
                listState.animateScrollToItem(0)
            }
        }
    }

    // Auto-scroll to exact message when deep-linked from a notification or global search
    LaunchedEffect(pendingScrollMessageId, initialScrolledChatId, loadingInitialNow, chatId) {
        val targetId = pendingScrollMessageId?.trim()?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (initialScrolledChatId != chatId || loadingInitialNow) return@LaunchedEffect
        onConsumeScrollMessage()
        jumpToQuotedMessage(targetId)
    }

    // Auto-scroll to typing indicator bubble when the user is already near the bottom
    val isAnyoneTyping = typingUsers.isNotEmpty()
    LaunchedEffect(isAnyoneTyping, chatId) {
        if (isAnyoneTyping && initialScrolledChatId == chatId && !isJumpingToMessage && !showScrollDown) {
            listState.animateScrollToItem(0)
        }
    }

    // Keep bottom anchored when the keyboard opens (index 0 in reverseLayout)
    val imeTargetIdx = if (messages.isNotEmpty()) 0 else -1
    QeroImeAutoScrollEffect(
        listState = listState,
        targetIdx = imeTargetIdx,
        shouldAutoScroll = { !showScrollDown }
    )

    val threadBg = if (sem.isDark) Color.Black else Color(0xFFF4F4F5)
    val barBg = if (sem.isDark) Color(0xFF0C0C10) else Color.White
    val barBorder = if (sem.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val incomingBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color.White
    val incomingBorder = if (sem.isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.08f)
    val outgoingBg = Color(0xFF2563EB)
    val enableBlur = LocalEnableBlur.current
    val threadBackdrop = if (enableBlur && isRuntimeShaderSupported()) {
        rememberLayerBackdrop(backgroundColor = threadBg)
    } else null
    val barSurfaceColor = if (threadBackdrop != null) Color.Transparent else barBg
    val barBlurModifier = if (threadBackdrop != null) {
        Modifier.textureBlur(
            backdrop = threadBackdrop,
            shape = RectangleShape,
            colors = BlurColors(
                listOf(BlendColorEntry(barBg.copy(alpha = 0.72f)))
            )
        )
    } else Modifier
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    var bottomBarHeightPx by remember { mutableIntStateOf(0) }
    val topBarHeightDp = with(density) { topBarHeightPx.toDp() }.let { if (it > 0.dp) it else 56.dp }
    val bottomBarHeightDp = with(density) { bottomBarHeightPx.toDp() }.let { if (it > 0.dp) it else 58.dp }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(threadBg)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
    ) {
        // Messages list in reverseLayout so index 0 is the newest message and older pages append seamlessly at the top without shifting visible items
        LazyColumn(
            state = listState,
            reverseLayout = true,
            modifier = Modifier
                .fillMaxSize()
                .then(if (threadBackdrop != null) Modifier.layerBackdrop(threadBackdrop) else Modifier)
                .overScrollVertical(),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                top = topBarHeightDp + 10.dp,
                bottom = bottomBarHeightDp + 10.dp
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (typingUsers.isNotEmpty()) {
                item(key = "typing_indicator") {
                    val inf = rememberInfiniteTransition(label = "typing_dots")
                    val phase by inf.animateFloat(
                        initialValue = 0f,
                        targetValue = 3f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 900, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "typing_phase"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (contact != null) {
                            QeroAvatar(
                                name = contact.name,
                                avatarUrl = if (contact.deleted) null else contact.avatarUrl,
                                size = 28.dp,
                                tint = sem.accentBlue,
                                onClick = { onOpenContactProfile(contact.id) }
                            )
                        } else {
                            Spacer(Modifier.size(28.dp))
                        }
                        Spacer(Modifier.size(7.dp))
                        Row(
                            modifier = Modifier
                                .background(incomingBg, RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp))
                                .border(1.dp, incomingBorder, RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp))
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(3) { i ->
                                val dist = kotlin.math.abs((phase - i).let { d -> if (d > 1.5f) 3f - d else d }).coerceIn(0f, 1f)
                                val lift = (1f - dist) * -4f
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .graphicsLayer { translationY = lift }
                                        .background(sem.accentBlue, CircleShape)
                                )
                            }
                        }
                    }
                }
            }

            if (reversedRows.isEmpty()) {
                    item(key = "empty_thread_state") {
                        val loadingInitial = qero.loadingMessagesByChat[chatId] == true
                        Column(
                            modifier = Modifier
                                .fillParentMaxWidth()
                                .fillParentMaxHeight(0.88f)
                                .padding(horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                        ) {
                            if (loadingInitial) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.2.dp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                                Text(
                                    text = "Načítám zprávy…",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(if (sem.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tag,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = "Zatím žádné zprávy",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (!contact?.name.isNullOrBlank()) {
                                        "Napiš první zprávu do #${chat.name} s uživatelem ${contact.name}."
                                    } else {
                                        "Napiš první zprávu do #${chat.name}."
                                    },
                                    fontSize = 12.5.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                items(
                    items = reversedRows,
                    key = { it.msg.id },
                    contentType = { if (it.isMine) "msg_mine" else "msg_other" }
                ) { row ->
                    val msg = row.msg
                    val isMine = row.isMine
                    val groupedWithPrev = row.groupedWithPrev

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (row.showDayDivider) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(Modifier.weight(1f).height(1.dp).background(barBorder))
                                Text(
                                    text = row.dayLabel,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier
                                        .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(999.dp))
                                        .border(1.dp, barBorder, RoundedCornerShape(999.dp))
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                                Box(Modifier.weight(1f).height(1.dp).background(barBorder))
                            }
                        }

                        val isPending = msg.id.startsWith("pending-")
                        val canSwipeReply = !isPending && contact?.isDisabled != true
                        val canSwipeEdit = canSwipeReply && isMine && msg.text.isNotBlank()
                        val swipeOffset = remember(msg.id) { Animatable(0f) }
                        val swipeArmed = remember(msg.id) { mutableStateOf(false) }
                        val editSwipeArmed = remember(msg.id) { mutableStateOf(false) }

                        val isTargetSelected = replyTarget?.id == msg.id || editTarget?.id == msg.id
                        val isHighlighted = highlightedMessageId == msg.id
                        val highlightColorState = animateColorAsState(
                            targetValue = when {
                                isHighlighted -> if (sem.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)
                                isTargetSelected -> sem.accentBlue.copy(alpha = if (sem.isDark) 0.16f else 0.10f)
                                else -> Color.Transparent
                            },
                            animationSpec = tween(durationMillis = if (isHighlighted || isTargetSelected) 160 else 360),
                            label = "msg_row_highlight"
                        )
                        val targetBarColorState = animateColorAsState(
                            targetValue = if (isTargetSelected) sem.accentBlue else Color.Transparent,
                            animationSpec = tween(durationMillis = if (isTargetSelected) 160 else 300),
                            label = "msg_row_target_bar"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    val c = highlightColorState.value
                                    if (c.alpha > 0.001f) drawRect(c)
                                    val bar = targetBarColorState.value
                                    if (bar.alpha > 0.001f) {
                                        drawRect(color = bar, size = Size(3.dp.toPx(), size.height))
                                    }
                                }
                                .pointerInput(msg.id, canSwipeReply, canSwipeEdit) {
                                    if (!canSwipeReply) return@pointerInput
                                    val touchSlop = viewConfiguration.touchSlop
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        var lockedDir = 0 // 0 = undecided, +1 = reply (right), -1 = edit (left)
                                        var totalDx = 0f
                                        var totalDy = 0f
                                        var activePointerId = down.id
                                        var cancelled = false

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == activePointerId }
                                                ?: event.changes.firstOrNull()
                                                ?: break
                                            activePointerId = change.id
                                            if (!change.pressed) {
                                                break
                                            }
                                            val delta = change.positionChange()
                                            totalDx += delta.x
                                            totalDy += delta.y

                                            if (lockedDir == 0) {
                                                if (listState.isScrollInProgress) {
                                                    // Yield immediately if list is already scrolling vertically.
                                                    cancelled = true
                                                    break
                                                }
                                                if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx)) {
                                                    // Pure vertical scroll / overscroll: let LazyColumn + overScrollVertical handle it.
                                                    cancelled = true
                                                    break
                                                }
                                                if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy) * 1.15f) {
                                                    lockedDir = when {
                                                        totalDx > 0f -> 1
                                                        totalDx < 0f && canSwipeEdit -> -1
                                                        else -> {
                                                            cancelled = true
                                                            break
                                                        }
                                                    }
                                                } else {
                                                    continue
                                                }
                                            }

                                            // Horizontal swipe is locked: consume BOTH axes so upward drift never triggers vertical overscroll.
                                            change.consume()
                                            val dragAmount = delta.x
                                            val cur = swipeOffset.value
                                            val rawNext = cur + dragAmount
                                            if (lockedDir == 1) {
                                                val damped = when {
                                                    rawNext <= 0f -> 0f
                                                    rawNext <= replyTriggerPx -> rawNext
                                                    else -> {
                                                        val over = rawNext - replyTriggerPx
                                                        (replyTriggerPx + over * 0.28f).coerceAtMost(replyMaxPx)
                                                    }
                                                }
                                                val crossed = damped >= replyTriggerPx
                                                if (crossed && !swipeArmed.value) {
                                                    swipeArmed.value = true
                                                    haptic("tick")
                                                } else if (!crossed && swipeArmed.value) {
                                                    swipeArmed.value = false
                                                }
                                                editSwipeArmed.value = false
                                                scope.launch { swipeOffset.snapTo(damped) }
                                            } else if (lockedDir == -1 && canSwipeEdit) {
                                                val mag = -rawNext
                                                val dampedMag = when {
                                                    mag <= 0f -> 0f
                                                    mag <= editTriggerPx -> mag
                                                    else -> {
                                                        val over = mag - editTriggerPx
                                                        (editTriggerPx + over * 0.24f).coerceAtMost(editMaxPx)
                                                    }
                                                }
                                                val crossed = dampedMag >= editTriggerPx
                                                if (crossed && !editSwipeArmed.value) {
                                                    editSwipeArmed.value = true
                                                    haptic("tick")
                                                } else if (!crossed && editSwipeArmed.value) {
                                                    editSwipeArmed.value = false
                                                }
                                                swipeArmed.value = false
                                                scope.launch { swipeOffset.snapTo(-dampedMag) }
                                            }
                                        }

                                        if (!cancelled && lockedDir != 0) {
                                            val dir = lockedDir
                                            val shouldReply = dir == 1 && swipeOffset.value >= replyTriggerPx
                                            val shouldEdit = dir == -1 && canSwipeEdit && swipeOffset.value <= -editTriggerPx
                                            swipeArmed.value = false
                                            editSwipeArmed.value = false
                                            if (shouldReply) {
                                                if (editTarget != null) draft = TextFieldValue("")
                                                replyTarget = msg
                                                editTarget = null
                                                runCatching { composerFocusRequester.requestFocus() }
                                                keyboardController?.show()
                                            } else if (shouldEdit) {
                                                editTarget = msg
                                                replyTarget = null
                                                draft = TextFieldValue(msg.text, selection = TextRange(msg.text.length))
                                                runCatching { composerFocusRequester.requestFocus() }
                                                keyboardController?.show()
                                            }
                                        }
                                        if (swipeOffset.value != 0f) {
                                            swipeArmed.value = false
                                            editSwipeArmed.value = false
                                            scope.launch {
                                                swipeOffset.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.72f,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                        ) {
                            if (canSwipeReply) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(start = 14.dp)
                                        .size(32.dp)
                                        .graphicsLayer {
                                            val progress = (swipeOffset.value / replyTriggerPx).coerceIn(0f, 1.18f)
                                            alpha = progress.coerceIn(0f, 1f)
                                            val s = (0.55f + progress * 0.45f).coerceAtMost(1.12f)
                                            scaleX = s
                                            scaleY = s
                                            translationX = -(1f - progress.coerceIn(0f, 1f)) * replyIconStartPx
                                        }
                                        .background(
                                            if (swipeArmed.value) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh,
                                            CircleShape
                                        )
                                        .border(
                                            1.dp,
                                            if (swipeArmed.value) sem.accentBlue else barBorder,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                                        contentDescription = "Odpovědět",
                                        tint = if (swipeArmed.value) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (canSwipeEdit) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 14.dp)
                                        .size(32.dp)
                                        .graphicsLayer {
                                            val progress = (-swipeOffset.value / editTriggerPx).coerceIn(0f, 1.18f)
                                            alpha = progress.coerceIn(0f, 1f)
                                            val s = (0.55f + progress * 0.45f).coerceAtMost(1.12f)
                                            scaleX = s
                                            scaleY = s
                                            translationX = (1f - progress.coerceIn(0f, 1f)) * replyIconStartPx
                                        }
                                        .background(
                                            if (editSwipeArmed.value) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh,
                                            CircleShape
                                        )
                                        .border(
                                            1.dp,
                                            if (editSwipeArmed.value) sem.accentBlue else barBorder,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Upravit",
                                        tint = if (editSwipeArmed.value) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { translationX = swipeOffset.value }
                                    .padding(horizontal = 12.dp, vertical = 3.dp),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                                verticalAlignment = Alignment.Bottom
                            ) {
                            if (!isMine) {
                                val isLastMsg = msg.id == messages.lastOrNull()?.id
                                val showAvatarHere = !row.groupedWithNext && !(isLastMsg && isAnyoneTyping)
                                val avatarBottomPad = if (msg.reactions.isNotEmpty()) 16.dp else 0.dp
                                if (showAvatarHere && contact != null) {
                                    Box(modifier = Modifier.padding(bottom = avatarBottomPad)) {
                                        QeroAvatar(
                                            name = contact.name,
                                            avatarUrl = if (contact.deleted) null else contact.avatarUrl,
                                            size = 28.dp,
                                            tint = sem.accentBlue,
                                            onClick = { onOpenContactProfile(contact.id) }
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.padding(bottom = avatarBottomPad).size(28.dp))
                                }
                                Spacer(Modifier.size(7.dp))
                            }

                            val mediaAttachments = msg.attachments.filter { att ->
                                val isRisky = att.risky || QeroAttachmentCompressor.isRiskyFile(att.fileName)
                                val isImg = QeroAttachmentCompressor.isInlineImageMime(att.contentType)
                                val isVid = QeroAttachmentCompressor.isVideoMime(att.contentType, att.fileName)
                                !isRisky && (isImg || isVid)
                            }
                            val otherAttachments = msg.attachments.filterNot { it in mediaAttachments }
                            val hasBubbleContent = msg.text.isNotBlank() || row.replyPreview != null || otherAttachments.isNotEmpty()

                            Column(
                                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                                // Overlap reaction pills onto the bubble's bottom edge while preserving full touch bounds
                                verticalArrangement = Arrangement.spacedBy((-7).dp)
                            ) {
                            Column(
                                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                            if (!isMine && !groupedWithPrev && !hasBubbleContent && mediaAttachments.isNotEmpty()) {
                                Text(
                                    text = contact?.name ?: "Uživatel",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF60A5FA),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                            if (mediaAttachments.isNotEmpty()) {
                                mediaAttachments.forEachIndexed { mediaIdx, att ->
                                    val attUrl = manager.resolveAttachmentUrl(att)
                                    val thumbUrl = manager.resolveAttachmentThumbnailUrl(att)
                                    val isVideo = QeroAttachmentCompressor.isVideoMime(att.contentType, att.fileName)
                                    val isLastMediaOnly = !hasBubbleContent && mediaIdx == mediaAttachments.lastIndex
                                    val (cardW, cardH) = computeMediaCardSizeDp(
                                        width = att.width,
                                        height = att.height,
                                        defaultRatio = if (isVideo) 16f / 10f else 4f / 3f
                                    )
                                    val mediaShape = RoundedCornerShape(16.dp)
                                    Box(
                                        modifier = Modifier
                                            .size(width = cardW, height = cardH)
                                            .graphicsLayer { alpha = if (isPending) 0.72f else 1f }
                                            .clip(mediaShape)
                                            .background(if (sem.isDark) Color(0xFF141418) else Color(0xFFE4E4E7))
                                            .border(
                                                1.dp,
                                                if (isMine) Color.White.copy(alpha = 0.14f) else incomingBorder,
                                                mediaShape
                                            )
                                            .combinedClickable(
                                                onClick = {
                                                    haptic("tick")
                                                    if (isVideo) playingAttachment = att
                                                    else onPreviewImage(attUrl, att.fileName)
                                                },
                                                onLongClick = {
                                                    haptic("medium")
                                                    actionMessage = msg
                                                }
                                            )
                                    ) {
                                        if (isVideo) {
                                            QeroVideoPreview(
                                                videoUrl = attUrl,
                                                thumbnailUrl = thumbUrl.takeIf { it != attUrl },
                                                authToken = manager.getCurrentAuthToken(),
                                                contentDescription = att.fileName,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            // Center play button over video preview
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .size(50.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.54f))
                                                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "Přehrát video",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                            // Compact size + encryption badge at bottom-left
                                            Row(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(
                                                        start = 8.dp,
                                                        bottom = if (isLastMediaOnly && msg.reactions.isNotEmpty()) 14.dp else 8.dp
                                                    )
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.Black.copy(alpha = 0.58f))
                                                    .padding(horizontal = 6.dp, vertical = 2.5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = QeroAttachmentCompressor.formatSize(att.sizeBytes),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White
                                                )
                                                if (att.encrypted) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Lock,
                                                        contentDescription = "Šifrováno",
                                                        tint = Color(0xFF86EFAC),
                                                        modifier = Modifier.size(9.5.dp)
                                                    )
                                                }
                                            }
                                        } else if (QeroAttachmentCompressor.isGifMime(att.contentType, att.fileName)) {
                                            QeroAnimatedGifImage(
                                                urlOrUri = attUrl,
                                                contentDescription = att.fileName,
                                                authToken = manager.getCurrentAuthToken(),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                                fallback = {
                                                    RemoteImage(
                                                        url = thumbUrl,
                                                        contentDescription = att.fileName,
                                                        contentScale = ContentScale.Crop,
                                                        maxDimPx = 640,
                                                        authToken = manager.getCurrentAuthToken(),
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(
                                                        start = 8.dp,
                                                        bottom = if (isLastMediaOnly && msg.reactions.isNotEmpty()) 14.dp else 8.dp
                                                    )
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color.Black.copy(alpha = 0.62f))
                                                    .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                            ) {
                                                Text(
                                                    text = "GIF",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.White
                                                )
                                            }
                                        } else {
                                            RemoteImage(
                                                url = thumbUrl,
                                                contentDescription = att.fileName,
                                                contentScale = ContentScale.Crop,
                                                maxDimPx = if (thumbUrl != attUrl) 640 else 1024,
                                                authToken = manager.getCurrentAuthToken(),
                                                modifier = Modifier.fillMaxSize(),
                                                fallback = {
                                                    Box(
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Image,
                                                            contentDescription = null,
                                                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                        if (isLastMediaOnly) {
                                            Text(
                                                text = row.metaLabel,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(
                                                        end = 8.dp,
                                                        bottom = if (msg.reactions.isNotEmpty()) 14.dp else 8.dp
                                                    )
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.Black.copy(alpha = 0.56f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (hasBubbleContent) {
                            val emojiOnly = row.isEmojiOnly
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 290.dp)
                                    .graphicsLayer { alpha = if (isPending) 0.72f else 1f }
                                    .then(
                                        if (emojiOnly) {
                                            Modifier
                                        } else {
                                            Modifier
                                                .clip(row.bubbleShape)
                                                .background(if (isMine) outgoingBg else incomingBg, row.bubbleShape)
                                                .then(if (!isMine) Modifier.border(1.dp, incomingBorder, row.bubbleShape) else Modifier)
                                        }
                                    )
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = {
                                            haptic("medium")
                                            actionMessage = msg
                                        }
                                    )
                                    .padding(
                                        start = if (emojiOnly) 6.dp else 13.dp,
                                        end = if (emojiOnly) 6.dp else 13.dp,
                                        top = if (emojiOnly) 2.dp else 9.dp,
                                        bottom = when {
                                            emojiOnly && msg.reactions.isNotEmpty() -> 10.dp
                                            emojiOnly -> 2.dp
                                            msg.reactions.isNotEmpty() -> 13.dp
                                            else -> 9.dp
                                        }
                                    )
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    if (row.replyPreview != null) {
                                        val replyId = msg.replyTo?.id?.takeIf { it.isNotBlank() && msg.replyTo?.deleted != true }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isMine) Color.Black.copy(alpha = 0.25f) else MiuixTheme.colorScheme.surfaceContainerHigh,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .then(
                                                    if (replyId != null) Modifier.clickable { jumpToQuotedMessage(replyId) }
                                                    else Modifier
                                                )
                                                .padding(start = 6.dp, end = 9.dp, top = 5.dp, bottom = 5.dp),
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                Modifier
                                                    .width(3.dp)
                                                    .height(22.dp)
                                                    .background(
                                                        if (isMine) Color.White.copy(alpha = 0.72f) else sem.accentBlue,
                                                        CircleShape
                                                    )
                                            )
                                            Text(
                                                text = row.replyPreview,
                                                fontSize = 11.sp,
                                                color = if (isMine) Color.White.copy(alpha = 0.88f) else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (!isMine && !groupedWithPrev) {
                                        Text(contact?.name ?: "Uživatel", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF60A5FA))
                                    }
                                    if (otherAttachments.isNotEmpty()) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(top = 2.dp, bottom = if (msg.text.isNotBlank()) 2.dp else 0.dp)
                                        ) {
                                            otherAttachments.forEach { att ->
                                                val isAudio = QeroAttachmentCompressor.isAudioMime(att.contentType, att.fileName)
                                                val isRisky = att.risky || QeroAttachmentCompressor.isRiskyFile(att.fileName)
                                                when {
                                                    isAudio && !isRisky -> {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .background(
                                                                    if (isMine) Color.Black.copy(alpha = 0.24f) else MiuixTheme.colorScheme.surfaceContainerHigh,
                                                                    RoundedCornerShape(12.dp)
                                                                )
                                                                .clickable {
                                                                    haptic("tick")
                                                                    playingAttachment = att
                                                                }
                                                                .padding(horizontal = 10.dp, vertical = 9.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(34.dp)
                                                                    .background(
                                                                        if (isMine) Color.White.copy(alpha = 0.22f) else sem.accentBlue.copy(alpha = 0.18f),
                                                                        CircleShape
                                                                    ),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.PlayArrow,
                                                                    contentDescription = "Přehrát",
                                                                    tint = if (isMine) Color.White else sem.accentBlue,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = att.fileName.ifBlank { "Audio" },
                                                                    fontSize = 12.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = if (isMine) Color.White else MiuixTheme.colorScheme.onSurface,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Text(
                                                                        text = "Přehrát · " + QeroAttachmentCompressor.formatSize(att.sizeBytes),
                                                                        fontSize = 10.sp,
                                                                        color = if (isMine) Color.White.copy(alpha = 0.72f) else MiuixTheme.colorScheme.onSurfaceVariantSummary
                                                                    )
                                                                    if (att.encrypted) {
                                                                        Icon(
                                                                            imageVector = Icons.Rounded.Lock,
                                                                            contentDescription = "Šifrováno",
                                                                            tint = if (isMine) Color.White.copy(alpha = 0.72f) else sem.positive,
                                                                            modifier = Modifier.size(10.dp)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                    else -> {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(
                                                                    when {
                                                                        isRisky -> Color(0xFFF59E0B).copy(alpha = if (isMine) 0.24f else 0.14f)
                                                                        isMine -> Color.Black.copy(alpha = 0.22f)
                                                                        else -> MiuixTheme.colorScheme.surfaceContainerHigh
                                                                    },
                                                                    RoundedCornerShape(10.dp)
                                                                )
                                                                .then(
                                                                    if (isRisky) Modifier.border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                                                    else Modifier
                                                                )
                                                                .clickable {
                                                                    haptic("tick")
                                                                    if (isRisky) riskyConfirmAttachment = att
                                                                    else manager.downloadAndOpenAttachment(context, att)
                                                                }
                                                                .padding(horizontal = 9.dp, vertical = 7.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isRisky) Icons.Rounded.WarningAmber else Icons.Rounded.Description,
                                                                contentDescription = null,
                                                                tint = when {
                                                                    isRisky -> Color(0xFFF59E0B)
                                                                    isMine -> Color.White
                                                                    else -> sem.accentBlue
                                                                },
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = att.fileName.ifBlank { "Příloha" },
                                                                    fontSize = 12.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = if (isMine) Color.White else MiuixTheme.colorScheme.onSurface,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Text(
                                                                        text = (if (isRisky) "Spustitelný soubor · " else "") + QeroAttachmentCompressor.formatSize(att.sizeBytes),
                                                                        fontSize = 10.sp,
                                                                        color = if (isMine) Color.White.copy(alpha = 0.72f) else MiuixTheme.colorScheme.onSurfaceVariantSummary
                                                                    )
                                                                    if (att.encrypted) {
                                                                        Icon(
                                                                            imageVector = Icons.Rounded.Lock,
                                                                            contentDescription = "Šifrováno",
                                                                            tint = if (isMine) Color.White.copy(alpha = 0.72f) else sem.positive,
                                                                            modifier = Modifier.size(10.dp)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (msg.text.isNotBlank()) {
                                        if (row.isEmojiOnly) {
                                            Text(
                                                text = msg.text.trim(),
                                                fontSize = 36.sp,
                                                lineHeight = 42.sp
                                            )
                                        } else {
                                            Text(
                                                text = row.formattedText,
                                                fontSize = 13.5.sp,
                                                color = if (isMine) Color.White else MiuixTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    if (row.trustedLinkUrl != null && !row.isEmojiOnly) {
                                        QeroTrustedLinkPreviewCard(
                                            url = row.trustedLinkUrl,
                                            isMine = isMine,
                                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = row.metaLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            row.isEmojiOnly -> MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.72f)
                                            isMine -> Color.White.copy(alpha = 0.75f)
                                            else -> MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f)
                                        },
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                            }
                            }
                            if (msg.reactions.isNotEmpty()) {
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(
                                        3.dp,
                                        if (isMine) Alignment.End else Alignment.Start
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .widthIn(max = 276.dp)
                                        .padding(
                                            start = if (isMine) 0.dp else 8.dp,
                                            end = if (isMine) 8.dp else 0.dp,
                                            bottom = 2.dp
                                        )
                                ) {
                                    msg.reactions.forEach { reaction ->
                                        val active = reaction.reactedByMe
                                        val pillBg = when {
                                            active -> lerp(threadBg, sem.accentBlue, if (sem.isDark) 0.28f else 0.16f)
                                            sem.isDark -> Color(0xFF1F1F24)
                                            else -> Color.White
                                        }
                                        val pillBorder = when {
                                            active -> sem.accentBlue.copy(alpha = if (sem.isDark) 0.72f else 0.65f)
                                            sem.isDark -> Color.White.copy(alpha = 0.13f)
                                            else -> Color.Black.copy(alpha = 0.10f)
                                        }
                                        val countColor = when {
                                            active && sem.isDark -> Color(0xFFBFDBFE)
                                            active -> Color(0xFF1D4ED8)
                                            else -> MiuixTheme.colorScheme.onSurface
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(threadBg, RoundedCornerShape(999.dp))
                                                .padding(1.5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(pillBg, RoundedCornerShape(999.dp))
                                                    .border(1.dp, pillBorder, RoundedCornerShape(999.dp))
                                                    .combinedClickable(
                                                        enabled = !isPending,
                                                        onClick = {
                                                            haptic("tick")
                                                            manager.toggleReaction(chatId, msg.id, reaction.emoji)
                                                        },
                                                        onLongClick = {
                                                            haptic("medium")
                                                            inspectingReactions = msg to reaction.emoji
                                                        }
                                                    )
                                                    .padding(horizontal = 7.dp, vertical = 2.5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(reaction.emoji, fontSize = 12.sp)
                                                Text(
                                                    text = reaction.count.toString(),
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = countColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            }
                            }
                        }
                    }
                }

                if (hasMore) {
                    item(key = "load_older") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isLoadingOlder || isJumpingToMessage) {
                                Row(
                                    modifier = Modifier
                                        .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(999.dp))
                                        .border(1.dp, barBorder, RoundedCornerShape(999.dp))
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 1.8.dp,
                                        color = sem.accentBlue
                                    )
                                    Text(
                                        text = "Načítám starší zprávy…",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            } else {
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }

        // Top panel (with optional frosted blur matching the bottom bar)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { topBarHeightPx = it.height }
                .background(barSurfaceColor)
                .then(barBlurModifier)
                .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showBackButton) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic("tick")
                                manager.closeChat()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Zpět",
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                        val otherUnreadCount = qero.chats
                            .filter { it.id != chatId }
                            .sumOf { it.unread.coerceAtLeast(0) }
                        if (otherUnreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-1).dp, y = 2.dp)
                                    .heightIn(min = 16.dp)
                                    .widthIn(min = 16.dp)
                                    .background(Color(0xFFF43F5E), CircleShape)
                                    .border(1.5.dp, barBg, CircleShape)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (otherUnreadCount > 99) "99+" else otherUnreadCount.toString(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                if (contact != null) {
                    QeroAvatar(
                        name = contact.name,
                        avatarUrl = if (contact.deleted) null else contact.avatarUrl,
                        size = 34.dp,
                        status = if (contact.isDisabled) null else contact.status,
                        tint = sem.accentBlue,
                        ringColor = barBg,
                        onClick = { onOpenContactProfile(contact.id) }
                    )
                    Spacer(Modifier.width(4.dp))
                }
                // Contact name + Android channel DropdownMenu with icons
                Box(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showChannelBar = true }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = contact?.name ?: chat.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MiuixTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Vybrat kanál",
                                modifier = Modifier.size(16.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val curIcon = chat.icon?.trim().orEmpty()
                            if (curIcon.startsWith("http://") || curIcon.startsWith("https://")) {
                                RemoteImage(
                                    url = curIcon,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp))
                                )
                            } else if (curIcon.isNotEmpty()) {
                                Text(curIcon.take(2), fontSize = 10.sp)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Tag,
                                    contentDescription = null,
                                    tint = Color(0xFF60A5FA),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Text(
                                text = when {
                                    isJumpingToMessage -> "Načítám starší zprávy…"
                                    typingUsers.isNotEmpty() -> "píše…"
                                    contact?.isDisabled == true -> contact.lockReason
                                    !contact?.statusText.isNullOrBlank() -> "${chat.name} • ${contact?.statusText.orEmpty()}"
                                    else -> chat.name
                                },
                                fontSize = 11.5.sp,
                                fontWeight = if (typingUsers.isNotEmpty() || isJumpingToMessage) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (typingUsers.isNotEmpty() || isJumpingToMessage) Color(0xFF60A5FA) else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showChannelBar,
                        onDismissRequest = { showChannelBar = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = if (sem.isDark) Color(0xFF1C1C22) else Color.White,
                        border = BorderStroke(1.dp, barBorder),
                        modifier = Modifier.widthIn(min = 210.dp, max = 300.dp)
                    ) {
                        contactChats.forEach { ch ->
                            val active = ch.id == chatId
                            val ico = ch.icon?.trim().orEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .combinedClickable(
                                        onClick = {
                                            haptic("tick")
                                            showChannelBar = false
                                            if (!active) manager.openChat(ch.id)
                                        },
                                        onLongClick = if (!ch.global) {
                                            {
                                                haptic("medium")
                                                showChannelBar = false
                                                onEditChannel(ch)
                                            }
                                        } else null
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            if (active) sem.accentBlue.copy(alpha = 0.18f)
                                            else MiuixTheme.colorScheme.surfaceContainerHigh
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        ico.startsWith("http://") || ico.startsWith("https://") -> RemoteImage(
                                            url = ico,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp))
                                        )
                                        ico.isNotEmpty() -> Text(ico.take(2), fontSize = 13.sp)
                                        else -> Icon(
                                            imageVector = Icons.Rounded.Tag,
                                            contentDescription = null,
                                            tint = if (active) sem.accentBlue else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = ch.name,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) sem.accentBlue else MiuixTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (ch.unread > 0) {
                                        Box(
                                            modifier = Modifier
                                                .background(Color(0xFFEF4444), RoundedCornerShape(999.dp))
                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = if (ch.unread > 99) "99+" else ch.unread.toString(),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    if (active) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = sem.accentBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (!ch.global) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    haptic("tick")
                                                    showChannelBar = false
                                                    onEditChannel(ch)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Upravit kanál",
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (contact != null && !contact.isDisabled) {
                            HorizontalDivider(color = barBorder)
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = sem.accentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = "Nový kanál",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sem.accentBlue
                                    )
                                },
                                onClick = {
                                    haptic("tick")
                                    showChannelBar = false
                                    onCreateChannel()
                                }
                            )
                        }
                    }
                }

                // 3-dot Android overflow menu
                Box {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic("tick")
                                showOverflowMenu = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Další akce",
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = if (sem.isDark) Color(0xFF1C1C22) else Color.White,
                        border = BorderStroke(1.dp, barBorder),
                        modifier = Modifier.widthIn(min = 210.dp)
                    ) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            text = { Text("Hledat ve zprávách", fontSize = 13.5.sp) },
                            onClick = {
                                showOverflowMenu = false
                                haptic("tick")
                                searchOpen = true
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.VerticalAlignTop, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            text = { Text("Skočit na první zprávu", fontSize = 13.5.sp) },
                            onClick = {
                                showOverflowMenu = false
                                jumpToFirstMessage()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            text = { Text("Obnovit zprávy", fontSize = 13.5.sp) },
                            onClick = {
                                showOverflowMenu = false
                                haptic("tick")
                                manager.openChat(chatId)
                            }
                        )
                        if (!chat.global) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                text = { Text("Upravit kanál", fontSize = 13.5.sp) },
                                onClick = {
                                    showOverflowMenu = false
                                    onEditChannel(chat)
                                }
                            )
                        }
                        if (contact != null) {
                            val isMutedContact = contact.id in qero.mutedContactIds
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                text = { Text("Zobrazit profil", fontSize = 13.5.sp) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenContactProfile(contact.id)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isMutedContact) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = if (isMutedContact) "Zrušit ztlumení" else "Ztlumit uživatele",
                                        fontSize = 13.5.sp
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    haptic("tick")
                                    manager.toggleMuteContact(contact.id)
                                }
                            )
                            HorizontalDivider(color = barBorder)
                            if (!contact.removed && !contact.deleted) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonRemove,
                                            contentDescription = null,
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "Odebrat z přátel",
                                            fontSize = 13.5.sp,
                                            color = MiuixTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        haptic("medium")
                                        pendingConfirm = QeroConfirmState(
                                            title = "Odebrat z přátel?",
                                            message = "Opravdu chceš odebrat uživatele ${contact.name} z přátel? Zprávy v historii zůstanou, ale nepůjde psát nové.",
                                            confirmLabel = "Odebrat",
                                            destructive = false,
                                            onConfirm = { manager.removeFriend(contact.id) }
                                        )
                                    }
                                )
                            }
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Block,
                                        contentDescription = null,
                                        tint = if (contact.blocked) sem.warning else sem.danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = if (contact.blocked) "Odblokovat uživatele" else "Zablokovat uživatele",
                                        fontSize = 13.5.sp,
                                        color = if (contact.blocked) sem.warning else sem.danger
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    haptic("medium")
                                    if (contact.blocked) {
                                        manager.setContactBlocked(contact.id, false)
                                    } else {
                                        pendingConfirm = QeroConfirmState(
                                            title = "Zablokovat uživatele?",
                                            message = "${contact.name} ti nebude moci posílat zprávy ani žádosti o přátelství.",
                                            confirmLabel = "Zablokovat",
                                            onConfirm = { manager.setContactBlocked(contact.id, true) }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
            if (searchOpen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .border(1.dp, barBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(17.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Hledat v tomto chatu…",
                                fontSize = 12.5.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f)
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 12.5.sp),
                            cursorBrush = SolidColor(sem.accentBlue),
                            modifier = Modifier.fillMaxWidth().focusRequester(searchFocusRequester)
                        )
                    }
                    if (searchQuery.isNotBlank()) {
                        if (isSearchingOlder) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 1.8.dp,
                                color = sem.accentBlue
                            )
                        }
                        Text(
                            text = when {
                                isSearchingOlder -> "…"
                                searchMatches.isEmpty() && searchExhausted -> "0/0"
                                searchMatches.isEmpty() -> "0"
                                else -> "${searchMatchIdx + 1}/${searchMatches.size}"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Předchozí shoda",
                            tint = if (searchMatches.isNotEmpty() || (hasMore && !isSearchingOlder)) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.35f),
                            modifier = Modifier
                                .size(20.dp)
                                .clickable(enabled = !isSearchingOlder && (searchMatches.isNotEmpty() || hasMore)) {
                                    if (searchMatchIdx > 0 && searchMatches.isNotEmpty()) {
                                        val nextIdx = searchMatchIdx - 1
                                        searchMatchIdx = nextIdx
                                        jumpToQuotedMessage(searchMatches[nextIdx])
                                    } else if (hasMore) {
                                        val q = searchQuery.trim().lowercase()
                                        scope.launch {
                                            isSearchingOlder = true
                                            try {
                                                val prevMatchCount = searchMatches.size
                                                var safety = 0
                                                var foundOlderId: String? = null
                                                while (safety < 15 && manager.state.value.hasMoreByChat[chatId] == true) {
                                                    safety++
                                                    val loaded = manager.loadOlderMessagesPage(chatId, showErrorToast = false)
                                                    if (!loaded) break
                                                    val updatedMatches = manager.state.value.messagesByChat[chatId].orEmpty()
                                                        .filter { it.text.lowercase().contains(q) }
                                                    if (updatedMatches.size > prevMatchCount) {
                                                        val newIdx = updatedMatches.size - prevMatchCount - 1
                                                        searchMatchIdx = newIdx.coerceAtLeast(0)
                                                        foundOlderId = updatedMatches[searchMatchIdx].id
                                                        break
                                                    }
                                                }
                                                if (foundOlderId != null) {
                                                    isSearchingOlder = false
                                                    jumpToQuotedMessage(foundOlderId)
                                                } else if (searchMatches.isNotEmpty()) {
                                                    searchMatchIdx = searchMatches.lastIndex
                                                    jumpToQuotedMessage(searchMatches[searchMatchIdx])
                                                }
                                            } finally {
                                                isSearchingOlder = false
                                            }
                                        }
                                    } else if (searchMatches.isNotEmpty()) {
                                        searchMatchIdx = searchMatches.lastIndex
                                        jumpToQuotedMessage(searchMatches[searchMatchIdx])
                                    }
                                }
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Další shoda",
                            tint = if (searchMatches.isNotEmpty()) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.35f),
                            modifier = Modifier
                                .size(20.dp)
                                .clickable(enabled = searchMatches.isNotEmpty()) {
                                    val nextIdx = if (searchMatchIdx < searchMatches.lastIndex) searchMatchIdx + 1 else 0
                                    searchMatchIdx = nextIdx
                                    jumpToQuotedMessage(searchMatches[nextIdx])
                                }
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Zavřít hledání",
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable {
                                searchOpen = false
                                searchQuery = ""
                            }
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(barBorder))
        }

        // Bottom panel (reply/edit preview + composer with optional frosted blur)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { bottomBarHeightPx = it.height }
                .background(barSurfaceColor)
                .then(barBlurModifier)
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(barBorder))
            // Reply / Edit preview
            val previewMsg = editTarget ?: replyTarget
            if (previewMsg != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, top = 7.dp, bottom = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
                            .border(1.dp, barBorder, RoundedCornerShape(14.dp))
                            .clickable { jumpToQuotedMessage(previewMsg.id) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (editTarget != null) Icons.Rounded.Edit else Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(15.dp)
                        )
                        val previewBody = previewMsg.text.trim().take(60).ifEmpty {
                            qeroAttachmentPreviewLabel(previewMsg.attachments)
                        }
                        Text(
                            text = (if (editTarget != null) "Upravuješ: " else "Odpověď: ") + previewBody,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (editTarget != null) draft = TextFieldValue("")
                                    replyTarget = null
                                    editTarget = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Zrušit",
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Composer (1:1 with Svelte, always above keyboard)
            if (contact?.isDisabled == true) {
                val canResendFriendRequest = (contact.removed || contact.removedMe) &&
                    !contact.deleted && !contact.blocked && !contact.blockedMe
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = contact.lockReason,
                        fontSize = 12.sp,
                        color = sem.danger,
                        textAlign = TextAlign.Center
                    )
                    if (canResendFriendRequest) {
                        Button(
                            onClick = {
                                haptic("tick")
                                manager.sendFriendRequestByContactId(contact.id) { ok, needsCode ->
                                    if (!ok && needsCode) {
                                        readdFriendCode = ""
                                        showReaddFriendSheet = true
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColorsPrimary()
                        ) {
                            Text(
                                text = "Poslat žádost o přátelství",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            } else {
                if (pendingAttachments.isNotEmpty() && editTarget == null) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(pendingAttachments, key = { it.localId }) { att ->
                            val isImage = QeroAttachmentCompressor.isInlineImageMime(att.contentType) && att.localUri != null
                            val isVideo = QeroAttachmentCompressor.isVideoMime(att.contentType, att.fileName) && att.localUri != null
                            if (isImage || isVideo) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MiuixTheme.colorScheme.surfaceContainer)
                                        .border(1.dp, barBorder, RoundedCornerShape(14.dp))
                                        .clickable {
                                            haptic("tick")
                                            previewPendingId = att.localId
                                        }
                                ) {
                                    val isPendingGif = QeroAttachmentCompressor.isGifMime(att.contentType, att.fileName)
                                    if (isPendingGif) {
                                        QeroAnimatedGifImage(
                                            urlOrUri = att.localUri,
                                            contentDescription = att.fileName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        LocalUriImage(
                                            uriString = att.localUri,
                                            contentDescription = att.fileName,
                                            maxDimPx = 256,
                                            contentScale = ContentScale.Crop,
                                            isVideo = isVideo,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    if (isVideo && !att.uploading) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.58f))
                                                .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Video",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    if (att.uploading) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.48f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else {
                                        val isOrig = att.originalQuality && !att.wasCompressed &&
                                            QeroAttachmentCompressor.isCompressibleImageMime(att.contentType)
                                        val badgeText = when {
                                            isOrig -> "HD"
                                            att.sizeBytes > 0L -> QeroAttachmentCompressor.formatSize(att.sizeBytes)
                                            else -> ""
                                        }
                                        if (badgeText.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(4.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(
                                                        if (isOrig) sem.accentBlue.copy(alpha = 0.90f)
                                                        else Color.Black.copy(alpha = 0.68f)
                                                    )
                                                    .padding(horizontal = 4.dp, vertical = 1.5.dp)
                                            ) {
                                                Text(
                                                    text = badgeText,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.68f))
                                            .clickable {
                                                if (previewPendingId == att.localId) previewPendingId = null
                                                manager.removePendingAttachment(chatId, att.localId)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Odebrat",
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                                        .border(1.dp, barBorder, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (att.uploading) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = sem.accentBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (QeroAttachmentCompressor.isInlineImageMime(att.contentType)) Icons.Rounded.Image else Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = sem.accentBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = att.fileName,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 140.dp)
                                        )
                                        val sizeLabel = buildString {
                                            if (att.sizeBytes > 0L) append(QeroAttachmentCompressor.formatSize(att.sizeBytes))
                                            if (att.wasCompressed) append(" · zmenšeno")
                                        }
                                        if (sizeLabel.isNotBlank()) {
                                            Text(
                                                text = sizeLabel,
                                                fontSize = 9.5.sp,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Odebrat",
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clickable { manager.removePendingAttachment(chatId, att.localId) }
                                    )
                                }
                            }
                        }
                    }
                }
                val canSend = if (editTarget != null) {
                    draft.text.isNotBlank()
                } else {
                    (draft.text.isNotBlank() || readyAttachments.isNotEmpty()) && !isUploadingAttachment
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (editTarget == null) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(16.dp))
                                .border(1.dp, barBorder, RoundedCornerShape(16.dp))
                                .clickable {
                                    haptic("tick")
                                    showAttachMenu = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Přidat přílohu",
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    val composerInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(18.dp))
                            .border(1.dp, barBorder, RoundedCornerShape(18.dp))
                            .clickable(interactionSource = composerInteraction, indication = null) {
                                composerFocusRequester.requestFocus()
                                keyboardController?.show()
                            },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        BasicTextField(
                            value = draft,
                            onValueChange = {
                                draft = it
                                if (it.text.isNotBlank()) manager.notifyTyping(chatId)
                            },
                            maxLines = 5,
                            textStyle = TextStyle(
                                color = MiuixTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            ),
                            cursorBrush = SolidColor(sem.accentBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(composerFocusRequester),
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .padding(horizontal = 15.dp, vertical = 13.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (draft.text.isEmpty()) {
                                        Text(
                                            text = "Napiš do #${chat.name}…",
                                            fontSize = 15.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (canSend) outgoingBg else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(16.dp))
                            .clickable(enabled = canSend) {
                                haptic("tick")
                                val textToSend = draft.text.trim()
                                val editing = editTarget
                                if (editing != null) {
                                    draft = TextFieldValue("")
                                    editTarget = null
                                    manager.editMessage(chatId, editing.id, textToSend) { ok ->
                                        if (!ok && draft.text.isEmpty()) {
                                            draft = TextFieldValue(textToSend, selection = TextRange(textToSend.length))
                                        }
                                    }
                                } else {
                                    val replySnap = replyTarget
                                    val attSnap = readyAttachments
                                    draft = TextFieldValue("")
                                    replyTarget = null
                                    manager.sendMessage(
                                        chatId = chatId,
                                        text = textToSend,
                                        replyToId = replySnap?.id,
                                        replyPreview = replySnap,
                                        attachmentIds = attSnap.map { it.id },
                                        attachmentsPreview = attSnap,
                                        onFailed = { failedText ->
                                            if (draft.text.isEmpty() && failedText.isNotBlank()) {
                                                draft = TextFieldValue(failedText, selection = TextRange(failedText.length))
                                            }
                                        }
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (editTarget != null) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Odeslat",
                            tint = if (canSend) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Scroll-to-bottom FAB (floats dynamically above blurred composer / reply bar)
        if (showScrollDown && messages.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = bottomBarHeightDp + 12.dp)
                    .size(38.dp)
                    .background(MiuixTheme.colorScheme.surfaceContainerHighest, CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .clickable {
                        scope.launch { listState.animateScrollToItem(0) }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Dolů", modifier = Modifier.size(18.dp))
            }
        }
    }

    OverlayBottomSheet(
        show = actionMessage != null,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = { actionMessage = null }
    ) {
        val m = actionMessage ?: return@OverlayBottomSheet
        val isMine = m.authorId == myId
        val quickEmojis = remember { listOf("👍", "❤️", "😂", "😮", "😢", "🔥") }
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!m.id.startsWith("pending-")) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
                        .border(1.dp, barBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    quickEmojis.forEach { emoji ->
                        val active = m.reactions.any { it.emoji == emoji && it.reactedByMe }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (active) sem.accentBlue.copy(alpha = 0.25f) else Color.Transparent, CircleShape)
                                .clickable {
                                    haptic("tick")
                                    manager.toggleReaction(chatId, m.id, emoji)
                                    actionMessage = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 20.sp)
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 140.dp)
                    .verticalScroll(rememberScrollState())
                    .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                    .border(1.dp, barBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = m.text.ifBlank { if (m.attachments.isNotEmpty()) "${m.attachments.size}× příloha" else "" },
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
            SheetActionRow(Icons.AutoMirrored.Rounded.Reply, "Odpovědět") {
                if (editTarget != null) draft = TextFieldValue("")
                replyTarget = m
                editTarget = null
                focusComposerAfterSheet = true
                actionMessage = null
            }
            if (!m.id.startsWith("pending-")) {
                SheetActionRow(Icons.AutoMirrored.Rounded.Forward, "Přeposlat") {
                    val firstAtt = m.attachments.firstOrNull()
                    actionMessage = null
                    onForward(
                        QeroForwardPayload(
                            text = m.text,
                            attachmentUrl = firstAtt?.let { manager.resolveAttachmentUrl(it) },
                            fileName = firstAtt?.fileName.orEmpty(),
                            contentType = firstAtt?.contentType.orEmpty()
                        )
                    )
                }
            }
            SheetActionRow(Icons.Rounded.ContentCopy, "Kopírovat text") {
                clipboard.setText(AnnotatedString(m.text))
                onNotify("Text zkopírován", false)
                actionMessage = null
            }
            if (isMine) {
                SheetActionRow(Icons.Rounded.Edit, "Upravit") {
                    editTarget = m
                    replyTarget = null
                    draft = TextFieldValue(m.text, selection = TextRange(m.text.length))
                    focusComposerAfterSheet = true
                    actionMessage = null
                }
                SheetActionRow(Icons.Rounded.Delete, "Smazat", tint = sem.danger) {
                    val targetMsg = m
                    actionMessage = null
                    pendingConfirm = QeroConfirmState(
                        title = "Smazat zprávu?",
                        message = "Tato zpráva bude trvale smazána pro oba účastníky.",
                        confirmLabel = "Smazat",
                        onConfirm = { manager.deleteMessage(chatId, targetMsg.id) }
                    )
                }
            }
        }
    }

    QeroInAppMediaPickerSheet(
        show = showAttachMenu,
        maxSelectable = (5 - pendingAttachments.count { it.error == null }).coerceAtLeast(1),
        originalQuality = uploadOriginalQuality,
        onOriginalQualityChange = { uploadOriginalQuality = it },
        onPickMediaUris = { uris ->
            uris.forEach { uri ->
                manager.uploadAttachment(chatId, context, uri, originalQuality = uploadOriginalQuality)
            }
        },
        onTakePhoto = {
            runCatching {
                val dir = File(context.cacheDir, "qero_camera").apply { mkdirs() }
                val photoFile = File(dir, "photo_${System.currentTimeMillis()}.jpg")
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    photoFile
                )
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            }.onFailure {
                onNotify("Fotoaparát se nepodařilo otevřít.", true)
            }
        },
        onOpenNativeGallery = {
            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
        },
        onOpenGifPicker = {
            showGifPicker = true
        },
        onOpenNativeFilePicker = {
            attachmentPicker.launch(arrayOf("*/*"))
        },
        onDismiss = { showAttachMenu = false }
    )

    QeroGifPickerSheet(
        show = showGifPicker,
        onPickGifUri = { uri ->
            manager.uploadAttachment(chatId, context, uri, originalQuality = true)
        },
        onNotify = onNotify,
        onDismiss = { showGifPicker = false }
    )

    val previewPending = previewPendingId?.let { id -> pendingAttachments.firstOrNull { it.localId == id } }
    LaunchedEffect(previewPendingId, pendingAttachments) {
        if (previewPendingId != null && previewPending == null) {
            previewPendingId = null
        }
    }
    if (previewPending != null && previewPending.localUri != null) {
        QeroPendingImagePreviewDialog(
            attachment = previewPending,
            onToggleOriginalQuality = { wantOriginal ->
                manager.setPendingAttachmentQuality(chatId, previewPending.localId, context, wantOriginal)
            },
            onRemove = {
                previewPendingId = null
                manager.removePendingAttachment(chatId, previewPending.localId)
            },
            onDismiss = { previewPendingId = null }
        )
    }

    StudentContextMenuSheet(
        state = contextMenuState,
        onDismiss = { contextMenuState = null }
    )

    playingAttachment?.let { att ->
        val mediaUrl = manager.resolveAttachmentUrl(att)
        QeroMediaPlayerDialog(
            url = mediaUrl,
            title = att.fileName,
            authToken = manager.getCurrentAuthToken(),
            onDownload = { onDone ->
                manager.saveMediaToDownloads(context, mediaUrl, att.fileName, att.contentType, onResult = onDone)
            },
            onShare = {
                manager.shareRemoteMedia(context, mediaUrl, att.fileName, att.contentType)
            },
            onForward = {
                playingAttachment = null
                onForward(
                    QeroForwardPayload(
                        text = "",
                        attachmentUrl = mediaUrl,
                        fileName = att.fileName,
                        contentType = att.contentType
                    )
                )
            },
            onDismiss = { playingAttachment = null }
        )
    }

    OverlayBottomSheet(
        show = inspectingReactions != null,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = { inspectingReactions = null }
    ) {
        val req = inspectingReactions ?: return@OverlayBottomSheet
        val liveMsg = messages.firstOrNull { it.id == req.first.id } ?: req.first
        val reactions = liveMsg.reactions
        LaunchedEffect(reactions.isEmpty()) {
            if (reactions.isEmpty()) inspectingReactions = null
        }
        val selectedEmoji = req.second.takeIf { sel -> sel == "__all__" || reactions.any { it.emoji == sel } }
            ?: reactions.firstOrNull()?.emoji.orEmpty()
        val totalCount = reactions.sumOf { it.count.coerceAtLeast(it.userIds.size) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Reakce na zprávu", fontSize = 16.sp, fontWeight = FontWeight.Black)
            if (reactions.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "all") {
                        val active = selectedEmoji == "__all__"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) sem.accentBlue.copy(alpha = 0.22f)
                                    else MiuixTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    1.dp,
                                    if (active) sem.accentBlue.copy(alpha = 0.65f) else Color.Transparent,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable {
                                    haptic("tick")
                                    inspectingReactions = liveMsg to "__all__"
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Vše · $totalCount",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) sem.accentBlue else MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }
                    items(reactions, key = { it.emoji }) { r ->
                        val active = selectedEmoji == r.emoji
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) sem.accentBlue.copy(alpha = 0.22f)
                                    else MiuixTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    1.dp,
                                    if (active) sem.accentBlue.copy(alpha = 0.65f) else Color.Transparent,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable {
                                    haptic("tick")
                                    inspectingReactions = liveMsg to r.emoji
                                }
                                .padding(horizontal = 10.dp, vertical = 5.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(r.emoji, fontSize = 13.sp)
                            Text(
                                text = r.count.toString(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) sem.accentBlue else MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            val rowsToShow = remember(reactions, selectedEmoji, myId, qero.contacts, qero.user) {
                val filtered = if (selectedEmoji == "__all__") reactions else reactions.filter { it.emoji == selectedEmoji }
                filtered.flatMap { r ->
                    val ids = r.userIds.distinct().ifEmpty {
                        if (r.reactedByMe && myId.isNotBlank()) listOf(myId) else emptyList()
                    }
                    if (ids.isNotEmpty()) {
                        ids.map { uid -> Triple(r.emoji, uid, r.count) }
                    } else {
                        listOf(Triple(r.emoji, "", r.count))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState(), overscrollEffect = null),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowsToShow.forEachIndexed { idx, (emoji, uid, count) ->
                    val isMe = uid.isNotBlank() && uid == myId
                    val c = if (!isMe && uid.isNotBlank()) qero.contacts.firstOrNull { it.id == uid } else null
                    val displayName = when {
                        isMe -> "Ty"
                        c != null -> if (c.deleted) "Smazaný uživatel" else c.name
                        uid.isBlank() -> if (count == 1) "1 uživatel" else "$count uživatelů"
                        else -> contact?.name ?: "Uživatel"
                    }
                    val avatarUrl = when {
                        isMe -> qero.user?.avatarUrl
                        c != null && !c.deleted -> c.avatarUrl
                        uid.isNotBlank() && contact?.id == uid && !contact.deleted -> contact.avatarUrl
                        else -> null
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainer)
                            .border(1.dp, barBorder, RoundedCornerShape(12.dp))
                            .clickable(enabled = isMe) {
                                haptic("tick")
                                manager.toggleReaction(chatId, liveMsg.id, emoji)
                            }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QeroAvatar(
                            name = displayName,
                            avatarUrl = avatarUrl,
                            size = 32.dp,
                            tint = sem.accentBlue
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isMe) {
                                Text(
                                    text = "Klepnutím odebereš svou reakci",
                                    fontSize = 10.5.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                        Text(emoji, fontSize = 18.sp)
                    }
                }
            }
        }
    }

    OverlayBottomSheet(
        show = riskyConfirmAttachment != null,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = { riskyConfirmAttachment = null }
    ) {
        val att = riskyConfirmAttachment ?: return@OverlayBottomSheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(22.dp)
                )
                Text("Spustitelný soubor", fontSize = 17.sp, fontWeight = FontWeight.Black)
            }
            Text(
                text = "Soubor „${att.fileName}“ (${QeroAttachmentCompressor.formatSize(att.sizeBytes)}) může obsahovat škodlivý kód. Stahuj a otevírej ho jen tehdy, když odesílateli důvěřuješ.",
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { riskyConfirmAttachment = null },
                    shape = RoundedCornerShape(12.dp),
                    color = MiuixTheme.colorScheme.surfaceContainerHigh
                ) {
                    Box(Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text("Zrušit", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val target = att
                            riskyConfirmAttachment = null
                            manager.downloadAndOpenAttachment(context, target)
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF59E0B)
                ) {
                    Box(Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text("Stáhnout", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
                    }
                }
            }
        }
    }

    QeroConfirmSheet(
        state = pendingConfirm,
        onDismiss = { pendingConfirm = null }
    )

    OverlayBottomSheet(
        show = showReaddFriendSheet && contact != null,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = { showReaddFriendSheet = false }
    ) {
        val targetName = contact?.name.orEmpty()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Znovu přidat: $targetName",
                fontSize = 17.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Pro odeslání nové žádosti o přátelství zadej kód přítele z Qero účtu uživatele (server neumožňuje poslat žádost bez kódu).",
                fontSize = 12.5.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            QeroInput(readdFriendCode, { readdFriendCode = it }, "Kód přítele (např. AB12-CD34)")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showReaddFriendSheet = false },
                    shape = RoundedCornerShape(12.dp),
                    color = MiuixTheme.colorScheme.surfaceContainerHigh
                ) {
                    Box(Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text("Zrušit", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = readdFriendCode.isNotBlank()) {
                            val code = readdFriendCode.trim()
                            manager.sendFriendRequest(code) { ok ->
                                if (ok) {
                                    readdFriendCode = ""
                                    showReaddFriendSheet = false
                                }
                            }
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = if (readdFriendCode.isNotBlank()) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHighest
                ) {
                    Box(Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Odeslat žádost",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (readdFriendCode.isNotBlank()) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QeroContactProfileSheet(
    contact: QeroContact?,
    qero: QeroUiState,
    manager: QeroManager,
    onPreviewImage: (String, String) -> Unit,
    onOpenChat: (String) -> Unit,
    onCreateChannel: () -> Unit = {},
    onEditChannel: (QeroChat) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    var pendingConfirm by remember(contact?.id) { mutableStateOf<QeroConfirmState?>(null) }

    OverlayBottomSheet(
        show = contact != null,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = onDismiss
    ) {
        val c = contact ?: return@OverlayBottomSheet
        val chats = qero.chats.filter { it.contactId == c.id }
            .sortedWith(compareByDescending<QeroChat> { it.global }.thenBy { it.name.lowercase() })
        val cardBorder = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
        val memberSinceLabel = if (c.memberSince.isNotBlank()) formatQeroDate(c.memberSince) else ""
        val hasStatusText = !c.isDisabled && !c.statusText.isNullOrBlank()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState(), overscrollEffect = null)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Banner + overlapping avatar + close button
            Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(94.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF8B5CF6))))
                        .clickable(enabled = !c.deleted && !c.bannerUrl.isNullOrBlank()) {
                            c.bannerUrl?.let { onPreviewImage(it, c.name) }
                        }
                ) {
                    RemoteImage(url = if (c.deleted) null else c.bannerUrl, contentDescription = "Banner", modifier = Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Zavřít", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp)
                ) {
                    QeroAvatar(
                        name = c.name,
                        avatarUrl = if (c.deleted) null else c.avatarUrl,
                        size = 64.dp,
                        status = if (c.isDisabled) null else c.status,
                        tint = Color(0xFF8B5CF6),
                        cornerRadius = 15.dp,
                        ringColor = sem.sheetBackground,
                        outerBorderWidth = 3.5.dp,
                        outerBorderColor = sem.sheetBackground,
                        onClick = { if (!c.deleted) c.avatarUrl?.let { onPreviewImage(it, c.name) } }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(if (c.deleted) "Smazaný uživatel" else c.name, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!c.isDisabled) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(statusColor(c.status), CircleShape)
                        )
                    }
                    Text(
                        text = if (c.isDisabled) c.lockReason else c.status.label,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
                if (hasStatusText) {
                    Text(
                        text = c.statusText.orEmpty(),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                            .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
                if (!c.deleted) {
                    val isMutedContact = c.id in qero.mutedContactIds
                    Row(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (isMutedContact) MiuixTheme.colorScheme.surfaceContainerHigh
                                else MiuixTheme.colorScheme.surfaceContainer
                            )
                            .border(
                                1.dp,
                                if (isMutedContact) MiuixTheme.colorScheme.onSurface.copy(alpha = 0.28f) else cardBorder,
                                RoundedCornerShape(999.dp)
                            )
                            .clickable { manager.toggleMuteContact(c.id) }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isMutedContact) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = if (isMutedContact) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isMutedContact) "Ztlumeno" else "Ztlumit notifikace",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            if (!c.deleted && c.badges.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    c.badges.forEach { badge ->
                        QeroBadgeChip(badge = badge, cardBorder = cardBorder)
                    }
                }
            }

            // Member-since metadata card
            if (memberSinceLabel.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "NA QERO OD",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.72f)
                    )
                    Text(
                        text = memberSinceLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                }
            }

            // User channels with icons, unread counts, and + Channel / edit actions
            if (chats.isNotEmpty() || !c.isDisabled) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "KANÁLY S UŽIVATELEM (${chats.size})",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    if (!c.isDisabled) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(sem.accentBlue.copy(alpha = 0.14f))
                                .clickable {
                                    onDismiss()
                                    onCreateChannel()
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text("+ Kanál", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = sem.accentBlue)
                        }
                    }
                }
                chats.forEach { ch ->
                    val ico = ch.icon?.trim().orEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                .clickable { onOpenChat(ch.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        ico.startsWith("http://") || ico.startsWith("https://") -> RemoteImage(
                                            url = ico,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp))
                                        )
                                        ico.isNotEmpty() -> Text(ico.take(2), fontSize = 13.sp)
                                        else -> Icon(
                                            imageVector = Icons.Rounded.Tag,
                                            contentDescription = null,
                                            tint = sem.accentBlue,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = ch.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (ch.unread > 0) {
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFEF4444), RoundedCornerShape(999.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (ch.unread > 99) "99+" else ch.unread.toString(),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                }
                            } else {
                                Text(
                                    text = if (ch.global) "Hlavní" else "Otevřít",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                        if (!ch.global && !c.isDisabled) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MiuixTheme.colorScheme.surfaceContainer)
                                    .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        onDismiss()
                                        onEditChannel(ch)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Upravit kanál",
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (!c.deleted) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!c.removed) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    pendingConfirm = QeroConfirmState(
                                        title = "Odebrat přítele?",
                                        message = "Opravdu chceš odebrat uživatele ${c.name} z přátel? Zprávy v historii zůstanou, ale nepůjde psát nové.",
                                        confirmLabel = "Odebrat",
                                        destructive = false,
                                        onConfirm = {
                                            manager.removeFriend(c.id)
                                            onDismiss()
                                        }
                                    )
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Odebrat přítele",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (c.blocked) Color(0xFFF59E0B) else sem.danger.copy(alpha = 0.14f))
                            .border(1.dp, if (c.blocked) Color.Transparent else sem.danger.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .clickable {
                                if (c.blocked) {
                                    manager.setContactBlocked(c.id, false)
                                } else {
                                    pendingConfirm = QeroConfirmState(
                                        title = "Zablokovat uživatele?",
                                        message = "${c.name} ti nebude moci posílat zprávy ani žádosti o přátelství.",
                                        confirmLabel = "Zablokovat",
                                        onConfirm = { manager.setContactBlocked(c.id, true) }
                                    )
                                }
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (c.blocked) "Odblokovat" else "Zablokovat",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (c.blocked) Color(0xFF09090B) else sem.danger
                        )
                    }
                }
            }
        }
    }

    QeroConfirmSheet(
        state = pendingConfirm,
        onDismiss = { pendingConfirm = null }
    )
}

@Composable
private fun QeroFriendsSheet(
    show: Boolean,
    qero: QeroUiState,
    manager: QeroManager,
    onNotify: (String, Boolean) -> Unit,
    onOpenContact: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    val clipboard = LocalClipboardManager.current
    var friendCodeInput by remember { mutableStateOf("") }
    var pendingConfirm by remember(show) { mutableStateOf<QeroConfirmState?>(null) }

    OverlayBottomSheet(show = show, backgroundColor = sem.sheetBackground, onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Přátelé", fontSize = 18.sp, fontWeight = FontWeight.Black)

            val myCode = qero.user?.friendCode.orEmpty()
            if (myCode.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Tvůj kód přítele", fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        Text(myCode, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier.size(34.dp).background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                .clickable { clipboard.setText(AnnotatedString(myCode)); onNotify("Kód zkopírován", false) },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Kopírovat", modifier = Modifier.size(16.dp)) }
                        Box(
                            modifier = Modifier.size(34.dp).background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                .clickable { manager.regenerateFriendCode() },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.Refresh, contentDescription = "Nový kód", modifier = Modifier.size(16.dp)) }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { QeroInput(friendCodeInput, { friendCodeInput = it }, "Kód přítele") }
                Button(
                    onClick = { manager.sendFriendRequest(friendCodeInput) { ok -> if (ok) friendCodeInput = "" } },
                    enabled = friendCodeInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColorsPrimary()
                ) { Text("Přidat", color = Color.White, fontWeight = FontWeight.Bold) }
            }

            if (qero.incomingRequests.isNotEmpty()) {
                Text("Příchozí žádosti", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                qero.incomingRequests.forEach { req ->
                    Row(
                        modifier = Modifier.fillMaxWidth().background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(10.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        QeroAvatar(req.name, req.avatar, size = 34.dp, tint = Color(0xFF3B82F6))
                        Text(req.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Box(Modifier.size(30.dp).background(sem.positive.copy(alpha = 0.2f), RoundedCornerShape(8.dp)).clickable { manager.respondFriendRequest(req.id, true) }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Check, contentDescription = "Přijmout", tint = sem.positive, modifier = Modifier.size(16.dp))
                        }
                        Box(Modifier.size(30.dp).background(sem.danger.copy(alpha = 0.2f), RoundedCornerShape(8.dp)).clickable { manager.respondFriendRequest(req.id, false) }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Odmítnout", tint = sem.danger, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (qero.outgoingRequests.isNotEmpty()) {
                Text("Odeslané žádosti", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                qero.outgoingRequests.forEach { req ->
                    Row(
                        modifier = Modifier.fillMaxWidth().background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(10.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        QeroAvatar(req.name, req.avatar, size = 32.dp, tint = Color(0xFF64748B))
                        Text(req.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("Zrušit", fontSize = 12.sp, color = sem.danger, modifier = Modifier.clickable { manager.cancelFriendRequest(req.id) })
                    }
                }
            }

            if (qero.contacts.isNotEmpty()) {
                Text("Seznam přátel", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                val sortedFriends = remember(qero.contacts, qero.chats, qero.lastMessageTsByChat) { qero.sortedContacts }
                sortedFriends.forEach { c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(10.dp))
                            .clickable { onOpenContact(c.id) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        QeroAvatar(c.name, if (c.deleted) null else c.avatarUrl, size = 36.dp, status = if (c.isDisabled) null else c.status, tint = Color(0xFF8B5CF6))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text(if (c.blocked) "Blokován" else c.status.label, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        }
                        Box(
                            Modifier.size(30.dp).clickable {
                                if (c.blocked) {
                                    manager.setContactBlocked(c.id, false)
                                } else {
                                    pendingConfirm = QeroConfirmState(
                                        title = "Zablokovat uživatele?",
                                        message = "${c.name} ti nebude moci posílat zprávy ani žádosti o přátelství.",
                                        confirmLabel = "Zablokovat",
                                        onConfirm = { manager.setContactBlocked(c.id, true) }
                                    )
                                }
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = "Blokovat", tint = if (c.blocked) sem.warning else MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.size(16.dp))
                        }
                        Box(
                            Modifier.size(30.dp).clickable {
                                pendingConfirm = QeroConfirmState(
                                    title = "Odebrat přítele?",
                                    message = "Opravdu chceš odebrat uživatele ${c.name} z přátel?",
                                    confirmLabel = "Odebrat",
                                    onConfirm = { manager.removeFriend(c.id) }
                                )
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Odebrat", tint = sem.danger, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    QeroConfirmSheet(
        state = pendingConfirm,
        onDismiss = { pendingConfirm = null }
    )
}

@Composable
private fun QeroChannelSheet(
    show: Boolean,
    qero: QeroUiState,
    editing: QeroChat?,
    manager: QeroManager,
    onNotify: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    var name by remember(editing, show) { mutableStateOf(editing?.name.orEmpty()) }
    var icon by remember(editing, show) { mutableStateOf(editing?.icon.orEmpty()) }
    var uploadingIcon by remember(editing, show) { mutableStateOf(false) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var pendingConfirm by remember(editing, show) { mutableStateOf<QeroConfirmState?>(null) }
    val targetContactId = editing?.contactId ?: qero.selectedContactId ?: qero.contacts.firstOrNull()?.id.orEmpty()

    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pendingCropUri = uri
    }

    pendingCropUri?.let { cropUri ->
        ImageCropDialog(
            uri = cropUri,
            preset = CropPreset.CHAT_ICON,
            onDismiss = { pendingCropUri = null },
            onError = { msg -> onNotify(msg, true) },
            onCropped = { croppedBytes ->
                pendingCropUri = null
                val prevIcon = icon.trim().takeIf { it.startsWith("http://") || it.startsWith("https://") }
                uploadingIcon = true
                manager.uploadImage(
                    bytes = croppedBytes,
                    fileName = "channel-icon.jpg",
                    mimeType = "image/jpeg",
                    fileType = "CHAT_ICON",
                    silentToast = true
                ) { url ->
                    uploadingIcon = false
                    if (url != null) {
                        prevIcon?.let { RemoteImageCache.evict(it) }
                        icon = url
                        onNotify("Ikona kanálu nahrána.", false)
                    }
                }
            }
        )
    }

    val isImageUrl = icon.trim().let { it.startsWith("http://") || it.startsWith("https://") }

    OverlayBottomSheet(show = show, backgroundColor = sem.sheetBackground, onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (editing != null) "Upravit kanál" else "Nový kanál", fontSize = 18.sp, fontWeight = FontWeight.Black)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, if (sem.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                        .clickable(enabled = !uploadingIcon) { iconPicker.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        uploadingIcon -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = sem.accentBlue)
                        isImageUrl -> RemoteImage(
                            url = icon.trim(),
                            contentDescription = "Ikona kanálu",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        icon.trim().isNotEmpty() -> Text(icon.trim().take(2), fontSize = 24.sp)
                        else -> Icon(
                            imageVector = Icons.Rounded.Tag,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                .clickable(enabled = !uploadingIcon) { iconPicker.launch("image/*") }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                                Text(
                                    text = if (uploadingIcon) "Nahrávám…" else "Nahrát obrázek",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (icon.trim().isNotEmpty() && !uploadingIcon) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(sem.danger.copy(alpha = 0.12f))
                                    .clickable { icon = "" }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text("Odebrat", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = sem.danger)
                            }
                        }
                    }
                    Text(
                        text = "Obrázek se ořízne na čtverec nebo zadej emoji níže.",
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            }

            QeroInput(name, { name = it }, "Název kanálu")
            if (!isImageUrl) {
                QeroInput(icon, { icon = it }, "Nebo emoji ikona (volitelné)")
            }
            Button(
                onClick = {
                    val cleanIcon = icon.trim().ifBlank { null }
                    if (editing != null) manager.updateChat(editing.id, name.trim(), cleanIcon) { ok -> if (ok) onDismiss() }
                    else if (targetContactId.isNotBlank()) manager.createChat(targetContactId, name.trim(), cleanIcon) { ok -> if (ok) onDismiss() }
                },
                enabled = name.isNotBlank() && !uploadingIcon,
                colors = ButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (editing != null) "Uložit" else "Vytvořit", color = Color.White, fontWeight = FontWeight.Bold) }
            if (editing != null) {
                Box(
                    modifier = Modifier.fillMaxWidth().background(sem.danger.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .clickable {
                            pendingConfirm = QeroConfirmState(
                                title = "Smazat kanál #${editing.name}?",
                                message = "Všechny zprávy v tomto kanálu budou trvale smazány.",
                                confirmLabel = "Smazat kanál",
                                onConfirm = { manager.deleteChat(editing.id) { onDismiss() } }
                            )
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Smazat kanál", color = sem.danger, fontWeight = FontWeight.Bold) }
            }
        }
    }

    QeroConfirmSheet(
        state = pendingConfirm,
        onDismiss = { pendingConfirm = null }
    )
}

@Composable
private fun QeroBadgeChip(
    badge: cz.jonas.bakaplus.data.qero.QeroBadge,
    cardBorder: Color
) {
    val iconRaw = badge.icon.trim()
    val isUrlIcon = iconRaw.startsWith("http://", ignoreCase = true) ||
        iconRaw.startsWith("https://", ignoreCase = true)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(10.dp))
            .border(1.dp, cardBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isUrlIcon) {
            RemoteImage(
                url = iconRaw,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(16.dp)
            )
        } else if (iconRaw.isNotEmpty()) {
            Text(
                text = iconRaw,
                fontSize = 14.sp,
                lineHeight = 16.sp
            )
        }
        Text(
            text = badge.title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QeroProfileSheet(
    show: Boolean,
    qero: QeroUiState,
    manager: QeroManager,
    onPreviewImage: (String, String) -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    val ownClipboard = LocalClipboardManager.current
    val haptic = LocalHaptic.current
    val me = qero.user ?: return
    // 0 = Overview (mirrors QeroContactProfileSheet), 1 = Edit profile, 2 = Qero settings
    var page by remember(show) { mutableIntStateOf(0) }
    var displayName by remember(me.name, show) { mutableStateOf(me.name) }
    var status by remember(me.status, show) { mutableStateOf(me.status) }
    var statusText by remember(me.statusText, show) { mutableStateOf(me.statusText.orEmpty()) }
    var avatarUrl by remember(me.avatarUrl, show) { mutableStateOf(me.avatarUrl) }
    var bannerUrl by remember(me.bannerUrl, show) { mutableStateOf(me.bannerUrl) }
    var uploadingAvatar by remember { mutableStateOf(false) }
    var uploadingBanner by remember { mutableStateOf(false) }
    var showPw by remember(show) { mutableStateOf(false) }
    var showNotifs by remember(show) { mutableStateOf(false) }
    var showSessions by remember(show) { mutableStateOf(false) }
    var pendingConfirm by remember(show) { mutableStateOf<QeroConfirmState?>(null) }
    var oldPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var pendingCrop by remember { mutableStateOf<Pair<Uri, CropPreset>?>(null) }

    val cardBorder = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pendingCrop = uri to CropPreset.AVATAR
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pendingCrop = uri to CropPreset.BANNER
    }

    pendingCrop?.let { (cropUri, cropPreset) ->
        ImageCropDialog(
            uri = cropUri,
            preset = cropPreset,
            onDismiss = { pendingCrop = null },
            onError = { msg -> onNotify(msg, true) },
            onCropped = { croppedBytes ->
                pendingCrop = null
                val safeName = displayName.trim().takeIf { it.length in 3..20 } ?: me.name
                val safeStatusText = statusText.trim().ifBlank { null }
                if (cropPreset == CropPreset.AVATAR) {
                    val prevAvatar = avatarUrl
                    uploadingAvatar = true
                    manager.uploadImage(
                        bytes = croppedBytes,
                        fileName = "avatar.jpg",
                        mimeType = "image/jpeg",
                        fileType = "PROFILE_PICTURE",
                        silentToast = true
                    ) { url ->
                        if (url != null) {
                            prevAvatar?.let { RemoteImageCache.evict(it) }
                            avatarUrl = url
                            manager.updateProfile(safeName, status, safeStatusText, url, bannerUrl) {
                                uploadingAvatar = false
                            }
                        } else {
                            uploadingAvatar = false
                        }
                    }
                } else {
                    val prevBanner = bannerUrl
                    uploadingBanner = true
                    manager.uploadImage(
                        bytes = croppedBytes,
                        fileName = "banner.jpg",
                        mimeType = "image/jpeg",
                        fileType = "BANNER",
                        silentToast = true
                    ) { url ->
                        if (url != null) {
                            prevBanner?.let { RemoteImageCache.evict(it) }
                            bannerUrl = url
                            manager.updateProfile(safeName, status, safeStatusText, avatarUrl, url) {
                                uploadingBanner = false
                            }
                        } else {
                            uploadingBanner = false
                        }
                    }
                }
            }
        )
    }

    OverlayBottomSheet(show = show, backgroundColor = sem.sheetBackground, onDismissRequest = onDismiss) {
        AnimatedContent(
            targetState = if (page == 1) 1 else 0,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(190))) togetherWith
                        (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 4 } + fadeOut(tween(150)))
                } else {
                    (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(190))) togetherWith
                        (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(150)))
                }
            },
            label = "qero_profile_page_anim"
        ) { activePage ->
            if (activePage == 0) {
                val memberSinceLabel = if (me.memberSince.isNotBlank()) formatQeroDate(me.memberSince) else ""
                val hasStatusText = !me.statusText.isNullOrBlank()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .heightIn(max = 640.dp)
                        .verticalScroll(rememberScrollState(), overscrollEffect = null)
                        .padding(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    // Banner + overlapping avatar (mirrors QeroContactProfileSheet)
                    Box(modifier = Modifier.fillMaxWidth().height(136.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF8B5CF6))))
                                .clickable(enabled = !bannerUrl.isNullOrBlank()) {
                                    bannerUrl?.let { onPreviewImage(it, "Banner") }
                                }
                        ) {
                            RemoteImage(url = bannerUrl, contentDescription = "Banner", modifier = Modifier.fillMaxSize())
                            Row(
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .clickable {
                                            haptic("tick")
                                            manager.loadSessions()
                                            manager.loadNotificationSettings()
                                            page = 2
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = "Qero nastavení", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .clickable(onClick = onDismiss),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Zavřít", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 10.dp)
                        ) {
                            QeroAvatar(
                                name = me.name,
                                avatarUrl = avatarUrl,
                                size = 68.dp,
                                status = me.status,
                                tint = sem.accentBlue,
                                cornerRadius = 16.dp,
                                ringColor = sem.sheetBackground,
                                outerBorderWidth = 3.5.dp,
                                outerBorderColor = sem.sheetBackground,
                                onClick = { avatarUrl?.let { onPreviewImage(it, me.name) } }
                            )
                        }
                    }

                    // Name + online status + live current status bubble at the top
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(me.name.ifBlank { "Qero" }, fontSize = 21.sp, fontWeight = FontWeight.Black)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(statusColor(me.status), CircleShape)
                            )
                            Text(
                                text = me.status.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                        if (hasStatusText) {
                            Text(
                                text = me.statusText.orEmpty(),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                                    .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // Badges (clean standalone row just like other users' profiles)
                    if (me.badges.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            me.badges.forEach { badge ->
                                QeroBadgeChip(badge = badge, cardBorder = cardBorder)
                            }
                        }
                    }

                    // Structured account metadata card
                    if (memberSinceLabel.isNotBlank() || !me.friendCode.isNullOrBlank() || qero.accountLinked) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
                                .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!me.friendCode.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            haptic("tick")
                                            ownClipboard.setText(AnnotatedString(me.friendCode))
                                            onNotify("Friend kód ${me.friendCode} zkopírován.", false)
                                        }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "KÓD PŘÍTELE",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.6.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.72f)
                                        )
                                        Text(
                                            text = me.friendCode,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = FontFamily.Monospace,
                                            color = MiuixTheme.colorScheme.onSurface
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "Kopírovat kód",
                                            modifier = Modifier.size(16.dp),
                                            tint = MiuixTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            if (memberSinceLabel.isNotBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "NA QERO OD",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.6.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.72f)
                                    )
                                    Text(
                                        text = memberSinceLabel,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MiuixTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (qero.accountLinked) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "PROPOJENÍ",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.6.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.72f)
                                    )
                                    Text(
                                        text = "Synchronizováno se Student+",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF34D399)
                                    )
                                }
                            }
                        }
                    }

                    // Big primary actions
                    Button(
                        onClick = {
                            haptic("tick")
                            page = 1
                        },
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Upravit profil", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                haptic("tick")
                                manager.loadSessions()
                                manager.loadNotificationSettings()
                                page = 2
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Qero nastavení", fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Heslo, notifikace, relace a odhlášení",
                                fontSize = 11.5.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.6f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            } else {
                // Dedicated Edit Profile view with comfortable large buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .navigationBarsPadding()
                        .heightIn(max = 640.dp)
                        .verticalScroll(rememberScrollState(), overscrollEffect = null)
                        .padding(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .clickable { page = 0 },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zpět", modifier = Modifier.size(19.dp))
                        }
                        Text("Upravit profil", fontSize = 19.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                    }

                    // Preview banner + avatar
                    Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(98.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF8B5CF6))))
                                .clickable(enabled = !uploadingBanner) { bannerPicker.launch("image/*") }
                        ) {
                            RemoteImage(url = bannerUrl, contentDescription = "Banner", modifier = Modifier.fillMaxSize())
                            if (uploadingBanner) {
                                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = Color.White)
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            QeroAvatar(
                                name = displayName,
                                avatarUrl = avatarUrl,
                                size = 66.dp,
                                status = status,
                                tint = sem.accentBlue,
                                cornerRadius = 16.dp,
                                ringColor = sem.sheetBackground,
                                outerBorderWidth = 3.5.dp,
                                outerBorderColor = sem.sheetBackground,
                                onClick = { if (!uploadingAvatar) avatarPicker.launch("image/*") }
                            )
                            if (uploadingAvatar) {
                                Box(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = Color.White)
                                }
                            }
                        }
                    }

                    // Large comfortable media action buttons
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !uploadingAvatar) { avatarPicker.launch("image/*") },
                            shape = RoundedCornerShape(12.dp),
                            color = MiuixTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (uploadingAvatar) "Nahrávám…" else "Změnit fotku", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !uploadingBanner) { bannerPicker.launch("image/*") },
                            shape = RoundedCornerShape(12.dp),
                            color = MiuixTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (uploadingBanner) "Nahrávám…" else "Změnit banner", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (!avatarUrl.isNullOrBlank() || !bannerUrl.isNullOrBlank()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!avatarUrl.isNullOrBlank()) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !uploadingAvatar) {
                                            pendingConfirm = QeroConfirmState(
                                                title = "Smazat profilovku?",
                                                message = "Vrátí se zpět výchozí avatar s iniciály.",
                                                confirmLabel = "Smazat",
                                                onConfirm = {
                                                    avatarUrl?.let { RemoteImageCache.evict(it) }
                                                    avatarUrl = null
                                                    manager.deleteAvatar()
                                                }
                                            )
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = sem.danger.copy(alpha = 0.14f)
                                ) {
                                    Box(Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                                        Text("Odebrat fotku", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = sem.danger)
                                    }
                                }
                            }
                            if (!bannerUrl.isNullOrBlank()) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !uploadingBanner) {
                                            pendingConfirm = QeroConfirmState(
                                                title = "Smazat banner?",
                                                message = "Vrátí se výchozí barevný přechod.",
                                                confirmLabel = "Smazat",
                                                onConfirm = {
                                                    bannerUrl?.let { RemoteImageCache.evict(it) }
                                                    bannerUrl = null
                                                    manager.deleteBanner()
                                                }
                                            )
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = sem.danger.copy(alpha = 0.14f)
                                ) {
                                    Box(Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                                        Text("Odebrat banner", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = sem.danger)
                                    }
                                }
                            }
                        }
                    }

                    QeroInput(displayName, { displayName = it }, "Zobrazované jméno (3–20 znaků)")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QeroStatus.entries.forEach { st ->
                            val sel = status == st
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (sel) statusColor(st).copy(alpha = 0.25f) else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(11.dp))
                                    .border(1.dp, if (sel) statusColor(st) else Color.Transparent, RoundedCornerShape(11.dp))
                                    .clickable { status = st }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(st.shortLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                    QeroInput(statusText, { statusText = it }, "Vlastní status (volitelné)")

                    Button(
                        onClick = {
                            manager.updateProfile(displayName.trim(), status, statusText.trim().ifBlank { null }, avatarUrl, bannerUrl) { ok ->
                                if (ok) page = 0
                            }
                        },
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Uložit změny", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (page == 2 && show) {
        val visibleState = remember { androidx.compose.animation.core.MutableTransitionState(false) }.apply {
            targetState = true
        }
        val settingsScope = rememberCoroutineScope()
        val dismissSettings: () -> Unit = {
            settingsScope.launch {
                visibleState.targetState = false
                delay(180L)
                page = 0
            }
        }
        Dialog(
            onDismissRequest = dismissSettings,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visibleState = visibleState,
                enter = slideInHorizontally(tween(230, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(190)),
                exit = slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(150))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MiuixTheme.colorScheme.surface)
                        .imePadding()
                ) {
                    // Fullscreen top bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MiuixTheme.colorScheme.surface)
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    haptic("tick")
                                    dismissSettings()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Zpět",
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Qero nastavení",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(cardBorder)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState(), overscrollEffect = null)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SheetActionRow(Icons.Rounded.Lock, if (showPw) "Skrýt změnu hesla" else "Změna hesla") { showPw = !showPw }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showPw,
                            enter = androidx.compose.animation.expandVertically(tween(200)) + fadeIn(tween(180)),
                            exit = androidx.compose.animation.shrinkVertically(tween(170)) + fadeOut(tween(130))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
                                    .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QeroInput(oldPw, { oldPw = it }, "Aktuální heslo", isPassword = true)
                                QeroInput(newPw, { newPw = it }, "Nové heslo (min. 6 znaků)", isPassword = true)
                                Button(
                                    onClick = {
                                        manager.changePassword(oldPw, newPw) { ok, msg ->
                                            if (ok) { oldPw = ""; newPw = ""; showPw = false }
                                            onNotify(msg ?: if (ok) "Heslo změněno" else "Změna hesla selhala", !ok)
                                        }
                                    },
                                    enabled = oldPw.isNotBlank() && newPw.length >= 6,
                                    colors = ButtonDefaults.buttonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                                ) {
                                    Text("Změnit heslo", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                                }
                            }
                        }

                        if (qero.notificationsSupported) {
                            SheetActionRow(Icons.Rounded.Notifications, "Notifikace a zařízení") {
                                showNotifs = !showNotifs
                                if (showNotifs) manager.loadNotificationSettings()
                            }
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showNotifs,
                                enter = androidx.compose.animation.expandVertically(tween(200)) + fadeIn(tween(180)),
                                exit = androidx.compose.animation.shrinkVertically(tween(170)) + fadeOut(tween(130))
                            ) {
                                val np = qero.notificationPreferences
                                val isMuted = !np.mutedUntil.isNullOrBlank()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
                                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QeroToggleRow("Zprávy", np.messagesEnabled) {
                                        manager.updateNotificationPreferences(np.copy(messagesEnabled = it))
                                    }
                                    QeroToggleRow("Reakce", np.reactionsEnabled) {
                                        manager.updateNotificationPreferences(np.copy(reactionsEnabled = it))
                                    }
                                    QeroToggleRow("Žádosti o přátelství", np.friendRequestsEnabled) {
                                        manager.updateNotificationPreferences(np.copy(friendRequestsEnabled = it))
                                    }
                                    QeroToggleRow("Náhled textu v notifikaci", np.includePreview) {
                                        manager.updateNotificationPreferences(np.copy(includePreview = it))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .clickable {
                                                    if (isMuted) {
                                                        manager.updateNotificationPreferences(np.copy(mutedUntil = null), clearMute = true)
                                                    } else {
                                                        val until = java.time.LocalDateTime.now().plusHours(1).toString().substringBefore('.')
                                                        manager.updateNotificationPreferences(np.copy(mutedUntil = until))
                                                    }
                                                },
                                            shape = RoundedCornerShape(11.dp),
                                            color = if (isMuted) Color(0xFFF59E0B).copy(alpha = 0.22f) else MiuixTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 10.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (isMuted) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                                                    contentDescription = null,
                                                    tint = if (isMuted) Color(0xFFF59E0B) else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = if (isMuted) "Zrušit ztišení" else "Ztišit na 1 h",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .clickable { manager.registerCurrentPushDevice() },
                                            shape = RoundedCornerShape(11.dp),
                                            color = sem.accentBlue.copy(alpha = 0.18f)
                                        ) {
                                            Box(Modifier.padding(vertical = 9.dp, horizontal = 8.dp), contentAlignment = Alignment.Center) {
                                                Text("Registrovat mobil", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = sem.accentBlue)
                                            }
                                        }
                                    }
                                    if (qero.notificationDevices.isNotEmpty()) {
                                        qero.notificationDevices.forEach { d ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        text = d.deviceName?.ifBlank { d.platform } ?: d.platform,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(d.platform, fontSize = 10.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                                }
                                                Text(
                                                    text = "Odebrat",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = sem.danger,
                                                    modifier = Modifier.clickable { manager.unregisterNotificationDevice(d.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SheetActionRow(Icons.Rounded.Settings, "Aktivní relace (${qero.sessions.size})") {
                            showSessions = !showSessions
                            if (showSessions) manager.loadSessions()
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showSessions,
                            enter = androidx.compose.animation.expandVertically(tween(200)) + fadeIn(tween(180)),
                            exit = androidx.compose.animation.shrinkVertically(tween(170)) + fadeOut(tween(130))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
                                    .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                qero.sessions.forEach { s ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                                            .padding(11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = if (s.current) "Toto zařízení" else s.userAgent?.take(36).orEmpty().ifBlank { "Relace" },
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = formatQeroDate(s.lastUsedAt.ifBlank { s.createdAt }),
                                                fontSize = 11.sp,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                        }
                                        if (!s.current) {
                                            Text(
                                                text = "Odhlásit",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = sem.danger,
                                                modifier = Modifier.clickable {
                                                    pendingConfirm = QeroConfirmState(
                                                        title = "Odhlásit zařízení?",
                                                        message = "Relace bude okamžitě ukončena.",
                                                        confirmLabel = "Odhlásit",
                                                        onConfirm = { manager.revokeSession(s.id) }
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                                if (qero.sessions.any { !it.current }) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                pendingConfirm = QeroConfirmState(
                                                    title = "Odhlásit ostatní zařízení?",
                                                    message = "Všechny aktivní relace kromě tohoto zařízení budou ukončeny.",
                                                    confirmLabel = "Odhlásit vše",
                                                    onConfirm = { manager.revokeOtherSessions() }
                                                )
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = sem.danger.copy(alpha = 0.14f)
                                    ) {
                                        Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "Odhlásit všechna ostatní zařízení",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = sem.danger
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(sem.danger.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                .border(1.dp, sem.danger.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                .clickable {
                                    pendingConfirm = QeroConfirmState(
                                        title = "Odhlásit z Qero?",
                                        message = "Budeš odhlášen(a) ze svého Qero účtu v této aplikaci.",
                                        confirmLabel = "Odhlásit",
                                        onConfirm = {
                                            onDismiss()
                                            manager.logout()
                                        }
                                    )
                                }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = sem.danger, modifier = Modifier.size(18.dp))
                                Text("Odhlásit z Qero", color = sem.danger, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            // Render confirm sheet inside the Dialog window so it always appears above fullscreen settings
            QeroConfirmSheet(
                state = pendingConfirm,
                onDismiss = { pendingConfirm = null }
            )
        }
    } else {
        QeroConfirmSheet(
            state = pendingConfirm,
            onDismiss = { pendingConfirm = null }
        )
    }
}

private fun computeMediaCardSizeDp(
    width: Int?,
    height: Int?,
    defaultRatio: Float
): Pair<Dp, Dp> {
    val maxW = 248f
    val maxH = 290f
    val rawRatio = if (width != null && height != null && width > 0 && height > 0) {
        width.toFloat() / height.toFloat()
    } else {
        defaultRatio
    }
    val safeRatio = rawRatio.coerceIn(0.60f, 1.85f)
    var w = maxW
    var h = w / safeRatio
    if (h > maxH) {
        h = maxH
        w = h * safeRatio
    }
    if (h < 118f) h = 118f
    return w.dp to h.dp
}

private object QeroVideoThumbnailCache {
    private val memory = LruCache<String, Bitmap>(32)
    private val fetchSemaphore = Semaphore(2)

    private fun keyFor(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }

    suspend fun load(context: android.content.Context, videoUrl: String, authToken: String?): Bitmap? {
        val key = keyFor(videoUrl)
        memory.get(key)?.let { return it }
        return fetchSemaphore.withPermit {
            memory.get(key)?.let { return@withPermit it }
            val dir = File(context.cacheDir, "qero_video_thumbs").apply { mkdirs() }
            val file = File(dir, "$key.jpg")
            if (file.exists() && file.length() > 0L) {
                val cached = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
                if (cached != null) {
                    memory.put(key, cached)
                    return@withPermit cached
                }
            }
            val retriever = MediaMetadataRetriever()
            try {
                val headers = if (!authToken.isNullOrBlank()) mapOf("Authorization" to "Bearer $authToken") else emptyMap()
                retriever.setDataSource(videoUrl, headers)
                val raw = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: return@withPermit null
                val scaled = scaleDown(raw, 640)
                if (scaled !== raw) raw.recycle()
                runCatching {
                    FileOutputStream(file).use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    }
                }
                memory.put(key, scaled)
                scaled
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }
    }

    private fun scaleDown(bmp: Bitmap, maxDim: Int): Bitmap {
        val longest = maxOf(bmp.width, bmp.height)
        if (longest <= maxDim || bmp.width <= 0 || bmp.height <= 0) return bmp
        val scale = maxDim.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            bmp,
            (bmp.width * scale).toInt().coerceAtLeast(1),
            (bmp.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }
}

@Composable
private fun QeroVideoPreview(
    videoUrl: String,
    thumbnailUrl: String?,
    authToken: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    if (!thumbnailUrl.isNullOrBlank()) {
        RemoteImage(
            url = thumbnailUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            maxDimPx = 640,
            authToken = authToken,
            modifier = modifier,
            fallback = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
                        )
                )
            }
        )
        return
    }

    val context = LocalContext.current
    var frame by remember(videoUrl) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(videoUrl, authToken) {
        val loaded = withContext(Dispatchers.IO) {
            QeroVideoThumbnailCache.load(context, videoUrl, authToken)
        }
        frame = loaded
    }
    val bmp = frame
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
            )
        )
    }
}

@Composable
private fun QeroToggleRow(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val sem = LocalStudentColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onToggle(!checked) }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(22.dp)
                .clip(CircleShape)
                .background(if (checked) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHighest)
                .padding(2.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun LocalUriImage(
    uriString: String,
    contentDescription: String?,
    maxDimPx: Int,
    contentScale: ContentScale,
    modifier: Modifier = Modifier,
    isVideo: Boolean = false
) {
    val context = LocalContext.current
    var bitmap by remember(uriString, maxDimPx, isVideo) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uriString, maxDimPx, isVideo) {
        val loaded = withContext(Dispatchers.IO) {
            val parsed = Uri.parse(uriString)
            if (isVideo) {
                QeroAttachmentCompressor.decodeLocalVideoPreview(context, parsed, maxDimPx)
            } else {
                QeroAttachmentCompressor.decodeLocalPreview(context, parsed, maxDimPx)
            }
        }
        bitmap = loaded
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(
                if (isVideo) Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
                else SolidColor(Color.Transparent)
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isVideo) Icons.Rounded.PlayArrow else Icons.Rounded.Image,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun QeroPendingImagePreviewDialog(
    attachment: QeroPendingAttachment,
    onToggleOriginalQuality: (Boolean) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    val uriString = attachment.localUri ?: return
    val isVideo = QeroAttachmentCompressor.isVideoMime(attachment.contentType, attachment.fileName)
    val isCompressible = !isVideo && QeroAttachmentCompressor.isCompressibleImageMime(attachment.contentType)
    val origTooLarge = attachment.originalSizeBytes > QeroAttachmentCompressor.MAX_IMAGE_ORIGINAL_BYTES
    val sizeSummary = buildString {
        if (attachment.uploading) {
            append("Nahrávám…")
        } else {
            if (attachment.sizeBytes > 0L) append(QeroAttachmentCompressor.formatSize(attachment.sizeBytes))
            when {
                attachment.wasCompressed && attachment.originalSizeBytes > attachment.sizeBytes -> {
                    append(" · zmenšeno z ")
                    append(QeroAttachmentCompressor.formatSize(attachment.originalSizeBytes))
                }
                attachment.originalQuality && isCompressible -> {
                    append(" · HD")
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 72.dp, bottom = 148.dp, start = 12.dp, end = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                LocalUriImage(
                    uriString = uriString,
                    contentDescription = attachment.fileName,
                    maxDimPx = 1600,
                    contentScale = ContentScale.Fit,
                    isVideo = isVideo,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                )
                if (attachment.uploading) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Top bar
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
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
                    text = attachment.fileName,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444).copy(alpha = 0.24f))
                        .clickable(onClick = onRemove),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Odebrat", tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                }
            }

            // Bottom quality control card
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF17171C))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
                    .padding(14.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (sizeSummary.isNotBlank()) {
                    Text(
                        text = sizeSummary,
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (isCompressible) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val compressedSelected = !attachment.originalQuality
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (compressedSelected) sem.accentBlue else Color.Transparent)
                                .clickable(enabled = !attachment.uploading && !compressedSelected) {
                                    onToggleOriginalQuality(false)
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Zmenšený",
                                color = if (compressedSelected) Color.White else Color.White.copy(alpha = 0.72f),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val origSelected = attachment.originalQuality
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (origSelected) sem.accentBlue else Color.Transparent)
                                .clickable(enabled = !attachment.uploading && !origSelected && !origTooLarge) {
                                    onToggleOriginalQuality(true)
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "HD",
                                color = when {
                                    origSelected -> Color.White
                                    origTooLarge -> Color.White.copy(alpha = 0.32f)
                                    else -> Color.White.copy(alpha = 0.72f)
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = when {
                            origTooLarge -> "Originál má ${QeroAttachmentCompressor.formatSize(attachment.originalSizeBytes)} a přesahuje limit 15 MB."
                            attachment.originalQuality -> "Zachová původní rozlišení i metadata (včetně EXIF)."
                            else -> "Automaticky zmenší na max 1920 px a odstraní EXIF data."
                        },
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun QeroNotificationsSheet(
    show: Boolean,
    qero: QeroUiState,
    manager: QeroManager,
    onOpenChat: (String) -> Unit,
    onOpenFriends: () -> Unit,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    OverlayBottomSheet(show = show, backgroundColor = sem.sheetBackground, onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(max = 520.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifikace", fontSize = 18.sp, fontWeight = FontWeight.Black)
                if (qero.unreadNotificationsCount > 0) {
                    Text(
                        text = "Označit vše",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = sem.accentBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { manager.markAllNotificationsRead() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            when {
                !qero.notificationsSupported -> Text(
                    text = "Tento Qero server zatím nepodporuje seznam notifikací.",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
                qero.notificationsLoading && qero.notifications.isEmpty() -> Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = sem.accentBlue, modifier = Modifier.size(22.dp))
                }
                qero.notifications.isEmpty() -> Text(
                    text = "Zatím žádné notifikace.",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                else -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    qero.notifications.forEach { n ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (!n.read) sem.accentBlue.copy(alpha = 0.12f)
                                    else MiuixTheme.colorScheme.surfaceContainer
                                )
                                .border(
                                    1.dp,
                                    if (!n.read) sem.accentBlue.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.06f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    if (!n.read) manager.markNotificationRead(n.id)
                                    when {
                                        !n.chatId.isNullOrBlank() -> onOpenChat(n.chatId)
                                        n.type == "FRIEND_REQUEST" || n.type == "FRIEND_ACCEPTED" -> onOpenFriends()
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = n.title.ifBlank { "Notifikace" },
                                    fontSize = 13.sp,
                                    fontWeight = if (!n.read) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!n.body.isNullOrBlank()) {
                                    Text(
                                        text = n.body,
                                        fontSize = 12.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (!n.read) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(sem.accentBlue, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QeroInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false
) {
    val sem = LocalStudentColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color.White, RoundedCornerShape(10.dp))
            .border(1.dp, if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (value.isEmpty()) Text(placeholder, fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 13.sp),
            cursorBrush = SolidColor(sem.accentBlue),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MiuixTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tint)
    }
}

@Composable
private fun QeroConfirmSheet(
    state: QeroConfirmState?,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    OverlayBottomSheet(
        show = state != null,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = onDismiss
    ) {
        val cur = state ?: return@OverlayBottomSheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = cur.title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = if (cur.destructive) sem.danger else MiuixTheme.colorScheme.onSurface
            )
            Text(
                text = cur.message,
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss),
                    shape = RoundedCornerShape(12.dp),
                    color = MiuixTheme.colorScheme.surfaceContainerHigh
                ) {
                    Box(Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text("Zrušit", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val action = cur.onConfirm
                            onDismiss()
                            action()
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = if (cur.destructive) sem.danger else sem.accentBlue
                ) {
                    Box(Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text(cur.confirmLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                    }
                }
            }
        }
    }
}
