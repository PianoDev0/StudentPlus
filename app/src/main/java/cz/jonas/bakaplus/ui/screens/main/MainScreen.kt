package cz.jonas.bakaplus.ui.screens.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.components.ContextMenuAction
import cz.jonas.bakaplus.ui.components.ContextMenuState
import cz.jonas.bakaplus.ui.components.LocalWindowLayout
import cz.jonas.bakaplus.ui.components.StudentContextMenuSheet
import androidx.compose.runtime.mutableStateMapOf
import cz.jonas.bakaplus.ui.navigation.EnforcePagerSnap
import cz.jonas.bakaplus.ui.navigation.LocalMainPagerState
import cz.jonas.bakaplus.ui.navigation.NavPageEntry
import cz.jonas.bakaplus.ui.navigation.rememberMainPagerState
import cz.jonas.bakaplus.ui.navigation.rememberStagedBeyondPageCount
import cz.jonas.bakaplus.ui.navigation.trackActiveTouches
import cz.jonas.bakaplus.ui.screens.chat.QeroChatScreen
import cz.jonas.bakaplus.ui.screens.homeworks.HomeworksPage
import cz.jonas.bakaplus.ui.screens.homeworks.HomeworksSubTabPage
import cz.jonas.bakaplus.ui.screens.homeworks.HomeworksTabChrome
import cz.jonas.bakaplus.ui.screens.homeworks.rememberHomeworksTabState
import cz.jonas.bakaplus.ui.screens.marks.MarksPage
import cz.jonas.bakaplus.ui.screens.marks.MarksSubTabPage
import cz.jonas.bakaplus.ui.screens.marks.MarksTabChrome
import cz.jonas.bakaplus.ui.screens.marks.rememberMarksTabState
import cz.jonas.bakaplus.ui.screens.menu.AbsenceScreen
import cz.jonas.bakaplus.ui.screens.menu.AbsenceSubTabPage
import cz.jonas.bakaplus.ui.screens.menu.AbsenceTabChrome
import cz.jonas.bakaplus.ui.screens.menu.BottomNavEditorSheet
import cz.jonas.bakaplus.ui.screens.menu.HistoryScreen
import cz.jonas.bakaplus.ui.screens.menu.KomensScreen
import cz.jonas.bakaplus.ui.screens.menu.KomensSubTabPage
import cz.jonas.bakaplus.ui.screens.menu.KomensTabChrome
import cz.jonas.bakaplus.ui.screens.menu.MeasuresScreen
import cz.jonas.bakaplus.ui.screens.menu.MenuPage
import cz.jonas.bakaplus.ui.screens.menu.OmluvenkyScreen
import cz.jonas.bakaplus.ui.screens.menu.OmluvenkySubTabPage
import cz.jonas.bakaplus.ui.screens.menu.OmluvenkyTabChrome
import cz.jonas.bakaplus.ui.screens.menu.SettingsScreen
import cz.jonas.bakaplus.ui.screens.menu.StravaScreen
import cz.jonas.bakaplus.ui.screens.menu.TransitScreen
import cz.jonas.bakaplus.ui.screens.menu.TransitSubTabPage
import cz.jonas.bakaplus.ui.screens.menu.TransitTabChrome
import cz.jonas.bakaplus.ui.screens.menu.rememberAbsenceTabState
import cz.jonas.bakaplus.ui.screens.menu.rememberKomensTabState
import cz.jonas.bakaplus.ui.screens.menu.rememberOmluvenkyTabState
import cz.jonas.bakaplus.ui.screens.menu.rememberTransitTabState
import cz.jonas.bakaplus.ui.screens.timetable.TimetablePage
import cz.jonas.bakaplus.ui.theme.LocalEnableBlur
import cz.jonas.bakaplus.ui.theme.LocalPageBackdrop
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.theme.LocalTopBarInset
import cz.jonas.bakaplus.ui.theme.rememberBlurBackdrop
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
import cz.jonas.bakaplus.ui.viewmodel.MenuSection
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import kotlin.math.abs

private enum class NavSlot(val id: String, val label: String, val icon: ImageVector) {
    TIMETABLE("dashboard", "Přehled", Icons.Rounded.Home),
    MARKS("marks", "Známky", Icons.Rounded.School),
    HOMEWORKS("homeworks", "Úkoly", Icons.Rounded.Checklist),
    KOMENS("komens", "Komens", Icons.Rounded.Email),
    STRAVA("strava", "Jídelna", Icons.Rounded.Restaurant),
    TRANSIT("transit", "Spoje", Icons.Rounded.DirectionsBus),
    ABSENCE("absence", "Absence", Icons.Rounded.EventBusy),
    HISTORY("history", "Učivo", Icons.Rounded.History),
    MEASURES("measures", "Opatření", Icons.Rounded.Star),
    OMLUVENKY("omluvenky", "Omluvenky", Icons.Rounded.EditNote),
    CHAT("chat", "Chat", Icons.AutoMirrored.Rounded.Chat),
    MENU("menu", "Menu", Icons.Rounded.Menu);

    fun subTabCount(): Int = when (this) {
        MARKS -> 3
        HOMEWORKS -> 4
        KOMENS -> 3
        ABSENCE -> 2
        OMLUVENKY -> 2
        TRANSIT -> 2
        else -> 1
    }
}

