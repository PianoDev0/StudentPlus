package cz.jonas.bakaplus.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class SettingsRepositoryImpl(context: Context) : SettingsRepository {

    override val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("BakaPlusPrefs", Context.MODE_PRIVATE)

    override var sessionToken: String
        get() = prefs.getString("sessionToken", "") ?: ""
        set(value) = prefs.edit { putString("sessionToken", value) }

    override var activeUserId: String
        get() = prefs.getString("activeUserId", "") ?: ""
        set(value) = prefs.edit { putString("activeUserId", value) }

    override var activeAccountId: String
        get() = prefs.getString("activeAccountId", "") ?: ""
        set(value) = prefs.edit { putString("activeAccountId", value) }

    override var isGuestSession: Boolean
        get() = prefs.getBoolean("isGuestSession", false)
        set(value) = prefs.edit { putBoolean("isGuestSession", value) }

    override var themeMode: AppThemeMode
        get() = AppThemeMode.fromValue(prefs.getInt("native_theme_mode", AppThemeMode.DARK.value))
        set(value) = prefs.edit { putInt("native_theme_mode", value.value) }

    override var defaultTab: MainTab
        get() = MainTab.fromIndex(prefs.getInt("native_default_tab", MainTab.TIMETABLE.index))
        set(value) = prefs.edit { putInt("native_default_tab", value.index) }

    override var defaultMarksView: String
        get() = if (prefs.getString("defaultMarksView", "subjects") == "recent") "recent" else "subjects"
        set(value) = prefs.edit { putString("defaultMarksView", if (value == "recent") "recent" else "subjects") }

    override var colorMarks: Boolean
        get() = prefs.getBoolean("colorMarks", false)
        set(value) = prefs.edit { putBoolean("colorMarks", value) }

    override var hapticsEnabled: Boolean
        get() = prefs.getBoolean("hapticsEnabled", true)
        set(value) = prefs.edit { putBoolean("hapticsEnabled", value) }

    override var enableBlur: Boolean
        get() = prefs.getBoolean("enableBlur", false)
        set(value) = prefs.edit { putBoolean("enableBlur", value) }

    override var biometricLock: Boolean
        get() = prefs.getBoolean("biometricLock", false)
        set(value) = prefs.edit { putBoolean("biometricLock", value) }

    override var privacyBlur: Boolean
        get() = prefs.getBoolean("privacyBlur", false)
        set(value) = prefs.edit { putBoolean("privacyBlur", value) }

    override var blurName: Boolean
        get() = prefs.getBoolean("blurName", false)
        set(value) = prefs.edit { putBoolean("blurName", value) }

    override var customDisplayName: String
        get() = prefs.getString("customDisplayName", "") ?: ""
        set(value) = prefs.edit { putString("customDisplayName", value) }

    override var showRecordedHighlight: Boolean
        get() = prefs.getBoolean("showRecordedHighlight", true)
        set(value) = prefs.edit { putBoolean("showRecordedHighlight", value) }

    override var hideTips: Boolean
        get() = prefs.getBoolean("hideTips", false)
        set(value) = prefs.edit { putBoolean("hideTips", value) }

    override var includePointMarks: Boolean
        get() = prefs.getBoolean("includePointMarks", false)
        set(value) = prefs.edit { putBoolean("includePointMarks", value) }

    override var defaultSimWeight: Int
        get() = prefs.getInt("defaultSimWeight", 1).coerceIn(1, 100)
        set(value) = prefs.edit { putInt("defaultSimWeight", value.coerceIn(1, 100)) }

    override var widgetsPrefs: DashboardWidgetsPrefs
        get() = DashboardWidgetsPrefs(
            showAverage = prefs.getBoolean("widget_show_average", true),
            showHomeworks = prefs.getBoolean("widget_show_homeworks", true),
            showPermanentBtn = prefs.getBoolean("widget_show_permanent_btn", true),
            showDownloadBtn = prefs.getBoolean("widget_show_download_btn", true),
            showTransit = prefs.getBoolean("widget_show_transit", true)
        )
        set(value) = prefs.edit {
            putBoolean("widget_show_average", value.showAverage)
            putBoolean("widget_show_homeworks", value.showHomeworks)
            putBoolean("widget_show_permanent_btn", value.showPermanentBtn)
            putBoolean("widget_show_download_btn", value.showDownloadBtn)
            putBoolean("widget_show_transit", value.showTransit)
        }

    override var chatPlacement: String
        get() = when (val v = prefs.getString("chatPlacement", "menu")) {
            "navbar", "menu", "hidden" -> v
            else -> "menu"
        }
        set(value) = prefs.edit {
            putString("chatPlacement", if (value in setOf("navbar", "menu", "hidden")) value else "menu")
        }

    override var savedCentralAccountsJson: String
        get() = prefs.getString("savedCentralAccountsJson", "[]") ?: "[]"
        set(value) = prefs.edit { putString("savedCentralAccountsJson", value) }

    override var primaryCentralUserId: String
        get() = prefs.getString("primaryCentralUserId", "") ?: ""
        set(value) = prefs.edit { putString("primaryCentralUserId", value) }

    override var autoLoginEnabled: Boolean
        get() = prefs.getBoolean("autoLoginEnabled", true)
        set(value) = prefs.edit { putBoolean("autoLoginEnabled", value) }

    override var fcmToken: String
        get() = prefs.getString("fcmToken", "") ?: ""
        set(value) = prefs.edit { putString("fcmToken", value) }

    override fun getTransitConfigJson(userId: String): String {
        val key = if (userId.isBlank()) "transitConfig_default" else "transitConfig_$userId"
        return prefs.getString(key, "") ?: ""
    }

    override fun setTransitConfigJson(userId: String, json: String) {
        val key = if (userId.isBlank()) "transitConfig_default" else "transitConfig_$userId"
        prefs.edit { putString(key, json) }
    }

    override fun getPinnedTransitJson(userId: String): String {
        val key = if (userId.isBlank()) "pinnedTransit_default" else "pinnedTransit_$userId"
        return prefs.getString(key, "") ?: ""
    }

    override fun setPinnedTransitJson(userId: String, json: String) {
        val key = if (userId.isBlank()) "pinnedTransit_default" else "pinnedTransit_$userId"
        prefs.edit { putString(key, json) }
    }

    override fun getRecentTransitRoutesJson(userId: String): String {
        val key = "recentTransitRoutes_${userId.ifBlank { "default" }}"
        return prefs.getString(key, "") ?: ""
    }

    override fun setRecentTransitRoutesJson(userId: String, json: String) {
        val key = "recentTransitRoutes_${userId.ifBlank { "default" }}"
        prefs.edit { putString(key, json) }
    }

    override fun getCustomWeightsJson(accountId: String): String {
        val key = "customWeights_${accountId.ifBlank { "default" }}"
        return prefs.getString(key, "") ?: ""
    }

    override fun setCustomWeightsJson(accountId: String, json: String) {
        val key = "customWeights_${accountId.ifBlank { "default" }}"
        prefs.edit { putString(key, json) }
    }

    override fun saveSession(token: String, userId: String, accountId: String, isGuest: Boolean) {
        prefs.edit {
            putString("sessionToken", token)
            putString("activeUserId", userId)
            putString("activeAccountId", accountId)
            putBoolean("isGuestSession", isGuest)
            putBoolean("isLoggedIn", token.isNotBlank())
        }
    }

    override fun clearSession() {
        prefs.edit {
            remove("sessionToken")
            remove("activeUserId")
            remove("activeAccountId")
            putBoolean("isGuestSession", false)
            putBoolean("isLoggedIn", false)
        }
    }

    override fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    override fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }
}
