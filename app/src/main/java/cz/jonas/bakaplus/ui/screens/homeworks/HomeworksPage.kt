package cz.jonas.bakaplus.ui.screens.homeworks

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.components.ContextMenuAction
import cz.jonas.bakaplus.ui.components.ContextMenuState
import cz.jonas.bakaplus.ui.components.FastCard
import cz.jonas.bakaplus.ui.components.HomeworksSkeleton
import cz.jonas.bakaplus.ui.components.LocalWindowLayout
import cz.jonas.bakaplus.ui.components.StudentContextMenuSheet
import cz.jonas.bakaplus.ui.components.StudentSearchBar
import cz.jonas.bakaplus.ui.components.clearFocusOnTap
import cz.jonas.bakaplus.ui.components.SubNavItem
import cz.jonas.bakaplus.ui.components.SubNavPillBar
import cz.jonas.bakaplus.ui.components.matchesSearch
import cz.jonas.bakaplus.ui.navigation.blockPagerHorizontalDrag
import cz.jonas.bakaplus.ui.navigation.rememberSyncedPagerController
import cz.jonas.bakaplus.ui.theme.LocalEnableBlur
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.theme.LocalTopBarInset
import cz.jonas.bakaplus.ui.theme.rememberBlurBackdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.UiHomework
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private data class GroupedHomeworks(
    val dnes: List<UiHomework>,
    val zitra: List<UiHomework>,
    val pozdeji: List<UiHomework>,
    val hotovo: List<UiHomework>
) {
    val isEmpty: Boolean get() = dnes.isEmpty() && zitra.isEmpty() && pozdeji.isEmpty() && hotovo.isEmpty()
}

class HomeworksTabState {
    var query by mutableStateOf("")
    var contextMenuState by mutableStateOf<ContextMenuState?>(null)
    var headerHeightPx by mutableIntStateOf(0)
}

@Composable
fun rememberHomeworksTabState(): HomeworksTabState = remember { HomeworksTabState() }

private val HomeworksSubItems = listOf(
    SubNavItem("all", "Vše", Icons.AutoMirrored.Rounded.FormatListBulleted),
    SubNavItem("pending", "Čeká", Icons.Rounded.Schedule),
    SubNavItem("done", "Hotovo", Icons.Rounded.CheckCircle),
    SubNavItem("history", "Archiv", Icons.Rounded.CalendarMonth)
)

