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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
private fun SkeletonCardContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val sem = LocalStudentColors.current
    val cardBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color.White
    val cardBorder = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
    ) {
        content()
    }
}

@Composable
fun TimetableSkeleton(bottomPadding: PaddingValues = PaddingValues(0.dp)) {
    val sem = LocalStudentColors.current
    val brush = rememberShimmerBrush()
    val cardBg = if (!sem.isDark) Color.White else MiuixTheme.colorScheme.surfaceContainer
    val cardBorder = if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)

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
fun MarksSubjectsSkeleton(count: Int = 6) {
    val brush = rememberShimmerBrush()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            SkeletonCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBox(Modifier.size(38.dp), 11.dp, brush)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShimmerBox(Modifier.fillMaxWidth(0.55f).height(14.dp), 6.dp, brush)
                        ShimmerBox(Modifier.fillMaxWidth(0.28f).height(10.dp), 5.dp, brush)
                    }
                    ShimmerBox(Modifier.width(48.dp).height(28.dp), 10.dp, brush)
                }
            }
        }
    }
}

@Composable
fun MarksRecentSkeleton(count: Int = 6) {
    val brush = rememberShimmerBrush()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            SkeletonCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBox(Modifier.size(44.dp), 10.dp, brush)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShimmerBox(Modifier.fillMaxWidth(0.45f).height(13.dp), 6.dp, brush)
                        ShimmerBox(Modifier.fillMaxWidth(0.75f).height(11.dp), 5.dp, brush)
                        ShimmerBox(Modifier.fillMaxWidth(0.38f).height(9.dp), 5.dp, brush)
                    }
                    ShimmerBox(Modifier.size(16.dp), 6.dp, brush)
                }
            }
        }
    }
}

@Composable
fun CertificatesSkeleton() {
    val brush = rememberShimmerBrush()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShimmerBox(Modifier.width(86.dp).height(14.dp), 6.dp, brush)
            ShimmerBox(Modifier.weight(1f).height(1.dp), 1.dp, brush)
        }
        repeat(3) {
            SkeletonCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBox(Modifier.size(46.dp), 12.dp, brush)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ShimmerBox(Modifier.width(92.dp).height(13.dp), 6.dp, brush)
                            ShimmerBox(Modifier.width(54.dp).height(13.dp), 6.dp, brush)
                        }
                        ShimmerBox(Modifier.width(128.dp).height(11.dp), 5.dp, brush)
                    }
                    ShimmerBox(Modifier.size(16.dp), 6.dp, brush)
                }
            }
        }
    }
}

@Composable
fun HomeworksSkeleton(count: Int = 5) {
    val brush = rememberShimmerBrush()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ShimmerBox(Modifier.width(72.dp).height(14.dp).padding(start = 4.dp), 6.dp, brush)
        repeat(count) {
            SkeletonCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    ShimmerBox(Modifier.padding(top = 2.dp).size(20.dp), 999.dp, brush)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ShimmerBox(Modifier.fillMaxWidth(0.42f).height(13.dp), 6.dp, brush)
                            ShimmerBox(Modifier.width(44.dp).height(11.dp), 5.dp, brush)
                        }
                        ShimmerBox(Modifier.fillMaxWidth(0.9f).height(11.dp), 5.dp, brush)
                        ShimmerBox(Modifier.fillMaxWidth(0.62f).height(11.dp), 5.dp, brush)
                    }
                }
            }
        }
    }
}

@Composable
fun KomensSkeleton(count: Int = 6) {
    val brush = rememberShimmerBrush()
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        repeat(count) {
            SkeletonCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(13.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    ShimmerBox(Modifier.size(40.dp), 12.dp, brush)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ShimmerBox(Modifier.fillMaxWidth(0.45f).height(12.dp), 6.dp, brush)
                            ShimmerBox(Modifier.width(56.dp).height(10.dp), 5.dp, brush)
                        }
                        ShimmerBox(Modifier.fillMaxWidth(0.68f).height(13.dp), 6.dp, brush)
                        ShimmerBox(Modifier.fillMaxWidth(0.92f).height(10.dp), 5.dp, brush)
                    }
                }
            }
        }
    }
}

