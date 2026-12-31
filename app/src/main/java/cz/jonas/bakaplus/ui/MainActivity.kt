package cz.jonas.bakaplus.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.messaging.FirebaseMessaging
import cz.jonas.bakaplus.data.repository.SettingsRepositoryImpl
import cz.jonas.bakaplus.notifications.LessonAlarmScheduler
import cz.jonas.bakaplus.studentApp
import cz.jonas.bakaplus.system.DeviceSupport
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.components.LocalWindowLayout
import cz.jonas.bakaplus.ui.components.StudentLoadingScreen
import cz.jonas.bakaplus.ui.navigation.LocalSplashActive
import cz.jonas.bakaplus.ui.components.ResetPasswordLinkSheet
import cz.jonas.bakaplus.ui.components.StudentToastHost
import cz.jonas.bakaplus.ui.components.ToastTone
import cz.jonas.bakaplus.ui.components.UpdateReleaseSheet
import cz.jonas.bakaplus.ui.components.WindowLayoutInfo
import cz.jonas.bakaplus.ui.navigation.LocalNavigator
import cz.jonas.bakaplus.ui.navigation.Route
import cz.jonas.bakaplus.ui.navigation.rememberNavigator
import cz.jonas.bakaplus.ui.screens.auth.LoginScreen
import cz.jonas.bakaplus.ui.screens.main.MainScreen
import cz.jonas.bakaplus.ui.theme.LocalEnableBlur
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.theme.StudentNativeTheme
import cz.jonas.bakaplus.ui.theme.isThemeDark
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
import cz.jonas.bakaplus.ui.viewmodel.UiEffect
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection

class MainActivity : AppCompatActivity() {

    private var contentReady = false
    private var splashStartedAt = 0L
    private var pendingIntentState = mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        splashStartedAt = SystemClock.uptimeMillis()
        super.onCreate(savedInstanceState)
        pendingIntentState.value = intent

        splash.setKeepOnScreenCondition { !contentReady }
        splash.setOnExitAnimationListener { splashView -> splashView.remove() }

        requestHighRefreshRate()
        requestNotificationsAndSyncToken()
        LessonAlarmScheduler.scheduleFromPrefs(this)

