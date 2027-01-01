package cz.jonas.bakaplus.ui.screens.marks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.components.ContextMenuAction
import cz.jonas.bakaplus.ui.components.ContextMenuState
import cz.jonas.bakaplus.ui.components.LocalWindowLayout
import cz.jonas.bakaplus.ui.components.StudentContextMenuSheet
import cz.jonas.bakaplus.ui.components.SubjectIconBadge
import cz.jonas.bakaplus.data.model.CertificateTerm
import cz.jonas.bakaplus.data.model.MarkItem
import cz.jonas.bakaplus.ui.components.CertificatesSkeleton
import cz.jonas.bakaplus.ui.components.FastCard
import cz.jonas.bakaplus.ui.components.MarksRecentSkeleton
import cz.jonas.bakaplus.ui.components.MarksSubjectsSkeleton
import cz.jonas.bakaplus.ui.components.SubNavItem
import cz.jonas.bakaplus.ui.components.SubNavPillBar
import cz.jonas.bakaplus.ui.components.matchesSearch
import cz.jonas.bakaplus.ui.navigation.blockPagerHorizontalDrag
import cz.jonas.bakaplus.ui.navigation.rememberSyncedPagerController
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.theme.LocalTopBarInset
import cz.jonas.bakaplus.ui.theme.StudentSemanticColors
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.UiMarkEntry
import cz.jonas.bakaplus.ui.viewmodel.UiMarkSubject
import cz.jonas.bakaplus.ui.viewmodel.parseMarkDateMillis
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import java.time.LocalDate
import java.util.Locale

internal fun formatWeight(w: Double): String {
    val safe = if (w > 0.0) w else 1.0
    return if (safe % 1.0 == 0.0) safe.toInt().toString()
    else String.format(Locale.US, "%.1f", safe).trimEnd('0').trimEnd('.')
}

