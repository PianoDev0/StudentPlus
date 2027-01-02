package cz.jonas.bakaplus.ui.screens.auth

import android.os.Build
import android.view.WindowManager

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.jonas.bakaplus.data.model.LegalTermsDocument
import cz.jonas.bakaplus.data.model.SchoolInfo
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.components.matchesSearch
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.viewmodel.AppUiState
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LoginScreen(
    uiState: AppUiState,
    initialMode: Int = 0,
    onLoadSchools: () -> Unit,
    onLoadLegalTerms: () -> Unit = {},
    onLoginCentral: (String, String) -> Unit,
    onRegisterCentral: (String, String, String, String, Boolean, String) -> Unit,
    onLoginOneTime: (baseUrl: String, username: String, password: String, provider: String) -> Unit,
    onQuickLogin: (userId: String) -> Unit = {},
    onForgotPassword: (identifier: String, onDone: (Boolean, String, String?) -> Unit) -> Unit = { _, cb -> cb(false, "Nedostupné", null) },
    onResetPassword: (identifier: String, code: String, newPassword: String, onDone: (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Nedostupné") },
    onCancel: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) {
        onLoadSchools()
        onLoadLegalTerms()
    }

    val sem = LocalStudentColors.current
    val isDark = sem.isDark
    val haptic = LocalHaptic.current

    // Modes: 0 = login, 1 = register, 2 = onetime, 3 = forgot
    var mode by remember(initialMode) { mutableIntStateOf(initialMode) }
    var showManualAuth by remember(onCancel, uiState.savedCentralAccounts.size) {
        mutableStateOf(onCancel != null || uiState.savedCentralAccounts.isEmpty())
    }
    var switchingUserId by remember { mutableStateOf<String?>(null) }

    var identifier by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    // Forgot password state
    var forgotStep by remember { mutableIntStateOf(0) } // 0 = request, 1 = confirm
    var forgotCode by remember { mutableStateOf("") }
    var forgotInfo by remember { mutableStateOf("") }
    var forgotDevCode by remember { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    // One-time school login state
    var provider by remember { mutableStateOf("bakalari") }
    var schoolSearch by remember { mutableStateOf("") }
    var selectedSchool by remember { mutableStateOf<SchoolInfo?>(null) }

    var showPrivacyInfo by remember { mutableStateOf(false) }
    var showTermsSheet by remember { mutableStateOf(false) }
    var acceptedTerms by remember { mutableStateOf(false) }
    val legalTerms = uiState.legalTerms ?: LegalTermsDocument.FALLBACK
    val uriHandler = LocalUriHandler.current

    val isAccountPickerView = onCancel == null && uiState.savedCentralAccounts.isNotEmpty() && !showManualAuth
    val effectiveError = localError ?: uiState.authError

    val filteredSchools = remember(uiState.schools, schoolSearch) {
        val q = schoolSearch.trim().lowercase()
        if (q.length < 2) emptyList()
        else uiState.schools.filter {
            matchesSearch(q, it.name, it.city, it.url)
        }.distinctBy { it.url.trim().trimEnd('/').lowercase().ifBlank { it.name } }.take(20)
    }

    val surfaceBg = if (isDark) Color(0xFF121215) else Color.White
    val borderColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val subText = if (isDark) Color.White.copy(alpha = 0.52f) else Color(0xFF71717A)
    val primaryBg = if (isDark) Color(0xFF27272E) else Color(0xFF18181B)
    val primaryFg = if (isDark) Color(0xFFF4F4F5) else Color.White
    val primaryBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Transparent
    val accentLink = if (isDark) Color.White.copy(alpha = 0.88f) else Color(0xFF18181B)

    LaunchedEffect(uiState.authLoading) {
        if (!uiState.authLoading) switchingUserId = null
    }

    Scaffold(containerColor = if (isDark) Color.Black else Color(0xFFF4F4F5)) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header: Student + red PLUS badge + blue pill + contextual subtitle
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Student",
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isDark) Color.White else Color(0xFF18181B)
                        )
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFEF4444), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("PLUS", fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .background(
                                if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                                RoundedCornerShape(999.dp)
                            )
                            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
                            .padding(horizontal = 11.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Centrální účet Student+",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF3F3F46)
                        )
                    }

                    val subtitle = when {
                        isAccountPickerView -> "Vyber uložený účet nebo se přihlas jiným účtem."
                        mode == 0 -> "Přihlašuješ se účtem Student+, ne přímo heslem ze školy."
                        mode == 1 -> "Nejprve si vytvoř vlastní účet Student+ – Bakaláře nebo EduPage k němu připojíš hned poté."
                        else -> ""
                    }
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            color = subText,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp,
                            modifier = Modifier.widthIn(max = 300.dp)
                        )
                    }
                }

                // Back button (adding account or returning to saved accounts)
                if (onCancel != null) {
                    LoginGhostBackButton("← Zpět do přehledu", isDark, onCancel)
                } else if (uiState.savedCentralAccounts.isNotEmpty() && showManualAuth) {
                    LoginGhostBackButton("← Zpět na uložené účty (${uiState.savedCentralAccounts.size})", isDark) {
                        showManualAuth = false
                        localError = null
                        mode = 0
                    }
                }

                if (isAccountPickerView) {
                    // Saved central accounts picker
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ULOŽENÉ ÚČTY STUDENT+",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            color = subText,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        uiState.savedCentralAccounts.forEach { acc ->
                            val isPrimary = uiState.primaryCentralUserId.isNotBlank() && uiState.primaryCentralUserId == acc.userId
                            val isSwitching = switchingUserId == acc.userId && uiState.authLoading
                            val title = acc.displayName.ifBlank { acc.username.ifBlank { "Student+" } }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(surfaceBg, RoundedCornerShape(16.dp))
                                    .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                                    .clickable(enabled = !uiState.authLoading) {
                                        switchingUserId = acc.userId
                                        localError = null
                                        onQuickLogin(acc.userId)
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
                                        .border(1.dp, borderColor, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = title.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isDark) Color.White else Color(0xFF18181B)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isPrimary) {
                                            Box(
                                                modifier = Modifier
                                                    .background(
                                                        if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                                                        RoundedCornerShape(5.dp)
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "Primární",
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDark) Color.White.copy(alpha = 0.75f) else Color(0xFF3F3F46)
                                                )
                                            }
                                        }
                                    }
                                    val sub = buildString {
                                        if (acc.username.isNotBlank()) append("@${acc.username}")
                                        if (acc.linkedSchoolProvider.isNotBlank()) {
                                            if (isNotEmpty()) append(" · ")
                                            append(if (acc.linkedSchoolProvider == "edupage") "EduPage" else "Bakaláři")
                                        }
                                    }
                                    if (sub.isNotBlank()) {
                                        Text(sub, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = subText, maxLines = 1)
                                    }
                                }

                                if (isSwitching) {
                                    Row(
                                        modifier = Modifier
                                            .background(if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 9.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = if (isDark) Color.White.copy(alpha = 0.8f) else Color(0xFF52525B),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text("Načítám…", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = subText)
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = subText, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        if (!effectiveError.isNullOrBlank()) {
                            LoginErrorBox(effectiveError, null, isDark)
                        }

                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(primaryBg, RoundedCornerShape(14.dp))
                                .border(1.dp, primaryBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    showManualAuth = true
                                    localError = null
                                    mode = 0
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = primaryFg, modifier = Modifier.size(17.dp))
                                Text("Přihlásit se jiným účtem", color = primaryFg, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isDark) Color.White.copy(alpha = 0.07f) else Color(0xFFE4E4E7), RoundedCornerShape(12.dp))
                                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                .clickable {
                                    showManualAuth = true
                                    localError = null
                                    mode = 2
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Jednorázové přihlášení (bez účtu)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF3F3F46)
                            )
                        }
                    }
                } else {
                    // Android-style segmented pill switcher (Login | Register) or back header
                    if (mode == 0 || mode == 1) {
                        val trackBg = if (isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFECEEF1)
                        val trackBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                        val pillBg = if (isDark) Color(0xFF2D2D36) else Color.White
                        val pillBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f)
                        val activeLabelColor = if (isDark) Color.White else Color(0xFF18181B)
                        val inactiveLabelColor = if (isDark) Color.White.copy(alpha = 0.56f) else Color(0xFF71717A)
                        val loginLabelColor by animateColorAsState(
                            targetValue = if (mode == 0) activeLabelColor else inactiveLabelColor,
                            animationSpec = tween(durationMillis = 180),
                            label = "loginLabelColor"
                        )
                        val registerLabelColor by animateColorAsState(
                            targetValue = if (mode == 1) activeLabelColor else inactiveLabelColor,
                            animationSpec = tween(durationMillis = 180),
                            label = "registerLabelColor"
                        )

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(trackBg, CircleShape)
                                .border(1.dp, trackBorder, CircleShape)
                                .padding(4.dp)
                        ) {
                            val halfW = maxWidth / 2
                            val halfWPx = with(LocalDensity.current) { halfW.toPx() }
                            val slideState = animateFloatAsState(
                                targetValue = if (mode == 1) 1f else 0f,
                                animationSpec = spring(
                                    stiffness = Spring.StiffnessMediumLow,
                                    dampingRatio = 0.86f
                                ),
                                label = "loginTabSlide"
                            )
                            Box(
                                modifier = Modifier
                                    .graphicsLayer { translationX = slideState.value * halfWPx }
                                    .width(halfW)
                                    .height(40.dp)
                                    .shadow(
                                        elevation = if (isDark) 4.dp else 3.dp,
                                        shape = CircleShape,
                                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.12f),
                                        spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.12f)
                                    )
                                    .background(pillBg, CircleShape)
                                    .border(1.dp, pillBorder, CircleShape)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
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
                                            if (mode != 0) {
                                                haptic("tick")
                                                mode = 0
                                                localError = null
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Přihlášení",
                                        fontSize = 13.5.sp,
                                        fontWeight = if (mode == 0) FontWeight.SemiBold else FontWeight.Medium,
                                        color = loginLabelColor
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
                                            if (mode != 1) {
                                                haptic("tick")
                                                mode = 1
                                                localError = null
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Registrace",
                                        fontSize = 13.5.sp,
                                        fontWeight = if (mode == 1) FontWeight.SemiBold else FontWeight.Medium,
                                        color = registerLabelColor
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(surfaceBg, RoundedCornerShape(12.dp))
                                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (mode == 2) "Jednorázové přihlášení" else "Obnovení hesla",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "← Zpět na přihlášení",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentLink,
                                modifier = Modifier.clickable {
                                    mode = 0
                                    localError = null
                                    forgotStep = 0
                                }
                            )
                        }
                    }

                    // Form fields per mode
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        when (mode) {
                            0 -> {
                                // Neutral modern info notice card
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.035f), RoundedCornerShape(12.dp))
                                        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(Icons.Rounded.Info, contentDescription = null, tint = subText, modifier = Modifier.size(16.dp).padding(top = 1.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Nejde o přihlášení do Bakalářů / EduPage",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color.White.copy(alpha = 0.90f) else Color(0xFF18181B)
                                        )
                                        val note = buildAnnotatedString {
                                            append("Jsi tu poprvé? Nejprve se ")
                                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline, color = accentLink)) {
                                                append("zaregistruj")
                                            }
                                            append(" a školu pak připojíš jedním klikem uvnitř, nebo zvol Jednorázové přihlášení níže.")
                                        }
                                        Text(
                                            text = note,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp,
                                            color = subText,
                                            modifier = Modifier.clickable {
                                                mode = 1
                                                localError = null
                                            }
                                        )
                                    }
                                }

                                LoginInput(
                                    value = identifier,
                                    onValueChange = { identifier = it },
                                    placeholder = "E-mail nebo jméno účtu Student+",
                                    icon = Icons.Rounded.Person,
                                    isDark = isDark
                                )
                            }

                            1 -> {
                                LoginInput(displayName, { displayName = it }, "Jméno (např. Pepa Novák)", Icons.Rounded.Person, isDark)
                                LoginInput(username, { username = it }, "Přezdívka / uživatelské jméno (min. 3 znaky)", Icons.Rounded.Person, isDark, prefixText = "@")
                                LoginInput(email, { email = it }, "E-mail", Icons.Rounded.Email, isDark, keyboardType = KeyboardType.Email)
                            }

                            2 -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF59E0B).copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "Jednorázová relace se smaže po zavření aplikace. Bez Strava.cz, spojů, notifikací, synchronizace a chatu.",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
                                    )
                                }

                                // Sliding spring pill switcher (Bakaláři | EduPage)
                                val pTrackBg = if (isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFECEEF1)
                                val pPillBg = if (isDark) Color(0xFF2D2D36) else Color.White
                                val pPillBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f)
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .background(pTrackBg, CircleShape)
                                        .border(1.dp, borderColor, CircleShape)
                                        .padding(3.dp)
                                ) {
                                    val halfW = maxWidth / 2
                                    val halfWPx = with(LocalDensity.current) { halfW.toPx() }
                                    val pSlide = animateFloatAsState(
                                        targetValue = if (provider == "edupage") 1f else 0f,
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.86f),
                                        label = "oneTimeProviderSlide"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .graphicsLayer { translationX = pSlide.value * halfWPx }
                                            .width(halfW)
                                            .height(34.dp)
                                            .shadow(
                                                elevation = if (isDark) 3.dp else 2.dp,
                                                shape = CircleShape,
                                                ambientColor = Color.Black.copy(alpha = if (isDark) 0.40f else 0.10f),
                                                spotColor = Color.Black.copy(alpha = if (isDark) 0.40f else 0.10f)
                                            )
                                            .background(pPillBg, CircleShape)
                                            .border(1.dp, pPillBorder, CircleShape)
                                    )
                                    Row(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                                    if (provider != "bakalari") {
                                                        haptic("tick")
                                                        provider = "bakalari"
                                                        localError = null
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Bakaláři", fontSize = 12.5.sp, fontWeight = if (provider == "bakalari") FontWeight.SemiBold else FontWeight.Medium, color = if (provider == "bakalari") MiuixTheme.colorScheme.onSurface else subText)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                                    if (provider != "edupage") {
                                                        haptic("tick")
                                                        provider = "edupage"
                                                        localError = null
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("EduPage", fontSize = 12.5.sp, fontWeight = if (provider == "edupage") FontWeight.SemiBold else FontWeight.Medium, color = if (provider == "edupage") MiuixTheme.colorScheme.onSurface else subText)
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
                                                .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                                .clickable { selectedSchool = null; schoolSearch = "" }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = if (isDark) Color.White else Color(0xFF18181B), modifier = Modifier.size(16.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(picked.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                if (picked.city.isNotBlank()) Text(picked.city, fontSize = 11.sp, color = subText, maxLines = 1)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .background(if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f), RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text("Změnit", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurface)
                                            }
                                        }
                                    } else {
                                        LoginInput(schoolSearch, { schoolSearch = it }, "Název/město školy nebo https://…", Icons.Rounded.Search, isDark)
                                        if (filteredSchools.isNotEmpty()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 180.dp)
                                                    .verticalScroll(rememberScrollState())
                                                    .background(if (isDark) MiuixTheme.colorScheme.surfaceContainer else Color.White, RoundedCornerShape(12.dp))
                                                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                            ) {
                                                filteredSchools.forEachIndexed { idx, s ->
                                                    if (idx > 0) {
                                                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(borderColor))
                                                    }
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                selectedSchool = s
                                                                schoolSearch = s.name
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.School, contentDescription = null, tint = subText.copy(alpha = 0.7f), modifier = Modifier.size(15.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(s.name, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            if (s.city.isNotBlank()) Text(s.city, fontSize = 11.sp, color = subText, maxLines = 1)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                LoginInput(
                                    value = identifier,
                                    onValueChange = { identifier = it },
                                    placeholder = if (provider == "edupage") "Přihlašovací jméno / e-mail" else "Uživatelské jméno",
                                    icon = Icons.Rounded.Person,
                                    isDark = isDark
                                )
                            }

                            3 -> {
                                if (forgotStep == 0) {
                                    LoginInput(identifier, { identifier = it }, "E-mail nebo uživatelské jméno", Icons.Rounded.Email, isDark)
                                } else {
                                    if (forgotInfo.isNotBlank()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color(0xFF3B82F6).copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                                .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(forgotInfo, fontSize = 12.sp, color = if (isDark) Color(0xFFDBEAFE) else Color(0xFF1E3A8A))
                                            if (!forgotDevCode.isNullOrBlank()) {
                                                Text("Dev kód: $forgotDevCode", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFF60A5FA))
                                            }
                                        }
                                    }
                                    LoginInput(forgotCode, { forgotCode = it.filter(Char::isDigit).take(6) }, "6místný kód z e-mailu", Icons.Rounded.Lock, isDark, prefixText = "#", keyboardType = KeyboardType.Number)
                                }
                            }
                        }

                        if (mode != 3 || forgotStep == 1) {
                            LoginInput(
                                value = password,
                                onValueChange = { password = it },
                                placeholder = when (mode) {
                                    0 -> "Heslo k účtu Student+"
                                    2 -> "Heslo ke školnímu účtu"
                                    3 -> "Nové heslo (min. 6 znaků)"
                                    else -> "Nové heslo pro Student+ (min. 6 znaků)"
                                },
                                icon = Icons.Rounded.Lock,
                                isDark = isDark,
                                isPassword = !showPassword,
                                trailing = {
                                    if (password.isNotEmpty()) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Zobrazit heslo",
                                            tint = subText,
                                            modifier = Modifier.size(18.dp).clickable { showPassword = !showPassword }
                                        )
                                    }
                                }
                            )
                        }

                        if (mode == 0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Text(
                                    text = "Zapomenuté heslo?",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentLink,
                                    modifier = Modifier.clickable {
                                        mode = 3
                                        forgotStep = 0
                                        forgotCode = ""
                                        forgotInfo = ""
                                        localError = null
                                    }
                                )
                            }
                        }

                        if (mode == 1 || (mode == 3 && forgotStep == 1)) {
                            LoginInput(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it },
                                placeholder = "Potvrzení hesla",
                                icon = Icons.Rounded.Lock,
                                isDark = isDark,
                                isPassword = !showPassword
                            )
                        }

                        if (mode == 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .background(
                                            if (acceptedTerms) {
                                                if (isDark) Color.White else Color(0xFF18181B)
                                            } else {
                                                Color.Transparent
                                            },
                                            RoundedCornerShape(6.dp)
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            color = if (acceptedTerms) {
                                                if (isDark) Color.White else Color(0xFF18181B)
                                            } else {
                                                if (isDark) Color.White.copy(alpha = 0.28f) else Color(0xFFA1A1AA)
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .clickable { acceptedTerms = !acceptedTerms },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (acceptedTerms) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF09090B) else Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val labelColor = if (isDark) Color.White.copy(alpha = 0.65f) else Color(0xFF52525B)
                                    val linkColor = if (isDark) Color.White.copy(alpha = 0.92f) else Color(0xFF18181B)
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(SpanStyle(color = labelColor)) {
                                                append("Souhlasím s ")
                                            }
                                            withStyle(
                                                SpanStyle(
                                                    color = linkColor,
                                                    fontWeight = FontWeight.Medium,
                                                    textDecoration = TextDecoration.Underline
                                                )
                                            ) {
                                                append("podmínkami používání")
                                            }
                                            withStyle(SpanStyle(color = labelColor.copy(alpha = 0.7f))) {
                                                append(" (MIT)")
                                            }
                                        },
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.clickable {
                                            onLoadLegalTerms()
                                            showTermsSheet = true
                                        }
                                    )
                                }
                            }
                        }

                        if (!effectiveError.isNullOrBlank()) {
                            LoginErrorBox(
                                message = effectiveError,
                                tip = if (mode == 0) "Tip: Zadej heslo ke svému centrálnímu účtu Student+, nikoli heslo ze školy (Bakaláři / EduPage)." else null,
                                isDark = isDark
                            )
                        }

                        // Primary submit button (modern monochrome Miuix style)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (uiState.authLoading) primaryBg.copy(alpha = 0.65f) else primaryBg,
                                    RoundedCornerShape(14.dp)
                                )
                                .border(1.dp, primaryBorder, RoundedCornerShape(14.dp))
                                .clickable(enabled = !uiState.authLoading) {
                                    localError = null
                                    when (mode) {
                                        0 -> onLoginCentral(identifier.trim(), password)
                                        1 -> {
                                            if (username.trim().length < 3 || email.isBlank() || password.length < 6) {
                                                localError = "Vyplň jméno (min. 3 znaky), e-mail a heslo (min. 6 znaků)."
                                            } else if (password != confirmPassword) {
                                                localError = "Hesla se neshodují."
                                            } else if (!acceptedTerms) {
                                                localError = "Pro registraci musíš souhlasit s podmínkami používání."
                                            } else {
                                                onRegisterCentral(
                                                    email.trim(),
                                                    username.trim(),
                                                    password,
                                                    displayName.trim().ifBlank { username.trim() },
                                                    true,
                                                    legalTerms.version
                                                )
                                            }
                                        }
                                        2 -> {
                                            val url = when {
                                                provider == "edupage" -> "https://login1.edupage.org"
                                                selectedSchool != null -> selectedSchool!!.url
                                                schoolSearch.trim().let { it.startsWith("http", ignoreCase = true) || (it.contains('.') && !it.contains(' ')) } -> {
                                                    val raw = schoolSearch.trim().trimEnd('/')
                                                    if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) raw else "https://$raw"
                                                }
                                                else -> ""
                                            }
                                            if (provider == "bakalari" && url.isBlank()) {
                                                localError = "Vyber školu ze seznamu nebo zadej URL Bakalářů."
                                            } else if (identifier.isBlank() || password.isBlank()) {
                                                localError = "Vyplň přihlašovací jméno i heslo."
                                            } else {
                                                onLoginOneTime(url, identifier.trim(), password, provider)
                                            }
                                        }
                                        3 -> {
                                            if (forgotStep == 0) {
                                                onForgotPassword(identifier.trim()) { ok, msg, dev ->
                                                    if (ok) {
                                                        forgotInfo = msg
                                                        forgotDevCode = dev
                                                        forgotStep = 1
                                                    } else {
                                                        localError = msg
                                                    }
                                                }
                                            } else {
                                                if (forgotCode.length != 6) localError = "Zadej 6místný kód z e-mailu."
                                                else if (password.length < 6) localError = "Nové heslo musí mít alespoň 6 znaků."
                                                else if (password != confirmPassword) localError = "Hesla se neshodují."
                                                else onResetPassword(identifier.trim(), forgotCode, password) { ok, err ->
                                                    if (ok) {
                                                        mode = 0
                                                        forgotStep = 0
                                                        password = ""
                                                        confirmPassword = ""
                                                        forgotCode = ""
                                                    } else {
                                                        localError = err
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                .padding(vertical = 15.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (uiState.authLoading) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, color = primaryFg, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = when {
                                        uiState.authLoading && mode == 0 -> "Přihlašuji…"
                                        uiState.authLoading && mode == 1 -> "Vytvářím účet…"
                                        uiState.authLoading && mode == 2 -> "Přihlašuji hosta…"
                                        uiState.authLoading -> "Odesílám…"
                                        mode == 0 -> "Přihlásit se do Student+"
                                        mode == 1 -> "Vytvořit účet Student+"
                                        mode == 2 -> "Pokračovat jednorázově"
                                        forgotStep == 0 -> "Odeslat pokyny na e-mail"
                                        else -> "Nastavit nové heslo"
                                    },
                                    color = primaryFg,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                if (!uiState.authLoading) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = primaryFg, modifier = Modifier.size(17.dp))
                                }
                            }
                        }

                        if (mode == 0 || mode == 1) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isDark) Color.White.copy(alpha = 0.07f) else Color(0xFFE4E4E7), RoundedCornerShape(12.dp))
                                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                    .clickable {
                                        mode = 2
                                        localError = null
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Jednorázové přihlášení (bez účtu)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF3F3F46)
                                )
                            }
                        }
                    }
                }

                // Footer: central account & security info · How it works?
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.06f))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPrivacyInfo = true }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(15.dp))
                        Text(
                            text = "Centrální účet & zabezpečení · Jak to funguje?",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = subText
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = subText, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Pure black modal sheet explaining how Student+ central account works
        OverlayBottomSheet(
            show = showPrivacyInfo,
            backgroundColor = sem.sheetBackground,
            onDismissRequest = { showPrivacyInfo = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color(0xFF10B981).copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(19.dp))
                        }
                        Column {
                            Text("Jak funguje účet Student+", fontSize = 16.5.sp, fontWeight = FontWeight.Black)
                            Text("Přehledné a bezpečné propojení se školou", fontSize = 11.5.sp, color = subText)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(if (isDark) MiuixTheme.colorScheme.surfaceContainer else Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
                            .clickable { showPrivacyInfo = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Zavřít", modifier = Modifier.size(17.dp))
                    }
                }

                InfoStepCard("1", Color(0xFF3B82F6), "Jeden centrální účet pro vše", "Pod jedním přihlášením do Student+ si spravuješ propojené školy (Bakaláři / EduPage), jídelnu Strava.cz i předvolby napříč zařízeními.", isDark)
                InfoStepCard("2", Color(0xFF10B981), "Hesla ke škole neukládáme", "Údaje ke škole či Strava.cz se použijí jen jednou při ověření k získání šifrovaného tokenu a okamžitě se zahodí.", isDark)
                InfoStepCard("3", Color(0xFF0EA5E9), "Plná kontrola nad daty", "V nastavení můžeš kdykoliv odpojit školu i jídelnu nebo trvale smazat celý účet včetně všech uložených dat.", isDark)

                Button(
                    onClick = { showPrivacyInfo = false },
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Rozumím", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Minimalist server-driven terms and privacy fullscreen dialog
        if (showTermsSheet) {
            val screenBg = if (isDark) Color(0xFF0A0A0D) else Color(0xFFF6F6F8)
            val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
            val bodyColor = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF52525B)
            val primaryColor = if (isDark) Color.White else Color(0xFF18181B)
            val onPrimaryColor = if (isDark) Color(0xFF09090B) else Color.White
            val formattedDate = remember(legalTerms.updatedAt) {
                val parts = legalTerms.updatedAt.trim().split("-")
                if (parts.size == 3) "${parts[2].toIntOrNull() ?: parts[2]}.\u00A0${parts[1].toIntOrNull() ?: parts[1]}.\u00A0${parts[0]}"
                else legalTerms.updatedAt
            }

            Dialog(
                onDismissRequest = { showTermsSheet = false },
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
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                legalTerms.title,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f))
                                .clickable {
                                    haptic("tick")
                                    showTermsSheet = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Zavřít",
                                tint = primaryColor,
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

                    SelectionContainer(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    legalTerms.subtitle,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = bodyColor
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Verze\u00A0${legalTerms.version}",
                                        fontSize = 12.sp,
                                        color = subText
                                    )
                                    Text(
                                        formattedDate,
                                        fontSize = 12.sp,
                                        color = subText
                                    )
                                    Text(
                                        legalTerms.license,
                                        fontSize = 12.sp,
                                        color = subText
                                    )
                                }
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                legalTerms.sections.forEachIndexed { idx, section ->
                                    if (idx > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(dividerColor)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            section.title,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryColor
                                        )
                                        Text(
                                            section.body,
                                            fontSize = 13.5.sp,
                                            lineHeight = 20.sp,
                                            color = bodyColor
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(dividerColor)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Otevřít na webu",
                                    fontSize = 12.5.sp,
                                    color = primaryColor.copy(alpha = 0.8f),
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier.clickable {
                                        runCatching { uriHandler.openUri("https://studentplus.cz/terms") }
                                    }
                                )
                                Text(
                                    "GitHub (${legalTerms.license})",
                                    fontSize = 12.5.sp,
                                    color = primaryColor.copy(alpha = 0.8f),
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier.clickable {
                                        runCatching { uriHandler.openUri(legalTerms.repoUrl) }
                                    }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.6.dp)
                            .background(dividerColor)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(primaryColor, RoundedCornerShape(14.dp))
                                .clickable {
                                    haptic("tick")
                                    acceptedTerms = true
                                    showTermsSheet = false
                                }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Souhlasím",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = onPrimaryColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptic("tick")
                                    showTermsSheet = false
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Zavřít",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = subText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginGhostBackButton(label: String, isDark: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
            .border(1.dp, if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color.White.copy(alpha = 0.8f) else Color(0xFF3F3F46))
    }
}

@Composable
private fun LoginInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    isDark: Boolean,
    prefixText: String? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    trailing: (@Composable () -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val bg = if (isDark) Color(0xFF121215) else Color.White
    val borderTarget = when {
        focused -> if (isDark) Color.White.copy(alpha = 0.34f) else Color(0xFF18181B).copy(alpha = 0.36f)
        else -> if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)
    }
    val border by animateColorAsState(
        targetValue = borderTarget,
        animationSpec = tween(150),
        label = "loginInputBorder"
    )
    val hint = if (isDark) Color.White.copy(alpha = 0.34f) else Color(0xFFA1A1AA)
    val iconTint = if (focused) {
        if (isDark) Color.White.copy(alpha = 0.80f) else Color(0xFF18181B)
    } else hint
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg, RoundedCornerShape(12.dp))
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (prefixText != null) {
            Text(prefixText, fontSize = 14.sp, fontWeight = FontWeight.Black, color = iconTint)
        } else {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = hint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                textStyle = TextStyle(color = if (isDark) Color.White else Color(0xFF18181B), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                cursorBrush = SolidColor(if (isDark) Color.White else Color(0xFF18181B)),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
            )
        }
        trailing?.invoke()
    }
}

@Composable
private fun LoginErrorBox(message: String, tip: String?, isDark: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFEF4444).copy(alpha = 0.10f), RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(message, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C), textAlign = TextAlign.Center)
        if (!tip.isNullOrBlank()) {
            Text(tip, fontSize = 11.sp, color = if (isDark) Color(0xFFFCA5A5).copy(alpha = 0.8f) else Color(0xFFB91C1C).copy(alpha = 0.8f), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun InfoStepCard(num: String, accent: Color, title: String, desc: String, isDark: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isDark) Color(0xFF18181E) else Color(0xFFF8FAFC), RoundedCornerShape(14.dp))
            .border(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f), RoundedCornerShape(14.dp))
            .padding(13.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(accent.copy(alpha = 0.18f), RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(num, fontSize = 12.sp, fontWeight = FontWeight.Black, color = accent)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(desc, fontSize = 11.5.sp, color = if (isDark) Color.White.copy(alpha = 0.7f) else Color(0xFF52525B), lineHeight = 16.sp)
        }
    }
}
