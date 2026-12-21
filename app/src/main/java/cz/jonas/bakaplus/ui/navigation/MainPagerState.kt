package cz.jonas.bakaplus.ui.navigation

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.utils.springAnimateToPage

class MainPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
    private val animatePageChanges: () -> Boolean = { true }
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null

    fun animateToPage(targetIndex: Int) {
        if (targetIndex == selectedPage) return
        navJob?.cancel()
        selectedPage = targetIndex
        isNavigating = true
        navJob = coroutineScope.launch {
            val myJob = coroutineContext.job
            try {
                if (animatePageChanges()) {
                    pagerState.springAnimateToPage(targetIndex)
                } else {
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

val LocalMainPagerState = staticCompositionLocalOf<MainPagerState> {
    error("LocalMainPagerState not provided")
}

/**
 * Ref-counted lock preventing the root HorizontalPager from starting a tab swipe
 * while the user's finger is touching protected interactive regions (e.g. timetable grid, submenu pill).
 */
class PagerSwipeLock {
    var lockCount by mutableIntStateOf(0)
        private set
    val isLocked: Boolean get() = lockCount > 0

    fun acquire() {
        lockCount++
    }

    fun release() {
        lockCount = (lockCount - 1).coerceAtLeast(0)
    }
}

val LocalPagerSwipeLock = staticCompositionLocalOf<PagerSwipeLock?> { null }

/**
 * Observes pointer downs at PointerEventPass.Initial without consuming them so child
 * scrollables, clicks, and long-presses work normally while parent pager swipes stay locked.
 */
fun Modifier.lockPagerSwipeOnTouch(lock: PagerSwipeLock?): Modifier {
    if (lock == null) return this
    return this.pointerInput(lock) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            lock.acquire()
            try {
                do {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                } while (event.changes.any { it.pressed })
            } finally {
                lock.release()
            }
        }
    }
}

@Composable
fun rememberStagedBeyondPageCount(maxBeyond: Int): Int {
    val transitionRunning = LocalNavTransitionScope.current.isRunning
    val count = remember { mutableIntStateOf(0) }

    LaunchedEffect(transitionRunning) {
        if (!transitionRunning && count.intValue < maxBeyond) {
            withFrameNanos { }
            count.intValue = 1.coerceAtMost(maxBeyond)
            if (maxBeyond > 1) {
                delay(120)
                withFrameNanos { }
                count.intValue = maxBeyond
            }
        }
    }
    return count.intValue
}
