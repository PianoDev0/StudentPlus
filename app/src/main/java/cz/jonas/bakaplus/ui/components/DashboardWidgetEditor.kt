package cz.jonas.bakaplus.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import cz.jonas.bakaplus.data.repository.DashboardWidgetSize
import cz.jonas.bakaplus.data.repository.DashboardWidgetTile
import cz.jonas.bakaplus.data.repository.DashboardWidgetType
import cz.jonas.bakaplus.data.repository.DashboardWidgetsPrefs
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.screens.timetable.packWidgetRows
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

private fun widgetIcon(type: DashboardWidgetType): ImageVector = when (type) {
    DashboardWidgetType.AVERAGE -> Icons.Rounded.BarChart
    DashboardWidgetType.HOMEWORKS -> Icons.Rounded.CheckBox
    DashboardWidgetType.TRANSIT -> Icons.Rounded.DirectionsBus
    DashboardWidgetType.NEXT_LESSON -> Icons.Rounded.Schedule
    DashboardWidgetType.KOMENS -> Icons.Rounded.Email
    DashboardWidgetType.PERMANENT_BTN -> Icons.Rounded.CalendarMonth
    DashboardWidgetType.DOWNLOAD_BTN -> Icons.Rounded.Download
}

private fun widgetPreviewValue(type: DashboardWidgetType, uiState: AppUiState): String = when (type) {
    DashboardWidgetType.AVERAGE -> if (uiState.isPrivacyBlurred) "•••" else uiState.overallAverage
    DashboardWidgetType.HOMEWORKS -> "${uiState.pendingHomeworkCount} úkolů"
    DashboardWidgetType.TRANSIT -> if (uiState.transitConfig.fromStop != null) "Aktivní trasa" else "Nenastaveno"
    DashboardWidgetType.NEXT_LESSON -> "Rozvrh dne"
    DashboardWidgetType.KOMENS -> "${uiState.unreadMessagesCount} nepřečtených"
    DashboardWidgetType.PERMANENT_BTN -> "Přepínač"
    DashboardWidgetType.DOWNLOAD_BTN -> "Export PNG"
}

