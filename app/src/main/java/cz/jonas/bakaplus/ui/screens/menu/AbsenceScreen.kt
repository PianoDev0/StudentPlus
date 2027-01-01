package cz.jonas.bakaplus.ui.screens.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.model.AbsenceDailyDetail
import cz.jonas.bakaplus.data.model.AbsenceDaySummary
import cz.jonas.bakaplus.data.model.AbsenceLessonDetail
import cz.jonas.bakaplus.ui.components.AbsenceSkeleton
import cz.jonas.bakaplus.ui.components.FastCard
import cz.jonas.bakaplus.ui.components.LocalWindowLayout
import cz.jonas.bakaplus.ui.components.SubNavItem
import cz.jonas.bakaplus.ui.components.SubNavPillBar
import cz.jonas.bakaplus.ui.components.SubjectIconBadge
import cz.jonas.bakaplus.ui.navigation.blockPagerHorizontalDrag
import cz.jonas.bakaplus.ui.navigation.rememberSyncedPagerController
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.theme.LocalTopBarInset
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
import cz.jonas.bakaplus.ui.viewmodel.MenuSection
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

private fun formatCzechAbsenceDate(raw: String): String = runCatching {
    val d = LocalDate.parse(raw.take(10))
    val dayShort = when (d.dayOfWeek) {
        DayOfWeek.MONDAY -> "Po"
        DayOfWeek.TUESDAY -> "Út"
        DayOfWeek.WEDNESDAY -> "St"
        DayOfWeek.THURSDAY -> "Čt"
        DayOfWeek.FRIDAY -> "Pá"
        DayOfWeek.SATURDAY -> "So"
        DayOfWeek.SUNDAY -> "Ne"
        null -> ""
    }
    "$dayShort ${d.dayOfMonth}. ${d.monthValue}. ${d.year}"
}.getOrDefault(raw.take(10))

private fun lessonStatusLabel(l: AbsenceLessonDetail): String = when {
    l.isUnsolved -> "Neřešeno"
    l.isMissed -> "Neomluveno"
    l.isOk -> "Omluveno"
    l.isLate -> "Pozdní příchod"
    l.isSoon -> "Dřívější odchod"
    l.isSchool -> "Školní akce"
    l.isDistance -> "Distanční výuka"
    else -> "Přítomen"
}

private fun lessonStatusColor(l: AbsenceLessonDetail): Color = when {
    l.isOk -> Color(0xFF22C55E)
    l.isMissed -> Color(0xFFEF4444)
    l.isUnsolved -> Color(0xFFF59E0B)
    l.isLate -> Color(0xFFF97316)
    l.isSoon -> Color(0xFFA855F7)
    l.isSchool -> Color(0xFF3B82F6)
    l.isDistance -> Color(0xFF06B6D4)
    else -> Color(0xFF64748B)
}

class AbsenceTabState {
    var selectedTileKey by mutableStateOf<String?>(null)
}

@Composable
fun rememberAbsenceTabState(): AbsenceTabState = remember { AbsenceTabState() }

private val AbsenceSubItems = listOf(
    SubNavItem("records", "Záznamy", Icons.Rounded.Schedule),
    SubNavItem("subjects", "Předměty", Icons.Rounded.GridView)
)

