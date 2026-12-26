package cz.jonas.bakaplus.ui.components

import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Shared Svelte 1:1 sweeping shimmer progress (1.2s ease-in-out).
 * Read exclusively inside the draw phase (drawWithCache -> onDrawBehind) so
 * zero Compose recompositions occur per frame on Snapdragon 732G.
 */
@Composable
fun rememberShimmerAlphaState(): State<Float> {
    val transition = rememberInfiniteTransition(label = "shimmer")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerSweep"
    )
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    alphaState: State<Float> = rememberShimmerAlphaState()
) {
    val sem = LocalStudentColors.current
    val baseColor = if (sem.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.055f)
    val highlightColor = if (sem.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.65f)
    val baseArgb = baseColor.toArgb()
    // Pre-composite peak over base so a single CLAMP LinearGradient draw matches 2-pass SRC_OVER identically
    // with half the GPU fill-rate and draw calls per box.
    val peakArgb = highlightColor.compositeOver(baseColor).toArgb()
    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }.coerceAtLeast(360f)
    val posX = remember { floatArrayOf(0f) }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                posX[0] = coords.positionInWindow().x
            }
            .drawWithCache {
                val crPx = cornerRadius.toPx()
                val bandWidth = (screenWidthPx * 0.75f).coerceAtLeast(240f)
                val shader = LinearGradient(
                    0f, 0f, bandWidth, 0f,
                    intArrayOf(baseArgb, peakArgb, baseArgb),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                val matrix = Matrix()
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.shader = shader
                    style = Paint.Style.FILL
                }
                onDrawBehind {
                    val p = alphaState.value
                    val sweepX = (-bandWidth) + p * (screenWidthPx + bandWidth) - posX[0]
                    matrix.setTranslate(sweepX, 0f)
                    shader.setLocalMatrix(matrix)
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, crPx, crPx, paint)
                    }
                }
            }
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
    val alpha = rememberShimmerAlphaState()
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
            ShimmerBox(Modifier.width(58.dp).height(40.dp), 12.dp, alpha)
            ShimmerBox(Modifier.weight(1f).height(40.dp), 12.dp, alpha)
            ShimmerBox(Modifier.width(58.dp).height(40.dp), 12.dp, alpha)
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
            TimetableGridSkeleton(alphaState = alpha)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShimmerBox(Modifier.weight(1f).height(44.dp), 12.dp, alpha)
            ShimmerBox(Modifier.weight(1f).height(44.dp), 12.dp, alpha)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShimmerBox(Modifier.weight(1f).height(42.dp), 12.dp, alpha)
            ShimmerBox(Modifier.weight(1f).height(42.dp), 12.dp, alpha)
        }
    }
}

@Composable
fun TimetableGridSkeleton(
    modifier: Modifier = Modifier,
    alphaState: State<Float> = rememberShimmerAlphaState()
) {
    val sem = LocalStudentColors.current
    val baseColor = if (sem.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.055f)
    val highlightColor = if (sem.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.65f)
    val baseArgb = baseColor.toArgb()
    val peakArgb = highlightColor.compositeOver(baseColor).toArgb()

    // Draw the entire skeleton grid inside a single draw node with one LinearGradient shader
    // and one setLocalMatrix update per frame instead of ~45 separate ShimmerBox nodes/shaders.
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val rowCount = 5
                val gapPx = 6.dp.toPx()
                val headerHeightPx = 34.dp.toPx()
                val dayColWidthPx = 40.dp.toPx()
                val headerRadiusPx = 8.dp.toPx()
                val cellRadiusPx = 12.dp.toPx()
                val availForRows = (size.height - headerHeightPx - gapPx * rowCount).coerceAtLeast(48.dp.toPx() * rowCount)
                val cellSizePx = (availForRows / rowCount).coerceIn(48.dp.toPx(), 128.dp.toPx())
                val availColsWidth = (size.width - dayColWidthPx - gapPx).coerceAtLeast(cellSizePx)
                val colCount = ((availColsWidth + gapPx) / (cellSizePx + gapPx)).toInt().coerceIn(4, 9)
                val gridRightPx = size.width

                val bandWidth = (size.width * 0.75f).coerceAtLeast(240f)
                val shader = LinearGradient(
                    0f, 0f, bandWidth, 0f,
                    intArrayOf(baseArgb, peakArgb, baseArgb),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                val matrix = Matrix()
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.shader = shader
                    style = Paint.Style.FILL
                }
                val startX = dayColWidthPx + gapPx
                val rowStartY = headerHeightPx + gapPx

                onDrawBehind {
                    val p = alphaState.value
                    val sweepX = (-bandWidth) + p * (size.width + bandWidth)
                    matrix.setTranslate(sweepX, 0f)
                    shader.setLocalMatrix(matrix)

                    drawIntoCanvas { canvas ->
                        val nc = canvas.nativeCanvas
                        // Day column header & rows
                        nc.drawRoundRect(0f, 0f, dayColWidthPx, headerHeightPx, headerRadiusPx, headerRadiusPx, paint)
                        for (r in 0 until rowCount) {
                            val top = rowStartY + r * (cellSizePx + gapPx)
                            nc.drawRoundRect(0f, top, dayColWidthPx, top + cellSizePx, cellRadiusPx, cellRadiusPx, paint)
                        }
                        // Lesson columns (clipped cleanly at the grid right edge)
                        nc.save()
                        nc.clipRect(startX, 0f, gridRightPx, size.height)
                        for (c in 0 until colCount) {
                            val left = startX + c * (cellSizePx + gapPx)
                            val right = left + cellSizePx
                            nc.drawRoundRect(left, 0f, right, headerHeightPx, headerRadiusPx, headerRadiusPx, paint)
                            for (r in 0 until rowCount) {
                                val top = rowStartY + r * (cellSizePx + gapPx)
                                nc.drawRoundRect(left, top, right, top + cellSizePx, cellRadiusPx, cellRadiusPx, paint)
                            }
                        }
                        nc.restore()
                    }
                }
            }
    )
}

