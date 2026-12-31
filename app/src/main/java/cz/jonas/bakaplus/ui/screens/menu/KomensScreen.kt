package cz.jonas.bakaplus.ui.screens.menu

import android.content.Intent
import android.graphics.Typeface
import android.text.style.StyleSpan
import android.text.style.URLSpan
import android.text.style.UnderlineSpan
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MoveToInbox
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Outbox
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.text.HtmlCompat
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.components.ContextMenuAction
import cz.jonas.bakaplus.ui.components.ContextMenuState
import cz.jonas.bakaplus.ui.components.FastCard
import cz.jonas.bakaplus.ui.components.KomensSkeleton
import cz.jonas.bakaplus.ui.components.LocalWindowLayout
import cz.jonas.bakaplus.ui.components.StudentContextMenuSheet
import cz.jonas.bakaplus.ui.components.StudentSearchBar
import cz.jonas.bakaplus.ui.components.SubNavItem
import cz.jonas.bakaplus.ui.components.SubNavPillBar
import cz.jonas.bakaplus.ui.components.matchesSearch
import cz.jonas.bakaplus.ui.navigation.SyncSubPagerDirectionalEntry
import cz.jonas.bakaplus.ui.navigation.enforceHorizontalSwipeAngle
import cz.jonas.bakaplus.ui.navigation.rememberDeliberatePagerViewConfig
import cz.jonas.bakaplus.ui.navigation.rememberSyncedPagerController
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
import cz.jonas.bakaplus.ui.viewmodel.UiKomensMessage
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private val komensAvatarColors = listOf(
    Color(0xFF3B82F6),
    Color(0xFF8B5CF6),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFEC4899),
    Color(0xFF06B6D4),
    Color(0xFF6366F1),
    Color(0xFF14B8A6)
)

private fun komensInitials(name: String): String {
    val clean = name.replace(Regex("(Mgr\\.|Ing\\.|RNDr\\.|PaedDr\\.|PhDr\\.|Bc\\.|Ph\\.D\\.)"), "").trim()
    val parts = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.isEmpty()) return "K"
    if (parts.size == 1) return parts[0].take(2).uppercase()
    return "${parts[0].first()}${parts.last().first()}".uppercase()
}

private fun komensAvatarTint(name: String): Color {
    val h = name.hashCode().let { if (it < 0) -it else it }
    return komensAvatarColors[h % komensAvatarColors.size]
}

private val komensAutoLinkRegex = Regex(
    """((?:https?://|www\.)[^\s<>"')\]}]+|[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,})""",
    RegexOption.IGNORE_CASE
)

private fun normalizeKomensUrl(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isBlank()) return null
    val lower = trimmed.lowercase()
    return when {
        lower.startsWith("https://") || lower.startsWith("http://") ||
            lower.startsWith("mailto:") || lower.startsWith("tel:") -> trimmed
        lower.startsWith("www.") -> "https://$trimmed"
        trimmed.contains("@") && !trimmed.contains("://") && !trimmed.contains(' ') -> "mailto:$trimmed"
        else -> null
    }
}

private fun trimUrlTrailingPunctuation(match: String): String {
    var end = match.length
    while (end > 0) {
        val ch = match[end - 1]
        if (ch == '.' || ch == ',' || ch == '!' || ch == '?' || ch == ';' || ch == ':' || ch == '…') {
            end--
        } else if (ch == ')') {
            val prefix = match.substring(0, end)
            if (prefix.count { it == ')' } > prefix.count { it == '(' }) end-- else break
        } else {
            break
        }
    }
    return match.substring(0, end)
}