@Composable
fun AbsenceSkeleton() {
    val brush = rememberShimmerBrush()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerBox(Modifier.weight(1f).height(70.dp), 14.dp, brush)
            ShimmerBox(Modifier.weight(1f).height(70.dp), 14.dp, brush)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerBox(Modifier.weight(1f).height(70.dp), 14.dp, brush)
            ShimmerBox(Modifier.weight(1f).height(70.dp), 14.dp, brush)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) { ShimmerBox(Modifier.width(74.dp).height(24.dp), 8.dp, brush) }
        }
        repeat(3) {
            SkeletonCardContainer {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ShimmerBox(Modifier.width(120.dp).height(14.dp), 6.dp, brush)
                        ShimmerBox(Modifier.width(64.dp).height(12.dp), 6.dp, brush)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(5) { ShimmerBox(Modifier.size(40.dp), 10.dp, brush) }
                    }
                }
            }
        }
    }
}

@Composable
fun StravaSkeleton() {
    val brush = rememberShimmerBrush()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Horizontal 7-day picker strip
        SkeletonCardContainer {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(7) {
                    ShimmerBox(Modifier.width(50.dp).height(60.dp), 10.dp, brush)
                }
            }
        }
        // Canteen info card
        SkeletonCardContainer {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShimmerBox(Modifier.size(46.dp), 12.dp, brush)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShimmerBox(Modifier.fillMaxWidth(0.6f).height(14.dp), 6.dp, brush)
                    ShimmerBox(Modifier.fillMaxWidth(0.4f).height(10.dp), 5.dp, brush)
                }
                ShimmerBox(Modifier.width(62.dp).height(26.dp), 8.dp, brush)
            }
        }
        // Konto card
        SkeletonCardContainer {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShimmerBox(Modifier.width(60.dp).height(13.dp), 6.dp, brush)
                ShimmerBox(Modifier.width(96.dp).height(22.dp), 8.dp, brush)
            }
        }
        // Week divider
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShimmerBox(Modifier.weight(1f).height(1.dp), 1.dp, brush)
            ShimmerBox(Modifier.width(100.dp).height(10.dp), 5.dp, brush)
            ShimmerBox(Modifier.weight(1f).height(1.dp), 1.dp, brush)
        }
        // Day rows
        repeat(2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier.padding(top = 4.dp).size(44.dp).clip(CircleShape)
                ) {
                    ShimmerBox(Modifier.fillMaxSize(), 999.dp, brush)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(2) {
                        SkeletonCardContainer {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(13.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ShimmerBox(Modifier.size(20.dp), 999.dp, brush)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        ShimmerBox(Modifier.width(64.dp).height(10.dp), 5.dp, brush)
                                        ShimmerBox(Modifier.width(42.dp).height(10.dp), 5.dp, brush)
                                    }
                                    ShimmerBox(Modifier.fillMaxWidth(0.85f).height(12.dp), 6.dp, brush)
                                    ShimmerBox(Modifier.fillMaxWidth(0.55f).height(10.dp), 5.dp, brush)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistorySkeleton(count: Int = 5) {
    val brush = rememberShimmerBrush()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            SkeletonCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBox(Modifier.size(40.dp), 12.dp, brush)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShimmerBox(Modifier.fillMaxWidth(0.52f).height(14.dp), 6.dp, brush)
                        ShimmerBox(Modifier.fillMaxWidth(0.28f).height(11.dp), 5.dp, brush)
                    }
                    ShimmerBox(Modifier.width(34.dp).height(26.dp), 999.dp, brush)
                }
            }
        }
    }
}

@Composable
fun TransitSkeleton(count: Int = 4) {
    val brush = rememberShimmerBrush()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            SkeletonCardContainer {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ShimmerBox(Modifier.width(124.dp).height(15.dp), 6.dp, brush)
                        ShimmerBox(Modifier.width(64.dp).height(13.dp), 6.dp, brush)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        ShimmerBox(Modifier.width(42.dp).height(18.dp), 6.dp, brush)
                        ShimmerBox(Modifier.fillMaxWidth(0.62f).height(12.dp), 5.dp, brush)
                    }
                }
            }
        }
    }
}

@Composable
fun MeasuresSkeleton(count: Int = 4) {
    val brush = rememberShimmerBrush()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            SkeletonCardContainer {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShimmerBox(Modifier.fillMaxWidth(0.48f).height(14.dp), 6.dp, brush)
                    ShimmerBox(Modifier.fillMaxWidth(0.92f).height(11.dp), 5.dp, brush)
                    ShimmerBox(Modifier.fillMaxWidth(0.65f).height(11.dp), 5.dp, brush)
                    Spacer(Modifier.height(2.dp))
                    ShimmerBox(Modifier.width(74.dp).height(10.dp), 5.dp, brush)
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
