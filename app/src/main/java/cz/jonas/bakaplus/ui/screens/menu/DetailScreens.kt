package cz.jonas.bakaplus.ui.screens.menu

import android.app.DatePickerDialog
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoveToInbox
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.text.HtmlCompat
import cz.jonas.bakaplus.BuildConfig
import cz.jonas.bakaplus.data.model.CertificateTerm
import cz.jonas.bakaplus.data.model.StravaDayGroup
import cz.jonas.bakaplus.data.model.StravaMealItem
import cz.jonas.bakaplus.data.model.StravaMealStatus
import cz.jonas.bakaplus.data.repository.AppThemeMode
import cz.jonas.bakaplus.data.repository.ALL_BOTTOM_NAV_TAB_IDS
import cz.jonas.bakaplus.data.repository.DEFAULT_BOTTOM_NAV_ORDER
import cz.jonas.bakaplus.data.repository.MAX_BOTTOM_NAV_TABS
import cz.jonas.bakaplus.data.repository.MainTab
import cz.jonas.bakaplus.data.repository.REQUIRED_BOTTOM_NAV_TABS
import cz.jonas.bakaplus.data.repository.navTabLabel
import cz.jonas.bakaplus.system.DeviceSupport
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.system.findFragmentActivity
import cz.jonas.bakaplus.ui.components.CardListSkeleton
import cz.jonas.bakaplus.ui.components.FastCard
import cz.jonas.bakaplus.ui.screens.timetable.TabletWidgetEditorDialog
import cz.jonas.bakaplus.ui.components.HistorySkeleton
import cz.jonas.bakaplus.ui.components.LocalWindowLayout
import cz.jonas.bakaplus.ui.components.MeasuresSkeleton
import cz.jonas.bakaplus.ui.components.StravaSkeleton
import cz.jonas.bakaplus.ui.components.StudentSearchBar
import cz.jonas.bakaplus.ui.components.clearFocusOnTap
import cz.jonas.bakaplus.ui.components.SubNavItem
import cz.jonas.bakaplus.ui.components.SubNavPillBar
import cz.jonas.bakaplus.ui.components.SubjectIconBadge
import cz.jonas.bakaplus.ui.components.matchesSearch
import cz.jonas.bakaplus.ui.navigation.blockPagerHorizontalDrag
import cz.jonas.bakaplus.ui.navigation.rememberSyncedPagerController
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.DirectionsBus
import cz.jonas.bakaplus.ui.viewmodel.MenuSection
import cz.jonas.bakaplus.ui.screens.marks.CertificateDetailBottomSheet
import cz.jonas.bakaplus.ui.screens.marks.certificatesGroupedItems
import cz.jonas.bakaplus.ui.theme.LocalEnableBlur
import cz.jonas.bakaplus.ui.theme.LocalPageBackdrop
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.theme.LocalTopBarInset
import cz.jonas.bakaplus.ui.theme.rememberBlurBackdrop
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
import cz.jonas.bakaplus.ui.viewmodel.UiKomensMessage
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.window.WindowListPopup
import top.yukonga.miuix.kmp.blur.layerBackdrop
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.flow.distinctUntilChanged
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
private data class UiMeasureItem(
    val typeLabel: String,
    val isPraise: Boolean,
    val dateLabel: String,
    val cleanText: String
)

