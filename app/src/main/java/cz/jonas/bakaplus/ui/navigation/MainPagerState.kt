package cz.jonas.bakaplus.ui.navigation

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import kotlin.math.abs

class MainPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
    private val animatePageChanges: () -> Boolean = { true }
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    var lastChangeWasProgrammatic by mutableStateOf(false)
        private set

    var precomposedBeyondCount by mutableIntStateOf(Int.MAX_VALUE)

    private var navJob: Job? = null

    fun markUserScrollStarted() {
        if (!isNavigating) {
            lastChangeWasProgrammatic = false
        }
    }

    fun animateToPage(targetIndex: Int) {
        if (targetIndex == selectedPage &&
            pagerState.currentPage == targetIndex &&
            pagerState.settledPage == targetIndex &&
            abs(pagerState.currentPageOffsetFraction) < 0.001f
        ) return
        navJob?.cancel()
        selectedPage = targetIndex
        isNavigating = true
        lastChangeWasProgrammatic = true
        navJob = coroutineScope.launch {
            val myJob = coroutineContext.job
            try {
                val distance = abs(targetIndex - pagerState.currentPage)
                val coversTarget = distance <= 1 || distance <= precomposedBeyondCount
                if (animatePageChanges() && coversTarget) {
                    pagerState.springAnimateToPage(targetIndex)
                } else {
                    // Skip uncomposed intermediate tabs (e.g. Marks/Chat when jumping 0 -> 3 right after load)
                    // so spring animation never stalls compiling multiple heavy screens mid-flight.
                    pagerState.scrollToPage(targetIndex)
                }
            } finally {
                if (navJob == myJob) {
                    isNavigating = false
                    if (pagerState.currentPage != targetIndex) {
                        selectedPage = pagerState.currentPage
                    }
                }
            }
        }
    }

    fun snapToPage(targetIndex: Int) {
        navJob?.cancel()
        selectedPage = targetIndex
        isNavigating = false
        lastChangeWasProgrammatic = true
        navJob = coroutineScope.launch {
            val myJob = coroutineContext.job
            try {
                pagerState.scrollToPage(targetIndex)
            } finally {
                if (navJob == myJob) {
                    navJob = null
                }
            }
        }
    }

    fun syncPage() {
        if (!isNavigating && selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }
}

@Composable
fun rememberMainPagerState(
    pagerState: PagerState,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
    animatePageChanges: () -> Boolean = { true }
): MainPagerState {
    val latest = rememberUpdatedState(animatePageChanges)
    return remember(pagerState, coroutineScope) {
        MainPagerState(pagerState, coroutineScope) { latest.value() }
    }
}

/**
 * Wraps LocalViewConfiguration with a higher touchSlop so vertical scrolling and taps on
 * interactive cards do not accidentally initiate horizontal pager swipes.
 */
@Composable
fun rememberDeliberatePagerViewConfig(slopMultiplier: Float = 1.8f): ViewConfiguration {
    val base = LocalViewConfiguration.current
    return remember(base, slopMultiplier) {
        object : ViewConfiguration by base {
            override val touchSlop: Float
                get() = base.touchSlop * slopMultiplier
        }
    }
}

/**
 * Sits on a page wrapper between scrollable content and an ancestor HorizontalPager on
 * PointerEventPass.Main (bottom-up). Never consumes events while direction is undecided so
 * legitimate horizontal drags are never aborted; only consumes once movement is clearly
 * vertical or diagonal, and exits cleanly when the tracked pointer lifts.
 */
fun Modifier.enforceHorizontalSwipeAngle(
    minHorizontalSlopMultiplier: Float = 0.85f,
    minAxisRatio: Float = 1.15f
): Modifier = this.pointerInput(minHorizontalSlopMultiplier, minAxisRatio) {
    val baseSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
        val startPos = down.position
        // 0 = undecided, 1 = allow horizontal pager swipe, -1 = block horizontal pager swipe
        var state = 0
        while (true) {
            val event = awaitPointerEvent(pass = PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change == null || !change.pressed) break
            val dx = change.position.x - startPos.x
            val dy = change.position.y - startPos.y
            val absX = abs(dx)
            val absY = abs(dy)
            if (state == 0) {
                if (absY > baseSlop * 1.12f && absY > absX * 1.15f) {
                    state = -1
                } else if (absX > baseSlop * minHorizontalSlopMultiplier && absX >= absY * minAxisRatio) {
                    state = 1
                }
            } else if (state == -1 && absX > absY * 1.35f) {
                state = 0
            }
            // Only consume when horizontal movement is actually approaching the pager's touchSlop
            // so we never abort a child LazyColumn waiting on PointerEventPass.Final during vertical scrolls.
            if (state == -1 && absX > baseSlop * 0.6f && absY >= absX * 1.1f && !change.isConsumed) {
                change.consume()
            }
        }
    }
}