@Composable
fun AbsenceSubTabPage(
    activeTab: Int,
    state: AbsenceTabState,
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    onOpenOmluvenky: () -> Unit
) {
    val sem = LocalStudentColors.current
    val absence = uiState.absence
    val windowLayout = LocalWindowLayout.current
    val topBarInset = LocalTopBarInset.current

    val totals = remember(absence?.absences) {
        var ok = 0
        var missed = 0
        var unsolved = 0
        var late = 0
        absence?.absences.orEmpty().forEach { a ->
            ok += a.ok
            missed += a.missed
            unsolved += a.unsolved
            late += a.late
        }
        arrayOf(ok, missed, unsolved, late)
    }

    val dailyList = remember(absence) {
        if (absence == null) return@remember emptyList<AbsenceDailyDetail>()
        val detailsMap = absence.dailyDetails.associateBy { it.date.take(10) }
        val result = absence.absences
            .filter { (it.unsolved + it.missed + it.ok + it.late + it.soon + it.school) > 0 }
            .sortedByDescending { it.date.orEmpty() }
            .map { day ->
                val dateStr = day.date?.take(10).orEmpty()
                detailsMap[dateStr] ?: buildFallbackDailyDetail(dateStr, day)
            }
        if (result.isNotEmpty()) result
        else absence.dailyDetails.sortedByDescending { it.date }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (windowLayout.isExpandedWidth) Alignment.TopCenter else Alignment.TopStart
    ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (windowLayout.isExpandedWidth) Modifier.widthIn(max = 760.dp) else Modifier)
                    .overScrollVertical(),
                overscrollEffect = null,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = topBarInset + 8.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 86.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (absence == null) {
                    item {
                        if (uiState.isLoading) {
                            AbsenceSkeleton()
                        } else {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp), contentAlignment = Alignment.Center) {
                                Text("Žádné záznamy absence", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            }
                        }
                    }
                } else if (activeTab == 0) {
                    // 2x2 Summary Cards (matches MenuAbsence.svelte)
                    item(key = "absence_totals") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AbsenceStatCard("Omluvené", totals[0], Color(0xFF22C55E), Modifier.weight(1f))
                                AbsenceStatCard("Neomluvené", totals[1], Color(0xFFEF4444), Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AbsenceStatCard("K řešení", totals[2], Color(0xFFF59E0B), Modifier.weight(1f))
                                AbsenceStatCard("Pozdní příchody", totals[3], Color(0xFFF97316), Modifier.weight(1f))
                            }
                        }
                    }

                    // Warning banner for unexcused lessons + Excuse button (when canExcuse)
                    if (totals[2] > 0) {
                        item(key = "absence_unsolved_banner") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF59E0B).copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                    .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Máš ${totals[2]} neřešených hodin",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFFFBBF24)
                                    )
                                    Text(
                                        text = if (uiState.canExcuse) "Můžeš je omluvit přímo přes aplikaci." else "Neřešené hodiny je potřeba omluvit přes rodiče.",
                                        fontSize = 11.5.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                                if (uiState.canExcuse) {
                                    Button(
                                        onClick = onOpenOmluvenky,
                                        colors = ButtonDefaults.buttonColorsPrimary()
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.EditNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                            Text("Omluvit", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Legenda barev
                    item(key = "absence_legend") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .blockPagerHorizontalDrag()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Omluveno" to Color(0xFF22C55E),
                                "Neomluveno" to Color(0xFFEF4444),
                                "Neřešeno" to Color(0xFFF59E0B),
                                "Pozdě" to Color(0xFFF97316),
                                "Školní akce" to Color(0xFF3B82F6),
                                "Dříve" to Color(0xFFA855F7)
                            ).forEach { (label, col) ->
                                Row(
                                    modifier = Modifier
                                        .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(Modifier.size(7.dp).background(col, CircleShape))
                                    Text(label, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                }
                            }
                        }
                    }

                    if (dailyList.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (uiState.isAbsenceDetailsLoading) "Načítám detaily…" else "Žádné denní záznamy absence",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                    } else {
                        items(dailyList, key = { it.date }) { detail ->
                            val tiles = detail.lessons.ifEmpty { detail.schedule.filter { !it.isPresent } }
                            FastCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = formatCzechAbsenceDate(detail.date),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        val s = detail.summary
                                        val badgeText = buildList {
                                            if (s.unsolved > 0) add("${s.unsolved} neřeš.")
                                            if (s.missed > 0) add("${s.missed} neoml.")
                                            if (s.ok > 0) add("${s.ok} oml.")
                                            if (s.late > 0) add("${s.late} pozdě")
                                            if (s.school > 0) add("${s.school} akce")
                                        }.joinToString(" • ")
                                        if (badgeText.isNotEmpty()) {
                                            Text(
                                                text = badgeText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                        }
                                    }

                                    // Horizontal row of square lesson tiles (matches MenuAbsence.svelte)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .blockPagerHorizontalDrag()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        tiles.forEachIndexed { idx, les ->
                                            val tileKey = "${detail.date}_${idx}_${les.hourCaption}"
                                            val isSelected = state.selectedTileKey == tileKey
                                            val col = lessonStatusColor(les)
                                            Column(
                                                modifier = Modifier
                                                    .size(width = 68.dp, height = 70.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        col.copy(alpha = if (isSelected) 0.28f else 0.14f),
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                    .border(
                                                        if (isSelected) 1.5.dp else 1.dp,
                                                        col.copy(alpha = if (isSelected) 0.9f else 0.38f),
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable {
                                                        state.selectedTileKey = if (isSelected) null else tileKey
                                                    }
                                                    .padding(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = les.hourCaption.ifBlank { "?" }.let { if (it.all(Char::isDigit)) "$it." else it },
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = col
                                                )
                                                Text(
                                                    text = les.subjectAbbrev.ifBlank { les.subjectName.take(4) }.ifBlank { "—" },
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = MiuixTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = les.beginTime.take(5).ifBlank { " " },
                                                    fontSize = 9.sp,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                                )
                                            }
                                        }
                                    }

                                    // Inline detail for selected lesson
                                    val selectedLesson = tiles.withIndex().firstOrNull { (idx, les) ->
                                        state.selectedTileKey == "${detail.date}_${idx}_${les.hourCaption}"
                                    }?.value
                                    if (selectedLesson != null) {
                                        val col = lessonStatusColor(selectedLesson)
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (sem.isDark) Color(0xFF0A0A0D) else Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                                                .border(1.dp, col.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = selectedLesson.subjectName.ifBlank { selectedLesson.subjectAbbrev.ifBlank { "Hodina" } },
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = lessonStatusLabel(selectedLesson),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp,
                                                    color = col
                                                )
                                            }
                                            if (selectedLesson.timeRange.isNotBlank()) {
                                                Text(selectedLesson.timeRange, fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                            }
                                            val note = selectedLesson.reason.ifBlank { selectedLesson.notice }
                                            if (note.isNotBlank()) {
                                                Text("Důvod: $note", fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Subjects tab (subject icon, %, >25% badge, progress bar, 3 columns: Absent / Late / Total)
                    val thresholdPct = (absence.percentageThreshold * 100.0).roundToInt().coerceAtLeast(1)
                    if (absence.absencesPerSubject.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp), contentAlignment = Alignment.Center) {
                                Text("Žádné předměty v absenci", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            }
                        }
                    } else {
                        val sorted = absence.absencesPerSubject.sortedByDescending {
                            if (it.lessonsCount > 0) it.base.toDouble() / it.lessonsCount else 0.0
                        }
                        items(sorted, key = { it.subjectName }) { sub ->
                            val pct = if (sub.lessonsCount > 0) (sub.base * 100.0 / sub.lessonsCount) else 0.0
                            val ratio = (pct / 100.0).toFloat().coerceIn(0f, 1f)
                            val overLimit = pct >= thresholdPct
                            val nearLimit = !overLimit && pct >= thresholdPct * 0.7
                            val barColor = when {
                                overLimit -> Color(0xFFEF4444)
                                nearLimit -> Color(0xFFF59E0B)
                                else -> Color(0xFF22C55E)
                            }
                            FastCard(Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SubjectIconBadge(subjectName = sub.subjectName, size = 36.dp)
                                        Text(
                                            text = sub.subjectName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (overLimit) {
                                            Box(
                                                modifier = Modifier
                                                    .background(Color(0xFFEF4444).copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = ">$thresholdPct%",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFEF4444)
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .background(barColor.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "${pct.roundToInt()} %",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = barColor
                                            )
                                        }
                                    }

                                    // Progress bar
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .background(
                                                if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f),
                                                RoundedCornerShape(3.dp)
                                            )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio.coerceAtLeast(if (sub.base > 0) 0.02f else 0f))
                                                .fillMaxHeight()
                                                .background(barColor, RoundedCornerShape(3.dp))
                                        )
                                    }

                                    // 3-column stats row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SubjectStatCell("Chyběl", sub.base, Modifier.weight(1f))
                                        SubjectStatCell("Pozdě", sub.late, Modifier.weight(1f))
                                        SubjectStatCell("Celkem", sub.lessonsCount, Modifier.weight(1f))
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
fun AbsenceTabChrome(
    activeSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    chromeModifier: Modifier = Modifier,
    isActiveSlot: Boolean = true
) {
    val absence = uiState.absence
    if (isActiveSlot) {
        LaunchedEffect(Unit) {
            if (absence != null && absence.dailyDetails.isEmpty()) {
                viewModel.loadAbsenceDetails()
            }
        }
    }

    Box(modifier = chromeModifier.fillMaxSize()) {
        SubNavPillBar(
            items = AbsenceSubItems,
            selectedIndex = activeSubTab.coerceIn(0, AbsenceSubItems.lastIndex),
            onSelect = onSelectSubTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding.calculateBottomPadding() + 10.dp)
        )
    }
}

@Composable
fun AbsenceScreen(
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    onOpenOmluvenky: () -> Unit,
    mainPageIndex: Int = -1
) {
    val state = rememberAbsenceTabState()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val subPagerCtrl = rememberSyncedPagerController(pagerState)

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = true,
            flingBehavior = PagerDefaults.flingBehavior(state = pagerState, snapPositionalThreshold = 0.30f),
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { activeTab ->
            AbsenceSubTabPage(
                activeTab = activeTab,
                state = state,
                uiState = uiState,
                viewModel = viewModel,
                bottomPadding = bottomPadding,
                onOpenOmluvenky = onOpenOmluvenky
            )
        }
        AbsenceTabChrome(
            activeSubTab = subPagerCtrl.selectedPage,
            onSelectSubTab = { target -> subPagerCtrl.animateToPage(target) },
            uiState = uiState,
            viewModel = viewModel,
            bottomPadding = bottomPadding
        )
    }
}

@Composable
private fun AbsenceStatCard(
    label: String,
    value: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    FastCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).background(accent, CircleShape))
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
            Text(
                text = value.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = if (value > 0) accent else MiuixTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SubjectStatCell(label: String, value: Int, modifier: Modifier = Modifier) {
    val sem = LocalStudentColors.current
    Column(
        modifier = modifier
            .background(
                if (sem.isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.03f),
                RoundedCornerShape(8.dp)
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value.toString(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(label, fontSize = 10.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

private fun buildFallbackDailyDetail(dateStr: String, day: cz.jonas.bakaplus.data.model.AbsenceDay): AbsenceDailyDetail {
    val list = mutableListOf<AbsenceLessonDetail>()
    repeat(day.unsolved) { list.add(AbsenceLessonDetail(date = dateStr, hourCaption = "?", subjectName = "Neřešená hodina", isUnsolved = true)) }
    repeat(day.missed) { list.add(AbsenceLessonDetail(date = dateStr, hourCaption = "?", subjectName = "Neomluvená hodina", isMissed = true)) }
    repeat(day.ok) { list.add(AbsenceLessonDetail(date = dateStr, hourCaption = "?", subjectName = "Omluvená hodina", isOk = true)) }
    repeat(day.late) { list.add(AbsenceLessonDetail(date = dateStr, hourCaption = "?", subjectName = "Pozdní příchod", isLate = true)) }
    repeat(day.soon) { list.add(AbsenceLessonDetail(date = dateStr, hourCaption = "?", subjectName = "Dřívější odchod", isSoon = true)) }
    repeat(day.school) { list.add(AbsenceLessonDetail(date = dateStr, hourCaption = "?", subjectName = "Školní akce", isSchool = true)) }
    return AbsenceDailyDetail(
        date = dateStr,
        summary = AbsenceDaySummary(unsolved = day.unsolved, ok = day.ok, missed = day.missed, late = day.late, soon = day.soon, school = day.school),
        lessons = list,
        schedule = list
    )
}
