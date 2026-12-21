package cz.jonas.bakaplus.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cz.jonas.bakaplus.ui.theme.LocalStudentColors

@Composable
fun rememberShimmerBrush(): Brush {
    val sem = LocalStudentColors.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )
    val base = if (sem.isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFE2E8F0)
    val highlight = if (sem.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFF8FAFC)
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift, 0f),
        end = Offset(shift + 300f, 160f)
    )
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    brush: Brush = rememberShimmerBrush()
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

@Composable
fun TimetableSkeleton(bottomPadding: PaddingValues = PaddingValues(0.dp)) {
    val sem = LocalStudentColors.current
    val brush = rememberShimmerBrush()
    val cardBg = when {
        !sem.isDark -> Color.White
        sem.isAmoled -> Color(0xFF101014)
        else -> Color(0xFF1C1C21)
    }
    val cardBorder = if (sem.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE2E8F0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 8.dp
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShimmerBox(Modifier.width(58.dp).height(40.dp), 12.dp, brush)
            ShimmerBox(Modifier.weight(1f).height(40.dp), 12.dp, brush)
            ShimmerBox(Modifier.width(58.dp).height(40.dp), 12.dp, brush)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(cardBg)
                .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                .padding(6.dp)
        ) {
            TimetableGridSkeleton()
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShimmerBox(Modifier.weight(1f).height(44.dp), 12.dp, brush)
            ShimmerBox(Modifier.weight(1f).height(44.dp), 12.dp, brush)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShimmerBox(Modifier.weight(1f).height(42.dp), 12.dp, brush)
            ShimmerBox(Modifier.weight(1f).height(42.dp), 12.dp, brush)
        }
    }
}

@Composable
fun TimetableGridSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val rowCount = 5
        val gapDp = 6.dp
        val headerHeight = 34.dp
        val availForRows = maxHeight - headerHeight - (gapDp * rowCount)
        val cellSizeDp = (availForRows / rowCount).coerceIn(48.dp, 128.dp)
        val availColsWidth = (maxWidth - 40.dp - gapDp).coerceAtLeast(cellSizeDp)
        val colCount = ((availColsWidth + gapDp) / (cellSizeDp + gapDp)).toInt().coerceIn(4, 9)

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(gapDp)
        ) {
            Column(
                modifier = Modifier.width(40.dp),
                verticalArrangement = Arrangement.spacedBy(gapDp)
            ) {
                ShimmerBox(Modifier.fillMaxWidth().height(headerHeight), 8.dp, brush)
                repeat(rowCount) {
                    ShimmerBox(Modifier.fillMaxWidth().height(cellSizeDp), 12.dp, brush)
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp)),
                horizontalArrangement = Arrangement.spacedBy(gapDp)
            ) {
                repeat(colCount) {
                    Column(
                        modifier = Modifier.width(cellSizeDp),
                        verticalArrangement = Arrangement.spacedBy(gapDp)
                    ) {
                        ShimmerBox(Modifier.width(cellSizeDp).height(headerHeight), 8.dp, brush)
                        repeat(rowCount) {
                            ShimmerBox(Modifier.size(cellSizeDp), 12.dp, brush)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CardListSkeleton(
    count: Int = 6,
    cardHeight: Dp = 64.dp,
    bottomPadding: PaddingValues = PaddingValues(0.dp)
) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 16.dp
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(count) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight),
                cornerRadius = 14.dp,
                brush = brush
            )
        }
    }
}

@Composable
fun MenuGridSkeleton(bottomPadding: PaddingValues = PaddingValues(0.dp)) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 16.dp
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShimmerBox(Modifier.weight(1f).height(94.dp), 14.dp, brush)
                ShimmerBox(Modifier.weight(1f).height(94.dp), 14.dp, brush)
            }
        }
        ShimmerBox(Modifier.fillMaxWidth().height(64.dp), 14.dp, brush)
    }
}
