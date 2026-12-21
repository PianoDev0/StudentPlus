package cz.jonas.bakaplus.ui.screens.homeworks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.ui.components.CardListSkeleton
import cz.jonas.bakaplus.ui.components.FastCard
import cz.jonas.bakaplus.ui.components.SubNavItem
import cz.jonas.bakaplus.ui.components.SubNavPillBar
import cz.jonas.bakaplus.ui.navigation.rememberStagedBeyondPageCount
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.UiHomework
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private data class GroupedHomeworks(
    val dnes: List<UiHomework>,
    val zitra: List<UiHomework>,
    val pozdeji: List<UiHomework>,
    val hotovo: List<UiHomework>
) {
    val isEmpty: Boolean get() = dnes.isEmpty() && zitra.isEmpty() && pozdeji.isEmpty() && hotovo.isEmpty()
}

@Composable
fun HomeworksPage(
    uiState: AppUiState,
    bottomPadding: PaddingValues,
    onToggleHomework: (UiHomework) -> Unit
) {
    val sem = LocalStudentColors.current
    var filterMode by remember { mutableIntStateOf(1) } // 0 = Vše, 1 = Čeká, 2 = Hotovo, 3 = Archiv
    var query by remember { mutableStateOf("") }
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 4 })
    val beyondCount = rememberStagedBeyondPageCount(3)
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { filterMode = it }
    }

    LaunchedEffect(uiState.pendingDeepLink) {
        val link = uiState.pendingDeepLink ?: return@LaunchedEffect
        if (link.targetTab == "homeworks") {
            filterMode = 1
            pagerState.animateScrollToPage(1)
            if (!link.targetSubject.isNullOrBlank()) query = link.targetSubject
        }
    }

    val subItems = remember {
        listOf(
            SubNavItem("all", "Vše", Icons.AutoMirrored.Rounded.FormatListBulleted),
            SubNavItem("pending", "Čeká", Icons.Rounded.Schedule),
            SubNavItem("done", "Hotovo", Icons.Rounded.CheckCircle),
            SubNavItem("history", "Archiv", Icons.Rounded.CalendarMonth)
        )
    }

    val activeGroupsByMode = remember(uiState.activeHomeworks, query) {
        val q = query.trim().lowercase()
        val dnes = mutableListOf<UiHomework>()
        val zitra = mutableListOf<UiHomework>()
        val pozdeji = mutableListOf<UiHomework>()
        val hotovo = mutableListOf<UiHomework>()

        for (hw in uiState.activeHomeworks) {
            if (q.isNotEmpty() && !hw.subject.lowercase().contains(q) && !hw.plainText.lowercase().contains(q)) {
                continue
            }
            if (hw.isDone) {
                hotovo.add(hw)
            } else {
                when (hw.deadlineDaysDelta) {
                    0L -> dnes.add(hw)
                    1L -> zitra.add(hw)
                    else -> pozdeji.add(hw)
                }
            }
        }
        arrayOf(
            GroupedHomeworks(dnes, zitra, pozdeji, hotovo),
            GroupedHomeworks(dnes, zitra, pozdeji, emptyList()),
            GroupedHomeworks(emptyList(), emptyList(), emptyList(), hotovo)
        )
    }

    val historyGroups = remember(uiState.historyHomeworks, query) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) uiState.historyHomeworks
        else uiState.historyHomeworks.filter {
            it.subject.lowercase().contains(q) || it.plainText.lowercase().contains(q)
        }
        filtered.groupBy { it.schoolYearTermLabel }.entries.toList()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Lehký vyhledávací pruh mimo Pager (nekreslí 4 instance TextFieldu uvnitř LazyColumn)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
                    .border(0.75.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(18.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Hledat v úkolech…",
                            fontSize = 14.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MiuixTheme.colorScheme.onSurface,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(sem.accentBlue),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Vymazat",
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { query = "" }
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = true,
                beyondViewportPageCount = beyondCount,
                key = { it },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { mode ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .overScrollVertical(),
                    overscrollEffect = null,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 4.dp,
                        bottom = bottomPadding.calculateBottomPadding() + 86.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (uiState.isLoading && uiState.activeHomeworks.isEmpty() && uiState.historyHomeworks.isEmpty()) {
                        item(key = "hw_skel", contentType = "hw_skel") {
                            CardListSkeleton(count = 5, cardHeight = 92.dp, bottomPadding = PaddingValues())
                        }
                    } else if (mode != 3) {
                        val groupedTasks = activeGroupsByMode[mode]
                        if (groupedTasks.isEmpty) {
                            item(key = "hw_empty_$mode", contentType = "hw_empty") {
                                FastCard(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (query.isNotBlank()) "Nenalezeny žádné úkoly"
                                            else if (mode == 1 || mode == 0) "Máš čistý stůl!"
                                            else "Žádné dokončené úkoly",
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                    }
                                }
                            }
                        } else {
                            if (groupedTasks.dnes.isNotEmpty()) {
                                item(key = "hdr_dnes", contentType = "hw_hdr") {
                                    HomeworkSectionHeader("Dnes", Icons.Rounded.Bolt, Color(0xFFF97316))
                                }
                                items(groupedTasks.dnes, key = { "dnes_${it.id}" }, contentType = { "hw_item" }) { hw ->
                                    HomeworkItemCard(hw = hw, dimDone = false, onToggle = onToggleHomework)
                                }
                            }
                            if (groupedTasks.zitra.isNotEmpty()) {
                                item(key = "hdr_zitra", contentType = "hw_hdr") {
                                    HomeworkSectionHeader("Zítra", Icons.Rounded.DateRange, sem.accentBlue)
                                }
                                items(groupedTasks.zitra, key = { "zitra_${it.id}" }, contentType = { "hw_item" }) { hw ->
                                    HomeworkItemCard(hw = hw, dimDone = false, onToggle = onToggleHomework)
                                }
                            }
                            if (groupedTasks.pozdeji.isNotEmpty()) {
                                item(key = "hdr_pozdeji", contentType = "hw_hdr") {
                                    HomeworkSectionHeader("Později", Icons.Rounded.Event, Color(0xFFA855F7))
                                }
                                items(groupedTasks.pozdeji, key = { "pozdeji_${it.id}" }, contentType = { "hw_item" }) { hw ->
                                    HomeworkItemCard(hw = hw, dimDone = false, onToggle = onToggleHomework)
                                }
                            }
                            if (groupedTasks.hotovo.isNotEmpty()) {
                                item(key = "hdr_hotovo", contentType = "hw_hdr") {
                                    HomeworkSectionHeader("Nedávno dokončené", Icons.Rounded.CheckCircle, sem.positive)
                                }
                                items(groupedTasks.hotovo, key = { "hotovo_${it.id}" }, contentType = { "hw_item" }) { hw ->
                                    HomeworkItemCard(hw = hw, dimDone = true, onToggle = onToggleHomework)
                                }
                            }
                        }
                    } else {
                        if (historyGroups.isEmpty()) {
                            item(key = "hw_hist_empty", contentType = "hw_empty") {
                                FastCard(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (query.isNotBlank()) "Nenalezeny žádné úkoly" else "Žádný archiv úkolů",
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                    }
                                }
                            }
                        } else {
                            historyGroups.forEach { (termLabel, tasks) ->
                                item(key = "hist_hdr_$termLabel", contentType = "hw_hdr") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            Modifier
                                                .weight(1f)
                                                .height(1.dp)
                                                .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.2f))
                                        )
                                        Text(
                                            text = termLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                        Box(
                                            Modifier
                                                .weight(1f)
                                                .height(1.dp)
                                                .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.2f))
                                        )
                                    }
                                }
                                items(tasks, key = { "hist_${it.id}" }, contentType = { "hw_item" }) { hw ->
                                    HomeworkItemCard(hw = hw, dimDone = true, isArchive = true, onToggle = {})
                                }
                            }
                        }
                    }
                }
            }
        }

        SubNavPillBar(
            items = subItems,
            selectedIndex = filterMode,
            onSelect = { target ->
                if (target != filterMode) {
                    filterMode = target
                    scope.launch { pagerState.springAnimateToPage(target) }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding.calculateBottomPadding() + 10.dp)
        )
    }
}