        setContent {
            val viewModel = viewModel<AppViewModel>()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val toasts by viewModel.toasts.collectAsStateWithLifecycle()
            val activeIntent by pendingIntentState
            var loginInitialMode by remember { mutableIntStateOf(0) }

            LaunchedEffect(Unit) {
                viewModel.effects.collect { effect ->
                    when (effect) {
                        is UiEffect.Toast -> viewModel.notifyToast(effect.message, effect.isError)
                        is UiEffect.TriggerApkUpdate -> {
                            DeviceSupport.downloadAndInstallApk(
                                context = this@MainActivity,
                                apkUrl = effect.apkUrl,
                                onProgress = {
                                    if (it >= 100) {
                                        viewModel.setUpdateProgress(null)
                                        viewModel.dismissUpdateModal()
                                    } else {
                                        viewModel.setUpdateProgress(it)
                                    }
                                },
                                onError = { msg ->
                                    viewModel.setUpdateProgress(null)
                                    viewModel.notifyToast(msg, isError = true)
                                }
                            )
                        }
                    }
                }
            }

            // Handle App Links (/reset-password, /verify-email) regardless of auth state
            LaunchedEffect(activeIntent, uiState.isBootstrapped) {
                if (uiState.isBootstrapped && activeIntent != null) {
                    val i = activeIntent!!
                    val uri = i.data
                    val path = uri?.path.orEmpty()
                    if (uri != null && (path.startsWith("/reset-password") || path.startsWith("/verify-email"))) {
                        viewModel.handleAppLinkUri(uri)
                        i.data = null
                        pendingIntentState.value = null
                    }
                }
            }

            // Reliable notification deep-link routing (cold-start and warm-start) once bootstrapped and authenticated
            LaunchedEffect(activeIntent, uiState.isBootstrapped, uiState.isAuthenticated) {
                if (uiState.isBootstrapped && uiState.isAuthenticated && activeIntent != null) {
                    val i = activeIntent!!
                    val rawType = i.getStringExtra("type")?.trim()?.lowercase().orEmpty()
                    val rawTab = i.getStringExtra("targetTab")?.trim()?.lowercase().orEmpty()
                    val rawSubject = i.getStringExtra("targetSubject")?.trim().orEmpty()
                    val rawMsgId = i.getStringExtra("messageId")?.trim().orEmpty()
                    val rawChatId = i.getStringExtra("chatId")?.trim().orEmpty()
                    val targetTab = if (rawType == "message" || rawTab == "komens" || rawSubject.startsWith("komens", ignoreCase = true)) {
                        "komens"
                    } else {
                        rawTab.ifBlank {
                            when (rawType) {
                                "grade" -> "marks"
                                "homework" -> "homeworks"
                                "message" -> "komens"
                                "timetable" -> "dashboard"
                                "absence" -> "absence"
                                "chat", "qero" -> "chat"
                                else -> null
                            }
                        }
                    }
                    val resolvedMsgId = rawMsgId.ifBlank {
                        if (rawSubject.startsWith("komens:", ignoreCase = true)) rawSubject.substringAfter(":").trim() else ""
                    }.takeIf { it.isNotBlank() }
                    val resolvedSubject = rawSubject.takeIf { it.isNotBlank() && !it.startsWith("komens", ignoreCase = true) }
                    if (!targetTab.isNullOrBlank()) {
                        viewModel.handleNotificationDeepLink(
                            targetTab = targetTab,
                            targetSubject = resolvedSubject,
                            messageId = resolvedMsgId,
                            chatId = rawChatId.takeIf { it.isNotBlank() },
                            accountId = i.getStringExtra("accountId"),
                            userId = i.getStringExtra("userId")
                        )
                        i.removeExtra("targetTab")
                        i.removeExtra("type")
                        i.removeExtra("targetSubject")
                        i.removeExtra("messageId")
                        i.removeExtra("chatId")
                        i.removeExtra("qeroType")
                        i.removeExtra("accountId")
                        i.removeExtra("userId")
                    }
                    pendingIntentState.value = null
                }
            }

            val darkMode = isThemeDark(uiState.themeMode)
            val context = LocalContext.current
            val config = LocalConfiguration.current
            val windowLayout = remember(config.screenWidthDp, config.screenHeightDp) {
                WindowLayoutInfo(config.screenWidthDp, config.screenHeightDp)
            }
            val hapticsEnabledState = rememberUpdatedState(uiState.hapticsEnabled)
            val triggerHaptic: (String) -> Unit = remember(context) {
                { kind: String ->
                    DeviceSupport.performHaptic(context, hapticsEnabledState.value, kind)
                }
            }
            LaunchedEffect(toasts.lastOrNull()?.id) {
                val latest = toasts.lastOrNull()
                if (latest != null && latest.tone == ToastTone.ERROR) {
                    triggerHaptic("error")
                }
            }
            val lifecycleOwner = LocalLifecycleOwner.current
            val biometricLockState = rememberUpdatedState(uiState.biometricLock)
            val isAuthenticatedState = rememberUpdatedState(uiState.isAuthenticated)
            val isUnlockedState = rememberUpdatedState(uiState.isUnlocked)
            val transitCfgState = rememberUpdatedState(uiState.transitConfig)
            DisposableEffect(lifecycleOwner) {
                var wasInBackground = false
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            wasInBackground = true
                            viewModel.qeroManager.onAppBackgrounded()
                            if (!this@MainActivity.isChangingConfigurations &&
                                !DeviceSupport.isBiometricPromptActive &&
                                biometricLockState.value &&
                                isAuthenticatedState.value
                            ) {
                                viewModel.setUnlocked(false)
                            }
                        }
                        Lifecycle.Event.ON_RESUME -> {
                            studentApp.networkMonitor.refreshNow()
                            viewModel.sendDailyPingIfNeeded()
                            if (wasInBackground && isAuthenticatedState.value && isUnlockedState.value) {
                                wasInBackground = false
                                // Always notify QeroManager on resume so isAppInForeground never gets stuck false during transient wake-up network flickers.
                                viewModel.qeroManager.onAppResumed()
                                if (studentApp.networkMonitor.checkOnlineNow()) {
                                    viewModel.refreshAll(silent = true)
                                    val tCfg = transitCfgState.value
                                    if (tCfg.enabled && tCfg.fromStop != null && tCfg.toStop != null) {
                                        viewModel.loadTransitConnections()
                                    }
                                }
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            DisposableEffect(darkMode) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkMode },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkMode }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                onDispose { }
            }

            var showColdStartSplash by remember { mutableStateOf(true) }
            LaunchedEffect(uiState.isBootstrapped) {
                if (uiState.isBootstrapped) {
                    delay(320L)
                    showColdStartSplash = false
                }
            }

