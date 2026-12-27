package cz.jonas.bakaplus.ui.screens.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.model.SavedCentralAccount
import cz.jonas.bakaplus.data.model.SchoolInfo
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

                // Saved central accounts list
                if (savedList.isNotEmpty()) {
                    Text(
                        text = "Účty na tomto zařízení",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        savedList.forEach { acc ->
                            val isActive = acc.userId == activeUserId
                            val isPrimary = acc.userId == uiState.primaryCentralUserId && uiState.primaryCentralUserId.isNotBlank()
                            val avTint = avatarTint(acc.userId.ifBlank { acc.username })
                            val title = acc.displayName.ifBlank { acc.username.ifBlank { "Student+" } }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isActive) sem.accentBlue.copy(alpha = 0.08f) else cardBg,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (isActive) sem.accentBlue.copy(alpha = 0.38f) else borderColor,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        if (!isActive) viewModel.switchCentralAccount(acc.userId)
                                    }
                                    .padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                // Top row: avatar + name/meta + active pill
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(avTint.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initialsFor(title),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            color = avTint
                                        )
                                        if (isActive) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .size(11.dp)
                                                    .background(sem.positive, CircleShape)
                                                    .border(2.dp, sem.sheetBackground, CircleShape)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = buildString {
                                            if (acc.username.isNotBlank()) append("@${acc.username}")
                                            if (acc.linkedSchoolName.isNotBlank()) {
                                                if (isNotEmpty()) append(" • ")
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

                                    if (isActive) {
                                        Row(
                                            modifier = Modifier
                                                .background(sem.positive.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                                                .border(1.dp, sem.positive.copy(alpha = 0.30f), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .background(sem.positive, CircleShape)
                                            )
                                            Text(
                                                text = "Aktivní",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = sem.positive
                                            )
                                        }
                                    }
                                }

                                // Subtle divider
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(0.8.dp)
                                        .background(MiuixTheme.colorScheme.onSurface.copy(alpha = if (sem.isDark) 0.07f else 0.06f))
                                )

                                // Bottom action row matching Svelte AccountSwitcherModal
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f, fill = false)
                                    ) {
                                        if (isPrimary) {
                                            val canUnset = savedList.size > 1
                                            Row(
                                                modifier = Modifier
                                                    .background(
                                                        if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (sem.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .then(
                                                        if (canUnset) Modifier.clickable {
                                                            viewModel.togglePrimaryCentralAccount(acc.userId)
                                                        } else Modifier
                                                    )
                                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "Primární",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = if (canUnset) 0.85f else 0.65f),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                if (canUnset) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Zrušit primární účet",
                                                        tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                                    .border(
                                                        1.dp,
                                                        MiuixTheme.colorScheme.onSurface.copy(alpha = if (sem.isDark) 0.12f else 0.09f),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable { viewModel.togglePrimaryCentralAccount(acc.userId) }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = "Nastavit jako primární",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MiuixTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }

                                        val notifColor = if (acc.notificationsEnabled) sem.positive else sem.warning
                                        Row(
                                            modifier = Modifier
                                                .background(notifColor.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                                .border(1.dp, notifColor.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                                                .clickable { viewModel.toggleCentralAccountNotifications(acc.userId) }
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (acc.notificationsEnabled) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                                                contentDescription = null,
                                                tint = notifColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (acc.notificationsEnabled) "Notifikace" else "Ztlumeno",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = notifColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    if (!isActive) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .background(sem.danger.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
                                                .border(1.dp, sem.danger.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                                                .clickable { viewModel.removeSavedCentralAccount(acc.userId) },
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

                // 2-column summary grid: School + Strava.cz
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(cardBg, RoundedCornerShape(14.dp))
                            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                            .clickable { showSchoolManager = true }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.School, contentDescription = null, tint = sem.accentBlue, modifier = Modifier.size(16.dp))
                            Text("Škola", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = activeSchool?.name?.ifBlank { activeSchool.username } ?: "Nepřipojeno",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activeSchool != null) {
                                val prov = if (activeSchool.provider == "edupage") "EduPage" else "Bakaláři"
                                val sub = activeSchool.className.ifBlank { activeSchool.username }
                                if (sub.isNotBlank()) "$prov • $sub" else prov
                            } else "Klepni pro připojení",
                            fontSize = 10.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(cardBg, RoundedCornerShape(14.dp))
                            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.closeAccountSwitcher()
                                onOpenMenuTab()
                                onOpenStrava()
                            }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(16.dp))
                            Text("Strava.cz", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = if (uiState.stravaSummary.isLinked) "#${uiState.stravaSummary.cislo}" else "Nepřipojeno",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (uiState.stravaSummary.isLinked) uiState.stravaSummary.jmeno.ifBlank { "Připojeno" } else "Nastavit jídelnu",
                            fontSize = 10.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1
                        )
                    }
                }

                // Action buttons
                if (uiState.linkedAccounts.isEmpty()) {
                    Button(
                        onClick = { showSchoolManager = true },
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Připojit školní účet", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cardBg, RoundedCornerShape(12.dp))
                        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                        .clickable { viewModel.startAddAccount() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = MiuixTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                        Text("Přidat další účet", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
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
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = sem.danger, modifier = Modifier.size(17.dp))
                        Text("Odhlásit se", color = sem.danger, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }
                }
            }
        }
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
                            .clickable { viewModel.removeSchoolAccount(acc.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Odebrat", tint = sem.danger, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (showAddForm) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardBg, RoundedCornerShape(14.dp))
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isReplacing = uiState.linkedAccounts.isNotEmpty()
                Text(if (isReplacing) "Nahradit školní účet" else "Připojit školní účet", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                if (isReplacing) {
                    Text(
                        text = "Jeden Student+ účet = jeden školní účet. Připojením nového se stávající nahradí.",
                        fontSize = 11.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
                val primaryBg = if (sem.isDark) Color.White else Color(0xFF18181B)
                val primaryFg = if (sem.isDark) Color(0xFF09090B) else Color.White
                val trackBg = if (sem.isDark) Color(0xFF16161B) else Color(0xFFECEEF1)
                val pillBg = if (sem.isDark) Color(0xFF2D2D36) else Color.White

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(trackBg, RoundedCornerShape(50))
                        .border(1.dp, borderColor, RoundedCornerShape(50))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf("bakalari" to "Bakaláři", "edupage" to "EduPage").forEach { (p, label) ->
                        val sel = provider == p
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (sel) pillBg else Color.Transparent, RoundedCornerShape(50))
                                .clickable {
                                    provider = p
                                    localError = null
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (sel) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary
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
                                .background(if (sem.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f), RoundedCornerShape(10.dp))
                                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedSchool = null
                                    schoolSearch = ""
                                    baseUrl = ""
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(picked.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (picked.city.isNotBlank()) {
                                    Text(picked.city, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
                                }
                            }
                            Text("Změnit", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        }
                    } else {
                        SheetInputField(
                            value = schoolSearch,
                            onValueChange = {
                                schoolSearch = it
                                baseUrl = it
                                localError = null
                            },
                            placeholder = if (uiState.schools.isEmpty()) "Název školy nebo doména Bakalářů" else "Hledat školu nebo zadat doménu"
                        )
                        if (filteredSchools.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (sem.isDark) Color(0xFF141418) else Color.White, RoundedCornerShape(10.dp))
                                    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                            ) {
                                filteredSchools.take(5).forEachIndexed { idx, s ->
                                    if (idx > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(borderColor)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedSchool = s
                                                schoolSearch = s.name
                                                baseUrl = s.url
                                                localError = null
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Text(s.name, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (s.city.isNotBlank()) {
                                            Text(s.city, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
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
                    placeholder = if (provider == "edupage") "Přihlašovací jméno / e-mail" else "Uživatelské jméno"
                )
                SheetInputField(
                    value = password,
                    onValueChange = { password = it; localError = null },
                    placeholder = "Heslo",
                    isPassword = true
                )

                val displayError = localError ?: uiState.authError
                if (!displayError.isNullOrBlank()) {
                    Text(displayError, fontSize = 11.5.sp, color = sem.danger)
                }

                if (uiState.pendingLinkChoices.isNotEmpty()) {
                    Text("Vyber profil:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    uiState.pendingLinkChoices.forEach { ch ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (sem.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f), RoundedCornerShape(10.dp))
                                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                                .clickable {
                                    val choiceUrl = if (provider == "edupage") "https://login1.edupage.org" else baseUrl
                                    viewModel.linkSchoolAccount(choiceUrl, username, password, provider, ch.selectedSubdomain, ch.selectedUserId) {
                                        showAddForm = false
                                        onBack()
                                    }
                                }
                                .padding(10.dp)
                        ) {
                            Text(ch.label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                val canSubmit = !uiState.authLoading && username.isNotBlank() && password.isNotBlank()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (canSubmit) primaryBg else primaryBg.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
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
                                onBack()
                            }
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (uiState.authLoading) "Připojuji…" else "Připojit",
                        color = primaryFg,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    )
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
    isPassword: Boolean = false
) {
    val sem = LocalStudentColors.current
    val bg = if (sem.isDark) Color(0xFF0A0A0D) else Color.White
    val border = if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg, RoundedCornerShape(10.dp))
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (value.isEmpty()) {
            Text(placeholder, fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 13.sp),
            cursorBrush = SolidColor(sem.accentBlue),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
