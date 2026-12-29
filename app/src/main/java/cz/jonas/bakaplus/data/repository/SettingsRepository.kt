package cz.jonas.bakaplus.data.repository

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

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

enum class DashboardWidgetSize(val id: String, val colSpan: Int, val rowSpan: Int, val label: String) {
    COMPACT("1x1", 1, 1, "1×1"),
    WIDE("2x1", 2, 1, "2×1"),
    TALL_NARROW("1x2", 1, 2, "1×2"),
    TALL("2x2", 2, 2, "2×2");

    companion object {
        val ALL: List<DashboardWidgetSize> = listOf(COMPACT, WIDE, TALL_NARROW, TALL)
        fun fromId(id: String?): DashboardWidgetSize = entries.firstOrNull { it.id == id } ?: COMPACT
    }
}

enum class DashboardWidgetType(
    val id: String,
    val title: String,
    val subtitle: String,
    val supportedSizes: List<DashboardWidgetSize>,
    val defaultSize: DashboardWidgetSize
) {
    AVERAGE("average", "Průměr", "Celkový průměr a poslední známky", DashboardWidgetSize.ALL, DashboardWidgetSize.COMPACT),
    HOMEWORKS("homeworks", "Úkoly", "Počet a nejbližší termíny úkolů", DashboardWidgetSize.ALL, DashboardWidgetSize.COMPACT),
    TRANSIT("transit", "Spoje", "Nejbližší odjezdy a linky", DashboardWidgetSize.ALL, DashboardWidgetSize.WIDE),
    NEXT_LESSON("next_lesson", "Aktuální hodina", "Probíhající nebo další hodina", DashboardWidgetSize.ALL, DashboardWidgetSize.WIDE),
    KOMENS("komens", "Komens", "Nepřečtené zprávy ze školy", DashboardWidgetSize.ALL, DashboardWidgetSize.COMPACT),
    MEAL("meal", "Jídelna", "Objednaný oběd a kredit", DashboardWidgetSize.ALL, DashboardWidgetSize.WIDE),
    PERMANENT_BTN("permanent_btn", "Stálý rozvrh", "Přepínač stálého rozvrhu", DashboardWidgetSize.ALL, DashboardWidgetSize.COMPACT),
    DOWNLOAD_BTN("download_btn", "Stáhnout rozvrh", "Export rozvrhu jako PNG", DashboardWidgetSize.ALL, DashboardWidgetSize.COMPACT);

    companion object {
        fun fromId(id: String?): DashboardWidgetType? = entries.firstOrNull { it.id == id }
    }
}

data class DashboardWidgetTile(
    val type: DashboardWidgetType,
    val size: DashboardWidgetSize = type.defaultSize
)

fun encodeWidgetLayoutJson(tiles: List<DashboardWidgetTile>): String {
    val arr = JSONArray()
    tiles.forEach { t ->
        arr.put(
            JSONObject()
                .put("id", t.type.id)
                .put("size", t.size.id)
        )
    }
    return arr.toString()
}

fun decodeWidgetLayoutJson(raw: String?): List<DashboardWidgetTile> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        val seen = HashSet<DashboardWidgetType>()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val type = DashboardWidgetType.fromId(obj.optString("id")) ?: continue
                if (!seen.add(type)) continue
                val parsedSize = DashboardWidgetSize.fromId(obj.optString("size"))
                val safeSize = if (parsedSize in type.supportedSizes) parsedSize else type.defaultSize
                add(DashboardWidgetTile(type = type, size = safeSize))
            }
        }
    }.getOrDefault(emptyList())
}

