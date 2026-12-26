package cz.jonas.bakaplus.notifications

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class AccountNotifConfig(
    val enabled: Boolean = true,
    val notifMarks: Boolean = true,
    val notifTasks: Boolean = true,
    val notifMessages: Boolean = true,
    val notifNextLesson: Boolean = false,
    val notifNextLessonMinutes: Int = 10,
    val notifWeightThreshold: Float = 1f,
    val notifQuietHours: Boolean = false
)

object NotificationPrefs {

    private fun parseDisabledIds(prefs: SharedPreferences): Set<String> {
        val raw = prefs.getString("disabledAccountNotifs", "[]")?.trim().orEmpty()
        if (raw.isEmpty() || raw == "[]") return emptySet()

        val result = HashSet<String>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val item = arr.optString(i, "").trim().lowercase()
                if (item.isNotEmpty()) result.add(item)
            }
            return result
        } catch (_: Exception) {
            raw.removeSurrounding("[", "]")
                .split(',')
                .map { it.trim().trim('"', '\'').lowercase() }
                .filter { it.isNotEmpty() }
                .forEach { result.add(it) }
        }
        return result
    }

    fun isAccountDisabled(prefs: SharedPreferences, vararg candidateIds: String?): Boolean {
        val disabled = parseDisabledIds(prefs)
        if (disabled.isEmpty()) return false
        return candidateIds.any { rawId ->
            val normalized = rawId?.trim()?.lowercase().orEmpty()
            normalized.isNotEmpty() && (
                disabled.contains(normalized) ||
                    (normalized.contains("::") && disabled.contains(normalized.substringBefore("::")))
                )
        }
    }

    private fun parseAccountNotifMap(prefs: SharedPreferences): Map<String, JSONObject> {
        val raw = prefs.getString("accountNotifPrefs", "{}")?.trim().orEmpty()
        if (raw.isEmpty() || raw == "{}") return emptyMap()
        return try {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val obj = root.optJSONObject(k)
                    val nk = k.trim().lowercase()
                    if (nk.isNotEmpty() && obj != null) put(nk, obj)
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun fromJson(obj: JSONObject): AccountNotifConfig {
        val weight = obj.optDouble("notifWeightThreshold", 1.0).toFloat()
        return AccountNotifConfig(
            enabled = obj.optBoolean("enabled", true),
            notifMarks = obj.optBoolean("notifMarks", true),
            notifTasks = obj.optBoolean("notifTasks", true),
            notifMessages = obj.optBoolean("notifMessages", true),
            notifNextLesson = obj.optBoolean("notifNextLesson", false),
            notifNextLessonMinutes = obj.optInt("notifNextLessonMinutes", 10).coerceIn(1, 60),
            notifWeightThreshold = if (weight.isFinite() && weight >= 1f) weight else 1f,
            notifQuietHours = obj.optBoolean("notifQuietHours", false)
        )
    }

    fun toJson(cfg: AccountNotifConfig): JSONObject = JSONObject().apply {
        put("enabled", cfg.enabled)
        put("notifMarks", cfg.notifMarks)
        put("notifTasks", cfg.notifTasks)
        put("notifMessages", cfg.notifMessages)
        put("notifNextLesson", cfg.notifNextLesson)
        put("notifNextLessonMinutes", cfg.notifNextLessonMinutes.coerceIn(1, 60))
        put("notifWeightThreshold", cfg.notifWeightThreshold.toDouble())
        put("notifQuietHours", cfg.notifQuietHours)
    }

    fun getForAccount(prefs: SharedPreferences, vararg candidateIds: String?): AccountNotifConfig {
        if (isAccountDisabled(prefs, *candidateIds)) {
            return AccountNotifConfig(enabled = false)
        }
        val map = parseAccountNotifMap(prefs)
        if (map.isNotEmpty()) {
            for (rawId in candidateIds) {
                val normalized = rawId?.trim()?.lowercase().orEmpty()
                if (normalized.isEmpty()) continue
                map[normalized]?.let { return fromJson(it) }
                if (normalized.contains("::")) {
                    map[normalized.substringBefore("::")]?.let { return fromJson(it) }
                }
            }
            return AccountNotifConfig()
        }
        val weight = prefs.getFloat("notifWeightThreshold", 1f)
        return AccountNotifConfig(
            enabled = prefs.getBoolean("notifEnabled", true),
            notifMarks = prefs.getBoolean("notifMarks", true),
            notifTasks = prefs.getBoolean("notifTasks", true),
            notifMessages = prefs.getBoolean("notifMessages", true),
            notifNextLesson = prefs.getBoolean("notifNextLesson", false),
            notifNextLessonMinutes = prefs.getInt("notifNextLessonMinutes", 10).coerceIn(1, 60),
            notifWeightThreshold = if (weight.isFinite() && weight >= 1f) weight else 1f,
            notifQuietHours = prefs.getBoolean("notifQuietHours", false)
        )
    }

    fun getForActiveAccount(prefs: SharedPreferences): AccountNotifConfig {
        val activeUserId = prefs.getString("activeUserId", "") ?: ""
        val activeAccountId = prefs.getString("activeAccountId", "") ?: ""
        // Prefer activeAccountId over activeUserId so saves made by updateNotifConfig()
        // always take precedence over any older userId-level entry (matches FCM lookup order).
        return getForAccount(prefs, activeAccountId, activeUserId)
    }

    fun saveForAccount(prefs: SharedPreferences, accountId: String, cfg: AccountNotifConfig) {
        val key = accountId.trim().lowercase()
        val map = parseAccountNotifMap(prefs).toMutableMap()
        if (key.isNotEmpty()) {
            map[key] = toJson(cfg)
        }
        val disabled = parseDisabledIds(prefs).toMutableSet()
        if (key.isNotEmpty()) {
            val baseKey = if (key.contains("::")) key.substringBefore("::") else key
            if (cfg.enabled) {
                disabled.remove(key)
                disabled.remove(baseKey)
            }
        }
        val root = JSONObject()
        map.forEach { (k, v) -> root.put(k, v) }
        val disabledArr = JSONArray()
        disabled.forEach { disabledArr.put(it) }
        prefs.edit()
            .putString("accountNotifPrefs", root.toString())
            .putString("disabledAccountNotifs", disabledArr.toString())
            .putBoolean("notifEnabled", cfg.enabled)
            .putBoolean("notifMarks", cfg.notifMarks)
            .putBoolean("notifTasks", cfg.notifTasks)
            .putBoolean("notifMessages", cfg.notifMessages)
            .putBoolean("notifNextLesson", cfg.notifNextLesson)
            .putInt("notifNextLessonMinutes", cfg.notifNextLessonMinutes)
            .putFloat("notifWeightThreshold", cfg.notifWeightThreshold)
            .putBoolean("notifQuietHours", cfg.notifQuietHours)
            .apply()
    }
}
