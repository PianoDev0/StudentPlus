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

    private fun scopedKey(base: String): String {
        val uid = activeUserId.trim()
        return if (uid.isNotEmpty()) "${base}_u_$uid" else base
    }

    private fun readBooleanScoped(base: String, default: Boolean): Boolean {
        val k = scopedKey(base)
        return if (prefs.contains(k)) prefs.getBoolean(k, default) else default
    }

    private fun writeBooleanScoped(base: String, value: Boolean) {
        prefs.edit { putBoolean(scopedKey(base), value) }
    }

    private fun readIntScoped(base: String, default: Int): Int {
        val k = scopedKey(base)
        return if (prefs.contains(k)) prefs.getInt(k, default) else default
    }

    private fun writeIntScoped(base: String, value: Int) {
        prefs.edit { putInt(scopedKey(base), value) }
    }

    private fun readStringScoped(base: String, default: String): String {
        val k = scopedKey(base)
        return if (prefs.contains(k)) (prefs.getString(k, default) ?: default) else default
    }

    private fun writeStringScoped(base: String, value: String) {
        prefs.edit { putString(scopedKey(base), value) }
    }

    /**
     * One-time migration: copy existing global appearance/behavior keys into the first active
     * central account so existing users keep their settings while newly added accounts stay isolated.
     */
    private fun migrateLegacyGlobalSettingsToUser(userId: String) {
        val uid = userId.trim()
        if (uid.isEmpty()) return
        if (prefs.getBoolean("legacyPerAccountSettingsMigrated", false)) return
        val legacyKeys = listOf(
            "native_theme_mode",
            "native_default_tab",
            "native_default_tab_id",
            "defaultMarksView",
            "colorMarks",
            "hapticsEnabled",
            "enableBlur",
            "privacyBlur",
            "blurName",
            "customDisplayName",
            "showRecordedHighlight",
            "hideTips",
            "includePointMarks",
            "defaultSimWeight",
            "widget_show_average",
            "widget_show_homeworks",
            "widget_show_permanent_btn",
            "widget_show_download_btn",
            "widget_show_transit",
            "widget_layout_json",
            "chatPlacement",
            "hiddenMenuSections",
            "bottomNavOrder",
            "bottomNavTabs"
        )
        prefs.edit {
            val all = prefs.all
            for (base in legacyKeys) {
                val target = "${base}_u_$uid"
                if (prefs.contains(target)) continue
                when (val v = all[base]) {
                    is Boolean -> putBoolean(target, v)
                    is Int -> putInt(target, v)
                    is String -> putString(target, v)
                }
            }
            putBoolean("legacyPerAccountSettingsMigrated", true)
        }
    }

    init {
        val existingUid = prefs.getString("activeUserId", "") ?: ""
        if (existingUid.isNotBlank()) {
            migrateLegacyGlobalSettingsToUser(existingUid)
        }
    }

    override var themeMode: AppThemeMode
        get() = AppThemeMode.fromValue(readIntScoped("native_theme_mode", AppThemeMode.DARK.value))
        set(value) = writeIntScoped("native_theme_mode", value.value)

    override var defaultTab: MainTab
        get() = MainTab.fromId(defaultTabId)
        set(value) {
            defaultTabId = value.id
        }

    override var defaultTabId: String
        get() {
            val savedId = readStringScoped("native_default_tab_id", "").trim()
            if (savedId in ALL_BOTTOM_NAV_TAB_IDS) return savedId
            return MainTab.fromIndex(readIntScoped("native_default_tab", MainTab.TIMETABLE.index)).id
        }
        set(value) {
            val clean = if (value in ALL_BOTTOM_NAV_TAB_IDS) value else "dashboard"
            writeStringScoped("native_default_tab_id", clean)
            MainTab.entries.firstOrNull { it.id == clean }?.let { mt ->
                writeIntScoped("native_default_tab", mt.index)
            }
        }

    override var defaultMarksView: String
        get() = if (readStringScoped("defaultMarksView", "subjects") == "recent") "recent" else "subjects"
        set(value) = writeStringScoped("defaultMarksView", if (value == "recent") "recent" else "subjects")

    override var colorMarks: Boolean
        get() = readBooleanScoped("colorMarks", false)
        set(value) = writeBooleanScoped("colorMarks", value)

    override var hapticsEnabled: Boolean
        get() = readBooleanScoped("hapticsEnabled", true)
        set(value) = writeBooleanScoped("hapticsEnabled", value)

    override var enableBlur: Boolean
        get() = readBooleanScoped("enableBlur", false)
        set(value) = writeBooleanScoped("enableBlur", value)

    override var biometricLock: Boolean
        get() = prefs.getBoolean("biometricLock", false)
        set(value) = prefs.edit { putBoolean("biometricLock", value) }

    override var privacyBlur: Boolean
        get() = readBooleanScoped("privacyBlur", false)
        set(value) = writeBooleanScoped("privacyBlur", value)

    override var blurName: Boolean
        get() = readBooleanScoped("blurName", false)
        set(value) = writeBooleanScoped("blurName", value)

    override var customDisplayName: String
        get() = readStringScoped("customDisplayName", "")
        set(value) = writeStringScoped("customDisplayName", value)

    override var showRecordedHighlight: Boolean
        get() = readBooleanScoped("showRecordedHighlight", true)
        set(value) = writeBooleanScoped("showRecordedHighlight", value)

    override var hideTips: Boolean
        get() = readBooleanScoped("hideTips", false)
        set(value) = writeBooleanScoped("hideTips", value)

    override var includePointMarks: Boolean
        get() = readBooleanScoped("includePointMarks", false)
        set(value) = writeBooleanScoped("includePointMarks", value)

    override var defaultSimWeight: Int
        get() = readIntScoped("defaultSimWeight", 1).coerceIn(1, 100)
        set(value) = writeIntScoped("defaultSimWeight", value.coerceIn(1, 100))

    override var widgetsPrefs: DashboardWidgetsPrefs
        get() = DashboardWidgetsPrefs(
            showAverage = readBooleanScoped("widget_show_average", true),
            showHomeworks = readBooleanScoped("widget_show_homeworks", true),
            showPermanentBtn = readBooleanScoped("widget_show_permanent_btn", true),
            showDownloadBtn = readBooleanScoped("widget_show_download_btn", true),
            showTransit = readBooleanScoped("widget_show_transit", true),
            showMeal = readBooleanScoped("widget_show_meal", false),
            layout = decodeWidgetLayoutJson(readStringScoped("widget_layout_json", ""))
        )
        set(value) = prefs.edit {
            putBoolean(scopedKey("widget_show_average"), value.showAverage)
            putBoolean(scopedKey("widget_show_homeworks"), value.showHomeworks)
            putBoolean(scopedKey("widget_show_permanent_btn"), value.showPermanentBtn)
            putBoolean(scopedKey("widget_show_download_btn"), value.showDownloadBtn)
            putBoolean(scopedKey("widget_show_transit"), value.showTransit)
            putBoolean(scopedKey("widget_show_meal"), value.showMeal)
            if (value.layout.isNotEmpty()) {
                putString(scopedKey("widget_layout_json"), encodeWidgetLayoutJson(value.layout))
            } else {
                remove(scopedKey("widget_layout_json"))
            }
        }

    override var chatPlacement: String
        get() = when (val v = readStringScoped("chatPlacement", "hidden")) {
            "navbar", "menu", "hidden" -> v
            else -> "hidden"
        }
        set(value) = writeStringScoped("chatPlacement", if (value in setOf("navbar", "menu", "hidden")) value else "hidden")

    override var hiddenMenuSections: Set<String>
        get() = decodeStringListJson(readStringScoped("hiddenMenuSections", ""))
            .filter { it in HIDEABLE_MENU_SECTION_KEYS }
            .toSet()
        set(value) {
            val clean = value.filter { it in HIDEABLE_MENU_SECTION_KEYS }.sorted()
            writeStringScoped("hiddenMenuSections", encodeStringListJson(clean))
        }

    override var bottomNavOrder: List<String>
        get() {
            val v2Raw = readStringScoped("bottomNavTabs", "")
            if (v2Raw.isNotBlank()) {
                val decoded = decodeStringListJson(v2Raw)
                if (decoded.isNotEmpty()) return normalizeBottomNavOrder(decoded)
            }
            val legacyRaw = readStringScoped("bottomNavOrder", "")
            if (legacyRaw.isNotBlank()) {
                val decoded = decodeStringListJson(legacyRaw)
                if (decoded.isNotEmpty()) {
                    val filtered = if (chatPlacement == "navbar") decoded else decoded.filterNot { it == "chat" }
                    return normalizeBottomNavOrder(filtered)
                }
            }
            return if (chatPlacement == "navbar") {
                normalizeBottomNavOrder(listOf("dashboard", "marks", "chat", "homeworks", "menu"))
            } else {
                DEFAULT_BOTTOM_NAV_ORDER
            }
        }
        set(value) {
            val normalized = normalizeBottomNavOrder(value)
            writeStringScoped("bottomNavTabs", encodeStringListJson(normalized))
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
        if (!isGuest && userId.isNotBlank()) {
            migrateLegacyGlobalSettingsToUser(userId)
        }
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
