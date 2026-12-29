package cz.jonas.bakaplus.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class ToastTone { INFO, SUCCESS, ERROR }

@Immutable
data class ToastMessage(
    val id: Long,
    val text: String,
    val tone: ToastTone
)

/**
 * Minimalist single-pill toast host with neutral surfaces and smooth enter/exit transitions.
 */
@Composable
fun StudentToastHost(
    toasts: List<ToastMessage>,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = toasts.lastOrNull()
    var cached by remember { mutableStateOf<ToastMessage?>(null) }
    if (active != null) cached = active

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 54.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = active != null,
            enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { -it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(160)) { -it / 2 }
        ) {
            val toast = active ?: cached ?: return@AnimatedVisibility
            StudentToastPill(toast = toast, onDismiss = { onDismiss(toast.id) })
        }
    }
}

@Composable
private fun StudentToastPill(
    toast: ToastMessage,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    val bg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color.White
    val border = if (sem.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val contentColor = if (sem.isDark) Color.White else Color(0xFF0F172A)
    val icon = when (toast.tone) {
        ToastTone.SUCCESS -> Icons.Rounded.Check
        ToastTone.ERROR -> Icons.Rounded.Close
        ToastTone.INFO -> Icons.Rounded.Info
    }
    val iconTint = when (toast.tone) {
        ToastTone.SUCCESS -> if (sem.isDark) Color(0xFF34D399) else Color(0xFF059669)
        ToastTone.ERROR -> if (sem.isDark) Color(0xFFF87171) else Color(0xFFDC2626)
        ToastTone.INFO -> if (sem.isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF475569)
    }

    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .widthIn(max = 340.dp)
            .shadow(
                elevation = 4.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (sem.isDark) 0.45f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (sem.isDark) 0.45f else 0.14f)
            )
            .clip(shape)
            .background(bg, shape)
            .border(0.75.dp, border, shape)
            .clickable(onClick = onDismiss)
            .padding(horizontal = 13.dp, vertical = 7.5.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = toast.text,
            color = contentColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