@Composable
private fun HomeworkSectionHeader(
    title: String,
    icon: ImageVector,
    tint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@Composable
private fun HomeworkItemCard(
    hw: UiHomework,
    dimDone: Boolean,
    isArchive: Boolean = false,
    onToggle: (UiHomework) -> Unit
) {
    val sem = LocalStudentColors.current
    FastCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (dimDone) Modifier.alpha(0.78f) else Modifier),
        onClick = if (!hw.isLocked && !isArchive) ({ onToggle(hw) }) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            val circleColor = when {
                hw.isDone -> sem.positive
                isArchive -> sem.danger
                else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
            }
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
                    .background(if (hw.isDone || isArchive) circleColor.copy(alpha = 0.16f) else Color.Transparent, CircleShape)
                    .border(2.dp, circleColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                when {
                    hw.isDone -> Text("✓", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = sem.positive)
                    isArchive -> Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = sem.danger,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = hw.subject.ifBlank { "Úkol" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (hw.isDone && !isArchive) TextDecoration.LineThrough else TextDecoration.None,
                        color = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    val dateText = if (isArchive) hw.formattedDate else hw.deadlineLabel
                    if (dateText.isNotBlank()) {
                        Text(
                            text = dateText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                isArchive -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                                hw.isDone -> sem.positive
                                hw.deadlineDaysDelta <= 0 -> sem.danger
                                hw.deadlineDaysDelta == 1L -> sem.warning
                                else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                            }
                        )
                    }
                }
                Text(
                    text = hw.plainText,
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
    }
}