/**
 * Wraps a sub-tab HorizontalPager with a MainPagerState controller that ignores intermediate
 * currentPage changes during multi-page animated jumps (e.g. 1st -> 3rd sub-tab) and runs
 * EnforcePagerSnap so the pager can never remain stuck between pages.
 */
@Composable
fun rememberSyncedPagerController(
    pagerState: PagerState,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
    isPointerDown: () -> Boolean = { false }
): MainPagerState {
    val controller = rememberMainPagerState(pagerState = pagerState, coroutineScope = coroutineScope)
    LaunchedEffect(pagerState, controller) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { controller.syncPage() }
    }
    EnforcePagerSnap(pagerState = pagerState, isPointerDown = isPointerDown)
    return controller
}

val LocalMainPagerState = staticCompositionLocalOf<MainPagerState> {
    error("LocalMainPagerState not provided")
}

private val HorizontalPagerDragBlocker = object : NestedScrollConnection {
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset = Offset(x = available.x, y = 0f)

    override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity
    ): Velocity = Velocity(x = available.x, y = 0f)
}

/**
 * Blocks horizontal drags from reaching an ancestor HorizontalPager without toggling
 * HorizontalPager.userScrollEnabled (which can cancel an in-flight snap animation and leave
 * the pager stuck between two pages). Uses [slopMultiplier] > 1.0f so child scrollables
 * (at 1.0f touchSlop) always start scrolling first before the blocker consumes horizontal
 * drags at [slopMultiplier] (still well before an outer pager at 2.0f touchSlop).
 */
fun Modifier.blockPagerHorizontalDrag(slopMultiplier: Float = 1.05f): Modifier = this
    .nestedScroll(HorizontalPagerDragBlocker)
    .pointerInput(slopMultiplier) {
        val threshold = viewConfiguration.touchSlop * slopMultiplier
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
            val startPos = down.position
            var blockHorizontal = false
            do {
                val event = awaitPointerEvent(pass = PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change != null && change.pressed) {
                    val absX = abs(change.position.x - startPos.x)
                    val absY = abs(change.position.y - startPos.y)
                    if (!blockHorizontal && absX > threshold && absX > absY * 1.25f) {
                        blockHorizontal = true
                    } else if (blockHorizontal && absY > absX * 1.15f) {
                        blockHorizontal = false
                    }
                    if (blockHorizontal && !change.isConsumed) {
                        change.consume()
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }

/**
 * Protects a 2D-scrollable container (such as the timetable grid) from leaking drags to an
 * ancestor HorizontalPager WITHOUT ever consuming touch events before inner scrollables or
 * clickable tiles receive them. Tracks active pointers on PointerEventPass.Initial so the
 * host pager can disable userScrollEnabled cleanly, and absorbs leftover horizontal velocity
 * via NestedScrollConnection.
 */
fun Modifier.protectGridFromPager(onTouchChanged: (Boolean) -> Unit): Modifier = this
    .nestedScroll(HorizontalPagerDragBlocker)
    .pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            onTouchChanged(true)
            try {
                do {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                } while (event.changes.any { it.pressed })
            } finally {
                onTouchChanged(false)
            }
        }
    }

/**
 * Non-consuming Initial-pass touch tracker used to know whether any finger is currently
 * down on the pager container before triggering EnforcePagerSnap.
 */
fun Modifier.trackActiveTouches(onDelta: (Int) -> Unit): Modifier = this.pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onDelta(1)
        try {
            do {
                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
            } while (event.changes.any { it.pressed })
        } finally {
            onDelta(-1)
        }
    }
}

/**
 * Safety net preventing any HorizontalPager from staying stuck between two pages after a
 * cancelled gesture, nested scroll handoff, or interrupted spring animation.
 */
@Composable
fun EnforcePagerSnap(
    pagerState: PagerState,
    isPointerDown: () -> Boolean = { false }
) {
    LaunchedEffect(pagerState) {
        snapshotFlow {
            Triple(pagerState.isScrollInProgress, isPointerDown(), pagerState.currentPageOffsetFraction)
        }.collectLatest { (inProgress, pointerDown, offset) ->
            if (!inProgress && !pointerDown && abs(offset) > 0.001f) {
                delay(40)
                if (!pagerState.isScrollInProgress && !isPointerDown() && abs(pagerState.currentPageOffsetFraction) > 0.001f) {
                    val cur = pagerState.currentPageOffsetFraction
                    val target = when {
                        cur > 0.30f -> (pagerState.currentPage + 1).coerceAtMost(pagerState.pageCount - 1)
                        cur < -0.30f -> (pagerState.currentPage - 1).coerceAtLeast(0)
                        else -> pagerState.currentPage
                    }
                    pagerState.animateScrollToPage(target)
                }
            }
        }
    }
}

