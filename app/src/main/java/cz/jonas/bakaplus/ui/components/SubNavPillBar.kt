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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

data class SubNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Plovoucí podnavigace s viditelným pozadím (bez rekurzivního blur samplingu) a GPU sliding pill indikátorem.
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
                .padding(6.dp)
        ) {
            val pillWidth = maxWidth / items.size
            val pillWidthPx = with(LocalDensity.current) { pillWidth.toPx() }
            val animatedIdxState = animateFloatAsState(
                targetValue = safeIdx.toFloat(),
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
                label = "subNavOffset"
            )

            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = animatedIdxState.value * pillWidthPx }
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
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp))
                            .pointerInput(idx, safeIdx) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    if (idx != safeIdx) haptic("tick")
                                    onSelect(idx)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = contentColor,
                            modifier = Modifier.size(19.dp)
                        )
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
