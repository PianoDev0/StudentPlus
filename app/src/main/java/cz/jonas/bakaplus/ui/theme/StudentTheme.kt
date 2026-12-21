package cz.jonas.bakaplus.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat
import cz.jonas.bakaplus.data.repository.AppThemeMode
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

@Immutable
data class StudentSemanticColors(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val sheetBackground: Color,
    val modalBackground: Color,
    val accentBlue: Color,
    val recordedBg: Color,
    val recordedBorder: Color,
    val changedBg: Color,
    val changedBorder: Color,
    val changedText: Color,
    val canceledBg: Color,
    val canceledBorder: Color,
    val canceledText: Color,
    val currentBorder: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color
)

val LocalStudentColors = staticCompositionLocalOf {
    StudentSemanticColors(
        isDark = true,
        isAmoled = false,
        sheetBackground = Color.Black,
        modalBackground = Color(0xFF08080A),
        accentBlue = Color(0xFF3B82F6),
        recordedBg = Color(0xFF132238),
        recordedBorder = Color(0xFF2563EB),
        changedBg = Color(0xFF291C07),
        changedBorder = Color(0xFFD97706),
        changedText = Color(0xFFFBBF24),
        canceledBg = Color(0xFF280F13),
        canceledBorder = Color(0xFFDC2626),
        canceledText = Color(0xFFF87171),
        currentBorder = Color(0xFF60A5FA),
        positive = Color(0xFF34D399),
        warning = Color(0xFFFBBF24),
        danger = Color(0xFFF87171)
    )
}

@Composable
@ReadOnlyComposable
fun isThemeDark(mode: AppThemeMode): Boolean = when (mode) {
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun StudentNativeTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = isThemeDark(themeMode)

    val controller = remember(themeMode, darkTheme) {
        ThemeController(
            colorSchemeMode = when (themeMode) {
                AppThemeMode.SYSTEM -> ColorSchemeMode.System
                AppThemeMode.LIGHT -> ColorSchemeMode.Light
                AppThemeMode.DARK -> ColorSchemeMode.Dark
            },
            keyColor = Color(0xFF2563EB),
            isDark = darkTheme
        )
    }

    val semantics = remember(darkTheme) {
        if (darkTheme) {
            StudentSemanticColors(
                isDark = true,
                isAmoled = false,
                sheetBackground = Color.Black,
                modalBackground = Color(0xFF08080A),
                accentBlue = Color(0xFF3B82F6),
                recordedBg = Color(0xFF132238),
                recordedBorder = Color(0xFF2563EB),
                changedBg = Color(0xFF291C07),
                changedBorder = Color(0xFFD97706),
                changedText = Color(0xFFFBBF24),
                canceledBg = Color(0xFF280F13),
                canceledBorder = Color(0xFFDC2626),
                canceledText = Color(0xFFF87171),
                currentBorder = Color(0xFF60A5FA),
                positive = Color(0xFF34D399),
                warning = Color(0xFFFBBF24),
                danger = Color(0xFFF87171)
            )
        } else {
            StudentSemanticColors(
                isDark = false,
                isAmoled = false,
                sheetBackground = Color.White,
                modalBackground = Color.White,
                accentBlue = Color(0xFF2563EB),
                recordedBg = Color(0xFFEFF6FF),
                recordedBorder = Color(0xFF93C5FD),
                changedBg = Color(0xFFFFFBEB),
                changedBorder = Color(0xFFFCD34D),
                changedText = Color(0xFFB45309),
                canceledBg = Color(0xFFFEF2F2),
                canceledBorder = Color(0xFFFCA5A5),
                canceledText = Color(0xFFDC2626),
                currentBorder = Color(0xFF2563EB),
                positive = Color(0xFF059669),
                warning = Color(0xFFD97706),
                danger = Color(0xFFDC2626)
            )
        }
    }

    MiuixTheme(controller = controller) {
        LaunchedEffect(darkTheme) {
            val window = (context as? Activity)?.window ?: return@LaunchedEffect
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
        val baseColors: Colors = MiuixTheme.colorScheme
        // Pure AMOLED black background/modals, elevated Dark-mode card surfaces everywhere else
        val finalColors = remember(baseColors, darkTheme) {
            if (darkTheme) {
                baseColors.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceVariant = Color(0xFF1E1E24),
                    surfaceContainer = Color(0xFF1A1A20),
                    surfaceContainerHigh = Color(0xFF24242C),
                    surfaceContainerHighest = Color(0xFF2E2E38)
                )
            } else {
                baseColors
            }
        }
        MiuixTheme(colors = finalColors) {
            CompositionLocalProvider(LocalStudentColors provides semantics) {
                content()
            }
        }
    }
}
