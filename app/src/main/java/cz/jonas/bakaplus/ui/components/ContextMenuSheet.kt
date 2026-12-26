package cz.jonas.bakaplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Immutable
data class ContextMenuAction(
    val label: String,
    val sublabel: String? = null,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val primary: Boolean = false,
    val onSelect: () -> Unit
)

@Immutable
data class ContextMenuState(
    val title: String,
    val subtitle: String = "",
    val actions: List<ContextMenuAction>
)

/**
 * Shared bottom context menu sheet for long-press actions (1:1 with ContextMenuModal.svelte).
 */
@Composable
fun StudentContextMenuSheet(
    state: ContextMenuState?,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val sheetBg = if (sem.isDark) Color.Black else Color.White
    val rowBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFF8FAFC)
    val rowBorder = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    OverlayBottomSheet(
        show = state != null,
        title = state?.title ?: "",
        backgroundColor = sheetBg,
        onDismissRequest = onDismiss
    ) {
        if (state != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.subtitle.isNotBlank()) {
                    Text(
                        text = state.subtitle,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                }
                state.actions.forEach { action ->
                    val accent = when {
                        action.destructive -> sem.danger
                        action.primary -> sem.accentBlue
                        else -> MiuixTheme.colorScheme.onSurface
                    }
                    val iconBg = when {
                        action.destructive -> sem.danger.copy(alpha = 0.14f)
                        action.primary -> sem.accentBlue.copy(alpha = 0.14f)
                        else -> MiuixTheme.colorScheme.surfaceContainerHigh
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(rowBg, RoundedCornerShape(14.dp))
                            .border(0.75.dp, rowBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                haptic("tick")
                                onDismiss()
                                action.onSelect()
                            }
                            .padding(horizontal = 13.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(iconBg, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = action.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (action.destructive) sem.danger else if (action.primary) sem.accentBlue else MiuixTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!action.sublabel.isNullOrBlank()) {
                                Text(
                                    text = action.sublabel,
                                    fontSize = 11.5.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
