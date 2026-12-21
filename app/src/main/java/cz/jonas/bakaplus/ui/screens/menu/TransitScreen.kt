package cz.jonas.bakaplus.ui.screens.menu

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Tram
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.model.TransitConnection
import cz.jonas.bakaplus.data.model.TransitLeg
import cz.jonas.bakaplus.data.model.TransitStop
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
    val pagerViewConfig = rememberDeliberatePagerViewConfig(slopMultiplier = 2.2f)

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
    val windowLayout = LocalWindowLayout.current
    val cfg = uiState.transitConfig
    val isMorning = uiState.transitMode == "morning"
    val from = if (isMorning) cfg.toStop else cfg.fromStop
    val to = if (isMorning) cfg.fromStop else cfg.toStop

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
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                    .clickable { viewModel.loadTransitConnections() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Obnovit", modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }

            if (uiState.transitConnections.isNotEmpty()) {
                item(key = "load_earlier") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !uiState.transitLoading) {
                                val firstIso = uiState.transitConnections.first().let { it.firstBoardTime.ifBlank { it.startTime } }
                                val target = runCatching { Instant.parse(firstIso).minusSeconds(3600).toString() }.getOrNull()
                                if (target != null) {
                                    viewModel.loadTransitConnections(timeIso = target, numItineraries = 4, prepend = true)
                                }
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = MiuixTheme.colorScheme.surfaceContainer
                    ) {
                        Box(Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                            Text("↑ Načíst dřívější spoje", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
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
                    key = { "${it.firstBoardTime.ifBlank { it.startTime }}|${it.endTime}|${it.summaryLines.joinToString(",")}" }
                ) { conn ->
                    val key = "${conn.firstBoardTime.ifBlank { conn.startTime }}|${conn.endTime}|${conn.summaryLines.joinToString(",")}"
                    val expanded = expandedKey == key
                    TransitConnectionCard(
                        conn = conn,
                        expanded = expanded,
                        onClick = { onToggleExpand(key) }
                    )
                }

                item(key = "load_later") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !uiState.transitLoading) {
                                val lastIso = uiState.transitConnections.last().let { it.firstBoardTime.ifBlank { it.startTime } }
                                val target = runCatching { Instant.parse(lastIso).plusSeconds(120).toString() }.getOrNull()
                                if (target != null) {
                                    viewModel.loadTransitConnections(timeIso = target, numItineraries = 5, append = true)
                                }
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = MiuixTheme.colorScheme.surfaceContainer
                    ) {
                        Box(Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (uiState.transitLoading) "Načítám…" else "↓ Načíst další spoje",
                                fontSize = 12.sp,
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

@Composable
private fun TransitConnectionCard(
    conn: TransitConnection,
    expanded: Boolean,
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

    FastCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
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
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                    items(conn.summaryLines) { line ->
                        Box(
                            modifier = Modifier
                                .background(sem.accentBlue.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(line, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = sem.accentBlue)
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
                    Text("Zastávka u školy", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    StopSearchField(
                        value = fromQuery,
                        onValueChange = { fromQuery = it },
                        placeholder = "Hledat zastávku…"
                    )
                    if (searchingFrom) Text("Hledám…", fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    fromResults.take(5).forEach { stop ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (sem.isDark) Color.White.copy(alpha = 0.05f) else Color(0xFFF4F6FA),
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable {
                                    fromQuery = stop.name
                                    fromResults = emptyList()
                                    viewModel.updateTransitConfig { it.copy(fromStop = stop, enabled = true) }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(stop.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                if (stop.area.isNotBlank()) Text(stop.area, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("Cílová zastávka (domů)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    StopSearchField(
                        value = toQuery,
                        onValueChange = { toQuery = it },
                        placeholder = "Hledat zastávku…"
                    )
                    if (searchingTo) Text("Hledám…", fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    toResults.take(5).forEach { stop ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (sem.isDark) Color.White.copy(alpha = 0.05f) else Color(0xFFF4F6FA),
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable {
                                    toQuery = stop.name
                                    toResults = emptyList()
                                    viewModel.updateTransitConfig { it.copy(toStop = stop, enabled = true) }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(stop.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                if (stop.area.isNotBlank()) Text(stop.area, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            }
                        }
                    }
                }
            }
        }

        item {
            FastCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Doprava a přestupy", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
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
                    Text("Max. přestupů", fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(-1 to "Neom.", 0 to "0", 1 to "1", 2 to "2").forEach { (t, label) ->
                            val sel = cfg.maxTransfers == t
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                    .clickable { viewModel.updateTransitConfig { it.copy(maxTransfers = t) } }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface)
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
