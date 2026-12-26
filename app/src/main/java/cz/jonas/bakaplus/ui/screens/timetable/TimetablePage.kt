package cz.jonas.bakaplus.ui.screens.timetable

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Tram
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.model.TimetableDay
import cz.jonas.bakaplus.data.model.TimetableHour
import cz.jonas.bakaplus.data.model.TransitConnection
import cz.jonas.bakaplus.data.model.TransitLeg
import cz.jonas.bakaplus.data.model.connectionKey
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.components.ContextMenuAction
import cz.jonas.bakaplus.ui.components.ContextMenuState
import cz.jonas.bakaplus.ui.components.LocalWindowLayout
import cz.jonas.bakaplus.ui.components.ShimmerBox
import cz.jonas.bakaplus.ui.components.StudentContextMenuSheet
import cz.jonas.bakaplus.ui.components.TimetableGridSkeleton
import cz.jonas.bakaplus.ui.components.TransitRouteDetails
import cz.jonas.bakaplus.ui.components.TransitSkeleton
import cz.jonas.bakaplus.ui.components.rememberCurrentMinute
import cz.jonas.bakaplus.ui.navigation.protectGridFromPager
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

private data class HolidayRowItem(
    val dayShort: String,
    val dayNumLabel: String,
    val isToday: Boolean,
    val description: String,
    val isReditelske: Boolean
)

internal data class PeriodColumn(
    val key: String,
    val label: String,
    val beginTime: String,
    val endTime: String,
    val timeRangeShort: String,
    val startMin: Int?,
    val endMin: Int?,
    val sortOrder: Int
)

internal data class TimetableGridData(
    val columns: List<PeriodColumn>,
    val rows: List<Pair<TimetableDay, List<List<TimetableHour>?>>>
)

@Immutable
private data class PrecomputedLessonTile(
    val day: TimetableDay,
    val hour: TimetableHour,
    val displaySubject: String,
    val group: String,
    val roomLabel: String,
    val hasNotice: Boolean,
    val hasTask: Boolean,
    val canceled: Boolean,
    val bg: Color,
    val borderColor: Color,
    val borderWidthDp: Float = 1f,
    val textColor: Color
)