/**
 * When the user swipes horizontally into a main tab from the left or right, align its inner
 * sub-tab pager to the entry edge (index 0 when entering from left, last index when entering
 * from right) so sub-tabs flow in sequence across tabs. Programmatic bottom-bar/rail switches
 * keep the sub-tab pager on its existing page.
 */
@Composable
fun SyncSubPagerDirectionalEntry(
    mainPageIndex: Int,
    subPagerState: PagerState
) {
    val mainPagerState = LocalMainPagerState.current
    val outer = mainPagerState.pagerState
    LaunchedEffect(outer, mainPageIndex, subPagerState) {
        var lastSettled = outer.settledPage
        var lastCur = outer.currentPage
        var alignedForCurrentVisit = outer.currentPage == mainPageIndex || outer.settledPage == mainPageIndex
        snapshotFlow {
            Triple(outer.currentPage, outer.currentPageOffsetFraction, outer.settledPage)
        }.collect { (cur, offset, settled) ->
            if (mainPagerState.isNavigating || mainPagerState.lastChangeWasProgrammatic) {
                lastCur = cur
                lastSettled = settled
                alignedForCurrentVisit = cur == mainPageIndex || settled == mainPageIndex
                return@collect
            }
            val enteringFromLeft = (cur == mainPageIndex - 1 && offset > 0.002f) ||
                (cur == mainPageIndex && lastCur < mainPageIndex) ||
                (settled == mainPageIndex && lastSettled < mainPageIndex)
            val enteringFromRight = (cur == mainPageIndex + 1 && offset < -0.002f) ||
                (cur == mainPageIndex && lastCur > mainPageIndex) ||
                (settled == mainPageIndex && lastSettled > mainPageIndex)
            if (!enteringFromLeft && !enteringFromRight && cur != mainPageIndex && settled != mainPageIndex) {
                alignedForCurrentVisit = false
            } else if (!alignedForCurrentVisit) {
                if (enteringFromLeft) {
                    if (subPagerState.currentPage != 0 && !subPagerState.isScrollInProgress) {
                        subPagerState.scrollToPage(0)
                    }
                    alignedForCurrentVisit = true
                } else if (enteringFromRight) {
                    val lastSub = (subPagerState.pageCount - 1).coerceAtLeast(0)
                    if (subPagerState.currentPage != lastSub && !subPagerState.isScrollInProgress) {
                        subPagerState.scrollToPage(lastSub)
                    }
                    alignedForCurrentVisit = true
                }
            }
            lastCur = cur
            lastSettled = settled
        }
    }
}

/**
 * True while the cold-start splash spinner or initial loading shimmer is visible
 * so offscreen tabs wait before composing on the UI thread and never drop frames.
 */
val LocalSplashActive = compositionLocalOf { false }

@Composable
fun rememberStagedBeyondPageCount(
    maxBeyond: Int,
    stepDelayMs: Long = 160L,
    paused: Boolean = false
): Int {
    val transitionRunning = LocalNavTransitionScope.current.isRunning
    val splashActive = LocalSplashActive.current
    val count = remember { mutableIntStateOf(0) }

    LaunchedEffect(transitionRunning, splashActive, paused, maxBeyond) {
        if (!transitionRunning && !splashActive && !paused && count.intValue < maxBeyond) {
            // Wait for splash/loading shimmer and active swipes to settle, then warm up ONE tab at a time
            // so heavy screens never stall animations or block a single frame together.
            while (count.intValue < maxBeyond) {
                delay(if (count.intValue == 0) 120L else stepDelayMs)
                withFrameNanos { }
                count.intValue += 1
            }
        }
    }
    return count.intValue
}

private const val SUB_PAGER_EDGE_COOLDOWN_MS = 220L