data class DashboardWidgetsPrefs(
    val showAverage: Boolean = true,
    val showHomeworks: Boolean = true,
    val showPermanentBtn: Boolean = true,
    val showDownloadBtn: Boolean = true,
    val showTransit: Boolean = true,
    val showMeal: Boolean = false,
    val layout: List<DashboardWidgetTile> = emptyList()
) {
    fun effectiveLayout(): List<DashboardWidgetTile> {
        if (layout.isNotEmpty()) {
            val seen = HashSet<DashboardWidgetType>()
            return layout.mapNotNull { tile ->
                if (!seen.add(tile.type)) return@mapNotNull null
                val safeSize = if (tile.size in tile.type.supportedSizes) tile.size else tile.type.defaultSize
                DashboardWidgetTile(tile.type, safeSize)
            }
        }
        return buildList {
            if (showAverage) add(DashboardWidgetTile(DashboardWidgetType.AVERAGE, DashboardWidgetSize.COMPACT))
            if (showHomeworks) add(DashboardWidgetTile(DashboardWidgetType.HOMEWORKS, DashboardWidgetSize.COMPACT))
            if (showTransit) add(DashboardWidgetTile(DashboardWidgetType.TRANSIT, DashboardWidgetSize.WIDE))
            if (showMeal) add(DashboardWidgetTile(DashboardWidgetType.MEAL, DashboardWidgetSize.WIDE))
            if (showPermanentBtn) add(DashboardWidgetTile(DashboardWidgetType.PERMANENT_BTN, DashboardWidgetSize.COMPACT))
            if (showDownloadBtn) add(DashboardWidgetTile(DashboardWidgetType.DOWNLOAD_BTN, DashboardWidgetSize.COMPACT))
        }
    }

    fun withLayout(tiles: List<DashboardWidgetTile>): DashboardWidgetsPrefs {
        val seen = HashSet<DashboardWidgetType>()
        val clean = tiles.mapNotNull { tile ->
            if (!seen.add(tile.type)) return@mapNotNull null
            val safeSize = if (tile.size in tile.type.supportedSizes) tile.size else tile.type.defaultSize
            DashboardWidgetTile(tile.type, safeSize)
        }
        return copy(layout = clean)
    }

    companion object {
        fun fromLayout(tiles: List<DashboardWidgetTile>): DashboardWidgetsPrefs {
            val seen = HashSet<DashboardWidgetType>()
            val clean = tiles.mapNotNull { tile ->
                if (!seen.add(tile.type)) return@mapNotNull null
                val safeSize = if (tile.size in tile.type.supportedSizes) tile.size else tile.type.defaultSize
                DashboardWidgetTile(tile.type, safeSize)
            }
            return DashboardWidgetsPrefs(
                showAverage = clean.any { it.type == DashboardWidgetType.AVERAGE },
                showHomeworks = clean.any { it.type == DashboardWidgetType.HOMEWORKS },
                showPermanentBtn = clean.any { it.type == DashboardWidgetType.PERMANENT_BTN },
                showDownloadBtn = clean.any { it.type == DashboardWidgetType.DOWNLOAD_BTN },
                showTransit = clean.any { it.type == DashboardWidgetType.TRANSIT },
                showMeal = clean.any { it.type == DashboardWidgetType.MEAL },
                layout = clean
            )
        }

        fun defaultLayout(): List<DashboardWidgetTile> = listOf(
            DashboardWidgetTile(DashboardWidgetType.AVERAGE, DashboardWidgetSize.COMPACT),
            DashboardWidgetTile(DashboardWidgetType.HOMEWORKS, DashboardWidgetSize.COMPACT),
            DashboardWidgetTile(DashboardWidgetType.TRANSIT, DashboardWidgetSize.WIDE),
            DashboardWidgetTile(DashboardWidgetType.PERMANENT_BTN, DashboardWidgetSize.COMPACT),
            DashboardWidgetTile(DashboardWidgetType.DOWNLOAD_BTN, DashboardWidgetSize.COMPACT)
        )
    }
}

const val MIN_BOTTOM_NAV_TABS = 2
const val MAX_BOTTOM_NAV_TABS = 5

val REQUIRED_BOTTOM_NAV_TABS: Set<String> = setOf("dashboard", "menu")

val ALL_BOTTOM_NAV_TAB_IDS: List<String> = listOf(
    "dashboard",
    "marks",
    "homeworks",
    "komens",
    "strava",
    "transit",
    "absence",
    "history",
    "measures",
    "omluvenky",
    "chat",
    "menu"
)

val DEFAULT_BOTTOM_NAV_ORDER: List<String> = listOf("dashboard", "marks", "homeworks", "menu")

fun navTabLabel(id: String): String = when (id) {
    "dashboard" -> "Přehled"
    "marks" -> "Známky"
    "homeworks" -> "Úkoly"
    "komens" -> "Komens"
    "strava" -> "Jídelna"
    "transit" -> "Spoje"
    "absence" -> "Absence"
    "history" -> "Učivo"
    "measures" -> "Opatření"
    "omluvenky" -> "Omluvenky"
    "chat" -> "Chat"
    "menu" -> "Menu"
    else -> id
}

val HIDEABLE_MENU_SECTION_KEYS: Set<String> = setOf(
    "komens",
    "history",
    "absence",
    "measures",
    "omluvenky",
    "strava",
    "transit"
)

fun normalizeBottomNavOrder(raw: List<String>): List<String> {
    val allowed = ALL_BOTTOM_NAV_TAB_IDS.toSet()
    val seen = LinkedHashSet<String>()
    for (id in raw) {
        val clean = id.trim()
        if (clean in allowed) seen.add(clean)
    }
    if (seen.isEmpty()) return DEFAULT_BOTTOM_NAV_ORDER
    val result = seen.toMutableList()
    if ("dashboard" !in result) result.add(0, "dashboard")
    if ("menu" !in result) result.add("menu")
    while (result.size > MAX_BOTTOM_NAV_TABS) {
        val removeIdx = result.indexOfLast { it !in REQUIRED_BOTTOM_NAV_TABS }
        if (removeIdx < 0) break
        result.removeAt(removeIdx)
    }
    return result
}

fun encodeStringListJson(items: List<String>): String {
    val arr = JSONArray()
    items.forEach { arr.put(it) }
    return arr.toString()
}

fun decodeStringListJson(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val v = arr.optString(i).trim()
                if (v.isNotEmpty()) add(v)
            }
        }
    }.getOrDefault(emptyList())
}

interface SettingsRepository {
    val prefs: SharedPreferences

    var sessionToken: String
    var activeUserId: String
    var activeAccountId: String
    var isGuestSession: Boolean
    var themeMode: AppThemeMode
    var defaultTab: MainTab
    var defaultTabId: String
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
    var hiddenMenuSections: Set<String>
    var bottomNavOrder: List<String>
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
