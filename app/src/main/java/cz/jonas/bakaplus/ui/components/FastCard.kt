package cz.jonas.bakaplus.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.MiuixTheme

val FastCardShape = RoundedCornerShape(16.dp)

/**
 * Lightweight hardware-accelerated RRect card for scrollable lists.
 * Avoids Miuix Card's per-item CompositingStrategy.Offscreen + SDF RuntimeShader overhead.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FastCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MiuixTheme.colorScheme.surfaceContainer,
    borderColor: Color = MiuixTheme.colorScheme.outline.copy(alpha = 0.08f),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactive = onClick != null || onLongClick != null
    val base = modifier
        .then(if (interactive) Modifier.clip(FastCardShape) else Modifier)
        .background(containerColor, FastCardShape)
        .border(0.75.dp, borderColor, FastCardShape)
        .then(
            when {
                onLongClick != null -> Modifier.combinedClickable(
                    onClick = onClick ?: {},
                    onLongClick = onLongClick
                )
                onClick != null -> Modifier.clickable(onClick = onClick)
                else -> Modifier
            }
        )

    Column(modifier = base, content = content)
}
