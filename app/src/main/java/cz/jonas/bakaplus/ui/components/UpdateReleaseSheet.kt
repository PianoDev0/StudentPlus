package cz.jonas.bakaplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import cz.jonas.bakaplus.data.model.LatestReleaseInfo
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private sealed interface ChangelogEntry {
    data class Heading(val text: String) : ChangelogEntry
    data class Bullet(val text: String) : ChangelogEntry
    data class Plain(val text: String) : ChangelogEntry
}

private fun parseChangelogEntries(raw: String): List<ChangelogEntry> {
    if (raw.isBlank()) return emptyList()
    return raw.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { line ->
            when {
                line.startsWith("###") -> {
                    ChangelogEntry.Heading(line.trimStart('#').trim().trimEnd(':'))
                }
                line.startsWith("##") -> {
                    ChangelogEntry.Heading(line.trimStart('#').trim().trimEnd(':'))
                }
                line.startsWith("**") && line.endsWith("**") && line.length > 4 -> {
                    ChangelogEntry.Heading(line.removePrefix("**").removeSuffix("**").trim().trimEnd(':'))
                }
                line.startsWith("**") && line.endsWith(":**") && line.length > 5 -> {
                    ChangelogEntry.Heading(line.removePrefix("**").removeSuffix(":**").trim())
                }
                line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                    val cleaned = line.drop(2).replace("**", "").trim()
                    ChangelogEntry.Bullet(cleaned)
                }
                else -> {
                    ChangelogEntry.Plain(line.replace("**", "").trim())
                }
            }
        }
}

@Composable
fun UpdateReleaseSheet(
    show: Boolean,
    release: LatestReleaseInfo?,
    updateProgress: Int?,
    onInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!show || release == null) return
    val sem = LocalStudentColors.current
    val isUpdating = updateProgress != null
    val versionLabel = release.version.ifBlank { release.tag }.trim().removePrefix("v").removePrefix("V")
    val rawNotes = release.changelog.ifBlank { release.notes }
    val entries = remember(rawNotes) { parseChangelogEntries(rawNotes) }
    val cardBg = if (sem.isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF4F6FA)
    val cardBorder = if (sem.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFE2E8F0)

    Dialog(
        onDismissRequest = { if (!isUpdating) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isUpdating,
            dismissOnClickOutside = !isUpdating
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { if (!isUpdating) onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(sem.sheetBackground)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.16f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp)
                )
            }

            Text(
                text = "Nová verze aplikace",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )

            if (!isUpdating) {
                Text(
                    text = "Je k dispozici nová verze aplikace v$versionLabel. Doporučuji ji nainstalovat pro správné fungování.",
                    fontSize = 13.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )

                if (entries.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardBg)
                            .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        entries.forEach { entry ->
                            when (entry) {
                                is ChangelogEntry.Heading -> {
                                    Text(
                                        text = entry.text.uppercase(),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MiuixTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                is ChangelogEntry.Bullet -> {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 6.dp)
                                                .size(6.dp)
                                                .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.72f), CircleShape)
                                        )
                                        Text(
                                            text = entry.text,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            lineHeight = 17.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                is ChangelogEntry.Plain -> {
                                    Text(
                                        text = entry.text,
                                        fontSize = 12.5.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onInstall,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Stáhnout a nainstalovat",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Později",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                )
            } else {
                val pct = updateProgress.coerceIn(0, 100)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Stahování aktualizace…",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$pct %",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((pct / 100f).coerceIn(0.02f, 1f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(MiuixTheme.colorScheme.onSurface)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Aplikace se během instalace restartuje",
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            }
        }
        }
    }
}
