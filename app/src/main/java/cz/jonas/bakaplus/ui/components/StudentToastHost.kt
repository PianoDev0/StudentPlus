package cz.jonas.bakaplus.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

enum class ToastTone { INFO, SUCCESS, ERROR }

@Immutable
data class ToastMessage(
    val id: Long,
    val text: String,
    val tone: ToastTone
)

/**
 * Custom pill-style toasts matching Toasts.svelte with GPU graphicsLayer animation.
 */
@Composable
fun StudentToastHost(
    toasts: List<ToastMessage>,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (toasts.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 56.dp, start = 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        toasts.forEach { toast ->
            key(toast.id) {
                StudentToastPill(toast = toast, onDismiss = { onDismiss(toast.id) })
            }
        }
    }
}

@Composable
private fun StudentToastPill(
    toast: ToastMessage,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val progressState = animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy),
        label = "toastEnter"
    )

    val bg = when (toast.tone) {
        ToastTone.SUCCESS -> Color(0xFF2563EB)
        ToastTone.ERROR -> Color(0xFFDC2626)
        ToastTone.INFO -> if (sem.isDark) Color(0xFF1E1E24) else Color.White
    }
    val border = when (toast.tone) {
        ToastTone.SUCCESS, ToastTone.ERROR -> Color.White.copy(alpha = 0.22f)
        ToastTone.INFO -> if (sem.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE2E8F0)
    }
    val contentColor = when (toast.tone) {
        ToastTone.SUCCESS, ToastTone.ERROR -> Color.White
        ToastTone.INFO -> if (sem.isDark) Color.White else Color(0xFF1E293B)
    }
    val icon = when (toast.tone) {
        ToastTone.SUCCESS -> Icons.Rounded.Check
        ToastTone.ERROR -> Icons.Rounded.Close
        ToastTone.INFO -> Icons.Rounded.Info
    }
    val iconTint = when (toast.tone) {
        ToastTone.SUCCESS, ToastTone.ERROR -> Color.White
        ToastTone.INFO -> if (sem.isDark) Color.White.copy(alpha = 0.8f) else Color(0xFF2563EB)
    }

    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .widthIn(max = 360.dp)
            .graphicsLayer {
                val p = progressState.value
                alpha = p.coerceIn(0f, 1f)
                translationY = (1f - p) * -28f
                val s = 0.92f + 0.08f * p
                scaleX = s
                scaleY = s
            }
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = when (toast.tone) {
                    ToastTone.SUCCESS -> Color(0xFF2563EB).copy(alpha = 0.35f)
                    ToastTone.ERROR -> Color(0xFFDC2626).copy(alpha = 0.35f)
                    ToastTone.INFO -> Color.Black.copy(alpha = 0.35f)
                },
                spotColor = when (toast.tone) {
                    ToastTone.SUCCESS -> Color(0xFF2563EB).copy(alpha = 0.35f)
                    ToastTone.ERROR -> Color(0xFFDC2626).copy(alpha = 0.35f)
                    ToastTone.INFO -> Color.Black.copy(alpha = 0.35f)
                }
            )
            .background(bg, shape)
            .border(1.dp, border, shape)
            .clickable(onClick = onDismiss)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = toast.text,
            color = contentColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