@Composable
fun MeasuresScreen(uiState: AppUiState, bottomPadding: PaddingValues) {
    val sem = LocalStudentColors.current
    val windowLayout = LocalWindowLayout.current
    val uiMeasures = remember(uiState.measures) {
        uiState.measures.map { m ->
            val label = m.typeLabel.ifBlank { m.title }.ifBlank { "Opatření" }
            val isPraise = m.typeId.trim().lowercase().startsWith("p") ||
                label.lowercase().contains("pochval")
            val parsedDate = m.date?.takeIf { it.isNotBlank() }?.let(::parseStravaDateSafe)
            val dateLabel = parsedDate?.let { "${it.dayOfMonth}. ${it.monthValue}. ${it.year}" }
                ?: m.date?.take(10).orEmpty()
            val cleaned = if (m.text.contains('<')) {
                HtmlCompat.fromHtml(m.text, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()
            } else {
                m.text.trim()
            }
            UiMeasureItem(
                typeLabel = label,
                isPraise = isPraise,
                dateLabel = dateLabel,
                cleanText = cleaned
            )
        }
    }

    val topBarInset = LocalTopBarInset.current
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
                bottom = bottomPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (uiMeasures.isEmpty()) {
                item(key = "measures_empty") {
                    if (uiState.isLoading) {
                        MeasuresSkeleton()
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(sem.accentBlue.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                                    .border(1.dp, sem.accentBlue.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = sem.accentBlue,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text("Žádná opatření", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "V systému se nenacházejí žádná výchovná opatření ani pochvaly.",
                                fontSize = 12.5.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                }
            } else {
                items(uiMeasures.size, key = { idx -> "m_${idx}_${uiMeasures[idx].dateLabel}_${uiMeasures[idx].typeLabel}" }) { idx ->
                    val item = uiMeasures[idx]
                    val cardBg = when {
                        item.isPraise && sem.isDark -> Color(0xFF141B29)
                        item.isPraise -> Color(0xFFEFF6FF)
                        sem.isDark -> Color(0xFF261418)
                        else -> Color(0xFFFEF2F2)
                    }
                    val cardBorder = if (item.isPraise) {
                        Color(0xFF3B82F6).copy(alpha = if (sem.isDark) 0.30f else 0.25f)
                    } else {
                        Color(0xFFEF4444).copy(alpha = if (sem.isDark) 0.30f else 0.25f)
                    }
                    val pillBg = if (item.isPraise) {
                        Color(0xFF3B82F6).copy(alpha = if (sem.isDark) 0.16f else 0.12f)
                    } else {
                        Color(0xFFEF4444).copy(alpha = if (sem.isDark) 0.16f else 0.12f)
                    }
                    val pillBorder = if (item.isPraise) {
                        Color(0xFF3B82F6).copy(alpha = 0.32f)
                    } else {
                        Color(0xFFEF4444).copy(alpha = 0.32f)
                    }
                    val accentText = if (item.isPraise) {
                        if (sem.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
                    } else {
                        if (sem.isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cardBg, RoundedCornerShape(14.dp))
                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(pillBg, RoundedCornerShape(7.dp))
                                    .border(0.8.dp, pillBorder, RoundedCornerShape(7.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (item.isPraise) Icons.Rounded.Star else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = accentText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = item.typeLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (item.dateLabel.isNotBlank()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarToday,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = item.dateLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                        }
                        if (item.cleanText.isNotBlank()) {
                            Text(
                                text = item.cleanText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (sem.isDark) Color(0xFFE4E4E7) else Color(0xFF27272A),
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseStravaDateSafe(raw: String): LocalDate? = runCatching {
    val clean = raw.trim()
    if (clean.contains(".")) {
        val parts = clean.split(".").map { it.trim() }
        if (parts.size >= 3) {
            return@runCatching LocalDate.of(parts[2].take(4).toInt(), parts[1].toInt(), parts[0].toInt())
        }
    }
    LocalDate.parse(clean.take(10))
}.getOrNull()

private fun formatHistoryDate(raw: String): String {
    val d = parseStravaDateSafe(raw) ?: return raw.take(10)
    return "${d.dayOfMonth}. ${d.monthValue}. ${d.year}"
}

private fun dayShortCz(d: LocalDate): String = when (d.dayOfWeek) {
    DayOfWeek.MONDAY -> "Po"
    DayOfWeek.TUESDAY -> "Út"
    DayOfWeek.WEDNESDAY -> "St"
    DayOfWeek.THURSDAY -> "Čt"
    DayOfWeek.FRIDAY -> "Pá"
    DayOfWeek.SATURDAY -> "So"
    DayOfWeek.SUNDAY -> "Ne"
    null -> ""
}

private fun mealKindMeta(meal: StravaMealItem): Pair<ImageVector, Color> {
    val d = meal.kind.lowercase()
    val n = meal.name.lowercase()
    return when {
        d.contains("polév") || n.contains("polév") -> Icons.Rounded.SoupKitchen to Color(0xFFF59E0B)
        d.contains("salát") || n.contains("salát") -> Icons.Rounded.Eco to Color(0xFF22C55E)
        d.contains("kompot") || n.contains("kompot") -> Icons.Rounded.Eco to Color(0xFFEC4899)
        d.contains("nápoj") || n.contains("nápoj") || d.contains("čaj") || n.contains("čaj") || d.contains("voda") ->
            Icons.Rounded.Coffee to Color(0xFF06B6D4)
        d.contains("sníd") || n.contains("sníd") -> Icons.Rounded.FreeBreakfast to Color(0xFFF97316)
        d.contains("svač") || n.contains("svač") || d.contains("přesníd") -> Icons.Rounded.LunchDining to Color(0xFFF43F5E)
        d.contains("večeř") || n.contains("večeř") -> Icons.Rounded.DinnerDining to Color(0xFFA855F7)
        else -> Icons.Rounded.Restaurant to Color(0xFF3B82F6)
    }
}

@Immutable
private data class UiStravaMeal(
    val raw: StravaMealItem,
    val veta: String,
    val status: StravaMealStatus,
    val ordered: Boolean,
    val staging: Boolean,
    val clickable: Boolean,
    val mealIcon: ImageVector,
    val mealTint: Color,
    val kindLabel: String,
    val priceLabel: String,
    val hasAllergenDetails: Boolean
)

@Immutable
private data class UiStravaDay(
    val datum: String,
    val dayShort: String,
    val dayNum: String,
    val isToday: Boolean,
    val isPast: Boolean,
    val meals: List<UiStravaMeal>
)

@Immutable
private data class UiStravaWeek(
    val rangeText: String,
    val days: List<UiStravaDay>
)

@Composable
fun StravaScreen(uiState: AppUiState, viewModel: AppViewModel, bottomPadding: PaddingValues) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val windowLayout = LocalWindowLayout.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val pickerState = rememberLazyListState()
    var canteenQuery by remember { mutableStateOf("") }
    var cislo by remember(uiState.stravaSummary.cislo) { mutableStateOf(uiState.stravaSummary.cislo) }
    var jmeno by remember(uiState.stravaSummary.jmeno) { mutableStateOf(uiState.stravaSummary.jmeno) }
    var heslo by remember { mutableStateOf("") }
    var showConnectForm by remember { mutableStateOf(false) }
    var confirmUnlink by remember { mutableStateOf(false) }
    var expandedAllergenVeta by remember { mutableStateOf<String?>(null) }
    var activeDayDatum by remember { mutableStateOf("") }
    var programmaticScrollActive by remember { mutableStateOf(false) }
    var lastScrolledDataRef by remember { mutableStateOf<Any?>(null) }

    val activeAccount = uiState.linkedAccounts.firstOrNull { it.id == uiState.activeAccountId }
    val isEdupage = activeAccount?.provider == "edupage"
    val data = uiState.stravaData

    LaunchedEffect(uiState.activeAccountId, uiState.stravaSummary.isLinked, isEdupage) {
        viewModel.loadStravaCanteens()
        if (uiState.stravaData == null && (uiState.stravaSummary.isLinked || isEdupage)) {
            viewModel.loadStravaMenu()
        }
    }
    val filteredCanteens = remember(uiState.stravaCanteens, canteenQuery) {
        if (canteenQuery.trim().length < 2) emptyList()
        else uiState.stravaCanteens.filter {
            matchesSearch(canteenQuery, it.id, it.name, it.city, it.street)
        }.take(20)
    }

    val today = remember { LocalDate.now() }

    // Precompute all dates, meal statuses, icons, prices, and week groupings once (zero work during scroll!)
    val stravaUi = remember(data, uiState.stravaChanges, uiState.stravaStagingVeta, uiState.stravaLoading, activeAccount?.provider) {
        val rawDays = data?.days.orEmpty()
        val parsedDays = rawDays.map { day ->
            val d = parseStravaDateSafe(day.datum)
            val isToday = d == today
            val isPast = d != null && d.isBefore(today)
            val meals = day.meals.map { meal ->
                val effectivePocet = uiState.stravaChanges[meal.veta] ?: meal.orderedCount
                val status = viewModel.getStravaMealStatus(meal, effectivePocet)
                val (icon, tint) = mealKindMeta(meal)
                UiStravaMeal(
                    raw = meal,
                    veta = meal.veta,
                    status = status,
                    ordered = effectivePocet > 0,
                    staging = uiState.stravaStagingVeta == meal.veta,
                    clickable = status == StravaMealStatus.ORDERABLE && !isPast && !uiState.stravaLoading,
                    mealIcon = icon,
                    mealTint = tint,
                    kindLabel = meal.kind.ifBlank { "Oběd" },
                    priceLabel = if (meal.price > 0.0) "${meal.price.roundToInt()} Kč" else "",
                    hasAllergenDetails = meal.allergenDetails.isNotEmpty()
                )
            }
            Triple(
                d,
                UiStravaDay(
                    datum = day.datum,
                    dayShort = d?.let(::dayShortCz) ?: day.displayTitle.take(2),
                    dayNum = d?.dayOfMonth?.toString() ?: day.datum.substringBefore("."),
                    isToday = isToday,
                    isPast = isPast,
                    meals = meals
                ),
                day
            )
        }

        val wf = WeekFields.ISO
        val weeks = if (parsedDays.isEmpty()) {
            emptyList()
        } else {
            parsedDays.groupBy { (d, _, _) ->
                if (d != null) "${d.get(wf.weekBasedYear())}-W${d.get(wf.weekOfWeekBasedYear())}" else "other"
            }.values.map { group ->
                val firstD = group.first().first
                val lastD = group.last().first
                val rangeText = if (firstD != null && lastD != null) {
                    "${firstD.dayOfMonth}. ${firstD.monthValue}. – ${lastD.dayOfMonth}. ${lastD.monthValue}."
                } else "${group.first().second.datum} – ${group.last().second.datum}"
                UiStravaWeek(rangeText = rangeText, days = group.map { it.second })
            }
        }

        val dayToLazy = mutableMapOf<String, Int>()
        val lazyToDay = mutableMapOf<Int, String>()
        var idx = 0
        if (activeAccount?.provider == "edupage" && data?.linked == true) idx++ // source switcher
        idx++ // canteen header
        if (data?.hasKonto != false) idx++ // konto card
        weeks.forEach { w ->
            if (w.days.isNotEmpty()) {
                lazyToDay[idx] = w.days.first().datum
            }
            idx++ // week divider
            w.days.forEach { day ->
                dayToLazy[day.datum] = idx
                lazyToDay[idx] = day.datum
                idx++
            }
        }

        val uiDays = parsedDays.map { it.second }
        val datumToPicker = uiDays.mapIndexed { i, day -> day.datum to i }.toMap()
        Triple(uiDays, weeks, Triple(dayToLazy, lazyToDay, datumToPicker))
    }

    val uiDays = stravaUi.first
    val uiWeeks = stravaUi.second
    val dayLazyIndexMap = stravaUi.third.first
    val lazyIndexToDatum = stravaUi.third.second
    val datumToPickerIdx = stravaUi.third.third

    LaunchedEffect(data) {
        if (data != null && uiDays.isNotEmpty() && lastScrolledDataRef == null) {
            lastScrolledDataRef = data
            val targetDay = uiDays.firstOrNull { !it.isPast } ?: uiDays.last()
            activeDayDatum = targetDay.datum
            // Stay at the header only on initial open; never reset scroll position after saving changes.
            listState.scrollToItem(0)
            val pickerIdx = datumToPickerIdx[targetDay.datum]
            if (pickerIdx != null) {
                pickerState.scrollToItem((pickerIdx - 1).coerceAtLeast(0))
            }
        }
    }

    val density = LocalDensity.current
    val pickerTileWidthPx = remember(density) { with(density) { 54.dp.toPx() }.toInt() }

    // Track visible day in the top day-picker bar without blocking animations during fast scroll
    LaunchedEffect(listState, lazyIndexToDatum) {
        if (lazyIndexToDatum.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val threshold = info.viewportStartOffset + 96
            val candidate = info.visibleItemsInfo.firstOrNull { item ->
                lazyIndexToDatum.containsKey(item.index) && (item.offset + item.size) > threshold
            } ?: info.visibleItemsInfo.firstOrNull { lazyIndexToDatum.containsKey(it.index) }
            candidate?.index ?: listState.firstVisibleItemIndex
        }
            .distinctUntilChanged()
            .collect { targetIdx ->
                if (programmaticScrollActive) return@collect
                val datum = lazyIndexToDatum[targetIdx]
                    ?: lazyIndexToDatum.entries.firstOrNull { it.key >= targetIdx }?.value
                    ?: return@collect
                if (activeDayDatum != datum) {
                    activeDayDatum = datum
                }
            }
    }

    // Smoothly center the active day tile (cancels any stale animation automatically when activeDayDatum changes)
    LaunchedEffect(activeDayDatum, datumToPickerIdx) {
        val pIdx = datumToPickerIdx[activeDayDatum] ?: return@LaunchedEffect
        val viewportW = pickerState.layoutInfo.viewportSize.width
        val centerOffsetPx = if (viewportW > 0) ((viewportW - pickerTileWidthPx) / 2).coerceAtLeast(0) else 0
        pickerState.animateScrollToItem(index = pIdx, scrollOffset = -centerOffsetPx)
    }

    val liveKonto = remember(data, uiState.stravaChanges) {
        if (data == null) 0.0
        else {
            var k = data.credit
            data.days.forEach { day ->
                day.meals.forEach { meal ->
                    val eff = uiState.stravaChanges[meal.veta]
                    if (eff != null && eff != meal.orderedCount) {
                        k -= (eff - meal.orderedCount) * meal.price
                    }
                }
            }
            k
        }
    }

    val canAutoLoad = uiState.stravaSummary.isLinked || isEdupage
    val isMenuLoading = uiState.stravaLoading && data == null && !showConnectForm && canAutoLoad
    val needsConnect = showConnectForm || (data == null && !isMenuLoading) || (data != null && !data.linked && !data.available)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (windowLayout.isExpandedWidth) Alignment.TopCenter else Alignment.TopStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (windowLayout.isExpandedWidth) Modifier.widthIn(max = 760.dp) else Modifier)
        ) {
        val topBarInset = LocalTopBarInset.current
        if (isMenuLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, end = 12.dp, top = topBarInset + 8.dp, bottom = bottomPadding.calculateBottomPadding() + 16.dp)
            ) {
                StravaSkeleton()
            }
        } else if (needsConnect) {
            val isDark = sem.isDark
            val primaryBg = MiuixTheme.colorScheme.onSurface
            val primaryFg = if (isDark) Color.Black else Color.White
            val subtleDivider = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
            val canSubmit = !uiState.stravaLoading && cislo.isNotBlank() && jmeno.isNotBlank() && heslo.isNotBlank()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .overScrollVertical(),
                overscrollEffect = null,
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = topBarInset + 18.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (showConnectForm && data?.available == true) {
                    item {
                        Text(
                            text = "← Zpět na EduPage jídelnu",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showConnectForm = false }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                }
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restaurant,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Připojit Strava.cz",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isEdupage && data?.available == false) {
                                        "Škola nepoužívá EduPage jídelnu."
                                    } else {
                                        "Přihlas se údaji z jídelny."
                                    },
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.6.dp)
                                .background(subtleDivider)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudentSearchBar(
                                query = canteenQuery,
                                onQueryChange = { canteenQuery = it },
                                placeholder = "Najít jídelnu podle města nebo ID…"
                            )
                            if (filteredCanteens.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MiuixTheme.colorScheme.surfaceContainer)
                                        .border(0.75.dp, subtleDivider, RoundedCornerShape(12.dp))
                                ) {
                                    filteredCanteens.forEachIndexed { idx, c ->
                                        if (idx > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(0.6.dp)
                                                    .background(subtleDivider)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    haptic("tick")
                                                    cislo = c.id
                                                    canteenQuery = ""
                                                }
                                                .padding(horizontal = 13.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = c.name,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MiuixTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val loc = listOf(c.street, c.city).filter { it.isNotBlank() }.joinToString(", ")
                                            Text(
                                                text = "${if (loc.isNotBlank()) "$loc • " else ""}ID ${c.id}",
                                                fontSize = 11.5.sp,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextField(
                                value = cislo,
                                onValueChange = { cislo = it },
                                label = "ID jídelny",
                                modifier = Modifier.weight(1f)
                            )
                            TextField(
                                value = jmeno,
                                onValueChange = { jmeno = it },
                                label = "Uživatel",
                                modifier = Modifier.weight(1.7f)
                            )
                        }

                        TextField(
                            value = heslo,
                            onValueChange = { heslo = it },
                            label = "Heslo",
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(2.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (canSubmit) primaryBg else primaryBg.copy(alpha = 0.25f))
                                .clickable(enabled = !uiState.stravaLoading) {
                                    haptic("tick")
                                    viewModel.connectStrava(cislo, jmeno, heslo)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (uiState.stravaLoading) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        size = 16.dp,
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Připojuji…",
                                        color = primaryFg,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                            } else {
                                Text(
                                    text = "Připojit účet",
                                    color = if (canSubmit) primaryFg else primaryFg.copy(alpha = 0.65f),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        if (isEdupage) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MiuixTheme.colorScheme.surfaceContainer)
                                    .border(0.75.dp, subtleDivider, RoundedCornerShape(12.dp))
                                    .clickable(enabled = !uiState.stravaLoading) {
                                        haptic("tick")
                                        showConnectForm = false
                                        viewModel.loadStravaMenu(preferEdupage = true)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Načíst jídelnu z EduPage",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        } else if (data != null) {
            Column(modifier = Modifier.fillMaxSize().padding(top = topBarInset)) {
                // Top scrollable day picker (1:1 with StravaView.svelte)
                if (uiDays.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
                            .background(if (sem.isDark) Color(0xFF121216) else Color.White, RoundedCornerShape(14.dp))
                            .border(1.dp, if (sem.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                            .padding(7.dp)
                    ) {
                        LazyRow(
                            state = pickerState,
                            modifier = Modifier.fillMaxWidth().blockPagerHorizontalDrag().overScrollHorizontal(),
                            overscrollEffect = null,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(uiDays, key = { _, d -> d.datum }, contentType = { _, _ -> "strava_picker_day" }) { idx, day ->
                                val isToday = day.isToday
                                val isPast = day.isPast
                                val isActive = activeDayDatum == day.datum
                                val tileBg = when {
                                    isToday && isActive -> sem.accentBlue
                                    isToday -> sem.accentBlue.copy(alpha = 0.80f)
                                    isActive -> if (sem.isDark) sem.accentBlue.copy(alpha = 0.22f) else Color(0xFFDBEAFE)
                                    else -> if (sem.isDark) MiuixTheme.colorScheme.surfaceContainerHigh else Color(0xFFF8FAFC)
                                }
                                val tileBorder = when {
                                    isToday -> sem.accentBlue
                                    isActive -> sem.accentBlue.copy(alpha = 0.65f)
                                    else -> if (sem.isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFE2E8F0)
                                }
                                Column(
                                    modifier = Modifier
                                        .width(54.dp)
                                        .height(60.dp)
                                        .alpha(if (isPast && !isActive && !isToday) 0.42f else 1f)
                                        .background(tileBg, RoundedCornerShape(10.dp))
                                        .border(if (isActive) 1.5.dp else 1.dp, tileBorder, RoundedCornerShape(10.dp))
                                        .clickable {
                                            haptic("tick")
                                            activeDayDatum = day.datum
                                            val tIdx = dayLazyIndexMap[day.datum]
                                            if (tIdx != null) {
                                                scope.launch {
                                                    programmaticScrollActive = true
                                                    try {
                                                        listState.animateScrollToItem(tIdx)
                                                    } finally {
                                                        programmaticScrollActive = false
                                                    }
                                                }
                                            }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = day.dayShort,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isToday -> Color.White.copy(alpha = 0.9f)
                                            isActive -> if (sem.isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
                                            else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        }
                                    )
                                    Text(
                                        text = day.dayNum,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black,
                                        color = when {
                                            isToday -> Color.White
                                            isActive -> if (sem.isDark) Color.White else Color(0xFF1E3A8A)
                                            else -> MiuixTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth().overScrollVertical(),
                    overscrollEffect = null,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 4.dp,
                        bottom = bottomPadding.calculateBottomPadding() + if (uiState.stravaChanges.isNotEmpty()) 84.dp else 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeAccount?.provider == "edupage" && data.linked) {
                        item(key = "strava_source_switch") {
                            Row(
                                modifier = Modifier
                                    .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("edupage" to "EduPage", "strava" to "Strava.cz").forEach { (src, label) ->
                                    val sel = data.source == src
                                    Box(
                                        modifier = Modifier
                                            .background(if (sel) sem.accentBlue else Color.Transparent, RoundedCornerShape(9.dp))
                                            .clickable {
                                                if (src == "strava" && !uiState.stravaSummary.isLinked) showConnectForm = true
                                                else viewModel.loadStravaMenu(preferEdupage = src == "edupage")
                                            }
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Black, color = if (sel) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                    }
                                }
                            }
                        }
                    }

                    // Canteen header
                    item(key = "strava_header") {
                        FastCard(Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .background(sem.accentBlue.copy(alpha = 0.16f), RoundedCornerShape(13.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = sem.accentBlue, modifier = Modifier.size(22.dp))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = data.canteenName.ifBlank { if (data.source == "edupage") "EduPage jídelna" else "Školní jídelna" },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = buildString {
                                        append(data.userName.ifBlank { uiState.stravaSummary.jmeno.ifBlank { "Uživatel" } })
                                        if (data.source != "edupage") {
                                            val num = data.canteenNumber.ifBlank { uiState.stravaSummary.cislo }
                                            if (num.isNotBlank()) append(" • Číslo $num")
                                        }
                                    }
                                    Text(sub, fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
                                }
                                if (data.source == "edupage" && !uiState.stravaSummary.isLinked) {
                                    Surface(
                                        modifier = Modifier.clickable { showConnectForm = true },
                                        shape = RoundedCornerShape(9.dp),
                                        color = MiuixTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text("Strava.cz", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                } else if (data.source != "edupage") {
                                    if (confirmUnlink) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                modifier = Modifier.clickable {
                                                    confirmUnlink = false
                                                    viewModel.unlinkStrava()
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = sem.danger.copy(alpha = 0.2f)
                                            ) {
                                                Text("Odpojit?", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = sem.danger, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                                            }
                                            Surface(
                                                modifier = Modifier.clickable { confirmUnlink = false },
                                                shape = RoundedCornerShape(8.dp),
                                                color = MiuixTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                Text("Zrušit", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                                            }
                                        }
                                    } else {
                                        Surface(
                                            modifier = Modifier.clickable { confirmUnlink = true },
                                            shape = RoundedCornerShape(8.dp),
                                            color = sem.danger.copy(alpha = 0.14f)
                                        ) {
                                            Text("Odpojit", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = sem.danger, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Karta Konto
                    if (data.hasKonto) {
                        item(key = "strava_konto") {
                            FastCard(Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Konto", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                    Text(
                                        text = "${String.format(Locale.US, "%.2f", liveKonto).replace('.', ',')} Kč",
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (sem.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
                                    )
                                }
                            }
                        }
                    }

                    if (data.days.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp), contentAlignment = Alignment.Center) {
                                Text("Žádný jídelníček k zobrazení", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            }
                        }
                    } else {
                        uiWeeks.forEachIndexed { wIdx, week ->
                            item(key = "strava_week_$wIdx", contentType = "strava_week") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(Modifier.weight(1f).height(1.dp).background(MiuixTheme.colorScheme.outline.copy(alpha = 0.22f)))
                                    Text(week.rangeText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                    Box(Modifier.weight(1f).height(1.dp).background(MiuixTheme.colorScheme.outline.copy(alpha = 0.22f)))
                                }
                            }

                            items(week.days, key = { it.datum }, contentType = { "strava_day" }) { day ->
                                val isToday = day.isToday
                                val isPast = day.isPast
                                val rawDayMeals = remember(day.meals) { day.meals.map { it.raw } }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (isPast) 0.52f else 1f),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    // Left day circle (1:1 with StravaView.svelte)
                                    Box(modifier = Modifier.padding(top = 4.dp).size(44.dp)) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    if (isToday) sem.accentBlue.copy(alpha = 0.2f) else MiuixTheme.colorScheme.surfaceContainer,
                                                    CircleShape
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isToday) sem.accentBlue.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.1f),
                                                    CircleShape
                                                ),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = day.dayShort,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isToday) Color(0xFF60A5FA) else MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                            Text(
                                                text = day.dayNum,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black,
                                                color = if (isToday) Color(0xFF60A5FA) else MiuixTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (isToday) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(10.dp)
                                                    .background(sem.accentBlue, CircleShape)
                                                    .border(2.dp, if (sem.isDark) Color.Black else Color.White, CircleShape)
                                            )
                                        }
                                    }

                                    // Meal cards for the selected day
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        day.meals.forEach { uiMeal ->
                                            val meal = uiMeal.raw
                                            val status = uiMeal.status
                                            val ordered = uiMeal.ordered
                                            val staging = uiMeal.staging
                                            val mealIcon = uiMeal.mealIcon
                                            val mealTint = uiMeal.mealTint
                                            val showAllergens = expandedAllergenVeta == uiMeal.veta

                                            if (status == StravaMealStatus.HOLIDAY) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(13.dp))
                                                        .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(13.dp))
                                                        .padding(14.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(meal.name, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                                }
                                            } else {
                                                val tileBg = if (ordered) {
                                                    if (sem.isDark) sem.accentBlue.copy(alpha = 0.12f) else Color(0xFFEFF6FF)
                                                } else {
                                                    MiuixTheme.colorScheme.surfaceContainer
                                                }
                                                val tileBorder = if (ordered) sem.accentBlue.copy(alpha = 0.5f)
                                                else if (sem.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.07f)

                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .alpha(if (status == StravaMealStatus.LOCKED) 0.52f else 1f)
                                                        .clip(RoundedCornerShape(13.dp))
                                                        .background(tileBg)
                                                        .border(1.dp, tileBorder, RoundedCornerShape(13.dp))
                                                        .clickable(enabled = uiMeal.clickable) {
                                                            haptic("tick")
                                                            viewModel.toggleStravaMeal(meal, rawDayMeals)
                                                        }
                                                        .padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        if (status == StravaMealStatus.ORDERABLE || status == StravaMealStatus.LOCKED) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .padding(top = 2.dp)
                                                                    .size(20.dp)
                                                                    .background(if (ordered) sem.accentBlue else Color.White.copy(alpha = 0.06f), CircleShape)
                                                                    .border(
                                                                        1.2.dp,
                                                                        if (ordered) sem.accentBlue else MiuixTheme.colorScheme.outline.copy(alpha = 0.35f),
                                                                        CircleShape
                                                                    ),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                if (staging) {
                                                                    CircularProgressIndicator(size = 11.dp)
                                                                } else if (ordered) {
                                                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                                }
                                                            }
                                                        }
                                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(20.dp)
                                                                            .background(mealTint.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                                                                            .border(0.8.dp, mealTint.copy(alpha = 0.25f), RoundedCornerShape(6.dp)),
                                                                        contentAlignment = Alignment.Center
                                                                    ) {
                                                                        Icon(mealIcon, contentDescription = null, tint = mealTint, modifier = Modifier.size(12.dp))
                                                                    }
                                                                    Text(
                                                                        text = uiMeal.kindLabel,
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    if (meal.allergens.isNotBlank()) {
                                                                        Text(
                                                                            text = meal.allergens,
                                                                            fontSize = 10.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                                            modifier = Modifier
                                                                                .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(5.dp))
                                                                                .clickable(enabled = uiMeal.hasAllergenDetails) {
                                                                                    haptic("tick")
                                                                                    expandedAllergenVeta = if (showAllergens) null else uiMeal.veta
                                                                                }
                                                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                                                        )
                                                                    }
                                                                }
                                                                if (uiMeal.priceLabel.isNotEmpty()) {
                                                                    Text(
                                                                        text = uiMeal.priceLabel,
                                                                        fontSize = 11.5.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = if (ordered) Color(0xFF60A5FA) else MiuixTheme.colorScheme.onSurfaceVariantSummary
                                                                    )
                                                                }
                                                            }
                                                            Text(meal.name, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                                            if (meal.description.isNotBlank()) {
                                                                Text(meal.description, fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                                            }
                                                            if (showAllergens && uiMeal.hasAllergenDetails) {
                                                                Column(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .padding(top = 4.dp)
                                                                        .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                                                        .padding(8.dp),
                                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                                ) {
                                                                    meal.allergenDetails.forEach { (code, name) ->
                                                                        Text(
                                                                            text = if (code.isNotBlank() && name.isNotBlank()) "$code: $name" else name.ifBlank { code },
                                                                            fontSize = 10.5.sp,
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
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.stravaChanges.isNotEmpty()) {
            val floatingBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainerHigh else Color.White
            val floatingBorder = if (sem.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
            val kontoColor = if (liveKonto < 0.0) sem.danger else MiuixTheme.colorScheme.onSurface
            val kontoFormatted = String.format(Locale.US, "%.2f Kč", liveKonto).replace(".", ",")
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = bottomPadding.calculateBottomPadding() + 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(floatingBg, RoundedCornerShape(18.dp))
                    .border(1.dp, floatingBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Konto potom (${uiState.stravaChanges.size})",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1
                    )
                    Text(
                        text = kontoFormatted,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = kontoColor,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                            RoundedCornerShape(11.dp)
                        )
                        .clickable(enabled = !uiState.stravaSaving) {
                            haptic("tick")
                            viewModel.clearStravaChanges()
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Zrušit",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (uiState.stravaSaving) sem.accentBlue.copy(alpha = 0.6f) else sem.accentBlue,
                            RoundedCornerShape(11.dp)
                        )
                        .clickable(enabled = !uiState.stravaSaving) {
                            haptic("confirm")
                            viewModel.saveStravaChanges()
                        }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (uiState.stravaSaving) "Ukládám…" else "Uložit",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
        }
    }
}

@Composable
fun HistoryScreen(uiState: AppUiState, viewModel: AppViewModel, bottomPadding: PaddingValues) {
    val sem = LocalStudentColors.current
    var query by remember { mutableStateOf("") }
    var expandedSubject by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (uiState.historySubjects.isEmpty() && !uiState.historyLoading) viewModel.loadHistory()
    }

    val filtered = remember(uiState.historySubjects, query) {
        if (query.isBlank()) uiState.historySubjects
        else uiState.historySubjects.filter { g ->
            matchesSearch(query, g.subject) || g.entries.any { matchesSearch(query, it.theme) }
        }
    }

    val topBarInset = LocalTopBarInset.current
    val windowLayout = LocalWindowLayout.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (windowLayout.isExpandedWidth) Alignment.TopCenter else Alignment.TopStart
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(if (windowLayout.isExpandedWidth) Modifier.widthIn(max = 760.dp) else Modifier)
            .clearFocusOnTap()
            .overScrollVertical(),
        overscrollEffect = null,
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = topBarInset + 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "history_search") {
            StudentSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Hledat předmět nebo téma…"
            )
        }

        if (uiState.historyLoading && uiState.historySubjects.isEmpty()) {
            item { HistorySkeleton() }
        } else if (filtered.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (query.isNotBlank()) "Nic neodpovídá hledání" else "Žádné záznamy učiva",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            }
        } else {
            items(filtered, key = { it.subject }, contentType = { "history_subject" }) { group ->
                val expanded = expandedSubject == group.subject || query.isNotBlank()
                val count = group.entries.size
                val plural = when {
                    count == 1 -> "1 hodina"
                    count in 2..4 -> "$count hodiny"
                    else -> "$count hodin"
                }
                FastCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        expandedSubject = if (expandedSubject == group.subject) null else group.subject
                    }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SubjectIconBadge(subjectName = group.subject, size = 38.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(group.subject, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(plural, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = sem.accentBlue.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    "$count",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sem.accentBlue,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (expanded) {
                            group.entries.forEach { entry ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (entry.date.isNotBlank()) {
                                        Text(
                                            formatHistoryDate(entry.date),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = sem.accentBlue
                                        )
                                    }
                                    Text(
                                        entry.theme.ifBlank { "Bez tématu" },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MiuixTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (uiState.historyLoading) {
                item(key = "history_streaming_more") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(size = 14.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Načítám další předměty…",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
            }
        }
    }
    }
}

private fun czechDayShort(dow: DayOfWeek?): String = when (dow) {
    DayOfWeek.MONDAY -> "Po"
    DayOfWeek.TUESDAY -> "Út"
    DayOfWeek.WEDNESDAY -> "St"
    DayOfWeek.THURSDAY -> "Čt"
    DayOfWeek.FRIDAY -> "Pá"
    DayOfWeek.SATURDAY -> "So"
    DayOfWeek.SUNDAY -> "Ne"
    null -> ""
}

private fun formatCzechExcuseDate(raw: String?, withWeekday: Boolean = true, withYear: Boolean = true): String {
    val clean = raw?.trim().orEmpty()
    if (clean.isEmpty()) return "—"
    val parsed = runCatching { LocalDate.parse(clean.take(10)) }.getOrNull() ?: return clean.take(10)
    val prefix = if (withWeekday) "${czechDayShort(parsed.dayOfWeek)} " else ""
    return if (withYear) "$prefix${parsed.dayOfMonth}. ${parsed.monthValue}. ${parsed.year}"
    else "$prefix${parsed.dayOfMonth}. ${parsed.monthValue}."
}

private fun extractTimeHm(raw: String?): String? {
    val s = raw?.trim().orEmpty()
    val tIdx = s.indexOf('T')
    if (tIdx < 0 || s.length < tIdx + 6) return null
    val hm = s.substring(tIdx + 1, tIdx + 6)
    return if (hm.matches(Regex("\\d{2}:\\d{2}"))) hm else null
}

private fun isWholeDayExcuseRange(rawFrom: String?, rawTo: String?): Boolean {
    val tFrom = extractTimeHm(rawFrom)
    val tTo = extractTimeHm(rawTo)
    if (tFrom == null && tTo == null) return true
    val start = tFrom ?: "00:00"
    val end = tTo ?: "23:59"
    return start == "00:00" && (end == "00:00" || end == "23:59")
}

private fun excuseDurationLabel(from: LocalDate, to: LocalDate): String {
    val days = (ChronoUnit.DAYS.between(from, to) + 1).coerceAtLeast(1)
    return when {
        days == 1L -> "1 den"
        days in 2L..4L -> "$days dny"
        else -> "$days dní"
    }
}

private fun defaultLessonTimes(hour: Int): Pair<String, String> = when (hour) {
    0 -> "07:10" to "07:55"
    1 -> "08:00" to "08:45"
    2 -> "08:55" to "09:40"
    3 -> "10:00" to "10:45"
    4 -> "10:55" to "11:40"
    5 -> "11:50" to "12:35"
    6 -> "12:45" to "13:30"
    7 -> "13:40" to "14:25"
    8 -> "14:35" to "15:20"
    9 -> "15:30" to "16:15"
    10 -> "16:20" to "17:05"
    else -> {
        val h = (7 + hour).coerceAtMost(23).toString().padStart(2, '0')
        "$h:00" to "$h:45"
    }
}

private fun resolveExcuseLessonTimes(
    timetableDays: List<cz.jonas.bakaplus.data.model.TimetableDay>,
    dateIso: String,
    hour: Int
): Pair<String, String> {
    val dayMatch = timetableDays.firstOrNull { it.date?.take(10) == dateIso }
        ?.hours?.firstOrNull { it.hour == hour || it.caption == hour.toString() }
    if (dayMatch != null && dayMatch.beginTime.isNotBlank() && dayMatch.endTime.isNotBlank()) {
        return dayMatch.beginTime.take(5) to dayMatch.endTime.take(5)
    }
    val anyMatch = timetableDays.asSequence()
        .flatMap { it.hours.asSequence() }
        .firstOrNull { (it.hour == hour || it.caption == hour.toString()) && it.beginTime.isNotBlank() && it.endTime.isNotBlank() }
    if (anyMatch != null) return anyMatch.beginTime.take(5) to anyMatch.endTime.take(5)
    return defaultLessonTimes(hour)
}

private fun padHhMm(raw: String): String {
    val parts = raw.trim().split(":")
    val h = parts.getOrNull(0)?.padStart(2, '0')?.take(2) ?: "08"
    val m = parts.getOrNull(1)?.padStart(2, '0')?.take(2) ?: "00"
    return "$h:$m"
}

private fun normalizeExcusePlainText(raw: String): String {
    if (raw.isBlank()) return ""
    return if (raw.contains('<') && raw.contains('>')) {
        HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()
    } else raw.trim()
}

private data class ExcuseRecipientOption(
    val code: String,
    val recipientType: String,
    val displayName: String,
    val isDefault: Boolean
)

class OmluvenkyTabState(today: LocalDate) {
    var wholeDayMode by mutableStateOf(true)
    var dateFrom by mutableStateOf(today)
    var dateTo by mutableStateOf(today)
    var singleDate by mutableStateOf(today)
    var hourFrom by mutableIntStateOf(1)
    var hourTo by mutableIntStateOf(1)
    var reason by mutableStateOf("")
    var selectedRecipientKey by mutableStateOf<String?>(null)
    var recipientDropdownOpen by mutableStateOf(false)
    var hourFromDropdownOpen by mutableStateOf(false)
    var hourToDropdownOpen by mutableStateOf(false)
}

@Composable
fun rememberOmluvenkyTabState(): OmluvenkyTabState {
    val today = remember { LocalDate.now() }
    return remember { OmluvenkyTabState(today) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OmluvenkySubTabPage(
    activeTab: Int,
    state: OmluvenkyTabState,
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    onSelectSubTab: (Int) -> Unit
) {
    val sem = LocalStudentColors.current
    val context = LocalContext.current
    val haptic = LocalHaptic.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }

    val excuseType = remember(uiState.komensMessageTypes) {
        uiState.komensMessageTypes.firstOrNull { mt ->
            val eff = mt.effectiveCode().uppercase()
            val ab = mt.abbreviation.uppercase()
            val cd = mt.code.uppercase()
            val nm = mt.name.lowercase()
            eff.contains("OMLUV") || ab.contains("OMLUV") || cd.contains("OMLUV") || nm.contains("omluv")
        }
    }

    val recipientOptions = remember(excuseType) {
        if (excuseType == null) return@remember emptyList()
        val recTypes = excuseType.recipientsTypes
        val preferredGroup =
            recTypes.firstOrNull { it.code == "U" && it.recipients.isNotEmpty() }
                ?: recTypes.firstOrNull { it.recipients.isNotEmpty() }
        val collected = LinkedHashMap<String, ExcuseRecipientOption>()
        fun addGroup(typeCode: String, list: List<cz.jonas.bakaplus.data.model.KomensRecipientRaw>) {
            val fallbackType = typeCode.ifBlank { "U" }
            list.forEach { rec ->
                val code = rec.code.ifBlank { rec.id }
                val name = rec.displayName.ifBlank { rec.name }.ifBlank { rec.abbrev }
                if (code.isNotBlank() && name.isNotBlank() && !collected.containsKey(code)) {
                    collected[code] = ExcuseRecipientOption(
                        code = code,
                        recipientType = rec.type.ifBlank { fallbackType },
                        displayName = name,
                        isDefault = rec.isDefault
                    )
                }
            }
        }
        if (preferredGroup != null) {
            addGroup(preferredGroup.code, preferredGroup.recipients)
        }
        excuseType.recipientsTypes.forEach { rt -> addGroup(rt.code, rt.recipients) }
        addGroup("U", excuseType.recipientsUpper)
        addGroup("U", excuseType.recipients)
        collected.values.sortedWith(
            compareByDescending<ExcuseRecipientOption> { it.isDefault }
                .thenBy { it.displayName.lowercase(Locale("cs", "CZ")) }
        )
    }

    val selectedRecipient = remember(recipientOptions, state.selectedRecipientKey) {
        recipientOptions.firstOrNull { it.code == state.selectedRecipientKey }
            ?: recipientOptions.firstOrNull { it.isDefault }
            ?: recipientOptions.firstOrNull()
    }

    val unsolvedDays = remember(uiState.absence) {
        uiState.absence?.absences.orEmpty()
            .filter { it.unsolved > 0 && !it.date.isNullOrBlank() }
            .sortedByDescending { it.date.orEmpty() }
    }

    val sentExcuses = remember(uiState.sentMessages) {
        uiState.sentMessages.filter { msg ->
            msg.raw.type.uppercase().contains("OMLUV") ||
                msg.raw.subject.uppercase().contains("OMLUV")
        }
    }

    val allAbsenceDays = remember(uiState.absence) {
        uiState.absence?.absences.orEmpty()
            .filter { !it.date.isNullOrBlank() }
            .sortedByDescending { it.date.orEmpty() }
    }

    val singleDateIso = state.singleDate.toString()
    val selectedDayLessons = remember(uiState.timetableDays, singleDateIso) {
        uiState.timetableDays
            .firstOrNull { it.date?.take(10) == singleDateIso }
            ?.hours.orEmpty()
            .filter { !it.isEmpty && it.hour >= 0 }
            .sortedBy { it.hour }
    }

    val hourOptions = remember { (0..10).toList() }
    val safeHourFrom = state.hourFrom.coerceIn(0, 10)
    val safeHourTo = state.hourTo.coerceIn(safeHourFrom, 10)
    val lessonTimeFrom = remember(uiState.timetableDays, singleDateIso, safeHourFrom) {
        padHhMm(resolveExcuseLessonTimes(uiState.timetableDays, singleDateIso, safeHourFrom).first)
    }
    val lessonTimeTo = remember(uiState.timetableDays, singleDateIso, safeHourTo) {
        padHhMm(resolveExcuseLessonTimes(uiState.timetableDays, singleDateIso, safeHourTo).second)
    }
    val lessonRangeSummary = if (safeHourFrom == safeHourTo) {
        "$safeHourFrom. hodina · $lessonTimeFrom – $lessonTimeTo"
    } else {
        "$safeHourFrom.–$safeHourTo. hodina · $lessonTimeFrom – $lessonTimeTo"
    }

    val quickReasons = remember {
        listOf("Nemoc", "Návštěva lékaře", "Rodinné důvody", "Zpoždění dopravy", "Sportovní akce")
    }

    val openDatePicker: (LocalDate, LocalDate?, (LocalDate) -> Unit) -> Unit = { initial, minDate, onPicked ->
        val dlg = DatePickerDialog(
            context,
            { _, year, monthZero, day ->
                onPicked(LocalDate.of(year, monthZero + 1, day))
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        )
        if (minDate != null) {
            val minMillis = minDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            dlg.datePicker.minDate = minMillis
        }
        dlg.show()
    }


    val cardBg = MiuixTheme.colorScheme.surfaceContainer
    val subtleBorder = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val chipNeutralBg = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.055f)
    val selectedBg = if (sem.isDark) Color.White else Color.Black
    val selectedFg = if (sem.isDark) Color.Black else Color.White
    val innerPadding = bottomPadding
    val windowLayout = LocalWindowLayout.current
    val topBarInset = LocalTopBarInset.current
    val canSubmit = uiState.canExcuse && !uiState.excuseSubmitting && state.reason.isNotBlank() &&
        (state.wholeDayMode && state.dateTo >= state.dateFrom || !state.wholeDayMode)

    Box(
        modifier = Modifier.fillMaxSize().imePadding(),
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
                        bottom = innerPadding.calculateBottomPadding() + 92.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeTab == 0 && !uiState.canExcuse) {
                        item(key = "excuse_unavailable") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(cardBg)
                                    .border(1.dp, subtleBorder, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 22.dp, vertical = 28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFFF59E0B).copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (uiState.komensMessageTypesLoading) {
                                            CircularProgressIndicator(size = 20.dp, strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = Color(0xFFF59E0B),
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (uiState.komensMessageTypesLoading) "Ověřuji oprávnění…" else "Omlouvání absence není dostupné",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (uiState.komensMessageTypesLoading) {
                                            "Načítám oprávnění ze školního systému."
                                        } else {
                                            "Omluvenky mohou podle školního řádu odesílat pouze zákonní zástupci (rodiče) nebo oprávněné účty."
                                        },
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else if (activeTab == 0) {
                        // Unexcused days for quick pre-fill
                        if (unsolvedDays.isNotEmpty()) {
                            item(key = "unsolved_quick_pick") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFFF59E0B).copy(alpha = if (sem.isDark) 0.10f else 0.08f))
                                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Neřešená absence (klepnutím vyber)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = if (sem.isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
                                    )
                                    LazyRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .blockPagerHorizontalDrag()
                                            .overScrollHorizontal(),
                                        overscrollEffect = null,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(unsolvedDays, key = { it.date.orEmpty() }) { day ->
                                            val iso = day.date?.take(10).orEmpty()
                                            val parsed = runCatching { LocalDate.parse(iso) }.getOrNull()
                                            if (parsed != null) {
                                                val isActive = if (state.wholeDayMode) {
                                                    state.dateFrom == parsed && state.dateTo == parsed
                                                } else {
                                                    state.singleDate == parsed
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(
                                                            if (isActive) Color(0xFFF59E0B)
                                                            else if (sem.isDark) Color.Black.copy(alpha = 0.45f)
                                                            else Color.White
                                                        )
                                                        .border(
                                                            1.dp,
                                                            Color(0xFFF59E0B).copy(alpha = if (isActive) 0.9f else 0.35f),
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .clickable {
                                                            haptic("light")
                                                            state.dateFrom = parsed
                                                            state.dateTo = parsed
                                                            state.singleDate = parsed
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = "${formatCzechExcuseDate(iso, withWeekday = true, withYear = false)} · ${day.unsolved} h",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isActive) Color.Black else MiuixTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Recipient (homeroom teacher / picker)
                        item(key = "excuse_recipient") {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(cardBg)
                                        .border(1.dp, subtleBorder, RoundedCornerShape(16.dp))
                                        .clickable(enabled = recipientOptions.size > 1) {
                                            state.recipientDropdownOpen = true
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(chipNeutralBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (uiState.komensMessageTypesLoading && selectedRecipient == null) {
                                            CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = MiuixTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = if (selectedRecipient?.isDefault == true) "Příjemce (Třídní učitel)" else "Příjemce",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                        Text(
                                            text = selectedRecipient?.displayName
                                                ?: if (uiState.komensMessageTypesLoading) "Načítám učitele…" else "Třídní učitel (automaticky)",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (recipientOptions.size > 1) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Vybrat příjemce",
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                if (recipientOptions.size > 1) {
                                    WindowListPopup(
                                        show = state.recipientDropdownOpen,
                                        alignment = PopupPositionProvider.Align.End,
                                        onDismissRequest = { state.recipientDropdownOpen = false }
                                    ) {
                                        ListPopupColumn {
                                            recipientOptions.forEachIndexed { idx, opt ->
                                                val label = if (opt.isDefault) "${opt.displayName} (třídní)" else opt.displayName
                                                DropdownImpl(
                                                    text = label,
                                                    optionSize = recipientOptions.size,
                                                    isSelected = opt.code == selectedRecipient?.code,
                                                    index = idx,
                                                    onSelectedIndexChange = {
                                                        haptic("light")
                                                        state.selectedRecipientKey = opt.code
                                                        state.recipientDropdownOpen = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Main form
                        item(key = "excuse_form") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(cardBg)
                                    .border(1.dp, subtleBorder, RoundedCornerShape(18.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Mode toggle: Full day / Lessons
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(chipNeutralBg)
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    listOf(true to "Celý den", false to "Vyučovací hodiny").forEach { (isWhole, label) ->
                                        val active = state.wholeDayMode == isWhole
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(if (active) selectedBg else Color.Transparent)
                                                .clickable {
                                                    if (state.wholeDayMode != isWhole) {
                                                        haptic("light")
                                                        state.wholeDayMode = isWhole
                                                    }
                                                }
                                                .padding(vertical = 9.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (active) selectedFg else MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                        }
                                    }
                                }

                                // Quick day picker
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "Včera" to today.minusDays(1),
                                        "Dnes" to today,
                                        "Zítra" to today.plusDays(1)
                                    ).forEach { (label, targetDate) ->
                                        val isPicked = if (state.wholeDayMode) {
                                            state.dateFrom == targetDate && state.dateTo == targetDate
                                        } else {
                                            state.singleDate == targetDate
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isPicked) selectedBg else chipNeutralBg)
                                                .clickable {
                                                    haptic("light")
                                                    state.dateFrom = targetDate
                                                    state.dateTo = targetDate
                                                    state.singleDate = targetDate
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isPicked) selectedFg else MiuixTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                if (state.wholeDayMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ExcuseDatePickerBox(
                                            label = "Od",
                                            dateText = formatCzechExcuseDate(state.dateFrom.toString(), withWeekday = true, withYear = true),
                                            bg = chipNeutralBg,
                                            border = subtleBorder,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                openDatePicker(state.dateFrom, null) { picked ->
                                                    state.dateFrom = picked
                                                    if (state.dateTo < picked) state.dateTo = picked
                                                }
                                            }
                                        )
                                        ExcuseDatePickerBox(
                                            label = "Do",
                                            dateText = formatCzechExcuseDate(state.dateTo.toString(), withWeekday = true, withYear = true),
                                            bg = chipNeutralBg,
                                            border = subtleBorder,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                openDatePicker(state.dateTo, state.dateFrom) { picked ->
                                                    state.dateTo = picked
                                                }
                                            }
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(chipNeutralBg)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Rozsah absence",
                                            fontSize = 12.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                        Text(
                                            text = excuseDurationLabel(state.dateFrom, state.dateTo),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    ExcuseDatePickerBox(
                                        label = "Datum absence",
                                        dateText = formatCzechExcuseDate(singleDateIso, withWeekday = true, withYear = true),
                                        bg = chipNeutralBg,
                                        border = subtleBorder,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            openDatePicker(state.singleDate, null) { picked ->
                                                state.singleDate = picked
                                            }
                                        }
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            val fromTimes = resolveExcuseLessonTimes(uiState.timetableDays, singleDateIso, safeHourFrom)
                                            ExcuseSelectBox(
                                                label = "Od hodiny",
                                                value = "$safeHourFrom. hod (${fromTimes.first.take(5)})",
                                                bg = chipNeutralBg,
                                                border = subtleBorder,
                                                onClick = { state.hourFromDropdownOpen = true }
                                            )
                                            WindowListPopup(
                                                show = state.hourFromDropdownOpen,
                                                alignment = PopupPositionProvider.Align.Start,
                                                onDismissRequest = { state.hourFromDropdownOpen = false }
                                            ) {
                                                ListPopupColumn {
                                                    hourOptions.forEachIndexed { idx, h ->
                                                        val t = resolveExcuseLessonTimes(uiState.timetableDays, singleDateIso, h)
                                                        DropdownImpl(
                                                            text = "$h. hodina (${t.first.take(5)})",
                                                            optionSize = hourOptions.size,
                                                            isSelected = h == safeHourFrom,
                                                            index = idx,
                                                            onSelectedIndexChange = {
                                                                haptic("light")
                                                                state.hourFrom = h
                                                                if (state.hourTo < h) state.hourTo = h
                                                                state.hourFromDropdownOpen = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Box(modifier = Modifier.weight(1f)) {
                                            val toOptions = remember(safeHourFrom) { (safeHourFrom..10).toList() }
                                            val toTimes = resolveExcuseLessonTimes(uiState.timetableDays, singleDateIso, safeHourTo)
                                            ExcuseSelectBox(
                                                label = "Do hodiny",
                                                value = "$safeHourTo. hod (${toTimes.second.take(5)})",
                                                bg = chipNeutralBg,
                                                border = subtleBorder,
                                                onClick = { state.hourToDropdownOpen = true }
                                            )
                                            WindowListPopup(
                                                show = state.hourToDropdownOpen,
                                                alignment = PopupPositionProvider.Align.End,
                                                onDismissRequest = { state.hourToDropdownOpen = false }
                                            ) {
                                                ListPopupColumn {
                                                    toOptions.forEachIndexed { idx, h ->
                                                        val t = resolveExcuseLessonTimes(uiState.timetableDays, singleDateIso, h)
                                                        DropdownImpl(
                                                            text = "$h. hodina (${t.second.take(5)})",
                                                            optionSize = toOptions.size,
                                                            isSelected = h == safeHourTo,
                                                            index = idx,
                                                            onSelectedIndexChange = {
                                                                haptic("light")
                                                                state.hourTo = h
                                                                state.hourToDropdownOpen = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(chipNeutralBg)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Časový rozsah",
                                                fontSize = 12.sp,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                        }
                                        Text(
                                            text = lessonRangeSummary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    if (selectedDayLessons.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Hodiny z rozvrhu",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                selectedDayLessons.forEach { lesson ->
                                                    val h = lesson.hour
                                                    val selected = h in safeHourFrom..safeHourTo
                                                    val subjLabel = lesson.subject.ifBlank { lesson.subjectName }.ifBlank { "Hodina" }
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(9.dp))
                                                            .background(if (selected) selectedBg else chipNeutralBg)
                                                            .clickable {
                                                                haptic("light")
                                                                state.hourFrom = h
                                                                state.hourTo = h
                                                            }
                                                            .padding(horizontal = 9.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = "$h. $subjLabel",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (selected) selectedFg else MiuixTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Excuse state.reason
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Rychlý důvod",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        quickReasons.forEach { chipText ->
                                            val isSelected = state.reason.trim().equals(chipText, ignoreCase = true)
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (isSelected) selectedBg else chipNeutralBg)
                                                    .clickable {
                                                        haptic("light")
                                                        state.reason = chipText
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = chipText,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isSelected) selectedFg else MiuixTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Důvod absence",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                        if (state.reason.isNotEmpty()) {
                                            Text(
                                                text = "Vymazat",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { state.reason = "" }
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(chipNeutralBg)
                                            .border(1.dp, subtleBorder, RoundedCornerShape(13.dp))
                                            .padding(horizontal = 13.dp, vertical = 12.dp)
                                    ) {
                                        if (state.reason.isEmpty()) {
                                            Text(
                                                text = "Např. Nemoc, lékařská kontrola, rodinné důvody…",
                                                fontSize = 14.sp,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.7f)
                                            )
                                        }
                                        BasicTextField(
                                            value = state.reason,
                                            onValueChange = { state.reason = it },
                                            minLines = 3,
                                            maxLines = 6,
                                            textStyle = TextStyle(
                                                color = MiuixTheme.colorScheme.onSurface,
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp
                                            ),
                                            cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                // Odeslat
                                Button(
                                    onClick = {
                                        val finalFrom: String
                                        val finalTo: String
                                        val finalReason: String
                                        val pFrom: Int?
                                        val pTo: Int?
                                        if (state.wholeDayMode) {
                                            finalFrom = "${state.dateFrom}T00:00:00.000"
                                            finalTo = "${state.dateTo}T23:59:59.000"
                                            finalReason = state.reason.trim()
                                            pFrom = null
                                            pTo = null
                                        } else {
                                            finalFrom = "${singleDateIso}T${lessonTimeFrom}:00.000"
                                            finalTo = "${singleDateIso}T${lessonTimeTo}:00.000"
                                            val lessonLbl = if (safeHourFrom == safeHourTo) {
                                                "$safeHourFrom. hodina"
                                            } else {
                                                "$safeHourFrom.–$safeHourTo. hodina"
                                            }
                                            val trimmed = state.reason.trim()
                                            finalReason = if (trimmed.lowercase().contains("hodin")) {
                                                trimmed
                                            } else {
                                                "Omluva na vyučovací hodiny ($lessonLbl): $trimmed"
                                            }
                                            pFrom = safeHourFrom
                                            pTo = safeHourTo
                                        }
                                        val msgType = excuseType?.effectiveCode().orEmpty().ifBlank { "OMLUVENKA" }
                                        val recType = selectedRecipient?.recipientType.orEmpty().ifBlank { "U" }
                                        val recList = selectedRecipient?.code?.takeIf { it.isNotBlank() }?.let(::listOf).orEmpty()

                                        viewModel.submitExcuse(
                                            dateFrom = finalFrom,
                                            dateTo = finalTo,
                                            text = finalReason,
                                            messageType = msgType,
                                            recipientType = recType,
                                            recipients = recList,
                                            periodFrom = pFrom,
                                            periodTo = pTo
                                        ) {
                                            state.reason = ""
                                            onSelectSubTab(1)
                                        }
                                    },
                                    enabled = canSubmit,
                                    colors = ButtonDefaults.buttonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (uiState.excuseSubmitting) {
                                            CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp)
                                            Text("Odesílám…", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        } else {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text("Odeslat omluvenku", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "excuse_footer_hint") {
                            Text(
                                text = if (selectedRecipient != null) {
                                    "Omluvenka bude odeslána příjemci: ${selectedRecipient.displayName}"
                                } else {
                                    "Omluvenka se automaticky odešle třídnímu učiteli."
                                },
                                fontSize = 11.5.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        // Tab 1: Sent excuses + daily absence summary
                        item(key = "history_sent_header") {
                            Text(
                                text = "Odeslané omluvenky",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }

                        if (sentExcuses.isEmpty()) {
                            item(key = "history_sent_empty") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(cardBg)
                                        .border(1.dp, subtleBorder, RoundedCornerShape(16.dp))
                                        .padding(horizontal = 18.dp, vertical = 24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Zatím nebyly odeslány žádné omluvenky.",
                                        fontSize = 13.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                        } else {
                            items(sentExcuses, key = { "sent_${it.raw.id}_${it.raw.date}" }) { excuse ->
                                val raw = excuse.raw
                                val dFrom = raw.dateFrom?.takeIf { it.isNotBlank() } ?: raw.date
                                val dTo = raw.dateTo?.takeIf { it.isNotBlank() } ?: dFrom
                                val fLabel = formatCzechExcuseDate(dFrom, withWeekday = false, withYear = true)
                                val tLabel = formatCzechExcuseDate(dTo, withWeekday = false, withYear = true)
                                val dateRangeLabel = if (fLabel == tLabel) fLabel else "$fLabel – $tLabel"
                                val wholeDay = isWholeDayExcuseRange(dFrom, dTo)
                                val timeBadge = if (wholeDay) {
                                    "Celý den"
                                } else {
                                    val tf = extractTimeHm(dFrom).orEmpty()
                                    val tt = extractTimeHm(dTo).orEmpty()
                                    if (tf.isNotEmpty() && tt.isNotEmpty()) "$tf – $tt" else "Část dne"
                                }
                                val bodyText = normalizeExcusePlainText(raw.text).ifBlank { excuse.plainFull }
                                val receiverName = raw.recipient.ifBlank { raw.receiver }.ifBlank { "Třídní učitel" }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(cardBg)
                                        .border(1.dp, subtleBorder, RoundedCornerShape(16.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(chipNeutralBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.VerifiedUser,
                                                    contentDescription = null,
                                                    tint = MiuixTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = dateRangeLabel,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (wholeDay) chipNeutralBg
                                                    else sem.accentBlue.copy(alpha = 0.14f)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = timeBadge,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (wholeDay) MiuixTheme.colorScheme.onSurface else sem.accentBlue
                                            )
                                        }
                                    }

                                    if (bodyText.isNotBlank()) {
                                        Text(
                                            text = bodyText,
                                            fontSize = 13.sp,
                                            lineHeight = 18.5.sp,
                                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Příjemce: $receiverName",
                                            fontSize = 11.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!raw.date.isNullOrBlank()) {
                                            Text(
                                                text = "Odesláno ${formatCzechExcuseDate(raw.date, withWeekday = false, withYear = true)}",
                                                fontSize = 11.sp,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (allAbsenceDays.isNotEmpty()) {
                            item(key = "history_days_header") {
                                Text(
                                    text = "Přehled absence po dnech",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 2.dp)
                                )
                            }

                            items(allAbsenceDays, key = { "day_${it.date.orEmpty()}" }) { day ->
                                val iso = day.date?.take(10).orEmpty()
                                val parsed = runCatching { LocalDate.parse(iso) }.getOrNull()
                                val statusText = when {
                                    day.unsolved > 0 -> "Neřešeno (${day.unsolved} h)"
                                    day.missed > 0 -> "Neomluveno (${day.missed} h)"
                                    day.ok > 0 -> "Omluveno (${day.ok} h)"
                                    day.school > 0 -> "Školní akce (${day.school} h)"
                                    day.late > 0 -> "Pozdní příchod (${day.late}×)"
                                    day.soon > 0 -> "Dřívější odchod (${day.soon}×)"
                                    else -> "Záznam"
                                }
                                val statusColor = when {
                                    day.unsolved > 0 -> Color(0xFFF59E0B)
                                    day.missed > 0 -> sem.danger
                                    day.ok > 0 -> sem.positive
                                    day.late > 0 -> Color(0xFFF97316)
                                    else -> sem.accentBlue
                                }
                                val canQuickExcuse = uiState.canExcuse && day.unsolved > 0 && parsed != null
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(cardBg)
                                        .border(1.dp, subtleBorder, RoundedCornerShape(14.dp))
                                        .clickable(enabled = canQuickExcuse) {
                                            if (parsed != null) {
                                                haptic("light")
                                                state.wholeDayMode = true
                                                state.dateFrom = parsed
                                                state.dateTo = parsed
                                                state.singleDate = parsed
                                                onSelectSubTab(0)
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = formatCzechExcuseDate(iso, withWeekday = true, withYear = true),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp
                                        )
                                        if (canQuickExcuse) {
                                            Text(
                                                text = "Klepnutím vytvořit omluvenku",
                                                fontSize = 11.sp,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(statusColor.copy(alpha = 0.14f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = statusText,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor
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
fun OmluvenkyTabChrome(
    activeSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    chromeModifier: Modifier = Modifier,
    isActiveSlot: Boolean = true
) {
    if (isActiveSlot) {
        LaunchedEffect(Unit) {
            if (uiState.komensMessageTypes.isEmpty()) {
                viewModel.loadKomensMessageTypes()
            }
        }
    }
    val sentExcusesCount = remember(uiState.sentMessages) {
        uiState.sentMessages.count { msg ->
            msg.raw.type.uppercase().contains("OMLUV") ||
                msg.raw.subject.uppercase().contains("OMLUV")
        }
    }
    val subItems = remember(sentExcusesCount) {
        listOf(
            SubNavItem("new", "Nová", Icons.Rounded.AddBox),
            SubNavItem("archive", if (sentExcusesCount > 0) "Historie ($sentExcusesCount)" else "Historie", Icons.Rounded.History)
        )
    }

    Box(modifier = chromeModifier.fillMaxSize()) {
        SubNavPillBar(
            items = subItems,
            selectedIndex = activeSubTab.coerceIn(0, subItems.lastIndex),
            onSelect = onSelectSubTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding.calculateBottomPadding() + 10.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OmluvenkyScreen(
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    mainPageIndex: Int = -1
) {
    val state = rememberOmluvenkyTabState()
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
            OmluvenkySubTabPage(
                activeTab = activeTab,
                state = state,
                uiState = uiState,
                viewModel = viewModel,
                bottomPadding = bottomPadding,
                onSelectSubTab = { target -> subPagerCtrl.animateToPage(target) }
            )
        }
        OmluvenkyTabChrome(
            activeSubTab = subPagerCtrl.selectedPage,
            onSelectSubTab = { target -> subPagerCtrl.animateToPage(target) },
            uiState = uiState,
            viewModel = viewModel,
            bottomPadding = bottomPadding
        )
    }
}

@Composable
private fun ExcuseDatePickerBox(
    label: String,
    dateText: String,
    bg: Color,
    border: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CalendarToday,
            contentDescription = label,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(16.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Text(
                text = dateText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExcuseSelectBox(
    label: String,
    value: String,
    bg: Color,
    border: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    badge: String? = null
) {
    val sem = LocalStudentColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface
        )
        if (!badge.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = sem.accentBlue.copy(alpha = 0.14f)
            ) {
                Text(
                    text = badge,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = sem.accentBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

private val squircleShape = RoundedCornerShape(10.dp)
private val pillShape = RoundedCornerShape(999.dp)

@Composable
private fun SettingSquircleIcon(
    icon: ImageVector,
    tint: Color? = null
) {
    val bg = tint?.copy(alpha = 0.16f) ?: MiuixTheme.colorScheme.surfaceContainerHigh
    val iconColor = tint ?: MiuixTheme.colorScheme.onSurfaceVariantSummary
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(bg, squircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(18.dp)
        )
    }
}

private enum class SettingCardPos { SINGLE, TOP, MIDDLE, BOTTOM }

private val settingShapeSingle = RoundedCornerShape(16.dp)
private val settingShapeTop = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
private val settingShapeMiddle = RoundedCornerShape(0.dp)
private val settingShapeBottom = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 16.dp, bottomEnd = 16.dp)

private fun settingRowShape(pos: SettingCardPos): RoundedCornerShape = when (pos) {
    SettingCardPos.SINGLE -> settingShapeSingle
    SettingCardPos.TOP -> settingShapeTop
    SettingCardPos.MIDDLE -> settingShapeMiddle
    SettingCardPos.BOTTOM -> settingShapeBottom
}

@Composable
private fun FastSettingContainer(
    pos: SettingCardPos,
    modifier: Modifier = Modifier,
    showBottomDivider: Boolean = pos == SettingCardPos.TOP || pos == SettingCardPos.MIDDLE,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = settingRowShape(pos)
    val bg = MiuixTheme.colorScheme.surfaceContainer
    val dividerColor = MiuixTheme.colorScheme.outline.copy(alpha = 0.08f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(bg, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        content()
        if (showBottomDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 62.dp, end = 14.dp)
                    .height(0.6.dp)
                    .background(dividerColor)
            )
        }
    }
}

@Composable
private fun FastSwitchRow(
    pos: SettingCardPos,
    icon: ImageVector,
    title: String,
    summary: String? = null,
    iconTint: Color? = null,
    enabled: Boolean = true,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val trackColor = if (checked) sem.accentBlue
        else if (sem.isDark) Color.White.copy(alpha = 0.16f)
        else Color(0xFFCBD5E1)
    FastSettingContainer(
        pos = pos,
        onClick = if (enabled) {
            {
                haptic("tick")
                onCheckedChange(!checked)
            }
        } else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.5f)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingSquircleIcon(icon = icon, tint = iconTint)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!summary.isNullOrBlank()) {
                    Text(
                        text = summary,
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(26.dp)
                    .background(trackColor, pillShape)
                    .padding(3.dp),
                contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(Color.White, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun FastDropdownRow(
    pos: SettingCardPos,
    icon: ImageVector,
    title: String,
    summary: String? = null,
    options: List<String>,
    selectedIndex: Int,
    iconTint: Color? = null,
    onSelect: (Int) -> Unit
) {
    val haptic = LocalHaptic.current
    var expanded by remember { mutableStateOf(false) }
    val valueLabel = options.getOrElse(selectedIndex) { "" }

    Box {
        FastSettingContainer(
            pos = pos,
            onClick = {
                haptic("tick")
                expanded = true
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingSquircleIcon(icon = icon, tint = iconTint)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!summary.isNullOrBlank()) {
                        Text(
                            text = summary,
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = valueLabel,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.UnfoldMore,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        WindowListPopup(
            show = expanded,
            alignment = PopupPositionProvider.Align.End,
            onDismissRequest = { expanded = false }
        ) {
            ListPopupColumn {
                options.forEachIndexed { idx, label ->
                    DropdownImpl(
                        text = label,
                        optionSize = options.size,
                        isSelected = idx == selectedIndex,
                        index = idx,
                        onSelectedIndexChange = { picked ->
                            haptic("tick")
                            expanded = false
                            onSelect(picked)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FastArrowRow(
    pos: SettingCardPos,
    icon: ImageVector,
    title: String,
    summary: String? = null,
    iconTint: Color? = null,
    onClick: () -> Unit
) {
    val haptic = LocalHaptic.current
    FastSettingContainer(
        pos = pos,
        onClick = {
            haptic("tick")
            onClick()
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingSquircleIcon(icon = icon, tint = iconTint)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!summary.isNullOrBlank()) {
                    Text(
                        text = summary,
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun SettingsStepperRow(
    pos: SettingCardPos = SettingCardPos.BOTTOM,
    icon: ImageVector,
    title: String,
    summary: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    suffix: String = "",
    enabled: Boolean = true,
    onValueChange: (Int) -> Unit
) {
    val haptic = LocalHaptic.current
    FastSettingContainer(pos = pos) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingSquircleIcon(icon = icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = summary,
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
        Row(
            modifier = Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.14f), RoundedCornerShape(9.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp, 34.dp)
                    .clickable(enabled = enabled && value > minValue) {
                        haptic("tick")
                        onValueChange((value - 1).coerceAtLeast(minValue))
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Snížit",
                    tint = MiuixTheme.colorScheme.onSurface.copy(alpha = if (enabled && value > minValue) 1f else 0.3f),
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = "$value$suffix",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Box(
                modifier = Modifier
                    .size(30.dp, 34.dp)
                    .clickable(enabled = enabled && value < maxValue) {
                        haptic("tick")
                        onValueChange((value + 1).coerceAtMost(maxValue))
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Zvýšit",
                    tint = MiuixTheme.colorScheme.onSurface.copy(alpha = if (enabled && value < maxValue) 1f else 0.3f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
    }
}

@Composable
fun SettingsScreen(
    uiState: AppUiState,
    viewModel: AppViewModel,
    bottomPadding: PaddingValues,
    onOpenRegister: () -> Unit = {},
    onOpenBottomNavEditor: () -> Unit = {}
) {
    val context = LocalContext.current
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val windowLayout = LocalWindowLayout.current
    val themeModes = AppThemeMode.entries
    val themeLabels = remember { AppThemeMode.entries.map { it.label } }
    val chatLabels = remember { listOf("V dolní liště", "V menu", "Skrytý") }
    val chatKeys = remember { listOf("navbar", "menu", "hidden") }
    val marksViewLabels = remember { listOf("Předměty", "Nejnovější") }
    val notif = uiState.notifConfig
    val biometricAvailable = remember { DeviceSupport.isBiometricAvailable(context) }
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val activeSchool = uiState.linkedAccounts.firstOrNull { it.id == uiState.activeAccountId }
        ?: uiState.linkedAccounts.firstOrNull()

    // Inline states for central account (edit profile, verify e-mail, delete account)
    var showEditProfile by remember { mutableStateOf(false) }
    var editDisplayName by remember { mutableStateOf("") }
    var editUsername by remember { mutableStateOf("") }
    var editEmail by remember { mutableStateOf("") }
    var editCurrentPassword by remember { mutableStateOf("") }
    var isSavingProfile by remember { mutableStateOf(false) }
    var editProfileError by remember { mutableStateOf<String?>(null) }

    var verifyCodeInput by remember { mutableStateOf("") }
    var isVerifyingEmail by remember { mutableStateOf(false) }
    var showWidgetEditor by remember { mutableStateOf(false) }
    var verifyEmailError by remember { mutableStateOf<String?>(null) }
    var resendCooldown by remember { mutableIntStateOf(0) }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleteConfirmChecked by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteAccountError by remember { mutableStateOf<String?>(null) }

    var showCustomNameSheet by remember { mutableStateOf(false) }
    var customNameDraft by remember { mutableStateOf("") }
    var showMenuPagesSheet by remember { mutableStateOf(false) }

    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000)
            resendCooldown -= 1
        }
    }

    LaunchedEffect(uiState.centralUser?.id) {
        showEditProfile = false
        editProfileError = null
        editCurrentPassword = ""
        showDeleteConfirm = false
        deleteConfirmChecked = false
        deletePassword = ""
        deleteAccountError = null
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportSettingsBackupJson().toByteArray(Charsets.UTF_8))
                }
                viewModel.notifyToast("Záloha exportována")
            }.onFailure {
                viewModel.notifyToast("Export zálohy selhal", true)
            }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (raw.isNotBlank()) viewModel.importSettingsBackupJson(raw)
            }.onFailure {
                viewModel.notifyToast("Nepodařilo se načíst soubor zálohy", true)
            }
        }
    }

    val topBarInset = LocalTopBarInset.current
    val innerPadding = bottomPadding
    val sectionGap = Modifier.height(14.dp)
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
                bottom = innerPadding.calculateBottomPadding() + 28.dp
            )
        ) {
            // 1. Central Student+ account / One-time mode
            item(key = "hdr_central", contentType = "header") {
                Column {
                    SettingsSectionHeader(
                        if (uiState.isGuest) "Jednorázový režim (Host)" else "Centrální účet Student+"
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
            item(key = "card_central", contentType = "card") {
                FastSettingContainer(
                    pos = if (uiState.isGuest) SettingCardPos.SINGLE else SettingCardPos.TOP,
                    showBottomDivider = !uiState.isGuest
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (uiState.isGuest) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                SettingSquircleIcon(icon = Icons.Rounded.AccountCircle, tint = sem.accentBlue)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val hasFakeName = uiState.blurName && uiState.customDisplayName.isNotBlank()
                                        Text(
                                            text = if (hasFakeName) uiState.customDisplayName else uiState.studentDisplayName.ifBlank { "Host" },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = if (uiState.blurName && !hasFakeName) Modifier.blur(6.dp) else Modifier
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = sem.warning.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "Dočasná relace",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = sem.warning,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Relace se po odhlášení automaticky smaže. Integrace Strava.cz, notifikací i synchronizace nastavení jsou dostupné až s účtem Student+.",
                                        fontSize = 12.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    haptic("tick")
                                    viewModel.logout { onOpenRegister() }
                                },
                                colors = ButtonDefaults.buttonColorsPrimary(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Vytvořit účet Student+", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingSquircleIcon(icon = Icons.Rounded.AccountCircle, tint = sem.accentBlue)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val hasFakeName = uiState.blurName && uiState.customDisplayName.isNotBlank()
                                        Text(
                                            text = if (hasFakeName) uiState.customDisplayName else (uiState.centralUser?.displayName?.ifBlank { null }
                                                ?: uiState.centralUser?.username
                                                ?: uiState.studentDisplayName),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = if (uiState.blurName && !hasFakeName) Modifier.blur(6.dp) else Modifier
                                        )
                                        uiState.centralUser?.let { cu ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = (if (cu.emailVerified) sem.positive else sem.warning).copy(alpha = 0.15f)
                                            ) {
                                                Text(
                                                    text = if (cu.emailVerified) "✓ Ověřený e-mail" else "Neověřený e-mail",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (cu.emailVerified) sem.positive else sem.warning,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = listOfNotNull(
                                            uiState.centralUser?.username?.takeIf { it.isNotBlank() }?.let { "@$it" },
                                            uiState.centralUser?.email?.takeIf { it.isNotBlank() }
                                        ).joinToString(" · ").ifBlank { "Student+ účet" },
                                        fontSize = 12.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (uiState.centralUser != null) {
                                    Button(
                                        onClick = {
                                            haptic("tick")
                                            if (showEditProfile) {
                                                showEditProfile = false
                                                editProfileError = null
                                                editCurrentPassword = ""
                                            } else {
                                                editDisplayName = uiState.centralUser.displayName.orEmpty()
                                                editUsername = uiState.centralUser.username.orEmpty()
                                                editEmail = uiState.centralUser.email.orEmpty()
                                                editCurrentPassword = ""
                                                editProfileError = null
                                                showEditProfile = true
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (showEditProfile) Icons.Rounded.Close else Icons.Rounded.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(if (showEditProfile) "Zavřít" else "Upravit", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Button(
                                    onClick = {
                                        haptic("tick")
                                        viewModel.logout()
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Odhlásit se", color = sem.danger, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            AnimatedVisibility(visible = showEditProfile && uiState.centralUser != null) {
                                val emailChanged = editEmail.trim().lowercase() !=
                                    uiState.centralUser?.email?.trim()?.lowercase().orEmpty()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                        .border(1.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TextField(
                                        value = editDisplayName,
                                        onValueChange = { editDisplayName = it },
                                        label = "Zobrazované jméno",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    TextField(
                                        value = editUsername,
                                        onValueChange = { editUsername = it },
                                        label = "Uživatelské jméno (3–32 znaků)",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    TextField(
                                        value = editEmail,
                                        onValueChange = { editEmail = it },
                                        label = "E-mail",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (emailChanged) {
                                        TextField(
                                            value = editCurrentPassword,
                                            onValueChange = { editCurrentPassword = it },
                                            label = "Současné heslo Student+ (pro změnu e-mailu)",
                                            visualTransformation = PasswordVisualTransformation(),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (!editProfileError.isNullOrBlank()) {
                                        Text(editProfileError!!, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = sem.danger)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                showEditProfile = false
                                                editCurrentPassword = ""
                                                editProfileError = null
                                            },
                                            enabled = !isSavingProfile,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Zrušit", fontSize = 12.5.sp)
                                        }
                                        Button(
                                            onClick = {
                                                val cleanName = editDisplayName.trim()
                                                val cleanUser = editUsername.trim()
                                                val cleanMail = editEmail.trim().lowercase()
                                                if (cleanName.isEmpty() || cleanName.length > 64) {
                                                    editProfileError = "Zobrazované jméno musí mít 1–64 znaků."
                                                    return@Button
                                                }
                                                if (!Regex("^[a-zA-Z0-9._-]{3,32}$").matches(cleanUser)) {
                                                    editProfileError = "Uživatelské jméno musí mít 3–32 znaků (písmena, čísla, ., _, -)."
                                                    return@Button
                                                }
                                                if (!Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(cleanMail)) {
                                                    editProfileError = "Zadej platný e-mail."
                                                    return@Button
                                                }
                                                if (emailChanged && editCurrentPassword.isEmpty()) {
                                                    editProfileError = "Pro změnu e-mailu zadej své současné heslo."
                                                    return@Button
                                                }
                                                isSavingProfile = true
                                                editProfileError = null
                                                viewModel.updateCentralProfile(
                                                    displayName = cleanName,
                                                    username = cleanUser,
                                                    email = cleanMail,
                                                    currentPassword = if (emailChanged) editCurrentPassword else null
                                                ) { ok, err ->
                                                    isSavingProfile = false
                                                    if (ok) {
                                                        showEditProfile = false
                                                        editCurrentPassword = ""
                                                    } else {
                                                        editProfileError = err
                                                    }
                                                }
                                            },
                                            enabled = !isSavingProfile,
                                            colors = ButtonDefaults.buttonColorsPrimary(),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                if (isSavingProfile) "Ukládám…" else "Uložit změny",
                                                color = Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            if (uiState.centralUser != null && !uiState.centralUser.emailVerified) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(sem.warning.copy(alpha = 0.08f))
                                        .border(1.dp, sem.warning.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Ověření e-mailu", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = sem.warning)
                                        Text(
                                            text = if (resendCooldown > 0) "Znovu za ${resendCooldown}s" else "Poslat znovu",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (resendCooldown > 0) MiuixTheme.colorScheme.onSurfaceVariantSummary else sem.warning,
                                            modifier = Modifier.clickable(enabled = resendCooldown == 0) {
                                                verifyEmailError = null
                                                viewModel.resendVerificationEmail { ok, err ->
                                                    if (ok) resendCooldown = 60 else verifyEmailError = err
                                                }
                                            }
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        TextField(
                                            value = verifyCodeInput,
                                            onValueChange = { verifyCodeInput = it.filter(Char::isDigit).take(6) },
                                            label = "6místný kód",
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(
                                            onClick = {
                                                isVerifyingEmail = true
                                                verifyEmailError = null
                                                viewModel.verifyEmailCode(verifyCodeInput) { ok, err ->
                                                    isVerifyingEmail = false
                                                    if (ok) verifyCodeInput = "" else verifyEmailError = err
                                                }
                                            },
                                            enabled = !isVerifyingEmail && verifyCodeInput.length == 6,
                                            colors = ButtonDefaults.buttonColorsPrimary()
                                        ) {
                                            Text(if (isVerifyingEmail) "Ověřuji…" else "Ověřit", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (!uiState.devVerificationCode.isNullOrBlank()) {
                                        Text("Dev kód: ${uiState.devVerificationCode}", fontSize = 11.sp, color = sem.warning)
                                    }
                                    if (!verifyEmailError.isNullOrBlank()) {
                                        Text(verifyEmailError!!, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = sem.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!uiState.isGuest) {
                item(key = "row_accounts", contentType = "arrow") {
                    FastArrowRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.Rounded.School,
                        iconTint = Color(0xFF06B6D4),
                        title = "Účty na tomto zařízení (${uiState.savedCentralAccounts.size.coerceAtLeast(1)})",
                        summary = "Přepínání účtů Student+ a školních profilů",
                        onClick = { viewModel.openAccountSwitcher() }
                    )
                }
                item(key = "row_autologin", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.BOTTOM,
                        icon = Icons.Rounded.Lock,
                        iconTint = sem.accentBlue,
                        title = "Automatické přihlášení",
                        summary = if (uiState.savedCentralAccounts.size > 1 && uiState.primaryCentralUserId.isBlank())
                            "Nejdřív zvol primární účet v přepínači účtů"
                        else "Přihlásit automaticky po spuštění aplikace",
                        checked = uiState.autoLoginEnabled,
                        onCheckedChange = viewModel::setAutoLoginEnabled
                    )
                }
            }

            // 2. Appearance and behavior
            item(key = "hdr_appearance", contentType = "header") {
                Column {
                    Spacer(sectionGap)
                    SettingsSectionHeader("Vzhled a chování")
                    Spacer(Modifier.height(8.dp))
                }
            }
            item(key = "row_theme", contentType = "dropdown") {
                val selIdx = themeModes.indexOf(uiState.themeMode).coerceAtLeast(0)
                FastDropdownRow(
                    pos = SettingCardPos.TOP,
                    icon = Icons.Rounded.DarkMode,
                    title = "Motiv vzhledu",
                    summary = "Vzhled a barevný režim aplikace",
                    options = themeLabels,
                    selectedIndex = selIdx,
                    onSelect = { idx -> viewModel.updateTheme(themeModes[idx]) }
                )
            }
            item(key = "row_bottom_nav_order", contentType = "arrow") {
                val activeOrderSummary = remember(uiState.bottomNavOrder, uiState.isGuest, uiState.canExcuse) {
                    uiState.bottomNavOrder
                        .filter { id ->
                            when (id) {
                                "chat", "transit" -> !uiState.isGuest
                                "omluvenky" -> uiState.canExcuse
                                else -> true
                            }
                        }
                        .joinToString(" · ") { navTabLabel(it) }
                }
                FastArrowRow(
                    pos = SettingCardPos.MIDDLE,
                    icon = Icons.Rounded.SwapHoriz,
                    title = "Spodní lišta",
                    summary = activeOrderSummary,
                    onClick = onOpenBottomNavEditor
                )
            }
            item(key = "row_default_tab", contentType = "dropdown") {
                val availableTabIds = remember(uiState.bottomNavOrder, uiState.isGuest, uiState.canExcuse) {
                    uiState.bottomNavOrder.filter { id ->
                        when (id) {
                            "chat", "transit" -> !uiState.isGuest
                            "omluvenky" -> uiState.canExcuse
                            else -> true
                        }
                    }.ifEmpty { listOf("dashboard") }
                }
                val availableLabels = remember(availableTabIds) {
                    availableTabIds.map { navTabLabel(it) }
                }
                val selIdx = availableTabIds.indexOf(uiState.defaultTabId).coerceAtLeast(0)
                FastDropdownRow(
                    pos = SettingCardPos.MIDDLE,
                    icon = Icons.Rounded.Home,
                    title = "Výchozí obrazovka",
                    summary = "Otevře se po spuštění aplikace",
                    options = availableLabels,
                    selectedIndex = selIdx,
                    onSelect = { idx ->
                        availableTabIds.getOrNull(idx)?.let { viewModel.updateDefaultTabId(it) }
                    }
                )
            }
            item(key = "row_menu_pages", contentType = "arrow") {
                val visibleHideableKeys = remember(uiState.canExcuse, uiState.isGuest) {
                    MenuSection.HIDEABLE_SECTIONS.filter { sec ->
                        (sec != MenuSection.OMLUVENKY || uiState.canExcuse) &&
                            (sec != MenuSection.TRANSIT || !uiState.isGuest)
                    }.map { it.key }.toSet()
                }
                val hiddenCount = uiState.hiddenMenuSections.count { it in visibleHideableKeys }
                FastArrowRow(
                    pos = SettingCardPos.MIDDLE,
                    icon = Icons.Rounded.GridView,
                    title = "Stránky v Menu",
                    summary = if (hiddenCount == 0) "Všechny zobrazeny" else "Skryto: $hiddenCount",
                    onClick = { showMenuPagesSheet = true }
                )
            }
            if (!uiState.isGuest) {
                item(key = "row_chat_placement", contentType = "dropdown") {
                    val selIdx = chatKeys.indexOf(uiState.chatPlacement).coerceAtLeast(0)
                    FastDropdownRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        iconTint = Color(0xFF8B5CF6),
                        title = "Qero Chat",
                        summary = "V liště, v menu nebo skrytý",
                        options = chatLabels,
                        selectedIndex = selIdx,
                        onSelect = { idx -> viewModel.setChatPlacement(chatKeys[idx]) }
                    )
                }
            }
            item(key = "row_default_marks", contentType = "dropdown") {
                val selIdx = if (uiState.defaultMarksView == "recent") 1 else 0
                FastDropdownRow(
                    pos = SettingCardPos.MIDDLE,
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    title = "Výchozí rozložení známek",
                    summary = "První zobrazení po otevření známek",
                    options = marksViewLabels,
                    selectedIndex = selIdx,
                    onSelect = { idx -> viewModel.updateDefaultMarksView(if (idx == 1) "recent" else "subjects") }
                )
            }
            item(key = "row_blur", contentType = "switch") {
                FastSwitchRow(
                    pos = SettingCardPos.MIDDLE,
                    icon = Icons.Rounded.BlurOn,
                    title = "Blur",
                    summary = if (shaderSupported) "Průhledné rozostření lišt" else "Vyžaduje Android 13+",
                    enabled = shaderSupported,
                    checked = uiState.enableBlur && shaderSupported,
                    onCheckedChange = viewModel::setEnableBlur
                )
            }
            item(key = "row_color_marks", contentType = "switch") {
                FastSwitchRow(
                    pos = SettingCardPos.MIDDLE,
                    icon = Icons.Rounded.Palette,
                    title = "Barevné známky",
                    summary = "Zvýrazní známky barvou podle hodnoty",
                    checked = uiState.colorMarks,
                    onCheckedChange = viewModel::setColorMarks
                )
            }
            item(key = "row_recorded", contentType = "switch") {
                FastSwitchRow(
                    pos = SettingCardPos.MIDDLE,
                    icon = Icons.Rounded.Schedule,
                    title = "Zvýraznit zapsané hodiny",
                    summary = "Obarví hodiny s vyplněným tématem výuky",
                    checked = uiState.showRecordedHighlight,
                    onCheckedChange = viewModel::setShowRecordedHighlight
                )
            }
            item(key = "row_haptics", contentType = "switch") {
                FastSwitchRow(
                    pos = SettingCardPos.BOTTOM,
                    icon = Icons.Rounded.TouchApp,
                    title = "Haptická odezva (vibrace)",
                    summary = "Jemné vibrace při podržení, splnění úkolu a důležitých akcích",
                    checked = uiState.hapticsEnabled,
                    onCheckedChange = viewModel::setHapticsEnabled
                )
            }

            // 3. Dashboard widgets and elements
            item(key = "hdr_widgets", contentType = "header") {
                Column {
                    Spacer(sectionGap)
                    SettingsSectionHeader("Widgety a prvky na stránce")
                    Spacer(Modifier.height(8.dp))
                }
            }
            if (windowLayout.isExpandedWidth) {
                item(key = "row_w_editor", contentType = "arrow") {
                    val activeCount = remember(uiState.widgetsPrefs) {
                        uiState.widgetsPrefs.effectiveLayout().size
                    }
                    FastArrowRow(
                        pos = SettingCardPos.TOP,
                        icon = Icons.Rounded.GridView,
                        title = "Editor widgetů na Přehledu",
                        summary = "$activeCount aktivních · náhled vedle rozvrhu",
                        onClick = { showWidgetEditor = true }
                    )
                }
            } else {
                item(key = "row_w_avg", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.TOP,
                        icon = Icons.Rounded.BarChart,
                        title = "Průměr na Přehledu",
                        summary = "Dlaždice celkového průměru známek",
                        checked = uiState.widgetsPrefs.showAverage,
                        onCheckedChange = { next ->
                            viewModel.setWidgetsPrefs(
                                uiState.widgetsPrefs.copy(showAverage = next),
                                if (next) "Widget Průměr zobrazen" else "Widget Průměr skryt"
                            )
                        }
                    )
                }
                item(key = "row_w_hw", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.Rounded.CheckBox,
                        title = "Úkoly na Přehledu",
                        summary = "Dlaždice s počtem nesplněných úkolů",
                        checked = uiState.widgetsPrefs.showHomeworks,
                        onCheckedChange = { next ->
                            viewModel.setWidgetsPrefs(
                                uiState.widgetsPrefs.copy(showHomeworks = next),
                                if (next) "Widget Úkoly zobrazen" else "Widget Úkoly skryt"
                            )
                        }
                    )
                }
                item(key = "row_w_perm", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.Rounded.CalendarMonth,
                        title = "Tlačítko „Stálý rozvrh“",
                        summary = "Přepínání mezi aktuálním týdnem a stálým rozvrhem",
                        checked = uiState.widgetsPrefs.showPermanentBtn,
                        onCheckedChange = { next ->
                            viewModel.setWidgetsPrefs(
                                uiState.widgetsPrefs.copy(showPermanentBtn = next),
                                if (next) "Tlačítko Stálý rozvrh zobrazeno" else "Tlačítko Stálý rozvrh skryto"
                            )
                        }
                    )
                }
                item(key = "row_w_dl", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.Rounded.Download,
                        title = "Tlačítko „Stáhnout rozvrh“",
                        summary = "Export rozvrhu jako obrázek přímo z Přehledu",
                        checked = uiState.widgetsPrefs.showDownloadBtn,
                        onCheckedChange = { next ->
                            viewModel.setWidgetsPrefs(
                                uiState.widgetsPrefs.copy(showDownloadBtn = next),
                                if (next) "Tlačítko Stáhnout rozvrh zobrazeno" else "Tlačítko Stáhnout rozvrh skryto"
                            )
                        }
                    )
                }
                item(key = "row_w_transit", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.Rounded.DirectionsBus,
                        iconTint = Color(0xFF06B6D4),
                        title = "Widget „Spoje“",
                        summary = "Rychlý odkaz na odjezdy pod rozvrhem",
                        checked = uiState.widgetsPrefs.showTransit,
                        onCheckedChange = { next ->
                            viewModel.setWidgetsPrefs(
                                uiState.widgetsPrefs.copy(showTransit = next),
                                if (next) "Widget Spoje zobrazen" else "Widget Spoje skryt"
                            )
                        }
                    )
                }
                item(key = "row_w_meal", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.Rounded.Restaurant,
                        title = "Widget „Jídelna“",
                        summary = "Objednaný oběd a kredit pod rozvrhem",
                        checked = uiState.widgetsPrefs.showMeal,
                        onCheckedChange = { next ->
                            viewModel.setWidgetsPrefs(
                                uiState.widgetsPrefs.copy(showMeal = next),
                                if (next) "Widget Jídelna zobrazen" else "Widget Jídelna skryt"
                            )
                        }
                    )
                }
            }
            item(key = "row_w_tips", contentType = "switch") {
                FastSwitchRow(
                    pos = SettingCardPos.BOTTOM,
                    icon = Icons.Rounded.Lightbulb,
                    title = "Karta tipů „Víš, že…?“",
                    summary = "Zobrazovat tipy a průvodce v Menu",
                    checked = !uiState.hideTips,
                    onCheckedChange = { show -> viewModel.setHideTips(!show) }
                )
            }

            // 4. Calculations and simulator
            item(key = "hdr_calc", contentType = "header") {
                Column {
                    Spacer(sectionGap)
                    SettingsSectionHeader("Výpočty a Simulátor")
                    Spacer(Modifier.height(8.dp))
                }
            }
            item(key = "row_point_marks", contentType = "switch") {
                FastSwitchRow(
                    pos = SettingCardPos.TOP,
                    icon = Icons.Rounded.Percent,
                    title = "Bodové známky v průměru",
                    summary = "Zahrnout testy v % do celkového průměru",
                    checked = uiState.includePointMarks,
                    onCheckedChange = viewModel::setIncludePointMarks
                )
            }
            item(key = "row_sim_weight", contentType = "stepper") {
                SettingsStepperRow(
                    pos = SettingCardPos.BOTTOM,
                    icon = Icons.Rounded.Calculate,
                    title = "Výchozí váha simulátoru",
                    summary = "Váha nově přidané simulované známky",
                    value = uiState.defaultSimWeight,
                    minValue = 1,
                    maxValue = 100,
                    onValueChange = viewModel::setDefaultSimWeight
                )
            }

            // 5. Privacy and security
            item(key = "hdr_privacy", contentType = "header") {
                Column {
                    Spacer(sectionGap)
                    SettingsSectionHeader("Soukromí a zabezpečení")
                    Spacer(Modifier.height(8.dp))
                }
            }
            item(key = "row_blur_name", contentType = "switch") {
                FastSwitchRow(
                    pos = SettingCardPos.TOP,
                    icon = Icons.Rounded.VisibilityOff,
                    title = "Skrýt jméno uživatele",
                    summary = "Skryje nebo nahradí jméno uživatele v horní hlavičce",
                    checked = uiState.blurName,
                    onCheckedChange = viewModel::setBlurName
                )
            }
            if (uiState.blurName) {
                item(key = "row_custom_name", contentType = "arrow") {
                    FastArrowRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.Rounded.Edit,
                        title = "Vlastní jméno",
                        summary = uiState.customDisplayName.ifBlank { "Skryto (např. Pepa Novák)" },
                        onClick = {
                            customNameDraft = uiState.customDisplayName
                            showCustomNameSheet = true
                        }
                    )
                }
            }
            item(key = "row_blur_marks", contentType = "switch") {
                FastSwitchRow(
                    pos = if (biometricAvailable) SettingCardPos.MIDDLE else SettingCardPos.BOTTOM,
                    icon = Icons.Rounded.VisibilityOff,
                    title = "Rozostření známek",
                    summary = "Skryje známky a průměry – klepnutím na ně je dočasně zobrazíš",
                    checked = uiState.privacyBlur,
                    onCheckedChange = viewModel::setPrivacyBlur
                )
            }
            if (biometricAvailable) {
                item(key = "row_biometric", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.BOTTOM,
                        icon = Icons.Rounded.Lock,
                        title = "Zamykání aplikace",
                        summary = "Vyžadovat biometriku při startu i návratu",
                        checked = uiState.biometricLock,
                        onCheckedChange = { next ->
                            val activity = context.findFragmentActivity()
                            if (activity == null) {
                                viewModel.notifyToast("Biometrické ověření není dostupné", isError = true)
                            } else {
                                DeviceSupport.authenticate(
                                    activity = activity,
                                    title = if (next) "Zapnout zamykání aplikace" else "Vypnout zamykání aplikace",
                                    subtitle = "Ověř svou identitu pro změnu nastavení zámku",
                                    onSuccess = { viewModel.setBiometricLock(next) },
                                    onError = { msg -> viewModel.notifyToast(msg, isError = true) }
                                )
                            }
                        }
                    )
                }
            }

            // 6. Account notifications on this device
            if (!uiState.isGuest) {
                item(key = "hdr_notif", contentType = "header") {
                    Column {
                        Spacer(sectionGap)
                        val badgeName = uiState.centralUser?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                            ?: activeSchool?.name?.takeIf { it.isNotBlank() }
                        SettingsSectionHeader("Notifikace účtu na tomto zařízení", badge = badgeName)
                        Spacer(Modifier.height(8.dp))
                    }
                }
                item(key = "row_n_enabled", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.TOP,
                        icon = Icons.Rounded.Notifications,
                        title = "Povolit notifikace pro tento účet",
                        summary = "Ztlumí nebo povolí všechna oznámení tohoto účtu jen na tomto zařízení",
                        checked = notif.enabled,
                        onCheckedChange = {
                            viewModel.updateNotifConfig(
                                notif.copy(enabled = it),
                                if (it) "Notifikace účtu zapnuty" else "Notifikace účtu ztlumeny"
                            )
                        }
                    )
                }
                item(key = "row_n_marks", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.Rounded.Star,
                        title = "Nové známky",
                        enabled = notif.enabled,
                        checked = notif.notifMarks,
                        onCheckedChange = {
                            viewModel.updateNotifConfig(
                                notif.copy(notifMarks = it),
                                if (it) "Upozornění na nové známky zapnuta" else "Upozornění na nové známky vypnuta"
                            )
                        }
                    )
                }
                item(key = "row_n_tasks", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.Rounded.CheckBox,
                        title = "Domácí úkoly",
                        enabled = notif.enabled,
                        checked = notif.notifTasks,
                        onCheckedChange = {
                            viewModel.updateNotifConfig(
                                notif.copy(notifTasks = it),
                                if (it) "Upozornění na úkoly zapnuta" else "Upozornění na úkoly vypnuta"
                            )
                        }
                    )
                }
                item(key = "row_n_msg", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.Rounded.Email,
                        title = "Zprávy v Komens",
                        enabled = notif.enabled,
                        checked = notif.notifMessages,
                        onCheckedChange = {
                            viewModel.updateNotifConfig(
                                notif.copy(notifMessages = it),
                                if (it) "Upozornění na zprávy Komens zapnuta" else "Upozornění na zprávy Komens vypnuta"
                            )
                        }
                    )
                }
                item(key = "row_n_lesson", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.Rounded.Alarm,
                        title = "Oznámení o další hodině",
                        summary = "Připomene předmět a učebnu před začátkem hodiny",
                        enabled = notif.enabled,
                        checked = notif.notifNextLesson,
                        onCheckedChange = {
                            viewModel.updateNotifConfig(
                                notif.copy(notifNextLesson = it),
                                if (it) "Oznámení o další hodině zapnuto" else "Oznámení o další hodině vypnuto"
                            )
                        }
                    )
                }
                if (notif.enabled && notif.notifNextLesson) {
                    item(key = "row_n_lesson_mins", contentType = "chips") {
                        var customMinsText by remember(notif.notifNextLessonMinutes) {
                            mutableStateOf(notif.notifNextLessonMinutes.toString())
                        }
                        val normalizeCustomMins: () -> Unit = {
                            val parsed = customMinsText.toIntOrNull()?.coerceIn(1, 60) ?: notif.notifNextLessonMinutes
                            customMinsText = parsed.toString()
                            if (parsed != notif.notifNextLessonMinutes) {
                                viewModel.updateNotifConfig(
                                    notif.copy(notifNextLessonMinutes = parsed),
                                    "Předstih nastaven na $parsed min"
                                )
                            }
                        }
                        FastSettingContainer(pos = SettingCardPos.MIDDLE) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Jak dlouho předem",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MiuixTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "Rychlá volba nebo vlastní hodnota (1–60 min)",
                                            fontSize = 11.5.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(62.dp)
                                                .height(38.dp)
                                                .background(
                                                    MiuixTheme.colorScheme.surfaceContainerHigh,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .border(
                                                    1.dp,
                                                    MiuixTheme.colorScheme.outline.copy(alpha = 0.25f),
                                                    RoundedCornerShape(10.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicTextField(
                                                value = customMinsText,
                                                onValueChange = { raw ->
                                                    val digits = raw.filter { it.isDigit() }.take(2)
                                                    customMinsText = digits
                                                    val parsed = digits.toIntOrNull()
                                                    if (parsed != null && parsed in 1..60 && parsed != notif.notifNextLessonMinutes) {
                                                        viewModel.updateNotifConfig(
                                                            notif.copy(notifNextLessonMinutes = parsed)
                                                        )
                                                    }
                                                },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Number,
                                                    imeAction = ImeAction.Done
                                                ),
                                                keyboardActions = KeyboardActions(onDone = { normalizeCustomMins() }),
                                                textStyle = TextStyle(
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MiuixTheme.colorScheme.onSurface,
                                                    textAlign = TextAlign.Center
                                                ),
                                                cursorBrush = SolidColor(sem.accentBlue),
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)
                                            )
                                        }
                                        Text(
                                            "min",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(5, 10, 15, 20, 30).forEach { mins ->
                                        val active = notif.notifNextLessonMinutes == mins
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(
                                                    if (active) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh,
                                                    RoundedCornerShape(11.dp)
                                                )
                                                .clickable {
                                                    haptic("tick")
                                                    customMinsText = mins.toString()
                                                    viewModel.updateNotifConfig(
                                                        notif.copy(notifNextLessonMinutes = mins),
                                                        "Předstih nastaven na $mins min"
                                                    )
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "$mins min",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) Color.White else MiuixTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "row_n_weight", contentType = "stepper") {
                    SettingsStepperRow(
                        pos = SettingCardPos.MIDDLE,
                        icon = Icons.Rounded.BarChart,
                        title = "Minimální váha",
                        summary = "Upozornit pouze na známky s touto nebo vyšší váhou",
                        value = notif.notifWeightThreshold.roundToInt().coerceIn(1, 100),
                        minValue = 1,
                        maxValue = 100,
                        enabled = notif.enabled,
                        onValueChange = { w ->
                            viewModel.updateNotifConfig(
                                notif.copy(notifWeightThreshold = w.toFloat()),
                                "Minimální váha oznámení: $w"
                            )
                        }
                    )
                }
                item(key = "row_n_quiet", contentType = "switch") {
                    FastSwitchRow(
                        pos = SettingCardPos.BOTTOM,
                        icon = Icons.Rounded.Bedtime,
                        title = "Noční klid",
                        summary = "Ztišit upozornění mezi 22:00 a 06:00",
                        enabled = notif.enabled,
                        checked = notif.notifQuietHours,
                        onCheckedChange = {
                            viewModel.updateNotifConfig(
                                notif.copy(notifQuietHours = it),
                                if (it) "Noční klid zapnut (22:00–06:00)" else "Noční klid vypnut"
                            )
                        }
                    )
                }

                // 7. Integrace
                item(key = "hdr_integrations", contentType = "header") {
                    Column {
                        Spacer(sectionGap)
                        SettingsSectionHeader("Integrace")
                        Spacer(Modifier.height(8.dp))
                    }
                }
                item(key = "card_school_int", contentType = "card") {
                    FastSettingContainer(pos = SettingCardPos.TOP) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    SettingSquircleIcon(Icons.Rounded.School, sem.accentBlue)
                                    Column {
                                        Text("Škola (Bakaláři / EduPage)", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                        Text(
                                            "Rozvrh, známky, absence a zprávy",
                                            fontSize = 12.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                    }
                                }
                                if (activeSchool != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = sem.accentBlue.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = if (activeSchool.provider == "edupage") "EDUPAGE" else "BAKALÁŘI",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = sem.accentBlue,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            if (activeSchool != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(sem.accentBlue.copy(alpha = 0.08f))
                                        .border(1.dp, sem.accentBlue.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val hasFakeName = uiState.blurName && uiState.customDisplayName.isNotBlank()
                                        Text(
                                            text = if (hasFakeName) uiState.customDisplayName else activeSchool.name.ifBlank { activeSchool.username },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            modifier = if (uiState.blurName && !hasFakeName) Modifier.blur(6.dp) else Modifier
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                activeSchool.username.takeIf { it.isNotBlank() },
                                                activeSchool.className.takeIf { it.isNotBlank() }
                                            ).joinToString(" · "),
                                            fontSize = 11.5.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(onClick = { viewModel.openAccountSwitcher() }) {
                                            Text("Změnit", fontSize = 11.5.sp)
                                        }
                                        Button(onClick = { viewModel.removeSchoolAccount(activeSchool.id) }) {
                                            Text("Odpojit", fontSize = 11.5.sp, color = sem.danger)
                                        }
                                    }
                                }
                            } else {
                                val primaryBg = if (sem.isDark) Color.White else Color(0xFF18181B)
                                val primaryFg = if (sem.isDark) Color(0xFF09090B) else Color.White
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(primaryBg, RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptic("tick")
                                            viewModel.openSchoolLinkSheet()
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Připojit školní účet",
                                        color = primaryFg,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
                if (activeSchool != null) {
                    item(key = "row_int_sync", contentType = "switch") {
                        FastSwitchRow(
                            pos = SettingCardPos.MIDDLE,
                            icon = Icons.Rounded.Sync,
                            title = "Sync nastavení",
                            summary = "Synchronizovat nastavení mezi zařízeními přes účet Student+",
                            checked = activeSchool.syncSettingsEnabled,
                            onCheckedChange = { viewModel.toggleAccountSync(activeSchool.id) }
                        )
                    }
                }
                item(key = "row_int_strava", contentType = "arrow") {
                    FastArrowRow(
                        pos = SettingCardPos.BOTTOM,
                        icon = Icons.Rounded.Restaurant,
                        iconTint = Color(0xFFF97316),
                        title = "Strava.cz",
                        summary = if (uiState.stravaSummary.isLinked) {
                            "${uiState.stravaSummary.jmeno} · č. ${uiState.stravaSummary.cislo}".trim(' ', '·')
                        } else {
                            "Přihlášení a správa jídelny"
                        },
                        onClick = { viewModel.openMenuSection(MenuSection.STRAVA) }
                    )
                }
            }

            // 8. Data and backup
            item(key = "sec_backup", contentType = "card") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(sectionGap)
                    SettingsSectionHeader("Data a Záloha")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                haptic("tick")
                                createBackupLauncher.launch("studentplus-zaloha.json")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exportovat", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Button(
                            onClick = {
                                haptic("tick")
                                openBackupLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Importovat", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                    Button(
                        onClick = {
                            haptic("medium")
                            viewModel.clearLocalCache()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = sem.danger, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Vymazat mezipaměť", color = sem.danger, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Aplikace (APK update)
            item(key = "hdr_app", contentType = "header") {
                Column {
                    Spacer(sectionGap)
                    SettingsSectionHeader("Aplikace")
                    Spacer(Modifier.height(8.dp))
                }
            }
            val hasApkUpdate = uiState.latestRelease != null &&
                (!uiState.latestRelease.apkUrl.isNullOrBlank() || !uiState.latestRelease.downloadUrl.isNullOrBlank())
            item(key = "row_app_check", contentType = "arrow") {
                FastArrowRow(
                    pos = if (hasApkUpdate) SettingCardPos.TOP else SettingCardPos.SINGLE,
                    icon = Icons.Rounded.SystemUpdate,
                    title = "Zkontrolovat aktualizace APK",
                    summary = uiState.updateProgress?.let { "Stahuji aktualizaci ($it %)…" }
                        ?: "Aktuální verze ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    onClick = { viewModel.checkForUpdates(silent = false) }
                )
            }
            if (hasApkUpdate) {
                item(key = "row_app_install", contentType = "arrow") {
                    FastArrowRow(
                        pos = SettingCardPos.BOTTOM,
                        icon = Icons.Rounded.Download,
                        iconTint = sem.positive,
                        title = "Stáhnout a nainstalovat aktualizaci",
                        summary = "Verze ${uiState.latestRelease?.version?.ifBlank { uiState.latestRelease.tag }.orEmpty()}",
                        onClick = viewModel::installLatestRelease
                    )
                }
            }

            // 9. Kontrola nad daty
            if (!uiState.isGuest) {
                item(key = "sec_data_control", contentType = "card") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Spacer(sectionGap)
                        SettingsSectionHeader("Kontrola nad daty")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(sem.danger.copy(alpha = 0.08f))
                                .border(1.dp, sem.danger.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Smazat účet a všechna data",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = sem.danger
                            )
                            Text(
                                "Trvale odstraní tvůj centrální účet Student+, všechny aktivní relace, připojené školy, propojení se Strava.cz i uložené preference. Tuto akci nelze vrátit zpět.",
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(sem.danger.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                    .border(1.dp, sem.danger.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic("medium")
                                        showDeleteConfirm = true
                                        deleteConfirmChecked = false
                                        deletePassword = ""
                                        deleteAccountError = null
                                    }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Smazat účet a všechna data",
                                    color = sem.danger,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        DeleteAccountFullscreenDialog(
            username = uiState.centralUser?.username ?: "student",
            password = deletePassword,
            onPasswordChange = {
                deletePassword = it
                deleteAccountError = null
            },
            confirmed = deleteConfirmChecked,
            onConfirmedChange = { deleteConfirmChecked = it },
            isDeleting = isDeletingAccount,
            error = deleteAccountError,
            onDismiss = {
                if (!isDeletingAccount) {
                    showDeleteConfirm = false
                    deleteConfirmChecked = false
                    deletePassword = ""
                    deleteAccountError = null
                }
            },
            onConfirmDelete = {
                if (!deleteConfirmChecked) {
                    deleteAccountError = "Potvrď zaškrtnutím, že rozumíš nevratnosti smazání."
                    return@DeleteAccountFullscreenDialog
                }
                if (deletePassword.isEmpty()) {
                    deleteAccountError = "Pro potvrzení smazání zadej své heslo."
                    return@DeleteAccountFullscreenDialog
                }
                isDeletingAccount = true
                deleteAccountError = null
                viewModel.deleteCentralAccount(deletePassword) { ok, err ->
                    isDeletingAccount = false
                    if (ok) {
                        showDeleteConfirm = false
                        deleteConfirmChecked = false
                        deletePassword = ""
                    } else {
                        deleteAccountError = err
                    }
                }
            }
        )
    }

    TabletWidgetEditorDialog(
        show = showWidgetEditor,
        uiState = uiState,
        isTabletWidth = windowLayout.isTabletWidth,
        onSave = { updated ->
            viewModel.setWidgetsPrefs(uiState.widgetsPrefs.withLayout(updated), "Rozložení widgetů uloženo")
            showWidgetEditor = false
        },
        onDismiss = { showWidgetEditor = false }
    )

    val sheetBg = if (sem.isDark) Color.Black else Color.White

    OverlayBottomSheet(
        show = showMenuPagesSheet,
        title = "Stránky v Menu",
        backgroundColor = sheetBg,
        onDismissRequest = { showMenuPagesSheet = false }
    ) {
        val dividerCol = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
        val rowBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFF6F7FA)
        val items = remember(uiState.canExcuse, uiState.isGuest) {
            buildList {
                add(MenuSection.KOMENS to Icons.Rounded.Email)
                add(MenuSection.HISTORY to Icons.Rounded.History)
                add(MenuSection.ABSENCE to Icons.Rounded.EventBusy)
                add(MenuSection.MEASURES to Icons.Rounded.Star)
                if (uiState.canExcuse) add(MenuSection.OMLUVENKY to Icons.Rounded.EditNote)
                add(MenuSection.STRAVA to Icons.Rounded.Restaurant)
                if (!uiState.isGuest) add(MenuSection.TRANSIT to Icons.Rounded.DirectionsBus)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Podržením dlaždice v Menu ji můžeš kdykoli skrýt.",
                fontSize = 12.5.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(rowBg, RoundedCornerShape(14.dp))
                    .border(0.75.dp, dividerCol, RoundedCornerShape(14.dp))
            ) {
                items.forEachIndexed { idx, (section, icon) ->
                    if (idx > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.6.dp)
                                .background(dividerCol)
                        )
                    }
                    val visible = section.key !in uiState.hiddenMenuSections
                    val trackColor = if (visible) sem.accentBlue
                        else if (sem.isDark) Color.White.copy(alpha = 0.16f)
                        else Color(0xFFCBD5E1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic("tick")
                                viewModel.setMenuSectionHidden(section, visible)
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (visible) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = section.title,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (visible) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(26.dp)
                                .background(trackColor, pillShape)
                                .padding(3.dp),
                            contentAlignment = if (visible) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(Color.White, CircleShape)
                            )
                        }
                    }
                }
            }
            if (uiState.hiddenMenuSections.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(rowBg)
                        .border(0.75.dp, dividerCol, RoundedCornerShape(12.dp))
                        .clickable {
                            haptic("tick")
                            viewModel.showAllMenuSections()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Zobrazit vše",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    OverlayBottomSheet(
        show = showCustomNameSheet,
        title = "Vlastní jméno",
        backgroundColor = sheetBg,
        onDismissRequest = { showCustomNameSheet = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Zobrazí se místo tvého skutečného jména, když máš zapnuté skrytí jména.",
                fontSize = 12.5.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFF4F6FA), RoundedCornerShape(12.dp))
                    .border(
                        width = 1.dp,
                        color = if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (customNameDraft.isEmpty()) {
                    Text(
                        text = "Např. Pepa Novák",
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.6f)
                    )
                }
                BasicTextField(
                    value = customNameDraft,
                    onValueChange = { if (it.length <= 48) customNameDraft = it },
                    singleLine = true,
                    textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(sem.accentBlue),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Pepa Novák", "Jan Novák", "Karel Vomáčka").forEach { preset ->
                    val active = customNameDraft.trim() == preset
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (active) sem.accentBlue.copy(alpha = 0.18f)
                                else if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer
                                else Color(0xFFF1F5F9)
                            )
                            .border(
                                width = 1.dp,
                                color = if (active) sem.accentBlue.copy(alpha = 0.45f) else Color.Transparent,
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable {
                                haptic("tick")
                                customNameDraft = preset
                            }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preset,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) sem.accentBlue else MiuixTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFF1F5F9))
                        .clickable {
                            haptic("tick")
                            viewModel.setCustomDisplayName("")
                            showCustomNameSheet = false
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Jen skrýt", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurface)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(sem.accentBlue)
                        .clickable {
                            haptic("confirm")
                            viewModel.setCustomDisplayName(customNameDraft)
                            showCustomNameSheet = false
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Uložit", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}


@Composable
private fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String = "",
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val sem = LocalStudentColors.current
    val bg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color.White
    val border = if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.10f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bg, RoundedCornerShape(10.dp))
                .border(1.dp, border, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (value.isEmpty() && label.isNotBlank()) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                visualTransformation = visualTransformation,
                textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 13.5.sp),
                cursorBrush = SolidColor(sem.accentBlue),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DeleteAccountFullscreenDialog(
    username: String,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmed: Boolean,
    onConfirmedChange: (Boolean) -> Unit,
    isDeleting: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val isDark = sem.isDark
    val screenBg = if (isDark) Color(0xFF0A0A0D) else Color(0xFFF6F6F8)
    val titleColor = if (isDark) Color.White else Color(0xFF18181B)
    val bodyColor = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF52525B)
    val subColor = if (isDark) Color.White.copy(alpha = 0.48f) else Color(0xFF71717A)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val fieldBg = if (isDark) Color(0xFF141419) else Color.White
    val canSubmit = confirmed && password.isNotEmpty() && !isDeleting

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
            @Suppress("DEPRECATION")
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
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
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Minimalist top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Smazat účet",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f))
                        .clickable(enabled = !isDeleting) {
                            haptic("tick")
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Zavřít",
                        tint = titleColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(dividerColor)
            )

            // Scrollable body stays above the keyboard on every screen height.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Trvalé smazání účtu @$username",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor
                    )
                    Text(
                        text = "Tato akce je nevratná. Po potvrzení dojde k odstranění následujících dat:",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = bodyColor
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    val items = listOf(
                        "Účet Student+ a aktivní relace",
                        "Připojené školní tokeny a notifikační hashe",
                        "Propojení se Strava.cz a uložený token pro Qero Chat (samotný účet Qero se nemaže)",
                        "Synchronizovaná nastavení a token zařízení (FCM)",
                        "Veškerá lokální mezipaměť v tomto zařízení"
                    )
                    items.forEachIndexed { idx, line ->
                        if (idx > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(dividerColor)
                            )
                        }
                        Text(
                            text = line,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = bodyColor,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }

                // Explicit confirmation checkbox
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(fieldBg)
                        .border(1.dp, dividerColor, RoundedCornerShape(12.dp))
                        .clickable(enabled = !isDeleting) {
                            haptic("tick")
                            onConfirmedChange(!confirmed)
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(
                                if (confirmed) sem.danger else Color.Transparent,
                                RoundedCornerShape(6.dp)
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (confirmed) sem.danger else subColor,
                                shape = RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (confirmed) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = "Rozumím, že smazání je trvalé a nelze ho vrátit zpět.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = titleColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Heslo ke Student+ pro potvrzení",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = subColor
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(fieldBg, RoundedCornerShape(12.dp))
                            .border(1.dp, dividerColor, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        if (password.isEmpty()) {
                            Text(
                                text = "Zadej své heslo",
                                fontSize = 14.sp,
                                color = subColor.copy(alpha = 0.7f)
                            )
                        }
                        BasicTextField(
                            value = password,
                            onValueChange = onPasswordChange,
                            enabled = !isDeleting,
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            textStyle = TextStyle(color = titleColor, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(sem.danger),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (!error.isNullOrBlank()) {
                    Text(
                        text = error,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = sem.danger
                    )
                }

                Spacer(Modifier.height(4.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (canSubmit) sem.danger else sem.danger.copy(alpha = 0.28f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = canSubmit) {
                                haptic("medium")
                                onConfirmDelete()
                            }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isDeleting) "Mažu účet…" else "Trvale smazat účet",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = if (canSubmit || isDeleting) 1f else 0.65f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isDeleting) {
                                haptic("tick")
                                onDismiss()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Zrušit",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = subColor
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BottomNavEditorSheet(
    show: Boolean,
    uiState: AppUiState,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val sheetBg = if (sem.isDark) Color.Black else Color.White

    OverlayBottomSheet(
        show = show,
        title = "Spodní lišta",
        backgroundColor = sheetBg,
        onDismissRequest = onDismiss
    ) {
        val iconMap = remember {
            mapOf(
                "dashboard" to Icons.Rounded.Home,
                "marks" to Icons.Rounded.School,
                "homeworks" to Icons.Rounded.Checklist,
                "komens" to Icons.Rounded.Email,
                "strava" to Icons.Rounded.Restaurant,
                "transit" to Icons.Rounded.DirectionsBus,
                "absence" to Icons.Rounded.EventBusy,
                "history" to Icons.Rounded.History,
                "measures" to Icons.Rounded.Star,
                "omluvenky" to Icons.Rounded.EditNote,
                "chat" to Icons.AutoMirrored.Rounded.Chat,
                "menu" to Icons.Rounded.Menu
            )
        }
        val activeIds = remember(uiState.bottomNavOrder, uiState.isGuest, uiState.canExcuse) {
            uiState.bottomNavOrder.filter { id ->
                when (id) {
                    "chat", "transit" -> !uiState.isGuest
                    "omluvenky" -> uiState.canExcuse
                    else -> true
                }
            }
        }
        var draftOrder by remember { mutableStateOf(activeIds) }
        var draggingId by remember { mutableStateOf<String?>(null) }
        var dragOffsetY by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(activeIds, draggingId) {
            if (draggingId == null) {
                draftOrder = activeIds
            }
        }
        val effectiveDefaultId = if (uiState.defaultTabId in draftOrder) uiState.defaultTabId else "dashboard"
        val availableIds = remember(draftOrder, uiState.isGuest, uiState.canExcuse) {
            ALL_BOTTOM_NAV_TAB_IDS.filter { id ->
                id !in draftOrder && when (id) {
                    "chat", "transit" -> !uiState.isGuest
                    "omluvenky" -> uiState.canExcuse
                    else -> true
                }
            }
        }
        val isFull = draftOrder.size >= MAX_BOTTOM_NAV_TABS
        val dividerCol = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
        val rowBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFF6F7FA)
        val dragRowBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainerHighest else Color.White
        val previewBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFF1F3F7)
        val activePillBg = if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
        val rowHeightDp = 52.dp
        val rowHeightPx = with(LocalDensity.current) { rowHeightDp.toPx() }
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState, enabled = draggingId == null)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live interactive preview of the bottom bar; tap any tab to set it as startup screen.
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(previewBg, RoundedCornerShape(16.dp))
                        .border(0.75.dp, dividerCol, RoundedCornerShape(16.dp))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    draftOrder.forEach { id ->
                        val icon = iconMap[id] ?: Icons.Rounded.GridView
                        val label = navTabLabel(id)
                        val isDefault = id == effectiveDefaultId
                        val tint = if (isDefault) MiuixTheme.colorScheme.onSurface
                        else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.72f)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDefault) activePillBg else Color.Transparent)
                                .clickable {
                                    haptic("tick")
                                    viewModel.updateDefaultTabId(id)
                                }
                                .padding(vertical = 7.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (isDefault) FontWeight.SemiBold else FontWeight.Normal,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Text(
                    text = "Klepnutím v náhledu nastavíš výchozí obrazovku (${navTabLabel(effectiveDefaultId)})",
                    fontSize = 11.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Text(
                text = "Aktivní v liště (${draftOrder.size}/$MAX_BOTTOM_NAV_TABS) · tažením změň pořadí",
                fontSize = 12.5.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(rowBg, RoundedCornerShape(14.dp))
                    .border(0.75.dp, dividerCol, RoundedCornerShape(14.dp))
            ) {
                draftOrder.forEachIndexed { idx, id ->
                    androidx.compose.runtime.key(id) {
                        val icon = iconMap[id] ?: Icons.Rounded.GridView
                        val label = navTabLabel(id)
                        val isRequired = id in REQUIRED_BOTTOM_NAV_TABS
                        val isDefault = id == effectiveDefaultId
                        val isDragging = draggingId == id
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(rowHeightDp)
                                .zIndex(if (isDragging) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragOffsetY else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                    shadowElevation = if (isDragging) 14f else 0f
                                    shape = RoundedCornerShape(if (isDragging) 12.dp else 0.dp)
                                    clip = isDragging
                                }
                                .background(if (isDragging) dragRowBg else Color.Transparent)
                        ) {
                            if (idx > 0 && !isDragging) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .height(0.6.dp)
                                        .background(dividerCol)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 12.dp, end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .pointerInput(id) {
                                            detectVerticalDragGestures(
                                                onDragStart = {
                                                    draggingId = id
                                                    dragOffsetY = 0f
                                                    haptic("medium")
                                                },
                                                onDragEnd = {
                                                    val finalOrder = draftOrder
                                                    draggingId = null
                                                    dragOffsetY = 0f
                                                    viewModel.setBottomNavOrder(finalOrder)
                                                },
                                                onDragCancel = {
                                                    draggingId = null
                                                    dragOffsetY = 0f
                                                    draftOrder = activeIds
                                                },
                                                onVerticalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffsetY += dragAmount
                                                    val curIdx = draftOrder.indexOf(id)
                                                    if (curIdx >= 0) {
                                                        val steps = (dragOffsetY / rowHeightPx).roundToInt()
                                                        val targetIdx = (curIdx + steps).coerceIn(0, draftOrder.lastIndex)
                                                        if (targetIdx != curIdx) {
                                                            val next = draftOrder.toMutableList()
                                                            val moved = next.removeAt(curIdx)
                                                            next.add(targetIdx, moved)
                                                            draftOrder = next
                                                            dragOffsetY -= (targetIdx - curIdx) * rowHeightPx
                                                            haptic("tick")
                                                        }
                                                    }
                                                }
                                            )
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "Přesunout",
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = if (isDragging) 1f else 0.7f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = label,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MiuixTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isDefault) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(activePillBg)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "Výchozí",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                                if (isRequired) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Pevná záložka",
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .size(15.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                                            .clickable {
                                                val next = draftOrder.filterNot { it == id }
                                                draftOrder = next
                                                haptic("tick")
                                                viewModel.setBottomNavOrder(next)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Odebrat",
                                            tint = MiuixTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (availableIds.isNotEmpty()) {
                Text(
                    text = if (isFull) "Přidat do lišty (plno $MAX_BOTTOM_NAV_TABS/$MAX_BOTTOM_NAV_TABS – nejdřív odeber jinou)" else "Přidat do lišty",
                    fontSize = 12.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableIds.forEach { id ->
                        val icon = iconMap[id] ?: Icons.Rounded.GridView
                        val label = navTabLabel(id)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(rowBg)
                                .border(0.75.dp, dividerCol, RoundedCornerShape(12.dp))
                                .alpha(if (isFull) 0.45f else 1f)
                                .clickable(enabled = !isFull) {
                                    val next = draftOrder.toMutableList()
                                    val menuPos = next.indexOf("menu")
                                    if (menuPos >= 0) next.add(menuPos, id) else next.add(id)
                                    draftOrder = next
                                    haptic("tick")
                                    viewModel.setBottomNavOrder(next)
                                }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Přidat",
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
            if (activeIds != DEFAULT_BOTTOM_NAV_ORDER || effectiveDefaultId != "dashboard") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(rowBg)
                        .border(0.75.dp, dividerCol, RoundedCornerShape(12.dp))
                        .clickable {
                            haptic("tick")
                            viewModel.resetBottomNavOrder()
                            if (uiState.defaultTabId != "dashboard") {
                                viewModel.updateDefaultTabId("dashboard")
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Obnovit výchozí",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
