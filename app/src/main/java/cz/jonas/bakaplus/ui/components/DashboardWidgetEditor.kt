package cz.jonas.bakaplus.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import cz.jonas.bakaplus.data.repository.DashboardWidgetSize
import cz.jonas.bakaplus.data.repository.DashboardWidgetTile
import cz.jonas.bakaplus.data.repository.DashboardWidgetType
import cz.jonas.bakaplus.data.repository.DashboardWidgetsPrefs
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import kotlin.math.roundToInt

private data class EditorSlot(
    val tile: DashboardWidgetTile,
    val index: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

private fun computeEditorSlots(
    tiles: List<DashboardWidgetTile>,
    canvasWidthPx: Float,
    gapPx: Float,
    cellHeightPx: Float
): Pair<List<EditorSlot>, Float> {
    if (tiles.isEmpty()) return emptyList<EditorSlot>() to 0f
    val colWidthPx = ((canvasWidthPx - gapPx) / 2f).coerceAtLeast(1f)
    val slots = ArrayList<EditorSlot>(tiles.size)
    var curRow = 0
    var curCol = 0

    tiles.forEachIndexed { idx, tile ->
        if (tile.size.colSpan >= 2) {
            if (curCol != 0) {
                curRow += 1
                curCol = 0
            }
            val y = curRow * (cellHeightPx + gapPx)
            val h = if (tile.size.rowSpan >= 2) cellHeightPx * 2f + gapPx else cellHeightPx
            slots.add(EditorSlot(tile = tile, index = idx, x = 0f, y = y, w = canvasWidthPx, h = h))
            curRow += tile.size.rowSpan
        } else {
            val x = if (curCol == 0) 0f else colWidthPx + gapPx
            val y = curRow * (cellHeightPx + gapPx)
            slots.add(EditorSlot(tile = tile, index = idx, x = x, y = y, w = colWidthPx, h = cellHeightPx))
            if (curCol == 0) {
                curCol = 1
            } else {
                curCol = 0
                curRow += 1
            }
        }
    }
    val totalRows = if (curCol > 0) curRow + 1 else curRow
    val totalHeightPx = if (totalRows > 0) totalRows * cellHeightPx + (totalRows - 1) * gapPx else 0f
    return slots to totalHeightPx
}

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
    var draggingType by remember { mutableStateOf<DashboardWidgetType?>(null) }
    var dragOrigin by remember { mutableStateOf(Offset.Zero) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }
    var lastSwapAtMs by remember { mutableLongStateOf(0L) }
    var resizingType by remember { mutableStateOf<DashboardWidgetType?>(null) }
    var resizeStartSize by remember { mutableStateOf(Offset.Zero) }
    var resizeDelta by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(show) {
        if (show) {
            draftTiles = uiState.widgetsPrefs.effectiveLayout()
            selectedType = draftTiles.firstOrNull()?.type
            draggingType = null
            resizingType = null
        }
    }

    val screenBg = if (sem.isDark) Color.Black else MiuixTheme.colorScheme.surface
    val cardBg = if (sem.isDark) Color(0xFF0E0E10) else MiuixTheme.colorScheme.surfaceContainer
    val tileBg = if (sem.isDark) Color(0xFF18181D) else Color.White
    val subtleBorder = if (sem.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
    val chipNeutralBg = if (sem.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
    val selectedBg = MiuixTheme.colorScheme.onSurface
    val selectedFg = if (sem.isDark) Color.Black else Color.White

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
                            onSave(uiState.widgetsPrefs.withLayout(draftTiles))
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

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .overScrollVertical(),
                userScrollEnabled = draggingType == null && resizingType == null,
                overscrollEffect = null,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "canvas_hint") {
                    Text(
                        text = "Přetáhni widget pro změnu pořadí, za pravý dolní roh ho roztáhneš.",
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                // Control-Center plátno (2 sloupce s drag-to-reorder a tažením rohu pro velikost)
                item(key = "editor_canvas") {
                    val density = LocalDensity.current
                    val gapPx = remember(density) { with(density) { 8.dp.toPx() } }
                    val cellHeightPx = remember(density) { with(density) { 68.dp.toPx() } }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(cardBg)
                            .border(1.dp, subtleBorder, RoundedCornerShape(20.dp))
                            .padding(12.dp)
                    ) {
                        if (draftTiles.isEmpty()) {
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
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize()
                            ) {
                                val canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                                val colWidthPx = ((canvasWidthPx - gapPx) / 2f).coerceAtLeast(1f)
                                val (slots, totalHeightPx) = remember(draftTiles, canvasWidthPx, gapPx, cellHeightPx) {
                                    computeEditorSlots(draftTiles, canvasWidthPx, gapPx, cellHeightPx)
                                }
                                val totalHeightDp = with(density) { totalHeightPx.toDp() }
                                val latestDraftTiles by rememberUpdatedState(draftTiles)
                                val latestSlots by rememberUpdatedState(slots)
                                val latestCanvasW by rememberUpdatedState(canvasWidthPx)
                                val latestColW by rememberUpdatedState(colWidthPx)
                                val latestCellH by rememberUpdatedState(cellHeightPx)
                                val latestDraggingType by rememberUpdatedState(draggingType)
                                val latestResizingType by rememberUpdatedState(resizingType)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(totalHeightDp)
                                ) {
                                    // Ghost drop-target / snap-target slot pro přetahovaný nebo roztahovaný widget
                                    val activeGhostType = draggingType ?: resizingType
                                    val ghostSlot = slots.firstOrNull { it.tile.type == activeGhostType }
                                    if (ghostSlot != null) {
                                        val gx by animateFloatAsState(
                                            targetValue = ghostSlot.x,
                                            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                            label = "ghost_x"
                                        )
                                        val gy by animateFloatAsState(
                                            targetValue = ghostSlot.y,
                                            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                            label = "ghost_y"
                                        )
                                        val gw by animateFloatAsState(
                                            targetValue = ghostSlot.w,
                                            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                            label = "ghost_w"
                                        )
                                        val gh by animateFloatAsState(
                                            targetValue = ghostSlot.h,
                                            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                            label = "ghost_h"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .offset { IntOffset(gx.roundToInt(), gy.roundToInt()) }
                                                .size(
                                                    width = with(density) { gw.toDp() },
                                                    height = with(density) { gh.toDp() }
                                                )
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(selectedBg.copy(alpha = 0.05f))
                                                .border(
                                                    width = 1.5.dp,
                                                    color = selectedBg.copy(alpha = 0.30f),
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                        )
                                    }

                                    slots.forEach { slot ->
                                        key(slot.tile.type) {
                                            val tile = slot.tile
                                            val latestSlot by rememberUpdatedState(slot)
                                            val isDragging = draggingType == tile.type
                                            val isResizing = resizingType == tile.type
                                            val isSelected = selectedType == tile.type
                                            val canResize = tile.type.supportedSizes.size > 1

                                            var tileCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                                            var dragStartRoot by remember { mutableStateOf(Offset.Zero) }
                                            var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                                            var resizeStartRoot by remember { mutableStateOf(Offset.Zero) }
                                            var resizeStartedInRightCol by remember { mutableStateOf(false) }

                                            val animX by animateFloatAsState(
                                                targetValue = slot.x,
                                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                                                label = "tile_x"
                                            )
                                            val animY by animateFloatAsState(
                                                targetValue = slot.y,
                                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                                                label = "tile_y"
                                            )
                                            val animW by animateFloatAsState(
                                                targetValue = slot.w,
                                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                                                label = "tile_w"
                                            )
                                            val animH by animateFloatAsState(
                                                targetValue = slot.h,
                                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                                                label = "tile_h"
                                            )

                                            val liveResizeW = (resizeStartSize.x + (if (resizeStartedInRightCol && tile.size == DashboardWidgetSize.COMPACT) maxOf(resizeDelta.x, -resizeDelta.x * 0.9f) else resizeDelta.x))
                                                .coerceIn(colWidthPx * 0.85f, canvasWidthPx)
                                            val liveResizeH = (resizeStartSize.y + resizeDelta.y)
                                                .coerceIn(cellHeightPx * 0.85f, cellHeightPx * 2f + gapPx)

                                            val drawW = if (isResizing) liveResizeW else animW
                                            val drawH = if (isResizing) liveResizeH else animH
                                            val drawX = when {
                                                isDragging -> dragOrigin.x + dragDelta.x
                                                isResizing -> slot.x.coerceAtMost((canvasWidthPx - drawW).coerceAtLeast(0f))
                                                else -> animX
                                            }
                                            val drawY = if (isDragging) dragOrigin.y + dragDelta.y else animY

                                            val tileScale by animateFloatAsState(
                                                targetValue = if (isDragging) 1.04f else 1f,
                                                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
                                                label = "tile_scale"
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .offset { IntOffset(drawX.roundToInt(), drawY.roundToInt()) }
                                                    .size(
                                                        width = with(density) { drawW.toDp() },
                                                        height = with(density) { drawH.toDp() }
                                                    )
                                                    .onGloballyPositioned { tileCoords = it }
                                                    .zIndex(if (isDragging) 10f else if (isResizing) 9f else if (isSelected) 2f else 1f)
                                                    .graphicsLayer {
                                                        scaleX = tileScale
                                                        scaleY = tileScale
                                                    }
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(tileBg)
                                                    .border(
                                                        width = if (isDragging || isResizing || isSelected) 1.5.dp else 1.dp,
                                                        color = if (isDragging || isResizing || isSelected) selectedBg else subtleBorder,
                                                        shape = RoundedCornerShape(14.dp)
                                                    )
                                                    .pointerInput(tile.type) {
                                                        detectDragGestures(
                                                            onDragStart = { startOffset ->
                                                                if (latestResizingType != null) return@detectDragGestures
                                                                draggingType = tile.type
                                                                selectedType = tile.type
                                                                dragOrigin = Offset(latestSlot.x, latestSlot.y)
                                                                dragStartRoot = tileCoords?.localToRoot(startOffset) ?: Offset.Zero
                                                                dragDelta = Offset.Zero
                                                                haptic("medium")
                                                            },
                                                            onDrag = { change, _ ->
                                                                if (latestDraggingType != tile.type) return@detectDragGestures
                                                                change.consume()
                                                                val curRoot = tileCoords?.localToRoot(change.position) ?: return@detectDragGestures
                                                                dragDelta = curRoot - dragStartRoot
                                                                val centerX = dragOrigin.x + dragDelta.x + latestSlot.w / 2f
                                                                val centerY = dragOrigin.y + dragDelta.y + latestSlot.h / 2f
                                                                val now = SystemClock.uptimeMillis()
                                                                if (now - lastSwapAtMs >= 110L) {
                                                                    val hit = latestSlots.firstOrNull { cand ->
                                                                        if (cand.tile.type == tile.type) return@firstOrNull false
                                                                        val padX = cand.w * 0.12f
                                                                        val padY = cand.h * 0.12f
                                                                        centerX in (cand.x + padX)..(cand.x + cand.w - padX) &&
                                                                            centerY in (cand.y + padY)..(cand.y + cand.h - padY)
                                                                    }
                                                                    if (hit != null) {
                                                                        val curList = latestDraftTiles.toMutableList()
                                                                        val fromIdx = curList.indexOfFirst { it.type == tile.type }
                                                                        val toIdx = hit.index.coerceIn(0, curList.lastIndex)
                                                                        if (fromIdx != -1 && fromIdx != toIdx) {
                                                                            val moved = curList.removeAt(fromIdx)
                                                                            curList.add(toIdx, moved)
                                                                            draftTiles = curList
                                                                            lastSwapAtMs = now
                                                                            haptic("tick")
                                                                        }
                                                                    }
                                                                }
                                                            },
                                                            onDragEnd = {
                                                                if (latestDraggingType == tile.type) {
                                                                    draggingType = null
                                                                    dragDelta = Offset.Zero
                                                                }
                                                            },
                                                            onDragCancel = {
                                                                if (latestDraggingType == tile.type) {
                                                                    draggingType = null
                                                                    dragDelta = Offset.Zero
                                                                }
                                                            }
                                                        )
                                                    }
                                                    .clickable {
                                                        haptic("tick")
                                                        selectedType = tile.type
                                                    }
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(start = 10.dp, top = 10.dp, end = 34.dp, bottom = 10.dp),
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
                                                        .padding(top = 8.dp, end = 8.dp)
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

                                                // Pravý dolní roh (Control-Center oblouk + štítek velikosti): tažením nebo klepnutím měníš velikost
                                                if (canResize) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .widthIn(min = 56.dp)
                                                            .heightIn(min = 40.dp)
                                                            .onGloballyPositioned { handleCoords = it }
                                                            .pointerInput(tile.type) {
                                                                detectDragGestures(
                                                                    onDragStart = { startOffset ->
                                                                        if (latestDraggingType != null) return@detectDragGestures
                                                                        resizingType = tile.type
                                                                        selectedType = tile.type
                                                                        resizeStartSize = Offset(latestSlot.w, latestSlot.h)
                                                                        resizeStartRoot = handleCoords?.localToRoot(startOffset) ?: Offset.Zero
                                                                        resizeStartedInRightCol = latestSlot.x > 1f
                                                                        resizeDelta = Offset.Zero
                                                                        haptic("light")
                                                                    },
                                                                    onDrag = { change, _ ->
                                                                        if (latestResizingType != tile.type) return@detectDragGestures
                                                                        change.consume()
                                                                        val curRoot = handleCoords?.localToRoot(change.position) ?: return@detectDragGestures
                                                                        val delta = curRoot - resizeStartRoot
                                                                        resizeDelta = delta
                                                                        val currentSize = latestSlot.tile.size
                                                                        val effectiveDx = if (resizeStartedInRightCol && currentSize == DashboardWidgetSize.COMPACT) {
                                                                            maxOf(delta.x, -delta.x * 0.9f)
                                                                        } else delta.x
                                                                        val liveW = (resizeStartSize.x + effectiveDx).coerceIn(latestColW * 0.85f, latestCanvasW)
                                                                        val liveH = (resizeStartSize.y + delta.y).coerceIn(latestCellH * 0.85f, latestCellH * 2f + gapPx)
                                                                        val wantsTall = liveH > latestCellH * 1.32f
                                                                        val wantsWide = liveW > latestColW * 1.28f
                                                                        val supported = tile.type.supportedSizes
                                                                        val targetSize = when {
                                                                            wantsTall && DashboardWidgetSize.TALL in supported -> DashboardWidgetSize.TALL
                                                                            wantsWide && DashboardWidgetSize.WIDE in supported -> DashboardWidgetSize.WIDE
                                                                            !wantsWide && DashboardWidgetSize.COMPACT in supported -> DashboardWidgetSize.COMPACT
                                                                            !wantsTall && DashboardWidgetSize.WIDE in supported -> DashboardWidgetSize.WIDE
                                                                            else -> currentSize
                                                                        }
                                                                        if (targetSize != currentSize) {
                                                                            draftTiles = latestDraftTiles.map {
                                                                                if (it.type == tile.type) it.copy(size = targetSize) else it
                                                                            }
                                                                            haptic("tick")
                                                                        }
                                                                    },
                                                                    onDragEnd = {
                                                                        if (latestResizingType == tile.type) {
                                                                            resizingType = null
                                                                            resizeDelta = Offset.Zero
                                                                        }
                                                                    },
                                                                    onDragCancel = {
                                                                        if (latestResizingType == tile.type) {
                                                                            resizingType = null
                                                                            resizeDelta = Offset.Zero
                                                                        }
                                                                    }
                                                                )
                                                            }
                                                            .clickable {
                                                                haptic("light")
                                                                val currentSize = latestSlot.tile.size
                                                                val sizes = tile.type.supportedSizes
                                                                val nextSize = sizes[(sizes.indexOf(currentSize) + 1) % sizes.size]
                                                                draftTiles = latestDraftTiles.map {
                                                                    if (it.type == tile.type) it.copy(size = nextSize) else it
                                                                }
                                                                selectedType = tile.type
                                                            },
                                                        contentAlignment = Alignment.BottomEnd
                                                    ) {
                                                        val gripColor = if (isSelected || isResizing) selectedBg else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.55f)
                                                        Row(
                                                            modifier = Modifier
                                                                .padding(end = 9.dp, bottom = 7.dp)
                                                                .clip(RoundedCornerShape(7.dp))
                                                                .background(if (isSelected || isResizing) selectedBg else chipNeutralBg)
                                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.OpenInFull,
                                                                contentDescription = "Změnit velikost",
                                                                tint = if (isSelected || isResizing) selectedFg else MiuixTheme.colorScheme.onSurface,
                                                                modifier = Modifier.size(9.5.dp)
                                                            )
                                                            Text(
                                                                text = tile.size.label,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isSelected || isResizing) selectedFg else MiuixTheme.colorScheme.onSurface
                                                            )
                                                        }
                                                        Canvas(
                                                            modifier = Modifier
                                                                .size(16.dp)
                                                                .padding(end = 3.dp, bottom = 3.dp)
                                                        ) {
                                                            drawArc(
                                                                color = gripColor,
                                                                startAngle = 0f,
                                                                sweepAngle = 90f,
                                                                useCenter = false,
                                                                topLeft = Offset(-size.width, -size.height),
                                                                size = Size(size.width * 2f, size.height * 2f),
                                                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Text(
                                                        text = tile.size.label,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .padding(end = 10.dp, bottom = 8.dp)
                                                    )
                                                }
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
                    androidx.compose.animation.AnimatedVisibility(visible = selectedTile != null) {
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
}