internal fun markGradeColor(
    grade: String,
    isPoints: Boolean,
    sem: StudentSemanticColors,
    colored: Boolean = true,
    neutral: Color = if (sem.isDark) Color.White else Color(0xFF0F172A)
): Color {
    if (!colored) return neutral
    if (isPoints) return if (sem.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val numeric = grade.trim().replace(",", ".").replace("-", ".5").toDoubleOrNull()
    if (numeric == null) return if (sem.isDark) Color(0xFFA1A1AA) else Color(0xFF64748B)
    return when {
        numeric <= 1.5 -> if (sem.isDark) Color(0xFF34D399) else Color(0xFF059669)
        numeric <= 2.5 -> if (sem.isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
        numeric <= 3.5 -> if (sem.isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        numeric <= 4.5 -> if (sem.isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
        else -> if (sem.isDark) Color(0xFFF87171) else Color(0xFFE11D48)
    }
}

private fun formatMarkDate(raw: String?): String {
    if (raw.isNullOrBlank()) return "Dnes"
    return runCatching {
        val d = LocalDate.parse(raw.take(10))
        "${d.dayOfMonth}. ${d.monthValue}. ${d.year}"
    }.getOrDefault(raw.take(10))
}

internal fun isCertificateHonors(cert: CertificateTerm): Boolean {
    val ach = cert.achievement?.lowercase().orEmpty()
    if (ach.contains("vyznam")) return true
    val avg = cert.average
    return avg != null && avg <= 1.5
}

private val nonDigitRegex = Regex("\\D")

private fun gradeRank(raw: String): Int {
    val clean = raw.lowercase().trim().removeSuffix(".")
    val words = listOf(
        "první", "druhý", "třetí", "čtvrtý", "pátý",
        "šestý", "sedmý", "osmý", "devátý", "desátý",
        "jedenáctý", "dvanáctý", "třináctý"
    )
    val roman = listOf("i", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x", "xi", "xii", "xiii")
    val wi = words.indexOf(clean)
    if (wi != -1) return wi + 1
    val ri = roman.indexOf(clean)
    if (ri != -1) return ri + 1
    return clean.replace(nonDigitRegex, "").toIntOrNull() ?: 0
}

class MarksTabState(
    val subjectsListState: androidx.compose.foundation.lazy.LazyListState
) {
    var expandedSubject by mutableStateOf<String?>(null)
    var selectedMark by mutableStateOf<Pair<String, UiMarkEntry>?>(null)
    var selectedCertificate by mutableStateOf<CertificateTerm?>(null)
    var exportingCertGrade by mutableStateOf<String?>(null)
    var contextMenuState by mutableStateOf<ContextMenuState?>(null)
}

@Composable
fun rememberMarksTabState(): MarksTabState {
    val subjectsListState = rememberLazyListState()
    return remember(subjectsListState) { MarksTabState(subjectsListState) }
}

private val MarksSubItems = listOf(
    SubNavItem("subjects", "Předměty", Icons.Rounded.GridView),
    SubNavItem("recent", "Nové", Icons.Rounded.Schedule),
    SubNavItem("certs", "Výpis", Icons.Rounded.Description)
)

@Composable
fun MarksSubTabPage(
    mode: Int,
    state: MarksTabState,
    uiState: AppUiState,
    bottomPadding: PaddingValues,
    onToggleExcludeMark: (subjectName: String, index: Int) -> Unit,
    onAddSimulatedMark: (subjectName: String, grade: Double, weight: Double) -> Unit,
    onRemoveSimulatedMark: (subjectName: String, simIndex: Int) -> Unit,
    onResetSimulation: (subjectName: String) -> Unit,
    onSetCustomWeight: (subjectName: String, mark: MarkItem, weight: Double?) -> Unit = { _, _, _ -> },
    onTogglePrivacyBlur: () -> Unit = {},
    onToast: (String, Boolean) -> Unit = { _, _ -> }
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val windowLayout = LocalWindowLayout.current
    val effectiveBlur = uiState.isPrivacyBlurred
    val subjectsListState = state.subjectsListState

    val exportCertificateYear: (String, List<CertificateTerm>) -> Unit = { grade, terms ->
        if (state.exportingCertGrade == null) {
            haptic("tick")
            state.exportingCertGrade = grade
            scope.launch {
                val res = CertificateExporter.saveYearCertificatePng(context, grade, terms)
                state.exportingCertGrade = null
                res.onSuccess { fileName ->
                    onToast("Výpis uložen do Galerie (Pictures/StudentPlus/$fileName)", false)
                }.onFailure { err ->
                    onToast(err.message ?: "Export vysvědčení selhal", true)
                }
            }
        }
    }

    val recentMarks = remember(uiState.subjects) {
        uiState.subjects.flatMap { sub ->
            sub.entries.filter { !it.isSimulated }.map { sub.subjectName to it }
        }.sortedByDescending { parseMarkDateMillis(it.second.raw.date) }
    }

    val topBarInset = LocalTopBarInset.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (windowLayout.isExpandedWidth) Alignment.TopCenter else Alignment.TopStart
    ) {
        val modeListState = if (mode == 0) subjectsListState else rememberLazyListState()
            LazyColumn(
                state = modeListState,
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
                when (mode) {
                    0 -> {
                        if (uiState.subjects.isEmpty()) {
                            item(key = "marks_sub_empty", contentType = "marks_empty") {
                                if (uiState.isLoading) {
                                    MarksSubjectsSkeleton()
                                } else {
                                    EmptyMarksCard(false)
                                }
                            }
                        } else {
                            items(uiState.subjects, key = { it.subjectName }, contentType = { "subject_card" }) { subject ->
                                val isExp = state.expandedSubject == subject.subjectName
                                val hasEdits = subject.entries.any { it.isExcluded || it.isSimulated }
                                SubjectMarksCard(
                                    subject = subject,
                                    expanded = isExp,
                                    privacyBlur = effectiveBlur,
                                    privacyPeekAllowed = uiState.privacyBlur,
                                    colorMarks = uiState.colorMarks,
                                    defaultSimWeight = uiState.defaultSimWeight,
                                    onTogglePrivacyBlur = onTogglePrivacyBlur,
                                    onToggleExpand = {
                                        haptic("tick")
                                        state.expandedSubject = if (isExp) null else subject.subjectName
                                    },
                                    onLongClickSubject = {
                                        haptic("medium")
                                        val avg = subject.computedAverage
                                        val realCount = subject.entries.count { !it.isSimulated }
                                        val actions = buildList {
                                            add(
                                                ContextMenuAction(
                                                    label = if (isExp) "Sbalit předmět" else "Rozbalit předmět",
                                                    icon = if (isExp) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                    primary = true,
                                                    onSelect = { state.expandedSubject = if (isExp) null else subject.subjectName }
                                                )
                                            )
                                            if (hasEdits) {
                                                add(
                                                    ContextMenuAction(
                                                        label = "Resetovat simulaci",
                                                        icon = Icons.Rounded.Refresh,
                                                        destructive = true,
                                                        onSelect = { onResetSimulation(subject.subjectName) }
                                                    )
                                                )
                                            }
                                            add(
                                                ContextMenuAction(
                                                    label = "Zkopírovat průměr předmětu",
                                                    sublabel = "${subject.subjectName}: $avg",
                                                    icon = Icons.Rounded.ContentCopy,
                                                    onSelect = {
                                                        clipboard.setText(AnnotatedString("${subject.subjectName}: průměr $avg"))
                                                        onToast("Průměr zkopírován", false)
                                                    }
                                                )
                                            )
                                        }
                                        state.contextMenuState = ContextMenuState(
                                            title = subject.subjectName,
                                            subtitle = "Průměr $avg · $realCount hodnocení",
                                            actions = actions
                                        )
                                    },
                                    onToggleExclude = { idx ->
                                        haptic("tick")
                                        onToggleExcludeMark(subject.subjectName, idx)
                                    },
                                    onOpenMarkDetail = { entry ->
                                        haptic("tick")
                                        state.selectedMark = subject.subjectName to entry
                                    },
                                    onLongClickMark = { idx, entry ->
                                        haptic("medium")
                                        val gradeLabel = if (entry.raw.isPoints) "${entry.displayGrade}%" else entry.displayGrade
                                        val caption = entry.raw.caption.ifBlank { entry.raw.theme.ifBlank { entry.raw.desc.ifBlank { "Hodnocení" } } }
                                        val actions = buildList {
                                            add(
                                                ContextMenuAction(
                                                    label = "Otevřít detail známky",
                                                    icon = Icons.Rounded.Info,
                                                    primary = true,
                                                    onSelect = { state.selectedMark = subject.subjectName to entry }
                                                )
                                            )
                                            if (!subject.isPointsOnly) {
                                                add(
                                                    ContextMenuAction(
                                                        label = if (entry.isExcluded) "Vrátit do průměru" else "Vyškrtat z průměru",
                                                        icon = if (entry.isExcluded) Icons.Rounded.Check else Icons.Rounded.Close,
                                                        onSelect = { onToggleExcludeMark(subject.subjectName, idx) }
                                                    )
                                                )
                                            }
                                            add(
                                                ContextMenuAction(
                                                    label = "Zkopírovat známku",
                                                    sublabel = "${subject.subjectName}: $gradeLabel ($caption)",
                                                    icon = Icons.Rounded.ContentCopy,
                                                    onSelect = {
                                                        clipboard.setText(AnnotatedString("${subject.subjectName}: $gradeLabel – $caption"))
                                                        onToast("Známka zkopírována", false)
                                                    }
                                                )
                                            )
                                        }
                                        state.contextMenuState = ContextMenuState(
                                            title = "$gradeLabel · ${subject.subjectName}",
                                            subtitle = "$caption • ${formatMarkDate(entry.raw.date)}",
                                            actions = actions
                                        )
                                    },
                                    onAddSimulated = { grade, weight ->
                                        haptic("tick")
                                        onAddSimulatedMark(subject.subjectName, grade, weight)
                                    },
                                    onRemoveSimulated = { simIdx ->
                                        haptic("tick")
                                        onRemoveSimulatedMark(subject.subjectName, simIdx)
                                    },
                                    onReset = {
                                        haptic("tick")
                                        onResetSimulation(subject.subjectName)
                                    }
                                )
                            }
                        }
                    }
                    1 -> {
                        if (recentMarks.isEmpty()) {
                            item(key = "marks_rec_empty", contentType = "marks_empty") {
                                if (uiState.isLoading) {
                                    MarksRecentSkeleton()
                                } else {
                                    EmptyMarksCard(false, "Žádné nové známky")
                                }
                            }
                        } else {
                            items(
                                count = recentMarks.size,
                                key = { idx ->
                                    val (sub, entry) = recentMarks[idx]
                                    "${idx}_${sub}_${entry.raw.date}_${entry.displayGrade}_${entry.raw.caption}"
                                },
                                contentType = { "recent_mark" }
                            ) { idx ->
                                val (subName, entry) = recentMarks[idx]
                                val gColor = markGradeColor(
                                    entry.displayGrade,
                                    entry.raw.isPoints,
                                    sem,
                                    colored = uiState.colorMarks,
                                    neutral = if (sem.isDark) Color.White else MiuixTheme.colorScheme.onSurface
                                )
                                FastCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        haptic("tick")
                                        state.selectedMark = subName to entry
                                    },
                                    onLongClick = {
                                        haptic("medium")
                                        val gradeLabel = if (entry.raw.isPoints) "${entry.displayGrade}%" else entry.displayGrade
                                        val caption = entry.raw.caption.ifBlank { entry.raw.theme.ifBlank { entry.raw.desc.ifBlank { "Hodnocení" } } }
                                        state.contextMenuState = ContextMenuState(
                                            title = "$gradeLabel · $subName",
                                            subtitle = "$caption • ${formatMarkDate(entry.raw.date)}",
                                            actions = listOf(
                                                ContextMenuAction(
                                                    label = "Otevřít detail známky",
                                                    icon = Icons.Rounded.Info,
                                                    primary = true,
                                                    onSelect = { state.selectedMark = subName to entry }
                                                ),
                                                ContextMenuAction(
                                                    label = "Zkopírovat známku",
                                                    sublabel = "$subName: $gradeLabel ($caption)",
                                                    icon = Icons.Rounded.ContentCopy,
                                                    onSelect = {
                                                        clipboard.setText(AnnotatedString("$subName: $gradeLabel – $caption"))
                                                        onToast("Známka zkopírována", false)
                                                    }
                                                )
                                            )
                                        )
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (!uiState.colorMarks && sem.isDark) Color.White.copy(alpha = 0.08f)
                                                    else gColor.copy(alpha = 0.14f),
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .then(
                                                    if (uiState.privacyBlur) {
                                                        Modifier.clickable {
                                                            haptic("tick")
                                                            onTogglePrivacyBlur()
                                                        }
                                                    } else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (effectiveBlur) "•"
                                                else if (entry.raw.isPoints) "${entry.displayGrade}%"
                                                else entry.displayGrade,
                                                fontSize = if (entry.raw.isPoints) 13.sp else 18.sp,
                                                fontWeight = FontWeight.Black,
                                                color = gColor
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(subName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text(
                                                text = entry.raw.caption.ifBlank { entry.raw.theme.ifBlank { entry.raw.desc.ifBlank { "Hodnocení" } } },
                                                fontSize = 12.5.sp,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(formatMarkDate(entry.raw.date))
                                                    append(" • ")
                                                    append(
                                                        if (entry.raw.isPoints) "Max ${formatWeight(entry.raw.maxPoints)}"
                                                        else if (entry.hasCustomWeight) "Váha ${formatWeight(entry.effectiveWeight)} (vlastní)"
                                                        else "Váha ${formatWeight(entry.effectiveWeight)}"
                                                    )
                                                },
                                                fontSize = 11.sp,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (uiState.certificates.isEmpty()) {
                            item {
                                if (uiState.isLoading) {
                                    CertificatesSkeleton()
                                } else {
                                    EmptyMarksCard(false, "Zatím žádná vysvědčení")
                                }
                            }
                        } else {
                            certificatesGroupedItems(
                                certificates = uiState.certificates,
                                privacyBlur = effectiveBlur,
                                privacyPeekAllowed = uiState.privacyBlur,
                                exportingGrade = state.exportingCertGrade,
                                onTogglePrivacyBlur = onTogglePrivacyBlur,
                                onDownloadYear = exportCertificateYear,
                                onSelect = { state.selectedCertificate = it }
                            )
                        }
                    }
                }

        }
    }
}

@Composable
fun MarksTabChrome(
    state: MarksTabState,
    activeSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    uiState: AppUiState,
    bottomPadding: PaddingValues,
    onSetCustomWeight: (subjectName: String, mark: MarkItem, weight: Double?) -> Unit = { _, _, _ -> },
    onTogglePrivacyBlur: () -> Unit = {},
    onConsumeDeepLink: () -> Unit = {},
    onToast: (String, Boolean) -> Unit = { _, _ -> },
    chromeModifier: Modifier = Modifier,
    isActiveSlot: Boolean = true
) {
    val haptic = LocalHaptic.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val effectiveBlur = uiState.isPrivacyBlurred

    val exportCertificateYear: (String, List<CertificateTerm>) -> Unit = { grade, terms ->
        if (state.exportingCertGrade == null) {
            haptic("tick")
            state.exportingCertGrade = grade
            scope.launch {
                val res = CertificateExporter.saveYearCertificatePng(context, grade, terms)
                state.exportingCertGrade = null
                res.onSuccess { fileName ->
                    onToast("Výpis uložen do Galerie (Pictures/StudentPlus/$fileName)", false)
                }.onFailure { err ->
                    onToast(err.message ?: "Export vysvědčení selhal", true)
                }
            }
        }
    }

    if (isActiveSlot) {
        LaunchedEffect(uiState.pendingDeepLink, uiState.subjects) {
            val link = uiState.pendingDeepLink ?: return@LaunchedEffect
            if (link.targetTab == "marks") {
                val targetSubj = link.targetSubject?.trim()?.lowercase()
                if (!targetSubj.isNullOrBlank()) {
                    onSelectSubTab(0)
                    val matchIdx = uiState.subjects.indexOfFirst {
                        it.subjectName.equals(targetSubj, ignoreCase = true) ||
                            it.subjectAbbrev.equals(targetSubj, ignoreCase = true)
                    }.takeIf { it >= 0 } ?: uiState.subjects.indexOfFirst {
                        it.subjectName.lowercase().contains(targetSubj) ||
                            matchesSearch(targetSubj, it.subjectName, it.subjectAbbrev)
                    }
                    if (matchIdx >= 0) {
                        val match = uiState.subjects[matchIdx]
                        state.expandedSubject = match.subjectName
                        state.subjectsListState.animateScrollToItem(matchIdx)
                        onConsumeDeepLink()
                    } else if (uiState.subjects.isNotEmpty()) {
                        onConsumeDeepLink()
                    }
                } else {
                    onSelectSubTab(1)
                    onConsumeDeepLink()
                }
            }
        }
    }

    Box(modifier = chromeModifier.fillMaxSize()) {
        SubNavPillBar(
            items = MarksSubItems,
            selectedIndex = activeSubTab.coerceIn(0, MarksSubItems.lastIndex),
            onSelect = onSelectSubTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding.calculateBottomPadding() + 10.dp)
        )
    }

    if (isActiveSlot) {
        MarkDetailBottomSheet(
            data = state.selectedMark,
            privacyBlur = effectiveBlur,
            privacyPeekAllowed = uiState.privacyBlur,
            onTogglePrivacyBlur = onTogglePrivacyBlur,
            colorMarks = uiState.colorMarks,
            customWeights = uiState.customWeights,
            onSetCustomWeight = onSetCustomWeight,
            onDismiss = { state.selectedMark = null }
        )

        CertificateDetailBottomSheet(
            cert = state.selectedCertificate,
            allCertificates = uiState.certificates,
            privacyBlur = effectiveBlur,
            privacyPeekAllowed = uiState.privacyBlur,
            exportingGrade = state.exportingCertGrade,
            onTogglePrivacyBlur = onTogglePrivacyBlur,
            onDownloadYear = exportCertificateYear,
            colorMarks = uiState.colorMarks,
            onDismiss = { state.selectedCertificate = null }
        )

        StudentContextMenuSheet(
            state = state.contextMenuState,
            onDismiss = { state.contextMenuState = null }
        )
    }
}

@Composable
fun MarksPage(
    uiState: AppUiState,
    bottomPadding: PaddingValues,
    onToggleExcludeMark: (subjectName: String, index: Int) -> Unit,
    onAddSimulatedMark: (subjectName: String, grade: Double, weight: Double) -> Unit,
    onRemoveSimulatedMark: (subjectName: String, simIndex: Int) -> Unit,
    onResetSimulation: (subjectName: String) -> Unit,
    onSetCustomWeight: (subjectName: String, mark: MarkItem, weight: Double?) -> Unit = { _, _, _ -> },
    onTogglePrivacyBlur: () -> Unit = {},
    onConsumeDeepLink: () -> Unit = {},
    onToast: (String, Boolean) -> Unit = { _, _ -> },
    mainPageIndex: Int = 1
) {
    val state = rememberMarksTabState()
    val initialSubTab = remember(uiState.defaultMarksView) {
        if (uiState.defaultMarksView == "recent") 1 else 0
    }
    val pagerState = rememberPagerState(initialPage = initialSubTab, pageCount = { 3 })
    val subPagerCtrl = rememberSyncedPagerController(pagerState)

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = true,
            flingBehavior = PagerDefaults.flingBehavior(state = pagerState, snapPositionalThreshold = 0.30f),
            beyondViewportPageCount = 1,
            key = { it },
            modifier = Modifier.fillMaxSize()
        ) { mode ->
            MarksSubTabPage(
                mode = mode,
                state = state,
                uiState = uiState,
                bottomPadding = bottomPadding,
                onToggleExcludeMark = onToggleExcludeMark,
                onAddSimulatedMark = onAddSimulatedMark,
                onRemoveSimulatedMark = onRemoveSimulatedMark,
                onResetSimulation = onResetSimulation,
                onSetCustomWeight = onSetCustomWeight,
                onTogglePrivacyBlur = onTogglePrivacyBlur,
                onToast = onToast
            )
        }
        MarksTabChrome(
            state = state,
            activeSubTab = subPagerCtrl.selectedPage,
            onSelectSubTab = { target -> subPagerCtrl.animateToPage(target) },
            uiState = uiState,
            bottomPadding = bottomPadding,
            onSetCustomWeight = onSetCustomWeight,
            onTogglePrivacyBlur = onTogglePrivacyBlur,
            onConsumeDeepLink = onConsumeDeepLink,
            onToast = onToast
        )
    }
}

@Composable
private fun SubjectMarksCard(
    subject: UiMarkSubject,
    expanded: Boolean,
    privacyBlur: Boolean,
    privacyPeekAllowed: Boolean = false,
    colorMarks: Boolean,
    defaultSimWeight: Int,
    onTogglePrivacyBlur: () -> Unit = {},
    onToggleExpand: () -> Unit,
    onLongClickSubject: () -> Unit = {},
    onToggleExclude: (Int) -> Unit,
    onOpenMarkDetail: (UiMarkEntry) -> Unit,
    onLongClickMark: (Int, UiMarkEntry) -> Unit = { _, _ -> },
    onAddSimulated: (Double, Double) -> Unit,
    onRemoveSimulated: (Int) -> Unit,
    onReset: () -> Unit
) {
    val sem = LocalStudentColors.current
    val realEntries = remember(subject.entries) { subject.entries.filter { !it.isSimulated } }
    val simEntries = remember(subject.entries) { subject.entries.filter { it.isSimulated } }
    val hasEdits = subject.entries.any { it.isExcluded || it.isSimulated }

    var excludeMode by remember { mutableStateOf(false) }
    var simGrade by remember { mutableDoubleStateOf(1.0) }
    var simWeightText by remember(defaultSimWeight) { mutableStateOf(defaultSimWeight.coerceIn(1, 100).toString()) }
    val simWeight = simWeightText.toIntOrNull()?.coerceIn(1, 100) ?: defaultSimWeight.coerceIn(1, 100)

    val simOptions = remember {
        listOf(
            1.0 to "1",
            1.5 to "1-",
            2.0 to "2",
            2.5 to "2-",
            3.0 to "3",
            3.5 to "3-",
            4.0 to "4",
            4.5 to "4-",
            5.0 to "5"
        )
    }

    FastCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onToggleExpand,
        onLongClick = onLongClickSubject
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubjectIconBadge(subjectName = subject.subjectName, size = 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(subject.subjectName, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${realEntries.size} známek",
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (hasEdits) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh,
                            RoundedCornerShape(10.dp)
                        )
                        .then(
                            if (privacyPeekAllowed) Modifier.clickable(onClick = onTogglePrivacyBlur) else Modifier
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (privacyBlur) "•••" else subject.computedAverage,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (hasEdits) Color.White else MiuixTheme.colorScheme.onSurface
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!subject.isPointsOnly) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f))
                                .border(1.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(sem.accentBlue.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Calculate,
                                            contentDescription = null,
                                            tint = sem.accentBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text("Předvídač", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (hasEdits) {
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    excludeMode = false
                                                    onReset()
                                                },
                                            shape = RoundedCornerShape(8.dp),
                                            color = sem.danger.copy(alpha = 0.12f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Refresh,
                                                    contentDescription = null,
                                                    tint = sem.danger,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text("Reset", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = sem.danger)
                                            }
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { excludeMode = !excludeMode },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (excludeMode) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (excludeMode) Icons.Rounded.Check else Icons.Rounded.Close,
                                                contentDescription = null,
                                                tint = if (excludeMode) Color.White else MiuixTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (excludeMode) "Hotovo" else "Vyškrtat",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (excludeMode) Color.White else MiuixTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            if (excludeMode) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(sem.accentBlue.copy(alpha = 0.12f))
                                        .border(1.dp, sem.accentBlue.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = sem.accentBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Klepnutím na známky v seznamu je dočasně vyškrtneš z průměru.",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            } else {
                                Text(
                                    "Přidat známku",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().blockPagerHorizontalDrag(),
                                    overscrollEffect = null,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(simOptions) { (valNum, label) ->
                                        val selected = simGrade == valNum
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(if (selected) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainer)
                                                .border(
                                                    1.dp,
                                                    if (selected) sem.accentBlue else MiuixTheme.colorScheme.outline.copy(alpha = 0.15f),
                                                    RoundedCornerShape(9.dp)
                                                )
                                                .clickable { simGrade = valNum },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) Color.White else MiuixTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .height(38.dp)
                                            .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(9.dp))
                                            .border(1.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.18f), RoundedCornerShape(9.dp))
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Váha",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                        BasicTextField(
                                            value = simWeightText,
                                            onValueChange = { raw ->
                                                val digits = raw.filter { it.isDigit() }.take(3)
                                                simWeightText = digits
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            textStyle = TextStyle(
                                                color = MiuixTheme.colorScheme.onSurface,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            cursorBrush = SolidColor(sem.accentBlue),
                                            modifier = Modifier.width(42.dp)
                                        )
                                    }

                                    Button(
                                        onClick = { onAddSimulated(simGrade, simWeight.toDouble()) },
                                        colors = ButtonDefaults.buttonColorsPrimary(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Simulovat", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }

                            if (simEntries.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    simEntries.forEachIndexed { simIdx, sim ->
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(7.dp))
                                                .clickable { onRemoveSimulated(simIdx) },
                                            shape = RoundedCornerShape(7.dp),
                                            color = sem.accentBlue.copy(alpha = 0.12f)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .border(1.dp, sem.accentBlue.copy(alpha = 0.3f), RoundedCornerShape(7.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${sim.displayGrade} (v. ${formatWeight(sim.raw.weight)})",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = sem.accentBlue
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Odebrat",
                                                    tint = sem.accentBlue,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    realEntries.forEachIndexed { idx, entry ->
                        val gColor = markGradeColor(
                            entry.displayGrade,
                            entry.raw.isPoints,
                            sem,
                            colored = colorMarks,
                            neutral = if (sem.isDark) Color.White else MiuixTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (entry.isExcluded) 0.45f else 1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                .combinedClickable(
                                    onClick = {
                                        if (excludeMode && !subject.isPointsOnly) onToggleExclude(idx)
                                        else onOpenMarkDetail(entry)
                                    },
                                    onLongClick = { onLongClickMark(idx, entry) }
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(gColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (privacyBlur) "•" else if (entry.raw.isPoints) "${entry.displayGrade}%" else entry.displayGrade,
                                    fontSize = if (entry.raw.isPoints) 12.sp else 17.sp,
                                    fontWeight = FontWeight.Black,
                                    color = gColor
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.raw.caption.ifBlank { entry.raw.desc.ifBlank { "Hodnocení" } },
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (entry.isExcluded) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!entry.raw.theme.isNullOrBlank() && entry.raw.theme != entry.raw.caption) {
                                    Text(
                                        text = entry.raw.theme,
                                        fontSize = 11.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${formatMarkDate(entry.raw.date)} • ${
                                        if (entry.raw.isPoints) "Max ${formatWeight(entry.raw.maxPoints)}"
                                        else if (entry.hasCustomWeight) "Váha ${formatWeight(entry.effectiveWeight)} (vlastní)"
                                        else "Váha ${formatWeight(entry.effectiveWeight)}"
                                    }",
                                    fontSize = 11.sp,
                                    color = if (entry.hasCustomWeight) sem.accentBlue else MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun androidx.compose.foundation.lazy.LazyListScope.certificatesGroupedItems(
    certificates: List<CertificateTerm>,
    privacyBlur: Boolean,
    privacyPeekAllowed: Boolean = false,
    exportingGrade: String? = null,
    onTogglePrivacyBlur: () -> Unit = {},
    onDownloadYear: (grade: String, terms: List<CertificateTerm>) -> Unit = { _, _ -> },
    onSelect: (CertificateTerm) -> Unit
) {
    val grouped = certificates
        .groupBy { it.grade.trim().removeSuffix(".") }
        .entries
        .sortedByDescending { gradeRank(it.key) }

    grouped.forEach { (grade, terms) ->
        item(key = "cert_hdr_$grade") {
            val isExporting = exportingGrade == grade
            val sem = LocalStudentColors.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (grade.isNotBlank()) "$grade. ročník" else "Vysvědčení",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Black
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.16f))
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                            RoundedCornerShape(9.dp)
                        )
                        .border(
                            1.dp,
                            if (sem.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f),
                            RoundedCornerShape(9.dp)
                        )
                        .clickable(enabled = exportingGrade == null) { onDownloadYear(grade, terms) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Stáhnout výpis",
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isExporting) "Ukládám…" else "Stáhnout",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        val sortedTerms = terms.sortedBy { it.semester.replace(nonDigitRegex, "").toIntOrNull() ?: 9 }
        items(sortedTerms, key = { "cert_${it.grade}_${it.schoolYear}_${it.semester}" }) { cert ->
            CertificateTermRowCard(
                cert = cert,
                privacyBlur = privacyBlur,
                privacyPeekAllowed = privacyPeekAllowed,
                onTogglePrivacyBlur = onTogglePrivacyBlur,
                onClick = { onSelect(cert) }
            )
        }
    }
}

@Composable
internal fun CertificateTermRowCard(
    cert: CertificateTerm,
    privacyBlur: Boolean,
    privacyPeekAllowed: Boolean = false,
    onTogglePrivacyBlur: () -> Unit = {},
    onClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val honors = isCertificateHonors(cert)
    val honorsAmber = Color(0xFFF59E0B)
    val badgeBg = if (honors) honorsAmber.copy(alpha = 0.16f) else sem.accentBlue.copy(alpha = 0.15f)
    val badgeFg = if (honors) honorsAmber else sem.accentBlue
    val cardBorder = if (honors) honorsAmber.copy(alpha = 0.28f) else Color.Transparent

    FastCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (honors) honorsAmber.copy(alpha = 0.28f) else MiuixTheme.colorScheme.outline.copy(alpha = 0.08f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg, RoundedCornerShape(12.dp))
                    .then(
                        if (privacyPeekAllowed) Modifier.clickable(onClick = onTogglePrivacyBlur) else Modifier
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (privacyBlur) "•" else (cert.average?.let { String.format(Locale.US, "%.2f", it) } ?: "—"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = badgeFg
                )
                Text(
                    text = "průměr",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    color = badgeFg.copy(alpha = 0.75f)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val semNum = cert.semester.replace(".", "").trim()
                    Text(
                        text = if (semNum.isNotEmpty()) "$semNum. pololetí" else "Pololetí",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (cert.schoolYear.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MiuixTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = cert.schoolYear,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (honors || !cert.achievement.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (honors) honorsAmber.copy(alpha = 0.16f) else MiuixTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (honors) honorsAmber else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = cert.achievement?.takeIf { it.isNotBlank() } ?: "Vyznamenání",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (honors) honorsAmber else MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                    }
                    if (cert.marks.isNotEmpty()) {
                        Text(
                            text = "${cert.marks.size} předmětů",
                            fontSize = 11.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun MarkDetailBottomSheet(
    data: Pair<String, UiMarkEntry>?,
    privacyBlur: Boolean,
    privacyPeekAllowed: Boolean = false,
    onTogglePrivacyBlur: () -> Unit = {},
    colorMarks: Boolean = false,
    customWeights: Map<String, Double> = emptyMap(),
    onSetCustomWeight: (subjectName: String, mark: MarkItem, weight: Double?) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    var cached by remember { mutableStateOf<Pair<String, UiMarkEntry>?>(null) }
    if (data != null) cached = data
    val shown = data ?: cached

    OverlayBottomSheet(
        show = data != null,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = onDismiss,
        onDismissFinished = { if (data == null) cached = null }
    ) {
        val (subjectName, entry) = shown ?: return@OverlayBottomSheet
        val gColor = markGradeColor(
            grade = entry.displayGrade,
            isPoints = entry.raw.isPoints,
            sem = sem,
            colored = colorMarks,
            neutral = if (sem.isDark) Color.White else Color(0xFF0F172A)
        )
        val innerBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color.White
        val innerBorder = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
        val cwKey = "${subjectName}_${entry.raw.desc}_${entry.raw.date.orEmpty()}"
        val currentCustom = customWeights[cwKey]
        val origWeight = if (entry.raw.weight > 0.0) entry.raw.weight else 1.0
        var weightInput by remember(cwKey, currentCustom) {
            mutableStateOf(formatWeight(currentCustom ?: origWeight))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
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
                    Text(subjectName, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = formatMarkDate(entry.raw.date),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val gradeBoxBg = if (!colorMarks) MiuixTheme.colorScheme.surfaceContainerHigh else gColor.copy(alpha = 0.14f)
                    val gradeBoxBorder = if (!colorMarks) innerBorder else gColor.copy(alpha = 0.3f)
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(gradeBoxBg)
                            .border(1.dp, gradeBoxBorder, RoundedCornerShape(14.dp))
                            .then(
                                if (privacyPeekAllowed) Modifier.clickable(onClick = onTogglePrivacyBlur) else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (privacyBlur) "•" else if (entry.raw.isPoints) "${entry.displayGrade}%" else entry.displayGrade,
                            fontSize = if (entry.raw.isPoints) 16.sp else 24.sp,
                            fontWeight = FontWeight.Black,
                            color = gColor
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onDismiss),
                        shape = RoundedCornerShape(10.dp),
                        color = MiuixTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Zavřít", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(innerBg)
                    .border(1.dp, innerBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("Název známky", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                Text(
                    entry.raw.caption.ifBlank { entry.raw.desc.ifBlank { "Bez názvu" } },
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (entry.raw.theme.isNotBlank() && entry.raw.theme != entry.raw.caption) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(innerBg)
                        .border(1.dp, innerBorder, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("Popis / Téma", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Text(entry.raw.theme, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(innerBg)
                    .border(1.dp, innerBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Váha známky", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Text(
                        text = if (entry.raw.isPoints) "Bodová (Max ${formatWeight(entry.raw.maxPoints)})"
                        else "Původní: ${formatWeight(origWeight)}",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!entry.raw.isPoints && !entry.isSimulated) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Vlastní:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                        Box(
                            modifier = Modifier
                                .width(54.dp)
                                .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                .border(
                                    1.dp,
                                    if (currentCustom != null) sem.accentBlue.copy(alpha = 0.6f) else innerBorder,
                                    RoundedCornerShape(9.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicTextField(
                                value = weightInput,
                                onValueChange = { raw ->
                                    val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(4)
                                    weightInput = filtered
                                    val parsed = filtered.replace(',', '.').toDoubleOrNull()
                                    if (parsed != null && parsed > 0.0 && parsed <= 100.0) {
                                        onSetCustomWeight(subjectName, entry.raw, parsed)
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = TextStyle(
                                    color = MiuixTheme.colorScheme.onSurface,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                ),
                                cursorBrush = SolidColor(sem.accentBlue),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (currentCustom != null) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(sem.danger.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        weightInput = formatWeight(origWeight)
                                        onSetCustomWeight(subjectName, entry.raw, null)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Obnovit váhu", tint = sem.danger, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CertificateDetailBottomSheet(
    cert: CertificateTerm?,
    allCertificates: List<CertificateTerm> = emptyList(),
    privacyBlur: Boolean,
    privacyPeekAllowed: Boolean = false,
    exportingGrade: String? = null,
    onTogglePrivacyBlur: () -> Unit = {},
    onDownloadYear: (grade: String, terms: List<CertificateTerm>) -> Unit = { _, _ -> },
    colorMarks: Boolean = false,
    onDismiss: () -> Unit
) {
    val c = cert ?: return
    val sem = LocalStudentColors.current
    val honors = isCertificateHonors(c)
    val honorsAmber = Color(0xFFF59E0B)
    val screenBg = if (sem.isDark) Color.Black else Color(0xFFF4F4F5)
    val innerBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color.White
    val innerBorder = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val gradeClean = c.grade.trim().removeSuffix(".")
    val semClean = c.semester.replace(".", "").trim()
    val yearTerms = allCertificates.filter { it.grade.trim().removeSuffix(".") == gradeClean }
        .ifEmpty { listOf(c) }
    val isExporting = exportingGrade == gradeClean
    val avgText = if (privacyBlur) "•" else (c.average?.let { String.format(Locale.US, "%.2f", it) } ?: "—")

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
            // Minimalist fullscreen header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Zpět",
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text(
                        text = if (gradeClean.isNotEmpty()) "$gradeClean. ročník" else "Vysvědčení",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = buildString {
                            append(if (semClean.isNotEmpty()) "$semClean. pololetí" else "Pololetí")
                            if (c.schoolYear.isNotBlank()) append(" • ${c.schoolYear}")
                            append(" • Průměr: $avgText")
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (honors) honorsAmber else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        modifier = Modifier.then(
                            if (privacyPeekAllowed) Modifier.clickable(onClick = onTogglePrivacyBlur) else Modifier
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(enabled = exportingGrade == null) { onDownloadYear(gradeClean, yearTerms) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = if (isExporting) "Ukládám…" else "Stáhnout výpis",
                        tint = if (exportingGrade != null && !isExporting) {
                            MiuixTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        } else {
                            MiuixTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(innerBorder)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .overScrollVertical()
                    .verticalScroll(rememberScrollState(), overscrollEffect = null)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (honors || !c.achievement.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background((if (honors) honorsAmber else sem.accentBlue).copy(alpha = 0.14f))
                            .border(
                                1.dp,
                                (if (honors) honorsAmber else sem.accentBlue).copy(alpha = 0.28f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (honors) honorsAmber else sem.accentBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = c.achievement?.takeIf { it.isNotBlank() } ?: "Prospěl s vyznamenáním",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (honors) honorsAmber else sem.accentBlue
                        )
                    }
                }

                c.marks.forEach { m ->
                    val gColor = markGradeColor(
                        grade = m.grade,
                        isPoints = false,
                        sem = sem,
                        colored = colorMarks,
                        neutral = if (sem.isDark) Color.White else Color(0xFF0F172A)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(innerBg)
                            .border(1.dp, innerBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = m.subjectName.ifBlank { m.subjectAbbrev },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (!colorMarks) MiuixTheme.colorScheme.surfaceContainerHigh else gColor.copy(alpha = 0.14f))
                                .border(1.dp, if (!colorMarks) innerBorder else gColor.copy(alpha = 0.25f), RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (privacyBlur) "•" else m.grade,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = gColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMarksCard(loading: Boolean, emptyText: String = "Zatím žádné známky") {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (loading) "Načítám známky…" else emptyText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}
