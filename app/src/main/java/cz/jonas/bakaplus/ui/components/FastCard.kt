package cz.jonas.bakaplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
@Composable
fun FastCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MiuixTheme.colorScheme.surfaceContainer,
    borderColor: Color = MiuixTheme.colorScheme.outline.copy(alpha = 0.08f),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = modifier
        .then(if (onClick != null) Modifier.clip(FastCardShape) else Modifier)
        .background(containerColor, FastCardShape)
        .border(0.75.dp, borderColor, FastCardShape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Column(modifier = base, content = content)
}