            StudentNativeTheme(themeMode = uiState.themeMode) {
                CompositionLocalProvider(
                    LocalWindowLayout provides windowLayout,
                    LocalHaptic provides triggerHaptic,
                    LocalSplashActive provides (
                        !uiState.isBootstrapped ||
                            showColdStartSplash ||
                            uiState.isLoading ||
                            uiState.isTimetableLoading
                    )
                ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (uiState.isBootstrapped && uiState.isAuthenticated && !uiState.isUnlocked) {
                        BiometricLockGate(
                            onRequestUnlock = {
                                DeviceSupport.authenticate(
                                    activity = this@MainActivity,
                                    onSuccess = { viewModel.setUnlocked(true) },
                                    onError = { msg -> viewModel.notifyToast(msg, isError = true) }
                                )
                            }
                        )
                    } else if (uiState.isBootstrapped) {
                        val startRoute = if (uiState.isAuthenticated) Route.Main else Route.Login
                        val navigator = rememberNavigator(startRoute)

                        LaunchedEffect(uiState.isAuthenticated) {
                            val current = navigator.current()
                            if (uiState.isAuthenticated && current == Route.Login) {
                                navigator.replaceAll(Route.Main)
                            } else if (!uiState.isAuthenticated && current != Route.Login) {
                                navigator.replaceAll(Route.Login)
                            }
                        }

                        CompositionLocalProvider(
                            LocalNavigator provides navigator,
                            LocalEnableBlur provides uiState.enableBlur
                        ) {
                            if (uiState.isAuthenticated && uiState.isAddingAccount) {
                                BackHandler { viewModel.cancelAddAccount() }
                                LoginScreen(
                                    uiState = uiState,
                                    initialMode = loginInitialMode,
                                    onLoadSchools = viewModel::preloadSchools,
                                    onLoadLegalTerms = viewModel::preloadLegalTerms,
                                    onLoginCentral = viewModel::loginCentral,
                                    onRegisterCentral = viewModel::registerCentral,
                                    onLoginOneTime = viewModel::loginOneTime,
                                    onQuickLogin = viewModel::quickLoginSavedAccount,
                                    onForgotPassword = viewModel::requestPasswordReset,
                                    onResetPassword = viewModel::confirmPasswordReset,
                                    onCancel = viewModel::cancelAddAccount
                                )
                            } else {
                                NavDisplay(
                                    backStack = navigator.backStack,
                                    effects = NavDisplayEffects(cornerClipRadius = rememberNavSystemCornerRadius()),
                                    onBack = { navigator.pop() }
                                ) {
                                    entry<Route.Login>(swipeDismiss = NavSwipeDirection.None) {
                                        LoginScreen(
                                            uiState = uiState,
                                            initialMode = loginInitialMode,
                                            onLoadSchools = viewModel::preloadSchools,
                                            onLoadLegalTerms = viewModel::preloadLegalTerms,
                                            onLoginCentral = viewModel::loginCentral,
                                            onRegisterCentral = viewModel::registerCentral,
                                            onLoginOneTime = viewModel::loginOneTime,
                                            onQuickLogin = viewModel::quickLoginSavedAccount,
                                            onForgotPassword = viewModel::requestPasswordReset,
                                            onResetPassword = viewModel::confirmPasswordReset
                                        )
                                    }
                                    entry<Route.Main>(swipeDismiss = NavSwipeDirection.None) {
                                        val initialPage = remember { viewModel.initialMainPage() }
                                        MainScreen(
                                            initialPage = initialPage,
                                            uiState = uiState,
                                            viewModel = viewModel
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !uiState.isBootstrapped || showColdStartSplash,
                        exit = fadeOut(animationSpec = tween(durationMillis = 180))
                    ) {
                        StudentLoadingScreen()
                    }

                    ResetPasswordLinkSheet(
                        token = uiState.pendingResetPasswordToken,
                        onSubmit = viewModel::confirmPasswordResetWithToken,
                        onDismiss = viewModel::dismissResetPasswordLink
                    )

                    UpdateReleaseSheet(
                        show = uiState.showUpdateModal && uiState.latestRelease != null,
                        release = uiState.latestRelease,
                        updateProgress = uiState.updateProgress,
                        onInstall = viewModel::installLatestRelease,
                        onDismiss = viewModel::dismissUpdateModal
                    )

                    // Custom pill-style toast host across the whole app (replaces Android Toast)
                    StudentToastHost(
                        toasts = toasts,
                        onDismiss = viewModel::dismissToast,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
                }
                SideEffect { contentReady = true }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingIntentState.value = intent
    }

    private fun requestHighRefreshRate() {
        runCatching {
            val disp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else @Suppress("DEPRECATION") windowManager.defaultDisplay
            val current = disp?.mode ?: return
            val best = disp.supportedModes
                .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
                .maxByOrNull { it.refreshRate }
            if (best != null && best.modeId != current.modeId) {
                window.attributes = window.attributes.apply { preferredDisplayModeId = best.modeId }
            }
        }
    }

    private fun requestNotificationsAndSyncToken() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) {
                    SettingsRepositoryImpl(this).fcmToken = token
                }
            }
        }
    }
}

@Composable
private fun BiometricLockGate(onRequestUnlock: () -> Unit) {
    val sem = LocalStudentColors.current
    LaunchedEffect(Unit) { onRequestUnlock() }
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(sem.accentBlue.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                    .border(1.dp, sem.accentBlue.copy(alpha = 0.30f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = sem.accentBlue,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text("Student+ je uzamčen", fontSize = 20.sp, fontWeight = FontWeight.Black)
            Text(
                "Ověř se pro zobrazení školních dat.",
                fontSize = 14.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Button(onClick = onRequestUnlock, colors = ButtonDefaults.buttonColorsPrimary()) {
                Text("Odemknout", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
