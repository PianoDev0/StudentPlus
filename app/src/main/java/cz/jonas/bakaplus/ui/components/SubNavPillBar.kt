package cz.jonas.bakaplus.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.navigation.blockPagerHorizontalDrag
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs

data class SubNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val showBadge: Boolean = false
)

/**
 * Floating sub-navigation bar with a visible background, touch-drag scrubbing
 * across tabs, and swipe lock for the parent HorizontalPager.
 */
@Composable
fun SubNavPillBar(
    items: List<SubNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val safeIdx = selectedIndex.coerceIn(0, items.lastIndex)
    val latestOnSelect = rememberUpdatedState(onSelect)
    val latestSafeIdx = rememberUpdatedState(safeIdx)
    val shape = RoundedCornerShape(24.dp)

    val containerColor = if (sem.isDark) Color(0xFF1D1D24).copy(alpha = 0.96f) else Color(0xFFE8EBEF).copy(alpha = 0.96f)
    val borderColor = if (sem.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val activePillBg = if (sem.isDark) Color(0xFF30303B) else Color.White
    val activePillBorder = if (sem.isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.08f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 448.dp)
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = if (sem.isDark) 10.dp else 8.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = if (sem.isDark) 0.6f else 0.16f),
                    spotColor = Color.Black.copy(alpha = if (sem.isDark) 0.6f else 0.16f)
                )
                .background(containerColor, shape)
                .border(1.dp, borderColor, shape)
                .blockPagerHorizontalDrag()
                .padding(6.dp)
        ) {
            val pillWidth = maxWidth / items.size
            val pillWidthPx = with(LocalDensity.current) { pillWidth.toPx() }.coerceAtLeast(1f)
            val maxOffsetPx = pillWidthPx * (items.size - 1).coerceAtLeast(0)

            var isScrubbing by remember { mutableStateOf(false) }
            var dragOffsetPx by remember { mutableFloatStateOf(safeIdx * pillWidthPx) }

            val animatedIdxState = animateFloatAsState(
                targetValue = if (isScrubbing) (dragOffsetPx / pillWidthPx).coerceIn(0f, items.lastIndex.toFloat()) else safeIdx.toFloat(),
                animationSpec = spring(stiffness = if (isScrubbing) Spring.StiffnessHigh else Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
                label = "subNavOffset"
            )
            val pillScaleState = animateFloatAsState(
                targetValue = if (isScrubbing) 1.035f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
                label = "subNavScale"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(items.size, pillWidthPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startX = down.position.x
                            val startSlot = (startX / pillWidthPx).toInt().coerceIn(0, items.lastIndex)
                            var currentSlot = startSlot
                            var movedIntoScrub = false

                            dragOffsetPx = startSlot * pillWidthPx
                            isScrubbing = true
                            if (startSlot != latestSafeIdx.value) {
                                haptic("tick")
                                latestOnSelect.value(startSlot)
                            }
                            down.consume()

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    // Consume every pointer event during a scrub so secondary touches never leak into the pager underneath.
                                    event.changes.forEach { it.consume() }
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        // Release the active pill animation and drain any remaining secondary fingers before starting the next gesture.
                                        isScrubbing = false
                                        while (event.changes.any { it.pressed }) {
                                            val nextEvent = awaitPointerEvent()
                                            nextEvent.changes.forEach { it.consume() }
                                            if (nextEvent.changes.none { it.pressed }) break
                                        }
                                        break
                                    }
                                    if (!movedIntoScrub && abs(change.position.x - startX) > 4f) {
                                        movedIntoScrub = true
                                    }
                                    if (movedIntoScrub) {
                                        dragOffsetPx = (change.position.x - pillWidthPx / 2f).coerceIn(0f, maxOffsetPx)
                                    }
                                    val newSlot = (change.position.x / pillWidthPx).toInt().coerceIn(0, items.lastIndex)
                                    if (newSlot != currentSlot) {
                                        currentSlot = newSlot
                                        haptic("tick")
                                        latestOnSelect.value(newSlot)
                                    }
                                }
                            } finally {
                                isScrubbing = false
                                dragOffsetPx = latestSafeIdx.value * pillWidthPx
                            }
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = animatedIdxState.value * pillWidthPx
                            val s = pillScaleState.value
                            scaleX = s
                            scaleY = s
                        }
                        .width(pillWidth)
                        .fillMaxHeight()
                        .background(activePillBg, RoundedCornerShape(18.dp))
                        .border(1.dp, activePillBorder, RoundedCornerShape(18.dp))
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEachIndexed { idx, item ->
                        val isSelected = idx == safeIdx
                        val contentColor = if (isSelected) {
                            MiuixTheme.colorScheme.onSurface
                        } else {
                            MiuixTheme.colorScheme.onSurfaceVariantSummary
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(19.dp)
                                )
                                if (item.showBadge) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(7.dp)
                                            .background(Color(0xFFEF4444), CircleShape)
                                    )
                                }
                            }
                            Text(
                                text = item.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
