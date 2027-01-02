package cz.jonas.bakaplus.ui.screens.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import cz.jonas.bakaplus.data.model.SavedCentralAccount
import cz.jonas.bakaplus.data.model.SchoolInfo
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.components.matchesSearch
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
import cz.jonas.bakaplus.ui.viewmodel.MenuSection
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

private fun initialsFor(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.isEmpty()) return "?"
    if (parts.size == 1) return parts[0].take(2).uppercase()
    return "${parts[0].first()}${parts[1].first()}".uppercase()
}

private val avatarPalette = listOf(
    Color(0xFF3B82F6),
    Color(0xFF8B5CF6),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFEC4899),
    Color(0xFF06B6D4)
)

private fun avatarTint(seed: String): Color {
    val h = seed.hashCode().let { if (it < 0) -it else it }
    return avatarPalette[h % avatarPalette.size]
}

@Composable
fun AccountSwitcherSheet(
    uiState: AppUiState,
    viewModel: AppViewModel,
    onOpenStrava: () -> Unit,
    onOpenMenuTab: () -> Unit
) {
    val sem = LocalStudentColors.current
    var showSchoolManager by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.showAccountSwitcher, uiState.openAccountSwitcherOnSchoolManager) {
        if (uiState.showAccountSwitcher) {
            showSchoolManager = uiState.openAccountSwitcherOnSchoolManager
        } else {
            showSchoolManager = false
        }
    }

    val activeUserId = uiState.centralUser?.id.orEmpty()
    val savedList = remember(uiState.savedCentralAccounts, uiState.centralUser, uiState.linkedAccounts) {
        if (uiState.isGuest) emptyList()
        else if (uiState.savedCentralAccounts.isNotEmpty()) uiState.savedCentralAccounts
        else uiState.centralUser?.let { u ->
            val primarySchool = uiState.linkedAccounts.firstOrNull { it.id == u.primaryAccountId }
                ?: uiState.linkedAccounts.firstOrNull()
            listOf(
                SavedCentralAccount(
                    userId = u.id,
                    username = u.username.orEmpty(),
                    email = u.email.orEmpty(),
                    displayName = u.displayName?.ifBlank { u.username.orEmpty() }.orEmpty(),
                    linkedSchoolName = primarySchool?.name?.ifBlank { primarySchool.username }.orEmpty(),
                    linkedSchoolProvider = primarySchool?.provider.orEmpty(),
                    notificationsEnabled = true
                )
            )
        }.orEmpty()
    }

    val activeSchool = remember(uiState.linkedAccounts, uiState.activeAccountId) {
        uiState.linkedAccounts.firstOrNull { it.id == uiState.activeAccountId }
            ?: uiState.linkedAccounts.firstOrNull()
    }
    var pendingRemoveCentral by remember { mutableStateOf<Pair<String, String>?>(null) }

    OverlayBottomSheet(
        show = uiState.showAccountSwitcher,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = {
            showSchoolManager = false
            viewModel.closeAccountSwitcher()
        }
    ) {
        val cardBg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFF4F6FA)
        val borderColor = if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showSchoolManager) "Školní účty" else "Účty",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(cardBg, RoundedCornerShape(10.dp))
                        .clickable {
                            if (showSchoolManager) showSchoolManager = false
                            else viewModel.closeAccountSwitcher()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Zavřít", modifier = Modifier.size(17.dp))
                }
            }

            if (showSchoolManager) {
                SchoolAccountsManagerContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    cardBg = cardBg,
                    borderColor = borderColor,
                    onBack = { showSchoolManager = false }
                )
            } else if (uiState.isGuest) {
                // Guest mode
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cardBg, RoundedCornerShape(14.dp))
                        .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(sem.warning.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = sem.warning, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Jednorázový režim (Host)", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            Text(
                                text = uiState.studentDisplayName.ifBlank { "Školní účet" },
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                    Text(
                        text = "Pro ukládání více účtů, synchronizaci nastavení a Qero Chat se přihlas nebo si vytvoř účet Student+.",
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    Button(
                        onClick = { viewModel.startAddAccount() },
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Přihlásit se / Vytvořit účet", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(sem.danger.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .border(1.dp, sem.danger.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                        .clickable {
                            viewModel.closeAccountSwitcher()
                            viewModel.logout()
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = sem.danger, modifier = Modifier.size(18.dp))
                        Text("Odhlásit se", color = sem.danger, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            } else {
                // Multi-account prompt when >1 saved account and no primary selected
                if (savedList.size > 1 && uiState.primaryCentralUserId.isBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(sem.accentBlue.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                            .border(1.dp, sem.accentBlue.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "Máš více účtů. Vyber primární účet, který se má přihlašovat automaticky.",
                            fontSize = 11.5.sp,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                    }
                }

                // Compact grouped saved central accounts list
                if (savedList.isNotEmpty()) {
                    Text(
                        text = "Účty na tomto zařízení",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardBg, RoundedCornerShape(14.dp))
                            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    ) {
                        savedList.forEachIndexed { idx, acc ->
                            if (idx > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(0.8.dp)
                                        .background(MiuixTheme.colorScheme.onSurface.copy(alpha = if (sem.isDark) 0.07f else 0.06f))
                                )
                            }
                            val isActive = acc.userId == activeUserId
                            val isPrimary = acc.userId == uiState.primaryCentralUserId && uiState.primaryCentralUserId.isNotBlank()
                            val avTint = avatarTint(acc.userId.ifBlank { acc.username })
                            val title = acc.displayName.ifBlank { acc.username.ifBlank { "Student+" } }
                            val canTogglePrimary = !isPrimary || savedList.size > 1

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isActive) sem.accentBlue.copy(alpha = if (sem.isDark) 0.10f else 0.07f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        if (!isActive) viewModel.switchCentralAccount(acc.userId)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(avTint.copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initialsFor(title),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = avTint
                                    )
                                    if (isActive) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(9.dp)
                                                .background(sem.positive, CircleShape)
                                                .border(1.5.dp, sem.sheetBackground, CircleShape)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = title,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isPrimary && savedList.size > 1) {
                                            Text(
                                                text = "Primární",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                        }
                                    }
                                    val sub = buildString {
                                        if (acc.username.isNotBlank()) append("@${acc.username}")
                                        if (acc.linkedSchoolName.isNotBlank()) {
                                            if (isNotEmpty()) append(" · ")
                                            append(acc.linkedSchoolName)
                                        }
                                    }.ifBlank { acc.email }
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            fontSize = 11.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Compact inline icon actions
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (savedList.size > 1) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isPrimary) Color(0xFFF59E0B).copy(alpha = 0.14f)
                                                    else Color.Transparent,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .then(
                                                    if (canTogglePrimary) Modifier.clickable {
                                                        viewModel.togglePrimaryCentralAccount(acc.userId)
                                                    } else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isPrimary) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                                contentDescription = if (isPrimary) "Primární účet" else "Nastavit jako primární",
                                                tint = if (isPrimary) Color(0xFFF59E0B) else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.7f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    if (!isActive) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(sem.danger.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
                                                .clickable { pendingRemoveCentral = acc.userId to title },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Odebrat účet",
                                                tint = sem.danger.copy(alpha = 0.9f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact 2-column summary grid: School + Strava.cz
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardBg, RoundedCornerShape(14.dp))
                            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                            .clickable { showSchoolManager = true }
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.School, contentDescription = null, tint = sem.accentBlue, modifier = Modifier.size(14.dp))
                            Text("Škola", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = activeSchool?.name?.ifBlank { activeSchool.username } ?: "Nepřipojeno",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activeSchool != null) {
                                val prov = if (activeSchool.provider == "edupage") "EduPage" else "Bakaláři"
                                val sub = activeSchool.className.ifBlank { activeSchool.username }
                                if (sub.isNotBlank()) "$prov · $sub" else prov
                            } else "Klepni pro připojení",
                            fontSize = 10.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardBg, RoundedCornerShape(14.dp))
                            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.closeAccountSwitcher()
                                onOpenMenuTab()
                                onOpenStrava()
                            }
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(14.dp))
                            Text("Strava.cz", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = if (uiState.stravaSummary.isLinked) "#${uiState.stravaSummary.cislo}" else "Nepřipojeno",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (uiState.stravaSummary.isLinked) uiState.stravaSummary.jmeno.ifBlank { "Připojeno" } else "Nastavit jídelnu",
                            fontSize = 10.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1
                        )
                    }
                }

                // Action buttons
                if (uiState.linkedAccounts.isEmpty()) {
                    val primaryBg = if (sem.isDark) Color.White else Color(0xFF18181B)
                    val primaryFg = if (sem.isDark) Color(0xFF09090B) else Color.White
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(primaryBg, RoundedCornerShape(12.dp))
                            .clickable { showSchoolManager = true }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Připojit školní účet", color = primaryFg, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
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
                            .background(cardBg, RoundedCornerShape(12.dp))
                            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable { viewModel.startAddAccount() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = MiuixTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                            Text("Přidat účet", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(sem.danger.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                            .border(1.dp, sem.danger.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .clickable {
                                viewModel.closeAccountSwitcher()
                                viewModel.logout()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = sem.danger, modifier = Modifier.size(15.dp))
                            Text("Odhlásit se", color = sem.danger, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    pendingRemoveCentral?.let { (userId, label) ->
        ConfirmRemoveAccountDialog(
            title = "Odebrat účet?",
            message = "Účet „$label“ bude odebrán z tohoto zařízení.",
            confirmLabel = "Odebrat",
            onConfirm = {
                pendingRemoveCentral = null
                viewModel.removeSavedCentralAccount(userId)
            },
            onDismiss = { pendingRemoveCentral = null }
        )
    }
}

@Composable
private fun SchoolAccountsManagerContent(
    uiState: AppUiState,
    viewModel: AppViewModel,
    cardBg: Color,
    borderColor: Color,
    onBack: () -> Unit
) {
    val sem = LocalStudentColors.current
    var showAddForm by remember { mutableStateOf(uiState.linkedAccounts.isEmpty()) }
    var provider by remember { mutableStateOf("bakalari") }
    var baseUrl by remember { mutableStateOf("") }
    var schoolSearch by remember { mutableStateOf("") }
    var selectedSchool by remember { mutableStateOf<SchoolInfo?>(null) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var pendingRemoveSchool by remember { mutableStateOf<Pair<String, String>?>(null) }

    pendingRemoveSchool?.let { (accId, label) ->
        ConfirmRemoveAccountDialog(
            title = "Odpojit školní účet?",
            message = "Školní účet „$label“ bude odpojen.",
            confirmLabel = "Odpojit",
            onConfirm = {
                pendingRemoveSchool = null
                viewModel.removeSchoolAccount(accId)
            },
            onDismiss = { pendingRemoveSchool = null }
        )
    }

    LaunchedEffect(Unit) {
        viewModel.preloadSchools()
    }

    val filteredSchools = remember(uiState.schools, schoolSearch) {
        val q = schoolSearch.trim().lowercase()
        if (q.length < 2) emptyList()
        else uiState.schools.filter { matchesSearch(q, it.name, it.city, it.url) }.take(12)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (uiState.linkedAccounts.isNotEmpty()) {
            uiState.linkedAccounts.forEach { acc ->
                val isActive = acc.id == uiState.activeAccountId
                val isPrimary = acc.id == uiState.centralUser?.primaryAccountId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isActive) sem.accentBlue.copy(alpha = 0.10f) else cardBg, RoundedCornerShape(14.dp))
                        .border(1.dp, if (isActive) sem.accentBlue.copy(alpha = 0.4f) else borderColor, RoundedCornerShape(14.dp))
                        .clickable {
                            viewModel.switchAccount(acc.id)
                            viewModel.closeAccountSwitcher()
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(acc.name.ifBlank { acc.username }, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                        Text(
                            text = "${if (acc.provider == "edupage") "EduPage" else "Bakaláři"} • ${acc.className.ifBlank { acc.username }}",
                            fontSize = 11.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                    if (isActive) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = sem.accentBlue, modifier = Modifier.size(18.dp))
                    }
                    if (uiState.linkedAccounts.size > 1) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.setPrimaryAccount(acc.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPrimary) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "Primární školní účet",
                                tint = if (isPrimary) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                pendingRemoveSchool = acc.id to acc.name.ifBlank { acc.username }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Odebrat", tint = sem.danger, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (showAddForm) {
            val haptic = LocalHaptic.current
            var showPassword by remember { mutableStateOf(false) }
            val isReplacing = uiState.linkedAccounts.isNotEmpty()
            val primaryBg = if (sem.isDark) Color(0xFF27272E) else Color(0xFF18181B)
            val primaryFg = if (sem.isDark) Color(0xFFF4F4F5) else Color.White
            val primaryBorder = if (sem.isDark) Color.White.copy(alpha = 0.14f) else Color.Transparent
            val subText = MiuixTheme.colorScheme.onSurfaceVariantSummary
            val trackBg = if (sem.isDark) Color(0xFF0A0A0D) else Color(0xFFECEEF1)
            val pillBg = if (sem.isDark) Color(0xFF2D2D36) else Color.White
            val pillBorder = if (sem.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f)
            val providerAccent = if (provider == "edupage") Color(0xFF16A34A) else Color(0xFF3B82F6)
            val providerAccentText = if (provider == "edupage") {
                if (sem.isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
            } else {
                if (sem.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardBg, RoundedCornerShape(18.dp))
                    .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Modern header with provider-tinted icon badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(providerAccent.copy(alpha = if (sem.isDark) 0.16f else 0.10f), RoundedCornerShape(11.dp))
                            .border(1.dp, providerAccent.copy(alpha = 0.25f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = providerAccentText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = if (isReplacing) "Nahradit školní účet" else "Připojit školní účet",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isReplacing) {
                                "Stávající školní účet se nahradí novým."
                            } else {
                                "Vyber Bakaláře nebo EduPage a přihlas se."
                            },
                            fontSize = 11.5.sp,
                            color = subText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Sliding spring pill switcher (Bakaláři | EduPage)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(trackBg, CircleShape)
                        .border(1.dp, borderColor, CircleShape)
                        .padding(3.dp)
                ) {
                    val halfW = maxWidth / 2
                    val halfWPx = with(LocalDensity.current) { halfW.toPx() }
                    val slideState = animateFloatAsState(
                        targetValue = if (provider == "edupage") 1f else 0f,
                        animationSpec = spring(
                            stiffness = Spring.StiffnessMediumLow,
                            dampingRatio = 0.86f
                        ),
                        label = "schoolProviderSlide"
                    )
                    val bakLabelColor by animateColorAsState(
                        targetValue = if (provider == "bakalari") MiuixTheme.colorScheme.onSurface else subText,
                        animationSpec = tween(160),
                        label = "bakLabelColor"
                    )
                    val eduLabelColor by animateColorAsState(
                        targetValue = if (provider == "edupage") MiuixTheme.colorScheme.onSurface else subText,
                        animationSpec = tween(160),
                        label = "eduLabelColor"
                    )
                    Box(
                        modifier = Modifier
                            .graphicsLayer { translationX = slideState.value * halfWPx }
                            .width(halfW)
                            .height(34.dp)
                            .shadow(
                                elevation = if (sem.isDark) 3.dp else 2.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = if (sem.isDark) 0.40f else 0.10f),
                                spotColor = Color.Black.copy(alpha = if (sem.isDark) 0.40f else 0.10f)
                            )
                            .background(pillBg, CircleShape)
                            .border(1.dp, pillBorder, CircleShape)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (provider != "bakalari") {
                                        haptic("tick")
                                        provider = "bakalari"
                                        localError = null
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Bakaláři",
                                fontSize = 12.5.sp,
                                fontWeight = if (provider == "bakalari") FontWeight.SemiBold else FontWeight.Medium,
                                color = bakLabelColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (provider != "edupage") {
                                        haptic("tick")
                                        provider = "edupage"
                                        localError = null
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "EduPage",
                                fontSize = 12.5.sp,
                                fontWeight = if (provider == "edupage") FontWeight.SemiBold else FontWeight.Medium,
                                color = eduLabelColor
                            )
                        }
                    }
                }

                if (provider == "bakalari") {
                    val picked = selectedSchool
                    if (picked != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(providerAccent.copy(alpha = if (sem.isDark) 0.12f else 0.08f), RoundedCornerShape(12.dp))
                                .border(1.dp, providerAccent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedSchool = null
                                    schoolSearch = ""
                                    baseUrl = ""
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = providerAccentText,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    picked.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (picked.city.isNotBlank()) {
                                    Text(
                                        picked.city,
                                        fontSize = 11.sp,
                                        color = subText,
                                        maxLines = 1
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (sem.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("Změnit", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurface)
                            }
                        }
                    } else {
                        SheetInputField(
                            value = schoolSearch,
                            onValueChange = {
                                schoolSearch = it
                                baseUrl = it
                                localError = null
                            },
                            placeholder = if (uiState.schools.isEmpty()) "Název školy nebo https://…" else "Hledat školu nebo zadat doménu",
                            icon = Icons.Rounded.Search,
                            imeAction = ImeAction.Next
                        )
                        if (filteredSchools.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 176.dp)
                                    .verticalScroll(rememberScrollState())
                                    .background(if (sem.isDark) Color(0xFF0A0A0D) else Color.White, RoundedCornerShape(12.dp))
                                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                            ) {
                                filteredSchools.take(8).forEachIndexed { idx, s ->
                                    if (idx > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(borderColor)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedSchool = s
                                                schoolSearch = s.name
                                                baseUrl = s.url
                                                localError = null
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.School,
                                            contentDescription = null,
                                            tint = subText.copy(alpha = 0.7f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.name, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (s.city.isNotBlank()) {
                                                Text(s.city, fontSize = 11.sp, color = subText, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                SheetInputField(
                    value = username,
                    onValueChange = { username = it; localError = null },
                    placeholder = if (provider == "edupage") "Přihlašovací jméno / e-mail" else "Uživatelské jméno",
                    icon = Icons.Rounded.Person,
                    keyboardType = if (provider == "edupage") KeyboardType.Email else KeyboardType.Text,
                    imeAction = ImeAction.Next
                )
                SheetInputField(
                    value = password,
                    onValueChange = { password = it; localError = null },
                    placeholder = "Heslo ke školnímu účtu",
                    icon = Icons.Rounded.Lock,
                    isPassword = !showPassword,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    trailing = {
                        if (password.isNotEmpty()) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Zobrazit heslo",
                                tint = subText,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { showPassword = !showPassword }
                            )
                        }
                    }
                )

                val displayError = localError ?: uiState.authError
                if (!displayError.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFEF4444).copy(alpha = 0.10f), RoundedCornerShape(11.dp))
                            .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.25f), RoundedCornerShape(11.dp))
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayError,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sem.isDark) Color(0xFFF87171) else Color(0xFFB91C1C),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (uiState.pendingLinkChoices.isNotEmpty()) {
                    Text("Vyber profil:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    uiState.pendingLinkChoices.forEach { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f), RoundedCornerShape(11.dp))
                                .border(1.dp, borderColor, RoundedCornerShape(11.dp))
                                .clickable {
                                    val choiceUrl = if (provider == "edupage") "https://login1.edupage.org" else baseUrl
                                    viewModel.linkSchoolAccount(choiceUrl, username, password, provider, ch.selectedSubdomain, ch.selectedUserId) {
                                        showAddForm = false
                                        onBack()
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = subText, modifier = Modifier.size(16.dp))
                            Text(ch.label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        }
                    }
                }

                val canSubmit = !uiState.authLoading && username.isNotBlank() && password.isNotBlank()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (canSubmit) primaryBg else primaryBg.copy(alpha = 0.4f), RoundedCornerShape(13.dp))
                        .border(1.dp, if (canSubmit) primaryBorder else primaryBorder.copy(alpha = 0.5f), RoundedCornerShape(13.dp))
                        .clickable(enabled = canSubmit) {
                            val rawUrl = (selectedSchool?.url ?: baseUrl).trim().trimEnd('/')
                            val normalizedUrl = when {
                                provider == "edupage" -> "https://login1.edupage.org"
                                rawUrl.isBlank() -> ""
                                rawUrl.startsWith("http://", true) || rawUrl.startsWith("https://", true) -> rawUrl
                                else -> "https://$rawUrl"
                            }
                            if (provider == "bakalari" && normalizedUrl.isBlank()) {
                                localError = "Vyber školu ze seznamu nebo zadej doménu Bakalářů."
                                return@clickable
                            }
                            localError = null
                            viewModel.linkSchoolAccount(normalizedUrl, username, password, provider) {
                                showAddForm = false
                                baseUrl = ""
                                schoolSearch = ""
                                selectedSchool = null
                                username = ""
                                password = ""
                                showPassword = false
                                onBack()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.authLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = primaryFg
                            )
                        }
                        Text(
                            text = if (uiState.authLoading) "Připojuji…" else "Připojit účet",
                            color = primaryFg,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardBg, RoundedCornerShape(12.dp))
                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                    .clickable { showAddForm = true }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Nahradit školní účet", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(2.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onBack() },
            shape = RoundedCornerShape(12.dp),
            color = MiuixTheme.colorScheme.surfaceContainerHigh
        ) {
            Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text("Zpět na přehled účtů", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SheetInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    trailing: (@Composable () -> Unit)? = null
) {
    val sem = LocalStudentColors.current
    var focused by remember { mutableStateOf(false) }
    val bg = if (sem.isDark) Color(0xFF0A0A0D) else Color.White
    val borderTarget = when {
        focused -> if (sem.isDark) Color.White.copy(alpha = 0.34f) else Color(0xFF18181B).copy(alpha = 0.36f)
        else -> if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.10f)
    }
    val border by animateColorAsState(
        targetValue = borderTarget,
        animationSpec = tween(150),
        label = "sheetInputBorder"
    )
    val hint = if (sem.isDark) Color.White.copy(alpha = 0.36f) else Color(0xFFA1A1AA)
    val iconTint = if (focused) MiuixTheme.colorScheme.onSurface else hint

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg, RoundedCornerShape(12.dp))
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp)
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    placeholder,
                    fontSize = 13.sp,
                    color = hint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = imeAction
                ),
                visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                textStyle = TextStyle(
                    color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(if (sem.isDark) Color.White else Color(0xFF18181B)),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
            )
        }
        trailing?.invoke()
    }
}

@Composable
private fun ConfirmRemoveAccountDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    val bg = if (sem.isDark) MiuixTheme.colorScheme.surfaceContainer else Color.White
    val border = if (sem.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val cancelBg = if (sem.isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(bg, RoundedCornerShape(18.dp))
                .border(0.75.dp, border, RoundedCornerShape(18.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface
            )
            Text(
                text = message,
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(cancelBg)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Zrušit",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(sem.danger.copy(alpha = 0.14f))
                        .border(0.75.dp, sem.danger.copy(alpha = 0.28f), RoundedCornerShape(11.dp))
                        .clickable(onClick = onConfirm)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = confirmLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sem.danger
                    )
                }
            }
        }
    }
}
