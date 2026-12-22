package cz.jonas.bakaplus.ui.screens.menu

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Tram
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.model.TransitConnection
import cz.jonas.bakaplus.data.model.TransitLeg
import cz.jonas.bakaplus.data.model.TransitStop
import cz.jonas.bakaplus.data.model.connectionKey
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.components.FastCard
import cz.jonas.bakaplus.ui.components.LocalWindowLayout
import cz.jonas.bakaplus.ui.components.StudentSearchBar
import cz.jonas.bakaplus.ui.components.SubNavItem
import cz.jonas.bakaplus.ui.components.SubNavPillBar
import cz.jonas.bakaplus.ui.components.TransitSkeleton
import cz.jonas.bakaplus.ui.navigation.enforceHorizontalSwipeAngle
import cz.jonas.bakaplus.ui.navigation.rememberDeliberatePagerViewConfig
import cz.jonas.bakaplus.ui.navigation.rememberSyncedPagerController
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val timeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm").withZone(ZoneId.systemDefault())

private fun formatTransitClock(iso: String): String = runCatching {
    timeFmt.format(Instant.parse(iso))
}.getOrDefault("--:--")

private fun countdownText(iso: String): Pair<String, Boolean> = runCatching {
    val target = Instant.parse(iso)
    val diff = ChronoUnit.MINUTES.between(Instant.now().truncatedTo(ChronoUnit.MINUTES), target.truncatedTo(ChronoUnit.MINUTES))
    when {
        diff < 0 -> (if (diff > -60) "odjel před ${-diff} min" else "odjel") to true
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

@Composable
fun TransitScreen(
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues
) {
    val sem = LocalStudentColors.current
    val cfg = uiState.transitConfig
    val configured = cfg.fromStop != null && cfg.toStop != null
    val initialTab = remember { if (configured) 0 else 1 } // 0 = Odjezdy, 1 = Nastavení
    val pagerState = rememberPagerState(initialPage = initialTab, pageCount = { 2 })
    val subPagerCtrl = rememberSyncedPagerController(pagerState)
    var expandedKey by remember { mutableStateOf<String?>(null) }

    val subItems = remember {
        listOf(
            SubNavItem("departures", "Odjezdy", Icons.Rounded.DirectionsBus),
            SubNavItem("settings", "Nastavení", Icons.Rounded.Settings)
        )
    }

    LaunchedEffect(configured) {
        if (configured && uiState.transitConnections.isEmpty() && !uiState.transitLoading) {
            viewModel.loadTransitConnections()
        }
    }

    val defaultViewConfig = LocalViewConfiguration.current
    val pagerViewConfig = rememberDeliberatePagerViewConfig(slopMultiplier = 1.25f)

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalViewConfiguration provides pagerViewConfig) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = true,
            flingBehavior = PagerDefaults.flingBehavior(state = pagerState, snapPositionalThreshold = 0.30f),
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { activeTab ->
            CompositionLocalProvider(LocalViewConfiguration provides defaultViewConfig) {
            Box(modifier = Modifier.fillMaxSize().enforceHorizontalSwipeAngle()) {
            if (activeTab == 0) {
                TransitDeparturesTab(
                    uiState = uiState,
                    viewModel = viewModel,
                    expandedKey = expandedKey,
                    onToggleExpand = { key -> expandedKey = if (expandedKey == key) null else key },
                    onOpenSettings = { subPagerCtrl.animateToPage(1) },
                    bottomPadding = bottomPadding
                )
            } else {
                TransitSettingsTab(
                    uiState = uiState,
                    viewModel = viewModel,
                    bottomPadding = bottomPadding,
                    onSaved = {
                        subPagerCtrl.animateToPage(0)
                        viewModel.loadTransitConnections()
                    }
                )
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
}

@Composable
private fun TransitDeparturesTab(
    uiState: AppUiState,
    viewModel: AppViewModel,
    expandedKey: String?,
    onToggleExpand: (String) -> Unit,
    onOpenSettings: () -> Unit,
    bottomPadding: PaddingValues
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val windowLayout = LocalWindowLayout.current
    val cfg = uiState.transitConfig
    val isMorning = uiState.transitMode == "morning"
    val from = if (isMorning) cfg.toStop else cfg.fromStop
    val to = if (isMorning) cfg.fromStop else cfg.toStop
    val activePinned = uiState.pinnedTransit?.takeIf { viewModel.isPinnedTransitValid(it) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val topTriggerPx = remember(density) { with(density) { 24.dp.toPx() } }
    var topPullAccumPx by remember { mutableFloatStateOf(0f) }
    var hasScrolledEarlier by remember(uiState.transitMode) { mutableStateOf(false) }

    val firstConnKey = uiState.transitConnections.firstOrNull()?.connectionKey()
    var prevFirstConnKey by remember(uiState.transitMode) { mutableStateOf(firstConnKey) }
    var prevConnCount by remember(uiState.transitMode) { mutableIntStateOf(uiState.transitConnections.size) }

    // Anchor scroll position when earlier connections are prepended
    LaunchedEffect(uiState.transitConnections.size, firstConnKey) {
        val curSize = uiState.transitConnections.size
        if (curSize > prevConnCount && prevConnCount > 0 && firstConnKey != prevFirstConnKey) {
            val added = curSize - prevConnCount
            val curIdx = listState.firstVisibleItemIndex
            val curOff = listState.firstVisibleItemScrollOffset
            listState.scrollToItem((curIdx + added).coerceAtLeast(0), curOff)
        }
        prevConnCount = curSize
        prevFirstConnKey = firstConnKey
    }

    // Automatic infinite scroll DOWN (later connections)
    LaunchedEffect(
        listState,
        uiState.transitConnections.size,
        uiState.transitLoading,
        uiState.transitLoadingLater,
        uiState.transitCanLoadLater
    ) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            last to info.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (last, total) ->
                if (total > 0 &&
                    last >= total - 2 &&
                    uiState.transitConnections.isNotEmpty() &&
                    !uiState.transitLoading &&
                    !uiState.transitLoadingLater &&
                    uiState.transitCanLoadLater
                ) {
                    viewModel.loadLaterTransitConnections()
                }
            }
    }

    // Automatic continuous prefetch UP once user starts browsing earlier connections
    LaunchedEffect(
        listState,
        hasScrolledEarlier,
        uiState.transitConnections.size,
        uiState.transitLoading,
        uiState.transitLoadingEarlier,
        uiState.transitCanLoadEarlier
    ) {
        if (!hasScrolledEarlier) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { firstIdx ->
                if (firstIdx <= 2 &&
                    uiState.transitConnections.isNotEmpty() &&
                    !uiState.transitLoading &&
                    !uiState.transitLoadingEarlier &&
                    uiState.transitCanLoadEarlier
                ) {
                    viewModel.loadEarlierTransitConnections()
                }
            }
    }

    val topInfiniteScrollConnection = remember(
        topTriggerPx,
        uiState.transitLoading,
        uiState.transitLoadingEarlier,
        uiState.transitCanLoadEarlier,
        uiState.transitConnections.isNotEmpty()
    ) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && uiState.transitConnections.isNotEmpty()) {
                    topPullAccumPx += available.y
                    if (topPullAccumPx >= topTriggerPx &&
                        !uiState.transitLoading &&
                        !uiState.transitLoadingEarlier &&
                        uiState.transitCanLoadEarlier
                    ) {
                        topPullAccumPx = 0f
                        hasScrolledEarlier = true
                        viewModel.loadEarlierTransitConnections()
                    }
                }
                if (available.y < 0f) {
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(topInfiniteScrollConnection),
        contentAlignment = if (windowLayout.isExpandedWidth) Alignment.TopCenter else Alignment.TopStart
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .then(if (windowLayout.isExpandedWidth) Modifier.widthIn(max = 760.dp) else Modifier)
            .overScrollVertical(),
        overscrollEffect = null,
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 86.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (from == null || to == null) {
            item {
                FastCard(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.DirectionsBus, contentDescription = null, tint = Color(0xFF06B6D4), modifier = Modifier.size(34.dp))
                        Text("Spoje ještě nejsou nastavené", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "Vyber si zastávku u školy a cílovou zastávku domů v záložce Nastavení.",
                            fontSize = 12.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                        Button(onClick = onOpenSettings, colors = ButtonDefaults.buttonColorsPrimary()) {
                            Text("Nastavit zastávky", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            item(key = "transit_header") {
                FastCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOfNotNull(
                                if (cfg.morningEnabled) "morning" to "Do školy" else null,
                                "after_school" to "Po škole",
                                "now" to "Teď"
                            ).forEach { (m, label) ->
                                val sel = uiState.transitMode == m
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { viewModel.toggleTransitMode(m) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(from.name, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = Color(0xFF06B6D4), modifier = Modifier.size(16.dp))
                                Text(to.name, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (uiState.transitIdosUrl.isNotBlank()) {
                                    val ctx = LocalContext.current
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(sem.accentBlue.copy(alpha = 0.16f), RoundedCornerShape(9.dp))
                                            .border(1.dp, sem.accentBlue.copy(alpha = 0.30f), RoundedCornerShape(9.dp))
                                            .clickable {
                                                runCatching {
                                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uiState.transitIdosUrl)))
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = "Zobrazit na webu",
                                            tint = sem.accentBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                        .clickable {
                                            viewModel.clearTransitManualAnchor()
                                            viewModel.loadTransitConnections(showFeedback = true)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Obnovit", modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
            }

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

            if (uiState.transitLoadingEarlier) {
                item(key = "earlier_loader") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = sem.accentBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("Načítám dřívější spoje…", fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    }
                }
            } else if (uiState.transitConnections.isNotEmpty() && !hasScrolledEarlier && uiState.transitCanLoadEarlier) {
                item(key = "load_earlier_hint") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !uiState.transitLoading) {
                                haptic("tick")
                                hasScrolledEarlier = true
                                viewModel.loadEarlierTransitConnections()
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = MiuixTheme.colorScheme.surfaceContainer
                    ) {
                        Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text("↑ Dřívější spoje", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        }
                    }
                }
            }

            if (uiState.transitLoading && uiState.transitConnections.isEmpty()) {
                item { TransitSkeleton(count = 4) }
            } else if (!uiState.transitError.isNullOrBlank() && uiState.transitConnections.isEmpty()) {
                item {
                    FastCard(Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(uiState.transitError, fontSize = 13.sp, color = sem.danger)
                            Button(onClick = { viewModel.loadTransitConnections() }, colors = ButtonDefaults.buttonColorsPrimary()) {
                                Text("Zkusit znovu", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else if (uiState.transitConnections.isEmpty()) {
                item {
                    FastCard(Modifier.fillMaxWidth()) {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("Žádné dostupné spoje", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        }
                    }
                }
            } else {
                items(
                    items = uiState.transitConnections,
                    key = { it.connectionKey() }
                ) { conn ->
                    val key = conn.connectionKey()
                    val expanded = expandedKey == key
                    val isPinned = activePinned?.key == key
                    TransitConnectionCard(
                        conn = conn,
                        expanded = expanded,
                        isPinned = isPinned,
                        onTogglePin = {
                            haptic("confirm")
                            viewModel.pinTransitConnection(conn)
                        },
                        onClick = { onToggleExpand(key) }
                    )
                }

                if (uiState.transitLoadingLater) {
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
    }
}

@Composable
private fun TransitConnectionCard(
    conn: TransitConnection,
    expanded: Boolean,
    isPinned: Boolean = false,
    onTogglePin: () -> Unit = {},
    onClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val boardIso = conn.firstBoardTime.ifBlank { conn.startTime }
    val (countdown, departed) = countdownText(boardIso)
    val transfersText = when (conn.transfers) {
        0 -> "Přímý"
        1 -> "1 přestup"
        else -> "${conn.transfers} přestupy"
    }

    FastCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isPinned) Modifier.border(1.5.dp, sem.accentBlue, RoundedCornerShape(16.dp))
                else Modifier
            ),
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(formatTransitClock(boardIso), fontSize = 18.sp, fontWeight = FontWeight.Black)
                    Text("→", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Text(formatTransitClock(conn.endTime), fontSize = 18.sp, fontWeight = FontWeight.Black)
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
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    conn.summaryLines.take(5).forEach { line ->
                        Box(
                            modifier = Modifier
                                .background(sem.accentBlue.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(line, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = sem.accentBlue, maxLines = 1)
                        }
                    }
                }
                Text(
                    text = "${conn.durationMin} min • $transfersText",
                    fontSize = 11.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }

            if (expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (sem.isDark) Color(0xFF0A0A0D) else Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                        .border(1.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    conn.legs.forEach { leg ->
                        val legIcon = when {
                            leg.isWalk -> Icons.Rounded.DirectionsWalk
                            leg.mode.contains("RAIL", true) -> Icons.Rounded.Train
                            leg.mode.contains("TRAM", true) -> Icons.Rounded.Tram
                            else -> Icons.Rounded.DirectionsBus
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = legIcon,
                                contentDescription = null,
                                tint = if (leg.isWalk) MiuixTheme.colorScheme.onSurfaceVariantSummary else sem.accentBlue,
                                modifier = Modifier.size(16.dp).padding(top = 2.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (leg.isWalk) "Pěšky (${legMinutes(leg)} min)" else leg.line,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (leg.delayMin > 0) {
                                        Text("+${leg.delayMin} min", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = sem.danger)
                                    }
                                    if (leg.headsign.isNotBlank() && !leg.isWalk) {
                                        Text("→ ${leg.headsign}", fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Text(
                                    text = "${formatTransitClock(leg.startTime)} ${leg.from} → ${formatTransitClock(leg.endTime)} ${leg.to}",
                                    fontSize = 11.5.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                    }
                }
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
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (windowLayout.isExpandedWidth) Alignment.TopCenter else Alignment.TopStart
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(if (windowLayout.isExpandedWidth) Modifier.widthIn(max = 760.dp) else Modifier)
            .overScrollVertical(),
        overscrollEffect = null,
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 86.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FastCard(Modifier.fillMaxWidth()) {
                SwitchPreference(
                    title = "Zobrazovat widget Spojů na Přehledu",
                    summary = "Rychlý odkaz pod rozvrhem",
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Trasa a zastávky", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text(
                                "Podporuje zastávky v Česku (IDOS) i na Slovensku (cp.sk)",
                                fontSize = 11.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                        if (cfg.fromStop != null || cfg.toStop != null) {
                            Box(
                                modifier = Modifier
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
                                Text("⇄ Prohodit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Text("Zastávka doma", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    StopSearchField(
                        value = toQuery,
                        onValueChange = { toQuery = it },
                        placeholder = "Např. Praha, Hlavní nádraží nebo Košice…"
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
                    Text("Zastávka u školy", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    StopSearchField(
                        value = fromQuery,
                        onValueChange = { fromQuery = it },
                        placeholder = "Např. Praha, Florenc nebo Bratislava…"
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

        // Výchozí chování na Přehledu
        item {
            FastCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text("Výchozí chování na Přehledu", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Text(
                            "Které spoje se mají ukazovat automaticky po otevření aplikace",
                            fontSize = 11.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("auto" to "Auto", "morning" to "Do školy", "after_school" to "Po škole", "now" to "Teď").forEach { (m, label) ->
                            val sel = cfg.defaultMode == m
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                    .clickable { viewModel.updateTransitConfig { it.copy(defaultMode = m) } }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface, maxLines = 1)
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

        // Ranní spoje do školy
        item {
            FastCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(bottom = if (cfg.morningEnabled) 12.dp else 0.dp)) {
                    SwitchPreference(
                        title = "Ranní spoje do školy",
                        summary = "Hledá příjezd před začátkem 1. hodiny",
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

        // Konec vyučování a oběd
        item {
            FastCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(bottom = 12.dp)) {
                    SwitchPreference(
                        title = "Brát konec vyučování z rozvrhu",
                        summary = "Automaticky podle poslední hodiny, jinak pevné časy níže",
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (sem.isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF4F6FA), RoundedCornerShape(11.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text("Oběd před odpoledkou (automaticky)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Při pauze ≥ 30 min před odpoledkou nepřičte oběd po škole",
                                        fontSize = 10.5.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (cfg.skipLunchOnAfternoon) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { viewModel.updateTransitConfig { it.copy(skipLunchOnAfternoon = !it.skipLunchOnAfternoon) } }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (cfg.skipLunchOnAfternoon) "Zap" else "Vyp",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (cfg.skipLunchOnAfternoon) Color.White else MiuixTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Přesun na zastávku (bez oběda)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                Text("${cfg.afternoonBufferMinutes} min", fontSize = 11.sp, fontWeight = FontWeight.Black, color = sem.accentBlue)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0, 5, 10, 15).forEach { v ->
                                    val sel = cfg.afternoonBufferMinutes == v
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.updateTransitConfig { it.copy(afternoonBufferMinutes = v) } }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${v}m", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                            Text("Dny bez oběda po škole", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1 to "Po", 2 to "Út", 3 to "St", 4 to "Čt", 5 to "Pá").forEach { (dow, short) ->
                                    val active = dow in cfg.noLunchDays
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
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
                                        Text(short, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (active) sem.accentBlue else MiuixTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (cfg.useTimetableEnd) "Záložní časy konce (bez rozvrhu)" else "Konec školy podle dne",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            Text(
                                text = "Použít Po na vše",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = sem.accentBlue,
                                modifier = Modifier.clickable {
                                    val mon = cfg.customEndTimes[1] ?: "14:00"
                                    val all = (1..5).associateWith { mon }
                                    viewModel.updateTransitConfig { it.copy(customEndTimes = all) }
                                }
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
                                    Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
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

        // Filtry a zobrazení spojů
        item {
            FastCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text("Filtry a zobrazení spojů", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Text("Přestupy, dopravní prostředky a počet výsledků", fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    }
                    Text("Typ dopravy", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("all" to "Vše", "bus" to "Bus", "train" to "Vlak", "mhd" to "MHD").forEach { (m, label) ->
                            val sel = cfg.transportModes == m
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                    .clickable { viewModel.updateTransitConfig { it.copy(transportModes = m) } }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    Text("Maximální počet přestupů", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(-1 to "Libovolně", 0 to "Přímé", 1 to "Max 1", 2 to "Max 2").forEach { (t, label) ->
                            val sel = cfg.maxTransfers == t
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                    .clickable { viewModel.updateTransitConfig { it.copy(maxTransfers = t) } }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface, maxLines = 1)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Počet zobrazených spojů", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 4, 6, 8).forEach { cnt ->
                                val sel = cfg.maxResults == cnt
                                Box(
                                    modifier = Modifier
                                        .size(width = 34.dp, height = 30.dp)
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
