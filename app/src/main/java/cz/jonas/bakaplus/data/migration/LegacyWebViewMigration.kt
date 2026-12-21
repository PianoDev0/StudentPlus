package cz.jonas.bakaplus.data.migration

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import cz.jonas.bakaplus.data.repository.AppThemeMode
import cz.jonas.bakaplus.data.repository.DashboardWidgetsPrefs
import cz.jonas.bakaplus.data.repository.MainTab
import cz.jonas.bakaplus.data.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayInputStream
import java.io.File
import kotlin.coroutines.resume

object LegacyWebViewMigration {

    private const val KEY_MIGRATED = "legacy_webview_migrated_v1"
    private const val ORIGIN_URL = "https://baka.hyperlandia.cz/"
    private const val EXTRACT_JS = """
        (function(){
            try {
                var o = {};
                for (var i = 0; i < localStorage.length; i++) {
                    var k = localStorage.key(i);
                    if (k !== null) o[k] = localStorage.getItem(k);
                }
                return JSON.stringify(o);
            } catch (e) {
                return '{}';
            }
        })();
    """

    suspend fun migrateIfNeeded(context: Context, settings: SettingsRepository): Boolean {
        val prefs = settings.prefs
        if (prefs.getBoolean(KEY_MIGRATED, false)) return false
        if (settings.sessionToken.isNotBlank()) {
            prefs.edit().putBoolean(KEY_MIGRATED, true).apply()
            return false
        }

        val levelDbDir = File(context.dataDir, "app_webview/Default/Local Storage/leveldb")
        if (!levelDbDir.exists()) {
            prefs.edit().putBoolean(KEY_MIGRATED, true).apply()
            return false
        }

        val dump = withTimeoutOrNull(3500L) {
            extractLocalStorage(context)
        } ?: return false

        prefs.edit().putBoolean(KEY_MIGRATED, true).apply()
        if (dump.length() == 0) return false

        return applyDumpToSettings(dump, settings)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun extractLocalStorage(context: Context): JSONObject = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            var webView: WebView? = null
            var finished = false

            fun finishWith(obj: JSONObject) {
                if (finished) return
                finished = true
                runCatching {
                    webView?.stopLoading()
                    webView?.destroy()
                }
                webView = null
                if (cont.isActive) cont.resume(obj)
            }

            cont.invokeOnCancellation {
                runCatching {
                    webView?.stopLoading()
                    webView?.destroy()
                }
                webView = null
            }

            try {
                val wv = WebView(context.applicationContext)
                webView = wv
                wv.settings.apply {
                    domStorageEnabled = true
                    javaScriptEnabled = true
                    blockNetworkLoads = true
                    allowFileAccess = false
                    allowContentAccess = false
                }
                wv.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse {
                        return WebResourceResponse(
                            "text/html",
                            "utf-8",
                            ByteArrayInputStream(ByteArray(0))
                        )
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (finished || view == null) return
                        view.evaluateJavascript(EXTRACT_JS) { rawResult ->
                            val obj = parseJsJsonObject(rawResult)
                            finishWith(obj)
                        }
                    }
                }
                wv.loadDataWithBaseURL(ORIGIN_URL, "<!doctype html><html><body></body></html>", "text/html", "utf-8", null)
            } catch (_: Throwable) {
                finishWith(JSONObject())
            }
        }
    }

    private fun parseJsJsonObject(rawResult: String?): JSONObject {
        if (rawResult.isNullOrBlank() || rawResult == "null") return JSONObject()
        return runCatching {
            val decoded = JSONTokener(rawResult).nextValue()
            when (decoded) {
                is String -> JSONObject(decoded)
                is JSONObject -> decoded
                else -> JSONObject()
            }
        }.getOrElse { JSONObject() }
    }

    private fun applyDumpToSettings(dump: JSONObject, settings: SettingsRepository): Boolean {
        var migratedAny = false
        val prefs = settings.prefs
        val editor = prefs.edit()

        // 1. Accounts & Session
        val rawAccounts = dump.optString("studentPlusAccounts", "").trim()
        val mappedAccounts = JSONArray()
        var matchedUserId = ""
        val legacyToken = dump.optString("studentPlusToken", "").trim()

        if (rawAccounts.isNotEmpty()) {
            runCatching {
                val arr = JSONArray(rawAccounts)
                for (i in 0 until arr.length()) {
                    val src = arr.optJSONObject(i) ?: continue
                    val uid = src.optString("userId", "").trim()
                    val tok = src.optString("token", "").trim()
                    if (uid.isBlank() || tok.isBlank()) continue
                    if (legacyToken.isNotBlank() && tok == legacyToken) matchedUserId = uid
                    val school = src.optJSONObject("linkedSchool")
                    val schoolName = school?.optString("name", "").orEmpty()
                        .ifBlank { school?.optString("username", "").orEmpty() }
                    val item = JSONObject()
                        .put("userId", uid)
                        .put("username", src.optString("username", ""))
                        .put("email", src.optString("email", ""))
                        .put("displayName", src.optString("displayName", ""))
                        .put("token", tok)
                        .put("linkedSchoolName", schoolName)
                        .put("linkedSchoolProvider", school?.optString("provider", "").orEmpty())
                        .put("notificationsEnabled", src.optBoolean("notificationsEnabled", true))
                    mappedAccounts.put(item)
                }
            }
            if (mappedAccounts.length() > 0) {
                settings.savedCentralAccountsJson = mappedAccounts.toString()
                migratedAny = true
            }
        }

        val legacyPrimaryUser = dump.optString("primaryCentralUserId", "").trim()
        if (legacyPrimaryUser.isNotBlank()) {
            settings.primaryCentralUserId = legacyPrimaryUser
            migratedAny = true
        }
        if (dump.has("autoLoginEnabled")) {
            val rawAuto = dump.optString("autoLoginEnabled", "")
            if (rawAuto == "true" || rawAuto == "false") {
                settings.autoLoginEnabled = rawAuto == "true"
                migratedAny = true
            }
        }

        val resolvedUserId = matchedUserId
            .ifBlank { legacyPrimaryUser }
            .ifBlank { settings.activeUserId }
        val resolvedAccountId = dump.optString("activeAccountId", "").trim()
            .ifBlank { settings.activeAccountId }

        if (legacyToken.isNotBlank()) {
            settings.saveSession(
                token = legacyToken,
                userId = resolvedUserId,
                accountId = resolvedAccountId,
                isGuest = legacyToken.startsWith("guest_")
            )
            migratedAny = true
        } else if (resolvedAccountId.isNotBlank()) {
            settings.activeAccountId = resolvedAccountId
        }

        // 2. Settings & Appearance (scoped first, then top-level fallback)
        val scopedSettingsObj = resolvedUserId.takeIf { it.isNotBlank() }?.let { uid ->
            dump.optString("studentPlusSettings_$uid", "").trim().takeIf { it.isNotEmpty() }?.let { raw ->
                runCatching { JSONObject(raw) }.getOrNull()
            }
        }

        fun readBoolSetting(key: String): Boolean? {
            if (scopedSettingsObj != null && scopedSettingsObj.has(key)) {
                return scopedSettingsObj.optBoolean(key)
            }
            if (dump.has(key)) {
                val raw = dump.optString(key, "").trim()
                if (raw == "true" || raw == "false") return raw == "true"
            }
            return null
        }

        fun readStringSetting(key: String): String? {
            if (scopedSettingsObj != null && scopedSettingsObj.has(key)) {
                val v = scopedSettingsObj.optString(key, "").trim()
                if (v.isNotEmpty()) return v
            }
            if (dump.has(key)) {
                val v = dump.optString(key, "").trim()
                if (v.isNotEmpty()) return v
            }
            return null
        }

        fun readIntSetting(key: String): Int? {
            if (scopedSettingsObj != null && scopedSettingsObj.has(key)) {
                val n = scopedSettingsObj.optDouble(key, Double.NaN)
                if (!n.isNaN()) return n.toInt()
            }
            if (dump.has(key)) {
                return dump.optString(key, "").trim().toDoubleOrNull()?.toInt()
            }
            return null
        }

        readBoolSetting("lightMode")?.let { light ->
            settings.themeMode = if (light) AppThemeMode.LIGHT else AppThemeMode.DARK
            migratedAny = true
        }
        readBoolSetting("hapticsEnabled")?.let { settings.hapticsEnabled = it; migratedAny = true }
        readBoolSetting("colorMarks")?.let { settings.colorMarks = it; migratedAny = true }
        readBoolSetting("biometricLock")?.let { settings.biometricLock = it; migratedAny = true }
        readBoolSetting("privacyBlur")?.let { settings.privacyBlur = it; migratedAny = true }
        readBoolSetting("blurName")?.let { settings.blurName = it; migratedAny = true }
        readBoolSetting("showRecordedHighlight")?.let { settings.showRecordedHighlight = it; migratedAny = true }
        readBoolSetting("hideTips")?.let { settings.hideTips = it; migratedAny = true }
        readBoolSetting("includePointMarks")?.let { settings.includePointMarks = it; migratedAny = true }
        readIntSetting("defaultSimWeight")?.let { settings.defaultSimWeight = it.coerceIn(1, 100); migratedAny = true }
        readStringSetting("defaultMarksView")?.let {
            settings.defaultMarksView = if (it == "recent") "recent" else "subjects"
            migratedAny = true
        }
        readStringSetting("chatPlacement")?.let {
            if (it in setOf("navbar", "menu", "hidden")) {
                settings.chatPlacement = it
                migratedAny = true
            }
        }
        readStringSetting("defaultTab")?.let { tab ->
            settings.defaultTab = when (tab) {
                "marks" -> MainTab.MARKS
                "homeworks" -> MainTab.HOMEWORKS
                "menu" -> MainTab.MENU
                else -> MainTab.TIMETABLE
            }
            migratedAny = true
        }

        val widgetsObj = scopedSettingsObj?.optJSONObject("dashboardWidgets")
            ?: dump.optString("dashboardWidgets", "").trim().takeIf { it.isNotEmpty() }?.let { raw ->
                runCatching { JSONObject(raw) }.getOrNull()
            }
        if (widgetsObj != null) {
            settings.widgetsPrefs = DashboardWidgetsPrefs(
                showAverage = widgetsObj.optBoolean("showAverage", true),
                showHomeworks = widgetsObj.optBoolean("showHomeworks", true),
                showPermanentBtn = widgetsObj.optBoolean("showPermanentBtn", true),
                showDownloadBtn = widgetsObj.optBoolean("showDownloadBtn", true),
                showTransit = widgetsObj.optBoolean("showTransit", true)
            )
            migratedAny = true
        }

        // 3. Transit Config, Custom Mark Weights & Qero Chat keys
        val keys = dump.keys()
        var hasScopedTransitForActive = false
        while (keys.hasNext()) {
            val k = keys.next()
            val v = dump.optString(k, "").trim()
            if (v.isEmpty()) continue
            when {
                k.startsWith("transitConfig_") -> {
                    editor.putString(k, v)
                    if (resolvedUserId.isNotBlank() && k == "transitConfig_$resolvedUserId") {
                        hasScopedTransitForActive = true
                    }
                    migratedAny = true
                }
                k.startsWith("bakaCustomWeights_") -> {
                    val accId = k.removePrefix("bakaCustomWeights_")
                    if (accId.isNotBlank()) {
                        editor.putString("customWeights_$accId", v)
                        migratedAny = true
                    }
                }
                k == "qero_token" || k.startsWith("qero_token_") -> {
                    editor.putString(k, v)
                    migratedAny = true
                }
                k == "qero_api_host" -> {
                    editor.putString("qero_host", v)
                    migratedAny = true
                }
                k.startsWith("qero_api_host_") -> {
                    val uid = k.removePrefix("qero_api_host_")
                    if (uid.isNotBlank()) {
                        editor.putString("qero_host_$uid", v)
                        migratedAny = true
                    }
                }
            }
        }
        val legacyTransit = dump.optString("transitConfig", "").trim()
        if (legacyTransit.isNotEmpty() && !hasScopedTransitForActive) {
            val targetKey = "transitConfig_${resolvedUserId.ifBlank { "default" }}"
            editor.putString(targetKey, legacyTransit)
            migratedAny = true
        }

        editor.apply()
        return migratedAny
    }
}