@Composable
fun MarksSubjectsSkeleton(count: Int = 6) {
    val alpha = rememberShimmerAlphaState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            SkeletonCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBox(Modifier.size(38.dp), 11.dp, alpha)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShimmerBox(Modifier.fillMaxWidth(0.55f).height(14.dp), 6.dp, alpha)
                        ShimmerBox(Modifier.fillMaxWidth(0.28f).height(10.dp), 5.dp, alpha)
                    }
                    ShimmerBox(Modifier.width(48.dp).height(28.dp), 10.dp, alpha)
                }
            }
        }
    }
}

@Composable
fun MarksRecentSkeleton(count: Int = 6) {
    val alpha = rememberShimmerAlphaState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            SkeletonCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBox(Modifier.size(44.dp), 10.dp, alpha)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShimmerBox(Modifier.fillMaxWidth(0.45f).height(13.dp), 6.dp, alpha)
                        ShimmerBox(Modifier.fillMaxWidth(0.75f).height(11.dp), 5.dp, alpha)
                        ShimmerBox(Modifier.fillMaxWidth(0.38f).height(9.dp), 5.dp, alpha)
                    }
                    ShimmerBox(Modifier.size(16.dp), 6.dp, alpha)
                }
            }
        }
    }
}

@Composable
fun CertificatesSkeleton() {
    val alpha = rememberShimmerAlphaState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShimmerBox(Modifier.width(86.dp).height(14.dp), 6.dp, alpha)
            ShimmerBox(Modifier.weight(1f).height(1.dp), 1.dp, alpha)
        }
        repeat(3) {
            SkeletonCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBox(Modifier.size(46.dp), 12.dp, alpha)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ShimmerBox(Modifier.width(92.dp).height(13.dp), 6.dp, alpha)
                            ShimmerBox(Modifier.width(54.dp).height(13.dp), 6.dp, alpha)
                        }
                        ShimmerBox(Modifier.width(128.dp).height(11.dp), 5.dp, alpha)
                    }
                    ShimmerBox(Modifier.size(16.dp), 6.dp, alpha)
                }
            }
        }
    }
}

@Composable
fun HomeworksSkeleton(count: Int = 5) {
    val alpha = rememberShimmerAlphaState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ShimmerBox(Modifier.width(72.dp).height(14.dp).padding(start = 4.dp), 6.dp, alpha)
        repeat(count) {
            SkeletonCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    ShimmerBox(Modifier.padding(top = 2.dp).size(20.dp), 999.dp, alpha)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ShimmerBox(Modifier.fillMaxWidth(0.42f).height(13.dp), 6.dp, alpha)
                            ShimmerBox(Modifier.width(44.dp).height(11.dp), 5.dp, alpha)
                        }
                        ShimmerBox(Modifier.fillMaxWidth(0.9f).height(11.dp), 5.dp, alpha)
                        ShimmerBox(Modifier.fillMaxWidth(0.62f).height(11.dp), 5.dp, alpha)
                    }
                }
            }
        }
    }
}

@Composable
fun KomensSkeleton(count: Int = 6) {
    val alpha = rememberShimmerAlphaState()
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        repeat(count) {
            SkeletonCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(13.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    ShimmerBox(Modifier.size(40.dp), 12.dp, alpha)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ShimmerBox(Modifier.fillMaxWidth(0.45f).height(12.dp), 6.dp, alpha)
                            ShimmerBox(Modifier.width(56.dp).height(10.dp), 5.dp, alpha)
                        }
                        ShimmerBox(Modifier.fillMaxWidth(0.68f).height(13.dp), 6.dp, alpha)
                        ShimmerBox(Modifier.fillMaxWidth(0.92f).height(10.dp), 5.dp, alpha)
                    }
                }
            }
        }
    }
}