@Composable
fun HomeworksSubTabPage(
    mode: Int,
    state: HomeworksTabState,
    uiState: AppUiState,
    bottomPadding: PaddingValues,
    onToggleHomework: (UiHomework) -> Unit,
    onToast: (String, Boolean) -> Unit = { _, _ -> }
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val clipboard = LocalClipboardManager.current
    val windowLayout = LocalWindowLayout.current
    val density = LocalDensity.current
    val topBarInset = LocalTopBarInset.current
    val headerHeightDp = with(density) { state.headerHeightPx.toDp() }.let { if (it > 0.dp) it else topBarInset + 80.dp }
    val query = state.query
    val listState = rememberLazyListState()

    val openHomeworkContextMenu: (UiHomework, Boolean) -> Unit = { hw, isArchive ->
        haptic("medium")
        val actions = buildList {
            if (!hw.isLocked && !isArchive) {
                add(
                    ContextMenuAction(
                        label = if (hw.isDone) "Označit jako nesplněno" else "Označit jako splněno",
                        icon = if (hw.isDone) Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.CheckCircle,
                        primary = !hw.isDone,
                        onSelect = {
                            haptic("confirm")
                            onToggleHomework(hw)
                        }
                    )
                )
            }
            add(
                ContextMenuAction(
                    label = "Zkopírovat zadání úkolu",
                    icon = Icons.Rounded.ContentCopy,
                    onSelect = {
                        clipboard.setText(AnnotatedString("${hw.subject}: ${hw.plainText}"))
                        onToast("Zadání úkolu zkopírováno", false)
                    }
                )
            )
            if (hw.subject.isNotBlank()) {
                add(
                    ContextMenuAction(
                        label = "Filtrovat předmět ${hw.subject}",
                        icon = Icons.Rounded.FilterList,
                        onSelect = { state.query = hw.subject }
                    )
                )
            }
        }
        state.contextMenuState = ContextMenuState(
            title = hw.subject.ifBlank { "Domácí úkol" },
            subtitle = hw.deadlineLabel.ifBlank { hw.plainText },
            actions = actions
        )
    }

    val activeGroupsByMode = remember(uiState.activeHomeworks, query) {
        val dnes = mutableListOf<UiHomework>()
        val zitra = mutableListOf<UiHomework>()
        val pozdeji = mutableListOf<UiHomework>()
        val hotovo = mutableListOf<UiHomework>()

        for (hw in uiState.activeHomeworks) {
            if (!matchesSearch(query, hw.subject, hw.plainText)) continue
            if (hw.isDone) {
                hotovo.add(hw)
            } else {
                when (hw.deadlineDaysDelta) {
                    0L -> dnes.add(hw)
                    1L -> zitra.add(hw)
                    else -> pozdeji.add(hw)
                }
            }
        }
        arrayOf(
            GroupedHomeworks(dnes, zitra, pozdeji, hotovo),
            GroupedHomeworks(dnes, zitra, pozdeji, emptyList()),
            GroupedHomeworks(emptyList(), emptyList(), emptyList(), hotovo)
        )
    }

    val historyGroups = remember(uiState.historyHomeworks, query) {
        val filtered = if (query.isBlank()) uiState.historyHomeworks
        else uiState.historyHomeworks.filter {
            matchesSearch(query, it.subject, it.plainText)
        }
        filtered.groupBy { it.schoolYearTermLabel }.entries.toList()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clearFocusOnTap(),
        contentAlignment = if (windowLayout.isExpandedWidth) Alignment.TopCenter else Alignment.TopStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (windowLayout.isExpandedWidth) Modifier.widthIn(max = 760.dp) else Modifier)
        ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .overScrollVertical(),
                    overscrollEffect = null,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = headerHeightDp,
                        bottom = bottomPadding.calculateBottomPadding() + 86.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "hw_top_anchor", contentType = "hw_top_anchor") {
                        Spacer(Modifier.height(1.dp))
                    }
                    if (uiState.isLoading && uiState.activeHomeworks.isEmpty() && uiState.historyHomeworks.isEmpty()) {
                        item(key = "hw_skel", contentType = "hw_skel") {
                            HomeworksSkeleton()
                        }
                    } else if (mode != 3) {
                        val groupedTasks = activeGroupsByMode[mode]
                        if (groupedTasks.isEmpty) {
                            item(key = "hw_empty_$mode", contentType = "hw_empty") {
                                val isSearchEmpty = query.isNotBlank()
                                val isCleanDesk = !isSearchEmpty && (mode == 1 || mode == 0)
                                val iconTint = if (isCleanDesk) sem.positive else MiuixTheme.colorScheme.onSurfaceVariantSummary
                                val iconBg = if (isCleanDesk) sem.positive.copy(alpha = 0.14f) else MiuixTheme.colorScheme.surfaceContainerHigh
                                val iconBorder = if (isCleanDesk) sem.positive.copy(alpha = 0.30f) else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 48.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(iconBg, RoundedCornerShape(14.dp))
                                            .border(1.dp, iconBorder, RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSearchEmpty) Icons.Rounded.Search else Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Text(
                                        text = when {
                                            isSearchEmpty -> "Nenalezeny žádné úkoly"
                                            isCleanDesk -> "Máš čistý stůl!"
                                            else -> "Žádné dokončené úkoly"
                                        },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MiuixTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when {
                                            isSearchEmpty -> "Zkus upravit hledaný výraz"
                                            isCleanDesk -> "Žádné čekající domácí úkoly"
                                            else -> "Splněné úkoly se zobrazí tady"
                                        },
                                        fontSize = 12.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                        } else {
                            if (groupedTasks.dnes.isNotEmpty()) {
                                item(key = "hdr_dnes", contentType = "hw_hdr") {
                                    HomeworkSectionHeader("Dnes", Icons.Rounded.Bolt, Color(0xFFF97316))
                                }
                                items(groupedTasks.dnes, key = { "dnes_${it.id}" }, contentType = { "hw_item" }) { hw ->
                                    HomeworkItemCard(
                                        hw = hw,
                                        dimDone = false,
                                        onToggle = {
                                            haptic("confirm")
                                            onToggleHomework(it)
                                        },
                                        onLongClick = { openHomeworkContextMenu(hw, false) }
                                    )
                                }
                            }
                            if (groupedTasks.zitra.isNotEmpty()) {
                                item(key = "hdr_zitra", contentType = "hw_hdr") {
                                    HomeworkSectionHeader("Zítra", Icons.Rounded.DateRange, sem.accentBlue)
                                }
                                items(groupedTasks.zitra, key = { "zitra_${it.id}" }, contentType = { "hw_item" }) { hw ->
                                    HomeworkItemCard(
                                        hw = hw,
                                        dimDone = false,
                                        onToggle = {
                                            haptic("confirm")
                                            onToggleHomework(it)
                                        },
                                        onLongClick = { openHomeworkContextMenu(hw, false) }
                                    )
                                }
                            }
                            if (groupedTasks.pozdeji.isNotEmpty()) {
                                item(key = "hdr_pozdeji", contentType = "hw_hdr") {
                                    HomeworkSectionHeader("Později", Icons.Rounded.Event, Color(0xFFA855F7))
                                }
                                items(groupedTasks.pozdeji, key = { "pozdeji_${it.id}" }, contentType = { "hw_item" }) { hw ->
                                    HomeworkItemCard(
                                        hw = hw,
                                        dimDone = false,
                                        onToggle = {
                                            haptic("confirm")
                                            onToggleHomework(it)
                                        },
                                        onLongClick = { openHomeworkContextMenu(hw, false) }
                                    )
                                }
                            }
                            if (groupedTasks.hotovo.isNotEmpty()) {
                                item(key = "hdr_hotovo", contentType = "hw_hdr") {
                                    HomeworkSectionHeader("Nedávno dokončené", Icons.Rounded.CheckCircle, sem.positive)
                                }
                                items(groupedTasks.hotovo, key = { "hotovo_${it.id}" }, contentType = { "hw_item" }) { hw ->
                                    HomeworkItemCard(
                                        hw = hw,
                                        dimDone = true,
                                        onToggle = {
                                            haptic("confirm")
                                            onToggleHomework(it)
                                        },
                                        onLongClick = { openHomeworkContextMenu(hw, false) }
                                    )
                                }
                            }
                        }
                    } else {
                        if (historyGroups.isEmpty()) {
                            item(key = "hw_hist_empty", contentType = "hw_empty") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (query.isNotBlank()) "Nenalezeny žádné úkoly" else "Žádný archiv úkolů",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                        } else {
                            historyGroups.forEach { (termLabel, tasks) ->
                                item(key = "hist_hdr_$termLabel", contentType = "hw_hdr") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            Modifier
                                                .weight(1f)
                                                .height(1.dp)
                                                .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.2f))
                                        )
                                        Text(
                                            text = termLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                        Box(
                                            Modifier
                                                .weight(1f)
                                                .height(1.dp)
                                                .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.2f))
                                        )
                                    }
                                }
                                items(tasks, key = { "hist_${it.id}" }, contentType = { "hw_item" }) { hw ->
                                    HomeworkItemCard(
                                        hw = hw,
                                        dimDone = true,
                                        isArchive = true,
                                        onToggle = {},
                                        onLongClick = { openHomeworkContextMenu(hw, true) }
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
fun HomeworksTabChrome(
    state: HomeworksTabState,
    activeSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    uiState: AppUiState,
    bottomPadding: PaddingValues,
    blurBackdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop?,
    chromeModifier: Modifier = Modifier,
    isActiveSlot: Boolean = true
) {
    val sem = LocalStudentColors.current
    val windowLayout = LocalWindowLayout.current
    val topBarInset = LocalTopBarInset.current
    val query = state.query

    if (isActiveSlot) {
        LaunchedEffect(uiState.pendingDeepLink) {
            val link = uiState.pendingDeepLink ?: return@LaunchedEffect
            if (link.targetTab == "homeworks") {
                onSelectSubTab(1)
                if (!link.targetSubject.isNullOrBlank()) state.query = link.targetSubject
            }
        }
    }

    val activeGroupsByMode = remember(uiState.activeHomeworks, query) {
        val dnes = mutableListOf<UiHomework>()
        val zitra = mutableListOf<UiHomework>()
        val pozdeji = mutableListOf<UiHomework>()
        val hotovo = mutableListOf<UiHomework>()
        for (hw in uiState.activeHomeworks) {
            if (!matchesSearch(query, hw.subject, hw.plainText)) continue
            if (hw.isDone) hotovo.add(hw)
            else when (hw.deadlineDaysDelta) {
                0L -> dnes.add(hw)
                1L -> zitra.add(hw)
                else -> pozdeji.add(hw)
            }
        }
        arrayOf(
            GroupedHomeworks(dnes, zitra, pozdeji, hotovo),
            GroupedHomeworks(dnes, zitra, pozdeji, emptyList()),
            GroupedHomeworks(emptyList(), emptyList(), emptyList(), hotovo)
        )
    }
    val historyGroups = remember(uiState.historyHomeworks, query) {
        val filtered = if (query.isBlank()) uiState.historyHomeworks
        else uiState.historyHomeworks.filter { matchesSearch(query, it.subject, it.plainText) }
        filtered.groupBy { it.schoolYearTermLabel }.entries.toList()
    }
    val pendingHomeworks = uiState.activeHomeworks.filter { !it.isLocked && !it.isDone }
    val doneHomeworks = uiState.activeHomeworks.filter { !it.isLocked && it.isDone }
    val hwWord: (Int) -> String = { n ->
        when {
            n == 1 -> "úkol"
            n in 2..4 -> "úkoly"
            else -> "úkolů"
        }
    }
    val currentMode = activeSubTab.coerceIn(0, 3)
    val archiveCount = remember(historyGroups) { historyGroups.sumOf { it.value.size } }
    val allVisibleCount = remember(activeGroupsByMode) {
        val g = activeGroupsByMode[0]
        g.dnes.size + g.zitra.size + g.pozdeji.size + g.hotovo.size
    }
    val hwSummaryText = when {
        query.isNotBlank() -> {
            val shown = when (currentMode) {
                3 -> archiveCount
                0 -> allVisibleCount
                else -> activeGroupsByMode[currentMode].let { it.dnes.size + it.zitra.size + it.pozdeji.size + it.hotovo.size }
            }
            "Nalezeno $shown ${hwWord(shown)}"
        }
        currentMode == 0 -> "Celkem ${uiState.activeHomeworks.size} ${hwWord(uiState.activeHomeworks.size)} · ${doneHomeworks.size} hotovo"
        currentMode == 1 -> if (pendingHomeworks.isEmpty()) "Vše hotovo" else "Čeká ${pendingHomeworks.size} ${hwWord(pendingHomeworks.size)}"
        currentMode == 2 -> "Hotovo ${doneHomeworks.size} ${hwWord(doneHomeworks.size)}"
        else -> "V archivu $archiveCount ${hwWord(archiveCount)}"
    }
    val headerBlurModifier = if (blurBackdrop != null) {
        Modifier.textureBlur(
            backdrop = blurBackdrop,
            shape = RectangleShape,
            colors = BlurColors(
                listOf(BlendColorEntry(MiuixTheme.colorScheme.surface.copy(alpha = 0.72f)))
            )
        )
    } else Modifier
    val headerBgColor = if (blurBackdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface

    Box(
        modifier = chromeModifier.fillMaxSize(),
        contentAlignment = if (windowLayout.isExpandedWidth) Alignment.TopCenter else Alignment.TopStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (windowLayout.isExpandedWidth) Modifier.widthIn(max = 760.dp) else Modifier)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { state.headerHeightPx = it.height }
                    .then(headerBlurModifier)
                    .background(headerBgColor)
                    .blockPagerHorizontalDrag()
                    .padding(top = topBarInset)
            ) {
                StudentSearchBar(
                    query = query,
                    onQueryChange = { state.query = it },
                    placeholder = "Hledat v úkolech…",
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 0.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = hwSummaryText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    if (pendingHomeworks.isNotEmpty() && currentMode != 1) {
                        Text(
                            text = "${pendingHomeworks.size} čeká",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = sem.accentBlue,
                            modifier = Modifier
                                .background(sem.accentBlue.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        SubNavPillBar(
            items = HomeworksSubItems,
            selectedIndex = currentMode,
            onSelect = onSelectSubTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding.calculateBottomPadding() + 10.dp)
        )
    }

    if (isActiveSlot) {
        StudentContextMenuSheet(
            state = state.contextMenuState,
            onDismiss = { state.contextMenuState = null }
        )
    }
}

@Composable
fun HomeworksPage(
    uiState: AppUiState,
    bottomPadding: PaddingValues,
    onToggleHomework: (UiHomework) -> Unit,
    onSetAllDone: (Boolean) -> Unit = {},
    onToast: (String, Boolean) -> Unit = { _, _ -> },
    mainPageIndex: Int = 2
) {
    val state = rememberHomeworksTabState()
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 4 })
    val subPagerCtrl = rememberSyncedPagerController(pagerState)
    val enableBlur = LocalEnableBlur.current
    val headerBackdrop = rememberBlurBackdrop(enableBlur)

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = true,
            flingBehavior = PagerDefaults.flingBehavior(state = pagerState, snapPositionalThreshold = 0.30f),
            beyondViewportPageCount = 1,
            key = { it },
            modifier = Modifier
                .fillMaxSize()
                .then(if (headerBackdrop != null) Modifier.layerBackdrop(headerBackdrop) else Modifier)
        ) { mode ->
            HomeworksSubTabPage(
                mode = mode,
                state = state,
                uiState = uiState,
                bottomPadding = bottomPadding,
                onToggleHomework = onToggleHomework,
                onToast = onToast
            )
        }
        HomeworksTabChrome(
            state = state,
            activeSubTab = subPagerCtrl.selectedPage,
            onSelectSubTab = { target -> subPagerCtrl.animateToPage(target) },
            uiState = uiState,
            bottomPadding = bottomPadding,
            blurBackdrop = headerBackdrop
        )
    }
}

@Composable
private fun HomeworkSectionHeader(
    title: String,
    icon: ImageVector,
    tint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@Composable
private fun HomeworkItemCard(
    hw: UiHomework,
    dimDone: Boolean,
    isArchive: Boolean = false,
    onToggle: (UiHomework) -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val sem = LocalStudentColors.current
    FastCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (dimDone) Modifier.alpha(0.78f) else Modifier),
        onClick = if (!hw.isLocked && !isArchive) ({ onToggle(hw) }) else null,
        onLongClick = onLongClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            val circleColor = when {
                hw.isDone -> sem.positive
                isArchive -> sem.danger
                else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
            }
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
                    .background(if (hw.isDone || isArchive) circleColor.copy(alpha = 0.16f) else Color.Transparent, CircleShape)
                    .border(2.dp, circleColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                when {
                    hw.isDone -> Text("✓", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = sem.positive)
                    isArchive -> Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = sem.danger,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = hw.subject.ifBlank { "Úkol" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (hw.isDone && !isArchive) TextDecoration.LineThrough else TextDecoration.None,
                        color = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    val dateText = if (isArchive) hw.formattedDate else hw.deadlineLabel
                    if (dateText.isNotBlank()) {
                        Text(
                            text = dateText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                isArchive -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                                hw.isDone -> sem.positive
                                hw.deadlineDaysDelta <= 0 -> sem.danger
                                hw.deadlineDaysDelta == 1L -> sem.warning
                                else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                            }
                        )
                    }
                }
                Text(
                    text = hw.plainText,
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
    }
}
