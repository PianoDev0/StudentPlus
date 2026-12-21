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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.ui.theme.LocalPageBackdrop
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.theme.MiuixTheme

data class SubNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Plovoucí podnavigace podle SubNav.svelte s posuvným indikátorem a Miuix blurem.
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
    val backdrop = LocalPageBackdrop.current
    val safeIdx = selectedIndex.coerceIn(0, items.lastIndex)
    val shape = RoundedCornerShape(24.dp)

    val containerColor = when {
        !sem.isDark -> Color(0xFFE4E4E7).copy(alpha = if (backdrop != null) 0.78f else 0.96f)
        sem.isAmoled -> Color(0xFF121215).copy(alpha = if (backdrop != null) 0.74f else 0.96f)
        else -> Color(0xFF202026).copy(alpha = if (backdrop != null) 0.78f else 0.96f)
    }
    val borderColor = if (sem.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val activePillBg = if (sem.isDark) Color(0xFF26262C) else Color.White
    val activePillBorder = if (sem.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)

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
                .clip(shape)
                .then(
                    if (backdrop != null) {
                        Modifier.textureBlur(
                            backdrop = backdrop,
                            shape = shape,
                            colors = BlurColors(listOf(BlendColorEntry(containerColor)))
                        )
                    } else {
                        Modifier.background(containerColor)
                    }
                )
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
                            .pointerInput(idx) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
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
