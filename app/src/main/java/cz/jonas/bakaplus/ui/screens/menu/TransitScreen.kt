package cz.jonas.bakaplus.ui.screens.menu

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Tram
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.model.TransitConnection
import cz.jonas.bakaplus.data.model.TransitLeg
import cz.jonas.bakaplus.data.model.TransitRecentRoute
import cz.jonas.bakaplus.data.model.TransitStop
import cz.jonas.bakaplus.data.model.connectionKey
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.components.FastCard
import cz.jonas.bakaplus.ui.components.LocalWindowLayout
import cz.jonas.bakaplus.ui.components.StudentSearchBar
import cz.jonas.bakaplus.ui.components.SubNavItem
import cz.jonas.bakaplus.ui.components.SubNavPillBar
import cz.jonas.bakaplus.ui.components.TransitRouteDetails
import cz.jonas.bakaplus.ui.components.TransitSkeleton
import cz.jonas.bakaplus.ui.components.rememberCurrentMinute
import cz.jonas.bakaplus.ui.components.transitModeColor
import cz.jonas.bakaplus.ui.components.transitModeIcon
import cz.jonas.bakaplus.ui.components.transitModeLabel
import cz.jonas.bakaplus.ui.navigation.blockPagerHorizontalDrag
import cz.jonas.bakaplus.ui.navigation.rememberSyncedPagerController
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.theme.LocalTopBarInset
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private val timeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm").withZone(ZoneId.systemDefault())
private val czLocale: Locale = Locale.forLanguageTag("cs-CZ")
private val districtSuffixRegex = Regex(",\\s*(okr\\.|okres)\\s+.*$", RegexOption.IGNORE_CASE)
private val commaSpaceRegex = Regex("\\s*,\\s*")
private val badgeDashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
private val lineDashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)

private fun compactStopLabel(name: String): String {
    val clean = name.trim()
    if (clean.isEmpty()) return ""
    return clean
        .replace(districtSuffixRegex, "")
        .replace(commaSpaceRegex, ", ")
        .trim()
        .ifBlank { clean }
}

private fun formatTransitClock(iso: String): String = runCatching {
    timeFmt.format(Instant.parse(iso))
}.getOrDefault("--:--")

private fun transitLocalDate(iso: String): LocalDate? = runCatching {
    Instant.parse(iso).atZone(ZoneId.systemDefault()).toLocalDate()
}.getOrNull()

private fun formatTransitDayHeader(date: LocalDate): String {
    val today = LocalDate.now(ZoneId.systemDefault())
    val dayShort = date.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, czLocale)
        .replaceFirstChar { it.titlecase(czLocale) }
    val dateLabel = "${date.dayOfMonth}. ${date.monthValue}."
    return when (date) {
        today -> "Dnes · $dayShort $dateLabel"
        today.plusDays(1) -> "Zítra · $dayShort $dateLabel"
        today.minusDays(1) -> "Včera · $dayShort $dateLabel"
        else -> "$dayShort $dateLabel"
    }
}

private fun formatDateChipLabel(dateIso: String): String {
    val today = LocalDate.now(ZoneId.systemDefault())
    val date = dateIso.takeIf { it.isNotBlank() }?.let {
        runCatching { LocalDate.parse(it) }.getOrNull()
    } ?: today
    return when (date) {
        today -> "Dnes"
        today.plusDays(1) -> "Zítra"
        else -> "${date.dayOfMonth}. ${date.monthValue}."
    }
}

private fun countdownText(
    iso: String,
    nowMinute: Instant = Instant.now().truncatedTo(ChronoUnit.MINUTES)
): Pair<String, Boolean> = runCatching {
    val zone = ZoneId.systemDefault()
    val target = Instant.parse(iso)
    val today = nowMinute.atZone(zone).toLocalDate()
    val targetDate = target.atZone(zone).toLocalDate()
    val diff = ChronoUnit.MINUTES.between(nowMinute, target.truncatedTo(ChronoUnit.MINUTES))
    when {
        targetDate.isAfter(today.plusDays(1)) -> "${targetDate.dayOfMonth}. ${targetDate.monthValue}." to false
        targetDate == today.plusDays(1) && diff >= 180 -> "zítra" to false
        diff < 0 -> (if (diff > -60) "odjel před ${-diff} min" else if (targetDate == today) "odjel" else "${targetDate.dayOfMonth}. ${targetDate.monthValue}.") to true
        diff == 0L -> "nyní" to false
        diff < 60 -> "za $diff min" to false
        else -> {
            val h = diff / 60
            val m = diff % 60
            (if (m > 0) "za ${h}h ${m}m" else "za ${h}h") to false
        }
    }
}.getOrDefault("" to false)

private fun legMinutes(leg: TransitLeg): Int = runCatching {
    val s = Instant.parse(leg.startTime)
    val e = Instant.parse(leg.endTime)
    ChronoUnit.MINUTES.between(s, e).toInt().coerceAtLeast(1)
}.getOrDefault(1)

private fun minutesBetweenIso(startIso: String, endIso: String): Int? = runCatching {
    val s = Instant.parse(startIso)
    val e = Instant.parse(endIso)
    ChronoUnit.MINUTES.between(s, e).toInt()
}.getOrNull()

private fun formatDurationMin(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

class TransitTabState {
    var expandedKey by mutableStateOf<String?>(null)
}

@Composable
fun rememberTransitTabState(): TransitTabState = remember { TransitTabState() }

@Composable
fun TransitSubTabPage(
    activeTab: Int,
    state: TransitTabState,
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    onSelectSubTab: (Int) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (activeTab == 0) {
            TransitIdosPlannerTab(
                uiState = uiState,
                viewModel = viewModel,
                expandedKey = state.expandedKey,
                onToggleExpand = { key -> state.expandedKey = if (state.expandedKey == key) null else key },
                bottomPadding = bottomPadding
            )
        } else {
            TransitSettingsTab(
                uiState = uiState,
                viewModel = viewModel,
                bottomPadding = bottomPadding,
                onSaved = {
                    onSelectSubTab(0)
                    viewModel.loadTransitConnections()
                }
            )
        }
    }
}

@Composable
fun TransitTabChrome(
    activeSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    chromeModifier: Modifier = Modifier,
    isActiveSlot: Boolean = true
) {
    if (isActiveSlot) {
        LaunchedEffect(uiState.openTransitOnSettings) {
            if (uiState.openTransitOnSettings) {
                onSelectSubTab(1)
                viewModel.consumeTransitSettingsTab()
            }
        }
        LaunchedEffect(Unit) {
            viewModel.initTransitPlannerIfNeeded()
        }
    }
    val missingStops = uiState.transitConfig.fromStop == null || uiState.transitConfig.toStop == null
    val subItems = remember(missingStops) {
        listOf(
            SubNavItem("search", "Hledat", Icons.Rounded.Search),
            SubNavItem("settings", "Widget", Icons.Rounded.Settings, showBadge = missingStops)
        )
    }

    Box(modifier = chromeModifier.fillMaxSize()) {
        SubNavPillBar(
            items = subItems,
            selectedIndex = activeSubTab.coerceIn(0, subItems.lastIndex),
            onSelect = onSelectSubTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding.calculateBottomPadding() + 10.dp)
        )
    }
}

@Composable
fun TransitScreen(
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    mainPageIndex: Int = -1
) {
    val state = rememberTransitTabState()
    val pagerState = rememberPagerState(initialPage = if (uiState.openTransitOnSettings) 1 else 0, pageCount = { 2 })
    val subPagerCtrl = rememberSyncedPagerController(pagerState)

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = true,
            flingBehavior = PagerDefaults.flingBehavior(state = pagerState, snapPositionalThreshold = 0.30f),
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { activeTab ->
            TransitSubTabPage(
                activeTab = activeTab,
                state = state,
                uiState = uiState,
                viewModel = viewModel,
                bottomPadding = bottomPadding,
                onSelectSubTab = { target -> subPagerCtrl.animateToPage(target) }
            )
        }
        TransitTabChrome(
            activeSubTab = subPagerCtrl.selectedPage,
            onSelectSubTab = { target -> subPagerCtrl.animateToPage(target) },
            uiState = uiState,
            viewModel = viewModel,
            bottomPadding = bottomPadding
        )
    }
}

