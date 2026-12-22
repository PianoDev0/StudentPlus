package cz.jonas.bakaplus.data.repository

import android.content.SharedPreferences

enum class AppThemeMode(val value: Int, val label: String) {
    SYSTEM(0, "Podle systému"),
    LIGHT(1, "Světlý"),
    DARK(2, "Tmavý");

    companion object {
        fun fromValue(v: Int): AppThemeMode = when (v) {
            0 -> SYSTEM
            1 -> LIGHT
            2, 3 -> DARK
            else -> DARK
        }
    }
}

enum class MainTab(val index: Int, val id: String, val label: String) {
    TIMETABLE(0, "dashboard", "Přehled"),
    MARKS(1, "marks", "Známky"),
    HOMEWORKS(2, "homeworks", "Úkoly"),
    MENU(3, "menu", "Menu");

    companion object {
        fun fromIndex(index: Int): MainTab = entries.getOrElse(index) { TIMETABLE }
        fun fromId(id: String?): MainTab = entries.firstOrNull { it.id == id } ?: TIMETABLE
    }
}

data class DashboardWidgetsPrefs(
    val showAverage: Boolean = true,
    val showHomeworks: Boolean = true,
    val showPermanentBtn: Boolean = true,
    val showDownloadBtn: Boolean = true,
    val showTransit: Boolean = true
)

interface SettingsRepository {
    val prefs: SharedPreferences

    var sessionToken: String
    var activeUserId: String
    var activeAccountId: String
    var isGuestSession: Boolean
    var themeMode: AppThemeMode
    var defaultTab: MainTab
    var defaultMarksView: String
    var colorMarks: Boolean
    var hapticsEnabled: Boolean
    var enableBlur: Boolean
    var biometricLock: Boolean
    var privacyBlur: Boolean
    var blurName: Boolean
    var customDisplayName: String
    var showRecordedHighlight: Boolean
    var hideTips: Boolean
    var includePointMarks: Boolean
    var defaultSimWeight: Int
    var widgetsPrefs: DashboardWidgetsPrefs
    var chatPlacement: String
    var savedCentralAccountsJson: String
    var primaryCentralUserId: String
    var autoLoginEnabled: Boolean
    var fcmToken: String

    fun getTransitConfigJson(userId: String): String
    fun setTransitConfigJson(userId: String, json: String)

    fun getPinnedTransitJson(userId: String): String
    fun setPinnedTransitJson(userId: String, json: String)

    fun getRecentTransitRoutesJson(userId: String): String
    fun setRecentTransitRoutesJson(userId: String, json: String)

    fun getCustomWeightsJson(accountId: String): String
    fun setCustomWeightsJson(accountId: String, json: String)

    fun saveSession(token: String, userId: String, accountId: String, isGuest: Boolean)
    fun clearSession()
    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener)
    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener)
}
