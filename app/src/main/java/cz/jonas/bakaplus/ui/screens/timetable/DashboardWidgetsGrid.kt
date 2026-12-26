package cz.jonas.bakaplus.ui.screens.timetable

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.model.PinnedTransitConnection
import cz.jonas.bakaplus.data.model.TimetableHour
import cz.jonas.bakaplus.data.model.TransitConnection
import cz.jonas.bakaplus.data.model.connectionKey
import cz.jonas.bakaplus.data.repository.DashboardWidgetSize
import cz.jonas.bakaplus.data.repository.DashboardWidgetTile
import cz.jonas.bakaplus.data.repository.DashboardWidgetType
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

fun packWidgetRows(tiles: List<DashboardWidgetTile>): List<List<DashboardWidgetTile>> {
    val rows = mutableListOf<List<DashboardWidgetTile>>()
    var pendingCompact: DashboardWidgetTile? = null
    for (tile in tiles) {
        if (tile.size.colSpan >= 2) {
            if (pendingCompact != null) {
                rows.add(listOf(pendingCompact))
                pendingCompact = null
            }
            rows.add(listOf(tile))
        } else {
            if (pendingCompact == null) {
                pendingCompact = tile
            } else {
                rows.add(listOf(pendingCompact, tile))
                pendingCompact = null
            }
        }
    }
    if (pendingCompact != null) {
        rows.add(listOf(pendingCompact))
    }
    return rows
}

private fun parseClockLocal(raw: String): LocalTime? {
    val p = raw.trim().split(":")
    if (p.size < 2) return null
    val h = p[0].toIntOrNull() ?: return null
    val m = p[1].toIntOrNull() ?: return null
    return runCatching { LocalTime.of(h, m) }.getOrNull()
}

