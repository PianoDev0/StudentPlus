package cz.jonas.bakaplus.ui.screens.menu

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import cz.jonas.bakaplus.R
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.repository.HIDEABLE_MENU_SECTION_KEYS
import cz.jonas.bakaplus.data.repository.MAX_BOTTOM_NAV_TABS
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.components.ContextMenuAction
import cz.jonas.bakaplus.ui.components.ContextMenuState
import cz.jonas.bakaplus.ui.components.FastCard
import cz.jonas.bakaplus.ui.components.LocalWindowLayout
import cz.jonas.bakaplus.ui.components.StudentContextMenuSheet
import cz.jonas.bakaplus.ui.navigation.enforceHorizontalSwipeAngle
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.MenuSection
import cz.jonas.bakaplus.widget.MealWidgetProvider
import cz.jonas.bakaplus.widget.TimetableWidgetProvider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

private data class MenuTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val section: MenuSection
)

@Composable
fun MenuPage(
    uiState: AppUiState,
    bottomPadding: PaddingValues,
    onOpenSection: (MenuSection) -> Unit,
    onOpenAccountSwitcher: () -> Unit,
    onHideSection: (MenuSection) -> Unit = {},
    onTogglePinToBottomNav: (MenuSection) -> Unit = {},
    onHideTips: () -> Unit = {},
    onToast: (String, Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val sem = LocalStudentColors.current
    var showWidgetPickerSheet by remember { mutableStateOf(false) }
    var contextMenuState by remember { mutableStateOf<ContextMenuState?>(null) }
    val pinHomeWidget: (Class<*>, Int) -> Unit = { providerClass, previewLayoutRes ->
        showWidgetPickerSheet = false
        val mgr = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, providerClass)
        // Supply a static preview RemoteViews so launchers like Samsung One UI never show "Can't add widget" in the pin dialog.
        val extras = Bundle().apply {
            putParcelable(
                AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,
                RemoteViews(context.packageName, previewLayoutRes)
            )
        }
        val pinned = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mgr.isRequestPinAppWidgetSupported) {
            runCatching { mgr.requestPinAppWidget(provider, extras, null) }.getOrDefault(false)
        } else {
            false
        }
        if (!pinned) {
            onToast("Podrž prst na ploše → Widgety → Student+", false)
        }
    }
    val tiles = remember(
        uiState.unreadMessagesCount,
        uiState.pendingHomeworkCount,
        uiState.isActiveAccountEdupage,
        uiState.measures.size,
        uiState.canExcuse,
        uiState.isGuest,
        uiState.chatPlacement,
        uiState.hiddenMenuSections,
        uiState.bottomNavOrder,
        uiState.transitConfig.enabled,
        uiState.transitConfig.fromStop,
        uiState.transitConfig.toStop
    ) {
        buildList {
            if ("marks" !in uiState.bottomNavOrder) {
                add(
                    MenuTile(
                        title = "Známky",
                        subtitle = "Přehled známek a průměrů",
                        icon = Icons.Rounded.School,
                        tint = Color(0xFF3B82F6),
                        section = MenuSection.MARKS
                    )
                )
            }
            if ("homeworks" !in uiState.bottomNavOrder) {
                add(
                    MenuTile(
                        title = "Úkoly",
                        subtitle = if (uiState.pendingHomeworkCount > 0) {
                            if (uiState.isActiveAccountEdupage) "${uiState.pendingHomeworkCount} v tomto roce"
                            else "${uiState.pendingHomeworkCount} nesplněných"
                        } else "Domácí úkoly",
                        icon = Icons.Rounded.Checklist,
                        tint = Color(0xFF14B8A6),
                        section = MenuSection.HOMEWORKS
                    )
                )
            }
            add(
                MenuTile(
                    title = "Komens",
                    subtitle = if (uiState.unreadMessagesCount > 0) "${uiState.unreadMessagesCount} nepřečtených" else "Zprávy a nástěnka",
                    icon = Icons.Rounded.Email,
                    tint = Color(0xFF3B82F6),
                    section = MenuSection.KOMENS
                )
            )
            add(
                MenuTile(
                    title = "Učivo",
                    subtitle = "Probrané hodiny a témata",
                    icon = Icons.Rounded.History,
                    tint = Color(0xFF6366F1),
                    section = MenuSection.HISTORY
                )
            )
            add(
                MenuTile(
                    title = "Absence",
                    subtitle = "Přehled docházky",
                    icon = Icons.Rounded.EventBusy,
                    tint = Color(0xFFF59E0B),
                    section = MenuSection.ABSENCE
                )
            )
            add(
                MenuTile(
                    title = "Opatření",
                    subtitle = "${uiState.measures.size} záznamů",
                    icon = Icons.Rounded.Star,
                    tint = Color(0xFF10B981),
                    section = MenuSection.MEASURES
                )
            )
            if (uiState.canExcuse) {
                add(
                    MenuTile(
                        title = "Omluvenky",
                        subtitle = "Odeslat a přehled absencí",
                        icon = Icons.Rounded.EditNote,
                        tint = Color(0xFFEC4899),
                        section = MenuSection.OMLUVENKY
                    )
                )
            }
            add(
                MenuTile(
                    title = "Jídelna",
                    subtitle = "Obědy a jídelníček",
                    icon = Icons.Rounded.Restaurant,
                    tint = Color(0xFFF97316),
                    section = MenuSection.STRAVA
                )
            )
            if (!uiState.isGuest) {
                val configured = uiState.transitConfig.fromStop != null && uiState.transitConfig.toStop != null
                add(
                    MenuTile(
                        title = "Spoje",
                        subtitle = if (configured) "Odjezdy a trasy" else "Nastavit zastávky",
                        icon = Icons.Rounded.DirectionsBus,
                        tint = Color(0xFF06B6D4),
                        section = MenuSection.TRANSIT
                    )
                )
            }
            if (!uiState.isGuest && uiState.chatPlacement == "menu") {
                add(
                    MenuTile(
                        title = "Chat",
                        subtitle = "Qero Chat",
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        tint = Color(0xFF8B5CF6),
                        section = MenuSection.CHAT
                    )
                )
            }
        }.filter { tile ->
            tile.section == MenuSection.CHAT ||
                tile.section == MenuSection.MARKS ||
                tile.section == MenuSection.HOMEWORKS ||
                tile.section.key !in uiState.hiddenMenuSections
        }
    }

    val windowLayout = LocalWindowLayout.current
    val haptic = LocalHaptic.current
    val columns = when {
        windowLayout.isTabletWidth -> 4
        windowLayout.isExpandedWidth -> 3
        else -> 2
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .enforceHorizontalSwipeAngle(),
        contentAlignment = if (windowLayout.isExpandedWidth) Alignment.TopCenter else Alignment.TopStart
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(if (windowLayout.isExpandedWidth) Modifier.widthIn(max = 820.dp) else Modifier)
            .overScrollVertical(),
        overscrollEffect = null,
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 6.dp,
            bottom = bottomPadding.calculateBottomPadding() + 14.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val rows = tiles.chunked(columns)
        items(rows.size) { rowIdx ->
            val chunk = rows[rowIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chunk.forEach { tile ->
                    FastCard(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptic("tick")
                            onOpenSection(tile.section)
                        },
                        onLongClick = {
                            haptic("medium")
                            val isPinned = tile.section.key in uiState.bottomNavOrder
                            val navFull = uiState.bottomNavOrder.size >= MAX_BOTTOM_NAV_TABS
                            val canHide = tile.section == MenuSection.CHAT || tile.section.key in HIDEABLE_MENU_SECTION_KEYS
                            val actions = buildList {
                                add(
                                    ContextMenuAction(
                                        label = "Otevřít",
                                        icon = tile.icon,
                                        primary = true,
                                        onSelect = { onOpenSection(tile.section) }
                                    )
                                )
                                add(
                                    if (isPinned) {
                                        ContextMenuAction(
                                            label = "Odebrat ze spodní lišty",
                                            sublabel = "Zůstane v Menu",
                                            icon = Icons.Rounded.Remove,
                                            onSelect = { onTogglePinToBottomNav(tile.section) }
                                        )
                                    } else {
                                        ContextMenuAction(
                                            label = "Připnout do spodní lišty",
                                            sublabel = if (navFull) "Spodní lišta je plná ($MAX_BOTTOM_NAV_TABS/$MAX_BOTTOM_NAV_TABS)" else "Rychlý přístup dole",
                                            icon = Icons.Rounded.PushPin,
                                            onSelect = { onTogglePinToBottomNav(tile.section) }
                                        )
                                    }
                                )
                                if (canHide) {
                                    add(
                                        ContextMenuAction(
                                            label = "Skrýt z menu",
                                            sublabel = "Znovu zapneš v Nastavení",
                                            icon = Icons.Rounded.VisibilityOff,
                                            destructive = true,
                                            onSelect = { onHideSection(tile.section) }
                                        )
                                    )
                                }
                            }
                            contextMenuState = ContextMenuState(
                                title = tile.title,
                                subtitle = tile.subtitle,
                                actions = actions
                            )
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.size(34.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(tile.tint.copy(alpha = 0.18f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = tile.title,
                                        tint = tile.tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (tile.section == MenuSection.TRANSIT &&
                                    (uiState.transitConfig.fromStop == null || uiState.transitConfig.toStop == null)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(8.dp)
                                            .background(Color(0xFFEF4444), CircleShape)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = tile.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tile.subtitle,
                                    fontSize = 11.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                repeat(columns - chunk.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            Text(
                text = "Aplikace",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
            Spacer(Modifier.height(6.dp))
            if (!uiState.isGuest && uiState.linkedAccounts.isEmpty()) {
                FastCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        haptic("tick")
                        onOpenAccountSwitcher()
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color(0xFF3B82F6).copy(alpha = 0.16f), RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = null, tint = Color(0xFF3B82F6), modifier = Modifier.size(17.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Připojit školní účet", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(
                                text = "Připojit účet",
                                fontSize = 11.5.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            FastCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    haptic("tick")
                    onOpenSection(MenuSection.SETTINGS)
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(17.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Nastavení", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            text = "Vzhled, oznámení a účty",
                            fontSize = 11.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (!uiState.hideTips) {
            item(key = "did_you_know_tip") {
                val tips = remember {
                    listOf(
                        "Widgety" to ("Widgety Rozvrhu a Jídelny na plochu" to "Podrž prst na ploše → Widgety → Student+. Rozvrh funguje i v menší/čtvercové velikosti a Jídelna ukazuje objednaný oběd."),
                        "Rozvrh" to ("Rychlé přepnutí na stálý rozvrh" to "Na Přehledu můžeš kdykoli přepnout mezi aktuálním týdnem se suplováním a stálým rozvrhem."),
                        "Ovládání" to ("Okna zavřeš tažením dolů" to "Když otevřeš detail hodiny, známky, zprávy nebo účtů, stačí sheet stáhnout prstem dolů."),
                        "Komunikace" to ("Nástěnka v Komens" to "Školní oznámení z nástěnky najdeš v Menu → Komens na samostatné záložce Nástěnka."),
                        "Známky" to ("Předvídač a vyškrtávání" to "Rozklikni předmět ve Známkách a vyzkoušej si, jak nová známka s libovolnou vahou změní průměr."),
                        "Absence" to ("Zameškané hodiny podle předmětů" to "Sekce Absence v Menu ti kromě denních dlaždic ukáže i procenta absence rozpočítaná po předmětech.")
                    )
                }
                var tipIndex by remember { mutableIntStateOf(0) }
                val (tag, contentPair) = tips[tipIndex % tips.size]
                FastCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lightbulb,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Víš, že…? • $tag",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                        .clickable {
                                            haptic("tick")
                                            onHideTips()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Skrýt tipy",
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(contentPair.first, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = contentPair.second,
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            Spacer(Modifier.height(2.dp))
                            val btnBorder = if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (tag == "Widgety") {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                            .border(1.dp, btnBorder, RoundedCornerShape(10.dp))
                                            .clickable {
                                                haptic("tick")
                                                showWidgetPickerSheet = true
                                            }
                                            .padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = MiuixTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Přidat na plochu",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MiuixTheme.colorScheme.onSurface
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.size(1.dp))
                                }
                                Text(
                                    text = "Další tip →",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptic("tick")
                                            tipIndex = (tipIndex + 1) % tips.size
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
            }
        }
    }

    OverlayBottomSheet(
        show = showWidgetPickerSheet,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = { showWidgetPickerSheet = false }
    ) {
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Přidat widget na plochu",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
                        .clickable { showWidgetPickerSheet = false },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Zavřít",
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            WidgetPickerOptionRow(
                icon = Icons.Rounded.CalendarMonth,
                title = "Widget Rozvrhu",
                subtitle = "Aktuální den i další týden, šipky na přepínání dnů",
                onClick = {
                    haptic("tick")
                    pinHomeWidget(TimetableWidgetProvider::class.java, R.layout.widget_timetable_preview)
                }
            )
            WidgetPickerOptionRow(
                icon = Icons.Rounded.Restaurant,
                title = "Widget Jídelny",
                subtitle = "Dnešní oběd, stav objednávky a přepínání dnů",
                onClick = {
                    haptic("tick")
                    pinHomeWidget(MealWidgetProvider::class.java, R.layout.widget_meal_preview)
                }
            )
            Text(
                text = "Pokud se systémové okno neotevře, podrž prst na ploše → Widgety → Student+.",
                fontSize = 11.5.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
    }

    StudentContextMenuSheet(
        state = contextMenuState,
        onDismiss = { contextMenuState = null }
    )
}

@Composable
private fun WidgetPickerOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    val borderColor = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MiuixTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(18.dp)
        )
    }
}