@Composable
fun DashboardWidgetEditorDialog(
    show: Boolean,
    uiState: AppUiState,
    onSave: (DashboardWidgetsPrefs) -> Unit,
    onDismiss: () -> Unit
) {
    if (!show) return
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current

    var draftTiles by remember { mutableStateOf(uiState.widgetsPrefs.effectiveLayout()) }
    var selectedType by remember { mutableStateOf<DashboardWidgetType?>(null) }

    LaunchedEffect(show) {
        if (show) {
            draftTiles = uiState.widgetsPrefs.effectiveLayout()
            selectedType = draftTiles.firstOrNull()?.type
        }
    }

    val screenBg = if (sem.isDark) Color.Black else MiuixTheme.colorScheme.surface
    val cardBg = if (sem.isDark) Color(0xFF0E0E10) else MiuixTheme.colorScheme.surfaceContainer
    val tileBg = if (sem.isDark) Color(0xFF18181D) else Color.White
    val subtleBorder = if (sem.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
    val chipNeutralBg = if (sem.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
    val selectedBg = MiuixTheme.colorScheme.onSurface
    val selectedFg = if (sem.isDark) Color.Black else Color.White

    val rows = remember(draftTiles) { packWidgetRows(draftTiles) }
    val selectedIdx = remember(draftTiles, selectedType) {
        draftTiles.indexOfFirst { it.type == selectedType }
    }
    val selectedTile = draftTiles.getOrNull(selectedIdx)
    val availableTypes = remember(draftTiles) {
        val active = draftTiles.map { it.type }.toSet()
        DashboardWidgetType.entries.filter { it !in active }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(screenBg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Horní lišta editoru
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptic("tick")
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Zpět",
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = "Editor widgetů",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            haptic("light")
                            draftTiles = DashboardWidgetsPrefs.defaultLayout()
                            selectedType = draftTiles.firstOrNull()?.type
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Výchozí",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(selectedBg)
                        .clickable {
                            haptic("confirm")
                            onSave(DashboardWidgetsPrefs.fromLayout(draftTiles))
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Uložit",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = selectedFg
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .overScrollVertical(),
                overscrollEffect = null,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "canvas_hint") {
                    Text(
                        text = "Klepnutím vyber widget pro změnu pořadí, velikostí na kartě ho roztáhneš.",
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                // Control-Center plátno (2 sloupce)
                item(key = "editor_canvas") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(cardBg)
                            .border(1.dp, subtleBorder, RoundedCornerShape(20.dp))
                            .padding(12.dp)
                            .animateContentSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (rows.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Žádné aktivní widgety — přidej je níže.",
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        } else {
                            rows.forEach { rowTiles ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowTiles.forEach { tile ->
                                        val isSelected = tile.type == selectedType
                                        val tileHeight = if (tile.size == DashboardWidgetSize.TALL) 124.dp else 64.dp
                                        val canResize = tile.type.supportedSizes.size > 1
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(tileHeight)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(tileBg)
                                                .border(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) selectedBg else subtleBorder,
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .clickable {
                                                    haptic("tick")
                                                    selectedType = tile.type
                                                }
                                                .padding(10.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(end = 26.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = widgetIcon(tile.type),
                                                        contentDescription = null,
                                                        tint = MiuixTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = tile.type.title,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = widgetPreviewValue(tile.type, uiState),
                                                    fontSize = 11.5.sp,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            // Odebrat
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(chipNeutralBg)
                                                    .clickable {
                                                        haptic("light")
                                                        draftTiles = draftTiles.filterNot { it.type == tile.type }
                                                        if (selectedType == tile.type) {
                                                            selectedType = draftTiles.firstOrNull()?.type
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Odebrat",
                                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }

                                            // Cyklování velikosti (1×1 -> 2×1 -> 2×2)
                                            if (canResize) {
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isSelected) selectedBg else chipNeutralBg)
                                                        .clickable {
                                                            haptic("light")
                                                            val sizes = tile.type.supportedSizes
                                                            val nextSize = sizes[(sizes.indexOf(tile.size) + 1) % sizes.size]
                                                            draftTiles = draftTiles.map {
                                                                if (it.type == tile.type) it.copy(size = nextSize) else it
                                                            }
                                                            selectedType = tile.type
                                                        }
                                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.OpenInFull,
                                                        contentDescription = "Změnit velikost",
                                                        tint = if (isSelected) selectedFg else MiuixTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                    Text(
                                                        text = tile.size.label,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) selectedFg else MiuixTheme.colorScheme.onSurface
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = tile.size.label,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                    modifier = Modifier.align(Alignment.BottomEnd)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Ovládací lišta vybraného widgetu
                item(key = "selected_controls") {
                    AnimatedVisibility(visible = selectedTile != null) {
                        val tile = selectedTile ?: return@AnimatedVisibility
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(cardBg)
                                .border(1.dp, subtleBorder, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tile.type.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = tile.type.subtitle,
                                        fontSize = 11.5.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val canMoveUp = selectedIdx > 0
                                    val canMoveDown = selectedIdx in 0 until draftTiles.lastIndex
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(chipNeutralBg)
                                            .clickable(enabled = canMoveUp) {
                                                haptic("light")
                                                val mutable = draftTiles.toMutableList()
                                                val item = mutable.removeAt(selectedIdx)
                                                mutable.add(selectedIdx - 1, item)
                                                draftTiles = mutable
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = "Posunout nahoru",
                                            tint = if (canMoveUp) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.35f),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(chipNeutralBg)
                                            .clickable(enabled = canMoveDown) {
                                                haptic("light")
                                                val mutable = draftTiles.toMutableList()
                                                val item = mutable.removeAt(selectedIdx)
                                                mutable.add(selectedIdx + 1, item)
                                                draftTiles = mutable
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = "Posunout dolů",
                                            tint = if (canMoveDown) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.35f),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(sem.danger.copy(alpha = 0.14f))
                                            .clickable {
                                                haptic("light")
                                                draftTiles = draftTiles.filterNot { it.type == tile.type }
                                                selectedType = draftTiles.firstOrNull()?.type
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Odebrat",
                                            tint = sem.danger,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }

                            if (tile.type.supportedSizes.size > 1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Velikost:",
                                        fontSize = 12.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                    tile.type.supportedSizes.forEach { sz ->
                                        val active = tile.size == sz
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(if (active) selectedBg else chipNeutralBg)
                                                .clickable {
                                                    haptic("light")
                                                    draftTiles = draftTiles.map {
                                                        if (it.type == tile.type) it.copy(size = sz) else it
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = sz.label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) selectedFg else MiuixTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Zásobník dostupných widgetů k přidání
                if (availableTypes.isNotEmpty()) {
                    item(key = "tray_header") {
                        Text(
                            text = "Dostupné widgety",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                        )
                    }

                    items(availableTypes, key = { "avail_${it.id}" }) { type ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(cardBg)
                                .border(1.dp, subtleBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    haptic("light")
                                    draftTiles = draftTiles + DashboardWidgetTile(type, type.defaultSize)
                                    selectedType = type
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(chipNeutralBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = widgetIcon(type),
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = type.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = type.subtitle,
                                    fontSize = 11.5.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(selectedBg)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Přidat",
                                    tint = selectedFg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Přidat",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = selectedFg
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
