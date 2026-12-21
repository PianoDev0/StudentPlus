package cz.jonas.bakaplus.ui.screens.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.repository.MainTab
import cz.jonas.bakaplus.ui.components.CardListSkeleton
import cz.jonas.bakaplus.ui.components.MenuGridSkeleton
import cz.jonas.bakaplus.ui.components.TimetableSkeleton
import cz.jonas.bakaplus.ui.navigation.LocalMainPagerState
import cz.jonas.bakaplus.ui.navigation.LocalNavigator
import cz.jonas.bakaplus.ui.navigation.MainPagerState
import cz.jonas.bakaplus.ui.navigation.Route
import cz.jonas.bakaplus.ui.navigation.rememberMainPagerState
import cz.jonas.bakaplus.ui.navigation.rememberStagedBeyondPageCount
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import cz.jonas.bakaplus.ui.screens.homeworks.HomeworksPage
import cz.jonas.bakaplus.ui.screens.marks.MarksPage
import cz.jonas.bakaplus.ui.screens.menu.MenuPage
import cz.jonas.bakaplus.ui.screens.timetable.TimetablePage
import cz.jonas.bakaplus.ui.theme.LocalEnableBlur
import cz.jonas.bakaplus.ui.theme.rememberBlurBackdrop
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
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
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun MainScreen(
    initialPage: Int,
    uiState: AppUiState,
    viewModel: AppViewModel
) {
    val navigator = LocalNavigator.current
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberBlurBackdrop(enableBlur)

    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, MainTab.entries.lastIndex),
        pageCount = { MainTab.entries.size }
    )
    val mainPagerState = rememberMainPagerState(pagerState = pagerState)

    val beyondCount = rememberStagedBeyondPageCount(MainTab.entries.lastIndex)

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { viewModel.selectMainPage(it) }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { mainPagerState.syncPage() }
    }
    LaunchedEffect(viewModel) {
        viewModel.pageRequests.collect { targetPage ->
            if (pagerState.currentPage != targetPage) {
                mainPagerState.animateToPage(targetPage)
            }
        }
    }

    val defaultViewConfig = LocalViewConfiguration.current
    val pagerViewConfig = remember(defaultViewConfig) {
        object : ViewConfiguration by defaultViewConfig {
            override val touchSlop: Float
                get() = defaultViewConfig.touchSlop * 2.6f
        }
    }

    val density = LocalDensity.current
    val baseFling = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        snapPositionalThreshold = 0.55f
    )
    val minDeliberateVelocityPx = remember(density) { with(density) { 850.dp.toPx() } }
    val deliberateFling = remember(baseFling, pagerState, minDeliberateVelocityPx) {
        object : TargetedFlingBehavior {
            override suspend fun ScrollScope.performFling(
                initialVelocity: Float,
                onRemainingDistanceUpdated: (Float) -> Unit
            ): Float {
                val frac = abs(pagerState.currentPageOffsetFraction)
                val effectiveVel = if (abs(initialVelocity) < minDeliberateVelocityPx && frac < 0.28f) {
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

    BackHandler(enabled = mainPagerState.selectedPage != uiState.defaultTab.index) {
        mainPagerState.animateToPage(uiState.defaultTab.index)
    }

    CompositionLocalProvider(LocalMainPagerState provides mainPagerState) {
        Scaffold(
            topBar = {
                val activeTab = MainTab.fromIndex(mainPagerState.selectedPage)
                GlassTopAppBar(
                    title = activeTab.label,
                    expandable = false,
                    backdrop = blurBackdrop,
                    progressiveBlur = blurBackdrop != null,
                    actions = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { navigator.push(Route.Accounts) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = uiState.studentDisplayName.ifBlank { "Student" },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = if (uiState.blurName) Modifier.blur(6.dp) else Modifier
                                )
                            }
                            IconButton(
                                onClick = { viewModel.refreshAll(silent = false) },
                                enabled = !uiState.isRefreshing
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Obnovit",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                MainBottomBar(
                    selectedPage = mainPagerState.selectedPage,
                    onSelectPage = { mainPagerState.animateToPage(it) },
                    pendingHomeworkCount = uiState.pendingHomeworkCount,
                    unreadMessagesCount = uiState.unreadMessagesCount,
                    blurBackdrop = blurBackdrop
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (blurBackdrop != null) Modifier.layerBackdrop(blurBackdrop) else Modifier)
            ) {
                CompositionLocalProvider(LocalViewConfiguration provides pagerViewConfig) {
                    HorizontalPager(
                        state = pagerState,
                        flingBehavior = deliberateFling,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding()),
                        beyondViewportPageCount = beyondCount
                    ) { page ->
                        CompositionLocalProvider(LocalViewConfiguration provides defaultViewConfig) {
                            val bottomPad = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                            when (page) {
                                MainTab.TIMETABLE.index -> TimetablePage(
                                    uiState = uiState,
                                    bottomPadding = bottomPad,
                                    onLoadWeek = { offset, permanent -> viewModel.loadTimetableWeek(offset, permanent) },
                                    onOpenMarksTab = { mainPagerState.animateToPage(MainTab.MARKS.index) },
                                    onOpenHomeworksTab = { mainPagerState.animateToPage(MainTab.HOMEWORKS.index) },
                                    onTogglePrivacyBlur = { viewModel.setPrivacyBlur(!uiState.privacyBlur) },
                                    onToast = viewModel::notifyToast
                                )
                                MainTab.MARKS.index -> MarksPage(
                                    uiState = uiState,
                                    bottomPadding = bottomPad,
                                    onToggleExcludeMark = viewModel::toggleExcludeMark,
                                    onAddSimulatedMark = viewModel::addSimulatedMark,
                                    onRemoveSimulatedMark = viewModel::removeSimulatedMark,
                                    onResetSimulation = viewModel::resetSubjectSimulation
                                )
                                MainTab.HOMEWORKS.index -> HomeworksPage(
                                    uiState = uiState,
                                    bottomPadding = bottomPad,
                                    onToggleHomework = viewModel::toggleHomework
                                )
                                else -> MenuPage(
                                    uiState = uiState,
                                    bottomPadding = bottomPad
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
private fun MainBottomBar(
    selectedPage: Int,
    onSelectPage: (Int) -> Unit,
    pendingHomeworkCount: Int,
    unreadMessagesCount: Int,
    blurBackdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop?
) {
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
        NavigationBarItem(
            selected = selectedPage == MainTab.TIMETABLE.index,
            onClick = { onSelectPage(MainTab.TIMETABLE.index) },
            icon = Icons.Rounded.Home,
            label = MainTab.TIMETABLE.label
        )
        NavigationBarItem(
            selected = selectedPage == MainTab.MARKS.index,
            onClick = { onSelectPage(MainTab.MARKS.index) },
            icon = Icons.Rounded.School,
            label = MainTab.MARKS.label
        )
        NavigationBarItem(
            selected = selectedPage == MainTab.HOMEWORKS.index,
            onClick = { onSelectPage(MainTab.HOMEWORKS.index) },
            icon = Icons.Rounded.Checklist,
            label = MainTab.HOMEWORKS.label,
            badge = if (pendingHomeworkCount > 0) {
                {
                    Badge {
                        Text(if (pendingHomeworkCount > 99) "99+" else pendingHomeworkCount.toString())
                    }
                }
            } else null
        )
        NavigationBarItem(
            selected = selectedPage == MainTab.MENU.index,
            onClick = { onSelectPage(MainTab.MENU.index) },
            icon = Icons.Rounded.Menu,
            label = MainTab.MENU.label,
            badge = if (unreadMessagesCount > 0) {
                {
                    Badge {
                        Text(if (unreadMessagesCount > 99) "99+" else unreadMessagesCount.toString())
                    }
                }
            } else null
        )
    }
}