@Immutable
private data class PrecomputedRow(
    val day: TimetableDay,
    val isToday: Boolean,
    val dayShort: String,
    val dayNumLabel: String,
    val isFreeDay: Boolean,
    val isReditelske: Boolean,
    val cells: List<List<PrecomputedLessonTile>>
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimetablePage(
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    onLoadWeek: (weekOffset: Int, permanent: Boolean) -> Unit,
    onTimetableTouchChanged: (Boolean) -> Unit = {},
    onOpenMarksTab: () -> Unit,
    onOpenSubjectMarks: (String) -> Unit = { onOpenMarksTab() },
    onOpenHomeworksTab: () -> Unit,
    onOpenTransit: () -> Unit = {},
    onTogglePrivacyBlur: () -> Unit = {},
    onToast: (String, Boolean) -> Unit = { _, _ -> }
) {
    val sem = LocalStudentColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val nowMinutesState = remember { mutableFloatStateOf(currentMinutesFloat()) }
    var selectedLesson by remember { mutableStateOf<Pair<TimetableDay, TimetableHour>?>(null) }
    var showTransitSheet by remember { mutableStateOf(false) }
    var contextMenuState by remember { mutableStateOf<ContextMenuState?>(null) }
    var exporting by remember { mutableStateOf(false) }
    val haptic = LocalHaptic.current
    val clipboard = LocalClipboardManager.current
    val windowLayout = LocalWindowLayout.current

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onTimetableTouchChanged(false) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMinutesState.floatValue = currentMinutesFloat()
            delay(15_000L)
        }
    }

    val todayIso = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
    val grid = remember(uiState.timetableDays) { buildTimetableGrid(uiState.timetableDays) }
    val weekRangeLabel = remember(uiState.timetableDays, uiState.weekOffset) {
        computeWeekRangeLabel(uiState.timetableDays, uiState.weekOffset)
    }

    val onSurface = MiuixTheme.colorScheme.onSurface
    val baseCardSurface = MiuixTheme.colorScheme.surfaceContainer
    val precomputedRows = remember(
        grid,
        uiState.activeHomeworks,
        uiState.showRecordedHighlight,
        uiState.isPermanentTimetable,
        sem.isDark,
        onSurface,
        baseCardSurface,
        todayIso
    ) {
        val hwByDate = HashMap<String, MutableList<String>>()
        for (hw in uiState.activeHomeworks) {
            if (hw.isDone) continue
            val d = hw.deadlineIso.take(10)
            val s = hw.subject.trim().lowercase()
            if (d.isNotEmpty() && s.isNotEmpty()) {
                hwByDate.getOrPut(d) { mutableListOf() }.add(s)
            }
        }
        grid.rows.map { (day, rawCells) ->
            val dStr = day.date?.take(10).orEmpty()
            val dayHwSubjects = if (dStr.isNotEmpty()) hwByDate[dStr] else null
            val isToday = !uiState.isPermanentTimetable && day.date == todayIso
            val dayNum = day.date?.split("-")?.getOrNull(2)?.toIntOrNull()?.toString().orEmpty()
            val isFree = day.isHoliday || rawCells.isEmpty()
            val isReditelske = day.description.contains("ředitelské", ignoreCase = true)

            val mappedCells = if (isFree) emptyList() else {
                rawCells.map { group ->
                    if (group == null || (group.size == 1 && group[0].isEmpty && group[0].change == null)) {
                        emptyList()
                    } else {
                        group.map { hour ->
                            val canceled = isHourCanceled(hour)
                            val changed = hour.change != null && !canceled
                            val recorded = hour.recorded && uiState.showRecordedHighlight
                            val hasNotice = hour.notice.isNotBlank() && hour.notice.trim() != hour.theme.trim()
                            val hasTask = if (dayHwSubjects == null) false else {
                                val sName = hour.subjectName.trim().lowercase()
                                val sShort = hour.subject.trim().lowercase()
                                dayHwSubjects.any { hwSub ->
                                    (sName.isNotEmpty() && hwSub == sName) ||
                                        (sShort.isNotEmpty() && hwSub.startsWith(sShort))
                                }
                            }
                            val bg: Color
                            val borderColor: Color
                            val borderWidthDp: Float
                            val textColor: Color
                            // In dark mode the outer timetable card is pure AMOLED black, so
                            // composite translucent status fills over the original #1A1A20 card
                            // surface to preserve their exact original tint and brightness.
                            when {
                                canceled -> {
                                    bg = if (!sem.isDark) {
                                        Color(0xFF10B981).copy(alpha = 0.12f)
                                    } else {
                                        Color(0xFF22C55E).copy(alpha = 0.20f).compositeOver(baseCardSurface)
                                    }
                                    borderColor = if (!sem.isDark) Color(0xFF10B981).copy(alpha = 0.35f) else Color(0xFF22C55E).copy(alpha = 0.45f)
                                    borderWidthDp = 1f
                                    textColor = if (!sem.isDark) Color(0xFF047857) else Color(0xFF4ADE80)
                                }
                                changed -> {
                                    bg = if (!sem.isDark) {
                                        Color(0xFFF43F5E).copy(alpha = 0.12f)
                                    } else {
                                        Color(0xFFEF4444).copy(alpha = 0.20f).compositeOver(baseCardSurface)
                                    }
                                    borderColor = if (recorded) Color(0xFF38BDF8).copy(alpha = 0.60f) else Color(0xFFEF4444).copy(alpha = 0.45f)
                                    borderWidthDp = if (recorded) 2f else 1f
                                    textColor = if (!sem.isDark) Color(0xFFBE123C) else Color(0xFFF87171)
                                }
                                recorded -> {
                                    bg = if (!sem.isDark) {
                                        Color(0xFF0EA5E9).copy(alpha = 0.12f)
                                    } else {
                                        Color(0xFF38BDF8).copy(alpha = 0.18f).compositeOver(baseCardSurface)
                                    }
                                    borderColor = if (!sem.isDark) Color(0xFF0EA5E9).copy(alpha = 0.35f) else Color(0xFF7DD3FC).copy(alpha = 0.40f)
                                    borderWidthDp = 1f
                                    textColor = if (!sem.isDark) Color(0xFF075985) else Color(0xFFBAE6FD)
                                }
                                else -> {
                                    bg = if (!sem.isDark) Color(0xFFF1F5F9) else Color(0xFF24242C)
                                    borderColor = if (!sem.isDark) Color(0xFFE2E8F0) else Color.White.copy(alpha = 0.12f)
                                    borderWidthDp = 1f
                                    textColor = onSurface
                                }
                            }
                            PrecomputedLessonTile(
                                day = day,
                                hour = hour,
                                displaySubject = getTileSubject(hour, canceled),
                                group = hour.group,
                                roomLabel = if (!canceled && hour.room.isNotBlank()) hour.room else " ",
                                hasNotice = hasNotice,
                                hasTask = hasTask,
                                canceled = canceled,
                                bg = bg,
                                borderColor = borderColor,
                                borderWidthDp = borderWidthDp,
                                textColor = textColor
                            )
                        }
                    }
                }
            }

            PrecomputedRow(
                day = day,
                isToday = isToday,
                dayShort = day.dayName.take(2),
                dayNumLabel = if (!uiState.isPermanentTimetable && dayNum.isNotEmpty()) "$dayNum." else "",
                isFreeDay = isFree,
                isReditelske = isReditelske,
                cells = mappedCells
            )
        }
    }

    // Only show the live red time indicator when today is actually a teaching day with lessons
    val hasTodayRow = remember(precomputedRows) {
        precomputedRows.any { it.isToday && !it.isFreeDay && it.cells.any { g -> g.isNotEmpty() } }
    }
    val showAverage = uiState.widgetsPrefs.showAverage
    val showHomeworks = uiState.widgetsPrefs.showHomeworks
    val showPermanentBtn = uiState.widgetsPrefs.showPermanentBtn
    val showDownloadBtn = uiState.widgetsPrefs.showDownloadBtn
    val showTransitBanner = uiState.widgetsPrefs.showTransit &&
        uiState.transitConfig.enabled &&
        uiState.transitConfig.fromStop != null &&
        uiState.transitConfig.toStop != null

    val openLessonContextMenu: (PrecomputedLessonTile) -> Unit = { tile ->
        haptic("medium")
        val h = tile.hour
        val subjTitle = if (tile.canceled) "Odpadá (${tile.displaySubject})"
        else h.subjectName.ifBlank { h.subject.ifBlank { "Hodina ${h.hour}" } }
        val subtitle = listOfNotNull(
            h.beginTime.takeIf { it.isNotBlank() }?.let { bt -> if (h.endTime.isNotBlank()) "$bt–${h.endTime}" else bt },
            h.room.takeIf { it.isNotBlank() && it != "?" && !tile.canceled }?.let { "Učebna $it" },
            h.teacherName.ifBlank { h.teacher }.takeIf { it.isNotBlank() && !tile.canceled }
        ).joinToString(" · ")
        val actions = buildList {
            add(
                ContextMenuAction(
                    label = "Detail hodiny",
                    icon = Icons.Rounded.Info,
                    primary = true,
                    onSelect = { selectedLesson = tile.day to h }
                )
            )
            add(
                ContextMenuAction(
                    label = "Známky z předmětu",
                    sublabel = subjTitle,
                    icon = Icons.Rounded.School,
                    onSelect = {
                        val target = h.subjectName.ifBlank { h.subject.ifBlank { tile.displaySubject } }
                        onOpenSubjectMarks(target)
                    }
                )
            )
            if (tile.hasTask) {
                add(
                    ContextMenuAction(
                        label = "Přejít na úkoly",
                        sublabel = "V tento den je zadán úkol",
                        icon = Icons.Rounded.CheckBox,
                        onSelect = { onOpenHomeworksTab() }
                    )
                )
            }
            add(
                ContextMenuAction(
                    label = "Zkopírovat informace o hodině",
                    sublabel = subtitle.ifBlank { null },
                    icon = Icons.Rounded.ContentCopy,
                    onSelect = {
                        val copyText = listOfNotNull(
                            subjTitle,
                            subtitle.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        clipboard.setText(AnnotatedString(copyText))
                        onToast("Informace o hodině zkopírovány", false)
                    }
                )
            )
        }
        contextMenuState = ContextMenuState(
            title = subjTitle,
            subtitle = subtitle,
            actions = actions
        )
    }

    val openTransitContextMenu: () -> Unit = {
        haptic("medium")
        val actions = buildList {
            if (uiState.transitConfig.morningEnabled) {
                add(
                    ContextMenuAction(
                        label = "Ranní spoje do školy",
                        icon = Icons.Rounded.DirectionsBus,
                        primary = uiState.transitMode == "morning",
                        onSelect = {
                            viewModel.toggleTransitMode("morning")
                            showTransitSheet = true
                        }
                    )
                )
            }
            add(
                ContextMenuAction(
                    label = "Spoje po škole",
                    icon = Icons.Rounded.DirectionsBus,
                    primary = uiState.transitMode == "after_school",
                    onSelect = {
                        viewModel.toggleTransitMode("after_school")
                        showTransitSheet = true
                    }
                )
            )
            add(
                ContextMenuAction(
                    label = "Odjezdy teď",
                    icon = Icons.Rounded.Schedule,
                    primary = uiState.transitMode == "now",
                    onSelect = {
                        viewModel.toggleTransitMode("now")
                        showTransitSheet = true
                    }
                )
            )
            if (uiState.pinnedTransit != null && viewModel.isPinnedTransitValid(uiState.pinnedTransit)) {
                add(
                    ContextMenuAction(
                        label = "Zrušit vybraný spoj",
                        icon = Icons.Rounded.Close,
                        destructive = true,
                        onSelect = { viewModel.unpinTransitConnection() }
                    )
                )
            }
            add(
                ContextMenuAction(
                    label = "Aktualizovat spoje",
                    icon = Icons.Rounded.Refresh,
                    onSelect = { viewModel.loadTransitConnections(showFeedback = true) }
                )
            )
            add(
                ContextMenuAction(
                    label = "Nastavit zastávky",
                    icon = Icons.Rounded.Settings,
                    onSelect = { onOpenTransit() }
                )
            )
        }
        val fromName = uiState.transitConfig.fromStop?.name.orEmpty()
        val toName = uiState.transitConfig.toStop?.name.orEmpty()
        contextMenuState = ContextMenuState(
            title = "Autobusy a spoje",
            subtitle = if (fromName.isNotBlank() && toName.isNotBlank()) "$fromName ↔ $toName" else "",
            actions = actions
        )
    }

    val weekBarContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!uiState.isPermanentTimetable) {
                Surface(
                    modifier = Modifier
                        .width(58.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            haptic("tick")
                            onLoadWeek(uiState.weekOffset - 1, false)
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = MiuixTheme.colorScheme.surfaceContainerHigh
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Předchozí týden",
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    }
                }

                val isCurrentWeek = uiState.weekOffset == 0
                val backToCurrentBg = if (sem.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.05f)
                val backToCurrentBorder = if (sem.isDark) Color.White.copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.28f)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isCurrentWeek) {
                            haptic("tick")
                            onLoadWeek(0, false)
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCurrentWeek) {
                        if (sem.isDark) Color.White.copy(alpha = 0.05f) else Color.White
                    } else {
                        backToCurrentBg
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                1.dp,
                                if (isCurrentWeek) MiuixTheme.colorScheme.outline.copy(alpha = 0.2f)
                                else backToCurrentBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isCurrentWeek) "Tento týden" else "Zpět na aktuální",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        if (weekRangeLabel.isNotEmpty()) {
                            Text(
                                text = " • $weekRangeLabel",
                                fontSize = 12.sp,
                                color = if (isCurrentWeek) {
                                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                                } else {
                                    MiuixTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .width(58.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            haptic("tick")
                            onLoadWeek(uiState.weekOffset + 1, false)
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = MiuixTheme.colorScheme.surfaceContainerHigh
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Další týden",
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                val permBg = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
                val permBorder = if (sem.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f)
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(12.dp),
                    color = permBg
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(1.dp, permBorder, RoundedCornerShape(12.dp)),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Stálý rozvrh",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    val gridContent: @Composable (Modifier) -> Unit = { gridModifier ->
        BoxWithConstraints(modifier = gridModifier) {
            val rowCount = precomputedRows.size.coerceAtLeast(1)
            val gapDp = 6.dp
            val headerHeight = 34.dp
            val cardPad = 6.dp
            val availForRows = maxHeight - cardPad * 2 - headerHeight - (gapDp * rowCount)
            val cellSizeDp = (availForRows / rowCount).coerceIn(48.dp, 128.dp)
            val needsVerticalScroll = availForRows < (48.dp * rowCount)

            val hScrollState = rememberScrollState()
            val vScrollState = rememberScrollState()
            val hOverscroll = rememberOverscrollEffect()
            val vOverscroll = rememberOverscrollEffect()

            val cardBg = if (!sem.isDark) Color.White else Color.Black
            val cardBorder = if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)
            val blockPagerHorizontalSwipe = remember {
                object : NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset = Offset(x = available.x, y = 0f)

                    override suspend fun onPostFling(
                        consumed: Velocity,
                        available: Velocity
                    ): Velocity = Velocity(x = available.x, y = 0f)
                }
            }

            val hasGridData = grid.columns.isNotEmpty() && precomputedRows.isNotEmpty()
            val gridPhase = when {
                hasGridData -> 2
                uiState.isLoading || uiState.isTimetableLoading -> 0
                else -> 1
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .protectGridFromPager(onTimetableTouchChanged)
                    .nestedScroll(blockPagerHorizontalSwipe)
                    .background(cardBg, RoundedCornerShape(14.dp))
                    .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                    .padding(cardPad)
            ) {
                Crossfade(
                    targetState = gridPhase,
                    animationSpec = tween(durationMillis = 160),
                    label = "timetableGridPhase"
                ) { phase ->
                if (phase == 0) {
                    TimetableGridSkeleton()
                } else if (phase == 1) {
                    val fallbackDayShorts = listOf("Po", "Út", "St", "Čt", "Pá")
                        val fallbackDesc = if (uiState.isPermanentTimetable) "Žádný rozvrh" else "Volno"
                        val mondayDate = remember(uiState.weekOffset) {
                            LocalDate.now()
                                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                                .plusWeeks(uiState.weekOffset.toLong())
                        }
                        val lastNonEmptyHolidayRows = remember { mutableStateOf<List<HolidayRowItem>>(emptyList()) }
                        val computedHolidayRows = remember(precomputedRows, uiState.timetableDays, mondayDate, todayIso, uiState.isPermanentTimetable, fallbackDesc) {
                            if (precomputedRows.isNotEmpty()) {
                                precomputedRows.map { row ->
                                    val desc = row.day.description.trim().ifEmpty { fallbackDesc }
                                    HolidayRowItem(
                                        dayShort = row.dayShort,
                                        dayNumLabel = row.dayNumLabel,
                                        isToday = row.isToday,
                                        description = desc,
                                        isReditelske = row.isReditelske
                                    )
                                }
                            } else if (uiState.timetableDays.isNotEmpty()) {
                                val firstDesc = uiState.timetableDays
                                    .map { it.description.trim() }
                                    .firstOrNull { it.isNotEmpty() }
                                    ?: fallbackDesc
                                val isRed = firstDesc.contains("ředitelské", ignoreCase = true)
                                fallbackDayShorts.mapIndexed { idx, short ->
                                    val d = mondayDate.plusDays(idx.toLong())
                                    val iso = d.format(DateTimeFormatter.ISO_LOCAL_DATE)
                                    val numLabel = if (uiState.isPermanentTimetable) "" else d.dayOfMonth.toString()
                                    HolidayRowItem(
                                        dayShort = short,
                                        dayNumLabel = numLabel,
                                        isToday = !uiState.isPermanentTimetable && iso == todayIso,
                                        description = firstDesc,
                                        isReditelske = isRed
                                    )
                                }
                            } else if (lastNonEmptyHolidayRows.value.isNotEmpty() && (uiState.isLoading || uiState.isTimetableLoading)) {
                                // Keep the real holiday label during Crossfade fade-out instead of flashing a generic fallback.
                                lastNonEmptyHolidayRows.value
                            } else {
                                fallbackDayShorts.mapIndexed { idx, short ->
                                    val d = mondayDate.plusDays(idx.toLong())
                                    val iso = d.format(DateTimeFormatter.ISO_LOCAL_DATE)
                                    val numLabel = if (uiState.isPermanentTimetable) "" else d.dayOfMonth.toString()
                                    HolidayRowItem(
                                        dayShort = short,
                                        dayNumLabel = numLabel,
                                        isToday = !uiState.isPermanentTimetable && iso == todayIso,
                                        description = fallbackDesc,
                                        isReditelske = false
                                    )
                                }
                            }
                        }
                        if (precomputedRows.isNotEmpty() || uiState.timetableDays.isNotEmpty()) {
                            lastNonEmptyHolidayRows.value = computedHolidayRows
                        }
                        val holidayRows = computedHolidayRows
                        val holidayRowCount = holidayRows.size.coerceAtLeast(1)
                        val holidayCellSizeDp = (availForRows / holidayRowCount).coerceIn(48.dp, 128.dp)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (needsVerticalScroll) {
                                        Modifier.clipToBounds().verticalScroll(vScrollState, overscrollEffect = vOverscroll)
                                    } else Modifier
                                ),
                            horizontalArrangement = Arrangement.spacedBy(gapDp)
                        ) {
                            // Levý sloupec dní (stejný styl jako u běžného rozvrhu)
                            Column(
                                modifier = Modifier.width(40.dp),
                                verticalArrangement = Arrangement.spacedBy(gapDp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(headerHeight)
                                        .background(if (sem.isDark) Color(0xFF232329) else Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                                        .border(1.dp, cardBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                holidayRows.forEach { row ->
                                    val todayBarCol = if (sem.isDark) Color.White else Color(0xFF111827)
                                    val dayBg = when {
                                        row.isToday && sem.isDark -> Color.White.copy(alpha = 0.12f)
                                        row.isToday -> Color(0xFF111827).copy(alpha = 0.08f)
                                        sem.isDark -> Color(0xFF141418)
                                        else -> Color(0xFFF1F5F9)
                                    }
                                    val dayBorder = when {
                                        row.isToday && sem.isDark -> Color.White.copy(alpha = 0.65f)
                                        row.isToday -> Color(0xFF111827).copy(alpha = 0.55f)
                                        else -> cardBorder.copy(alpha = 0.8f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(holidayCellSizeDp)
                                            .background(dayBg, RoundedCornerShape(12.dp))
                                            .border(if (row.isToday) 1.25.dp else 1.dp, dayBorder, RoundedCornerShape(12.dp))
                                    ) {
                                        if (row.isToday) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.CenterStart)
                                                    .padding(start = 3.dp, top = 10.dp, bottom = 10.dp)
                                                    .width(3.dp)
                                                    .fillMaxHeight()
                                                    .background(todayBarCol, RoundedCornerShape(99.dp))
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = row.dayShort,
                                                fontSize = 13.sp,
                                                fontWeight = if (row.isToday) FontWeight.Black else FontWeight.Bold,
                                                color = if (row.isToday) todayBarCol else MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                            if (row.dayNumLabel.isNotEmpty()) {
                                                Text(
                                                    text = row.dayNumLabel,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (row.isToday) todayBarCol.copy(alpha = 0.82f) else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Pravá část mřížky: tlumená hlavička hodin a prázdné dny s popisem (jako u volného dne)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(gapDp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(gapDp)
                                ) {
                                    val hBg = if (sem.isDark) Color(0xFF212127) else Color(0xFFF8FAFC)
                                    val hBorder = cardBorder.copy(alpha = 0.55f)
                                    for (periodNum in 1..6) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(headerHeight)
                                                .background(hBg, RoundedCornerShape(8.dp))
                                                .border(1.dp, hBorder, RoundedCornerShape(8.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$periodNum.",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f)
                                            )
                                        }
                                    }
                                }

                                holidayRows.forEach { row ->
                                    val todayFg = if (sem.isDark) Color.White else Color(0xFF111827)
                                    val freeBg = when {
                                        row.isReditelske && sem.isDark -> Color(0xFF22C55E).copy(alpha = 0.14f).compositeOver(baseCardSurface)
                                        row.isReditelske -> Color(0xFF22C55E).copy(alpha = 0.14f)
                                        row.isToday && sem.isDark -> Color.White.copy(alpha = 0.06f)
                                        row.isToday -> Color(0xFF111827).copy(alpha = 0.05f)
                                        sem.isDark -> MiuixTheme.colorScheme.surfaceContainerHigh
                                        else -> Color(0xFFF8FAFC)
                                    }
                                    val freeBorder = when {
                                        row.isReditelske -> Color(0xFF22C55E).copy(alpha = 0.4f)
                                        row.isToday && sem.isDark -> Color.White.copy(alpha = 0.30f)
                                        row.isToday -> Color(0xFF111827).copy(alpha = 0.28f)
                                        else -> cardBorder
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(holidayCellSizeDp)
                                            .background(freeBg, RoundedCornerShape(12.dp))
                                            .border(if (row.isToday) 1.25.dp else 1.dp, freeBorder, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = row.description,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                row.isReditelske -> Color(0xFF34D399)
                                                row.isToday -> todayFg
                                                else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 20.dp)
                                        )
                                    }
                                }
                            }
                        }
                } else if (hasGridData) {
                    val emptyTileBorder = if (sem.isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFCBD5E1)
                    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }
                    val totalGridWidth = (cellSizeDp * grid.columns.size) + (gapDp * (grid.columns.size - 1).coerceAtLeast(0))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (needsVerticalScroll) {
                                    Modifier.clipToBounds().verticalScroll(vScrollState, overscrollEffect = vOverscroll)
                                } else Modifier
                            ),
                        horizontalArrangement = Arrangement.spacedBy(gapDp)
                    ) {
                        // Levý sloupec dní (pevně připnutý)
                        Column(
                            modifier = Modifier.width(40.dp),
                            verticalArrangement = Arrangement.spacedBy(gapDp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(headerHeight)
                                    .background(if (sem.isDark) Color(0xFF232329) else Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                                    .border(1.dp, cardBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }

                            precomputedRows.forEach { row ->
                                val todayBarCol = if (sem.isDark) Color.White else Color(0xFF111827)
                                val dayBg = when {
                                    row.isToday && sem.isDark -> Color.White.copy(alpha = 0.12f)
                                    row.isToday -> Color(0xFF111827).copy(alpha = 0.08f)
                                    sem.isDark -> Color(0xFF141418)
                                    else -> Color(0xFFF1F5F9)
                                }
                                val dayBorder = when {
                                    row.isToday && sem.isDark -> Color.White.copy(alpha = 0.65f)
                                    row.isToday -> Color(0xFF111827).copy(alpha = 0.55f)
                                    else -> cardBorder.copy(alpha = 0.8f)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(cellSizeDp)
                                        .background(dayBg, RoundedCornerShape(12.dp))
                                        .border(if (row.isToday) 1.25.dp else 1.dp, dayBorder, RoundedCornerShape(12.dp))
                                ) {
                                    if (row.isToday) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .padding(start = 3.dp, top = 10.dp, bottom = 10.dp)
                                                .width(3.dp)
                                                .fillMaxHeight()
                                                .background(todayBarCol, RoundedCornerShape(99.dp))
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = row.dayShort,
                                            fontSize = 13.sp,
                                            fontWeight = if (row.isToday) FontWeight.Black else FontWeight.Bold,
                                            color = if (row.isToday) todayBarCol else MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                        if (row.dayNumLabel.isNotEmpty()) {
                                            Text(
                                                text = row.dayNumLabel,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (row.isToday) todayBarCol.copy(alpha = 0.82f) else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Pravá horizontálně posuvná mřížka — nativní MiuixOverscrollEffect na fling i drag!
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clipToBounds()
                                .nestedScroll(blockPagerHorizontalSwipe)
                                .horizontalScroll(hScrollState, overscrollEffect = hOverscroll)
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(totalGridWidth)
                                    .drawWithContent {
                                        drawContent()
                                        if (hasTodayRow && grid.columns.isNotEmpty()) {
                                            val nowM = nowMinutesState.floatValue
                                            val cellPx = cellSizeDp.toPx()
                                            val gapPx = gapDp.toPx()
                                            val lineX = computeTimelineOffsetPx(grid.columns, nowM, cellPx, gapPx)
                                            if (lineX != null) {
                                                drawLine(
                                                    color = Color(0xFFEF4444).copy(alpha = 0.88f),
                                                    start = Offset(lineX, 6.dp.toPx()),
                                                    end = Offset(lineX, size.height),
                                                    strokeWidth = 1.5.dp.toPx(),
                                                    pathEffect = dashEffect
                                                )
                                                drawCircle(
                                                    color = Color(0xFFEF4444),
                                                    radius = 3.5.dp.toPx(),
                                                    center = Offset(lineX, 4.dp.toPx())
                                                )
                                            }
                                        }
                                    },
                                verticalArrangement = Arrangement.spacedBy(gapDp)
                            ) {
                                // Hlavička hodin (čísla a časy)
                                Row(horizontalArrangement = Arrangement.spacedBy(gapDp)) {
                                    val hBg = if (sem.isDark) Color(0xFF232329) else Color(0xFFF1F5F9)
                                    val hBorder = cardBorder.copy(alpha = 0.7f)
                                    grid.columns.forEach { col ->
                                        Column(
                                            modifier = Modifier
                                                .width(cellSizeDp)
                                                .height(headerHeight)
                                                .background(hBg, RoundedCornerShape(8.dp))
                                                .border(1.dp, hBorder, RoundedCornerShape(8.dp))
                                                .padding(horizontal = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = col.label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Black,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                            if (col.timeRangeShort.isNotEmpty()) {
                                                Text(
                                                    text = col.timeRangeShort,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.7f),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                // Řádky dní (včetně prázdninových/ředitelských uvnitř horizontalScroll)
                                precomputedRows.forEach { row ->
                                    if (row.isFreeDay) {
                                        val todayFg = if (sem.isDark) Color.White else Color(0xFF111827)
                                        val freeBg = when {
                                            row.isReditelske && sem.isDark -> Color(0xFF22C55E).copy(alpha = 0.14f).compositeOver(baseCardSurface)
                                            row.isReditelske -> Color(0xFF22C55E).copy(alpha = 0.14f)
                                            row.isToday && sem.isDark -> Color.White.copy(alpha = 0.06f)
                                            row.isToday -> Color(0xFF111827).copy(alpha = 0.05f)
                                            sem.isDark -> MiuixTheme.colorScheme.surfaceContainerHigh
                                            else -> Color(0xFFF8FAFC)
                                        }
                                        val freeBorder = when {
                                            row.isReditelske -> Color(0xFF22C55E).copy(alpha = 0.4f)
                                            row.isToday && sem.isDark -> Color.White.copy(alpha = 0.30f)
                                            row.isToday -> Color(0xFF111827).copy(alpha = 0.28f)
                                            else -> cardBorder
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(totalGridWidth)
                                                .height(cellSizeDp)
                                                .background(freeBg, RoundedCornerShape(12.dp))
                                                .border(if (row.isToday) 1.25.dp else 1.dp, freeBorder, RoundedCornerShape(12.dp)),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(
                                                text = row.day.description.ifBlank { "Volno" },
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = when {
                                                    row.isReditelske -> Color(0xFF34D399)
                                                    row.isToday -> todayFg
                                                    else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 24.dp)
                                            )
                                        }
                                    } else {
                                        val todayRowBg = if (row.isToday) {
                                            if (sem.isDark) Color.White.copy(alpha = 0.045f) else Color.Black.copy(alpha = 0.03f)
                                        } else Color.Transparent
                                        val rowEmptyBorder = if (row.isToday) {
                                            if (sem.isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.16f)
                                        } else emptyTileBorder
                                        Row(
                                            modifier = Modifier
                                                .width(totalGridWidth)
                                                .then(
                                                    if (row.isToday) Modifier.background(todayRowBg, RoundedCornerShape(12.dp))
                                                    else Modifier
                                                ),
                                            horizontalArrangement = Arrangement.spacedBy(gapDp)
                                        ) {
                                            for (colIdx in grid.columns.indices) {
                                                val group = row.cells.getOrNull(colIdx).orEmpty()
                                                if (group.isEmpty()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(cellSizeDp)
                                                            .drawBehind {
                                                                drawRoundRect(
                                                                    color = rowEmptyBorder,
                                                                    cornerRadius = CornerRadius(12.dp.toPx()),
                                                                    style = Stroke(width = 1.dp.toPx())
                                                                )
                                                            }
                                                    )
                                                } else if (group.size == 1) {
                                                    val tile = group[0]
                                                    MatrixLessonTileFast(
                                                        tile = tile,
                                                        compact = false,
                                                        modifier = Modifier.size(cellSizeDp),
                                                        onClick = {
                                                            haptic("tick")
                                                            selectedLesson = tile.day to tile.hour
                                                        },
                                                        onLongClick = { openLessonContextMenu(tile) }
                                                    )
                                                } else {
                                                    Column(
                                                        modifier = Modifier.size(cellSizeDp),
                                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        group.forEach { tile ->
                                                            MatrixLessonTileFast(
                                                                tile = tile,
                                                                compact = true,
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .fillMaxWidth(),
                                                                onClick = {
                                                                    haptic("tick")
                                                                    selectedLesson = tile.day to tile.hour
                                                                },
                                                                onLongClick = { openLessonContextMenu(tile) }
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
                }
            }
        }
    }

    val nowMinute = rememberCurrentMinute()
    val upcomingConnections = remember(uiState.transitConnections, nowMinute) { viewModel.getUpcomingTransitConnections() }
    val nextBus = remember(upcomingConnections) { viewModel.pickBestTransitConnection(upcomingConnections) }
    val recommendedBus = remember(uiState.recommendedTransit, nextBus, nowMinute) {
        val rec = uiState.recommendedTransit
        val recIso = rec?.let { it.firstBoardTime.ifBlank { it.startTime } }
        val recTs = recIso?.let { runCatching { Instant.parse(it) }.getOrNull() }
        if (rec != null && (recTs == null || !recTs.isBefore(nowMinute.minusSeconds(60)))) rec
        else nextBus
    }
    val activePinned = remember(uiState.pinnedTransit, nowMinute) {
        uiState.pinnedTransit?.takeIf { viewModel.isPinnedTransitValid(it) }
    }
    val displayedBus = activePinned?.connection ?: recommendedBus
    val statCount = (if (showAverage) 1 else 0) + (if (showHomeworks) 1 else 0) + (if (showTransitBanner) 1 else 0)
    val compactStats = statCount >= 3

    val avgCard: @Composable (Modifier) -> Unit = { m ->
        Surface(
            modifier = m
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    haptic("tick")
                    if (uiState.isPrivacyBlurred) onTogglePrivacyBlur()
                    else onOpenMarksTab()
                },
            shape = RoundedCornerShape(12.dp),
            color = MiuixTheme.colorScheme.surfaceContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (compactStats && !windowLayout.isExpandedWidth) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Průměr",
                    fontSize = if (compactStats && !windowLayout.isExpandedWidth) 11.5.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1
                )
                Text(
                    text = if (uiState.isPrivacyBlurred) "•••" else uiState.overallAverage,
                    fontSize = if (compactStats && !windowLayout.isExpandedWidth) 15.sp else 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }

    val hwCard: @Composable (Modifier) -> Unit = { m ->
        Surface(
            modifier = m
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    haptic("tick")
                    onOpenHomeworksTab()
                },
            shape = RoundedCornerShape(12.dp),
            color = MiuixTheme.colorScheme.surfaceContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (compactStats && !windowLayout.isExpandedWidth) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Úkoly",
                    fontSize = if (compactStats && !windowLayout.isExpandedWidth) 11.5.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1
                )
                Text(
                    text = uiState.pendingHomeworkCount.toString(),
                    fontSize = if (compactStats && !windowLayout.isExpandedWidth) 15.sp else 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.pendingHomeworkCount > 0) Color(0xFFEF4444) else MiuixTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }

    val transitCard: @Composable (Modifier) -> Unit = { m ->
        val isPinnedTile = activePinned != null
        Surface(
            modifier = m
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(
                    if (isPinnedTile) Modifier.border(1.dp, sem.accentBlue.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    else Modifier
                )
                .combinedClickable(
                    onClick = {
                        haptic("tick")
                        showTransitSheet = true
                        viewModel.loadTransitConnections()
                    },
                    onLongClick = openTransitContextMenu
                ),
            shape = RoundedCornerShape(12.dp),
            color = MiuixTheme.colorScheme.surfaceContainer
        ) {
            val lineLabel = remember(displayedBus) {
                displayedBus?.let { c ->
                    c.summaryLines.firstOrNull { it.isNotBlank() }
                        ?: c.legs.firstOrNull { !it.isWalk && !it.mode.equals("WALK", ignoreCase = true) && it.line.isNotBlank() }?.line
                }?.trim()
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val showLineBadge = maxWidth >= 145.dp && !lineLabel.isNullOrBlank()
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (compactStats && !windowLayout.isExpandedWidth) 10.dp else 14.dp),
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
                            text = if ((activePinned?.mode ?: uiState.transitMode) == "morning") "Ráno" else "Domů",
                            fontSize = if (compactStats && !windowLayout.isExpandedWidth) 11.5.sp else 13.sp,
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
                                text = displayedBus?.let { formatBusClock(it.firstBoardTime.ifBlank { it.startTime }) } ?: "--:--",
                                fontSize = if (compactStats && !windowLayout.isExpandedWidth) 14.5.sp else 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF38BDF8),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    val permanentBtn: @Composable (Modifier) -> Unit = { m ->
        val activeBtnBg = MiuixTheme.colorScheme.onSurface
        val activeBtnFg = if (sem.isDark) Color.Black else Color.White
        Surface(
            modifier = m
                .height(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    haptic("tick")
                    onLoadWeek(0, !uiState.isPermanentTimetable)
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

    val downloadBtn: @Composable (Modifier) -> Unit = { m ->
        val hasGrid = grid.columns.isNotEmpty() && precomputedRows.isNotEmpty()
        Surface(
            modifier = m
                .height(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !exporting && hasGrid) {
                    haptic("tick")
                    exporting = true
                    val title = if (uiState.isPermanentTimetable) "Stálý rozvrh" else weekRangeLabel.ifBlank { "Rozvrh" }
                    scope.launch {
                        TimetableExporter.saveTimetablePng(
                            context = context,
                            days = uiState.timetableDays,
                            weekTitle = title,
                            isDark = sem.isDark,
                            isAmoled = sem.isAmoled
                        ).onSuccess {
                            haptic("confirm")
                            onToast("Rozvrh uložen do Galerie (Pictures/StudentPlus)", false)
                        }.onFailure { err ->
                            onToast(err.message ?: "Export rozvrhu selhal", true)
                        }
                        exporting = false
                    }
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

    if (windowLayout.isExpandedWidth) {
        // Landscape / tablet 2-column layout (1:1 s Dashboard.svelte lg:)
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = 8.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 8.dp
                ),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                weekBarContent()
                gridContent(Modifier.weight(1f).fillMaxWidth())
            }
            if (statCount > 0 || showPermanentBtn || showDownloadBtn) {
                Column(
                    modifier = Modifier
                        .width(if (windowLayout.isTabletWidth) 230.dp else 196.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showAverage) avgCard(Modifier.fillMaxWidth())
                    if (showHomeworks) hwCard(Modifier.fillMaxWidth())
                    if (showTransitBanner) transitCard(Modifier.fillMaxWidth())
                    if (showPermanentBtn || showDownloadBtn) {
                        Spacer(Modifier.height(4.dp))
                    }
                    if (showPermanentBtn) permanentBtn(Modifier.fillMaxWidth())
                    if (showDownloadBtn) downloadBtn(Modifier.fillMaxWidth())
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = 8.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 8.dp
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            weekBarContent()
            gridContent(Modifier.weight(1f).fillMaxWidth())
            if (statCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compactStats) 6.dp else 8.dp)
                ) {
                    if (showAverage) avgCard(Modifier.weight(1f))
                    if (showHomeworks) hwCard(Modifier.weight(1f))
                    if (showTransitBanner) transitCard(Modifier.weight(1f))
                }
            }
            if (showPermanentBtn || showDownloadBtn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showPermanentBtn) permanentBtn(Modifier.weight(1f))
                    if (showDownloadBtn) downloadBtn(Modifier.weight(1f))
                }
            }
        }
    }

    val activeDialog = selectedLesson
    var cachedDialog by remember { mutableStateOf<Pair<TimetableDay, TimetableHour>?>(null) }
    if (activeDialog != null) cachedDialog = activeDialog
    val dialogData = activeDialog ?: cachedDialog
    val dayNonEmptyHours = remember(dialogData?.first) {
        dialogData?.first?.hours?.filter { !it.isEmpty || it.change != null }.orEmpty()
    }
    val currentHourIdx = dialogData?.let { (_, h) -> dayNonEmptyHours.indexOf(h) } ?: -1

    OverlayBottomSheet(
        show = activeDialog != null,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = { selectedLesson = null },
        onDismissFinished = { if (selectedLesson == null) cachedDialog = null }
    ) {
        val (day, h) = dialogData ?: return@OverlayBottomSheet
        val canceled = isHourCanceled(h)
        val innerCardBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color.White
        val innerCardBorder = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = if (canceled) "Odpadá" else h.subjectName.ifBlank { h.subject.ifBlank { "Hodina ${h.hour}" } },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                    Row(
                        modifier = Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (h.room.isNotBlank() && h.room != "?" && !canceled) {
                            Text(
                                text = "Učebna ${h.room}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = sem.accentBlue
                            )
                        }
                        if (h.group.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MiuixTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = h.group,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (h.beginTime.isNotBlank() && h.endTime.isNotBlank()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${h.beginTime} – ${h.endTime}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                        .clickable { selectedLesson = null },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Zavřít",
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if ((h.teacherName.isNotBlank() || h.teacher.isNotBlank()) && !canceled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(innerCardBg, RoundedCornerShape(12.dp))
                        .border(1.dp, innerCardBorder, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Učitel", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        Text(h.teacherName.ifBlank { h.teacher }, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    }
                    if (h.teacher.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MiuixTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = h.teacher,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            if (h.theme.isNotBlank() && h.theme != "?") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(innerCardBg, RoundedCornerShape(12.dp))
                        .border(1.dp, innerCardBorder, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("Téma", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Text(h.theme, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                }
            }

            if (h.notice.isNotBlank() && h.notice.trim() != h.theme.trim()) {
                val skyColor = Color(0xFF38BDF8)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(skyColor.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .border(1.dp, skyColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("Poznámka k hodině", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = skyColor)
                    Text(h.notice, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                }
            }

            if (h.change != null) {
                val changeCol = if (canceled) sem.positive else sem.danger
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(changeCol.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .border(1.dp, changeCol.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("Změna", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = changeCol)
                    Text(
                        h.change.description ?: h.change.typeName ?: "Změna v rozvrhu",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = changeCol
                    )
                }
            }

            if (dayNonEmptyHours.size > 1 && currentHourIdx >= 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                            .clickable(enabled = currentHourIdx > 0) {
                                selectedLesson = day to dayNonEmptyHours[currentHourIdx - 1]
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Předchozí",
                            tint = MiuixTheme.colorScheme.onSurface.copy(alpha = if (currentHourIdx > 0) 1f else 0.25f)
                        )
                    }
                    Text(
                        text = "Předmět ${currentHourIdx + 1} z ${dayNonEmptyHours.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                            .clickable(enabled = currentHourIdx < dayNonEmptyHours.lastIndex) {
                                selectedLesson = day to dayNonEmptyHours[currentHourIdx + 1]
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Další",
                            tint = MiuixTheme.colorScheme.onSurface.copy(alpha = if (currentHourIdx < dayNonEmptyHours.lastIndex) 1f else 0.25f)
                        )
                    }
                }
            }
        }
    }

    // Sdílený kontextový list pro podržení na hodině nebo widgetu spojů
    StudentContextMenuSheet(
        state = contextMenuState,
        onDismiss = { contextMenuState = null }
    )

    // Plnohodnotný modal spojů 1:1 podle TransitCard.svelte
    TransitBottomSheet(
        show = showTransitSheet,
        uiState = uiState,
        viewModel = viewModel,
        onOpenFullTransit = {
            showTransitSheet = false
            onOpenTransit()
        },
        onDismiss = { showTransitSheet = false }
    )
}

private val busClockFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm").withZone(ZoneId.systemDefault())

private fun formatBusClock(iso: String): String = runCatching {
    busClockFmt.format(Instant.parse(iso))
}.getOrDefault("--:--")

private fun busCountdown(
    iso: String,
    nowMinute: Instant = Instant.now().truncatedTo(ChronoUnit.MINUTES)
): Pair<String, Boolean> = runCatching {
    val target = Instant.parse(iso)
    val diff = ChronoUnit.MINUTES.between(
        nowMinute,
        target.truncatedTo(ChronoUnit.MINUTES)
    )
    when {
        diff < 0 -> (if (diff > -60) "odjel před ${-diff} min" else "odjel") to true
        diff == 0L -> "nyní" to false
        diff < 60 -> "za $diff min" to false
        else -> {
            val h = diff / 60
            val m = diff % 60
            (if (m > 0) "za ${h}h ${m}m" else "za ${h}h") to false
        }
    }
}.getOrDefault("" to false)

private val stopDistrictSuffixRegex = Regex(",\\s*(okr\\.|okres)\\s+.*$", RegexOption.IGNORE_CASE)
private val stopCommaSpaceRegex = Regex("\\s*,\\s*")

private fun shortStopLabel(name: String): String {
    val clean = name.trim()
    if (clean.isEmpty()) return ""
    return clean
        .replace(stopDistrictSuffixRegex, "")
        .replace(stopCommaSpaceRegex, ", ")
        .trim()
        .ifBlank { clean }
}

@Composable
private fun TransitBottomSheet(
    show: Boolean,
    uiState: AppUiState,
    viewModel: AppViewModel,
    onOpenFullTransit: () -> Unit,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    val context = LocalContext.current
    val haptic = LocalHaptic.current
    val cfg = uiState.transitConfig
    val isMorning = uiState.transitMode == "morning"
    val from = if (isMorning) cfg.toStop else cfg.fromStop
    val to = if (isMorning) cfg.fromStop else cfg.toStop
    val nowMinute = rememberCurrentMinute()
    val activePinned = remember(uiState.pinnedTransit, nowMinute) {
        uiState.pinnedTransit?.takeIf { viewModel.isPinnedTransitValid(it) }
    }
    var expandedKey by remember { mutableStateOf<String?>(null) }

    OverlayBottomSheet(
        show = show,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(max = 580.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(0xFF0EA5E9).copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.DirectionsBus, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMorning) "Ranní spoje do školy" else "Další spoje",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                        if (from != null && to != null) {
                            Text(
                                text = "${shortStopLabel(from.name)} → ${shortStopLabel(to.name)}",
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Zavřít", modifier = Modifier.size(18.dp))
                }
            }

            // Segmented mode pills (Do školy / Po škole / Teď)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val modes = buildList {
                    if (cfg.morningEnabled) add("morning" to "Do školy")
                    add("after_school" to "Po škole")
                    add("now" to "Teď")
                }
                modes.forEach { (id, label) ->
                    val sel = uiState.transitMode == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (sel) sem.accentBlue else Color.Transparent, RoundedCornerShape(9.dp))
                            .clickable {
                                expandedKey = null
                                viewModel.toggleTransitMode(id)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
            }

            if (activePinned != null) {
                val pConn = activePinned.connection
                val pBoard = pConn.firstBoardTime.ifBlank { pConn.startTime }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(sem.accentBlue.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .border(1.dp, sem.accentBlue.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vybraný spoj: ${formatBusClock(pBoard)} → ${formatBusClock(pConn.endTime)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (pConn.summaryLines.isNotEmpty()) {
                                Text(
                                    text = pConn.summaryLines.joinToString(" → "),
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF7DD3FC),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(sem.accentBlue.copy(alpha = 0.22f))
                            .clickable {
                                haptic("tick")
                                viewModel.unpinTransitConnection()
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text("Zrušit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            if (uiState.transitContextLabel.isNotBlank()) {
                Text(
                    text = uiState.transitContextLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }

            // IDOS-style bidirectional infinite scroll LazyColumn
            val listState = rememberLazyListState()
            val sheetScope = rememberCoroutineScope()
            val density = androidx.compose.ui.platform.LocalDensity.current
            val topTriggerPx = remember(density) { with(density) { 12.dp.toPx() } }
            var topPullAccumPx by remember { mutableFloatStateOf(0f) }
            var hasEverPrepended by remember(uiState.transitMode) { mutableStateOf(false) }
            val latestUiState by rememberUpdatedState(uiState)

            val firstConnKey = uiState.transitConnections.firstOrNull()?.connectionKey()
            var prevFirstConnKey by remember(uiState.transitMode) { mutableStateOf<String?>(null) }
            var prevConnCount by remember(uiState.transitMode) { mutableIntStateOf(0) }

            // Always reset scroll position to top when sheet opens or mode switches
            LaunchedEffect(uiState.transitMode, show) {
                if (show) {
                    prevFirstConnKey = null
                    prevConnCount = 0
                    topPullAccumPx = 0f
                    hasEverPrepended = false
                    listState.scrollToItem(0)
                }
            }

            // Jump-free scroll anchoring when earlier connections are prepended (floating top pill never shifts indices)
            LaunchedEffect(uiState.transitConnections.size, firstConnKey) {
                val curSize = uiState.transitConnections.size
                if (curSize > prevConnCount && prevConnCount > 0 && firstConnKey != prevFirstConnKey && prevFirstConnKey != null) {
                    hasEverPrepended = true
                    val anchorIdx = uiState.transitConnections.indexOfFirst { it.connectionKey() == prevFirstConnKey }
                    if (anchorIdx >= 0) {
                        val wasAtVeryTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                        if (wasAtVeryTop) {
                            listState.scrollToItem(anchorIdx, 0)
                            if (anchorIdx > 0) {
                                listState.animateScrollToItem((anchorIdx - 1).coerceAtLeast(0))
                            }
                        } else {
                            val curOff = listState.firstVisibleItemScrollOffset
                            listState.scrollToItem(anchorIdx, curOff)
                        }
                    }
                }
                prevConnCount = curSize
                prevFirstConnKey = firstConnKey
            }

            // Automatic infinite scroll DOWN (later connections)
            LaunchedEffect(listState, uiState.transitMode) {
                snapshotFlow {
                    val info = listState.layoutInfo
                    val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
                    last to info.totalItemsCount
                }
                    .distinctUntilChanged()
                    .collect { (last, total) ->
                        val s = latestUiState
                        if (total > 0 &&
                            last >= total - 3 &&
                            (listState.firstVisibleItemIndex > 0 || listState.canScrollBackward || s.transitConnections.size >= 4) &&
                            s.transitConnections.isNotEmpty() &&
                            !s.transitLoading &&
                            !s.transitLoadingLater &&
                            s.transitCanLoadLater
                        ) {
                            viewModel.loadLaterTransitConnections()
                        }
                    }
            }

            // Automatic infinite scroll UP once earlier history has been entered
            LaunchedEffect(listState, hasEverPrepended, uiState.transitMode) {
                if (!hasEverPrepended) return@LaunchedEffect
                snapshotFlow { listState.firstVisibleItemIndex }
                    .distinctUntilChanged()
                    .collect { firstIdx ->
                        val s = latestUiState
                        if (firstIdx <= 1 &&
                            s.transitConnections.isNotEmpty() &&
                            !s.transitLoading &&
                            !s.transitLoadingEarlier &&
                            s.transitCanLoadEarlier
                        ) {
                            viewModel.loadEarlierTransitConnections()
                        }
                    }
            }

            // Seamless pull-up trigger at the top edge (consumes drag so bottom sheet doesn't dismiss accidentally)
            val topInfiniteScrollConnection = remember(topTriggerPx, listState) {
                object : NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset {
                        val s = latestUiState
                        val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                        if (source == NestedScrollSource.UserInput &&
                            available.y > 0f &&
                            atTop &&
                            s.transitConnections.isNotEmpty() &&
                            !s.transitLoading &&
                            !s.transitLoadingEarlier &&
                            s.transitCanLoadEarlier
                        ) {
                            topPullAccumPx += available.y
                            if (topPullAccumPx >= topTriggerPx) {
                                topPullAccumPx = 0f
                                viewModel.loadEarlierTransitConnections()
                            }
                            return Offset(0f, available.y)
                        } else if (available.y < 0f) {
                            topPullAccumPx = 0f
                        }
                        return Offset.Zero
                    }

                    override suspend fun onPreFling(available: Velocity): Velocity {
                        topPullAccumPx = 0f
                        return Velocity.Zero
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .nestedScroll(topInfiniteScrollConnection)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 390.dp),
                    overscrollEffect = null,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.transitLoading && uiState.transitConnections.isEmpty()) {
                        item(key = "sheet_skel") { TransitSkeleton(count = 3) }
                    } else if (!uiState.transitError.isNullOrBlank() && uiState.transitConnections.isEmpty()) {
                        item(key = "sheet_err") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MiuixTheme.colorScheme.surfaceContainer
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(uiState.transitError, fontSize = 12.5.sp, color = sem.danger)
                                    Button(onClick = { viewModel.loadTransitConnections() }, colors = ButtonDefaults.buttonColorsPrimary()) {
                                        Text("Zkusit znovu", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else if (uiState.transitConnections.isEmpty()) {
                        item(key = "sheet_empty") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MiuixTheme.colorScheme.surfaceContainer
                            ) {
                                Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                                    Text("V zvoleném čase nebyly nalezeny žádné spoje.", fontSize = 12.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                }
                            }
                        }
                    } else {
                        items(
                            items = uiState.transitConnections,
                            key = { it.connectionKey() }
                        ) { conn ->
                            val key = conn.connectionKey()
                            val expanded = expandedKey == key
                            val isPinned = activePinned?.key == key
                            val isSlovakConn = uiState.transitIdosUrl.contains("cp.sk", ignoreCase = true) ||
                                uiState.transitConfig.fromStop?.country.equals("SK", ignoreCase = true) ||
                                uiState.transitConfig.toStop?.country.equals("SK", ignoreCase = true)
                            TransitSheetConnectionCard(
                                conn = conn,
                                nowMinute = nowMinute,
                                expanded = expanded,
                                isPinned = isPinned,
                                isSlovak = isSlovakConn,
                                onTogglePin = {
                                    haptic("confirm")
                                    viewModel.pinTransitConnection(conn)
                                },
                                onClick = { expandedKey = if (expanded) null else key }
                            )
                        }

                        if (uiState.transitLoadingLater) {
                            item(key = "later_loader") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = sem.accentBlue)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Načítám další spoje…", fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                }
                            }
                        }
                    }
                }

                // Floating top loader pill for earlier connections (never shifts LazyColumn indices)
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.transitLoadingEarlier,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MiuixTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp, color = sem.accentBlue)
                            Text("Načítám dřívější…", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Footer actions (Aktualizovat + Nastavit zastávky + icon-only IDOS/cp.sk link)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !uiState.transitLoading) {
                            haptic("tick")
                            expandedKey = null
                            prevFirstConnKey = null
                            prevConnCount = 0
                            topPullAccumPx = 0f
                            hasEverPrepended = false
                            sheetScope.launch { listState.scrollToItem(0) }
                            viewModel.clearTransitManualAnchor()
                            viewModel.loadTransitConnections(showFeedback = true)
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = MiuixTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Aktualizovat", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (uiState.transitLoading) "Hledám…" else "Aktualizovat",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenFullTransit),
                    shape = RoundedCornerShape(12.dp),
                    color = MiuixTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Nastavit zastávky",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                if (uiState.transitIdosUrl.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uiState.transitIdosUrl)))
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = sem.accentBlue.copy(alpha = 0.16f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(1.dp, sem.accentBlue.copy(alpha = 0.30f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = "Zobrazit na webu",
                                tint = sem.accentBlue,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransitSheetConnectionCard(
    conn: TransitConnection,
    nowMinute: Instant,
    expanded: Boolean,
    isPinned: Boolean = false,
    isSlovak: Boolean = false,
    onTogglePin: () -> Unit = {},
    onClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val boardIso = conn.firstBoardTime.ifBlank { conn.startTime }
    val (countdown, departed) = busCountdown(boardIso, nowMinute)
    val transitLegs = conn.legs.filter { !it.isWalk }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isPinned) sem.accentBlue.copy(alpha = 0.09f) else MiuixTheme.colorScheme.surfaceContainer,
                RoundedCornerShape(12.dp)
            )
            .border(
                width = if (isPinned) 1.5.dp else 1.dp,
                color = when {
                    isPinned -> sem.accentBlue
                    expanded -> Color(0xFF38BDF8).copy(alpha = 0.45f)
                    else -> Color.White.copy(alpha = 0.08f)
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${formatBusClock(boardIso)} → ${formatBusClock(conn.endTime)}",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "${conn.durationMin} min${if (conn.transfers > 0) " · ${conn.transfers} přest." else " · přímý"}",
                    fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = countdown,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (departed) MiuixTheme.colorScheme.onSurfaceVariantSummary else sem.positive
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isPinned) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh
                        )
                        .clickable(onClick = onTogglePin),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = if (isPinned) "Zrušit výběr spoje" else "Vybrat spoj na dnešek",
                        tint = if (isPinned) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        transitLegs.forEach { leg ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = leg.line.ifBlank { leg.mode },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF7DD3FC),
                        modifier = Modifier
                            .background(Color(0xFF0EA5E9).copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Text(
                        text = "${shortStopLabel(leg.from)} → ${shortStopLabel(leg.to)}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                val delaySuffix = if (leg.delayMin > 0) " +${leg.delayMin}m" else ""
                Text(
                    text = "${formatBusClock(leg.startTime)}–${formatBusClock(leg.endTime)}$delaySuffix",
                    fontSize = 10.5.sp,
                    color = if (leg.delayMin > 0) sem.warning else MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TransitRouteDetails(
                    legs = conn.legs,
                    connection = conn,
                    isSlovak = isSlovak
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isPinned) sem.accentBlue.copy(alpha = 0.20f) else sem.accentBlue)
                        .clickable(onClick = onTogglePin)
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = if (isPinned) Color(0xFF7DD3FC) else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isPinned) "Vybráno na dnešek · Zrušit" else "Vybrat jako dnešní spoj",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPinned) Color(0xFF7DD3FC) else Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MatrixLessonTileFast(
    tile: PrecomputedLessonTile,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .drawBehind {
                val cr = CornerRadius(12.dp.toPx())
                drawRoundRect(color = tile.bg, cornerRadius = cr, size = Size(size.width, size.height))
                drawRoundRect(color = tile.borderColor, cornerRadius = cr, style = Stroke(width = tile.borderWidthDp.dp.toPx()))
            }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        if (tile.hasNotice || tile.hasTask) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (tile.hasNotice) {
                    Box(Modifier.size(5.dp).background(Color(0xFF38BDF8), CircleShape))
                }
                if (tile.hasTask) {
                    Box(Modifier.size(5.dp).background(Color(0xFFF97316), CircleShape))
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = if (compact) 1.dp else 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (!compact) {
                Text(
                    text = tile.group,
                    fontSize = 10.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = tile.textColor.copy(alpha = 0.58f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tile.displaySubject,
                    fontSize = if (compact) 13.sp else 17.sp,
                    lineHeight = if (compact) 14.sp else 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tile.textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            if (!compact) {
                Text(
                    text = tile.roomLabel,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tile.textColor.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

internal fun buildTimetableGrid(days: List<TimetableDay>): TimetableGridData {
    if (days.isEmpty()) return TimetableGridData(emptyList(), emptyList())
    val colMap = LinkedHashMap<String, PeriodColumn>()
    val groupedDays = days.map { day ->
        val groups = groupDayHours(day.hours)
        day to groups
    }

    for ((day, groups) in groupedDays) {
        if (day.isHoliday) continue
        groups.forEachIndexed { idx, group ->
            val h = group.firstOrNull() ?: return@forEachIndexed
            val bt = shortClock(h.beginTime)
            val et = shortClock(h.endTime)
            val startMin = parseMin(h.beginTime)
            val endMin = parseMin(h.endTime)
            val key = colKeyFor(h, idx)
            val rawCap = h.caption.trim()
            val fallbackCap = rawCap.ifEmpty { h.hour.toString() }
            val existing = colMap[key]
            if (existing != null) {
                if (!h.isEmpty && rawCap.isNotEmpty()) {
                    colMap[key] = existing.copy(label = formatPeriodLabel(rawCap))
                }
            } else {
                colMap[key] = PeriodColumn(
                    key = key,
                    label = formatPeriodLabel(fallbackCap),
                    beginTime = bt,
                    endTime = et,
                    timeRangeShort = if (bt.isNotEmpty()) "$bt${if (et.isNotEmpty()) "–$et" else ""}" else "",
                    startMin = startMin,
                    endMin = endMin,
                    sortOrder = startMin ?: (10000 + idx)
                )
            }
        }
    }

    val allColumns = colMap.values.sortedBy { it.sortOrder }
    val allColIndexMap = allColumns.mapIndexed { idx, col -> col.key to idx }.toMap()

    // Determine which columns actually contain at least one non-empty lesson across the week.
    // Drop completely empty leading/trailing columns AND empty columns with no start time
    // (e.g. EduPage filler slots 7..13 between period 6 and an afternoon club at period 14).
    val hasLessonInCol = BooleanArray(allColumns.size)
    for ((day, groups) in groupedDays) {
        if (day.isHoliday) continue
        groups.forEachIndexed { idx, group ->
            val h = group.firstOrNull() ?: return@forEachIndexed
            val cIdx = allColIndexMap[colKeyFor(h, idx)] ?: return@forEachIndexed
            if (group.any { !it.isEmpty }) {
                hasLessonInCol[cIdx] = true
            }
        }
    }
    val firstUsed = hasLessonInCol.indexOfFirst { it }
    if (firstUsed < 0) {
        return TimetableGridData(emptyList(), groupedDays.map { (day, _) -> day to emptyList() })
    }
    val lastUsed = hasLessonInCol.indexOfLast { it }
    val columns = allColumns.filterIndexed { idx, col ->
        idx in firstUsed..lastUsed && (hasLessonInCol[idx] || col.beginTime.isNotEmpty())
    }
    val colIndexMap = columns.mapIndexed { idx, col -> col.key to idx }.toMap()

    val rows = groupedDays.map { (day, groups) ->
        if (day.isHoliday || groups.isEmpty()) {
            day to emptyList<List<TimetableHour>?>()
        } else {
            val rowCells = MutableList<List<TimetableHour>?>(columns.size) { null }
            groups.forEachIndexed { idx, group ->
                val h = group.firstOrNull() ?: return@forEachIndexed
                val cIdx = colIndexMap[colKeyFor(h, idx)]
                if (cIdx != null) rowCells[cIdx] = group
            }
            if (rowCells.all { cell -> cell == null || cell.all { it.isEmpty } }) {
                day to emptyList()
            } else {
                day to rowCells
            }
        }
    }
    return TimetableGridData(columns, rows)
}

private fun groupDayHours(hours: List<TimetableHour>): List<List<TimetableHour>> {
    if (hours.isEmpty()) return emptyList()
    val buckets = LinkedHashMap<String, MutableList<TimetableHour>>()
    hours.forEachIndexed { idx, h ->
        val bt = shortClock(h.beginTime)
        val key = when {
            bt.isNotEmpty() -> "t:$bt"
            h.caption.isNotBlank() -> "c:${h.caption.trim()}"
            else -> "h:${h.hour}_$idx"
        }
        buckets.getOrPut(key) { mutableListOf() }.add(h)
    }
    return buckets.values.toList()
}

private fun colKeyFor(h: TimetableHour, idx: Int): String {
    val bt = shortClock(h.beginTime)
    if (bt.isNotEmpty()) return "t:$bt"
    if (h.caption.isNotBlank()) return "c:${h.caption.trim()}"
    return "i:$idx"
}

private fun formatPeriodLabel(raw: String): String {
    val s = raw.trim()
    if (s.isEmpty()) return ""
    return if (s.all { it.isDigit() }) "$s." else s
}

private fun shortClock(raw: String): String {
    val s = raw.trim().take(5)
    return if (s.startsWith("0") && s.length >= 4 && s[2] == ':') s.substring(1) else s
}

private fun parseMin(raw: String): Int? = runCatching {
    val parts = raw.trim().split(":")
    if (parts.size >= 2) parts[0].toInt() * 60 + parts[1].toInt() else null
}.getOrNull()

private fun currentMinutesFloat(): Float {
    val now = LocalTime.now()
    return now.hour * 60f + now.minute + now.second / 60f
}

private fun computeTimelineOffsetPx(
    columns: List<PeriodColumn>,
    nowMinutes: Float,
    cellPx: Float,
    gapPx: Float
): Float? {
    if (columns.isEmpty()) return null
    for (i in columns.indices) {
        val col = columns[i]
        val s = col.startMin
        val e = col.endMin
        if (s != null && e != null && e > s && nowMinutes >= s && nowMinutes < e) {
            val p = ((nowMinutes - s) / (e - s)).coerceIn(0f, 1f)
            return (cellPx * (i + p)) + (i * gapPx)
        }
        if (i < columns.lastIndex) {
            val next = columns[i + 1]
            val ns = next.startMin
            if (e != null && ns != null && ns > e && nowMinutes >= e && nowMinutes < ns) {
                val b = ((nowMinutes - e) / (ns - e)).coerceIn(0f, 1f)
                return (cellPx * (i + 1)) + ((i + b) * gapPx)
            }
        }
    }
    return null
}

internal fun isHourCanceledPublic(hour: TimetableHour): Boolean = isHourCanceled(hour)

internal fun getTileSubjectPublic(hour: TimetableHour): String = getTileSubject(hour, isHourCanceled(hour))

private fun isHourCanceled(hour: TimetableHour): Boolean {
    val type = hour.change?.type?.trim().orEmpty()
    val desc = hour.change?.description?.lowercase().orEmpty()
    val typeName = hour.change?.typeName?.lowercase().orEmpty()
    if (desc.contains("projekt") || typeName.contains("projekt") ||
        desc.contains("exkurze") || desc.contains("výlet") || desc.contains("akce") ||
        typeName.contains("exkurze") || typeName.contains("výlet") || typeName.contains("akce")
    ) {
        return false
    }
    return type.equals("Canceled", true) || type.equals("Removed", true) ||
        desc.contains("zrušeno") || desc.contains("odpadá") || desc.contains("absence") ||
        desc.contains("ředitelské volno") || typeName.contains("ředitelské volno")
}

private fun getTileSubject(hour: TimetableHour, canceled: Boolean): String {
    if (canceled) return ""
    val desc = hour.change?.description?.lowercase().orEmpty()
    val typeName = hour.change?.typeName?.lowercase().orEmpty()
    if (desc.contains("projekt") || typeName.contains("projekt")) return "Projekt"
    if (desc.contains("exkurze") || typeName.contains("exkurze")) return "Exkurze"
    if (desc.contains("výlet") || typeName.contains("výlet")) return "Výlet"
    if (desc.contains("akce") || typeName.contains("akce")) return "Akce"

    val subj = hour.subject.trim()
    if (subj.isNotEmpty() && subj != "?" && subj != "Neznámý předmět") return subj
    if (!hour.change?.typeName.isNullOrBlank()) {
        val parts = hour.change!!.typeName!!.split(" ").filter { it.isNotBlank() }
        return if (parts.size > 1) parts.joinToString("") { it.first().uppercaseChar().toString() }
        else hour.change.typeName!!.take(3)
    }
    return if (hour.theme.isNotBlank() && hour.theme != "?") hour.theme else ""
}

private fun computeWeekRangeLabel(days: List<TimetableDay>, weekOffset: Int): String {
    val firstDate = days.firstOrNull { !it.date.isNullOrBlank() }?.date?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
    val lastDate = days.lastOrNull { !it.date.isNullOrBlank() }?.date?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
    val start = firstDate ?: LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(weekOffset.toLong())
    val end = lastDate ?: start.plusDays(4)
    return "${start.dayOfMonth}. ${start.monthValue}. – ${end.dayOfMonth}. ${end.monthValue}."
}