private sealed class TransitResultRow {
    data class DayHeader(val date: LocalDate, val key: String) : TransitResultRow()
    data class Connection(val conn: TransitConnection, val key: String) : TransitResultRow()
}

@Composable
private fun TransitIdosPlannerTab(
    uiState: AppUiState,
    viewModel: AppViewModel,
    expandedKey: String?,
    onToggleExpand: (String) -> Unit,
    bottomPadding: PaddingValues
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val windowLayout = LocalWindowLayout.current
    val scope = rememberCoroutineScope()

    val search = uiState.transitSearch
    val cfg = uiState.transitConfig
    val widgetConfigured = cfg.fromStop != null && cfg.toStop != null
    val nowMinute = rememberCurrentMinute()
    val activePinned = remember(uiState.pinnedTransit, nowMinute) {
        uiState.pinnedTransit?.takeIf { viewModel.isPinnedTransitValid(it) }
    }
    val today = remember(nowMinute) { nowMinute.atZone(ZoneId.systemDefault()).toLocalDate() }

    var fromQuery by remember { mutableStateOf(search.fromStop?.name.orEmpty()) }
    var toQuery by remember { mutableStateOf(search.toStop?.name.orEmpty()) }
    var fromResults by remember { mutableStateOf<List<TransitStop>>(emptyList()) }
    var toResults by remember { mutableStateOf<List<TransitStop>>(emptyList()) }
    var searchingFrom by remember { mutableStateOf(false) }
    var searchingTo by remember { mutableStateOf(false) }
    var showAdvancedTimes by remember { mutableStateOf(false) }
    var editingFrom by remember { mutableStateOf(false) }
    var editingTo by remember { mutableStateOf(false) }
    var fromFocused by remember { mutableStateOf(false) }
    var toFocused by remember { mutableStateOf(false) }
    var savedFromQuery by remember { mutableStateOf("") }
    var savedFromStop by remember { mutableStateOf<TransitStop?>(null) }
    var savedToQuery by remember { mutableStateOf("") }
    var savedToStop by remember { mutableStateOf<TransitStop?>(null) }
    var resolvingStops by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var searchCollapsed by remember { mutableStateOf(false) }
    val latestSearch by rememberUpdatedState(search)

    // Keep text fields synchronized when stops change externally (presets, recent routes, swap, initial prefill)
    LaunchedEffect(search.fromStop?.id, search.fromStop?.name) {
        val stopName = search.fromStop?.name
        if (stopName != null && fromQuery != stopName) {
            fromQuery = stopName
            fromResults = emptyList()
            editingFrom = false
        }
    }
    LaunchedEffect(search.toStop?.id, search.toStop?.name) {
        val stopName = search.toStop?.name
        if (stopName != null && toQuery != stopName) {
            toQuery = stopName
            toResults = emptyList()
            editingTo = false
        }
    }

    LaunchedEffect(fromQuery, editingFrom) {
        if (!editingFrom || fromQuery.trim().length < 2 || fromQuery == search.fromStop?.name) {
            fromResults = emptyList()
            searchingFrom = false
            return@LaunchedEffect
        }
        delay(300)
        searchingFrom = true
        fromResults = viewModel.searchTransitStops(fromQuery)
        searchingFrom = false
    }

    LaunchedEffect(toQuery, editingTo) {
        if (!editingTo || toQuery.trim().length < 2 || toQuery == search.toStop?.name) {
            toResults = emptyList()
            searchingTo = false
            return@LaunchedEffect
        }
        delay(300)
        searchingTo = true
        toResults = viewModel.searchTransitStops(toQuery)
        searchingTo = false
    }

    fun triggerSearch() {
        focusManager.clearFocus()
        editingFrom = false
        editingTo = false
        fromResults = emptyList()
        toResults = emptyList()
        val hasFrom = search.fromStop != null
        val hasTo = search.toStop != null
        if (hasFrom && hasTo) {
            viewModel.searchCustomTransit()
            return
        }
        val fq = fromQuery.trim()
        val tq = toQuery.trim()
        if (fq.length < 2 || tq.length < 2) {
            viewModel.notifyToast("Zadej počáteční i cílovou zastávku", true)
            return
        }
        scope.launch {
            resolvingStops = true
            val resolvedFrom = search.fromStop ?: viewModel.searchTransitStops(fq).firstOrNull()
            val resolvedTo = search.toStop ?: viewModel.searchTransitStops(tq).firstOrNull()
            resolvingStops = false
            if (resolvedFrom == null) {
                viewModel.notifyToast("Zastávka „$fq“ nebyla nalezena", true)
                return@launch
            }
            if (resolvedTo == null) {
                viewModel.notifyToast("Zastávka „$tq“ nebyla nalezena", true)
                return@launch
            }
            fromQuery = resolvedFrom.name
            toQuery = resolvedTo.name
            viewModel.searchCustomTransit(fromOverride = resolvedFrom, toOverride = resolvedTo)
        }
    }

    // Build flattened rows with day headers whenever the date changes
    val resultRows = remember(search.connections, today) {
        val out = ArrayList<TransitResultRow>(search.connections.size + 2)
        var lastDate: LocalDate? = null
        search.connections.forEachIndexed { idx, conn ->
            val d = transitLocalDate(conn.firstBoardTime.ifBlank { conn.startTime })
            if (d != null && (d != lastDate && (idx > 0 || d != today))) {
                out.add(TransitResultRow.DayHeader(d, "day_${d}"))
                lastDate = d
            } else if (d != null) {
                lastDate = d
            }
            out.add(TransitResultRow.Connection(conn, "conn_${conn.connectionKey()}"))
        }
        out
    }

    // Compute exact LazyColumn index of each row key for jump-free bidirectional infinite scroll
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val topTriggerPx = remember(density) { with(density) { 12.dp.toPx() } }
    var topPullAccumPx by remember { mutableFloatStateOf(0f) }
    var hasEverPrepended by remember(search.queryNonce) { mutableStateOf(false) }

    val firstConnKey = search.connections.firstOrNull()?.connectionKey()
    var prevFirstConnKey by remember(search.queryNonce) { mutableStateOf<String?>(null) }
    var prevConnCount by remember(search.queryNonce) { mutableIntStateOf(0) }

    // Always reset scroll position to top when a new search or refresh starts
    LaunchedEffect(search.queryNonce) {
        prevConnCount = 0
        prevFirstConnKey = null
        topPullAccumPx = 0f
        hasEverPrepended = false
        listState.scrollToItem(0)
    }

    // Header item count inside bottom LazyColumn before resultRows (floating top loader never shifts indices)
    val headerItemsCount = if (activePinned != null) 1 else 0

    // Jump-free scroll anchoring when earlier connections are prepended (never hijack an active finger drag)
    LaunchedEffect(search.connections.size, firstConnKey) {
        val curSize = search.connections.size
        if (curSize > prevConnCount && prevConnCount > 0 && firstConnKey != prevFirstConnKey && prevFirstConnKey != null) {
            hasEverPrepended = true
            val anchorKey = "conn_$prevFirstConnKey"
            val anchorRowIdx = resultRows.indexOfFirst { it is TransitResultRow.Connection && it.key == anchorKey }
            if (anchorRowIdx >= 0) {
                val targetIndex = (headerItemsCount + anchorRowIdx).coerceAtLeast(0)
                val wasAtVeryTop = listState.firstVisibleItemIndex <= headerItemsCount && listState.firstVisibleItemScrollOffset == 0
                if (wasAtVeryTop && !listState.isScrollInProgress) {
                    listState.scrollToItem(targetIndex, 0)
                    if (targetIndex > headerItemsCount) {
                        listState.animateScrollToItem((targetIndex - 1).coerceAtLeast(0))
                    }
                } else {
                    val curOff = listState.firstVisibleItemScrollOffset
                    listState.scrollToItem(targetIndex, curOff)
                }
            }
        }
        prevConnCount = curSize
        prevFirstConnKey = firstConnKey
    }

    // Automatic infinite scroll DOWN (later connections)
    LaunchedEffect(listState, search.queryNonce) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            last to info.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (last, total) ->
                val s = latestSearch
                if (total > 0 &&
                    last >= total - 3 &&
                    (listState.firstVisibleItemIndex > 0 || listState.canScrollBackward || s.connections.size >= 4) &&
                    s.connections.isNotEmpty() &&
                    !s.loading &&
                    !s.loadingLater &&
                    s.canLoadLater
                ) {
                    viewModel.loadLaterSearchTransit()
                }
            }
    }

    // Automatic infinite scroll UP once earlier history has been entered
    LaunchedEffect(listState, hasEverPrepended, search.queryNonce) {
        if (!hasEverPrepended) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { firstIdx ->
                val s = latestSearch
                if (firstIdx <= headerItemsCount + 1 &&
                    s.connections.isNotEmpty() &&
                    !s.loading &&
                    !s.loadingEarlier &&
                    s.canLoadEarlier
                ) {
                    viewModel.loadEarlierSearchTransit()
                }
            }
    }

    // Seamless pull-up trigger when already at index 0 before earlier pages have loaded
    val infiniteScrollConnection = remember(topTriggerPx, listState) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val s = latestSearch
                val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                if (source == NestedScrollSource.UserInput &&
                    available.y > 0f &&
                    atTop &&
                    s.connections.isNotEmpty() &&
                    !s.loading &&
                    !s.loadingEarlier &&
                    s.canLoadEarlier
                ) {
                    topPullAccumPx += available.y
                    if (topPullAccumPx >= topTriggerPx) {
                        topPullAccumPx = 0f
                        viewModel.loadEarlierSearchTransit()
                    }
                } else if (available.y < 0f) {
                    topPullAccumPx = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                topPullAccumPx = 0f
                return Velocity.Zero
            }
        }
    }

    val activeFilterSummary = remember(search.transportModes, search.maxTransfers) {
        buildList {
            when (search.transportModes) {
                "bus" -> add("Bus")
                "train" -> add("Vlak")
                "local" -> add("MHD")
            }
            when (search.maxTransfers) {
                0 -> add("Přímý")
                1 -> add("Max 1 přest.")
                2 -> add("Max 2 přest.")
            }
        }.joinToString(" · ")
    }

    val dismissStopInputs: () -> Unit = {
        if (fromQuery.isBlank() && savedFromQuery.isNotEmpty()) {
            fromQuery = savedFromQuery
            val restored = savedFromStop
            if (restored != null) viewModel.updateTransitSearch { it.copy(fromStop = restored) }
        }
        if (toQuery.isBlank() && savedToQuery.isNotEmpty()) {
            toQuery = savedToQuery
            val restored = savedToStop
            if (restored != null) viewModel.updateTransitSearch { it.copy(toStop = restored) }
        }
        editingFrom = false
        editingTo = false
        fromResults = emptyList()
        toResults = emptyList()
        focusManager.clearFocus()
    }

    BackHandler(enabled = fromFocused || toFocused || editingFrom || editingTo) {
        dismissStopInputs()
    }

    // Wait until a scroll gesture finishes before collapsing suggestions so layout height never shifts mid-drag
    var scrolledWhileEditing by remember { mutableStateOf(false) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            if (fromFocused || toFocused || editingFrom || editingTo) {
                scrolledWhileEditing = true
            }
        } else if (scrolledWhileEditing) {
            scrolledWhileEditing = false
            dismissStopInputs()
        }
    }

    val topBarInset = LocalTopBarInset.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (windowLayout.isExpandedWidth) Alignment.TopCenter else Alignment.TopStart
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (windowLayout.isExpandedWidth) Modifier.widthIn(max = 760.dp) else Modifier)
                .padding(top = topBarInset)
        ) {
            // Fixed top IDOS search panel (tap empty panel area to dismiss keyboard/dropdown without wrapping connections list)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = dismissStopInputs
                    )
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp)
            ) {
                if (searchCollapsed && search.hasSearched && !editingFrom && !editingTo) {
                    FastCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { searchCollapsed = false }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = compactStopLabel(search.fromStop?.name ?: fromQuery).ifBlank { "Odkud" },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = Color(0xFF06B6D4), modifier = Modifier.size(14.dp))
                                    Text(
                                        text = compactStopLabel(search.toStop?.name ?: toQuery).ifBlank { "Kam" },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                val timeSummary = if (search.useNow) "Odjezd teď"
                                else "${if (search.arriveBy) "Příjezd" else "Odjezd"} · ${formatDateChipLabel(search.dateIso)} ${search.timeHm}"
                                val fullMeta = if (activeFilterSummary.isNotEmpty()) "$timeSummary · $activeFilterSummary" else timeSummary
                                Text(
                                    text = fullMeta,
                                    fontSize = 11.5.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                    .clickable(enabled = !search.loading) {
                                        haptic("tick")
                                        viewModel.searchCustomTransit(showFeedback = true)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Obnovit", modifier = Modifier.size(16.dp))
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(sem.accentBlue.copy(alpha = 0.14f))
                                    .clickable { searchCollapsed = false }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text("Upravit", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = sem.accentBlue)
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Rozbalit", tint = sem.accentBlue, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                } else {
                    FastCard(Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                        // Odkud / Kam inputs with vertical connector & swap button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.width(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(sem.accentBlue, CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(34.dp)
                                        .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.25f))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(0xFF06B6D4), CircleShape)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IdosStopInputBox(
                                    value = fromQuery,
                                    placeholder = "Odkud (zastávka, město)…",
                                    imeAction = ImeAction.Next,
                                    onImeAction = {},
                                    onFocusChanged = { focused ->
                                        if (focused && !fromFocused) {
                                            fromFocused = true
                                            if (fromQuery.isNotEmpty() && !editingFrom) {
                                                savedFromQuery = fromQuery
                                                savedFromStop = search.fromStop
                                                fromQuery = ""
                                                fromResults = emptyList()
                                                editingFrom = true
                                                editingTo = false
                                            }
                                        } else if (!focused && fromFocused) {
                                            fromFocused = false
                                            if (fromQuery.isBlank() && savedFromQuery.isNotEmpty()) {
                                                val restoredQ = savedFromQuery
                                                val restoredS = savedFromStop
                                                fromQuery = restoredQ
                                                editingFrom = false
                                                fromResults = emptyList()
                                                if (restoredS != null) {
                                                    viewModel.updateTransitSearch { it.copy(fromStop = restoredS) }
                                                }
                                            }
                                        }
                                    },
                                    onValueChange = { v ->
                                        fromQuery = v
                                        editingFrom = true
                                        if (v != search.fromStop?.name) {
                                            viewModel.updateTransitSearch { it.copy(fromStop = null) }
                                        }
                                    },
                                    onClear = {
                                        fromQuery = ""
                                        savedFromQuery = ""
                                        savedFromStop = null
                                        fromResults = emptyList()
                                        editingFrom = true
                                        viewModel.updateTransitSearch { it.copy(fromStop = null) }
                                    }
                                )
                                IdosStopInputBox(
                                    value = toQuery,
                                    placeholder = "Kam (zastávka, město)…",
                                    imeAction = ImeAction.Search,
                                    onImeAction = { triggerSearch() },
                                    onFocusChanged = { focused ->
                                        if (focused && !toFocused) {
                                            toFocused = true
                                            if (toQuery.isNotEmpty() && !editingTo) {
                                                savedToQuery = toQuery
                                                savedToStop = search.toStop
                                                toQuery = ""
                                                toResults = emptyList()
                                                editingTo = true
                                                editingFrom = false
                                            }
                                        } else if (!focused && toFocused) {
                                            toFocused = false
                                            if (toQuery.isBlank() && savedToQuery.isNotEmpty()) {
                                                val restoredQ = savedToQuery
                                                val restoredS = savedToStop
                                                toQuery = restoredQ
                                                editingTo = false
                                                toResults = emptyList()
                                                if (restoredS != null) {
                                                    viewModel.updateTransitSearch { it.copy(toStop = restoredS) }
                                                }
                                            }
                                        }
                                    },
                                    onValueChange = { v ->
                                        toQuery = v
                                        editingTo = true
                                        if (v != search.toStop?.name) {
                                            viewModel.updateTransitSearch { it.copy(toStop = null) }
                                        }
                                    },
                                    onClear = {
                                        toQuery = ""
                                        savedToQuery = ""
                                        savedToStop = null
                                        toResults = emptyList()
                                        editingTo = true
                                        viewModel.updateTransitSearch { it.copy(toStop = null) }
                                    }
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                    .clickable {
                                        haptic("tick")
                                        val prevFromQ = fromQuery
                                        fromQuery = toQuery
                                        toQuery = prevFromQ
                                        fromResults = emptyList()
                                        toResults = emptyList()
                                        editingFrom = false
                                        editingTo = false
                                        viewModel.swapTransitSearchStops()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "Prohodit zastávky",
                                    tint = sem.accentBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Inline autocomplete suggestions for Odkud (scrollable so it never traps scroll or overflows)
                        if (editingFrom && (searchingFrom || fromResults.isNotEmpty())) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = if (searchingFrom) "Hledám výchozí zastávku…" else "Vyber výchozí zastávku:",
                                    fontSize = 11.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                                fromResults.take(5).forEach { stop ->
                                    TransitStopResultRow(stop = stop) {
                                        haptic("tick")
                                        fromQuery = stop.name
                                        savedFromQuery = ""
                                        savedFromStop = null
                                        fromResults = emptyList()
                                        editingFrom = false
                                        viewModel.updateTransitSearch { it.copy(fromStop = stop) }
                                        focusManager.clearFocus()
                                    }
                                }
                            }
                        }

                        // Inline autocomplete suggestions for Kam (scrollable so it never traps scroll or overflows)
                        if (editingTo && (searchingTo || toResults.isNotEmpty())) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = if (searchingTo) "Hledám cílovou zastávku…" else "Vyber cílovou zastávku:",
                                    fontSize = 11.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                                toResults.take(5).forEach { stop ->
                                    TransitStopResultRow(stop = stop) {
                                        haptic("tick")
                                        toQuery = stop.name
                                        savedToQuery = ""
                                        savedToStop = null
                                        toResults = emptyList()
                                        editingTo = false
                                        viewModel.updateTransitSearch { it.copy(toStop = stop) }
                                        focusManager.clearFocus()
                                    }
                                }
                            }
                        }

                        // Quick presets & recent routes row
                        if (widgetConfigured || search.recentRoutes.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth().blockPagerHorizontalDrag()
                            ) {
                                if (widgetConfigured && cfg.morningEnabled) {
                                    item(key = "preset_morning") {
                                        IdosQuickChip(
                                            label = "Do školy",
                                            icon = Icons.Rounded.School,
                                            accent = true,
                                            onClick = {
                                                haptic("tick")
                                                editingFrom = false
                                                editingTo = false
                                                fromResults = emptyList()
                                                toResults = emptyList()
                                                viewModel.applyTransitSearchPreset("morning")
                                            }
                                        )
                                    }
                                }
                                if (widgetConfigured) {
                                    item(key = "preset_after") {
                                        IdosQuickChip(
                                            label = "Po škole",
                                            icon = Icons.Rounded.DirectionsBus,
                                            accent = true,
                                            onClick = {
                                                haptic("tick")
                                                editingFrom = false
                                                editingTo = false
                                                fromResults = emptyList()
                                                toResults = emptyList()
                                                viewModel.applyTransitSearchPreset("after_school")
                                            }
                                        )
                                    }
                                }
                                items(
                                    items = search.recentRoutes,
                                    key = { "recent_${it.from.id}_${it.to.id}" }
                                ) { route ->
                                    val lbl = "${compactStopLabel(route.from.name)} → ${compactStopLabel(route.to.name)}"
                                    IdosQuickChip(
                                        label = lbl,
                                        icon = Icons.Rounded.History,
                                        accent = false,
                                        onClick = {
                                            haptic("tick")
                                            editingFrom = false
                                            editingTo = false
                                            fromResults = emptyList()
                                            toResults = emptyList()
                                            viewModel.applyRecentTransitRoute(route)
                                        }
                                    )
                                }
                            }
                        }

                        // Departure/Arrival + Date + Time row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Segmented Departure / Arrival pill
                            Row(
                                modifier = Modifier
                                    .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                    .padding(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(false to "Odjezd", true to "Příjezd").forEach { (isArr, label) ->
                                    val sel = !search.useNow && search.arriveBy == isArr || (search.useNow && !isArr)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (sel) sem.accentBlue else Color.Transparent)
                                            .clickable {
                                                haptic("tick")
                                                viewModel.updateTransitSearch { cur ->
                                                    val now = LocalTime.now(ZoneId.systemDefault())
                                                    val hm = cur.timeHm.ifBlank {
                                                        "${now.hour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}"
                                                    }
                                                    cur.copy(
                                                        arriveBy = isArr,
                                                        useNow = if (isArr) false else cur.useNow,
                                                        dateIso = if (isArr) cur.dateIso.ifBlank { LocalDate.now().toString() } else cur.dateIso,
                                                        timeHm = if (isArr) hm else cur.timeHm
                                                    )
                                                }
                                            }
                                            .padding(horizontal = 9.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            // Date picker chip
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                    .clickable {
                                        val curDate = search.dateIso.takeIf { it.isNotBlank() }?.let {
                                            runCatching { LocalDate.parse(it) }.getOrNull()
                                        } ?: LocalDate.now(ZoneId.systemDefault())
                                        DatePickerDialog(
                                            context,
                                            { _, year, monthZero, day ->
                                                val picked = LocalDate.of(year, monthZero + 1, day)
                                                val nowTime = LocalTime.now(ZoneId.systemDefault())
                                                viewModel.updateTransitSearch { cur ->
                                                    cur.copy(
                                                        dateIso = picked.toString(),
                                                        timeHm = cur.timeHm.ifBlank {
                                                            "${nowTime.hour.toString().padStart(2, '0')}:${nowTime.minute.toString().padStart(2, '0')}"
                                                        },
                                                        useNow = false
                                                    )
                                                }
                                            },
                                            curDate.year,
                                            curDate.monthValue - 1,
                                            curDate.dayOfMonth
                                        ).show()
                                    }
                                    .padding(horizontal = 9.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = "Vybrat datum",
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (search.useNow) "Dnes" else formatDateChipLabel(search.dateIso),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            // Time picker chip
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                    .clickable {
                                        val nowTime = LocalTime.now(ZoneId.systemDefault())
                                        val parts = search.timeHm.split(":")
                                        val h = if (search.useNow) nowTime.hour else (parts.getOrNull(0)?.toIntOrNull() ?: nowTime.hour).coerceIn(0, 23)
                                        val m = if (search.useNow) nowTime.minute else (parts.getOrNull(1)?.toIntOrNull() ?: nowTime.minute).coerceIn(0, 59)
                                        TimePickerDialog(
                                            context,
                                            { _, pickedH, pickedM ->
                                                val hm = "${pickedH.toString().padStart(2, '0')}:${pickedM.toString().padStart(2, '0')}"
                                                viewModel.updateTransitSearch { cur ->
                                                    cur.copy(
                                                        dateIso = cur.dateIso.ifBlank { LocalDate.now().toString() },
                                                        timeHm = hm,
                                                        useNow = false
                                                    )
                                                }
                                            },
                                            h,
                                            m,
                                            true
                                        ).show()
                                    }
                                    .padding(horizontal = 9.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = "Vybrat čas",
                                    tint = if (search.useNow) MiuixTheme.colorScheme.onSurfaceVariantSummary else sem.accentBlue,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (search.useNow) "Teď" else search.timeHm.ifBlank { "Teď" },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (search.useNow) MiuixTheme.colorScheme.onSurface else sem.accentBlue,
                                    maxLines = 1
                                )
                            }

                            if (!search.useNow) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(sem.accentBlue.copy(alpha = 0.14f))
                                        .clickable {
                                            haptic("tick")
                                            viewModel.updateTransitSearch {
                                                it.copy(useNow = true, arriveBy = false, dateIso = "", timeHm = "")
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Teď", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = sem.accentBlue)
                                }
                            }
                        }

                        // Collapsible filters header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { showFilters = !showFilters }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = if (activeFilterSummary.isNotEmpty() || showFilters) sem.accentBlue else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Filtry",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeFilterSummary.isNotEmpty() || showFilters) sem.accentBlue else MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                                if (activeFilterSummary.isNotEmpty()) {
                                    Text(
                                        text = "· $activeFilterSummary",
                                        fontSize = 11.5.sp,
                                        color = sem.accentBlue,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = if (showFilters) "Skrýt" else "Upravit",
                                fontSize = 11.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }

                        AnimatedVisibility(
                            visible = showFilters,
                            enter = expandVertically(),
                            exit = shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (sem.isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF4F6FA), RoundedCornerShape(11.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Dopravní prostředky", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("all" to "Vše", "bus" to "Bus", "train" to "Vlak", "local" to "MHD").forEach { (m, label) ->
                                        val sel = search.transportModes == m
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh)
                                                .clickable {
                                                    haptic("tick")
                                                    viewModel.updateTransitSearch { it.copy(transportModes = m) }
                                                }
                                                .padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                                Text("Přestupy", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(-1 to "Vše", 0 to "Přímý", 1 to "Max 1", 2 to "Max 2").forEach { (v, label) ->
                                        val sel = search.maxTransfers == v
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh)
                                                .clickable {
                                                    haptic("tick")
                                                    viewModel.updateTransitSearch { it.copy(maxTransfers = v) }
                                                }
                                                .padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }

                        // Primary Search Button + external IDOS link + collapse toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(sem.accentBlue)
                                    .clickable(enabled = !search.loading && !resolvingStops) {
                                        haptic("confirm")
                                        triggerSearch()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (search.loading || resolvingStops) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                        Text(
                                            text = if (resolvingStops) "Hledám zastávky…" else "Hledám spoje…",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                } else {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Text("Vyhledat spojení", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }

                            if (search.idosUrl.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(sem.accentBlue.copy(alpha = 0.16f))
                                        .border(1.dp, sem.accentBlue.copy(alpha = 0.30f), RoundedCornerShape(11.dp))
                                        .clickable {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(search.idosUrl)))
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Otevřít na IDOS / cp.sk",
                                        tint = sem.accentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (search.hasSearched) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                        .clickable {
                                            haptic("tick")
                                            focusManager.clearFocus()
                                            editingFrom = false
                                            editingTo = false
                                            fromResults = emptyList()
                                            toResults = emptyList()
                                            searchCollapsed = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Sbalit vyhledávání",
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }

            // Independently scrollable bottom connections list with floating top earlier-loader pill
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(infiniteScrollConnection)
                    .overScrollVertical(),
                overscrollEffect = null,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 2.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 86.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

            // Optional active pinned-bus banner
            if (activePinned != null) {
                item(key = "pinned_banner") {
                    val pConn = activePinned.connection
                    val pBoard = pConn.firstBoardTime.ifBlank { pConn.startTime }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(sem.accentBlue.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                            .border(1.dp, sem.accentBlue.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Vybraný spoj na dnešek: ${formatTransitClock(pBoard)} → ${formatTransitClock(pConn.endTime)}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (pConn.summaryLines.isNotEmpty()) {
                                    Text(
                                        text = pConn.summaryLines.joinToString(" → "),
                                        fontSize = 11.sp,
                                        color = Color(0xFF7DD3FC),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(sem.accentBlue.copy(alpha = 0.22f))
                                .clickable {
                                    haptic("tick")
                                    viewModel.unpinTransitConnection()
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("Zrušit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            if (!search.hasSearched && !search.loading) {
                item(key = "idos_empty_hint") {
                    FastCard(Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsBus,
                                contentDescription = null,
                                tint = Color(0xFF06B6D4),
                                modifier = Modifier.size(32.dp)
                            )
                            Text("Vyhledávač spojů", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                text = "Zadej výchozí a cílovou zastávku.",
                                fontSize = 12.5.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                }
            } else {
                if (search.loading && search.connections.isEmpty()) {
                    item(key = "search_skeleton") { TransitSkeleton(count = 4) }
                } else if (!search.error.isNullOrBlank() && search.connections.isEmpty()) {
                    item(key = "search_error") {
                        FastCard(Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(search.error, fontSize = 13.sp, color = sem.danger)
                                Button(onClick = { viewModel.searchCustomTransit() }, colors = ButtonDefaults.buttonColorsPrimary()) {
                                    Text("Zkusit znovu", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else if (search.connections.isEmpty()) {
                    item(key = "search_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Žádné dostupné spoje",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                } else {
                    items(
                        items = resultRows,
                        key = { row ->
                            when (row) {
                                is TransitResultRow.DayHeader -> row.key
                                is TransitResultRow.Connection -> row.key
                            }
                        }
                    ) { row ->
                        when (row) {
                            is TransitResultRow.DayHeader -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(1.dp)
                                            .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.16f))
                                    )
                                    Text(
                                        text = formatTransitDayHeader(row.date),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(1.dp)
                                            .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.16f))
                                    )
                                }
                            }
                            is TransitResultRow.Connection -> {
                                val conn = row.conn
                                val key = conn.connectionKey()
                                val expanded = expandedKey == key
                                val isPinned = activePinned?.key == key
                                val connDate = transitLocalDate(conn.firstBoardTime.ifBlank { conn.startTime })
                                val canPin = connDate == null || connDate == today
                                val isSlovakConn = search.fromStop?.country.equals("SK", ignoreCase = true) ||
                                    search.toStop?.country.equals("SK", ignoreCase = true) ||
                                    search.idosUrl.contains("cp.sk", ignoreCase = true)
                                TransitConnectionCard(
                                    conn = conn,
                                    nowMinute = nowMinute,
                                    expanded = expanded,
                                    isPinned = isPinned,
                                    canPin = canPin,
                                    isSlovak = isSlovakConn,
                                    onTogglePin = {
                                        haptic("confirm")
                                        viewModel.pinTransitConnection(conn)
                                    },
                                    onClick = { onToggleExpand(key) }
                                )
                            }
                        }
                    }

                    if (search.loadingLater) {
                        item(key = "later_loader") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = sem.accentBlue)
                                Spacer(Modifier.width(8.dp))
                                Text("Načítám další spoje…", fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            }
                        }
                    }
                }
            }
            }

            // Floating top loader pill for earlier connections (never shifts LazyColumn indices)
            androidx.compose.animation.AnimatedVisibility(
                visible = search.loadingEarlier,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MiuixTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp, color = sem.accentBlue)
                        Text("Načítám dřívější…", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun IdosStopInputBox(
    value: String,
    placeholder: String,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    onFocusChanged: (Boolean) -> Unit = {},
    onValueChange: (String) -> Unit,
    onClear: () -> Unit
) {
    val sem = LocalStudentColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(
                if (sem.isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFF1F5F9),
                RoundedCornerShape(10.dp)
            )
            .border(
                1.dp,
                MiuixTheme.colorScheme.outline.copy(alpha = 0.14f),
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(sem.accentBlue),
                keyboardOptions = KeyboardOptions(imeAction = imeAction),
                keyboardActions = KeyboardActions(onAny = { onImeAction() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .blockPagerHorizontalDrag()
                    .onFocusChanged { onFocusChanged(it.isFocused) }
            )
        }
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClear),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Vymazat",
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun IdosQuickChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Boolean,
    onClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (accent) sem.accentBlue.copy(alpha = 0.14f)
                else MiuixTheme.colorScheme.surfaceContainerHigh
            )
            .border(
                width = 1.dp,
                color = if (accent) sem.accentBlue.copy(alpha = 0.30f) else Color.Transparent,
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (accent) sem.accentBlue else MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (accent) sem.accentBlue else MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransitConnectionCard(
    conn: TransitConnection,
    nowMinute: Instant,
    expanded: Boolean,
    isPinned: Boolean = false,
    canPin: Boolean = true,
    isSlovak: Boolean = false,
    onTogglePin: () -> Unit = {},
    onClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val walkAccent = Color(0xFFF59E0B)
    val boardIso = conn.firstBoardTime.ifBlank { conn.startTime }
    val (countdown, departed) = countdownText(boardIso, nowMinute)
    val transfersText = when (conn.transfers) {
        0 -> "Přímý"
        1 -> "1 přestup"
        else -> "${conn.transfers} přestupy"
    }
    val transitLegs = remember(conn.legs) { conn.legs.filter { !it.isWalk } }
    val hasWalk = remember(conn.legs) { conn.legs.any { it.isWalk } }
    val firstTransit = transitLegs.firstOrNull() ?: conn.legs.firstOrNull()
    val lastTransit = transitLegs.lastOrNull() ?: conn.legs.lastOrNull()
    val originName = remember(conn.firstStopName, firstTransit?.from) {
        compactStopLabel(conn.firstStopName.ifBlank { firstTransit?.from.orEmpty() })
    }
    val destName = remember(conn.lastStopName, lastTransit?.to) {
        compactStopLabel(conn.lastStopName.ifBlank { lastTransit?.to.orEmpty() })
    }
    val firstDelay = firstTransit?.delayMin ?: 0
    val firstTrack = firstTransit?.track.orEmpty()

    FastCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isPinned) Modifier.border(1.5.dp, sem.accentBlue, RoundedCornerShape(16.dp))
                else Modifier
            ),
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top row: visual journey strip (ride vs walk pills) + countdown + optional pin + chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    val stripLegs = remember(conn.legs) {
                        conn.legs.filter { !it.isWalk || legMinutes(it) >= 1 }.take(6)
                    }
                    stripLegs.forEachIndexed { idx, leg ->
                        if (idx > 0) {
                            Text(
                                text = "›",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f)
                            )
                        }
                        if (leg.isWalk) {
                            Row(
                                modifier = Modifier
                                    .background(walkAccent.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                                    .drawBehind {
                                        drawRoundRect(
                                            color = walkAccent.copy(alpha = 0.45f),
                                            cornerRadius = CornerRadius(6.dp.toPx()),
                                            style = Stroke(
                                                width = 1.dp.toPx(),
                                                pathEffect = badgeDashEffect
                                            )
                                        )
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = transitModeIcon("WALK", true),
                                    contentDescription = "Chůze pěšky",
                                    tint = walkAccent,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "${legMinutes(leg)}m",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = walkAccent,
                                    maxLines = 1
                                )
                            }
                        } else {
                            val modeCol = transitModeColor(leg.mode, false, sem.accentBlue)
                            Row(
                                modifier = Modifier
                                    .background(modeCol.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = transitModeIcon(leg.mode, false),
                                    contentDescription = transitModeLabel(leg.mode),
                                    tint = modeCol,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = leg.line.ifBlank { transitModeLabel(leg.mode) },
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = modeCol,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (countdown.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .background(
                                    (if (departed) sem.danger else Color(0xFF06B6D4)).copy(alpha = 0.16f),
                                    RoundedCornerShape(7.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = countdown,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (departed) sem.danger else Color(0xFF06B6D4)
                            )
                        }
                    }
                    if (canPin) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isPinned) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh)
                                .clickable(onClick = onTogglePin),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (isPinned) "Zrušit výběr spoje" else "Vybrat spoj na dnešek",
                                tint = if (isPinned) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Skrýt podrobnosti" else "Zobrazit podrobnosti",
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // IDOS-style route summary: direct 3-row or full multi-leg timeline with transfer stops
            if (transitLegs.size <= 1) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Origin row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatTransitClock(boardIso),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.width(48.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(sem.accentBlue, CircleShape)
                        )
                        Text(
                            text = originName.ifBlank { "Výchozí zastávka" },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (firstTrack.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(5.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "nást. $firstTrack",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                        if (firstDelay > 0) {
                            Text(
                                text = "+$firstDelay min",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = sem.danger
                            )
                        }
                    }

                    // Middle connector + duration / transfers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Spacer(Modifier.width(48.dp))
                        Box(
                            modifier = Modifier.width(8.dp).height(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(18.dp)
                                    .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.30f))
                            )
                        }
                        Text(
                            text = "${formatDurationMin(conn.durationMin)} • $transfersText",
                            fontSize = 11.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Destination row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatTransitClock(conn.endTime),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.width(48.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFF06B6D4), CircleShape)
                        )
                        Text(
                            text = destName.ifBlank { "Cílová zastávka" },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                val transitIndices = remember(conn.legs) {
                    conn.legs.mapIndexedNotNull { idx, l -> if (!l.isWalk) idx else null }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    transitLegs.forEachIndexed { i, leg ->
                        val isLast = i == transitLegs.lastIndex
                        val fromLabel = compactStopLabel(leg.from).ifBlank { "Zastávka" }
                        val toLabel = compactStopLabel(leg.to).ifBlank { "Zastávka" }
                        val prevToLabel = if (i > 0) compactStopLabel(transitLegs[i - 1].to) else ""
                        val sameStopAsPrev = i > 0 && fromLabel == prevToLabel

                        // Departure row of leg i
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatTransitClock(leg.startTime),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.width(48.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(sem.accentBlue, CircleShape)
                            )
                            if (!sameStopAsPrev) {
                                Text(
                                    text = fromLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (leg.line.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .background(sem.accentBlue.copy(alpha = 0.14f), RoundedCornerShape(5.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = leg.line,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = sem.accentBlue,
                                            maxLines = 1
                                        )
                                    }
                                }
                            } else {
                                if (leg.line.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .background(sem.accentBlue.copy(alpha = 0.14f), RoundedCornerShape(5.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = leg.line,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = sem.accentBlue,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = if (leg.headsign.isNotBlank()) "→ ${leg.headsign}" else "",
                                    fontSize = 11.5.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (leg.track.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(5.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "nást. ${leg.track}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                            if (leg.delayMin > 0) {
                                Text(
                                    text = "+${leg.delayMin} min",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sem.danger
                                )
                            }
                        }

                        // Leg travel connector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Spacer(Modifier.width(48.dp))
                            Box(
                                modifier = Modifier.width(8.dp).height(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(14.dp)
                                        .background(sem.accentBlue.copy(alpha = 0.45f))
                                )
                            }
                            Text(
                                text = "${legMinutes(leg)} min",
                                fontSize = 11.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }

                        // Arrival row of leg i
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatTransitClock(leg.endTime),
                                fontSize = 15.sp,
                                fontWeight = if (isLast) FontWeight.Black else FontWeight.Bold,
                                modifier = Modifier.width(48.dp)
                            )
                            if (isLast) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(0xFF06B6D4), CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .border(2.dp, sem.accentBlue, CircleShape)
                                )
                            }
                            Text(
                                text = toLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Transfer / walk gap row between leg i and leg i+1
                        if (!isLast) {
                            val nextLeg = transitLegs[i + 1]
                            val waitMin = minutesBetweenIso(leg.endTime, nextLeg.startTime)?.coerceAtLeast(0)
                            val curRawIdx = transitIndices.getOrNull(i)
                            val nextRawIdx = transitIndices.getOrNull(i + 1)
                            val walkLegs = if (curRawIdx != null && nextRawIdx != null && nextRawIdx > curRawIdx + 1) {
                                conn.legs.subList(curRawIdx + 1, nextRawIdx).filter { it.isWalk }
                            } else emptyList()
                            val walkMin = walkLegs.sumOf { legMinutes(it) }
                            val walkDist = walkLegs.mapNotNull { it.distanceM }.sum()
                            val isWalkGap = walkMin > 0
                            val tightTransfer = waitMin != null && waitMin <= 4
                            val gapColor = if (isWalkGap || tightTransfer) walkAccent else MiuixTheme.colorScheme.onSurfaceVariantSummary
                            val transferText = when {
                                isWalkGap && walkDist > 0 && waitMin != null ->
                                    "Přestup $waitMin min · pěšky $walkMin min ($walkDist m)"
                                isWalkGap && waitMin != null ->
                                    "Přestup $waitMin min · pěšky $walkMin min"
                                isWalkGap ->
                                    "Pěšky $walkMin min"
                                waitMin != null && tightTransfer ->
                                    "Přestup $waitMin min (těsný)"
                                waitMin != null ->
                                    "Přestup $waitMin min"
                                else -> "Přestup"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Spacer(Modifier.width(48.dp))
                                Box(
                                    modifier = Modifier.width(8.dp).height(20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.width(3.dp).height(20.dp)) {
                                        drawLine(
                                            color = gapColor.copy(alpha = 0.7f),
                                            start = Offset(size.width / 2f, 0f),
                                            end = Offset(size.width / 2f, size.height),
                                            strokeWidth = 2.5.dp.toPx(),
                                            pathEffect = if (isWalkGap) lineDashEffect else null
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .background(gapColor.copy(alpha = if (isWalkGap || tightTransfer) 0.14f else 0.10f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isWalkGap) transitModeIcon("WALK", true) else Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        tint = gapColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = transferText,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = gapColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = buildString {
                            append("Celkem ${formatDurationMin(conn.durationMin)} • $transfersText")
                            if (hasWalk) append(" • zahrnuje chůzi")
                        },
                        fontSize = 11.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransitRouteDetails(
                        legs = conn.legs,
                        connection = conn,
                        isSlovak = isSlovak
                    )
                    if (canPin) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isPinned) sem.accentBlue.copy(alpha = 0.20f) else sem.accentBlue)
                                .clickable(onClick = onTogglePin)
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = null,
                                    tint = if (isPinned) Color(0xFF7DD3FC) else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isPinned) "Vybráno na dnešek · Zrušit" else "Vybrat jako dnešní spoj",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPinned) Color(0xFF7DD3FC) else Color.White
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
private fun TransitSettingsTab(
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    onSaved: () -> Unit
) {
    val sem = LocalStudentColors.current
    val cfg = uiState.transitConfig
    var fromQuery by remember(cfg.fromStop) { mutableStateOf(cfg.fromStop?.name.orEmpty()) }
    var toQuery by remember(cfg.toStop) { mutableStateOf(cfg.toStop?.name.orEmpty()) }
    var fromResults by remember { mutableStateOf<List<TransitStop>>(emptyList()) }
    var toResults by remember { mutableStateOf<List<TransitStop>>(emptyList()) }
    var searchingFrom by remember { mutableStateOf(false) }
    var searchingTo by remember { mutableStateOf(false) }
    var showAdvancedTimes by remember { mutableStateOf(false) }

    LaunchedEffect(fromQuery) {
        if (fromQuery.trim().length < 2 || fromQuery == cfg.fromStop?.name) {
            fromResults = emptyList()
            return@LaunchedEffect
        }
        delay(350)
        searchingFrom = true
        fromResults = viewModel.searchTransitStops(fromQuery)
        searchingFrom = false
    }

    LaunchedEffect(toQuery) {
        if (toQuery.trim().length < 2 || toQuery == cfg.toStop?.name) {
            toResults = emptyList()
            return@LaunchedEffect
        }
        delay(350)
        searchingTo = true
        toResults = viewModel.searchTransitStops(toQuery)
        searchingTo = false
    }

    val windowLayout = LocalWindowLayout.current
    val focusManager = LocalFocusManager.current
    val settingsListState = rememberLazyListState()
    BackHandler(enabled = fromResults.isNotEmpty() || toResults.isNotEmpty()) {
        fromResults = emptyList()
        toResults = emptyList()
        focusManager.clearFocus()
    }
    LaunchedEffect(settingsListState.isScrollInProgress) {
        if (settingsListState.isScrollInProgress && (fromResults.isNotEmpty() || toResults.isNotEmpty())) {
            fromResults = emptyList()
            toResults = emptyList()
            focusManager.clearFocus()
        }
    }
    val topBarInset = LocalTopBarInset.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (windowLayout.isExpandedWidth) Alignment.TopCenter else Alignment.TopStart
    ) {
    LazyColumn(
        state = settingsListState,
        modifier = Modifier
            .fillMaxSize()
            .then(if (windowLayout.isExpandedWidth) Modifier.widthIn(max = 760.dp) else Modifier)
            .overScrollVertical(),
        overscrollEffect = null,
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = topBarInset + 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 86.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FastCard(Modifier.fillMaxWidth()) {
                CompactTransitSwitchRow(
                    title = "Widget na Přehledu",
                    summary = "Pod rozvrhem",
                    checked = cfg.enabled,
                    onCheckedChange = { enabled ->
                        viewModel.updateTransitConfig { it.copy(enabled = enabled) }
                    }
                )
            }
        }

        item {
            FastCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Trasa a zastávky", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            if (cfg.fromStop == null || cfg.toStop == null) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(sem.danger, CircleShape)
                                )
                            }
                        }
                        if (cfg.fromStop != null || cfg.toStop != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                    .clickable {
                                        val prevFrom = cfg.fromStop
                                        val prevTo = cfg.toStop
                                        fromQuery = prevTo?.name.orEmpty()
                                        toQuery = prevFrom?.name.orEmpty()
                                        fromResults = emptyList()
                                        toResults = emptyList()
                                        viewModel.updateTransitConfig { it.copy(fromStop = prevTo, toStop = prevFrom) }
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text("⇄ Prohodit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Zastávka doma", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        if (cfg.toStop == null) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(sem.danger, CircleShape)
                            )
                        }
                    }
                    StopSearchField(
                        value = toQuery,
                        onValueChange = { toQuery = it },
                        placeholder = "Zadej zastávku…"
                    )
                    if (searchingTo) Text("Hledám…", fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    toResults.take(5).forEach { stop ->
                        TransitStopResultRow(stop = stop) {
                            toQuery = stop.name
                            toResults = emptyList()
                            viewModel.updateTransitConfig { it.copy(toStop = stop, enabled = true) }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Zastávka u školy", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        if (cfg.fromStop == null) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(sem.danger, CircleShape)
                            )
                        }
                    }
                    StopSearchField(
                        value = fromQuery,
                        onValueChange = { fromQuery = it },
                        placeholder = "Zadej zastávku…"
                    )
                    if (searchingFrom) Text("Hledám…", fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    fromResults.take(5).forEach { stop ->
                        TransitStopResultRow(stop = stop) {
                            fromQuery = stop.name
                            fromResults = emptyList()
                            viewModel.updateTransitConfig { it.copy(fromStop = stop, enabled = true) }
                        }
                    }
                }
            }
        }

        // Default behavior on Dashboard
        item {
            FastCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Výchozí chování na Přehledu", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("auto" to "Auto", "morning" to "Do školy", "after_school" to "Po škole", "now" to "Teď").forEach { (m, label) ->
                            val sel = cfg.defaultMode == m
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                    .clickable { viewModel.updateTransitConfig { it.copy(defaultMode = m) } }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface, maxLines = 1)
                            }
                        }
                    }
                    if (cfg.defaultMode == "auto" && cfg.morningEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (sem.isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF4F6FA), RoundedCornerShape(11.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Přepnout na zítřek (po konci školy)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text("+${cfg.eveningSwitchMinutes} min", fontSize = 11.5.sp, fontWeight = FontWeight.Black, color = sem.accentBlue)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(30, 60, 90, 120).forEach { v ->
                                    val sel = cfg.eveningSwitchMinutes == v
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.updateTransitConfig { it.copy(eveningSwitchMinutes = v) } }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("+${v}m", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Morning connections to school
        item {
            FastCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(bottom = if (cfg.morningEnabled) 12.dp else 0.dp)) {
                    CompactTransitSwitchRow(
                        title = "Ranní spoje do školy",
                        summary = "Příjezd před 1. hodinou",
                        checked = cfg.morningEnabled,
                        onCheckedChange = { enabled -> viewModel.updateTransitConfig { it.copy(morningEnabled = enabled) } }
                    )
                    if (cfg.morningEnabled) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TransitMinuteStepperBox(
                                title = "Rezerva před 1. hodinou",
                                subtitle = "Kolik minut před zvoněním chceš dorazit",
                                value = cfg.morningBufferMinutes,
                                presets = listOf(5, 10, 15, 20, 30),
                                step = 5,
                                maxVal = 90,
                                onChange = { v -> viewModel.updateTransitConfig { it.copy(morningBufferMinutes = v) } }
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (sem.isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF4F6FA), RoundedCornerShape(11.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Záložní začátek", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    TransitTimeStepper(
                                        time = cfg.morningFallbackTime,
                                        onChange = { t -> viewModel.updateTransitConfig { it.copy(morningFallbackTime = t) } }
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("07:30", "08:00", "08:55").forEach { v ->
                                        val sel = cfg.morningFallbackTime == v
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                                .clickable { viewModel.updateTransitConfig { it.copy(morningFallbackTime = v) } }
                                                .padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(v, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // End of school and lunch buffer
        item {
            FastCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(bottom = 12.dp)) {
                    CompactTransitSwitchRow(
                        title = "Brát konec vyučování z rozvrhu",
                        summary = "Jinak pevné časy níže",
                        checked = cfg.useTimetableEnd,
                        onCheckedChange = { enabled -> viewModel.updateTransitConfig { it.copy(useTimetableEnd = enabled) } }
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TransitMinuteStepperBox(
                            title = "Čas na oběd a přesun",
                            subtitle = "Přičte se po poslední hodině",
                            value = cfg.lunchMinutes,
                            presets = listOf(0, 10, 20, 30, 45),
                            step = 5,
                            maxVal = 180,
                            onChange = { v -> viewModel.updateTransitConfig { it.copy(lunchMinutes = v) } }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sem.isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF4F6FA))
                                .clickable { showAdvancedTimes = !showAdvancedTimes }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pokročilé časy", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Odpoledky a záložní konce Po–Pá",
                                    fontSize = 11.5.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                            Icon(
                                imageVector = if (showAdvancedTimes) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (showAdvancedTimes) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (sem.isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF4F6FA), RoundedCornerShape(11.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Oběd před odpoledkou", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(end = 8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (cfg.skipLunchOnAfternoon) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { viewModel.updateTransitConfig { it.copy(skipLunchOnAfternoon = !it.skipLunchOnAfternoon) } }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (cfg.skipLunchOnAfternoon) "Zap" else "Vyp",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (cfg.skipLunchOnAfternoon) Color.White else MiuixTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Přesun na zastávku (bez oběda)", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                Text("${cfg.afternoonBufferMinutes} min", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = sem.accentBlue)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0, 5, 10, 15).forEach { v ->
                                    val sel = cfg.afternoonBufferMinutes == v
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.updateTransitConfig { it.copy(afternoonBufferMinutes = v) } }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${v}m", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                            Text("Dny bez oběda po škole", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1 to "Po", 2 to "Út", 3 to "St", 4 to "Čt", 5 to "Pá").forEach { (dow, short) ->
                                    val active = dow in cfg.noLunchDays
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (active) sem.accentBlue.copy(alpha = 0.2f) else MiuixTheme.colorScheme.surfaceContainerHigh,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .border(
                                                1.dp,
                                                if (active) sem.accentBlue.copy(alpha = 0.5f) else Color.Transparent,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                val nextDays = if (active) cfg.noLunchDays - dow else cfg.noLunchDays + dow
                                                viewModel.updateTransitConfig { it.copy(noLunchDays = nextDays) }
                                            }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(short, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) sem.accentBlue else MiuixTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (cfg.useTimetableEnd) "Záložní časy konce" else "Konec školy podle dne",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            Text(
                                text = "Použít Po na vše",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = sem.accentBlue,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        val mon = cfg.customEndTimes[1] ?: "14:00"
                                        val all = (1..5).associateWith { mon }
                                        viewModel.updateTransitConfig { it.copy(customEndTimes = all) }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1 to "Pondělí", 2 to "Úterý", 3 to "Středa", 4 to "Čtvrtek", 5 to "Pátek").forEach { (dow, label) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (sem.isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF4F6FA), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    TransitTimeStepper(
                                        time = cfg.customEndTimes[dow] ?: if (dow == 5) "13:00" else "14:00",
                                        onChange = { nextT ->
                                            val updated = cfg.customEndTimes.toMutableMap().apply { put(dow, nextT) }
                                            viewModel.updateTransitConfig { it.copy(customEndTimes = updated) }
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

        // Connection filters and display options
        item {
            FastCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Filtry spojů", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Typ dopravy", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("all" to "Vše", "bus" to "Bus", "train" to "Vlak", "mhd" to "MHD").forEach { (m, label) ->
                            val sel = cfg.transportModes == m
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                    .clickable { viewModel.updateTransitConfig { it.copy(transportModes = m) } }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    Text("Maximální počet přestupů", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(-1 to "Libovolně", 0 to "Přímé", 1 to "Max 1", 2 to "Max 2").forEach { (t, label) ->
                            val sel = cfg.maxTransfers == t
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                    .clickable { viewModel.updateTransitConfig { it.copy(maxTransfers = t) } }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface, maxLines = 1)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Počet spojů", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 4, 6, 8).forEach { cnt ->
                                val sel = cfg.maxResults == cnt
                                Box(
                                    modifier = Modifier
                                        .size(width = 34.dp, height = 30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                        .clickable { viewModel.updateTransitConfig { it.copy(maxResults = cnt) } },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(cnt.toString(), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (cfg.fromStop != null && cfg.toStop != null) {
            item {
                Button(
                    onClick = onSaved,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Zobrazit odjezdy", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    }
}

@Composable
private fun StopSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    StudentSearchBar(
        query = value,
        onQueryChange = onValueChange,
        placeholder = placeholder
    )
}

@Composable
private fun CompactTransitSwitchRow(
    title: String,
    summary: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val trackColor = if (checked) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "compactSwitchThumb"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic("tick")
                onCheckedChange(!checked)
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface
            )
            if (!summary.isNullOrBlank()) {
                Text(
                    text = summary,
                    fontSize = 11.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(24.dp)
                .clip(CircleShape)
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .padding(start = thumbOffset)
                    .size(20.dp)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun TransitStopResultRow(
    stop: TransitStop,
    onClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val isSk = stop.country.equals("SK", ignoreCase = true)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (sem.isDark) Color.White.copy(alpha = 0.05f) else Color(0xFFF4F6FA),
                RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(stop.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (stop.area.isNotBlank()) {
                Text(stop.area, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (stop.country.isNotBlank()) {
            Box(
                modifier = Modifier
                    .background(
                        if (isSk) sem.accentBlue.copy(alpha = 0.16f)
                        else if (sem.isDark) Color.White.copy(alpha = 0.10f)
                        else Color(0xFFE2E8F0),
                        RoundedCornerShape(5.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = stop.country.uppercase(),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isSk) sem.accentBlue else MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
    }
}

@Composable
private fun TransitMinuteStepperBox(
    title: String,
    subtitle: String,
    value: Int,
    presets: List<Int>,
    step: Int,
    maxVal: Int,
    onChange: (Int) -> Unit
) {
    val sem = LocalStudentColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (sem.isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF4F6FA), RoundedCornerShape(11.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, fontSize = 10.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                        .clickable { onChange((value - step).coerceAtLeast(0)) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Méně", modifier = Modifier.size(14.dp))
                }
                Text(
                    text = "${value}m",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Black,
                    color = sem.accentBlue,
                    modifier = Modifier.widthIn(min = 34.dp)
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                        .clickable { onChange((value + step).coerceAtMost(maxVal)) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Více", modifier = Modifier.size(14.dp))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            presets.forEach { v ->
                val sel = value == v
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                        .clickable { onChange(v) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (v == 0) "Bez" else "${v}m",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TransitTimeStepper(
    time: String,
    onChange: (String) -> Unit
) {
    val context = LocalContext.current
    val parts = time.split(":")
    val totalMin = ((parts.getOrNull(0)?.toIntOrNull() ?: 14) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)).coerceIn(0, 23 * 60 + 59)
    val hour = totalMin / 60
    val minute = totalMin % 60
    fun formatMin(m: Int): String {
        val clamped = ((m % (24 * 60)) + (24 * 60)) % (24 * 60)
        return "${(clamped / 60).toString().padStart(2, '0')}:${(clamped % 60).toString().padStart(2, '0')}"
    }
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                .clickable { onChange(formatMin(totalMin - 15)) },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "O 15 min dříve", modifier = Modifier.size(14.dp))
        }
        Row(
            modifier = Modifier
                .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                .clickable {
                    TimePickerDialog(
                        context,
                        { _, h, m ->
                            onChange("${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}")
                        },
                        hour,
                        minute,
                        true
                    ).show()
                }
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Schedule, contentDescription = "Vybrat čas", modifier = Modifier.size(13.dp))
            Text(
                text = formatMin(totalMin),
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                .clickable { onChange(formatMin(totalMin + 15)) },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "O 15 min později", modifier = Modifier.size(14.dp))
        }
    }
}