private fun formatRelativeMinutes(depIso: String, now: Instant): String {
    val ts = runCatching { Instant.parse(depIso) }.getOrNull() ?: return ""
    val mins = Duration.between(now, ts).toMinutes()
    return when {
        mins <= 0L -> "teď"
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
    onTogglePrivacyBlur: () -> Unit,
    onOpenMarksTab: () -> Unit,
    onOpenHomeworksTab: () -> Unit,
    onOpenKomens: () -> Unit,
    onOpenTransitSheet: () -> Unit,
    onLongClickTransit: () -> Unit,
    onTogglePermanent: () -> Unit,
    onDownloadTimetable: () -> Unit,
    onHapticTick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val transitConfigured = uiState.transitConfig.enabled &&
        uiState.transitConfig.fromStop != null &&
        uiState.transitConfig.toStop != null

    val visibleTiles = remember(tiles, transitConfigured) {
        tiles.filter { it.type != DashboardWidgetType.TRANSIT || transitConfigured }
    }
    if (visibleTiles.isEmpty()) return

    val rows = remember(visibleTiles) { packWidgetRows(visibleTiles) }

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

    val topHomeworks = remember(uiState.activeHomeworks) {
        uiState.activeHomeworks.filter { !it.isDone }.take(3)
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
                    timeHint = "do ${h.endTime.take(5)} · zbývá $leftMin min"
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
            val hint = when {
                untilMin < 60 -> "za $untilMin min (${upcoming.beginTime.take(5)})"
                else -> "v ${upcoming.beginTime.take(5)}"
            }
            NextLessonSnapshot(
                isOngoing = false,
                hour = upcoming,
                progress = 0f,
                timeHint = hint
            )
        } else null
    }

    val topTransitList = remember(upcomingConnections, activePinned, displayedBus) {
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

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isCompactLayout && rowTiles.size > 1) 6.dp else 8.dp)
            ) {
                rowTiles.forEach { tile ->
                    val mod = Modifier.weight(1f)
                    when (tile.type) {
                        DashboardWidgetType.AVERAGE -> AverageWidgetCard(
                            size = tile.size,
                            uiState = uiState,
                            latestMarks = latestMarks,
                            compactText = isCompactLayout && rowTiles.size > 1,
                            modifier = mod,
                            onClick = {
                                onHapticTick()
                                if (uiState.isPrivacyBlurred) onTogglePrivacyBlur() else onOpenMarksTab()
                            }
                        )
                        DashboardWidgetType.HOMEWORKS -> HomeworksWidgetCard(
                            size = tile.size,
                            uiState = uiState,
                            topHomeworks = topHomeworks,
                            compactText = isCompactLayout && rowTiles.size > 1,
                            modifier = mod,
                            onClick = {
                                onHapticTick()
                                onOpenHomeworksTab()
                            }
                        )
                        DashboardWidgetType.TRANSIT -> TransitWidgetCard(
                            size = tile.size,
                            uiState = uiState,
                            nowMinute = nowMinute,
                            displayedBus = displayedBus,
                            activePinned = activePinned,
                            topTransitList = topTransitList,
                            compactText = isCompactLayout && rowTiles.size > 1,
                            modifier = mod,
                            onClick = {
                                onHapticTick()
                                onOpenTransitSheet()
                            },
                            onLongClick = onLongClickTransit
                        )
                        DashboardWidgetType.NEXT_LESSON -> NextLessonWidgetCard(
                            size = tile.size,
                            snapshot = nextLessonInfo,
                            modifier = mod
                        )
                        DashboardWidgetType.KOMENS -> KomensWidgetCard(
                            size = tile.size,
                            uiState = uiState,
                            compactText = isCompactLayout && rowTiles.size > 1,
                            modifier = mod,
                            onClick = {
                                onHapticTick()
                                onOpenKomens()
                            }
                        )
                        DashboardWidgetType.PERMANENT_BTN -> {
                            val activeBtnBg = MiuixTheme.colorScheme.onSurface
                            val activeBtnFg = if (sem.isDark) Color.Black else Color.White
                            Surface(
                                modifier = mod
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onHapticTick()
                                        onTogglePermanent()
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (uiState.isPermanentTimetable) activeBtnBg else MiuixTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isPermanentTimetable) Icons.Rounded.Home else Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = if (uiState.isPermanentTimetable) activeBtnFg else MiuixTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (uiState.isPermanentTimetable) "Aktuální týden" else "Stálý rozvrh",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (uiState.isPermanentTimetable) activeBtnFg else MiuixTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        DashboardWidgetType.DOWNLOAD_BTN -> {
                            Surface(
                                modifier = mod
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !exporting && canExportGrid) {
                                        onHapticTick()
                                        onDownloadTimetable()
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = MiuixTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (exporting) "Ukládám…" else "Stáhnout rozvrh",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MiuixTheme.colorScheme.onSurface,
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

@Composable
fun PhoneCompactWidgetsBar(
    uiState: AppUiState,
    nowMinute: Instant,
    displayedBus: TransitConnection?,
    activePinned: PinnedTransitConnection?,
    exporting: Boolean,
    canExportGrid: Boolean,
    onTogglePrivacyBlur: () -> Unit,
    onOpenMarksTab: () -> Unit,
    onOpenHomeworksTab: () -> Unit,
    onOpenTransitSheet: () -> Unit,
    onLongClickTransit: () -> Unit,
    onTogglePermanent: () -> Unit,
    onDownloadTimetable: () -> Unit,
    onHapticTick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val prefs = uiState.widgetsPrefs
    val showAverage = prefs.showAverage
    val showHomeworks = prefs.showHomeworks
    val showTransitBanner = prefs.showTransit &&
        uiState.transitConfig.enabled &&
        uiState.transitConfig.fromStop != null &&
        uiState.transitConfig.toStop != null
    val showPermanentBtn = prefs.showPermanentBtn
    val showDownloadBtn = prefs.showDownloadBtn

    val statCount = (if (showAverage) 1 else 0) + (if (showHomeworks) 1 else 0) + (if (showTransitBanner) 1 else 0)
    val compactStats = statCount >= 3

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (statCount > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compactStats) 6.dp else 8.dp)
            ) {
                if (showAverage) {
                    AverageWidgetCard(
                        size = DashboardWidgetSize.COMPACT,
                        uiState = uiState,
                        latestMarks = emptyList(),
                        compactText = compactStats,
                        modifier = Modifier.weight(1f),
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
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onHapticTick()
                            onOpenTransitSheet()
                        },
                        onLongClick = onLongClickTransit
                    )
                }
            }
        }
        if (showPermanentBtn || showDownloadBtn) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showPermanentBtn) {
                    val activeBtnBg = MiuixTheme.colorScheme.onSurface
                    val activeBtnFg = if (sem.isDark) Color.Black else Color.White
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onHapticTick()
                                onTogglePermanent()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (uiState.isPermanentTimetable) activeBtnBg else MiuixTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (uiState.isPermanentTimetable) Icons.Rounded.Home else Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = if (uiState.isPermanentTimetable) activeBtnFg else MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (uiState.isPermanentTimetable) "Aktuální týden" else "Stálý rozvrh",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.isPermanentTimetable) activeBtnFg else MiuixTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (showDownloadBtn) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !exporting && canExportGrid) {
                                onHapticTick()
                                onDownloadTimetable()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = MiuixTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (exporting) "Ukládám…" else "Stáhnout rozvrh",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurface,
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

@Composable
private fun AverageWidgetCard(
    size: DashboardWidgetSize,
    uiState: AppUiState,
    latestMarks: List<Triple<String, String, String>>,
    compactText: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    if (size != DashboardWidgetSize.TALL) {
        Surface(
            modifier = modifier
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(12.dp),
            color = MiuixTheme.colorScheme.surfaceContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (compactText) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (size == DashboardWidgetSize.WIDE) "Celkový průměr" else "Průměr",
                    fontSize = if (compactText) 11.5.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1
                )
                Text(
                    text = if (uiState.isPrivacyBlurred) "•••" else uiState.overallAverage,
                    fontSize = if (compactText) 15.sp else 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    } else {
        Surface(
            modifier = modifier
                .heightIn(min = 110.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(14.dp),
            color = MiuixTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Průměr",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    Text(
                        text = if (uiState.isPrivacyBlurred) "•••" else uiState.overallAverage,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                }
                if (latestMarks.isEmpty()) {
                    Text(
                        text = "Zatím žádné známky",
                        fontSize = 11.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        latestMarks.forEach { (subj, grade, _) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = subj,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (sem.isDark) Color.White.copy(alpha = 0.08f)
                                            else Color.Black.copy(alpha = 0.06f)
                                        )
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (uiState.isPrivacyBlurred) "•" else grade,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MiuixTheme.colorScheme.onSurface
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
    onClick: () -> Unit
) {
    val countColor = if (uiState.pendingHomeworkCount > 0) Color(0xFFEF4444) else MiuixTheme.colorScheme.onSurface
    if (size != DashboardWidgetSize.TALL) {
        Surface(
            modifier = modifier
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(12.dp),
            color = MiuixTheme.colorScheme.surfaceContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (compactText) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (size == DashboardWidgetSize.WIDE) "Aktivní úkoly" else "Úkoly",
                    fontSize = if (compactText) 11.5.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1
                )
                Text(
                    text = uiState.pendingHomeworkCount.toString(),
                    fontSize = if (compactText) 15.sp else 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = countColor,
                    maxLines = 1
                )
            }
        }
    } else {
        Surface(
            modifier = modifier
                .heightIn(min = 110.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(14.dp),
            color = MiuixTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Úkoly",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    Text(
                        text = uiState.pendingHomeworkCount.toString(),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = countColor
                    )
                }
                if (topHomeworks.isEmpty()) {
                    Text(
                        text = "Vše splněno ✓",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        topHomeworks.forEach { hw ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${hw.subject}: ${hw.plainText}",
                                    fontSize = 11.5.sp,
                                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hw.deadlineLabel.isNotBlank()) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = hw.deadlineLabel,
                                        fontSize = 11.sp,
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
    modifier: Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val isPinnedTile = activePinned != null
    val modeLabel = if ((activePinned?.mode ?: uiState.transitMode) == "morning") "Ráno" else "Domů"

    if (size != DashboardWidgetSize.TALL) {
        Surface(
            modifier = modifier
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(
                    if (isPinnedTile) Modifier.border(1.dp, sem.accentBlue.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    else Modifier
                )
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
            shape = RoundedCornerShape(12.dp),
            color = MiuixTheme.colorScheme.surfaceContainer
        ) {
            val lineLabel = remember(displayedBus) { displayedBus?.let(::primaryLineLabel) }
            val depIso = displayedBus?.let { it.firstBoardTime.ifBlank { it.startTime } }.orEmpty()
            val relLabel = remember(depIso, nowMinute) {
                if (depIso.isNotBlank()) formatRelativeMinutes(depIso, nowMinute) else ""
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val showLineBadge = maxWidth >= 145.dp && !lineLabel.isNullOrBlank()
                val showRelative = size == DashboardWidgetSize.WIDE && maxWidth >= 220.dp && relLabel.isNotBlank()
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (compactText) 10.dp else 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isPinnedTile) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Vybraný spoj",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = modeLabel,
                            fontSize = if (compactText) 11.5.sp else 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1
                        )
                    }
                    if (uiState.transitLoading && displayedBus == null) {
                        ShimmerBox(Modifier.width(38.dp).height(16.dp), 5.dp)
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showLineBadge && lineLabel != null) {
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFF38BDF8).copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = lineLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF38BDF8),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = if (depIso.isNotBlank()) formatClockShort(depIso) else "--:--",
                                fontSize = if (compactText) 14.5.sp else 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF38BDF8),
                                maxLines = 1
                            )
                            if (showRelative) {
                                Text(
                                    text = relLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        Surface(
            modifier = modifier
                .heightIn(min = 110.dp)
                .clip(RoundedCornerShape(14.dp))
                .then(
                    if (isPinnedTile) Modifier.border(1.dp, sem.accentBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    else Modifier
                )
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
            shape = RoundedCornerShape(14.dp),
            color = MiuixTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isPinnedTile) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = "Spoje · $modeLabel",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                    Text(
                        text = uiState.transitContextLabel.ifBlank { "Další odjezdy" },
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (uiState.transitLoading && topTransitList.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShimmerBox(Modifier.fillMaxWidth().height(18.dp), 5.dp)
                        ShimmerBox(Modifier.fillMaxWidth(0.75f).height(18.dp), 5.dp)
                    }
                } else if (topTransitList.isEmpty()) {
                    Text(
                        text = "Žádné nejbližší spoje",
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        topTransitList.forEach { conn ->
                            val dep = conn.firstBoardTime.ifBlank { conn.startTime }
                            val line = primaryLineLabel(conn)
                            val rel = formatRelativeMinutes(dep, nowMinute)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!line.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .background(Color(0xFF38BDF8).copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = line,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF38BDF8)
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatClockShort(dep),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF38BDF8)
                                    )
                                }
                                Text(
                                    text = rel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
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
    val isTall = size == DashboardWidgetSize.TALL
    Surface(
        modifier = modifier
            .then(if (isTall) Modifier.heightIn(min = 104.dp) else Modifier.height(50.dp))
            .clip(RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = MiuixTheme.colorScheme.surfaceContainer
    ) {
        if (snapshot == null) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Aktuální hodina",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
                Text(
                    text = "Dnes volno",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        } else {
            val h = snapshot.hour
            val subjName = h.subjectName.ifBlank { h.subject.ifBlank { "Hodina ${h.hour}" } }
            val room = h.room.takeIf { it.isNotBlank() && it != "?" }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = if (isTall) 12.dp else 7.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTall) 8.dp else 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (snapshot.isOngoing) "Právě probíhá" else "Další hodina",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (snapshot.isOngoing) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    Text(
                        text = snapshot.timeHint,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = subjName,
                        fontSize = if (isTall) 15.sp else 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (room != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = room,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
                if (isTall) {
                    val detail = h.theme.ifBlank { h.teacherName.ifBlank { h.teacher } }
                    if (detail.isNotBlank()) {
                        Text(
                            text = detail,
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (snapshot.isOngoing) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (sem.isDark) Color.White.copy(alpha = 0.12f)
                                    else Color.Black.copy(alpha = 0.08f)
                                )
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
    compactText: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val unread = uiState.unreadMessagesCount
    val latestUnread = remember(uiState.receivedMessages) {
        uiState.receivedMessages.firstOrNull { it.raw.unread || (it.raw.canConfirm && !it.raw.confirmed) }
    }
    Surface(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MiuixTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (compactText) 10.dp else 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Email,
                    contentDescription = null,
                    tint = if (unread > 0) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (size == DashboardWidgetSize.WIDE && latestUnread != null) {
                        latestUnread.raw.subject.ifBlank { "Komens" }
                    } else "Komens",
                    fontSize = if (compactText) 11.5.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = unread.toString(),
                fontSize = if (compactText) 15.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (unread > 0) Color(0xFFEF4444) else MiuixTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