@Composable
fun MainScreen(
    initialPage: Int,
    uiState: AppUiState,
    viewModel: AppViewModel
) {
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberBlurBackdrop(enableBlur)
    val windowLayout = LocalWindowLayout.current
    val haptic = LocalHaptic.current
    val qeroState by viewModel.qeroState.collectAsStateWithLifecycle()

    val visibleSlots = remember(uiState.bottomNavOrder, uiState.isGuest, uiState.canExcuse) {
        val byId = NavSlot.entries.associateBy { it.id }
        uiState.bottomNavOrder
            .mapNotNull { byId[it] }
            .filter { slot ->
                when (slot) {
                    NavSlot.CHAT, NavSlot.TRANSIT -> !uiState.isGuest
                    NavSlot.OMLUVENKY -> uiState.canExcuse
                    else -> true
                }
            }
            .ifEmpty {
                listOf(NavSlot.TIMETABLE, NavSlot.MARKS, NavSlot.HOMEWORKS, NavSlot.MENU)
            }
    }
    val slotsKey = remember(visibleSlots) { visibleSlots.joinToString(",") { it.id } }
    var showBottomNavEditor by remember { mutableStateOf(false) }
    var topBarMenuState by remember { mutableStateOf<ContextMenuState?>(null) }
    val clipboard = LocalClipboardManager.current
    var syncedSlotsKey by remember { mutableStateOf(slotsKey) }
    val latestSlotsKey by rememberUpdatedState(slotsKey)

    val navPages = remember(visibleSlots) {
        visibleSlots.flatMap { slot ->
            (0 until slot.subTabCount()).map { sub -> NavPageEntry(slot.id, sub) }
        }
    }
    val slotRanges = remember(navPages) {
        navPages.withIndex()
            .groupBy({ it.value.slotId }, { it.index })
            .mapValues { (_, idxs) -> idxs.min()..idxs.max() }
    }
    val slotById = remember { NavSlot.entries.associateBy { it.id } }
    val lastSubTabBySlot = remember { mutableStateMapOf<String, Int>() }
    val defaultSubTabFor: (NavSlot) -> Int = { slot ->
        when (slot) {
            NavSlot.MARKS -> if (uiState.defaultMarksView == "recent") 1 else 0
            NavSlot.HOMEWORKS -> 1
            NavSlot.TRANSIT -> if (uiState.openTransitOnSettings) 1 else 0
            else -> 0
        }
    }
    val pageIndexFor: (NavSlot, Int?) -> Int = { slot, explicitSub ->
        val maxSub = (slot.subTabCount() - 1).coerceAtLeast(0)
        val wantedSub = (explicitSub ?: lastSubTabBySlot[slot.id] ?: defaultSubTabFor(slot)).coerceIn(0, maxSub)
        navPages.indexOfFirst { it.slotId == slot.id && it.subTab == wantedSub }
            .takeIf { it >= 0 }
            ?: navPages.indexOfFirst { it.slotId == slot.id }.coerceAtLeast(0)
    }

    val defaultSlot = remember(visibleSlots, uiState.defaultTabId) {
        visibleSlots.firstOrNull { it.id == uiState.defaultTabId } ?: visibleSlots.first()
    }
    val initialDesiredTabId = remember { viewModel.currentMainTabId() }
    val safeInitial = remember {
        if (uiState.activeMenuSection != MenuSection.MAIN) {
            pageIndexFor(NavSlot.MENU, 0)
        } else {
            val initSlot = visibleSlots.firstOrNull { it.id == initialDesiredTabId } ?: visibleSlots.first()
            pageIndexFor(initSlot, defaultSubTabFor(initSlot))
        }
    }
    var pendingInitialTabId by remember {
        mutableStateOf(
            if (uiState.activeMenuSection == MenuSection.MAIN && visibleSlots.none { it.id == initialDesiredTabId }) {
                initialDesiredTabId
            } else null
        )
    }
    val pagerState = rememberPagerState(
        initialPage = safeInitial,
        pageCount = { navPages.size }
    )
    val mainPagerState = rememberMainPagerState(pagerState = pagerState)
    var activeSlotId by remember { mutableStateOf(navPages.getOrNull(safeInitial)?.slotId ?: NavSlot.TIMETABLE.id) }
    var activeTouchCount by remember { mutableIntStateOf(0) }
    var isTouchingTimetable by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var programmaticMenuTarget by remember { mutableStateOf(false) }

    // Shared per-slot state holders for the unified flat pager (so SubNavPillBar, search headers
    // and bottom sheets remain stationary while swiping between sub-tabs).
    val marksTabState = rememberMarksTabState()
    val homeworksTabState = rememberHomeworksTabState()
    val komensTabState = rememberKomensTabState()
    val absenceTabState = rememberAbsenceTabState()
    val omluvenkyTabState = rememberOmluvenkyTabState()
    val transitTabState = rememberTransitTabState()

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { inProgress ->
                if (inProgress) {
                    mainPagerState.markUserScrollStarted()
                }
            }
    }
    EnforcePagerSnap(pagerState = pagerState, isPointerDown = { activeTouchCount > 0 })

    val latestNavPages by rememberUpdatedState(navPages)
    val latestVisibleSlots by rememberUpdatedState(visibleSlots)
    val currentMenuSection by rememberUpdatedState(uiState.activeMenuSection)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val entry = latestNavPages.getOrNull(page)
                val slot = entry?.let { slotById[it.slotId] }
                if (entry != null && slot != null && latestSlotsKey == syncedSlotsKey && pendingInitialTabId == null) {
                    lastSubTabBySlot[slot.id] = entry.subTab
                    activeSlotId = slot.id
                    viewModel.recordActiveTabId(slot.id)
                    viewModel.onNavSlotVisited(slot.id)
                }
                val activeDeepTab = viewModel.uiState.value.pendingDeepLink?.targetTab
                val deepLinkTargetsMenu = activeDeepTab != null &&
                    activeDeepTab != "dashboard" &&
                    latestVisibleSlots.none { it.id == activeDeepTab }
                if (slot == NavSlot.MENU) {
                    programmaticMenuTarget = false
                } else if (slot != null &&
                    latestSlotsKey == syncedSlotsKey &&
                    !programmaticMenuTarget &&
                    !deepLinkTargetsMenu &&
                    currentMenuSection != MenuSection.MAIN
                ) {
                    viewModel.closeMenuSection()
                }
            }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { mainPagerState.syncPage() }
    }
    val pendingTabNav by viewModel.pendingTabNav.collectAsStateWithLifecycle()
    LaunchedEffect(pendingTabNav, slotsKey) {
        val req = pendingTabNav ?: return@LaunchedEffect
        val slot = visibleSlots.firstOrNull { it.id == req.tabId }
        viewModel.consumeTabNavRequest(req.seq)
        if (slot != null) {
            pendingInitialTabId = null
            activeSlotId = slot.id
            if (slot == NavSlot.MENU && viewModel.uiState.value.activeMenuSection != MenuSection.MAIN) {
                programmaticMenuTarget = true
            } else if (slot != NavSlot.MENU) {
                programmaticMenuTarget = false
                if (viewModel.uiState.value.activeMenuSection != MenuSection.MAIN) {
                    viewModel.closeMenuSection()
                }
            }
            mainPagerState.animateToPage(pageIndexFor(slot, null))
        }
    }
    LaunchedEffect(slotsKey) {
        if (viewModel.pendingTabNav.value != null) {
            syncedSlotsKey = slotsKey
            return@LaunchedEffect
        }
        val pendingInit = pendingInitialTabId
        if (pendingInit != null) {
            val initSlot = visibleSlots.firstOrNull { it.id == pendingInit }
            if (initSlot != null) {
                pendingInitialTabId = null
                activeSlotId = pendingInit
                val initPage = pageIndexFor(initSlot, defaultSubTabFor(initSlot))
                if (pagerState.currentPage != initPage || mainPagerState.selectedPage != initPage) {
                    mainPagerState.snapToPage(initPage)
                }
                syncedSlotsKey = slotsKey
                return@LaunchedEffect
            }
        }
        val desiredId = if (currentMenuSection != MenuSection.MAIN) NavSlot.MENU.id else activeSlotId
        val targetSlot = visibleSlots.firstOrNull { it.id == desiredId } ?: visibleSlots.first()
        if (currentMenuSection != MenuSection.MAIN) {
            programmaticMenuTarget = true
        }
        activeSlotId = targetSlot.id
        val targetPage = pageIndexFor(targetSlot, null)
        if (pagerState.currentPage != targetPage || mainPagerState.selectedPage != targetPage) {
            mainPagerState.snapToPage(targetPage)
        }
        syncedSlotsKey = slotsKey
    }

        val density = LocalDensity.current
        val baseFling = PagerDefaults.flingBehavior(
            state = pagerState,
            pagerSnapDistance = PagerSnapDistance.atMost(1),
            snapPositionalThreshold = 0.25f,
            snapAnimationSpec = PagerNavigationSpringSpec
        )
        val beyondPageCount = rememberStagedBeyondPageCount(
            maxBeyond = (navPages.size - 1).coerceAtLeast(2),
            stepDelayMs = 110L,
            paused = mainPagerState.isNavigating || pagerState.isScrollInProgress
        )
        mainPagerState.precomposedBeyondCount = beyondPageCount
        val minDeliberateVelocityPx = remember(density) { with(density) { 140.dp.toPx() } }
        val deliberateFling = remember(baseFling, pagerState, minDeliberateVelocityPx) {
            object : TargetedFlingBehavior {
                override suspend fun ScrollScope.performFling(
                    initialVelocity: Float,
                    onRemainingDistanceUpdated: (Float) -> Unit
                ): Float {
                    val frac = abs(pagerState.currentPageOffsetFraction)
                    val effectiveVel = if (abs(initialVelocity) < minDeliberateVelocityPx && frac < 0.18f) {
                        0f
                    } else {
                        initialVelocity
                    }
                    return with(baseFling) {
                        performFling(effectiveVel, onRemainingDistanceUpdated)
                    }
                }
            }
        }

        val activeEntry = navPages.getOrElse(mainPagerState.selectedPage) { NavPageEntry(NavSlot.TIMETABLE.id, 0) }
        val activeSlot = if (uiState.activeMenuSection != MenuSection.MAIN) {
            NavSlot.MENU
        } else {
            slotById[activeEntry.slotId] ?: NavSlot.TIMETABLE
        }
        val selectedMainSlotIdx = visibleSlots.indexOf(activeSlot).coerceAtLeast(0)
        val isInMenuSubview = activeSlot == NavSlot.MENU && uiState.activeMenuSection != MenuSection.MAIN
        val isQeroTabActive = (activeSlot == NavSlot.CHAT || (isInMenuSubview && uiState.activeMenuSection == MenuSection.CHAT)) &&
            qeroState.isAuthenticated
        val isInChatThread = isQeroTabActive && qeroState.activeChatId != null
        val isFullscreenChatThread = !windowLayout.isExpandedWidth && isInChatThread
        val hideMainTopBar = isFullscreenChatThread || (!windowLayout.isExpandedWidth && isQeroTabActive)
        val isAnyRefreshing = uiState.isRefreshing || uiState.isTimetableLoading || uiState.stravaLoading ||
            uiState.historyLoading || uiState.transitLoading || uiState.isAbsenceDetailsLoading ||
            ((activeSlot == NavSlot.CHAT || (isInMenuSubview && uiState.activeMenuSection == MenuSection.CHAT)) && qeroState.refreshing)

        val defaultPage = pageIndexFor(defaultSlot, null)
        BackHandler(enabled = isInMenuSubview || mainPagerState.selectedPage != defaultPage) {
            if (isInMenuSubview) {
                viewModel.closeMenuSection()
            } else {
                mainPagerState.animateToPage(defaultPage)
            }
        }

        val openMenuSectionFromAnywhere: (MenuSection) -> Unit = { section ->
            programmaticMenuTarget = true
            viewModel.openMenuSection(section)
            val menuPage = pageIndexFor(NavSlot.MENU, 0)
            if (mainPagerState.selectedPage != menuPage) {
                mainPagerState.animateToPage(menuPage)
            }
        }

        val openSectionOrTab: (MenuSection) -> Unit = { section ->
            val targetSlot = visibleSlots.firstOrNull { it.id == section.key }
            if (targetSlot != null) {
                programmaticMenuTarget = false
                viewModel.closeMenuSection()
                viewModel.ensureMenuSectionLoaded(section)
                val targetPage = pageIndexFor(targetSlot, null)
                if (mainPagerState.selectedPage != targetPage) {
                    mainPagerState.animateToPage(targetPage)
                }
            } else {
                openMenuSectionFromAnywhere(section)
            }
        }

        val onSelectNavIndex: (Int) -> Unit = { idx ->
            pendingInitialTabId = null
            val tapped = visibleSlots.getOrNull(idx)
            if (tapped != null && (tapped != activeSlot || (tapped == NavSlot.MENU && isInMenuSubview))) {
                haptic("tick")
            }
            programmaticMenuTarget = false
            if (tapped == NavSlot.MENU || uiState.activeMenuSection != MenuSection.MAIN) {
                viewModel.closeMenuSection()
            }
            if (tapped != null) {
                val targetPage = pageIndexFor(tapped, null)
                if (targetPage != mainPagerState.selectedPage) {
                    mainPagerState.animateToPage(targetPage)
                }
            }
        }

        val onSelectSubTab: (NavSlot, Int) -> Unit = { slot, subTab ->
            val maxSub = (slot.subTabCount() - 1).coerceAtLeast(0)
            val clamped = subTab.coerceIn(0, maxSub)
            lastSubTabBySlot[slot.id] = clamped
            val targetPage = pageIndexFor(slot, clamped)
            if (targetPage != mainPagerState.selectedPage) {
                mainPagerState.animateToPage(targetPage)
            }
        }

        val topBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 56.dp
        val renderMainTopBar: @Composable () -> Unit = {
                        val barTitle = if (isInMenuSubview) uiState.activeMenuSection.title else activeSlot.label
                        val spinAngleState = if (isAnyRefreshing) {
                            val inf = rememberInfiniteTransition(label = "refresh_spin")
                            inf.animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 800, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "refresh_angle"
                            )
                        } else null
                        val spinAngleProvider = remember(spinAngleState) {
                            { spinAngleState?.value ?: 0f }
                        }
                        val topBarName = if (uiState.isGuest) {
                            uiState.studentDisplayName
                        } else {
                            uiState.centralUser?.displayName?.trim()?.takeIf { it.isNotEmpty() }
                                ?: uiState.centralUser?.username?.trim()?.takeIf { it.isNotEmpty() }
                                ?: uiState.studentDisplayName
                        }
                        val effectiveSectionId = if (isInMenuSubview) uiState.activeMenuSection.key else activeSlot.id
                        val hasSchoolLink = uiState.isGuest || uiState.linkedAccounts.isNotEmpty()
                        val onOpenOverflow: (() -> Unit)? = when {
                            !hasSchoolLink -> null
                            effectiveSectionId == "homeworks" -> {
                                {
                                    haptic("tick")
                                    val pending = uiState.activeHomeworks.filter { !it.isLocked && !it.isDone }
                                    val done = uiState.activeHomeworks.filter { !it.isLocked && it.isDone }
                                    val actions = buildList {
                                        if (pending.isNotEmpty()) {
                                            add(
                                                ContextMenuAction(
                                                    label = "Označit vše jako hotové (${pending.size})",
                                                    icon = Icons.Rounded.DoneAll,
                                                    primary = true,
                                                    onSelect = {
                                                        haptic("confirm")
                                                        viewModel.setAllActiveHomeworksDone(true)
                                                    }
                                                )
                                            )
                                        }
                                        if (done.isNotEmpty()) {
                                            add(
                                                ContextMenuAction(
                                                    label = "Označit vše jako nehotové (${done.size})",
                                                    icon = Icons.Rounded.RadioButtonUnchecked,
                                                    onSelect = {
                                                        haptic("tick")
                                                        viewModel.setAllActiveHomeworksDone(false)
                                                    }
                                                )
                                            )
                                        }
                                        if (pending.isNotEmpty()) {
                                            add(
                                                ContextMenuAction(
                                                    label = "Zkopírovat čekající úkoly",
                                                    icon = Icons.Rounded.ContentCopy,
                                                    onSelect = {
                                                        val text = pending.joinToString("\n") {
                                                            "• ${it.subject}: ${it.plainText}"
                                                        }
                                                        clipboard.setText(AnnotatedString(text))
                                                        viewModel.notifyToast("Seznam úkolů zkopírován")
                                                    }
                                                )
                                            )
                                        }
                                    }
                                    if (actions.isEmpty()) {
                                        viewModel.notifyToast("Žádné aktivní úkoly k hromadné akci")
                                    } else {
                                        topBarMenuState = ContextMenuState(
                                            title = "Akce úkolů",
                                            subtitle = "Aktuální školní rok",
                                            actions = actions
                                        )
                                    }
                                }
                            }
                            effectiveSectionId == "komens" -> {
                                {
                                    haptic("tick")
                                    val unread = uiState.receivedMessages.count { it.raw.unread }
                                    val unconfirmed = uiState.receivedMessages.count { it.raw.canConfirm && !it.raw.confirmed }
                                    val actions = buildList {
                                        if (unread > 0) {
                                            add(
                                                ContextMenuAction(
                                                    label = "Označit vše jako přečtené ($unread)",
                                                    icon = Icons.Rounded.MarkEmailRead,
                                                    primary = true,
                                                    onSelect = {
                                                        haptic("confirm")
                                                        viewModel.markAllKomensRead()
                                                    }
                                                )
                                            )
                                        }
                                        if (unconfirmed > 0) {
                                            add(
                                                ContextMenuAction(
                                                    label = "Potvrdit všechny zprávy ($unconfirmed)",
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
                                    topBarMenuState = ContextMenuState(
                                        title = "Akce Komens",
                                        subtitle = "Přijaté zprávy",
                                        actions = actions
                                    )
                                }
                            }
                            else -> null
                        }
                        MainTopBar(
                            title = barTitle,
                            isInMenuSubview = isInMenuSubview,
                            studentDisplayName = topBarName,
                            blurName = uiState.blurName,
                            customDisplayName = uiState.customDisplayName,
                            isGuest = uiState.isGuest,
                            isAnyRefreshing = isAnyRefreshing,
                            spinAngle = spinAngleProvider,
                            blurBackdrop = blurBackdrop,
                            onBack = {
                                haptic("tick")
                                viewModel.closeMenuSection()
                            },
                            onOpenAccountSwitcher = {
                                haptic("tick")
                                viewModel.openAccountSwitcher()
                            },
                            onOpenOverflow = onOpenOverflow,
                            onRefresh = {
                                haptic("tick")
                                when {
                                    activeSlot == NavSlot.CHAT || (isInMenuSubview && uiState.activeMenuSection == MenuSection.CHAT) ->
                                        viewModel.qeroManager.refreshAll(showFeedback = true)
                                    activeSlot == NavSlot.STRAVA || (isInMenuSubview && uiState.activeMenuSection == MenuSection.STRAVA) ->
                                        viewModel.loadStravaMenu(showFeedback = true)
                                    activeSlot == NavSlot.HISTORY || (isInMenuSubview && uiState.activeMenuSection == MenuSection.HISTORY) ->
                                        viewModel.loadHistory(showFeedback = true)
                                    activeSlot == NavSlot.TRANSIT || (isInMenuSubview && uiState.activeMenuSection == MenuSection.TRANSIT) ->
                                        viewModel.loadTransitConnections(showFeedback = true)
                                    activeSlot == NavSlot.ABSENCE || (isInMenuSubview && uiState.activeMenuSection == MenuSection.ABSENCE) ->
                                        viewModel.loadAbsenceDetails(showFeedback = true)
                                    else -> viewModel.refreshAll(silent = false, showFeedback = true)
                                }
                            }
                        )
        }

        CompositionLocalProvider(
            LocalMainPagerState provides mainPagerState,
            LocalTopBarInset provides topBarInset
        ) {
            Scaffold(
                topBar = {},
                bottomBar = {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isFullscreenChatThread && !windowLayout.isExpandedWidth,
                        enter = androidx.compose.animation.slideInVertically(
                            animationSpec = tween(durationMillis = 220, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                            initialOffsetY = { it }
                        ) + androidx.compose.animation.fadeIn(animationSpec = tween(durationMillis = 180)),
                        exit = androidx.compose.animation.slideOutVertically(
                            animationSpec = tween(durationMillis = 180, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                            targetOffsetY = { it }
                        ) + androidx.compose.animation.fadeOut(animationSpec = tween(durationMillis = 140))
                    ) {
                        MainBottomBar(
                            slots = visibleSlots,
                            selectedPage = selectedMainSlotIdx,
                            onSelectPage = onSelectNavIndex,
                            pendingHomeworkCount = uiState.pendingHomeworkCount,
                            unreadMessagesCount = uiState.unreadMessagesCount,
                            unreadChatCount = qeroState.unreadTotal + qeroState.incomingCount,
                            blurBackdrop = blurBackdrop
                        )
                    }
                }
            ) { innerPadding ->
                val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val contentBottomPad = if (windowLayout.isExpandedWidth) {
                    PaddingValues(bottom = navBottomInset)
                } else {
                    PaddingValues(bottom = innerPadding.calculateBottomPadding())
                }
                Box(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (windowLayout.isExpandedWidth) {
                        MainNavigationRail(
                            slots = visibleSlots,
                            selectedPage = selectedMainSlotIdx,
                            onSelectPage = onSelectNavIndex,
                            pendingHomeworkCount = uiState.pendingHomeworkCount,
                            unreadMessagesCount = uiState.unreadMessagesCount,
                            unreadChatCount = qeroState.unreadTotal + qeroState.incomingCount,
                            topPadding = topBarInset
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clipToBounds()
                    ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .trackActiveTouches { delta ->
                                activeTouchCount = (activeTouchCount + delta).coerceAtLeast(0)
                                if (delta > 0) {
                                    mainPagerState.markUserScrollStarted()
                                }
                            }
                            .then(if (blurBackdrop != null) Modifier.layerBackdrop(blurBackdrop) else Modifier)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = !isInMenuSubview &&
                                !isFullscreenChatThread &&
                                (!isTouchingTimetable || pagerState.isScrollInProgress),
                            overscrollEffect = null,
                            flingBehavior = deliberateFling,
                            key = { page -> navPages.getOrNull(page)?.key ?: page },
                            modifier = Modifier.fillMaxSize(),
                            beyondViewportPageCount = beyondPageCount
                        ) { page ->
                            val entry = navPages.getOrNull(page) ?: return@HorizontalPager
                            val slot = slotById[entry.slotId] ?: return@HorizontalPager
                            val needsSchoolLink = uiState.isBootstrapped &&
                                !uiState.isLoading &&
                                !uiState.isGuest &&
                                uiState.linkedAccounts.isEmpty()
                            Box(modifier = Modifier.fillMaxSize()) {
                                when (slot) {
                                    NavSlot.TIMETABLE -> if (needsSchoolLink) {
                                        UnlinkedSchoolOnboarding(
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad,
                                            onLinkSchool = viewModel::openSchoolLinkSheet,
                                            onOpenStrava = { openSectionOrTab(MenuSection.STRAVA) }
                                        )
                                    } else {
                                        TimetablePage(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            bottomPadding = contentBottomPad,
                                            onLoadWeek = { offset, permanent -> viewModel.loadTimetableWeek(offset, permanent) },
                                            onTimetableTouchChanged = { touching -> isTouchingTimetable = touching },
                                            onOpenMarksTab = { openSectionOrTab(MenuSection.MARKS) },
                                            onOpenSubjectMarks = { subj -> viewModel.openMarksForSubject(subj) },
                                            onOpenHomeworksTab = { openSectionOrTab(MenuSection.HOMEWORKS) },
                                            onOpenTransit = { openSectionOrTab(MenuSection.TRANSIT) },
                                            onOpenKomens = { openSectionOrTab(MenuSection.KOMENS) },
                                            onOpenStrava = { openSectionOrTab(MenuSection.STRAVA) },
                                            onTogglePrivacyBlur = viewModel::togglePrivacyBlurPeek,
                                            onToast = viewModel::notifyToast
                                        )
                                    }
                                    NavSlot.MARKS -> if (needsSchoolLink) {
                                        UnlinkedSchoolOnboarding(
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad,
                                            onLinkSchool = viewModel::openSchoolLinkSheet,
                                            onOpenStrava = { openSectionOrTab(MenuSection.STRAVA) }
                                        )
                                    } else {
                                        MarksSubTabPage(
                                            mode = entry.subTab,
                                            state = marksTabState,
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad,
                                            onToggleExcludeMark = viewModel::toggleExcludeMark,
                                            onAddSimulatedMark = viewModel::addSimulatedMark,
                                            onRemoveSimulatedMark = viewModel::removeSimulatedMark,
                                            onResetSimulation = viewModel::resetSubjectSimulation,
                                            onSetCustomWeight = viewModel::setCustomMarkWeight,
                                            onTogglePrivacyBlur = viewModel::togglePrivacyBlurPeek,
                                            onToast = viewModel::notifyToast
                                        )
                                    }
                                    NavSlot.HOMEWORKS -> if (needsSchoolLink) {
                                        UnlinkedSchoolOnboarding(
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad,
                                            onLinkSchool = viewModel::openSchoolLinkSheet,
                                            onOpenStrava = { openSectionOrTab(MenuSection.STRAVA) }
                                        )
                                    } else {
                                        HomeworksSubTabPage(
                                            mode = entry.subTab,
                                            state = homeworksTabState,
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad,
                                            onToggleHomework = viewModel::toggleHomework,
                                            onToast = viewModel::notifyToast
                                        )
                                    }
                                    NavSlot.KOMENS -> if (needsSchoolLink) {
                                        UnlinkedSchoolOnboarding(
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad,
                                            onLinkSchool = viewModel::openSchoolLinkSheet,
                                            onOpenStrava = { openSectionOrTab(MenuSection.STRAVA) }
                                        )
                                    } else {
                                        KomensSubTabPage(
                                            activeTab = entry.subTab,
                                            state = komensTabState,
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            bottomPadding = contentBottomPad
                                        )
                                    }
                                    NavSlot.STRAVA -> StravaScreen(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        bottomPadding = contentBottomPad
                                    )
                                    NavSlot.TRANSIT -> TransitSubTabPage(
                                        activeTab = entry.subTab,
                                        state = transitTabState,
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        bottomPadding = contentBottomPad,
                                        onSelectSubTab = { sub -> onSelectSubTab(NavSlot.TRANSIT, sub) }
                                    )
                                    NavSlot.ABSENCE -> if (needsSchoolLink) {
                                        UnlinkedSchoolOnboarding(
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad,
                                            onLinkSchool = viewModel::openSchoolLinkSheet,
                                            onOpenStrava = { openSectionOrTab(MenuSection.STRAVA) }
                                        )
                                    } else {
                                        AbsenceSubTabPage(
                                            activeTab = entry.subTab,
                                            state = absenceTabState,
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            bottomPadding = contentBottomPad,
                                            onOpenOmluvenky = { openSectionOrTab(MenuSection.OMLUVENKY) }
                                        )
                                    }
                                    NavSlot.HISTORY -> if (needsSchoolLink) {
                                        UnlinkedSchoolOnboarding(
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad,
                                            onLinkSchool = viewModel::openSchoolLinkSheet,
                                            onOpenStrava = { openSectionOrTab(MenuSection.STRAVA) }
                                        )
                                    } else {
                                        HistoryScreen(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            bottomPadding = contentBottomPad
                                        )
                                    }
                                    NavSlot.MEASURES -> if (needsSchoolLink) {
                                        UnlinkedSchoolOnboarding(
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad,
                                            onLinkSchool = viewModel::openSchoolLinkSheet,
                                            onOpenStrava = { openSectionOrTab(MenuSection.STRAVA) }
                                        )
                                    } else {
                                        MeasuresScreen(
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad
                                        )
                                    }
                                    NavSlot.OMLUVENKY -> if (needsSchoolLink) {
                                        UnlinkedSchoolOnboarding(
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad,
                                            onLinkSchool = viewModel::openSchoolLinkSheet,
                                            onOpenStrava = { openSectionOrTab(MenuSection.STRAVA) }
                                        )
                                    } else {
                                        OmluvenkySubTabPage(
                                            activeTab = entry.subTab,
                                            state = omluvenkyTabState,
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            bottomPadding = contentBottomPad,
                                            onSelectSubTab = { sub -> onSelectSubTab(NavSlot.OMLUVENKY, sub) }
                                        )
                                    }
                                    NavSlot.CHAT -> QeroChatScreen(
                                        viewModel = viewModel,
                                        bottomPadding = contentBottomPad,
                                        showHubBackButton = false
                                    )
                                    NavSlot.MENU -> MenuSlotContainer(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        topBarInset = topBarInset,
                                        qeroAuthenticated = qeroState.isAuthenticated,
                                        isExpandedWidth = windowLayout.isExpandedWidth,
                                        bottomPadding = contentBottomPad,
                                        onOpenStrava = { openSectionOrTab(MenuSection.STRAVA) },
                                        onOpenBottomNavEditor = { showBottomNavEditor = true }
                                    )
                                }
                            }
                        }
                    }
                // Per-slot chrome (SubNavPillBar + blurred search headers) stays 100% stationary
                // when swiping sub-tabs inside the same main tab, and slides 1:1 with the page
                // when crossing between different main tabs.
                val needsSchoolLinkOverlay = uiState.isBootstrapped &&
                    !uiState.isLoading &&
                    !uiState.isGuest &&
                    uiState.linkedAccounts.isEmpty()
                val visibleChromeSlots by remember(visibleSlots, slotRanges, pagerState) {
                    derivedStateOf {
                        val pos = pagerState.currentPage + pagerState.currentPageOffsetFraction
                        visibleSlots.filter { slot ->
                            val range = slotRanges[slot.id] ?: return@filter false
                            slot.subTabCount() > 1 && pos > range.first - 1f && pos < range.last + 1f
                        }
                    }
                }
                if (!isInMenuSubview) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        for (slot in visibleChromeSlots) {
                            val range = slotRanges[slot.id] ?: continue
                            key(slot.id) {
                                val isSlotActive = slot == activeSlot
                                val slotSlideModifier = Modifier.graphicsLayer {
                                    val pos = pagerState.currentPage + pagerState.currentPageOffsetFraction
                                    val offsetPages = when {
                                        pos < range.first -> range.first - pos
                                        pos > range.last -> range.last - pos
                                        else -> 0f
                                    }
                                    translationX = offsetPages * size.width
                                }
                                val slotSubTab = if (isSlotActive) {
                                    activeEntry.subTab
                                } else if (mainPagerState.selectedPage < range.first) {
                                    0
                                } else {
                                    range.last - range.first
                                }
                                when (slot) {
                                    NavSlot.MARKS -> if (!needsSchoolLinkOverlay) {
                                        MarksTabChrome(
                                            state = marksTabState,
                                            activeSubTab = slotSubTab,
                                            onSelectSubTab = { sub -> onSelectSubTab(NavSlot.MARKS, sub) },
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad,
                                            onSetCustomWeight = viewModel::setCustomMarkWeight,
                                            onTogglePrivacyBlur = viewModel::togglePrivacyBlurPeek,
                                            onConsumeDeepLink = viewModel::consumeDeepLink,
                                            onToast = viewModel::notifyToast,
                                            chromeModifier = slotSlideModifier,
                                            isActiveSlot = isSlotActive
                                        )
                                    }
                                    NavSlot.HOMEWORKS -> if (!needsSchoolLinkOverlay) {
                                        HomeworksTabChrome(
                                            state = homeworksTabState,
                                            activeSubTab = slotSubTab,
                                            onSelectSubTab = { sub -> onSelectSubTab(NavSlot.HOMEWORKS, sub) },
                                            uiState = uiState,
                                            bottomPadding = contentBottomPad,
                                            blurBackdrop = blurBackdrop,
                                            chromeModifier = slotSlideModifier,
                                            isActiveSlot = isSlotActive
                                        )
                                    }
                                    NavSlot.KOMENS -> if (!needsSchoolLinkOverlay) {
                                        KomensTabChrome(
                                            state = komensTabState,
                                            activeSubTab = slotSubTab,
                                            onSelectSubTab = { sub -> onSelectSubTab(NavSlot.KOMENS, sub) },
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            bottomPadding = contentBottomPad,
                                            blurBackdrop = blurBackdrop,
                                            chromeModifier = slotSlideModifier,
                                            isActiveSlot = isSlotActive
                                        )
                                    }
                                    NavSlot.ABSENCE -> if (!needsSchoolLinkOverlay) {
                                        AbsenceTabChrome(
                                            activeSubTab = slotSubTab,
                                            onSelectSubTab = { sub -> onSelectSubTab(NavSlot.ABSENCE, sub) },
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            bottomPadding = contentBottomPad,
                                            chromeModifier = slotSlideModifier,
                                            isActiveSlot = isSlotActive
                                        )
                                    }
                                    NavSlot.OMLUVENKY -> if (!needsSchoolLinkOverlay) {
                                        OmluvenkyTabChrome(
                                            activeSubTab = slotSubTab,
                                            onSelectSubTab = { sub -> onSelectSubTab(NavSlot.OMLUVENKY, sub) },
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            bottomPadding = contentBottomPad,
                                            chromeModifier = slotSlideModifier,
                                            isActiveSlot = isSlotActive
                                        )
                                    }
                                    NavSlot.TRANSIT -> TransitTabChrome(
                                        activeSubTab = slotSubTab,
                                        onSelectSubTab = { sub -> onSelectSubTab(NavSlot.TRANSIT, sub) },
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        bottomPadding = contentBottomPad,
                                        chromeModifier = slotSlideModifier,
                                        isActiveSlot = isSlotActive
                                    )
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
                    }
                }
                // Crossfade MainTopBar cleanly so switching to/from Qero never flashes a blank top bar or shifts content
                androidx.compose.animation.AnimatedVisibility(
                    visible = !hideMainTopBar,
                    enter = androidx.compose.animation.fadeIn(animationSpec = tween(durationMillis = 160)),
                    exit = androidx.compose.animation.fadeOut(animationSpec = tween(durationMillis = 140)),
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    renderMainTopBar()
                }
                }

                // Account Switcher Bottom Sheet hosted directly inside MainScreen Scaffold
                AccountSwitcherSheet(
                    uiState = uiState,
                    viewModel = viewModel,
                    onOpenStrava = { openSectionOrTab(MenuSection.STRAVA) },
                    onOpenMenuTab = {
                        scope.launch {
                            val menuPage = pageIndexFor(NavSlot.MENU, 0)
                            if (mainPagerState.selectedPage != menuPage) {
                                mainPagerState.animateToPage(menuPage)
                            }
                        }
                    }
                )
                BottomNavEditorSheet(
                    show = showBottomNavEditor,
                    uiState = uiState,
                    viewModel = viewModel,
                    onDismiss = { showBottomNavEditor = false }
                )
                StudentContextMenuSheet(
                    state = topBarMenuState,
                    onDismiss = { topBarMenuState = null }
                )
            }
        }
}

@Composable
private fun MenuSlotContainer(
    uiState: AppUiState,
    viewModel: AppViewModel,
    topBarInset: androidx.compose.ui.unit.Dp,
    qeroAuthenticated: Boolean,
    isExpandedWidth: Boolean,
    bottomPadding: PaddingValues,
    onOpenStrava: () -> Unit,
    onOpenBottomNavEditor: () -> Unit
) {
    val needsSchoolLink = uiState.isBootstrapped &&
        !uiState.isLoading &&
        !uiState.isGuest &&
        uiState.linkedAccounts.isEmpty()
    val activeSection = uiState.activeMenuSection
    val progressState = animateFloatAsState(
        targetValue = if (activeSection == MenuSection.MAIN) 0f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "menu_subview_transition"
    )
    val showMenuMain by remember { derivedStateOf { progressState.value < 0.99f } }
    val density = LocalDensity.current
    val slidePx = remember(density) { with(density) { 42.dp.toPx() } }

    Box(modifier = Modifier.fillMaxSize()) {
        if (showMenuMain) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = progressState.value
                        translationX = -slidePx * 0.45f * p
                        alpha = 1f - p
                    }
            ) {
                MenuPage(
                    uiState = uiState,
                    bottomPadding = bottomPadding,
                    onOpenSection = viewModel::openMenuSection,
                    onOpenAccountSwitcher = viewModel::openSchoolLinkSheet,
                    onHideSection = { sec -> viewModel.setMenuSectionHidden(sec, true) },
                    onTogglePinToBottomNav = { sec -> viewModel.toggleBottomNavTab(sec.key) },
                    onHideTips = { viewModel.setHideTips(true) },
                    onToast = { msg, err -> viewModel.notifyToast(msg, err) }
                )
            }
        }

        if (activeSection != MenuSection.MAIN) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = progressState.value
                        translationX = slidePx * (1f - p)
                        alpha = p
                    }
            ) {
                when (activeSection) {
                    MenuSection.MAIN -> Unit
                    MenuSection.MARKS -> if (needsSchoolLink) {
                        UnlinkedSchoolOnboarding(
                            uiState = uiState,
                            bottomPadding = bottomPadding,
                            onLinkSchool = viewModel::openSchoolLinkSheet,
                            onOpenStrava = onOpenStrava
                        )
                    } else {
                        MarksPage(
                            uiState = uiState,
                            bottomPadding = bottomPadding,
                            onToggleExcludeMark = viewModel::toggleExcludeMark,
                            onAddSimulatedMark = viewModel::addSimulatedMark,
                            onRemoveSimulatedMark = viewModel::removeSimulatedMark,
                            onResetSimulation = viewModel::resetSubjectSimulation,
                            onSetCustomWeight = viewModel::setCustomMarkWeight,
                            onTogglePrivacyBlur = viewModel::togglePrivacyBlurPeek,
                            onConsumeDeepLink = viewModel::consumeDeepLink,
                            onToast = viewModel::notifyToast
                        )
                    }
                    MenuSection.HOMEWORKS -> if (needsSchoolLink) {
                        UnlinkedSchoolOnboarding(
                            uiState = uiState,
                            bottomPadding = bottomPadding,
                            onLinkSchool = viewModel::openSchoolLinkSheet,
                            onOpenStrava = onOpenStrava
                        )
                    } else {
                        HomeworksPage(
                            uiState = uiState,
                            bottomPadding = bottomPadding,
                            onToggleHomework = viewModel::toggleHomework,
                            onSetAllDone = viewModel::setAllActiveHomeworksDone,
                            onToast = viewModel::notifyToast
                        )
                    }
                    MenuSection.KOMENS -> KomensScreen(uiState, viewModel, bottomPadding)
                    MenuSection.HISTORY -> HistoryScreen(uiState, viewModel, bottomPadding)
                    MenuSection.ABSENCE -> AbsenceScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        bottomPadding = bottomPadding,
                        onOpenOmluvenky = { viewModel.openMenuSection(MenuSection.OMLUVENKY) }
                    )
                    MenuSection.MEASURES -> MeasuresScreen(uiState, bottomPadding)
                    MenuSection.OMLUVENKY -> OmluvenkyScreen(uiState, viewModel, bottomPadding)
                    MenuSection.STRAVA -> StravaScreen(uiState, viewModel, bottomPadding)
                    MenuSection.TRANSIT -> TransitScreen(uiState, viewModel, bottomPadding)
                    MenuSection.SETTINGS -> SettingsScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        bottomPadding = bottomPadding,
                        onOpenRegister = { viewModel.startAddAccount() },
                        onOpenBottomNavEditor = onOpenBottomNavEditor
                    )
                    MenuSection.CHAT -> QeroChatScreen(
                        viewModel = viewModel,
                        bottomPadding = bottomPadding,
                        showHubBackButton = true,
                        onHubBack = { viewModel.closeMenuSection() }
                    )
                }
            }
        }
    }
}