@Composable
fun AbsenceSkeleton() {
    val alpha = rememberShimmerAlphaState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerBox(Modifier.weight(1f).height(70.dp), 14.dp, alpha)
            ShimmerBox(Modifier.weight(1f).height(70.dp), 14.dp, alpha)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerBox(Modifier.weight(1f).height(70.dp), 14.dp, alpha)
            ShimmerBox(Modifier.weight(1f).height(70.dp), 14.dp, alpha)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) { ShimmerBox(Modifier.width(74.dp).height(24.dp), 8.dp, alpha) }
        }
        repeat(3) {
            SkeletonCardContainer {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ShimmerBox(Modifier.width(120.dp).height(14.dp), 6.dp, alpha)
                        ShimmerBox(Modifier.width(64.dp).height(12.dp), 6.dp, alpha)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(5) { ShimmerBox(Modifier.size(40.dp), 10.dp, alpha) }
                    }
                }
            }
        }
    }
}

@Composable
fun StravaSkeleton() {
    val alpha = rememberShimmerAlphaState()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Horizontal 7-day picker strip
        SkeletonCardContainer {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(7) {
                    ShimmerBox(Modifier.width(50.dp).height(60.dp), 10.dp, alpha)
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
                ShimmerBox(Modifier.size(46.dp), 12.dp, alpha)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShimmerBox(Modifier.fillMaxWidth(0.6f).height(14.dp), 6.dp, alpha)
                    ShimmerBox(Modifier.fillMaxWidth(0.4f).height(10.dp), 5.dp, alpha)
                }
                ShimmerBox(Modifier.width(62.dp).height(26.dp), 8.dp, alpha)
            }
        }
        // Konto card
        SkeletonCardContainer {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShimmerBox(Modifier.width(60.dp).height(13.dp), 6.dp, alpha)
                ShimmerBox(Modifier.width(96.dp).height(22.dp), 8.dp, alpha)
            }
        }
        // Week divider
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShimmerBox(Modifier.weight(1f).height(1.dp), 1.dp, alpha)
            ShimmerBox(Modifier.width(100.dp).height(10.dp), 5.dp, alpha)
            ShimmerBox(Modifier.weight(1f).height(1.dp), 1.dp, alpha)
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
                    ShimmerBox(Modifier.fillMaxSize(), 999.dp, alpha)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(2) {
                        SkeletonCardContainer {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(13.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ShimmerBox(Modifier.size(20.dp), 999.dp, alpha)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        ShimmerBox(Modifier.width(64.dp).height(10.dp), 5.dp, alpha)
                                        ShimmerBox(Modifier.width(42.dp).height(10.dp), 5.dp, alpha)
                                    }
                                    ShimmerBox(Modifier.fillMaxWidth(0.85f).height(12.dp), 6.dp, alpha)
                                    ShimmerBox(Modifier.fillMaxWidth(0.55f).height(10.dp), 5.dp, alpha)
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
    val alpha = rememberShimmerAlphaState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            SkeletonCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBox(Modifier.size(40.dp), 12.dp, alpha)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShimmerBox(Modifier.fillMaxWidth(0.52f).height(14.dp), 6.dp, alpha)
                        ShimmerBox(Modifier.fillMaxWidth(0.28f).height(11.dp), 5.dp, alpha)
                    }
                    ShimmerBox(Modifier.width(34.dp).height(26.dp), 999.dp, alpha)
                }
            }
        }
    }
}

@Composable
fun TransitSkeleton(count: Int = 4) {
    val alpha = rememberShimmerAlphaState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            SkeletonCardContainer {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ShimmerBox(Modifier.width(124.dp).height(15.dp), 6.dp, alpha)
                        ShimmerBox(Modifier.width(64.dp).height(13.dp), 6.dp, alpha)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        ShimmerBox(Modifier.width(42.dp).height(18.dp), 6.dp, alpha)
                        ShimmerBox(Modifier.fillMaxWidth(0.62f).height(12.dp), 5.dp, alpha)
                    }
                }
            }
        }
    }
}

@Composable
fun MeasuresSkeleton(count: Int = 4) {
    val alpha = rememberShimmerAlphaState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            SkeletonCardContainer {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShimmerBox(Modifier.fillMaxWidth(0.48f).height(14.dp), 6.dp, alpha)
                    ShimmerBox(Modifier.fillMaxWidth(0.92f).height(11.dp), 5.dp, alpha)
                    ShimmerBox(Modifier.fillMaxWidth(0.65f).height(11.dp), 5.dp, alpha)
                    Spacer(Modifier.height(2.dp))
                    ShimmerBox(Modifier.width(74.dp).height(10.dp), 5.dp, alpha)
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
    val alpha = rememberShimmerAlphaState()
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
                alphaState = alpha
            )
        }
    }
}

@Composable
fun MenuGridSkeleton(bottomPadding: PaddingValues = PaddingValues(0.dp)) {
    val alpha = rememberShimmerAlphaState()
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
                ShimmerBox(Modifier.weight(1f).height(94.dp), 14.dp, alpha)
                ShimmerBox(Modifier.weight(1f).height(94.dp), 14.dp, alpha)
            }
        }
        ShimmerBox(Modifier.fillMaxWidth().height(64.dp), 14.dp, alpha)
    }
}