private fun buildKomensAnnotatedText(
    rawHtml: String,
    fallbackPlain: String,
    linkColor: Color,
    onOpenLink: (String) -> Unit
): AnnotatedString {
    if (rawHtml.isBlank()) {
        if (fallbackPlain.isBlank()) return AnnotatedString("")
        return buildAnnotatedString {
            append(fallbackPlain)
            addAutoLinks(fallbackPlain, emptyList(), linkColor, onOpenLink)
        }
    }

    val spanned = HtmlCompat.fromHtml(rawHtml, HtmlCompat.FROM_HTML_MODE_COMPACT)
    val rawText = spanned.toString()
    val start = rawText.indexOfFirst { !it.isWhitespace() }
    if (start < 0) return AnnotatedString("")
    val end = rawText.indexOfLast { !it.isWhitespace() } + 1

    // Map original Spanned offsets onto the trimmed/collapsed text so URLSpan and style ranges stay accurate.
    val origToClean = IntArray(rawText.length + 1)
    val sb = StringBuilder(end - start)
    var newlineRun = 0
    for (i in rawText.indices) {
        origToClean[i] = sb.length
        if (i in start until end) {
            val ch = rawText[i]
            if (ch == '\n') {
                newlineRun++
                if (newlineRun <= 2) sb.append(ch)
            } else {
                newlineRun = 0
                sb.append(ch)
            }
        }
    }
    origToClean[rawText.length] = sb.length
    val cleanText = sb.toString()
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = linkColor,
            textDecoration = TextDecoration.Underline,
            fontWeight = FontWeight.Medium
        )
    )

    return buildAnnotatedString {
        append(cleanText)

        for (span in spanned.getSpans(0, spanned.length, StyleSpan::class.java)) {
            val s = origToClean[spanned.getSpanStart(span).coerceIn(0, rawText.length)]
            val e = origToClean[spanned.getSpanEnd(span).coerceIn(0, rawText.length)]
            if (s < e) {
                when (span.style) {
                    Typeface.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), s, e)
                    Typeface.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), s, e)
                    Typeface.BOLD_ITALIC -> addStyle(
                        SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic),
                        s,
                        e
                    )
                }
            }
        }

        for (span in spanned.getSpans(0, spanned.length, UnderlineSpan::class.java)) {
            val s = origToClean[spanned.getSpanStart(span).coerceIn(0, rawText.length)]
            val e = origToClean[spanned.getSpanEnd(span).coerceIn(0, rawText.length)]
            if (s < e) addStyle(SpanStyle(textDecoration = TextDecoration.Underline), s, e)
        }

        val existingLinkRanges = mutableListOf<IntRange>()
        for (span in spanned.getSpans(0, spanned.length, URLSpan::class.java)) {
            val safeUrl = normalizeKomensUrl(span.url) ?: continue
            val s = origToClean[spanned.getSpanStart(span).coerceIn(0, rawText.length)]
            val e = origToClean[spanned.getSpanEnd(span).coerceIn(0, rawText.length)]
            if (s < e) {
                existingLinkRanges.add(s until e)
                addLink(
                    url = LinkAnnotation.Url(
                        url = safeUrl,
                        styles = linkStyles,
                        linkInteractionListener = { onOpenLink(safeUrl) }
                    ),
                    start = s,
                    end = e
                )
            }
        }

        addAutoLinks(cleanText, existingLinkRanges, linkColor, onOpenLink)
    }
}

private fun AnnotatedString.Builder.addAutoLinks(
    text: String,
    existingRanges: List<IntRange>,
    linkColor: Color,
    onOpenLink: (String) -> Unit
) {
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = linkColor,
            textDecoration = TextDecoration.Underline,
            fontWeight = FontWeight.Medium
        )
    )
    for (match in komensAutoLinkRegex.findAll(text)) {
        val cleaned = trimUrlTrailingPunctuation(match.value)
        if (cleaned.isEmpty()) continue
        val s = match.range.first
        val e = s + cleaned.length
        if (existingRanges.any { s <= it.last && e > it.first }) continue
        val safeUrl = normalizeKomensUrl(cleaned) ?: continue
        addLink(
            url = LinkAnnotation.Url(
                url = safeUrl,
                styles = linkStyles,
                linkInteractionListener = { onOpenLink(safeUrl) }
            ),
            start = s,
            end = e
        )
    }
}

