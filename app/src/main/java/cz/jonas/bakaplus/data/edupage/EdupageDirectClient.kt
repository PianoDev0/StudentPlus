package cz.jonas.bakaplus.data.edupage

import android.os.Build
import cz.jonas.bakaplus.data.model.KomensMessage
import cz.jonas.bakaplus.data.model.LinkChoice
import cz.jonas.bakaplus.data.model.TimetableDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.net.URLEncoder
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed class EdupageDirectLoginResult {
    data class Success(val session: EdupageDirectSession) : EdupageDirectLoginResult()
    data class NeedAccountPick(val choices: List<LinkChoice>) : EdupageDirectLoginResult()
}

/**
 * Direct phone-to-EduPage HTTP client (Variant A).
 * Interactive requests (e.g. timetable) go directly from the user's IP to <school>.edupage.org
 * using an isolated phone deviceId/edid/ESID — completely separate from the backend polling session.
 */
class EdupageDirectClient(
    baseHttpClient: OkHttpClient,
    val sessionStore: EdupageSessionStore
) {
    private val httpClient: OkHttpClient = baseHttpClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val refreshLocks = ConcurrentHashMap<String, Mutex>()
    private data class CachedDbi(val data: EdupageTimetableMapper.DbiCacheData, val fetchedAtMs: Long)
    private val dbiCache = ConcurrentHashMap<String, CachedDbi>()

    fun hasSession(accountId: String): Boolean {
        val sess = sessionStore.get(accountId) ?: return false
        return sess.edupage.isNotBlank() && sess.eduheslo.isNotBlank() && sess.esid.isNotBlank()
    }

    fun clearSession(accountId: String) {
        sessionStore.remove(accountId)
    }

    suspend fun loginDirect(
        baseUrl: String,
        username: String,
        password: String,
        selectedSubdomain: String? = null,
        selectedUserId: String? = null
    ): Result<EdupageDirectLoginResult> = runCatching {
        val subdomain = selectedSubdomain?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            ?: extractSubdomain(baseUrl)
        val deviceId = generatePhoneDeviceId()
        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android" }.take(40)

        val bodyBuilder = FormBody.Builder()
            .add("m", username.trim())
            .add("h", password)
            .add("ajheslo", "1")
            .add("hasujheslo", "1")
            .add("ajportal", "1")
            .add("ajportallogin", "1")
            .add("mobileLogin", "1")
            .add("version", EDUPAGE_APP_VERSION)
            .add("nativeVersion", EDUPAGE_NATIVE_VERSION)
            .add("device_name", deviceName)
            .add("device_id", deviceId)
            .add("os", "Android")
            .add("edid", "")
        if (subdomain.isNotBlank()) {
            bodyBuilder.add("edupage", subdomain)
            bodyBuilder.add("fromEdupage", subdomain)
        }

        val data = executeMauth(bodyBuilder.build(), edid = "")
        val usersArr = data.optJSONArray("users")
        if (usersArr == null || usersArr.length() == 0) {
            if (data.optBoolean("needEdupage", false)) {
                throw IllegalStateException("Zadejte subdoménu vaší školy (např. nazevskoly.edupage.org).")
            }
            throw IllegalStateException(data.optString("error").ifBlank { "Neplatné přihlašovací údaje EduPage." })
        }

        var validUsers = buildList {
            for (i in 0 until usersArr.length()) {
                val u = usersArr.optJSONObject(i) ?: continue
                if (u.optString("userid").isNotBlank() &&
                    u.optString("esid").isNotBlank() &&
                    u.optString("edupage").isNotBlank()
                ) {
                    add(u)
                }
            }
        }
        if (validUsers.isEmpty()) {
            throw IllegalStateException(data.optString("error").ifBlank { "Nesprávné jméno nebo heslo pro EduPage." })
        }

        if (!selectedUserId.isNullOrBlank()) {
            val byId = validUsers.filter { u ->
                u.optString("userid") == selectedUserId &&
                    (selectedSubdomain.isNullOrBlank() || u.optString("edupage").equals(selectedSubdomain, ignoreCase = true))
            }
            if (byId.isNotEmpty()) validUsers = byId
        } else if (!selectedSubdomain.isNullOrBlank()) {
            val bySub = validUsers.filter { u ->
                u.optString("edupage").equals(selectedSubdomain, ignoreCase = true)
            }
            if (bySub.isNotEmpty()) validUsers = bySub
        }

        if (validUsers.size > 1) {
            val choices = validUsers.map { u ->
                val sub = u.optString("edupage")
                val name = formatDisplayName(u, username)
                val cls = formatClass(u)
                val typ = u.optString("typ").ifBlank { "Student" }
                val label = listOfNotNull(
                    name,
                    cls.takeIf { it.isNotBlank() },
                    "$sub.edupage.org",
                    typ.takeIf { it != "Student" }
                ).joinToString(" · ")
                LinkChoice(
                    label = label,
                    selectedSubdomain = sub,
                    selectedUserId = u.optString("userid")
                )
            }
            return@runCatching EdupageDirectLoginResult.NeedAccountPick(choices)
        }

        val u = validUsers[0]
        val sub = u.optString("edupage").lowercase()
        val appData = u.optJSONObject("appdata")
        val loggedChild = appData?.optString("loggedChild")?.takeIf { it.isNotBlank() && it != "null" }
            ?: appData?.optString("childid")?.takeIf { it.isNotBlank() && it != "null" }

        val session = EdupageDirectSession(
            edumeno = u.optString("edumeno").ifBlank { username.trim() },
            eduheslo = u.optString("eduheslo").ifBlank { password },
            edupage = sub,
            userid = u.optString("userid"),
            typ = u.optString("typ").ifBlank { "Student" },
            loggedChild = loggedChild,
            esid = u.optString("esid"),
            edid = data.optString("edid").takeIf { it != "null" }.orEmpty(),
            deviceId = deviceId,
            deviceName = deviceName,
            expiryMs = System.currentTimeMillis() + SESSION_TTL_MS,
            displayName = formatDisplayName(u, username),
            className = formatClass(u),
            baseUrl = "https://$sub.edupage.org"
        )
        EdupageDirectLoginResult.Success(session)
    }

    /**
     * Variant B -> A automatic migration: creates a fresh independent phone ESID/edid/deviceId
     * using derived credentials bootstrapped from the backend (never reusing the backend's ESID).
     */
    suspend fun bootstrapSession(
        accountId: String,
        baseUrl: String,
        edumeno: String,
        eduheslo: String,
        edupage: String,
        userid: String,
        typ: String,
        loggedChild: String?,
        displayName: String,
        className: String
    ): Result<EdupageDirectSession> = runCatching {
        val cleanSub = edupage.trim().lowercase().ifBlank { extractSubdomain(baseUrl) }
        val deviceId = sessionStore.get(accountId)?.deviceId?.takeIf { it.isNotBlank() } ?: generatePhoneDeviceId()
        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android" }.take(40)

        val bodyBuilder = FormBody.Builder()
            .add("m", edumeno)
            .add("h", eduheslo)
            .add("ajheslo", "1")
            .add("hasujheslo", "1")
            .add("ajportal", "1")
            .add("ajportallogin", "1")
            .add("mobileLogin", "1")
            .add("version", EDUPAGE_APP_VERSION)
            .add("nativeVersion", EDUPAGE_NATIVE_VERSION)
            .add("device_name", deviceName)
            .add("device_id", deviceId)
            .add("os", "Android")
            .add("edid", "")
        if (cleanSub.isNotBlank()) {
            bodyBuilder.add("edupage", cleanSub)
            bodyBuilder.add("fromEdupage", cleanSub)
        }
        if (typ == "Rodic" && !loggedChild.isNullOrBlank()) {
            bodyBuilder.add("plgc", loggedChild)
        }

        val data = executeMauth(bodyBuilder.build(), edid = "")
        val picked = pickMatchingUser(data, userid, cleanSub)
            ?: throw IllegalStateException("Nepodařilo se vytvořit přímou EduPage relaci.")

        val finalSub = picked.optString("edupage").lowercase().ifBlank { cleanSub }
        val session = EdupageDirectSession(
            edumeno = picked.optString("edumeno").ifBlank { edumeno },
            eduheslo = picked.optString("eduheslo").ifBlank { eduheslo },
            edupage = finalSub,
            userid = picked.optString("userid").ifBlank { userid },
            typ = picked.optString("typ").ifBlank { typ.ifBlank { "Student" } },
            loggedChild = loggedChild,
            esid = picked.optString("esid"),
            edid = data.optString("edid").takeIf { it != "null" }.orEmpty(),
            deviceId = deviceId,
            deviceName = deviceName,
            expiryMs = System.currentTimeMillis() + SESSION_TTL_MS,
            displayName = displayName.ifBlank { formatDisplayName(picked, edumeno) },
            className = className.ifBlank { formatClass(picked) },
            baseUrl = "https://$finalSub.edupage.org"
        )
        sessionStore.put(accountId, session)
        session
    }

    suspend fun fetchTimetable(
        accountId: String,
        type: String,
        date: String?
    ): Result<List<TimetableDay>> = runCatching {
        val session = getValidSession(accountId)
            ?: throw IllegalStateException("Přímá EduPage relace není dostupná.")
        val yearKey = "${session.baseUrl}|${currentSchoolYear()}"
        val now = System.currentTimeMillis()
        val cachedDbi = dbiCache[yearKey]?.takeIf { now - it.fetchedAtMs < DBI_CACHE_TTL_MS }?.data

        if (type == "permanent") {
            val tablesReq = JSONObject().put("Timetable", JSONObject().put("keys", org.json.JSONArray().put("")))
            if (cachedDbi == null) {
                tablesReq.put("TtDbi", JSONObject().put("keys", org.json.JSONArray().put("")))
                tablesReq.put("Dbi", JSONObject().put("keys", org.json.JSONArray().put("")))
            }
            val syncTables = syncTables(accountId, session, tablesReq)
            val dbi = cachedDbi ?: EdupageTimetableMapper.extractDbi(syncTables).also {
                dbiCache[yearKey] = CachedDbi(it, System.currentTimeMillis())
            }
            val perm = EdupageTimetableMapper.mapPermanentTimetable(syncTables, session, dbi)
            if (perm != null) return@runCatching perm
        }

        val weekDates = EdupageTimetableMapper.getWeekDates(date?.takeIf { it.isNotBlank() } ?: LocalDate.now().toString())
        val keysArr = org.json.JSONArray().apply { weekDates.forEach { put(it) } }
        val tablesReq = JSONObject().put("DailyPlan", JSONObject().put("keys", keysArr))
        if (cachedDbi == null) {
            tablesReq.put("TtDbi", JSONObject().put("keys", org.json.JSONArray().put("")))
            tablesReq.put("Dbi", JSONObject().put("keys", org.json.JSONArray().put("")))
        }
        val syncTables = syncTables(accountId, session, tablesReq)
        val dbi = cachedDbi ?: EdupageTimetableMapper.extractDbi(syncTables).also {
            dbiCache[yearKey] = CachedDbi(it, System.currentTimeMillis())
        }
        EdupageTimetableMapper.mapDailyPlan(syncTables, weekDates, dbi)
    }

    suspend fun fetchNoticeboard(accountId: String): Result<List<KomensMessage>> = runCatching {
        val session = getValidSession(accountId)
            ?: throw IllegalStateException("Přímá EduPage relace není dostupná.")
        val baseUrl = session.baseUrl.ifBlank { "https://${session.edupage}.edupage.org" }.trimEnd('/')
        val tablesReq = JSONObject().put(
            "Timeline",
            JSONObject()
                .put("keys", org.json.JSONArray().put("%"))
                .put("lastsync", "0")
        )
        val syncTables = syncTables(accountId, session, tablesReq)
        val noticeItems = EdupageNoticeboardMapper.extractNoticeItems(syncTables)
        val activeSession = sessionStore.get(accountId) ?: session

        val newsHtml = fetchHtmlPage("$baseUrl/news/", activeSession.esid)
        val parsed = EdupageNoticeboardMapper.parseNewsPageHtml(newsHtml, baseUrl)
        val byId = parsed.byId.toMutableMap()
        val byTitle = parsed.byTitle.toMutableMap()

        val archiveUrls = EdupageNoticeboardMapper.findMissingArchiveUrls(noticeItems, parsed, maxUrls = 3)
        for (url in archiveUrls) {
            val archHtml = fetchHtmlPage(url, activeSession.esid) ?: continue
            val extra = EdupageNoticeboardMapper.parseNewsPageHtml(archHtml, baseUrl)
            byId.putAll(extra.byId)
            byTitle.putAll(extra.byTitle)
        }

        EdupageNoticeboardMapper.mapNoticeboard(noticeItems, byId, byTitle)
    }

    private suspend fun fetchHtmlPage(url: String, esid: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", MOBILE_USER_AGENT)
                .header("Cookie", "ESID=$esid")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body.string()
            }
        }.getOrNull()
    }

    private suspend fun getValidSession(accountId: String): EdupageDirectSession? {
        val current = sessionStore.get(accountId) ?: return null
        if (current.esid.isNotBlank() && System.currentTimeMillis() < current.expiryMs - SAFETY_WINDOW_MS) {
            return current
        }
        return refreshSession(accountId, current)
    }

    private suspend fun refreshSession(accountId: String, stale: EdupageDirectSession): EdupageDirectSession? {
        val mutex = refreshLocks.getOrPut(accountId) { Mutex() }
        return mutex.withLock {
            val latest = sessionStore.get(accountId) ?: stale
            if (latest.esid.isNotBlank() && System.currentTimeMillis() < latest.expiryMs - SAFETY_WINDOW_MS) {
                return@withLock latest
            }
            if (latest.eduheslo.isBlank() || latest.edumeno.isBlank()) return@withLock null
            runCatching {
                val params = FormBody.Builder()
                    .add("m", latest.edumeno)
                    .add("h", latest.eduheslo)
                    .add("ESID", latest.esid)
                    .add("edupage", latest.edupage)
                    .add("utyp", latest.typ)
                    .add("checklogin", "1")
                    .add("ajheslo", "1")
                    .add("hasujheslo", "1")
                    .add("ajportal", "1")
                    .add("mobileLogin", "1")
                    .add("version", EDUPAGE_APP_VERSION)
                    .add("nativeVersion", EDUPAGE_NATIVE_VERSION)
                    .add("device_name", latest.deviceName)
                    .add("device_id", latest.deviceId)
                    .add("os", "Android")
                    .add("edid", latest.edid)
                if (latest.edupage.isNotBlank()) params.add("fromEdupage", latest.edupage)
                if (latest.typ == "Rodic" && !latest.loggedChild.isNullOrBlank()) {
                    params.add("plgc", latest.loggedChild)
                }
                var data = executeMauth(params.build(), edid = latest.edid)
                var picked = pickMatchingUser(data, latest.userid, latest.edupage)
                if (picked == null) {
                    val relogin = FormBody.Builder()
                        .add("m", latest.edumeno)
                        .add("h", latest.eduheslo)
                        .add("ajheslo", "1")
                        .add("hasujheslo", "1")
                        .add("ajportal", "1")
                        .add("ajportallogin", "1")
                        .add("mobileLogin", "1")
                        .add("version", EDUPAGE_APP_VERSION)
                        .add("nativeVersion", EDUPAGE_NATIVE_VERSION)
                        .add("device_name", latest.deviceName)
                        .add("device_id", latest.deviceId)
                        .add("os", "Android")
                        .add("edid", data.optString("edid").ifBlank { latest.edid })
                    if (latest.edupage.isNotBlank()) {
                        relogin.add("edupage", latest.edupage)
                        relogin.add("fromEdupage", latest.edupage)
                    }
                    data = executeMauth(relogin.build(), edid = data.optString("edid").ifBlank { latest.edid })
                    picked = pickMatchingUser(data, latest.userid, latest.edupage)
                }
                val valid = picked ?: return@runCatching null
                val next = latest.copy(
                    edumeno = valid.optString("edumeno").ifBlank { latest.edumeno },
                    eduheslo = valid.optString("eduheslo").ifBlank { latest.eduheslo },
                    esid = valid.optString("esid"),
                    edid = data.optString("edid").takeIf { it.isNotBlank() && it != "null" } ?: latest.edid,
                    expiryMs = System.currentTimeMillis() + SESSION_TTL_MS
                )
                sessionStore.put(accountId, next)
                next
            }.getOrNull()
        }
    }

    private suspend fun syncTables(
        accountId: String,
        initialSession: EdupageDirectSession,
        tablesReq: JSONObject,
        retryOnAuth: Boolean = true
    ): JSONObject = withContext(Dispatchers.IO) {
        val baseUrl = initialSession.baseUrl.ifBlank { "https://${initialSession.edupage}.edupage.org" }.trimEnd('/')
        val qs = buildString {
            append("mobile=2")
            if (initialSession.typ == "Rodic" && !initialSession.loggedChild.isNullOrBlank()) {
                append("&plgc=").append(enc(initialSession.loggedChild))
            }
        }
        val bodyBuilder = FormBody.Builder()
            .add("tables", tablesReq.toString())
            .add("actions", "[]")
            .add("version", EDUPAGE_APP_VERSION)
            .add("nativeVersion", EDUPAGE_NATIVE_VERSION)
            .add("device_name", initialSession.deviceName)
            .add("device_id", initialSession.deviceId)
            .add("os", "Android")
            .add("fromEdupage", initialSession.edupage)
            .add("lastsync0", "")
            .add("lang", "cz")
        if (initialSession.typ == "Rodic" && !initialSession.loggedChild.isNullOrBlank()) {
            bodyBuilder.add("plgc", initialSession.loggedChild)
        }

        val req = Request.Builder()
            .url("$baseUrl/app/sync?$qs")
            .post(bodyBuilder.build())
            .header("User-Agent", MOBILE_USER_AGENT)
            .header("Accept", "application/json, text/javascript, */*; q=0.01")
            .header("Accept-Language", "cs-CZ,cs;q=0.9,sk;q=0.8")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Referer", "$baseUrl/app/Main")
            .header("Cookie", "ESID=${initialSession.esid}")
            .build()

        val rawBody = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("EduPage HTTP ${resp.code}")
            resp.body.string()
        }

        val isHtml = rawBody.contains("<html", ignoreCase = true) || rawBody.contains("<form", ignoreCase = true)
        val parsed = if (!isHtml) runCatching { JSONObject(rawBody) }.getOrNull() else null
        val isInsufficient = parsed?.optString("status") == "insufficient_privileges" ||
            parsed?.optString("error") == "insufficient_privileges"
        val fromUser = parsed?.optString("fromUser").orEmpty()
        val userMismatch = initialSession.userid.isNotBlank() && fromUser.isNotBlank() && fromUser != initialSession.userid

        if (isHtml || parsed == null || isInsufficient || userMismatch) {
            if (retryOnAuth) {
                val refreshed = refreshSession(accountId, initialSession)
                if (refreshed != null) {
                    return@withContext syncTables(accountId, refreshed, tablesReq, retryOnAuth = false)
                }
            }
            throw IllegalStateException("Přímá EduPage relace vypršela.")
        }
        parsed.optJSONObject("tables") ?: JSONObject()
    }

    private suspend fun executeMauth(body: FormBody, edid: String): JSONObject = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("$DEFAULT_PORTAL_BASE/login/mauth?mobile=2")
            .post(body)
            .header("User-Agent", MOBILE_USER_AGENT)
            .header("Accept", "application/json, text/javascript, */*; q=0.01")
            .header("Accept-Language", "cs-CZ,cs;q=0.9,sk;q=0.8")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Referer", "$DEFAULT_PORTAL_BASE/app/Login")
            .build()
        val raw = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("EduPage auth HTTP ${resp.code}")
            resp.body.string()
        }
        runCatching { JSONObject(raw) }.getOrElse {
            throw IllegalStateException("EduPage vrátilo neplatnou odpověď.")
        }
    }

    private fun pickMatchingUser(data: JSONObject, userid: String, subdomain: String): JSONObject? {
        val arr = data.optJSONArray("users") ?: return null
        val candidates = ArrayList<JSONObject>()
        for (i in 0 until arr.length()) {
            val u = arr.optJSONObject(i) ?: continue
            if (u.optString("userid").isNotBlank() && u.optString("esid").isNotBlank()) {
                candidates.add(u)
            }
        }
        if (candidates.isEmpty()) return null
        return candidates.firstOrNull { u ->
            u.optString("userid") == userid &&
                (subdomain.isBlank() || u.optString("edupage").equals(subdomain, ignoreCase = true))
        } ?: candidates.firstOrNull { u -> u.optString("userid") == userid }
            ?: candidates.firstOrNull { u -> subdomain.isNotBlank() && u.optString("edupage").equals(subdomain, ignoreCase = true) }
            ?: candidates.first()
    }

    private fun formatDisplayName(u: JSONObject, fallback: String): String {
        val app = u.optJSONObject("appdata")
        val first = app?.optString("firstname").orEmpty().trim()
        val last = app?.optString("lastname").orEmpty().trim()
        val name = app?.optString("name").orEmpty().trim()
        return "$first $last".trim().ifBlank { name }.ifBlank { u.optString("meno").trim() }.ifBlank { fallback.trim() }
    }

    private fun formatClass(u: JSONObject): String {
        val app = u.optJSONObject("appdata") ?: return ""
        val trieda = app.optJSONObject("trieda")?.optString("name").orEmpty().trim()
        if (trieda.isNotBlank()) return trieda
        return app.optString("className").trim().ifBlank { u.optString("trieda").takeIf { it != "null" }.orEmpty().trim() }
    }

    private fun extractSubdomain(urlStr: String): String {
        if (urlStr.isBlank()) return ""
        return runCatching {
            val host = URI(urlStr.trim()).host?.lowercase().orEmpty()
            val match = Regex("^([a-z0-9-]+)\\.edupage\\.org$").matchEntire(host) ?: return ""
            val sub = match.groupValues[1]
            if (sub == "login1" || sub == "www" || sub == "edupage") "" else sub
        }.getOrDefault("")
    }

    private fun currentSchoolYear(): Int {
        val today = LocalDate.now()
        return if (today.monthValue >= 9) today.year else today.year - 1
    }

    private fun generatePhoneDeviceId(): String =
        UUID.randomUUID().toString().replace("-", "").take(16)

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    companion object {
        private const val DEFAULT_PORTAL_BASE = "https://login1.edupage.org"
        private const val EDUPAGE_APP_VERSION = "2026.0.29"
        private const val EDUPAGE_NATIVE_VERSION = "2.2.30"
        private const val MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; K) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0.6778.200 Mobile Safari/537.36"
        private const val SESSION_TTL_MS = 7L * 24L * 3600L * 1000L
        private const val SAFETY_WINDOW_MS = 10L * 60L * 1000L
        private const val DBI_CACHE_TTL_MS = 15L * 60L * 1000L
    }
}