@Composable
private fun MainBottomBar(
    slots: List<NavSlot>,
    selectedPage: Int,
    onSelectPage: (Int) -> Unit,
    pendingHomeworkCount: Int,
    unreadMessagesCount: Int,
    unreadChatCount: Int,
    blurBackdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop?
) {
    val komensPinned = NavSlot.KOMENS in slots
    NavigationBar(
        color = if (blurBackdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface,
        modifier = if (blurBackdrop != null) {
            Modifier.textureBlur(
                backdrop = blurBackdrop,
                shape = RectangleShape,
                colors = BlurColors(
                    listOf(BlendColorEntry(MiuixTheme.colorScheme.surface.copy(alpha = 0.72f)))
                )
            )
        } else Modifier,
        showDivider = true
    ) {
        slots.forEachIndexed { idx, slot ->
            val badgeCount = when (slot) {
                NavSlot.HOMEWORKS -> pendingHomeworkCount
                NavSlot.KOMENS -> unreadMessagesCount
                NavSlot.MENU -> if (komensPinned) 0 else unreadMessagesCount
                NavSlot.CHAT -> unreadChatCount
                else -> 0
            }
            NavigationBarItem(
                selected = selectedPage == idx,
                onClick = { onSelectPage(idx) },
                icon = slot.icon,
                label = slot.label,
                badge = if (badgeCount > 0) {
                    {
                        Badge {
                            Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                        }
                    }
                } else null
            )
        }
    }
}

@Composable
private fun MainNavigationRail(
    slots: List<NavSlot>,
    selectedPage: Int,
    onSelectPage: (Int) -> Unit,
    pendingHomeworkCount: Int,
    unreadMessagesCount: Int,
    unreadChatCount: Int,
    topPadding: androidx.compose.ui.unit.Dp
) {
    val sem = LocalStudentColors.current
    val activeTint = MiuixTheme.colorScheme.onSurface
    val inactiveTint = MiuixTheme.colorScheme.onSurfaceVariantSummary
    val activeBg = activeTint.copy(alpha = if (sem.isDark) 0.12f else 0.08f)

    val komensPinned = NavSlot.KOMENS in slots
    Row(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(76.dp)
                .fillMaxHeight()
                .background(MiuixTheme.colorScheme.surface)
                .padding(top = topPadding + 10.dp)
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            slots.forEachIndexed { idx, slot ->
                val selected = selectedPage == idx
                val badgeCount = when (slot) {
                    NavSlot.HOMEWORKS -> pendingHomeworkCount
                    NavSlot.KOMENS -> unreadMessagesCount
                    NavSlot.MENU -> if (komensPinned) 0 else unreadMessagesCount
                    NavSlot.CHAT -> unreadChatCount
                    else -> 0
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) activeBg else Color.Transparent, RoundedCornerShape(14.dp))
                        .clickable { onSelectPage(idx) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box {
                        Icon(
                            imageVector = slot.icon,
                            contentDescription = slot.label,
                            tint = if (selected) activeTint else inactiveTint,
                            modifier = Modifier.size(22.dp)
                        )
                        if (badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .background(Color(0xFFEF4444), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    Text(
                        text = slot.label,
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) activeTint else inactiveTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.12f))
        )
    }
}

@Composable
private fun MainTopBar(
    title: String,
    isInMenuSubview: Boolean,
    studentDisplayName: String,
    blurName: Boolean,
    customDisplayName: String,
    isGuest: Boolean,
    isAnyRefreshing: Boolean,
    spinAngle: () -> Float,
    blurBackdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop?,
    onBack: () -> Unit,
    onOpenAccountSwitcher: () -> Unit,
    onOpenOverflow: (() -> Unit)? = null,
    onRefresh: () -> Unit
) {
    val sem = LocalStudentColors.current
    val surfaceBg = if (blurBackdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface
    val blurModifier = if (blurBackdrop != null) {
        Modifier.textureBlur(
            backdrop = blurBackdrop,
            shape = RectangleShape,
            colors = BlurColors(
                listOf(BlendColorEntry(MiuixTheme.colorScheme.surface.copy(alpha = 0.72f)))
            )
        )
    } else Modifier

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(surfaceBg)
            .then(blurModifier)
            .statusBarsPadding()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 10.dp)
        ) {
            val showCenteredTitle = isInMenuSubview || maxWidth >= 520.dp
            val maxPillWidth = if (showCenteredTitle) {
                ((maxWidth / 2f) - 52.dp).coerceIn(148.dp, 260.dp)
            } else {
                (maxWidth - 56.dp).coerceAtLeast(180.dp)
            }
            // Left: borderless Android-style Back button or flat Account Switcher directly on bar background
            Box(modifier = Modifier.align(Alignment.CenterStart)) {
                if (isInMenuSubview) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Zpět",
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .widthIn(max = maxPillWidth)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenAccountSwitcher)
                            .padding(horizontal = 6.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(sem.accentBlue.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = sem.accentBlue,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        val headerName = if (blurName) customDisplayName.trim() else studentDisplayName.ifBlank { "Student" }
                        if (headerName.isNotBlank()) {
                            Text(
                                text = headerName,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (isGuest) {
                            Box(
                                modifier = Modifier
                                    .background(sem.accentBlue.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "HOST",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = sem.accentBlue,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Center: Geometrically centered page title (hidden on compact root tabs so full account name fits)
            if (showCenteredTitle) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .widthIn(max = 180.dp)
                )
            }

            // Right: Refresh + optional overflow menu action buttons
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onRefresh,
                    enabled = !isAnyRefreshing
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Obnovit",
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = spinAngle() }
                    )
                }
                if (onOpenOverflow != null) {
                    IconButton(onClick = onOpenOverflow) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Další akce",
                            modifier = Modifier.size(21.dp)
                        )
                    }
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

@Composable
private fun UnlinkedSchoolOnboarding(
    uiState: AppUiState,
    bottomPadding: PaddingValues,
    onLinkSchool: () -> Unit,
    onOpenStrava: () -> Unit
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val isDark = sem.isDark
    val name = uiState.centralUser?.displayName?.takeIf { it.isNotBlank() }
        ?: uiState.centralUser?.username?.takeIf { it.isNotBlank() }
    val titleColor = if (isDark) Color.White else Color(0xFF18181B)
    val subColor = if (isDark) Color.White.copy(alpha = 0.56f) else Color(0xFF71717A)
    val cardBg = if (isDark) MiuixTheme.colorScheme.surfaceContainer else Color.White
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val primaryBg = if (isDark) Color.White else Color(0xFF18181B)
    val primaryFg = if (isDark) Color(0xFF09090B) else Color.White

    val topBarInset = LocalTopBarInset.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = topBarInset, bottom = bottomPadding.calculateBottomPadding()),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .background(cardBg, RoundedCornerShape(22.dp))
                .border(1.dp, cardBorder, RoundedCornerShape(22.dp))
                .padding(horizontal = 22.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (name != null) "Vítej, $name" else "Žádný připojený školní účet",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor
                )
                Text(
                    text = "Pro zobrazení rozvrhu, známek a úkolů připoj svůj účet Bakaláři nebo EduPage.",
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = subColor
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(primaryBg, RoundedCornerShape(14.dp))
                        .clickable {
                            haptic("tick")
                            onLinkSchool()
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Připojit školní účet",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryFg
                    )
                }

                if (!uiState.stravaSummary.isLinked) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                haptic("tick")
                                onOpenStrava()
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nastavit jídelnu Strava.cz",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = titleColor.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}