/**
 * Synchronously isolates a nested sub-tab HorizontalPager from an ancestor main HorizontalPager
 * without toggling userScrollEnabled (which races recomposition and can cancel snap animations).
 *
 * - PointerEventPass.Initial (top-down): snapshots whether the sub-pager has been cleanly
 *   settled at the first/last sub-tab past [SUB_PAGER_EDGE_COOLDOWN_MS].
 * - PointerEventPass.Main (bottom-up, after the inner pager and before the outer pager):
 *   synchronously consumes horizontal drags that should not cross to another main tab.
 * - NestedScrollConnection (onPostScroll / onPostFling): absorbs all leftover horizontal
 *   scroll/velocity unless the gesture started settled on an outer edge and pulls outward
 *   with zero prior inner sub-tab scroll.
 */
@Composable
fun rememberSubPagerIsolationModifier(subPagerState: PagerState): Modifier {
    val edgeState = remember(subPagerState) {
        object {
            var lastSettledAtMs = 0L
            var allowStartOutward = false
            var allowEndOutward = false
            var hadInnerScroll = false
            var blockOuter = true
        }
    }

    LaunchedEffect(subPagerState, edgeState) {
        var wasBusy = subPagerState.isScrollInProgress ||
            subPagerState.currentPage != subPagerState.settledPage ||
            abs(subPagerState.currentPageOffsetFraction) > 0.005f
        if (!wasBusy) {
            edgeState.lastSettledAtMs = 0L
        }
        snapshotFlow {
            subPagerState.isScrollInProgress ||
                subPagerState.currentPage != subPagerState.settledPage ||
                abs(subPagerState.currentPageOffsetFraction) > 0.005f
        }.distinctUntilChanged().collect { busy ->
            if (wasBusy && !busy) {
                edgeState.lastSettledAtMs = System.currentTimeMillis()
            }
            wasBusy = busy
        }
    }

    val connection = remember(subPagerState, edgeState) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (abs(consumed.x) > 0.5f) {
                    edgeState.hadInnerScroll = true
                    edgeState.blockOuter = true
                }
                if (available.x == 0f) return Offset.Zero
                val outwardAllowed = !edgeState.blockOuter && !edgeState.hadInnerScroll && (
                    (edgeState.allowStartOutward && available.x > 0f) ||
                        (edgeState.allowEndOutward && available.x < 0f)
                    )
                if (outwardAllowed) return Offset.Zero
                edgeState.blockOuter = true
                return Offset(x = available.x, y = 0f)
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity {
                if (abs(consumed.x) > 1f) {
                    edgeState.hadInnerScroll = true
                    edgeState.blockOuter = true
                }
                if (available.x == 0f) return Velocity.Zero
                val outwardAllowed = !edgeState.blockOuter && !edgeState.hadInnerScroll && (
                    (edgeState.allowStartOutward && available.x > 0f) ||
                        (edgeState.allowEndOutward && available.x < 0f)
                    )
                if (outwardAllowed) return Velocity.Zero
                return Velocity(x = available.x, y = 0f)
            }
        }
    }

    return remember(subPagerState, edgeState, connection) {
        Modifier
            .nestedScroll(connection)
            .pointerInput(subPagerState) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val page = subPagerState.currentPage
                    val settled = subPagerState.settledPage
                    val offset = abs(subPagerState.currentPageOffsetFraction)
                    val now = System.currentTimeMillis()
                    val cooledDown = (now - edgeState.lastSettledAtMs) >= SUB_PAGER_EDGE_COOLDOWN_MS
                    val atRest = offset < 0.005f &&
                        page == settled &&
                        !subPagerState.isScrollInProgress &&
                        cooledDown
                    val startEdge = atRest && page == 0
                    val endEdge = atRest && page >= subPagerState.pageCount - 1
                    edgeState.allowStartOutward = startEdge
                    edgeState.allowEndOutward = endEdge
                    edgeState.hadInnerScroll = false
                    edgeState.blockOuter = !startEdge && !endEdge
                    do {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(subPagerState) {
                val lockSlop = viewConfiguration.touchSlop * 0.85f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                    val startX = down.position.x
                    val startY = down.position.y
                    do {
                        val event = awaitPointerEvent(pass = PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change != null && change.pressed) {
                            val dx = change.position.x - startX
                            val dy = change.position.y - startY
                            val absX = abs(dx)
                            val absY = abs(dy)
                            if (absY > lockSlop && absY >= absX * 1.15f) {
                                edgeState.blockOuter = true
                            } else if (absX > lockSlop && absX > absY) {
                                val outwardDir = !edgeState.hadInnerScroll && (
                                    (edgeState.allowStartOutward && dx > 0f) ||
                                        (edgeState.allowEndOutward && dx < 0f)
                                    )
                                if (!outwardDir) {
                                    edgeState.blockOuter = true
                                    if (!change.isConsumed) {
                                        change.consume()
                                    }
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    }
}