@Composable
fun KomensScreen(
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    mainPageIndex: Int = -1
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val windowLayout = LocalWindowLayout.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var contextMenuState by remember { mutableStateOf<ContextMenuState?>(null) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val subPagerCtrl = rememberSyncedPagerController(pagerState)
    var searchQuery by remember { mutableStateOf("") }
    var selectedMessage by remember { mutableStateOf<UiKomensMessage?>(null) }
    var showComposeSheet by remember { mutableStateOf(false) }

    val subItems = remember {
        listOf(
            SubNavItem("received", "Přijaté", Icons.Rounded.MoveToInbox),
            SubNavItem("sent", "Odeslané", Icons.AutoMirrored.Rounded.Send),
            SubNavItem("noticeboard", "Nástěnka", Icons.Rounded.Notifications)
        )
    }

    LaunchedEffect(Unit) {
        if (uiState.receivedMessages.isEmpty() && !uiState.isLoading && !uiState.isRefreshing) {
            viewModel.refreshAll(silent = true)
        }
        if (uiState.komensMessageTypes.isEmpty()) {
            viewModel.loadKomensMessageTypes()
        }
    }

    LaunchedEffect(subPagerCtrl.selectedPage) {
        if (subPagerCtrl.selectedPage == 2 && uiState.noticeboardMessages.isEmpty()) {
            viewModel.loadNoticeboard(force = true)
        }
    }

    LaunchedEffect(uiState.pendingDeepLink, uiState.receivedMessages, uiState.noticeboardMessages, uiState.sentMessages) {
        val link = uiState.pendingDeepLink ?: return@LaunchedEffect
        if (link.targetTab == "komens") {
            val msgId = link.messageId
            if (!msgId.isNullOrBlank()) {
                val foundReceived = uiState.receivedMessages.firstOrNull { it.raw.id == msgId }
                val foundNotice = uiState.noticeboardMessages.firstOrNull { it.raw.id == msgId }
                val foundSent = uiState.sentMessages.firstOrNull { it.raw.id == msgId }
                when {
                    foundReceived != null -> {
                        subPagerCtrl.animateToPage(0)
                        selectedMessage = foundReceived
                        viewModel.markMessageRead(foundReceived)
                        viewModel.consumeDeepLink()
                    }
                    foundNotice != null -> {
                        subPagerCtrl.animateToPage(2)
                        selectedMessage = foundNotice
                        viewModel.consumeDeepLink()
                    }
                    foundSent != null -> {
                        subPagerCtrl.animateToPage(1)
                        selectedMessage = foundSent
                        viewModel.consumeDeepLink()
                    }
                    else -> {
                        subPagerCtrl.animateToPage(0)
                    }
                }
            } else {
                subPagerCtrl.animateToPage(0)
                viewModel.consumeDeepLink()
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (windowLayout.isExpandedWidth) Alignment.TopCenter else Alignment.TopStart
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (windowLayout.isExpandedWidth) Modifier.widthIn(max = 760.dp) else Modifier)
        ) {
            val unreadCount = uiState.receivedMessages.count { it.raw.unread }
            val unconfirmedCount = uiState.receivedMessages.count { it.raw.canConfirm && !it.raw.confirmed }
            StudentSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Hledat ve zprávách…",
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
                trailingAction = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(sem.accentBlue, RoundedCornerShape(12.dp))
                                .clickable {
                                    if (uiState.komensMessageTypes.isEmpty()) viewModel.loadKomensMessageTypes()
                                    showComposeSheet = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "Nová zpráva",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                                .border(1.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                .clickable {
                                    haptic("tick")
                                    val actions = buildList {
                                        if (unreadCount > 0) {
                                            add(
                                                ContextMenuAction(
                                                    label = "Označit vše jako přečtené ($unreadCount)",
                                                    icon = Icons.Rounded.MarkEmailRead,
                                                    primary = true,
                                                    onSelect = {
                                                        haptic("confirm")
                                                        viewModel.markAllKomensRead()
                                                    }
                                                )
                                            )
                                        }
                                        if (unconfirmedCount > 0) {
                                            add(
                                                ContextMenuAction(
                                                    label = "Potvrdit všechny zprávy ($unconfirmedCount)",
                                                    icon = Icons.Rounded.DoneAll,
                                                    onSelect = {
                                                        haptic("confirm")
                                                        viewModel.confirmAllKomensMessages()
                                                    }
                                                )
                                            )
                                        }
                                        add(
                                            ContextMenuAction(
                                                label = "Obnovit zprávy",
                                                icon = Icons.Rounded.Refresh,
                                                onSelect = {
                                                    haptic("tick")
                                                    viewModel.refreshAll()
                                                }
                                            )
                                        )
                                    }
                                    contextMenuState = ContextMenuState(
                                        title = "Akce Komens",
                                        subtitle = "Přijaté zprávy",
                                        actions = actions
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Další akce",
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )

            val msgWord: (Int) -> String = { n ->
                when {
                    n == 1 -> "zpráva"
                    n in 2..4 -> "zprávy"
                    else -> "zpráv"
                }
            }
            val postWord: (Int) -> String = { n ->
                when {
                    n == 1 -> "příspěvek"
                    n in 2..4 -> "příspěvky"
                    else -> "příspěvků"
                }
            }
            val currentKomensPage = subPagerCtrl.selectedPage
            val komensSummaryText = when (currentKomensPage) {
                0 -> {
                    val total = uiState.receivedMessages.size
                    if (searchQuery.isNotBlank()) {
                        val shown = uiState.receivedMessages.count {
                            matchesSearch(searchQuery, it.raw.subject, it.raw.sender, it.raw.receiver, it.plainPreview)
                        }
                        "Nalezeno $shown ${msgWord(shown)}"
                    } else {
                        "Celkem $total ${msgWord(total)}"
                    }
                }
                1 -> {
                    val total = uiState.sentMessages.size
                    if (searchQuery.isNotBlank()) {
                        val shown = uiState.sentMessages.count {
                            matchesSearch(searchQuery, it.raw.subject, it.raw.sender, it.raw.receiver, it.plainPreview)
                        }
                        "Nalezeno $shown ${msgWord(shown)}"
                    } else {
                        "Odesláno $total ${msgWord(total)}"
                    }
                }
                else -> {
                    val total = uiState.noticeboardMessages.size
                    if (searchQuery.isNotBlank()) {
                        val shown = uiState.noticeboardMessages.count {
                            matchesSearch(searchQuery, it.raw.subject, it.raw.sender, it.raw.receiver, it.plainPreview)
                        }
                        "Nalezeno $shown ${postWord(shown)}"
                    } else {
                        "Na nástěnce $total ${postWord(total)}"
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = komensSummaryText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
                if (unreadCount > 0 && currentKomensPage == 0) {
                    val unreadLabel = when {
                        unreadCount == 1 -> "1 nepřečtená"
                        unreadCount in 2..4 -> "$unreadCount nepřečtené"
                        else -> "$unreadCount nepřečtených"
                    }
                    Text(
                        text = unreadLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = sem.accentBlue,
                        modifier = Modifier
                            .background(sem.accentBlue.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            if (mainPageIndex >= 0) {
                SyncSubPagerDirectionalEntry(mainPageIndex = mainPageIndex, subPagerState = pagerState)
            }
            val defaultViewConfig = LocalViewConfiguration.current
            val pagerViewConfig = rememberDeliberatePagerViewConfig(slopMultiplier = 1.25f)
            CompositionLocalProvider(LocalViewConfiguration provides pagerViewConfig) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = true,
                flingBehavior = PagerDefaults.flingBehavior(state = pagerState, snapPositionalThreshold = 0.30f),
                beyondViewportPageCount = 1,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { activeTab ->
                CompositionLocalProvider(LocalViewConfiguration provides defaultViewConfig) {
                Box(modifier = Modifier.fillMaxSize().enforceHorizontalSwipeAngle()) {
                val rawList = when (activeTab) {
                    0 -> uiState.receivedMessages
                    1 -> uiState.sentMessages
                    else -> uiState.noticeboardMessages
                }
                val list = remember(rawList, searchQuery) {
                    if (searchQuery.isBlank()) rawList
                    else rawList.filter {
                        matchesSearch(searchQuery, it.raw.subject, it.raw.sender, it.raw.receiver, it.plainPreview)
                    }
                }
                val isLoadingThisTab = (activeTab == 2 && uiState.isNoticeboardLoading) ||
                    (activeTab != 2 && (uiState.isLoading || (uiState.isRefreshing && list.isEmpty())))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .overScrollVertical(),
                    overscrollEffect = null,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 6.dp,
                        bottom = bottomPadding.calculateBottomPadding() + 86.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (list.isEmpty()) {
                        item(key = "komens_empty_$activeTab") {
                            when {
                                isLoadingThisTab -> {
                                    KomensSkeleton()
                                }
                                activeTab == 2 && !uiState.noticeboardError.isNullOrBlank() -> {
                                    FastCard(Modifier.fillMaxWidth()) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = sem.warning, modifier = Modifier.size(32.dp))
                                            Text(uiState.noticeboardError, fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                            Button(
                                                onClick = { viewModel.loadNoticeboard(force = true) },
                                                colors = ButtonDefaults.buttonColorsPrimary()
                                            ) {
                                                Text("Zkusit znovu", color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                else -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp, vertical = 48.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val emptyIcon = when (activeTab) {
                                            0 -> Icons.Rounded.MarkEmailRead
                                            1 -> Icons.Rounded.Outbox
                                            else -> Icons.Rounded.Campaign
                                        }
                                        Icon(
                                            imageVector = emptyIcon,
                                            contentDescription = null,
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.55f),
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = if (searchQuery.isNotBlank()) "Nic neodpovídá hledání" else when (activeTab) {
                                                0 -> "Žádné přijaté zprávy"
                                                1 -> "Žádné odeslané zprávy"
                                                else -> "Žádné příspěvky na nástěnce"
                                            },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(list, key = { "${activeTab}_${it.raw.id}_${it.raw.date}" }, contentType = { "komens_msg" }) { msg ->
                            val person = when (activeTab) {
                                1 -> msg.raw.receiver.ifBlank { msg.raw.sender }
                                else -> msg.raw.sender
                            }
                            KomensMessageCard(
                                msg = msg,
                                activeTab = activeTab,
                                onClick = {
                                    haptic("tick")
                                    selectedMessage = msg
                                    if (activeTab == 0) viewModel.markMessageRead(msg)
                                },
                                onLongClick = {
                                    haptic("medium")
                                    val actions = buildList {
                                        add(
                                            ContextMenuAction(
                                                label = "Otevřít zprávu",
                                                icon = Icons.Rounded.OpenInNew,
                                                primary = true,
                                                onSelect = {
                                                    selectedMessage = msg
                                                    if (activeTab == 0) viewModel.markMessageRead(msg)
                                                }
                                            )
                                        )
                                        add(
                                            ContextMenuAction(
                                                label = "Zkopírovat text zprávy",
                                                icon = Icons.Rounded.ContentCopy,
                                                onSelect = {
                                                    val body = msg.plainPreview
                                                    clipboard.setText(AnnotatedString("${msg.raw.subject}\n$body"))
                                                    viewModel.notifyToast("Text zprávy zkopírován")
                                                }
                                            )
                                        )
                                        if (person.isNotBlank()) {
                                            add(
                                                ContextMenuAction(
                                                    label = "Filtrovat podle osoby",
                                                    sublabel = person,
                                                    icon = Icons.Rounded.FilterList,
                                                    onSelect = { searchQuery = person }
                                                )
                                            )
                                        }
                                    }
                                    contextMenuState = ContextMenuState(
                                        title = msg.raw.subject.ifBlank { "Zpráva Komens" },
                                        subtitle = person,
                                        actions = actions
                                    )
                                }
                            )
                        }
                    }
                }
                }
                }
                }
            }
        }

        SubNavPillBar(
            items = subItems,
            selectedIndex = subPagerCtrl.selectedPage,
            onSelect = { target -> subPagerCtrl.animateToPage(target) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding.calculateBottomPadding() + 10.dp)
        )
    }

    // Fullscreen message detail — readable view with text selection and attachments
    val openMsg = selectedMessage
    if (openMsg != null) {
        val m = openMsg
        val cardBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFF4F6FA)
        val borderCol = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

        Dialog(
            onDismissRequest = { selectedMessage = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(sem.sheetBackground)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top bar with back and copy actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic("tick")
                                    selectedMessage = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Zpět",
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = "Zpráva",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic("tick")
                                val textToCopy = buildString {
                                    if (m.raw.subject.isNotBlank()) appendLine(m.raw.subject)
                                    val who = m.raw.sender.ifBlank { m.raw.receiver }
                                    if (who.isNotBlank()) appendLine("$who • ${m.formattedDate}")
                                    appendLine()
                                    append(m.plainFull)
                                }
                                clipboard.setText(AnnotatedString(textToCopy))
                                viewModel.notifyToast("Zpráva zkopírována")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Kopírovat",
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.6.dp)
                        .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                )

                // Scrollable content filling remaining height
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .overScrollVertical()
                        .verticalScroll(rememberScrollState(), overscrollEffect = null)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = m.raw.subject.ifBlank { "Zpráva" },
                            fontSize = 21.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Black,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                        val party = if (m.raw.sender.isNotBlank()) "Od: ${m.raw.sender}"
                        else if (m.raw.receiver.isNotBlank()) "Komu: ${m.raw.receiver}"
                        else "Komens"
                        Text(
                            text = if (m.formattedDate.isNotBlank()) "$party • ${m.formattedDate}" else party,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }

                    if (m.raw.canConfirm && !m.raw.confirmed) {
                        Button(
                            onClick = {
                                haptic("confirm")
                                viewModel.confirmMessage(m)
                                selectedMessage = null
                            },
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Potvrdit přečtení", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (m.raw.attachments.isNotEmpty()) {
                        val activeDownloadId = uiState.downloadingAttachmentId
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(m.raw.attachments, key = { it.id.ifBlank { it.name } }) { att ->
                                val isDownloading = activeDownloadId == att.id && att.id.isNotBlank()
                                val otherDownloading = activeDownloadId != null && !isDownloading
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cardBg)
                                        .border(
                                            1.dp,
                                            if (isDownloading) sem.accentBlue.copy(alpha = 0.55f) else borderCol,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable(enabled = !otherDownloading && !isDownloading) {
                                            haptic("tick")
                                            viewModel.downloadKomensAttachment(att) { uri, mime ->
                                                runCatching {
                                                    val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                                        setDataAndType(uri, mime)
                                                        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
                                                    }
                                                    context.startActivity(openIntent)
                                                }
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isDownloading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = sem.accentBlue
                                        )
                                    } else {
                                        Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = sem.accentBlue, modifier = Modifier.size(14.dp))
                                    }
                                    Text(
                                        text = att.name.ifBlank { "Příloha" },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (otherDownloading) MiuixTheme.colorScheme.onSurfaceVariantSummary else MiuixTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!isDownloading) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = "Stáhnout přílohu",
                                            tint = sem.accentBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val bodyAnnotated = remember(m.raw.text, m.plainFull, sem.accentBlue) {
                        buildKomensAnnotatedText(
                            rawHtml = m.raw.text,
                            fallbackPlain = m.plainFull,
                            linkColor = sem.accentBlue,
                            onOpenLink = { url ->
                                haptic("tick")
                                runCatching { uriHandler.openUri(url) }
                                    .onFailure { viewModel.notifyToast("Odkaz se nepodařilo otevřít", true) }
                            }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cardBg, RoundedCornerShape(14.dp))
                            .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        SelectionContainer {
                            Text(
                                text = if (bodyAnnotated.isNotEmpty()) bodyAnnotated else AnnotatedString("(Bez textu)"),
                                fontSize = 14.5.sp,
                                lineHeight = 22.sp,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    // New message sheet
    KomensComposeSheet(
        show = showComposeSheet,
        uiState = uiState,
        viewModel = viewModel,
        onDismiss = { showComposeSheet = false }
    )

    StudentContextMenuSheet(
        state = contextMenuState,
        onDismiss = { contextMenuState = null }
    )
}

@Composable
private fun KomensMessageCard(
    msg: UiKomensMessage,
    activeTab: Int,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val sem = LocalStudentColors.current
    val partyName = when (activeTab) {
        1 -> msg.raw.receiver.ifBlank { msg.raw.sender.ifBlank { "Odeslaná zpráva" } }
        2 -> msg.raw.sender.ifBlank { "Nástěnka" }
        else -> msg.raw.sender.ifBlank { "Komens" }
    }
    val avTint = if (activeTab == 2) Color(0xFFF59E0B) else komensAvatarTint(partyName)
    val needsConfirm = activeTab == 0 && msg.raw.canConfirm && !msg.raw.confirmed
    val isUnread = activeTab == 0 && msg.raw.unread

    FastCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        onLongClick = onLongClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Icon / avatar with corner status badge (matches MenuKomens.svelte)
            Box(modifier = Modifier.size(44.dp)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(avTint.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (activeTab == 2) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = avTint,
                            modifier = Modifier.size(21.dp)
                        )
                    } else {
                        Text(
                            text = komensInitials(partyName),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = avTint
                        )
                    }
                }

                // Corner status badge
                when {
                    needsConfirm -> {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(16.dp)
                                .background(Color(0xFFF59E0B), CircleShape)
                                .border(2.dp, MiuixTheme.colorScheme.surfaceContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PriorityHigh, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                        }
                    }
                    isUnread -> {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(12.dp)
                                .background(sem.accentBlue, CircleShape)
                                .border(2.dp, MiuixTheme.colorScheme.surfaceContainer, CircleShape)
                        )
                    }
                    activeTab == 1 -> {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(16.dp)
                                .background(sem.positive, CircleShape)
                                .border(2.dp, MiuixTheme.colorScheme.surfaceContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                        }
                    }
                    activeTab == 2 -> {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(15.dp)
                                .background(Color(0xFFF59E0B), CircleShape)
                                .border(2.dp, MiuixTheme.colorScheme.surfaceContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = Color.White, modifier = Modifier.size(9.dp))
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = partyName,
                        fontWeight = if (isUnread) FontWeight.ExtraBold else FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (isUnread) sem.accentBlue else MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    Text(
                        text = msg.formattedDate,
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }

                if (msg.raw.subject.isNotBlank()) {
                    Text(
                        text = msg.raw.subject,
                        fontSize = 13.sp,
                        fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = msg.plainPreview,
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (needsConfirm || msg.raw.attachments.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(top = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (needsConfirm) {
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFF59E0B).copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Vyžaduje potvrzení",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF59E0B)
                                )
                            }
                        }
                        if (msg.raw.attachments.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .background(
                                        if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AttachFile,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "${msg.raw.attachments.size}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KomensComposeSheet(
    show: Boolean,
    uiState: AppUiState,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    var selectedTypeIdx by remember { mutableIntStateOf(0) }
    var selectedRecipientIds by remember { mutableStateOf(setOf<String>()) }
    var recipientFilter by remember { mutableStateOf("") }
    var recipientsDropdownOpen by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    val types = uiState.komensMessageTypes
    val safeTypeIdx = selectedTypeIdx.coerceIn(0, (types.size - 1).coerceAtLeast(0))
    val activeType = types.getOrNull(safeTypeIdx)
    val allRecipientPairs = remember(activeType) { activeType?.allRecipients().orEmpty() }
    val filteredRecipientPairs = remember(allRecipientPairs, recipientFilter) {
        if (recipientFilter.isBlank()) allRecipientPairs
        else allRecipientPairs.filter { (_, rec) ->
            matchesSearch(recipientFilter, rec.displayName, rec.name, rec.abbrev)
        }
    }

    LaunchedEffect(show) {
        if (!show) {
            recipientsDropdownOpen = false
        } else if (types.isEmpty() || types.all { it.allRecipients().isEmpty() }) {
            viewModel.loadKomensMessageTypes()
        }
    }

    if (!show) return

    val screenBg = if (sem.isDark) Color.Black else Color.White
    val dividerCol = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val chipBg = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val borderCol = if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.09f)
    val canSend = !uiState.komensSending && selectedRecipientIds.isNotEmpty() && body.isNotBlank()

    val sendNow: () -> Unit = {
        if (canSend) {
            val mType = activeType?.effectiveCode().orEmpty().ifBlank { "OBECNA" }
            val resolvedRecType = allRecipientPairs
                .firstOrNull { (_, rec) -> rec.code.ifBlank { rec.id } in selectedRecipientIds }
                ?.first
                ?.ifBlank { "U" }
                ?: "U"
            viewModel.sendKomensMessage(
                messageType = mType,
                title = title,
                text = body,
                recipientType = resolvedRecType,
                recipients = selectedRecipientIds.toList()
            ) {
                title = ""
                body = ""
                recipientFilter = ""
                recipientsDropdownOpen = false
                selectedRecipientIds = emptySet()
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(screenBg)
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Minimalist Gmail-like top bar with back arrow and Send action on the right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Zpět",
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text(
                        text = "Nová zpráva",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    if (activeType != null) {
                        Text(
                            text = activeType.name.ifBlank { activeType.effectiveCode() },
                            fontSize = 11.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canSend, onClick = sendNow),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.komensSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Odeslat",
                            tint = if (canSend) sem.accentBlue else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            Box(Modifier.fillMaxWidth().height(0.6.dp).background(dividerCol))

            // Scrollable clean rows without gray cards (Gmail style)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState(), overscrollEffect = null)
            ) {
                if (types.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Typ",
                            fontSize = 13.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.width(52.dp)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(types.size) { idx ->
                                val t = types[idx]
                                val sel = idx == safeTypeIdx
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (sel) MiuixTheme.colorScheme.onSurface else chipBg)
                                        .clickable {
                                            selectedTypeIdx = idx
                                            selectedRecipientIds = emptySet()
                                            recipientFilter = ""
                                            recipientsDropdownOpen = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = t.name.ifBlank { t.effectiveCode().ifBlank { "Zpráva" } },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (sel) screenBg else MiuixTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(0.6.dp).background(dividerCol))
                }

                // "To" row with selected recipients as chips + dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = allRecipientPairs.isNotEmpty()) { recipientsDropdownOpen = true }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Komu",
                            fontSize = 13.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.width(52.dp).padding(top = 4.dp)
                        )
                        when {
                            uiState.komensMessageTypesLoading && allRecipientPairs.isEmpty() -> {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 2.dp,
                                        color = sem.accentBlue
                                    )
                                    Text(
                                        "Načítám příjemce…",
                                        fontSize = 13.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                            allRecipientPairs.isEmpty() -> {
                                Text(
                                    text = "Žádní dostupní příjemci",
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                            else -> {
                                val selectedPairs = remember(allRecipientPairs, selectedRecipientIds) {
                                    allRecipientPairs.filter { (_, rec) -> rec.code.ifBlank { rec.id } in selectedRecipientIds }
                                }
                                FlowRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    selectedPairs.forEach { (_, rec) ->
                                        val rid = rec.code.ifBlank { rec.id }
                                        val recName = rec.displayName.ifBlank { rec.name.ifBlank { rec.abbrev } }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(chipBg)
                                                .border(1.dp, borderCol, RoundedCornerShape(999.dp))
                                                .clickable { selectedRecipientIds = selectedRecipientIds - rid }
                                                .padding(start = 10.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = recName,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MiuixTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Odebrat",
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                    if (selectedPairs.isEmpty()) {
                                        Text(
                                            text = "Vyber příjemce…",
                                            fontSize = 14.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f),
                                            modifier = Modifier.padding(vertical = 3.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "+ Přidat",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (recipientsDropdownOpen) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Vybrat příjemce",
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(20.dp).padding(top = 2.dp)
                                )
                            }
                        }
                    }

                    if (allRecipientPairs.isNotEmpty()) {
                        DropdownMenu(
                            expanded = recipientsDropdownOpen,
                            onDismissRequest = { recipientsDropdownOpen = false },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color.White,
                            border = BorderStroke(1.dp, borderCol),
                            modifier = Modifier
                                .widthIn(min = 250.dp, max = 340.dp)
                                .heightIn(max = 340.dp)
                        ) {
                            if (allRecipientPairs.size > 5) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .background(chipBg, RoundedCornerShape(10.dp))
                                        .border(1.dp, borderCol, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    if (recipientFilter.isEmpty()) {
                                        Text(
                                            text = "Hledat příjemce…",
                                            fontSize = 12.5.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f)
                                        )
                                    }
                                    BasicTextField(
                                        value = recipientFilter,
                                        onValueChange = { recipientFilter = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 12.5.sp),
                                        cursorBrush = SolidColor(sem.accentBlue),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (filteredRecipientPairs.isEmpty()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Žádný příjemce neodpovídá hledání",
                                            fontSize = 12.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                    },
                                    onClick = {},
                                    enabled = false
                                )
                            } else {
                                filteredRecipientPairs.forEach { (_, rec) ->
                                    val rid = rec.code.ifBlank { rec.id }
                                    val sel = rid in selectedRecipientIds
                                    val displayName = rec.displayName.ifBlank { rec.name.ifBlank { rec.abbrev } }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = displayName,
                                                fontSize = 13.sp,
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (sel) sem.accentBlue else MiuixTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        trailingIcon = if (sel) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = sem.accentBlue,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            selectedRecipientIds = if (sel) selectedRecipientIds - rid else selectedRecipientIds + rid
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Box(Modifier.fillMaxWidth().height(0.6.dp).background(dividerCol))

                // Subject field directly on background without card chrome
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    if (title.isEmpty()) {
                        Text(
                            "Předmět",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.60f)
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MiuixTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(sem.accentBlue),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Box(Modifier.fillMaxWidth().height(0.6.dp).background(dividerCol))

                // Message body filling the remaining screen height
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 320.dp)
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    if (body.isEmpty()) {
                        Text(
                            "Napiš zprávu…",
                            fontSize = 15.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.55f)
                        )
                    }
                    BasicTextField(
                        value = body,
                        onValueChange = { body = it },
                        textStyle = TextStyle(
                            color = MiuixTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        ),
                        cursorBrush = SolidColor(sem.accentBlue),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 280.dp)
                    )
                }
            }

            // Subtle bottom bar with character count and discard draft action (shown only when text is entered)
            if (title.isNotEmpty() || body.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().height(0.6.dp).background(dividerCol))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vymazat koncept",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                title = ""
                                body = ""
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    Text(
                        text = "${body.length} znaků",
                        fontSize = 11.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.70f)
                    )
                }
            }
        }
    }
}
