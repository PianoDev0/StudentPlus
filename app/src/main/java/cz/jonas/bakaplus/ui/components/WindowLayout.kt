package cz.jonas.bakaplus.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class WindowLayoutInfo(
    val widthDp: Int,
    val heightDp: Int
) {
    val isExpandedWidth: Boolean get() = widthDp >= 640
    val isTabletWidth: Boolean get() = widthDp >= 840
    val isCompactHeight: Boolean get() = heightDp <= 500
}

val LocalWindowLayout = compositionLocalOf { WindowLayoutInfo(412, 915) }

fun Modifier.responsiveContentWidth(maxWidth: Dp = 760.dp): Modifier =
    this.widthIn(max = maxWidth)

@Composable
fun ResponsiveCenterContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 760.dp,
    content: @Composable (Modifier) -> Unit
) {
    val layout = LocalWindowLayout.current
    if (layout.isExpandedWidth) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            content(Modifier.fillMaxWidth().widthIn(max = maxWidth))
        }
    } else {
        content(modifier.fillMaxWidth())
    }
}
