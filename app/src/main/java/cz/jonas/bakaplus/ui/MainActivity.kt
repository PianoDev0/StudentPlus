package cz.jonas.bakaplus.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.messaging.FirebaseMessaging
import cz.jonas.bakaplus.data.repository.SettingsRepositoryImpl
import cz.jonas.bakaplus.notifications.LessonAlarmScheduler
import cz.jonas.bakaplus.system.DeviceSupport
import cz.jonas.bakaplus.ui.navigation.LocalNavigator
import cz.jonas.bakaplus.ui.navigation.Route
import cz.jonas.bakaplus.ui.navigation.rememberNavigator
import cz.jonas.bakaplus.ui.screens.auth.LoginScreen
import cz.jonas.bakaplus.ui.screens.main.MainScreen
import cz.jonas.bakaplus.ui.screens.menu.AboutScreen
import cz.jonas.bakaplus.ui.screens.menu.AbsenceScreen
import cz.jonas.bakaplus.ui.screens.menu.AccountsScreen
import cz.jonas.bakaplus.ui.screens.menu.CertificatesScreen
import cz.jonas.bakaplus.ui.screens.menu.HistoryScreen
import cz.jonas.bakaplus.ui.screens.menu.KomensScreen
import cz.jonas.bakaplus.ui.screens.menu.MeasuresScreen
import cz.jonas.bakaplus.ui.screens.menu.OmluvenkyScreen
import cz.jonas.bakaplus.ui.screens.menu.SettingsScreen
import cz.jonas.bakaplus.ui.screens.menu.StravaScreen
import cz.jonas.bakaplus.ui.theme.LocalEnableBlur
import cz.jonas.bakaplus.ui.theme.StudentNativeTheme
import cz.jonas.bakaplus.ui.theme.isThemeDark
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
import cz.jonas.bakaplus.ui.viewmodel.UiEffect
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection

class MainActivity : AppCompatActivity() {

    private var contentReady = false
    private var splashStartedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        splashStartedAt = SystemClock.uptimeMillis()
        super.onCreate(savedInstanceState)

        splash.setKeepOnScreenCondition {
            !contentReady || SystemClock.uptimeMillis() - splashStartedAt < 250L
        }

        requestHighRefreshRate()
        requestNotificationsAndSyncToken()
        LessonAlarmScheduler.scheduleFromPrefs(this)

        setContent {
            val viewModel = viewModel<AppViewModel>()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var loginInitialMode by remember { mutableIntStateOf(0) }

            LaunchedEffect(Unit) {
                viewModel.effects.collect { effect ->
                    when (effect) {
                        is UiEffect.Toast -> {
                            Toast.makeText(this@MainActivity, effect.message, Toast.LENGTH_SHORT).show()
                        }
                        is UiEffect.TriggerApkUpdate -> {
                            DeviceSupport.downloadAndInstallApk(
                                context = this@MainActivity,
                                apkUrl = effect.apkUrl,
                                onProgress = { viewModel.setUpdateProgress(if (it >= 100) null else it) },
                                onError = { msg ->
                                    viewModel.setUpdateProgress(null)
                                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                                }
                            )
                        }
                    }
                }
            }

            val darkMode = isThemeDark(uiState.themeMode)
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

            StudentNativeTheme(themeMode = uiState.themeMode) {
                if (!uiState.isBootstrapped) {
                    Scaffold { Box(Modifier.fillMaxSize()) }
                } else if (uiState.isAuthenticated && !uiState.isUnlocked) {
                    BiometricLockGate(
                        onRequestUnlock = {
                            DeviceSupport.authenticate(
                                activity = this@MainActivity,
                                onSuccess = { viewModel.setUnlocked(true) },
                                onError = { msg ->
                                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    )
                } else {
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

                    LaunchedEffect(intent) {
                        handleNotificationTarget(intent, viewModel, navigator)
                    }

                    CompositionLocalProvider(
                        LocalNavigator provides navigator,
                        LocalEnableBlur provides uiState.enableBlur
                    ) {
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
                                    onLoginCentral = viewModel::loginCentral,
                                    onRegisterCentral = viewModel::registerCentral,
                                    onLoginOneTime = viewModel::loginOneTime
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
                            entry<Route.Komens>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                                KomensScreen(uiState, viewModel)
                            }
                            entry<Route.Absence>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                                AbsenceScreen(uiState)
                            }
                            entry<Route.Measures>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                                MeasuresScreen(uiState)
                            }
                            entry<Route.Certificates>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                                CertificatesScreen(uiState)
                            }
                            entry<Route.Strava>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                                StravaScreen(uiState, viewModel)
                            }
                            entry<Route.History>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                                HistoryScreen(uiState, viewModel)
                            }
                            entry<Route.Omluvenky>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                                OmluvenkyScreen(uiState, viewModel)
                            }
                            entry<Route.Accounts>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                                AccountsScreen(uiState, viewModel)
                            }
                            entry<Route.Settings>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                                SettingsScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenRegister = { loginInitialMode = 1 }
                                )
                            }
                            entry<Route.About>(swipeDismiss = NavSwipeDirection.LeftToRight) {
                                AboutScreen()
                            }
                        }
                    }
                }
                SideEffect { contentReady = true }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun handleNotificationTarget(intent: Intent?, viewModel: AppViewModel, navigator: cz.jonas.bakaplus.ui.navigation.Navigator) {
        val targetTab = intent?.getStringExtra("targetTab") ?: return
        intent.removeExtra("targetTab")
        when (targetTab) {
            "komens" -> navigator.push(Route.Komens)
            "absence" -> navigator.push(Route.Absence)
            "marks", "homeworks", "dashboard", "menu" -> viewModel.selectMainTabById(targetTab)
        }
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
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            if (!token.isNullOrBlank()) {
                SettingsRepositoryImpl(this).fcmToken = token
            }
        }
    }
}

@Composable
private fun BiometricLockGate(onRequestUnlock: () -> Unit) {
    LaunchedEffect(Unit) { onRequestUnlock() }
    Scaffold {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Student+ je zamčeno", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Button(
                onClick = onRequestUnlock,
                colors = ButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Text("Odemknout", color = androidx.compose.ui.graphics.Color.White)
            }
        }
    }
}
