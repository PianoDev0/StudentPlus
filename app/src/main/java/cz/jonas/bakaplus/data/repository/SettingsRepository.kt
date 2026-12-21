package cz.jonas.bakaplus.data.repository

import android.content.SharedPreferences

enum class AppThemeMode(val value: Int, val label: String) {
    SYSTEM(0, "Podle systému"),
    LIGHT(1, "Světlý"),
    DARK(2, "Tmavý"),
    AMOLED(3, "AMOLED černý");

    companion object {
        fun fromValue(v: Int): AppThemeMode = entries.firstOrNull { it.value == v } ?: AMOLED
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
    val showDownloadBtn: Boolean = true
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
    var showRecordedHighlight: Boolean
    var hideTips: Boolean
    var includePointMarks: Boolean
    var defaultSimWeight: Int
    var widgetsPrefs: DashboardWidgetsPrefs
    var fcmToken: String

    fun saveSession(token: String, userId: String, accountId: String, isGuest: Boolean)
    fun clearSession()
    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener)
    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener)
}
