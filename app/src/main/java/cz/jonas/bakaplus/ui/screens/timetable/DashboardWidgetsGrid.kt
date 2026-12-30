package cz.jonas.bakaplus.ui.screens.timetable

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.data.model.PinnedTransitConnection
import cz.jonas.bakaplus.data.model.StravaDayGroup
import cz.jonas.bakaplus.data.model.StravaMealItem
import cz.jonas.bakaplus.data.model.TimetableHour
import cz.jonas.bakaplus.data.model.TransitConnection
import cz.jonas.bakaplus.data.model.connectionKey
import cz.jonas.bakaplus.data.repository.DashboardWidgetSize
import cz.jonas.bakaplus.data.repository.DashboardWidgetTile
import cz.jonas.bakaplus.data.repository.DashboardWidgetType
import cz.jonas.bakaplus.data.repository.DashboardWidgetsPrefs
import cz.jonas.bakaplus.ui.components.ShimmerBox
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class GridSlot(
    val tile: DashboardWidgetTile,
    val index: Int,
    val row: Int,
    val col: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

/**
 * 2D occupancy packer for a 2-column Control-Center grid supporting 1x1, 2x1, 1x2, and 2x2 tiles.
 */
private fun computeWidgetGridSlots(
    tiles: List<DashboardWidgetTile>,
    canvasWidthPx: Float,
    gapPx: Float,
    cellHeightPx: Float
): Pair<List<GridSlot>, Float> {
    if (tiles.isEmpty()) return emptyList<GridSlot>() to 0f
    val colWidthPx = ((canvasWidthPx - gapPx) / 2f).coerceAtLeast(1f)
    val occupied = mutableListOf<BooleanArray>()

    fun ensureRow(r: Int) {
        while (occupied.size <= r) occupied.add(BooleanArray(2))
    }

    fun canPlace(row: Int, col: Int, cSpan: Int, rSpan: Int): Boolean {
        if (col + cSpan > 2) return false
        for (r in row until row + rSpan) {
            ensureRow(r)
            for (c in col until col + cSpan) {
                if (occupied[r][c]) return false
            }
        }
        return true
    }

    fun markOccupied(row: Int, col: Int, cSpan: Int, rSpan: Int) {
        for (r in row until row + rSpan) {
            ensureRow(r)
            for (c in col until col + cSpan) {
                occupied[r][c] = true
            }
        }
    }

    val slots = ArrayList<GridSlot>(tiles.size)
    var maxRowUsed = 0

    tiles.forEachIndexed { idx, tile ->
        val cSpan = tile.size.colSpan.coerceIn(1, 2)
        val rSpan = tile.size.rowSpan.coerceIn(1, 2)
        var placedRow = 0
        var placedCol = 0
        outer@ while (true) {
            for (c in 0..(2 - cSpan)) {
                if (canPlace(placedRow, c, cSpan, rSpan)) {
                    placedCol = c
                    break@outer
                }
            }
            placedRow++
        }
        markOccupied(placedRow, placedCol, cSpan, rSpan)
        maxRowUsed = maxOf(maxRowUsed, placedRow + rSpan)
        val x = placedCol * (colWidthPx + gapPx)
        val y = placedRow * (cellHeightPx + gapPx)
        val w = if (cSpan == 2) canvasWidthPx else colWidthPx
        val h = if (rSpan == 2) cellHeightPx * 2f + gapPx else cellHeightPx
        slots.add(GridSlot(tile = tile, index = idx, row = placedRow, col = placedCol, x = x, y = y, w = w, h = h))
    }

    val totalHeightPx = if (maxRowUsed > 0) maxRowUsed * cellHeightPx + (maxRowUsed - 1) * gapPx else 0f
    return slots to totalHeightPx
}

private fun sizeFromSpans(cols: Int, rows: Int): DashboardWidgetSize = when {
    cols >= 2 && rows >= 2 -> DashboardWidgetSize.TALL
    cols >= 2 -> DashboardWidgetSize.WIDE
    rows >= 2 -> DashboardWidgetSize.TALL_NARROW
    else -> DashboardWidgetSize.COMPACT
}

private fun parseClockLocal(raw: String): LocalTime? {
    val p = raw.trim().split(":")
    if (p.size < 2) return null
    val h = p[0].toIntOrNull() ?: return null
    val m = p[1].toIntOrNull() ?: return null
    return runCatching { LocalTime.of(h, m) }.getOrNull()
}

private fun parseDepartureInstant(raw: String): Instant? {
    val clean = raw.trim()
    if (clean.isEmpty()) return null
    runCatching { return Instant.parse(clean) }
    runCatching { return java.time.OffsetDateTime.parse(clean).toInstant() }
    return runCatching { java.time.LocalDateTime.parse(clean.take(19)).atZone(ZoneId.systemDefault()).toInstant() }.getOrNull()
}

private fun formatDepartureDayTag(depIso: String, now: Instant): String? {
    val ts = parseDepartureInstant(depIso) ?: return null
    val zone = ZoneId.systemDefault()
    val depDate = ts.atZone(zone).toLocalDate()
    val today = now.atZone(zone).toLocalDate()
    return when {
        depDate == today -> null
        depDate == today.plusDays(1) -> "Zítra"
        else -> "${depDate.dayOfMonth}. ${depDate.monthValue}."
    }
}

private fun formatRelativeMinutes(depIso: String, now: Instant): String {
    val ts = parseDepartureInstant(depIso) ?: return ""
    val zone = ZoneId.systemDefault()
    val depDate = ts.atZone(zone).toLocalDate()
    val today = now.atZone(zone).toLocalDate()
    val mins = Duration.between(now, ts).toMinutes()
    val daysAway = java.time.temporal.ChronoUnit.DAYS.between(today, depDate)
    return when {
        mins <= 0L -> "teď"
        daysAway >= 2L -> "${depDate.dayOfMonth}. ${depDate.monthValue}."
        mins < 60L -> "za $mins min"
        else -> {
            val h = mins / 60L
            val m = mins % 60L
            if (m == 0L) "za ${h}h" else "za ${h}h ${m}m"
        }
    }
}

private fun primaryLineLabel(c: TransitConnection): String? =
    (c.summaryLines.firstOrNull { it.isNotBlank() }
        ?: c.legs.firstOrNull { !it.isWalk && !it.mode.equals("WALK", ignoreCase = true) && it.line.isNotBlank() }?.line)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

private fun formatClockShort(iso: String): String = runCatching {
    val zdt = Instant.parse(iso).atZone(ZoneId.systemDefault())
    "${zdt.hour}:${zdt.minute.toString().padStart(2, '0')}"
}.getOrDefault("--:--")

private data class NextLessonSnapshot(
    val isOngoing: Boolean,
    val hour: TimetableHour,
    val progress: Float,
    val timeHint: String
)

private sealed interface ActiveWidgetGesture {
    data class Drag(val type: DashboardWidgetType, val origin: Offset, val startPos: Offset, val currentPos: Offset) : ActiveWidgetGesture
    data class Resize(
        val type: DashboardWidgetType,
        val startCol: Int,
        val startX: Float,
        val startY: Float,
        val startW: Float,
        val startH: Float,
        val startPos: Offset,
        val currentPos: Offset,
        val startColSpan: Int
    ) : ActiveWidgetGesture
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DashboardWidgetsGrid(
    tiles: List<DashboardWidgetTile>,
    uiState: AppUiState,
    nowMinute: Instant,
    upcomingConnections: List<TransitConnection>,
    displayedBus: TransitConnection?,
    activePinned: PinnedTransitConnection?,
    isCompactLayout: Boolean,
    exporting: Boolean,
    canExportGrid: Boolean,
    isFreeDayTransit: Boolean = false,
    isEditing: Boolean = false,
    showEmbeddedBar: Boolean = true,
    onDraftTilesChanged: ((List<DashboardWidgetTile>) -> Unit)? = null,
    onEnterEditMode: () -> Unit = {},
    onExitEditMode: (List<DashboardWidgetTile>) -> Unit = {},
    onCancelEditMode: () -> Unit = {},
    onGestureActiveChanged: (Boolean) -> Unit = {},
    onTogglePrivacyBlur: () -> Unit,
    onOpenMarksTab: () -> Unit,
    onOpenHomeworksTab: () -> Unit,
    onOpenKomens: () -> Unit,
    onOpenStrava: () -> Unit = {},
    onEnsureStravaLoaded: () -> Unit = {},
    onOpenTransitSheet: () -> Unit,
    onLongClickTransit: () -> Unit,
    onTogglePermanent: () -> Unit,
    onDownloadTimetable: () -> Unit,
    onHapticTick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val density = LocalDensity.current
    val transitConfigured = uiState.transitConfig.enabled &&
        uiState.transitConfig.fromStop != null &&
        uiState.transitConfig.toStop != null

    // Local draft list while editing (kept in sync with external callback if hosted inside Settings dialog)
    var draftTiles by remember(isEditing, tiles) { mutableStateOf(tiles) }
    val updateDraft: (List<DashboardWidgetTile>) -> Unit = { next ->
        draftTiles = next
        onDraftTilesChanged?.invoke(next)
    }
    var showAddTray by remember(isEditing) { mutableStateOf(false) }
    var activeGesture by remember { mutableStateOf<ActiveWidgetGesture?>(null) }

    val renderTiles = remember(isEditing, draftTiles, tiles, transitConfigured) {
        val source = if (isEditing) draftTiles else tiles
        if (isEditing) source else source.filter { it.type != DashboardWidgetType.TRANSIT || transitConfigured }
    }
    val hasMealTile = remember(renderTiles) { renderTiles.any { it.type == DashboardWidgetType.MEAL } }
    val activeProvider = uiState.linkedAccounts.firstOrNull { it.id == uiState.activeAccountId }?.provider ?: "bakalari"
    LaunchedEffect(uiState.activeAccountId, hasMealTile, isEditing, uiState.stravaSummary.isLinked, activeProvider) {
        if (!isEditing && hasMealTile && (uiState.stravaSummary.isLinked || activeProvider == "edupage")) {
            onEnsureStravaLoaded()
        }
    }

    val latestMarks = remember(uiState.subjects) {
        uiState.subjects
            .flatMap { subj ->
                val abbrev = subj.subjectAbbrev.ifBlank { subj.subjectName }
                subj.entries
                    .filter { !it.isSimulated && !it.isExcluded }
                    .map { entry -> Triple(abbrev, entry.displayGrade, entry.raw.date.orEmpty()) }
            }
            .sortedByDescending { it.third }
            .take(3)
    }

    val topHomeworks = remember(uiState.activeHomeworks, uiState.isActiveAccountEdupage) {
        val list = if (uiState.isActiveAccountEdupage) {
            uiState.activeHomeworks
        } else {
            uiState.activeHomeworks.filter { !it.isDone }
        }
        list.take(3)
    }

    val unreadMessages = remember(uiState.receivedMessages) {
        uiState.receivedMessages
            .filter { it.raw.unread || (it.raw.canConfirm && !it.raw.confirmed) }
            .take(3)
    }

    val nextLessonInfo = remember(uiState.timetableDays, nowMinute) {
        val zone = ZoneId.systemDefault()
        val zdt = nowMinute.atZone(zone)
        val todayIso = LocalDate.now(zone).toString()
        val today = uiState.timetableDays.firstOrNull { it.date?.take(10) == todayIso }
        if (today == null || today.isHoliday) return@remember null
        val nowTime = zdt.toLocalTime()
        val activeHours = today.hours
            .filter {
                !it.isEmpty &&
                    !it.change?.type.equals("Canceled", ignoreCase = true) &&
                    !it.change?.type.equals("Removed", ignoreCase = true)
            }
            .sortedBy { it.hour }

        for (h in activeHours) {
            val start = parseClockLocal(h.beginTime) ?: continue
            val end = parseClockLocal(h.endTime) ?: continue
            if (!nowTime.isBefore(start) && nowTime.isBefore(end)) {
                val totalMin = Duration.between(start, end).toMinutes().coerceAtLeast(1)
                val elapsedMin = Duration.between(start, nowTime).toMinutes().coerceIn(0, totalMin)
                val leftMin = (totalMin - elapsedMin).coerceAtLeast(0)
                return@remember NextLessonSnapshot(
                    isOngoing = true,
                    hour = h,
                    progress = elapsedMin.toFloat() / totalMin.toFloat(),
                    timeHint = "do ${h.endTime.take(5)} · $leftMin min"
                )
            }
        }
        val upcoming = activeHours.firstOrNull { h ->
            val start = parseClockLocal(h.beginTime) ?: return@firstOrNull false
            start.isAfter(nowTime)
        }
        if (upcoming != null) {
            val start = parseClockLocal(upcoming.beginTime)
            val untilMin = if (start != null) Duration.between(nowTime, start).toMinutes().coerceAtLeast(0) else 0L
            val hint = if (untilMin < 60) "za $untilMin min" else "v ${upcoming.beginTime.take(5)}"
            NextLessonSnapshot(isOngoing = false, hour = upcoming, progress = 0f, timeHint = hint)
        } else null
    }

    val topTransitList = remember(upcomingConnections, activePinned, displayedBus, isFreeDayTransit) {
        if (isFreeDayTransit && activePinned == null) return@remember emptyList()
        val list = mutableListOf<TransitConnection>()
        val first = activePinned?.connection ?: displayedBus
        if (first != null) list.add(first)
        upcomingConnections.forEach { c ->
            if (list.size < 3 && list.none { it.connectionKey() == c.connectionKey() }) {
                list.add(c)
            }
        }
        list
    }

    val gapPx = remember(density) { with(density) { 8.dp.toPx() } }
    val cellHeightPx = remember(density) { with(density) { 56.dp.toPx() } }
    val removeHitPx = remember(density) { with(density) { 28.dp.toPx() } }
    val resizeHitPx = remember(density) { with(density) { 42.dp.toPx() } }
    val dragSlopPx = remember(density) { with(density) { 6.dp.toPx() } }
    val resizeSlopPx = remember(density) { with(density) { 3.dp.toPx() } }

    val neutralSurface = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val highContrastBg = MiuixTheme.colorScheme.onSurface
    val highContrastFg = if (sem.isDark) Color.Black else Color.White

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Inline Control-Center edit mini-bar directly above the live widgets (only when embedded in TimetablePage)
        AnimatedVisibility(visible = isEditing && showEmbeddedBar) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(neutralSurface)
                                .clickable {
                                    onHapticTick()
                                    showAddTray = !showAddTray
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Přidat widget", modifier = Modifier.size(14.dp))
                            Text("Přidat", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        if (showEmbeddedBar) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(neutralSurface)
                                    .clickable {
                                        onHapticTick()
                                        updateDraft(DashboardWidgetsPrefs.defaultLayout())
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Výchozí", modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    if (showEmbeddedBar) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(highContrastBg)
                                .clickable {
                                    onHapticTick()
                                    activeGesture = null
                                    onGestureActiveChanged(false)
                                    onExitEditMode(draftTiles)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = highContrastFg, modifier = Modifier.size(13.dp))
                            Text("Hotovo", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = highContrastFg)
                        }
                    }
                }
                Text(
                    text = "Přetáhni kartu nebo táhni za pravý dolní roh.",
                    fontSize = 10.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )

                // Compact inline tray for adding removed widgets
                val missing = DashboardWidgetType.entries.filter { t -> draftTiles.none { it.type == t } }
                AnimatedVisibility(visible = showAddTray && missing.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainer)
                            .border(1.dp, if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        missing.forEach { t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onHapticTick()
                                        updateDraft(draftTiles + DashboardWidgetTile(t, t.defaultSize))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(t.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.Rounded.Add, contentDescription = "Přidat", modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }

        // Static 2-column widget canvas — single gesture handler in static canvas coordinates!
        if (renderTiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isEditing) "Klepni na „+ Přidat“ výše" else "Žádné widgety",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val colWidthPx = ((canvasWidthPx - gapPx) / 2f).coerceAtLeast(1f)
                val (slots, totalHeightPx) = remember(renderTiles, canvasWidthPx, gapPx, cellHeightPx) {
                    computeWidgetGridSlots(renderTiles, canvasWidthPx, gapPx, cellHeightPx)
                }
                val totalHeightDp = with(density) { totalHeightPx.toDp() }

                val latestSlots by rememberUpdatedState(slots)
                val latestDraft by rememberUpdatedState(draftTiles)
                val latestColW by rememberUpdatedState(colWidthPx)
                val latestCanvasW by rememberUpdatedState(canvasWidthPx)
                val latestCellH by rememberUpdatedState(cellHeightPx)
                val latestHaptic by rememberUpdatedState(onHapticTick)
                val latestGestureChanged by rememberUpdatedState(onGestureActiveChanged)

                val gestureMod = if (isEditing) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downPos = down.position
                            val snapSlots = latestSlots

                            // 1. Check top-right remove button hit first
                            val removeHit = snapSlots.firstOrNull { s ->
                                val cx = s.x + s.w - removeHitPx * 0.45f
                                val cy = s.y + removeHitPx * 0.45f
                                hypot((downPos.x - cx).toDouble(), (downPos.y - cy).toDouble()) <= removeHitPx * 0.65
                            }
                            if (removeHit != null) {
                                down.consume()
                                var moved = false
                                var upSeen = false
                                drag(down.id) { change ->
                                    if (hypot((change.position.x - downPos.x).toDouble(), (change.position.y - downPos.y).toDouble()) > dragSlopPx) {
                                        moved = true
                                    }
                                    change.consume()
                                }
                                upSeen = true
                                if (upSeen && !moved) {
                                    latestHaptic()
                                    updateDraft(latestDraft.filterNot { it.type == removeHit.tile.type })
                                }
                                return@awaitEachGesture
                            }

                            // 2. Check bottom-right resize corner hit
                            val resizeHit = snapSlots.firstOrNull { s ->
                                downPos.x in (s.x + s.w - resizeHitPx)..(s.x + s.w + 8f) &&
                                    downPos.y in (s.y + s.h - resizeHitPx)..(s.y + s.h + 8f)
                            }
                            if (resizeHit != null) {
                                down.consume()
                                var modeStarted = false
                                val rType = resizeHit.tile.type
                                latestGestureChanged(true)
                                try {
                                    drag(down.id) { change ->
                                        val delta = change.position - downPos
                                        if (!modeStarted && hypot(delta.x.toDouble(), delta.y.toDouble()) < resizeSlopPx) {
                                            return@drag
                                        }
                                        if (!modeStarted) {
                                            modeStarted = true
                                            latestHaptic()
                                        }
                                        change.consume()
                                        activeGesture = ActiveWidgetGesture.Resize(
                                            type = rType,
                                            startCol = resizeHit.col,
                                            startX = resizeHit.x,
                                            startY = resizeHit.y,
                                            startW = resizeHit.w,
                                            startH = resizeHit.h,
                                            startPos = downPos,
                                            currentPos = change.position,
                                            startColSpan = resizeHit.tile.size.colSpan
                                        )
                                        val curTile = latestDraft.firstOrNull { it.type == rType } ?: return@drag
                                        val effDx = if (resizeHit.col == 1 && resizeHit.tile.size.colSpan == 1) -delta.x else delta.x
                                        val liveW = (resizeHit.w + effDx).coerceIn(latestColW * 0.75f, latestCanvasW)
                                        val liveH = (resizeHit.h + delta.y).coerceIn(latestCellH * 0.75f, latestCellH * 2f + gapPx)
                                        val curCols = curTile.size.colSpan
                                        val curRows = curTile.size.rowSpan
                                        val targetCols = if (curCols == 1) {
                                            if (liveW > latestColW * 1.28f) 2 else 1
                                        } else {
                                            if (liveW < latestColW * 1.62f) 1 else 2
                                        }
                                        val targetRows = if (curRows == 1) {
                                            if (liveH > latestCellH * 1.32f) 2 else 1
                                        } else {
                                            if (liveH < latestCellH * 1.62f) 1 else 2
                                        }
                                        val nextSize = sizeFromSpans(targetCols, targetRows)
                                        if (nextSize != curTile.size) {
                                            updateDraft(latestDraft.map {
                                                if (it.type == rType) it.copy(size = nextSize) else it
                                            })
                                            latestHaptic()
                                        }
                                    }
                                    // Tap on corner grip cycles size cleanly: 1x1 -> 2x1 -> 1x2 -> 2x2
                                    if (!modeStarted) {
                                        val curTile = latestDraft.firstOrNull { it.type == rType }
                                        if (curTile != null) {
                                            val all = DashboardWidgetSize.ALL
                                            val next = all[(all.indexOf(curTile.size) + 1) % all.size]
                                            updateDraft(latestDraft.map {
                                                if (it.type == rType) it.copy(size = next) else it
                                            })
                                            latestHaptic()
                                        }
                                    }
                                } finally {
                                    activeGesture = null
                                    latestGestureChanged(false)
                                }
                                return@awaitEachGesture
                            }

                            // 3. Body drag-to-reorder
                            val bodyHit = snapSlots.firstOrNull { s ->
                                downPos.x in s.x..(s.x + s.w) && downPos.y in s.y..(s.y + s.h)
                            } ?: return@awaitEachGesture

                            val dType = bodyHit.tile.type
                            var dragging = false
                            var lastSwappedWith: DashboardWidgetType? = null
                            latestGestureChanged(true)
                            try {
                                drag(down.id) { change ->
                                    val delta = change.position - downPos
                                    if (!dragging && hypot(delta.x.toDouble(), delta.y.toDouble()) < dragSlopPx) {
                                        return@drag
                                    }
                                    if (!dragging) {
                                        dragging = true
                                        latestHaptic()
                                    }
                                    change.consume()
                                    activeGesture = ActiveWidgetGesture.Drag(
                                        type = dType,
                                        origin = Offset(bodyHit.x, bodyHit.y),
                                        startPos = downPos,
                                        currentPos = change.position
                                    )
                                    val curSlots = latestSlots
                                    val pointer = change.position
                                    val target = curSlots.firstOrNull { cand ->
                                        cand.tile.type != dType &&
                                            pointer.x in (cand.x + cand.w * 0.08f)..(cand.x + cand.w * 0.92f) &&
                                            pointer.y in (cand.y + cand.h * 0.08f)..(cand.y + cand.h * 0.92f)
                                    }
                                    if (target == null) {
                                        lastSwappedWith = null
                                    } else if (target.tile.type != lastSwappedWith) {
                                        val curList = latestDraft.toMutableList()
                                        val fromIdx = curList.indexOfFirst { it.type == dType }
                                        val toIdx = target.index.coerceIn(0, curList.lastIndex)
                                        if (fromIdx != -1 && fromIdx != toIdx) {
                                            val item = curList.removeAt(fromIdx)
                                            curList.add(toIdx, item)
                                            updateDraft(curList)
                                            lastSwappedWith = target.tile.type
                                            latestHaptic()
                                        }
                                    }
                                }
                            } finally {
                                activeGesture = null
                                latestGestureChanged(false)
                            }
                        }
                    }
                } else Modifier

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(totalHeightDp)
                        .then(gestureMod)
                ) {
                    // Ghost drop / snap target slot outline
                    val activeType = when (val g = activeGesture) {
                        is ActiveWidgetGesture.Drag -> g.type
                        is ActiveWidgetGesture.Resize -> g.type
                        null -> null
                    }
                    val ghostSlot = if (isEditing && activeType != null) slots.firstOrNull { it.tile.type == activeType } else null
                    if (ghostSlot != null) {
                        val gx by animateFloatAsState(ghostSlot.x, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium), label = "gx")
                        val gy by animateFloatAsState(ghostSlot.y, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium), label = "gy")
                        val gw by animateFloatAsState(ghostSlot.w, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium), label = "gw")
                        val gh by animateFloatAsState(ghostSlot.h, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium), label = "gh")
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(gx.roundToInt(), gy.roundToInt()) }
                                .size(width = with(density) { gw.toDp() }, height = with(density) { gh.toDp() })
                                .clip(RoundedCornerShape(14.dp))
                                .background(highContrastBg.copy(alpha = 0.06f))
                                .border(1.5.dp, highContrastBg.copy(alpha = 0.32f), RoundedCornerShape(14.dp))
                        )
                    }

                    slots.forEach { slot ->
                        key(slot.tile.type) {
                            val tile = slot.tile
                            val dragState = activeGesture as? ActiveWidgetGesture.Drag
                            val resizeState = activeGesture as? ActiveWidgetGesture.Resize
                            val isDragging = dragState?.type == tile.type
                            val isResizing = resizeState?.type == tile.type

                            val animX by animateFloatAsState(
                                targetValue = slot.x,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                                label = "wx"
                            )
                            val animY by animateFloatAsState(
                                targetValue = slot.y,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                                label = "wy"
                            )
                            val animW by animateFloatAsState(
                                targetValue = slot.w,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                                label = "ww"
                            )
                            val animH by animateFloatAsState(
                                targetValue = slot.h,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                                label = "wh"
                            )

                            val drawW = if (isResizing && resizeState != null) {
                                val dx = resizeState.currentPos.x - resizeState.startPos.x
                                val effDx = if (resizeState.startCol == 1 && resizeState.startColSpan == 1) -dx else dx
                                (resizeState.startW + effDx).coerceIn(colWidthPx * 0.78f, canvasWidthPx)
                            } else animW
                            val drawH = if (isResizing && resizeState != null) {
                                val dy = resizeState.currentPos.y - resizeState.startPos.y
                                (resizeState.startH + dy).coerceIn(cellHeightPx * 0.78f, cellHeightPx * 2f + gapPx)
                            } else animH
                            val drawX = when {
                                isDragging && dragState != null -> dragState.origin.x + (dragState.currentPos.x - dragState.startPos.x)
                                isResizing && resizeState != null -> {
                                    if (resizeState.startCol == 1 && resizeState.startColSpan == 1) {
                                        (resizeState.startX + resizeState.startW - drawW).coerceAtLeast(0f)
                                    } else {
                                        resizeState.startX.coerceAtMost((canvasWidthPx - drawW).coerceAtLeast(0f))
                                    }
                                }
                                else -> animX
                            }
                            val drawY = when {
                                isDragging && dragState != null -> dragState.origin.y + (dragState.currentPos.y - dragState.startPos.y)
                                isResizing && resizeState != null -> resizeState.startY
                                else -> animY
                            }
                            val scale by animateFloatAsState(
                                targetValue = if (isDragging) 1.04f else 1f,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                                label = "ws"
                            )
                            val slotHeightDp = with(density) { drawH.toDp() }
                            val compactCard = tile.size.colSpan == 1 && isCompactLayout

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(drawX.roundToInt(), drawY.roundToInt()) }
                                    .size(width = with(density) { drawW.toDp() }, height = slotHeightDp)
                                    .zIndex(if (isDragging) 10f else if (isResizing) 9f else 1f)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .then(
                                        if (isEditing) {
                                            Modifier.border(
                                                width = if (isDragging || isResizing) 1.5.dp else 1.dp,
                                                color = if (isDragging || isResizing) highContrastBg else highContrastBg.copy(alpha = 0.22f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                        } else Modifier
                                    )
                            ) {
                                val tileFill = Modifier.fillMaxSize()
                                val noop: () -> Unit = {}
                                when (tile.type) {
                                    DashboardWidgetType.AVERAGE -> AverageWidgetCard(
                                        size = tile.size,
                                        uiState = uiState,
                                        latestMarks = latestMarks,
                                        compactText = compactCard,
                                        modifier = tileFill,
                                        fillHeight = true,
                                        onClick = if (isEditing) noop else ({
                                            onHapticTick()
                                            if (uiState.isPrivacyBlurred) onTogglePrivacyBlur() else onOpenMarksTab()
                                        })
                                    )
                                    DashboardWidgetType.HOMEWORKS -> HomeworksWidgetCard(
                                        size = tile.size,
                                        uiState = uiState,
                                        topHomeworks = topHomeworks,
                                        compactText = compactCard,
                                        modifier = tileFill,
                                        fillHeight = true,
                                        onClick = if (isEditing) noop else ({
                                            onHapticTick()
                                            onOpenHomeworksTab()
                                        })
                                    )
                                    DashboardWidgetType.TRANSIT -> TransitWidgetCard(
                                        size = tile.size,
                                        uiState = uiState,
                                        nowMinute = nowMinute,
                                        displayedBus = displayedBus,
                                        activePinned = activePinned,
                                        topTransitList = topTransitList,
                                        compactText = compactCard,
                                        isFreeDay = isFreeDayTransit,
                                        modifier = tileFill,
                                        fillHeight = true,
                                        onClick = if (isEditing) noop else ({
                                            onHapticTick()
                                            onOpenTransitSheet()
                                        }),
                                        onLongClick = if (isEditing) noop else onLongClickTransit
                                    )
                                    DashboardWidgetType.NEXT_LESSON -> NextLessonWidgetCard(
                                        size = tile.size,
                                        snapshot = nextLessonInfo,
                                        modifier = tileFill
                                    )
                                    DashboardWidgetType.KOMENS -> KomensWidgetCard(
                                        size = tile.size,
                                        uiState = uiState,
                                        unreadMessages = unreadMessages,
                                        compactText = compactCard,
                                        modifier = tileFill,
                                        onClick = if (isEditing) noop else ({
                                            onHapticTick()
                                            onOpenKomens()
                                        })
                                    )
                                    DashboardWidgetType.MEAL -> MealWidgetCard(
                                        size = tile.size,
                                        uiState = uiState,
                                        compactText = compactCard,
                                        modifier = tileFill,
                                        onClick = if (isEditing) noop else ({
                                            onHapticTick()
                                            onOpenStrava()
                                        })
                                    )
                                    DashboardWidgetType.PERMANENT_BTN -> ActionWidgetCard(
                                        size = tile.size,
                                        isActive = uiState.isPermanentTimetable,
                                        activeIcon = Icons.Rounded.Home,
                                        inactiveIcon = Icons.Rounded.CalendarMonth,
                                        shortLabel = if (uiState.isPermanentTimetable) "Aktuální" else "Stálý",
                                        fullLabel = if (uiState.isPermanentTimetable) "Aktuální týden" else "Stálý rozvrh",
                                        hintLabel = "Přepnout týden",
                                        modifier = tileFill,
                                        onClick = if (isEditing) noop else ({
                                            onHapticTick()
                                            onTogglePermanent()
                                        })
                                    )
                                    DashboardWidgetType.DOWNLOAD_BTN -> ActionWidgetCard(
                                        size = tile.size,
                                        isActive = false,
                                        activeIcon = Icons.Rounded.Download,
                                        inactiveIcon = Icons.Rounded.Download,
                                        shortLabel = if (exporting) "Ukládám…" else "Uložit",
                                        fullLabel = if (exporting) "Ukládám…" else "Stáhnout rozvrh",
                                        hintLabel = "Export PNG",
                                        enabled = isEditing || (!exporting && canExportGrid),
                                        modifier = tileFill,
                                        onClick = if (isEditing) noop else ({
                                            onHapticTick()
                                            onDownloadTimetable()
                                        })
                                    )
                                }

                                // Edit-mode overlays: top-right remove × & bottom-right resize arc + size pill
                                if (isEditing) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 5.dp, end = 5.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(if (sem.isDark) Color(0xFF27272A) else Color(0xFFE4E4E7)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Odebrat",
                                            tint = MiuixTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }

                                    Text(
                                        text = tile.size.label,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MiuixTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 9.dp, bottom = 7.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (sem.isDark) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.85f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )

                                    Canvas(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(18.dp)
                                            .padding(end = 2.dp, bottom = 2.dp)
                                    ) {
                                        drawArc(
                                            color = if (isResizing) highContrastBg else highContrastBg.copy(alpha = 0.60f),
                                            startAngle = 0f,
                                            sweepAngle = 90f,
                                            useCenter = false,
                                            topLeft = Offset(-size.width, -size.height),
                                            size = Size(size.width * 2f, size.height * 2f),
                                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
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
}

/**
 * Fullscreen tablet widget editor opened from Settings that visually mimics the real
 * 2-column timetable layout (read-only timetable preview left + live editable sidebar right).
 */
@Composable
fun TabletWidgetEditorDialog(
    show: Boolean,
    uiState: AppUiState,
    isTabletWidth: Boolean,
    onSave: (List<DashboardWidgetTile>) -> Unit,
    onDismiss: () -> Unit
) {
    if (!show) return
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    var draftTiles by remember { mutableStateOf(uiState.widgetsPrefs.effectiveLayout()) }
    var isGestureActive by remember { mutableStateOf(false) }
    var showAddTray by remember { mutableStateOf(false) }

    LaunchedEffect(show) {
        if (show) {
            draftTiles = uiState.widgetsPrefs.effectiveLayout()
            isGestureActive = false
            showAddTray = false
        }
    }

    val screenBg = if (sem.isDark) Color.Black else MiuixTheme.colorScheme.surface
    val selectedBg = MiuixTheme.colorScheme.onSurface
    val selectedFg = if (sem.isDark) Color.Black else Color.White
    val neutralSurface = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val cardBg = if (sem.isDark) Color.Black else Color.White
    val subtleBorder = if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val nowMinute = remember { Instant.now() }
    val previewGrid = remember(uiState.timetableDays) { buildTimetableGrid(uiState.timetableDays) }
    val missingWidgets = remember(draftTiles) {
        DashboardWidgetType.entries.filter { t -> draftTiles.none { it.type == t } }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val attrs = window.attributes
                attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                window.attributes = attrs
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(screenBg)
        ) {
            // Top bar matching exact MainTopBar height (statusBarsPadding + 56.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MiuixTheme.colorScheme.surface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 10.dp),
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
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zpět", modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Editor widgetů",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "1:1 náhled · přetáhni kartu nebo pravý dolní roh",
                            fontSize = 10.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (missingWidgets.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (showAddTray) selectedBg else neutralSurface)
                                .clickable {
                                    haptic("tick")
                                    showAddTray = !showAddTray
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Přidat widget",
                                tint = if (showAddTray) selectedFg else MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Přidat (${missingWidgets.size})",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (showAddTray) selectedFg else MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptic("light")
                                draftTiles = DashboardWidgetsPrefs.defaultLayout()
                                showAddTray = false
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
                                onSave(draftTiles)
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("Uložit", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = selectedFg)
                    }
                }
            }

            // Exact 1:1 MainScreen + TimetablePage layout: 76.dp left rail + timetable + 268/216.dp widgets
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left rail placeholder matching MainNavigationRail (76.dp)
                    Column(
                        modifier = Modifier
                            .width(76.dp)
                            .fillMaxHeight()
                            .background(MiuixTheme.colorScheme.surface)
                            .navigationBarsPadding()
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                            .alpha(0.32f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                    ) {
                        repeat(5) { idx ->
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (idx == 0) MiuixTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                                        else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                                    )
                            )
                        }
                    }

                    // Content area matching TimetablePage
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(
                                start = 12.dp,
                                end = 12.dp,
                                top = 8.dp,
                                bottom = navBottomInset + 8.dp
                            ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Left column: 1:1 sized preview of the real timetable (same 40.dp / 34.dp / 6.dp / square cell)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .alpha(0.72f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Week bar (exact 40.dp matching weekBarContent)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MiuixTheme.colorScheme.surfaceContainer)
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("‹", fontSize = 16.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                Text(
                                    text = if (uiState.isPermanentTimetable) "Stálý rozvrh" else "Aktuální týden",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("›", fontSize = 16.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            }

                            // Timetable grid using the same geometry as TimetablePage.gridContent
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .background(cardBg, RoundedCornerShape(14.dp))
                                    .border(1.dp, subtleBorder, RoundedCornerShape(14.dp))
                                    .padding(6.dp)
                            ) {
                                val rows = previewGrid.rows
                                val cols = previewGrid.columns
                                val rowCount = rows.size.coerceAtLeast(5)
                                val gapDp = 6.dp
                                val headerHeight = 34.dp
                                val dayColWidth = 40.dp
                                val availForRows = maxHeight - headerHeight - (gapDp * rowCount)
                                val cellSizeDp = (availForRows / rowCount).coerceIn(48.dp, 128.dp)
                                val dayBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFF1F5F9)
                                val hdrBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainerHigh else Color(0xFFF1F5F9)
                                val lessonBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainerHighest else Color(0xFFF8FAFC)

                                if (cols.isEmpty() || rows.isEmpty()) {
                                    val fallbackShorts = listOf("Po", "Út", "St", "Čt", "Pá")
                                    Row(
                                        modifier = Modifier.fillMaxSize().clipToBounds(),
                                        horizontalArrangement = Arrangement.spacedBy(gapDp)
                                    ) {
                                        Column(
                                            modifier = Modifier.width(dayColWidth),
                                            verticalArrangement = Arrangement.spacedBy(gapDp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(headerHeight)
                                                    .background(hdrBg, RoundedCornerShape(8.dp))
                                                    .border(1.dp, subtleBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                            )
                                            fallbackShorts.forEach { short ->
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(cellSizeDp)
                                                        .background(dayBg, RoundedCornerShape(10.dp))
                                                        .border(1.dp, subtleBorder.copy(alpha = 0.8f), RoundedCornerShape(10.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(short, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                                }
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(gapDp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().height(headerHeight),
                                                horizontalArrangement = Arrangement.spacedBy(gapDp)
                                            ) {
                                                for (p in 1..6) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(cellSizeDp)
                                                            .fillMaxHeight()
                                                            .background(hdrBg, RoundedCornerShape(8.dp))
                                                            .border(1.dp, subtleBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text("$p.", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                                    }
                                                }
                                            }
                                            repeat(5) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(gapDp)) {
                                                    repeat(6) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(cellSizeDp)
                                                                .background(lessonBg, RoundedCornerShape(10.dp))
                                                                .border(1.dp, subtleBorder.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxSize().clipToBounds(),
                                        horizontalArrangement = Arrangement.spacedBy(gapDp)
                                    ) {
                                        // Left day column (same 40.dp as TimetablePage)
                                        Column(
                                            modifier = Modifier.width(dayColWidth),
                                            verticalArrangement = Arrangement.spacedBy(gapDp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(headerHeight)
                                                    .background(hdrBg, RoundedCornerShape(8.dp))
                                                    .border(1.dp, subtleBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            rows.forEach { (day, _) ->
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(cellSizeDp)
                                                        .background(dayBg, RoundedCornerShape(10.dp))
                                                        .border(1.dp, subtleBorder.copy(alpha = 0.8f), RoundedCornerShape(10.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = day.dayName.take(2),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                                    )
                                                }
                                            }
                                        }

                                        // Square lesson cells matching TimetablePage (cellSizeDp × cellSizeDp)
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .horizontalScroll(rememberScrollState(), enabled = false),
                                            verticalArrangement = Arrangement.spacedBy(gapDp)
                                        ) {
                                            Row(
                                                modifier = Modifier.height(headerHeight),
                                                horizontalArrangement = Arrangement.spacedBy(gapDp)
                                            ) {
                                                cols.forEach { col ->
                                                    Box(
                                                        modifier = Modifier
                                                            .width(cellSizeDp)
                                                            .fillMaxHeight()
                                                            .background(hdrBg, RoundedCornerShape(8.dp))
                                                            .border(1.dp, subtleBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = col.label,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                            rows.forEach { (day, dayCells) ->
                                                if (day.isHoliday) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(cellSizeDp * cols.size + gapDp * (cols.size - 1).coerceAtLeast(0))
                                                            .height(cellSizeDp)
                                                            .background(lessonBg, RoundedCornerShape(10.dp))
                                                            .border(1.dp, subtleBorder.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                                                        contentAlignment = Alignment.CenterStart
                                                    ) {
                                                        Text(
                                                            text = day.description.ifBlank { "Volno" },
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                            modifier = Modifier.padding(horizontal = 14.dp)
                                                        )
                                                    }
                                                } else {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(gapDp)) {
                                                        dayCells.forEach { cell ->
                                                            val h = cell?.firstOrNull { !it.isEmpty }
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(cellSizeDp)
                                                                    .background(
                                                                        if (h != null) lessonBg else Color.Transparent,
                                                                        RoundedCornerShape(10.dp)
                                                                    )
                                                                    .border(
                                                                        1.dp,
                                                                        if (h != null) subtleBorder.copy(alpha = 0.75f)
                                                                        else subtleBorder.copy(alpha = 0.30f),
                                                                        RoundedCornerShape(10.dp)
                                                                    ),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                if (h != null) {
                                                                    Text(
                                                                        text = h.subject.ifBlank { h.subjectName }.take(4),
                                                                        fontSize = 12.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        maxLines = 1,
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
                                }
                            }
                        }

                        // Right column: 1:1 Control-Center widget panel aligned at y=0 with the week bar
                        Column(
                            modifier = Modifier
                                .width(if (isTabletWidth) 268.dp else 216.dp)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState(), enabled = !isGestureActive),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DashboardWidgetsGrid(
                                tiles = draftTiles,
                                uiState = uiState,
                                nowMinute = nowMinute,
                                upcomingConnections = uiState.transitConnections,
                                displayedBus = uiState.pinnedTransit?.connection ?: uiState.recommendedTransit,
                                activePinned = uiState.pinnedTransit,
                                isCompactLayout = !isTabletWidth,
                                exporting = false,
                                canExportGrid = true,
                                isEditing = true,
                                showEmbeddedBar = false,
                                onDraftTilesChanged = { next -> draftTiles = next },
                                onGestureActiveChanged = { active -> isGestureActive = active },
                                onTogglePrivacyBlur = {},
                                onOpenMarksTab = {},
                                onOpenHomeworksTab = {},
                                onOpenKomens = {},
                                onOpenTransitSheet = {},
                                onLongClickTransit = {},
                                onTogglePermanent = {},
                                onDownloadTimetable = {},
                                onHapticTick = { haptic("tick") }
                            )
                        }
                    }
                }

                // Floating tray for adding removed widgets (never shifts preview or widgets)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showAddTray && missingWidgets.isNotEmpty(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(if (isTabletWidth) 268.dp else 216.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, subtleBorder, RoundedCornerShape(14.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        missingWidgets.forEach { t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable {
                                        haptic("tick")
                                        draftTiles = draftTiles + DashboardWidgetTile(t, t.defaultSize)
                                        if (draftTiles.size >= DashboardWidgetType.entries.size) {
                                            showAddTray = false
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(t.title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.Rounded.Add, contentDescription = "Přidat", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhoneCompactWidgetsBar(
    uiState: AppUiState,
    nowMinute: Instant,
    displayedBus: TransitConnection?,
    activePinned: PinnedTransitConnection?,
    exporting: Boolean,
    canExportGrid: Boolean,
    isFreeDayTransit: Boolean = false,
    onTogglePrivacyBlur: () -> Unit,
    onOpenMarksTab: () -> Unit,
    onOpenHomeworksTab: () -> Unit,
    onOpenStrava: () -> Unit = {},
    onEnsureStravaLoaded: () -> Unit = {},
    onOpenTransitSheet: () -> Unit,
    onLongClickTransit: () -> Unit,
    onTogglePermanent: () -> Unit,
    onDownloadTimetable: () -> Unit,
    onHapticTick: () -> Unit
) {
    val prefs = uiState.widgetsPrefs
    val showAverage = prefs.showAverage
    val showHomeworks = prefs.showHomeworks
    val showTransitBanner = prefs.showTransit &&
        uiState.transitConfig.enabled &&
        uiState.transitConfig.fromStop != null &&
        uiState.transitConfig.toStop != null
    val showPermanentBtn = prefs.showPermanentBtn
    val showDownloadBtn = prefs.showDownloadBtn
    val showMeal = prefs.showMeal
    val activeProvider = uiState.linkedAccounts.firstOrNull { it.id == uiState.activeAccountId }?.provider ?: "bakalari"

    LaunchedEffect(uiState.activeAccountId, showMeal, uiState.stravaSummary.isLinked, activeProvider) {
        if (showMeal && (uiState.stravaSummary.isLinked || activeProvider == "edupage")) {
            onEnsureStravaLoaded()
        }
    }

    val topStatCount = (if (showAverage) 1 else 0) + (if (showHomeworks) 1 else 0) + (if (showTransitBanner) 1 else 0)
    val putMealInTopRow = showMeal && topStatCount <= 2
    val putMealInOwnRow = showMeal && topStatCount >= 3
    val statCount = topStatCount + if (putMealInTopRow) 1 else 0
    val compactStats = statCount >= 3

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (statCount > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compactStats) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showAverage) {
                    AverageWidgetCard(
                        size = DashboardWidgetSize.COMPACT,
                        uiState = uiState,
                        latestMarks = emptyList(),
                        compactText = compactStats,
                        modifier = Modifier.weight(1f),
                        fillHeight = false,
                        onClick = {
                            onHapticTick()
                            if (uiState.isPrivacyBlurred) onTogglePrivacyBlur() else onOpenMarksTab()
                        }
                    )
                }
                if (showHomeworks) {
                    HomeworksWidgetCard(
                        size = DashboardWidgetSize.COMPACT,
                        uiState = uiState,
                        topHomeworks = emptyList(),
                        compactText = compactStats,
                        modifier = Modifier.weight(1f),
                        fillHeight = false,
                        onClick = {
                            onHapticTick()
                            onOpenHomeworksTab()
                        }
                    )
                }
                if (showTransitBanner) {
                    TransitWidgetCard(
                        size = DashboardWidgetSize.COMPACT,
                        uiState = uiState,
                        nowMinute = nowMinute,
                        displayedBus = displayedBus,
                        activePinned = activePinned,
                        topTransitList = emptyList(),
                        compactText = compactStats,
                        isFreeDay = isFreeDayTransit,
                        modifier = Modifier.weight(1f),
                        fillHeight = false,
                        onClick = {
                            onHapticTick()
                            onOpenTransitSheet()
                        },
                        onLongClick = onLongClickTransit
                    )
                }
                if (putMealInTopRow) {
                    MealWidgetCard(
                        size = if (statCount == 1) DashboardWidgetSize.WIDE else DashboardWidgetSize.COMPACT,
                        uiState = uiState,
                        compactText = compactStats,
                        modifier = Modifier.weight(1f),
                        fillHeight = false,
                        onClick = {
                            onHapticTick()
                            onOpenStrava()
                        }
                    )
                }
            }
        }
        if (putMealInOwnRow) {
            MealWidgetCard(
                size = DashboardWidgetSize.WIDE,
                uiState = uiState,
                compactText = false,
                modifier = Modifier.fillMaxWidth(),
                fillHeight = false,
                onClick = {
                    onHapticTick()
                    onOpenStrava()
                }
            )
        }
        if (showPermanentBtn || showDownloadBtn) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showPermanentBtn) {
                    ActionWidgetCard(
                        size = DashboardWidgetSize.WIDE,
                        isActive = uiState.isPermanentTimetable,
                        activeIcon = Icons.Rounded.Home,
                        inactiveIcon = Icons.Rounded.CalendarMonth,
                        shortLabel = if (uiState.isPermanentTimetable) "Aktuální" else "Stálý",
                        fullLabel = if (uiState.isPermanentTimetable) "Aktuální týden" else "Stálý rozvrh",
                        hintLabel = "",
                        modifier = Modifier.weight(1f).height(42.dp),
                        onClick = {
                            onHapticTick()
                            onTogglePermanent()
                        }
                    )
                }
                if (showDownloadBtn) {
                    ActionWidgetCard(
                        size = DashboardWidgetSize.WIDE,
                        isActive = false,
                        activeIcon = Icons.Rounded.Download,
                        inactiveIcon = Icons.Rounded.Download,
                        shortLabel = if (exporting) "Ukládám…" else "Uložit",
                        fullLabel = if (exporting) "Ukládám…" else "Stáhnout rozvrh",
                        hintLabel = "",
                        enabled = !exporting && canExportGrid,
                        modifier = Modifier.weight(1f).height(42.dp),
                        onClick = {
                            onHapticTick()
                            onDownloadTimetable()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AverageWidgetCard(
    size: DashboardWidgetSize,
    uiState: AppUiState,
    latestMarks: List<Triple<String, String, String>>,
    compactText: Boolean,
    modifier: Modifier,
    fillHeight: Boolean,
    onClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val isTall = size.rowSpan >= 2
    val isNarrow = size.colSpan == 1
    Surface(
        modifier = modifier
            .then(if (fillHeight) Modifier else Modifier.height(44.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MiuixTheme.colorScheme.surfaceContainer
    ) {
        if (!isTall) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (compactText || isNarrow) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (!isNarrow) "Celkový průměr" else "Průměr",
                    fontSize = if (compactText) 11.5.sp else 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (uiState.isPrivacyBlurred) "•••" else uiState.overallAverage,
                    fontSize = if (compactText) 15.sp else 17.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(11.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Průměr",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1
                    )
                    Text(
                        text = if (uiState.isPrivacyBlurred) "•••" else uiState.overallAverage,
                        fontSize = if (isNarrow) 16.sp else 19.sp,
                        fontWeight = FontWeight.Black,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                }
                if (latestMarks.isEmpty()) {
                    Text("Žádné známky", fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        latestMarks.take(if (isNarrow) 2 else 3).forEach { (subj, grade, _) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = subj,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = if (uiState.isPrivacyBlurred) "•" else grade,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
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

@Composable
private fun HomeworksWidgetCard(
    size: DashboardWidgetSize,
    uiState: AppUiState,
    topHomeworks: List<cz.jonas.bakaplus.ui.viewmodel.UiHomework>,
    compactText: Boolean,
    modifier: Modifier,
    fillHeight: Boolean,
    onClick: () -> Unit
) {
    val countColor = if (uiState.pendingHomeworkCount > 0) Color(0xFFEF4444) else MiuixTheme.colorScheme.onSurface
    val isTall = size.rowSpan >= 2
    val isNarrow = size.colSpan == 1
    Surface(
        modifier = modifier
            .then(if (fillHeight) Modifier else Modifier.height(44.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MiuixTheme.colorScheme.surfaceContainer
    ) {
        if (!isTall) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (compactText || isNarrow) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (!isNarrow) "Aktivní úkoly" else "Úkoly",
                    fontSize = if (compactText) 11.5.sp else 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1
                )
                Text(
                    text = uiState.pendingHomeworkCount.toString(),
                    fontSize = if (compactText) 15.sp else 17.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = countColor,
                    maxLines = 1
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(11.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Úkoly", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Text(uiState.pendingHomeworkCount.toString(), fontSize = 18.sp, fontWeight = FontWeight.Black, color = countColor)
                }
                if (topHomeworks.isEmpty()) {
                    Text(
                        if (uiState.isActiveAccountEdupage) "Žádné úkoly" else "Vše splněno ✓",
                        fontSize = 11.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        topHomeworks.take(if (isNarrow) 2 else 3).forEach { hw ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isNarrow) hw.subject else "${hw.subject}: ${hw.plainText}",
                                    fontSize = 11.sp,
                                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hw.deadlineLabel.isNotBlank()) {
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = hw.deadlineLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 1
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TransitWidgetCard(
    size: DashboardWidgetSize,
    uiState: AppUiState,
    nowMinute: Instant,
    displayedBus: TransitConnection?,
    activePinned: PinnedTransitConnection?,
    topTransitList: List<TransitConnection>,
    compactText: Boolean,
    isFreeDay: Boolean = false,
    modifier: Modifier,
    fillHeight: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val isPinnedTile = activePinned != null
    val modeLabel = when {
        isFreeDay && displayedBus == null -> "Spoje"
        (activePinned?.mode ?: uiState.transitMode) == "morning" -> "Ráno"
        else -> "Domů"
    }
    val isTall = size.rowSpan >= 2
    val isNarrow = size.colSpan == 1

    Surface(
        modifier = modifier
            .then(if (fillHeight) Modifier else Modifier.height(44.dp))
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (isPinnedTile) Modifier.border(1.dp, sem.accentBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(14.dp),
        color = MiuixTheme.colorScheme.surfaceContainer
    ) {
        if (!isTall) {
            val lineLabel = remember(displayedBus) { displayedBus?.let(::primaryLineLabel) }
            val depIso = displayedBus?.let { it.firstBoardTime.ifBlank { it.startTime } }.orEmpty()
            val relLabel = remember(depIso, nowMinute) {
                if (depIso.isNotBlank()) formatRelativeMinutes(depIso, nowMinute) else ""
            }
            val dayTag = remember(depIso, nowMinute) {
                if (depIso.isNotBlank()) formatDepartureDayTag(depIso, nowMinute) else null
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val showLineBadge = maxWidth >= 140.dp && !lineLabel.isNullOrBlank()
                val showRelative = !isNarrow && maxWidth >= 220.dp && relLabel.isNotBlank()
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (compactText || isNarrow) 10.dp else 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (dayTag != null && !(isFreeDay && displayedBus == null)) {
                        Column(verticalArrangement = Arrangement.Center) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (isPinnedTile) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(10.dp))
                                }
                                Text(
                                    text = modeLabel,
                                    fontSize = if (compactText) 10.5.sp else 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = dayTag,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (isPinnedTile) {
                                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(11.dp))
                            }
                            Text(
                                text = modeLabel,
                                fontSize = if (compactText) 11.5.sp else 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1
                            )
                        }
                    }
                    if (isFreeDay && displayedBus == null) {
                        Text(
                            text = "Volno",
                            fontSize = if (compactText) 12.sp else 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1
                        )
                    } else if (uiState.transitLoading && displayedBus == null) {
                        ShimmerBox(Modifier.width(38.dp).height(16.dp), 5.dp)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (showLineBadge && lineLabel != null) {
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFF38BDF8).copy(alpha = 0.14f), RoundedCornerShape(5.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(lineLabel, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), maxLines = 1)
                                }
                            }
                            Text(
                                text = if (depIso.isNotBlank()) formatClockShort(depIso) else "--:--",
                                fontSize = if (compactText) 14.5.sp else 16.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF38BDF8),
                                maxLines = 1
                            )
                            if (showRelative) {
                                Text(relLabel, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(11.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val firstDayTag = remember(topTransitList, nowMinute) {
                        topTransitList.firstOrNull()?.let { formatDepartureDayTag(it.firstBoardTime.ifBlank { it.startTime }, nowMinute) }
                    }
                    Text(
                        text = if (isNarrow) (firstDayTag?.let { "$modeLabel · $it" } ?: modeLabel) else "Spoje · $modeLabel",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1
                    )
                    if (!isNarrow) {
                        Text(
                            text = uiState.transitContextLabel.ifBlank { "Další odjezdy" },
                            fontSize = 10.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isFreeDay && topTransitList.isEmpty()) {
                    Text("Volno · bez výuky", fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                } else if (topTransitList.isEmpty()) {
                    Text("Žádné spoje", fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        topTransitList.take(if (isNarrow) 2 else 3).forEach { conn ->
                            val dep = conn.firstBoardTime.ifBlank { conn.startTime }
                            val line = primaryLineLabel(conn)
                            val rel = formatRelativeMinutes(dep, nowMinute)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (!isNarrow && !line.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .background(Color(0xFF38BDF8).copy(alpha = 0.14f), RoundedCornerShape(5.dp))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(line, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                                        }
                                    }
                                    Text(formatClockShort(dep), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                                }
                                Text(rel, fontSize = 10.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NextLessonWidgetCard(
    size: DashboardWidgetSize,
    snapshot: NextLessonSnapshot?,
    modifier: Modifier
) {
    val sem = LocalStudentColors.current
    val isTall = size.rowSpan >= 2
    val isNarrow = size.colSpan == 1
    Surface(
        modifier = modifier.clip(RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = MiuixTheme.colorScheme.surfaceContainer
    ) {
        if (snapshot == null) {
            if (isNarrow && !isTall) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Hodina", fontSize = 10.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Text("Volno", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.size(15.dp))
                        Text("Aktuální hodina", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    }
                    Text("Dnes volno", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
            }
        } else {
            val h = snapshot.hour
            val subjName = if (isNarrow) h.subject.ifBlank { h.subjectName }.ifBlank { "H${h.hour}" }
            else h.subjectName.ifBlank { h.subject.ifBlank { "Hodina ${h.hour}" } }
            val room = h.room.takeIf { it.isNotBlank() && it != "?" }
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = if (isNarrow) 10.dp else 12.dp, vertical = if (isTall) 11.dp else 7.dp),
                verticalArrangement = if (isTall) Arrangement.SpaceBetween else Arrangement.Center
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isNarrow) (if (snapshot.isOngoing) "Teď" else "Další") else (if (snapshot.isOngoing) "Právě probíhá" else "Další hodina"),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (snapshot.isOngoing) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1
                    )
                    if (!isNarrow || isTall) {
                        Text(snapshot.timeHint, fontSize = 10.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = subjName,
                        fontSize = if (isTall) 15.sp else 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (room != null) {
                        Spacer(Modifier.width(4.dp))
                        Text(room, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
                    }
                }
                if (isTall) {
                    val detail = h.theme.ifBlank { h.teacherName.ifBlank { h.teacher } }
                    if (detail.isNotBlank()) {
                        Text(detail, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (snapshot.isOngoing) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(snapshot.progress.coerceIn(0.03f, 1f))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MiuixTheme.colorScheme.onSurface)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KomensWidgetCard(
    size: DashboardWidgetSize,
    uiState: AppUiState,
    unreadMessages: List<cz.jonas.bakaplus.ui.viewmodel.UiKomensMessage>,
    compactText: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val unread = uiState.unreadMessagesCount
    val isTall = size.rowSpan >= 2
    val isNarrow = size.colSpan == 1
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MiuixTheme.colorScheme.surfaceContainer
    ) {
        if (!isTall) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = if (compactText || isNarrow) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.Email,
                        contentDescription = null,
                        tint = if (unread > 0) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (!isNarrow && unreadMessages.isNotEmpty()) unreadMessages.first().raw.subject.ifBlank { "Komens" } else "Komens",
                        fontSize = if (compactText) 11.5.sp else 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = unread.toString(),
                    fontSize = if (compactText) 15.sp else 17.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (unread > 0) Color(0xFFEF4444) else MiuixTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(11.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Komens", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Text(unread.toString(), fontSize = 18.sp, fontWeight = FontWeight.Black, color = if (unread > 0) Color(0xFFEF4444) else MiuixTheme.colorScheme.onSurface)
                }
                if (unreadMessages.isEmpty()) {
                    Text("Vše přečteno", fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        unreadMessages.take(if (isNarrow) 2 else 3).forEach { msg ->
                            Text(
                                text = msg.raw.subject.ifBlank { msg.raw.sender },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseMealLocalDate(raw: String): LocalDate? {
    val clean = raw.trim().take(10)
    if (clean.isEmpty()) return null
    runCatching { return LocalDate.parse(clean) }
    val parts = clean.split(".")
    if (parts.size >= 3) {
        val d = parts[0].trim().toIntOrNull()
        val m = parts[1].trim().toIntOrNull()
        val y = parts[2].trim().take(4).toIntOrNull()
        if (d != null && m != null && y != null) {
            return runCatching { LocalDate.of(y, m, d) }.getOrNull()
        }
    }
    return null
}

private data class MealWidgetSnapshot(
    val dayLabel: String,
    val orderedMeals: List<StravaMealItem>,
    val fallbackMeal: StravaMealItem?,
    val creditText: String?,
    val isLinkedOrEdupage: Boolean
)

@Composable
private fun MealWidgetCard(
    size: DashboardWidgetSize,
    uiState: AppUiState,
    compactText: Boolean,
    modifier: Modifier,
    fillHeight: Boolean = true,
    onClick: () -> Unit
) {
    val isTall = size.rowSpan >= 2
    val isNarrow = size.colSpan == 1
    // Use bounded height only inside fixed-size tablet grid cells; wrap content in the phone bar so it never steals timetable height.
    val contentSizeMod = if (fillHeight) {
        Modifier.fillMaxSize()
    } else {
        Modifier.fillMaxWidth().heightIn(min = 44.dp)
    }
    val activeProvider = uiState.linkedAccounts.firstOrNull { it.id == uiState.activeAccountId }?.provider ?: "bakalari"
    val isLinkedOrEdupage = uiState.stravaSummary.isLinked ||
        uiState.stravaData?.linked == true ||
        uiState.stravaData?.available == true ||
        activeProvider == "edupage"

    val snapshot = remember(uiState.stravaData, isLinkedOrEdupage) {
        val data = uiState.stravaData
        val credit = if (data != null && data.hasKonto) "${Math.round(data.credit)} Kč" else null
        if (data == null || data.days.isEmpty()) {
            return@remember MealWidgetSnapshot("Oběd", emptyList(), null, credit, isLinkedOrEdupage)
        }
        val today = LocalDate.now(ZoneId.systemDefault())
        val parsedDays = data.days.map { it to parseMealLocalDate(it.datum) }
        val upcoming = parsedDays.filter { (_, ld) -> ld == null || !ld.isBefore(today) }
        val todayPair = parsedDays.firstOrNull { (_, ld) -> ld == today }
        val bestPair: Pair<StravaDayGroup, LocalDate?>? = when {
            todayPair != null && todayPair.first.meals.any { it.orderedCount > 0 } -> todayPair
            upcoming.any { (g, _) -> g.meals.any { it.orderedCount > 0 } } -> upcoming.first { (g, _) -> g.meals.any { it.orderedCount > 0 } }
            todayPair != null -> todayPair
            else -> upcoming.firstOrNull() ?: parsedDays.firstOrNull()
        }
        val bestDay = bestPair?.first
        val bestDate = bestPair?.second
        val dayLabel = when {
            bestDate == null -> "Oběd"
            bestDate == today -> "Dnes"
            bestDate == today.plusDays(1) -> "Zítra"
            else -> "${bestDate.dayOfMonth}. ${bestDate.monthValue}."
        }
        val ordered = bestDay?.meals?.filter { it.orderedCount > 0 }.orEmpty()
        val fallback = bestDay?.meals?.firstOrNull { !it.kind.contains("polévk", ignoreCase = true) } ?: bestDay?.meals?.firstOrNull()
        MealWidgetSnapshot(dayLabel, ordered, fallback, credit, isLinkedOrEdupage)
    }

    val primaryMeal = snapshot.orderedMeals.firstOrNull { !it.kind.contains("polévk", ignoreCase = true) }
        ?: snapshot.orderedMeals.firstOrNull()
    val hasOrdered = primaryMeal != null
    val mealTitleText = remember(primaryMeal, snapshot.fallbackMeal) {
        val m = primaryMeal ?: snapshot.fallbackMeal ?: return@remember ""
        m.description.ifBlank { m.name }.trim()
    }
    val shortMealText = remember(primaryMeal) {
        val raw = primaryMeal?.let { it.description.ifBlank { it.name } }.orEmpty().trim()
        if (raw.isEmpty()) {
            ""
        } else {
            // Strip parenthesized details before splitting on commas so "(paprika, cibule)" is never cut in half.
            val withoutParens = raw
                .replace(Regex("\\s*\\([^)]*\\)"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
            val cleaned = withoutParens
                .split(",", ";")
                .firstOrNull { it.isNotBlank() }
                ?.trim()
                .orEmpty()
                .ifBlank { withoutParens.ifBlank { raw } }
            cleaned.substringBefore(" (").trim().ifBlank { cleaned }
        }
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MiuixTheme.colorScheme.surfaceContainer
    ) {
        if (uiState.stravaLoading && uiState.stravaData == null) {
            Row(
                modifier = contentSizeMod.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.size(15.dp))
                ShimmerBox(Modifier.width(if (isNarrow) 46.dp else 96.dp).height(14.dp), 5.dp)
            }
        } else if (!snapshot.isLinkedOrEdupage) {
            Row(
                modifier = contentSizeMod.padding(horizontal = if (isNarrow) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.size(14.dp))
                    Text("Jídelna", fontSize = if (compactText) 11.5.sp else 12.5.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
                }
                if (!isNarrow) {
                    Text("Připojit", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
                }
            }
        } else if (!isTall && isNarrow) {
            // 1x1: compact lunch + up to 2 lines so long dish names stay readable
            Column(
                modifier = contentSizeMod.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = if (hasOrdered) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.size(12.dp))
                    Text(snapshot.dayLabel, fontSize = 10.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
                }
                Text(
                    text = when {
                        hasOrdered -> shortMealText.ifBlank { primaryMeal.name.ifBlank { "Objednáno" } }
                        uiState.stravaData == null -> "Jídelna"
                        else -> "Neobj."
                    },
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (hasOrdered) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else if (!isTall) {
            // 2x1: clean row with today's lunch (parens stripped) and credit
            Row(
                modifier = contentSizeMod.padding(horizontal = if (compactText) 10.dp else 14.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restaurant,
                        contentDescription = null,
                        tint = if (hasOrdered) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(15.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                hasOrdered -> "Oběd · ${snapshot.dayLabel.lowercase()}"
                                uiState.stravaData != null -> "Jídelna · ${snapshot.dayLabel.lowercase()}"
                                else -> "Jídelna"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                hasOrdered -> shortMealText.ifBlank { mealTitleText.ifBlank { "Objednáno" } }
                                uiState.stravaData == null -> "Otevřít jídelníček"
                                else -> "Nic neobjednáno"
                            },
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasOrdered) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val rightBadge = snapshot.creditText ?: if (hasOrdered) (primaryMeal.kind.takeIf { it.length <= 10 } ?: "Obj.") else null
                if (!rightBadge.isNullOrBlank()) {
                    Text(
                        text = rightBadge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1
                    )
                }
            }
        } else {
            // 1x2 & 2x2: full lunch detail + extra ordered items + credit
            Column(
                modifier = Modifier.fillMaxSize().padding(11.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isNarrow) snapshot.dayLabel else "Jídelna · ${snapshot.dayLabel}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1
                        )
                    }
                    if (!isNarrow && !snapshot.creditText.isNullOrBlank()) {
                        Text(
                            text = snapshot.creditText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
                if (hasOrdered) {
                    Text(
                        text = mealTitleText.ifBlank { primaryMeal.name.ifBlank { "Objednáno" } },
                        fontSize = if (isNarrow) 11.5.sp else 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = if (isNarrow) 3 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isNarrow && snapshot.orderedMeals.size > 1) {
                        val extra = snapshot.orderedMeals.firstOrNull { it != primaryMeal }
                        if (extra != null) {
                            Text(
                                text = "+ ${extra.description.ifBlank { extra.name }}",
                                fontSize = 10.5.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (uiState.stravaData == null) "Klepni pro načtení jídelníčku" else "Na ${snapshot.dayLabel.lowercase()} nic neobjednáno",
                        fontSize = 11.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isNarrow && !snapshot.creditText.isNullOrBlank()) {
                    Text(
                        text = snapshot.creditText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionWidgetCard(
    size: DashboardWidgetSize,
    isActive: Boolean,
    activeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    inactiveIcon: androidx.compose.ui.graphics.vector.ImageVector,
    shortLabel: String,
    fullLabel: String,
    hintLabel: String,
    enabled: Boolean = true,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val activeBg = MiuixTheme.colorScheme.onSurface
    val activeFg = if (sem.isDark) Color.Black else Color.White
    val fg = if (isActive) activeFg else MiuixTheme.colorScheme.onSurface
    val isTall = size.rowSpan >= 2
    val isNarrow = size.colSpan == 1

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) activeBg else MiuixTheme.colorScheme.surfaceContainerHigh
    ) {
        if (isTall) {
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(if (isActive) activeIcon else inactiveIcon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isNarrow) shortLabel else fullLabel,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (hintLabel.isNotBlank()) {
                    Text(
                        text = hintLabel,
                        fontSize = 10.5.sp,
                        color = fg.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(if (isActive) activeIcon else inactiveIcon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (isNarrow) shortLabel else fullLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
