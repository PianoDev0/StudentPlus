package cz.jonas.bakaplus.data.edupage

import android.os.Build
import android.util.Base64
import cz.jonas.bakaplus.data.cache.FileRegistryCache
import cz.jonas.bakaplus.data.model.AbsenceDetailsResponse
import cz.jonas.bakaplus.data.model.CertificateTerm
import cz.jonas.bakaplus.data.model.DashboardDataResponse
import cz.jonas.bakaplus.data.model.HistoryLessonEntry
import cz.jonas.bakaplus.data.model.HistorySubjectGroup
import cz.jonas.bakaplus.data.model.KomensMessage
import cz.jonas.bakaplus.data.model.KomensMessageTypeRaw
import cz.jonas.bakaplus.data.model.LinkChoice
import cz.jonas.bakaplus.data.model.StravaParsedData
import cz.jonas.bakaplus.data.model.TimetableDay
import java.io.InputStream
import java.net.URLDecoder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.random.Random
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
    val sessionStore: EdupageSessionStore,
    private val cache: FileRegistryCache? = null
) {
    private val httpClient: OkHttpClient = baseHttpClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val refreshLocks = ConcurrentHashMap<String, Mutex>()
    private val jsonCodec = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private data class CachedDbi(
        val data: EdupageTimetableMapper.DbiCacheData,
        val subjects: Map<String, EdupageTimetableMapper.SubjectEntry>,
        val fetchedAtMs: Long
    )
    private val dbiCache = ConcurrentHashMap<String, CachedDbi>()
    private data class CachedCerts(val certificates: List<CertificateTerm>, val fetchedAtMs: Long)
    private val certCache = ConcurrentHashMap<String, CachedCerts>()
    private data class RecentDailyPlan(
        val weekDates: List<String>,
        val dailyPlanTable: JSONObject,
        val fetchedAtMs: Long
    )
    private val recentDailyPlan = ConcurrentHashMap<String, RecentDailyPlan>()
    private val activeTimetableJobs = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
    private val homeworkMetaCache = ConcurrentHashMap<String, EdupageDashboardMapper.HomeworkActionMeta>()

    private fun dbiDiskKey(edupage: String, year: Int): String =
        "edupage_dbi_${edupage.trim().lowercase()}_$year"

    private fun certDiskKey(accountId: String, year: Int): String =
        "edupage_certs_${accountId}_$year"

    private suspend fun loadCachedDbi(yearKey: String, diskKey: String): CachedDbi? {
        val now = System.currentTimeMillis()
        dbiCache[yearKey]?.takeIf { now - it.fetchedAtMs < DBI_CACHE_TTL_MS }?.let { return it }
        val disk = cache ?: return null
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val raw = disk.read(diskKey) ?: return@runCatching null
                val obj = JSONObject(raw)
                val ts = obj.optLong("ts", 0L)
                if (now - ts >= DBI_CACHE_TTL_MS) return@runCatching null
                val dbi = EdupageTimetableMapper.extractDbi(obj)
                if (dbi.subjects.isEmpty() && dbi.periods.isEmpty() && dbi.teachers.isEmpty()) return@runCatching null
                CachedDbi(dbi, dbi.subjects, ts)
            }.getOrNull()
        }
        if (loaded != null) {
            dbiCache[yearKey] = loaded
        }
        return loaded
    }

    private suspend fun saveCachedDbi(diskKey: String, syncTables: JSONObject, fetchedAtMs: Long) {
        val disk = cache ?: return
        val dbiObj = syncTables.optJSONObject("Dbi")
        val ttDbiObj = syncTables.optJSONObject("TtDbi")
        if (dbiObj == null && ttDbiObj == null) return
        withContext(Dispatchers.IO) {
            runCatching {
                val wrapper = JSONObject().put("ts", fetchedAtMs)
                if (dbiObj != null) wrapper.put("Dbi", dbiObj)
                if (ttDbiObj != null) wrapper.put("TtDbi", ttDbiObj)
                disk.write(diskKey, wrapper.toString())
            }
        }
    }

    private suspend fun loadCachedCerts(memKey: String, diskKey: String): List<CertificateTerm>? {
        val now = System.currentTimeMillis()
        certCache[memKey]?.takeIf { now - it.fetchedAtMs < CERT_CACHE_TTL_MS }?.let { return it.certificates }
        val disk = cache ?: return null
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val raw = disk.read(diskKey) ?: return@runCatching null
                val obj = JSONObject(raw)
                val ts = obj.optLong("ts", 0L)
                if (now - ts >= CERT_CACHE_TTL_MS) return@runCatching null
                val itemsStr = obj.optString("items").takeIf { it.isNotBlank() } ?: return@runCatching null
                val items = jsonCodec.decodeFromString(ListSerializer(CertificateTerm.serializer()), itemsStr)
                CachedCerts(items, ts)
            }.getOrNull()
        }
        if (loaded != null) {
            certCache[memKey] = loaded
            return loaded.certificates
        }
        return null
    }

    private suspend fun saveCachedCerts(memKey: String, diskKey: String, certs: List<CertificateTerm>) {
        val now = System.currentTimeMillis()
        certCache[memKey] = CachedCerts(certs, now)
        val disk = cache ?: return
        withContext(Dispatchers.IO) {
            runCatching {
                val encoded = jsonCodec.encodeToString(ListSerializer(CertificateTerm.serializer()), certs)
                val wrapper = JSONObject().put("ts", now).put("items", encoded)
                disk.write(diskKey, wrapper.toString())
            }
        }
    }

    fun hasSession(accountId: String): Boolean {
        val sess = sessionStore.get(accountId) ?: return false
        return sess.edupage.isNotBlank() && sess.eduheslo.isNotBlank() && sess.esid.isNotBlank()
    }

    fun clearSession(accountId: String) {
        sessionStore.remove(accountId)
        recentDailyPlan.remove(accountId)
        val certPrefix = "$accountId|"
        certCache.keys.removeAll { it.startsWith(certPrefix) }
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
        val year = currentSchoolYear()
        val yearKey = "${session.baseUrl}|$year"
        val diskKey = dbiDiskKey(session.edupage, year)
        val cachedDbi = loadCachedDbi(yearKey, diskKey)?.data

        // Signal active timetable fetch so fetchDashboard waits instead of contending on EduPage's PHP ESID session lock.
        val doneSignal = CompletableDeferred<Unit>()
        activeTimetableJobs[accountId] = doneSignal
        try {
            if (type == "permanent") {
                val tablesReq = JSONObject().put("Timetable", JSONObject().put("keys", org.json.JSONArray().put("")))
                if (cachedDbi == null) {
                    tablesReq.put("TtDbi", JSONObject().put("keys", org.json.JSONArray().put("")))
                    tablesReq.put("Dbi", JSONObject().put("keys", org.json.JSONArray().put("")))
                }
                val syncTables = syncTables(accountId, session, tablesReq)
                val now = System.currentTimeMillis()
                val dbi = cachedDbi ?: EdupageTimetableMapper.extractDbi(syncTables).also {
                    dbiCache[yearKey] = CachedDbi(it, it.subjects, now)
                    saveCachedDbi(diskKey, syncTables, now)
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
            val now = System.currentTimeMillis()
            val dbi = cachedDbi ?: EdupageTimetableMapper.extractDbi(syncTables).also {
                dbiCache[yearKey] = CachedDbi(it, it.subjects, now)
                saveCachedDbi(diskKey, syncTables, now)
            }
            syncTables.optJSONObject("DailyPlan")?.let { dp ->
                recentDailyPlan[accountId] = RecentDailyPlan(weekDates, dp, now)
            }
            EdupageTimetableMapper.mapDailyPlan(syncTables, weekDates, dbi)
        } finally {
            doneSignal.complete(Unit)
            activeTimetableJobs.remove(accountId, doneSignal)
        }
    }

    suspend fun fetchDashboard(accountId: String): Result<DashboardDataResponse> = runCatching {
        val session = getValidSession(accountId)
            ?: throw IllegalStateException("Přímá EduPage relace není dostupná.")
        val year = currentSchoolYear()
        val yearKey = "${session.baseUrl}|$year"
        val diskKey = dbiDiskKey(session.edupage, year)

        // Let an in-flight lightweight timetable request finish first so PHP ESID lock never stalls it.
        activeTimetableJobs[accountId]?.let { ttSignal ->
            runCatching { withTimeoutOrNull(4_000L) { ttSignal.await() } }
        }

        val cached = loadCachedDbi(yearKey, diskKey)

        val weekDates = EdupageTimetableMapper.getWeekDates(LocalDate.now().toString())
        val freshDailyPlan = recentDailyPlan[accountId]?.takeIf {
            it.weekDates == weekDates && (System.currentTimeMillis() - it.fetchedAtMs) < RECENT_DAILY_PLAN_TTL_MS
        }
        val workMonths = homeworkMonthKeys(year, historyYears = 4)
        val gradeKeys = currentYearGradeKeys(year)
        val candidateNumId = EdupageDashboardMapper.extractNumericId(
            if (session.typ == "Rodic" && !session.loggedChild.isNullOrBlank()) session.loggedChild else session.userid
        )
        val attKey = candidateNumId.takeIf { it.isNotBlank() }?.let { "$it@$year" }

        val tablesReq = JSONObject()
            .put("StudentGrades", JSONObject().put("keys", org.json.JSONArray(gradeKeys)).put("lastsync", "0"))
            .put("Homework", JSONObject().put("keys", org.json.JSONArray().put("%")))
            .put("Works", JSONObject().put("keys", org.json.JSONArray(workMonths)))
            .put("Timeline", JSONObject().put("keys", org.json.JSONArray().put("%")).put("lastsync", "0"))
            .put("TimelineUserProps", JSONObject().put("keys", org.json.JSONArray().put("")))
        if (freshDailyPlan == null) {
            tablesReq.put("DailyPlan", JSONObject().put("keys", org.json.JSONArray(weekDates)))
        }
        if (cached == null) {
            tablesReq.put("TtDbi", JSONObject().put("keys", org.json.JSONArray().put("")))
            tablesReq.put("Dbi", JSONObject().put("keys", org.json.JSONArray().put("")))
        }
        if (attKey != null) {
            tablesReq.put("StudentAttendance", JSONObject().put("keys", org.json.JSONArray().put(attKey)))
            tablesReq.put("StudentAbsenceNotes", JSONObject().put("keys", org.json.JSONArray().put(attKey)))
        }

        val syncTables = syncTables(accountId, session, tablesReq)
        if (freshDailyPlan != null) {
            syncTables.put("DailyPlan", freshDailyPlan.dailyPlanTable)
        }
        val activeSession = sessionStore.get(accountId) ?: session
        val now = System.currentTimeMillis()
        val dbi = cached?.data ?: EdupageTimetableMapper.extractDbi(syncTables).also {
            saveCachedDbi(diskKey, syncTables, now)
        }
        val user = EdupageDashboardMapper.resolveUser(dbi, activeSession)

        if (attKey == null && user.numericId.isNotBlank()) {
            runCatching {
                val extraKey = "${user.numericId}@$year"
                val extra = syncTables(
                    accountId,
                    activeSession,
                    JSONObject()
                        .put("StudentAttendance", JSONObject().put("keys", org.json.JSONArray().put(extraKey)))
                        .put("StudentAbsenceNotes", JSONObject().put("keys", org.json.JSONArray().put(extraKey)))
                )
                extra.optJSONObject("StudentAttendance")?.let { syncTables.put("StudentAttendance", it) }
                extra.optJSONObject("StudentAbsenceNotes")?.let { syncTables.put("StudentAbsenceNotes", it) }
            }
        }

        val subjects = EdupageDashboardMapper.enrichSubjectsDict(syncTables, cached?.subjects ?: dbi.subjects)
        dbiCache[yearKey] = CachedDbi(dbi, subjects, if (cached != null) cached.fetchedAtMs else now)

        val readIds = sessionStore.getReadMessageIds(accountId)
        val baseDashboard = EdupageDashboardMapper.mapDashboard(
            tablesRoot = syncTables,
            dbi = dbi,
            subjects = subjects,
            session = activeSession,
            user = user,
            schoolYear = year,
            readMessageIds = readIds,
            onHomeworkMeta = { hwId, meta -> homeworkMetaCache["$accountId:$hwId"] = meta }
        )

        val certCacheKey = "$accountId|$year"
        val certDiskKey = certDiskKey(accountId, year)
        val cachedCerts = loadCachedCerts(certCacheKey, certDiskKey)
        val histCerts = cachedCerts ?: runCatching {
            val histKeys = historicalCertGradeKeys(year)
            val histSync = syncTables(
                accountId,
                activeSession,
                JSONObject().put("StudentGrades", JSONObject().put("keys", org.json.JSONArray(histKeys)).put("lastsync", "0"))
            )
            val mergedSubjects = EdupageDashboardMapper.enrichSubjectsDict(histSync, subjects)
            val rawClass = activeSession.className.ifBlank {
                dbi.classes[user.classId]?.let { c ->
                    c.optString("short").trim().ifBlank { c.optString("name").trim() }
                }.orEmpty()
            }
            EdupageDashboardMapper.mapCertificates(
                gradesTable = histSync.optJSONObject("StudentGrades"),
                subjects = mergedSubjects,
                rawClassName = rawClass,
                schoolYear = year
            ).also { fetched ->
                saveCachedCerts(certCacheKey, certDiskKey, fetched)
            }
        }.getOrDefault(emptyList())

        val mergedCerts = LinkedHashMap<String, CertificateTerm>()
        histCerts.forEach { c ->
            if (c.schoolYear.isNotBlank() && c.semester.isNotBlank()) {
                mergedCerts["${c.schoolYear}#${c.semester}"] = c
            }
        }
        baseDashboard.certificates.forEach { c ->
            if (c.schoolYear.isNotBlank() && c.semester.isNotBlank()) {
                mergedCerts["${c.schoolYear}#${c.semester}"] = c
            }
        }
        val sortedCerts = mergedCerts.values.sortedWith(
            compareByDescending<CertificateTerm> { it.schoolYear }.thenByDescending { it.semester.toIntOrNull() ?: 0 }
        )
        baseDashboard.copy(certificates = sortedCerts)
    }

    suspend fun fetchAbsenceDetails(accountId: String): Result<AbsenceDetailsResponse> = runCatching {
        val dash = fetchDashboard(accountId).getOrThrow()
        EdupageDashboardMapper.toAbsenceDetailsResponse(dash.absence ?: cz.jonas.bakaplus.data.model.AbsenceData())
    }

    suspend fun setHomeworkDone(accountId: String, homeworkId: String, done: Boolean): Result<Unit> = runCatching {
        val session = getValidSession(accountId)
            ?: throw IllegalStateException("Přímá EduPage relace není dostupná.")
        val cleanId = homeworkId.trim()
        val meta = homeworkMetaCache["$accountId:$cleanId"]
        val flagVal = if (done) "set" else "unset"
        val actionObj = JSONObject()
            .put("type", "homeworkflag")
            .put("homeworkid", cleanId)
            .put("flag", "done")
            .put("action", flagVal)
            .put("value", flagVal)
            .put("typUlohy", meta?.typ ?: "etesthw|hw")
            .put("date", meta?.date?.ifBlank { LocalDate.now().toString() } ?: LocalDate.now().toString())
        if (!meta?.superId.isNullOrBlank()) {
            actionObj.put("superid", meta.superId)
        } else if (cleanId.startsWith("superid:")) {
            cleanId.removePrefix("superid:").toLongOrNull()?.let { actionObj.put("superid", it) }
        }
        if (!meta?.hwkId.isNullOrBlank()) {
            actionObj.put("hwkid", meta.hwkId)
        }
        val randId = UUID.randomUUID().toString().replace("-", "").take(10).uppercase()
        val actions = JSONObject().put(
            "homeworkflag_$randId",
            actionObj.put("randid", randId).put("key", "homeworkflag_$randId").put("timestamp", System.currentTimeMillis())
        )
        syncTables(accountId, session, JSONObject(), actionsObj = actions)
        Unit
    }

    suspend fun setHomeworksDoneBulk(accountId: String, homeworkIds: List<String>, done: Boolean): Result<Int> = runCatching {
        val uniqueIds = homeworkIds.distinct()
        var failed = 0
        uniqueIds.forEachIndexed { idx, id ->
            if (setHomeworkDone(accountId, id, done).isFailure) failed++
            if (idx < uniqueIds.lastIndex) delay(Random.nextLong(1200L, 2500L))
        }
        failed
    }

    suspend fun markMessageRead(accountId: String, messageId: String): Result<Unit> = runCatching {
        val cleanId = messageId.trim()
        sessionStore.addReadMessageId(accountId, cleanId)
        val session = getValidSession(accountId) ?: return@runCatching Unit
        postTimelineAction(
            accountId = accountId,
            session = session,
            akcia = "setUserProp",
            params = mapOf("groupid" to cleanId, "prop" to "done", "val" to "1")
        )
        Unit
    }

    suspend fun markMessagesReadBulk(accountId: String, messageIds: List<String>): Result<Int> = runCatching {
        val uniqueIds = messageIds.distinct()
        var failed = 0
        uniqueIds.forEachIndexed { idx, id ->
            if (markMessageRead(accountId, id).isFailure) failed++
            if (idx < uniqueIds.lastIndex) delay(Random.nextLong(1200L, 2500L))
        }
        failed
    }

    suspend fun confirmMessage(accountId: String, messageId: String): Result<Unit> = runCatching {
        val cleanId = messageId.trim()
        markMessageRead(accountId, cleanId)
        val session = getValidSession(accountId) ?: return@runCatching Unit
        postTimelineAction(
            accountId = accountId,
            session = session,
            akcia = "createConfirmation",
            params = mapOf("groupid" to cleanId, "confirmType" to "receipt", "val" to "1")
        )
        Unit
    }

    suspend fun confirmMessagesBulk(accountId: String, messageIds: List<String>): Result<Int> = runCatching {
        val uniqueIds = messageIds.distinct()
        var failed = 0
        uniqueIds.forEachIndexed { idx, id ->
            if (confirmMessage(accountId, id).isFailure) failed++
            if (idx < uniqueIds.lastIndex) delay(Random.nextLong(1200L, 2500L))
        }
        failed
    }

    suspend fun fetchKomensMessageTypes(accountId: String): Result<List<KomensMessageTypeRaw>> = runCatching {
        val session = getValidSession(accountId)
            ?: throw IllegalStateException("Přímá EduPage relace není dostupná.")
        val yearKey = "${session.baseUrl}|${currentSchoolYear()}"
        val cached = dbiCache[yearKey]?.takeIf { System.currentTimeMillis() - it.fetchedAtMs < DBI_CACHE_TTL_MS }
        val dbi = cached?.data ?: run {
            val tables = syncTables(
                accountId,
                session,
                JSONObject()
                    .put("TtDbi", JSONObject().put("keys", org.json.JSONArray().put("")))
                    .put("Dbi", JSONObject().put("keys", org.json.JSONArray().put("")))
            )
            EdupageTimetableMapper.extractDbi(tables).also {
                dbiCache[yearKey] = CachedDbi(it, it.subjects, System.currentTimeMillis())
            }
        }
        val activeSession = sessionStore.get(accountId) ?: session
        val user = EdupageDashboardMapper.resolveUser(dbi, activeSession)
        EdupageDashboardMapper.mapMessageTypes(dbi, user, activeSession)
    }

    suspend fun sendKomensMessage(
        accountId: String,
        title: String,
        text: String,
        recipients: List<String>
    ): Result<Unit> = runCatching {
        val session = getValidSession(accountId)
            ?: throw IllegalStateException("Přímá EduPage relace není dostupná.")
        val fullText = if (title.isNotBlank()) "${title.trim()}\n\n${text.trim()}" else text.trim()
        val randId = UUID.randomUUID().toString().replace("-", "").take(10).uppercase()
        val actionObj = JSONObject()
            .put("type", "sprava")
            .put("text", fullText)
            .put("receipt", "0")
            .put("selectedUser", recipients.joinToString(";"))
            .put("hasAttachment", false)
            .put("randid", randId)
            .put("key", "sprava_$randId")
            .put("timestamp", System.currentTimeMillis())
        syncTables(accountId, session, JSONObject(), actionsObj = JSONObject().put("sprava_$randId", actionObj))
        Unit
    }

    suspend fun submitAbsenceExcuse(
        accountId: String,
        dateFrom: String,
        dateTo: String,
        text: String,
        periodFrom: Int?,
        periodTo: Int?
    ): Result<Unit> = runCatching {
        val session = getValidSession(accountId)
            ?: throw IllegalStateException("Přímá EduPage relace není dostupná.")
        if (session.typ != "Rodic") {
            throw IllegalStateException("Omluvenky může odesílat pouze rodičovský účet.")
        }
        val numericId = EdupageDashboardMapper.extractNumericId(
            session.loggedChild?.takeIf { it.isNotBlank() } ?: session.userid
        )
        val randId = UUID.randomUUID().toString().replace("-", "").take(10).uppercase()
        val actionObj = JSONObject()
            .put("type", "ospravedlnenka")
            .put("datumOd", dateFrom.substringBefore('T'))
            .put("datumDo", dateTo.ifBlank { dateFrom }.substringBefore('T'))
            .put("studentid", numericId)
            .put("text", text.ifBlank { "Omluvenka" })
            .put("studentabsent_typeid", "")
            .put("periodfrom", periodFrom?.toString().orEmpty())
            .put("periodto", periodTo?.toString().orEmpty())
            .put("randid", randId)
            .put("key", "ospravedlnenka_$randId")
            .put("timestamp", System.currentTimeMillis())
        syncTables(accountId, session, JSONObject(), actionsObj = JSONObject().put("ospravedlnenka_$randId", actionObj))
        Unit
    }

    suspend fun <T> downloadAttachment(
        accountId: String,
        attachmentId: String,
        reader: (contentType: String?, contentDisposition: String?, stream: InputStream) -> T
    ): Result<T> = runCatching {
        val session = getValidSession(accountId)
            ?: throw IllegalStateException("Přímá EduPage relace není dostupná.")
        val baseUrl = session.baseUrl.ifBlank { "https://${session.edupage}.edupage.org" }.trimEnd('/')
        val raw = attachmentId.trim()
        val decoded = if (raw.startsWith("http") || raw.startsWith("/")) {
            raw
        } else {
            runCatching {
                val cand = String(Base64.decode(raw, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING), Charsets.UTF_8)
                if (cand.startsWith("/") || cand.startsWith("http")) cand else URLDecoder.decode(raw, "UTF-8")
            }.getOrElse { URLDecoder.decode(raw, "UTF-8") }
        }
        val url = if (decoded.startsWith("http")) decoded else "$baseUrl${if (decoded.startsWith("/")) "" else "/"}$decoded"
        executeAttachmentDownload(accountId, session, url, retryOnAuth = true, reader = reader)
    }

    private suspend fun <T> executeAttachmentDownload(
        accountId: String,
        session: EdupageDirectSession,
        url: String,
        retryOnAuth: Boolean,
        reader: (contentType: String?, contentDisposition: String?, stream: InputStream) -> T
    ): T = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", MOBILE_USER_AGENT)
            .header("Cookie", "ESID=${session.esid}")
            .build()
        var needsRefresh = false
        val result: T? = httpClient.newCall(req).execute().use { resp ->
            val ct = resp.header("Content-Type").orEmpty()
            if ((resp.code == 401 || resp.code == 403 || (resp.isSuccessful && ct.contains("text/html", ignoreCase = true))) && retryOnAuth) {
                needsRefresh = true
                return@use null
            }
            if (!resp.isSuccessful) throw IllegalStateException("Chyba stažení přílohy (HTTP ${resp.code})")
            reader(resp.header("Content-Type"), resp.header("Content-Disposition"), resp.body.byteStream())
        }
        if (needsRefresh) {
            val refreshed = refreshSession(accountId, session, force = true)
                ?: throw IllegalStateException("Přímá EduPage relace vypršela.")
            return@withContext executeAttachmentDownload(accountId, refreshed, url, retryOnAuth = false, reader = reader)
        }
        @Suppress("UNCHECKED_CAST")
        result as T
    }

    suspend fun fetchCanteenMenu(accountId: String): Result<StravaParsedData> = runCatching {
        var session = getValidSession(accountId)
            ?: throw IllegalStateException("Přímá EduPage relace není dostupná.")
        var baseUrl = session.baseUrl.ifBlank { "https://${session.edupage}.edupage.org" }.trimEnd('/')
        var curHtml = fetchHtmlPage("$baseUrl/menu/", session.esid).orEmpty()
        if (!curHtml.contains("edupageData") && (curHtml.contains("<form", ignoreCase = true) || curHtml.contains("login", ignoreCase = true))) {
            val refreshed = refreshSession(accountId, session, force = true)
            if (refreshed != null) {
                session = refreshed
                baseUrl = refreshed.baseUrl.ifBlank { "https://${refreshed.edupage}.edupage.org" }.trimEnd('/')
                curHtml = fetchHtmlPage("$baseUrl/menu/", refreshed.esid).orEmpty()
            }
        }
        val nextMonday = EdupageCanteenMapper.nextMondayIso()
        val nextHtml = fetchHtmlPage("$baseUrl/menu/?week=$nextMonday", session.esid).orEmpty()
        EdupageCanteenMapper.parseCanteenHtmlWeeks(listOf(curHtml, nextHtml), session.edupage)
    }

    suspend fun orderCanteenMeal(
        accountId: String,
        edupageMetaJson: String,
        targetPocet: Int
    ): Result<Unit> = runCatching {
        val session = getValidSession(accountId)
            ?: throw IllegalStateException("Přímá EduPage relace není dostupná.")
        val meta = JSONObject(edupageMetaJson)
        val sub = meta.optString("edupage").ifBlank { session.edupage }
        val prevStav = meta.optString("stav").trim()
        val prevObj = meta.optString("obj").trim()
        val menuLetter = meta.optString("menuLetter").ifBlank { "A" }
        val jid = meta.optString("jid")
        val mysqlDate = meta.optString("mysqlDate")
        val isCancel = targetPocet == 0
        val actionName = when {
            isCancel -> "odhlas_do"
            prevObj.isNotBlank() && !prevObj.equals(menuLetter, ignoreCase = true) -> "zmena_menu"
            else -> "prihlas_do"
        }
        val jidVal = if (isCancel) {
            "${if (prevStav.isNotBlank() && !prevStav.endsWith("X")) prevStav else "O"}X"
        } else {
            menuLetter.ifBlank { prevObj.ifBlank { "A" } }
        }
        val udaje = JSONObject()
            .put("edupage", sub)
            .put("stravnikUser", meta.optString("stravnikUser").ifBlank { session.userid })
            .put("mysqlDate", mysqlDate)
            .put("jids", JSONObject().put(jid, jidVal))
            .put("view", "pc_listok")
            .put("akcia", actionName)
        meta.optString("stravnikid").takeIf { it.isNotBlank() }?.let { udaje.put("stravnikid", it) }

        val form = FormBody.Builder()
            .add("akcia", "ulozJedlaStravnika")
            .add("jedlaStravnika", udaje.toString())
            .add("options", JSONObject().put("modified_from", "web").toString())
            .build()
        executeOrderCanteenMeal(accountId, session, form, retryOnAuth = true)
        Unit
    }

    private suspend fun executeOrderCanteenMeal(
        accountId: String,
        session: EdupageDirectSession,
        form: FormBody,
        retryOnAuth: Boolean
    ) {
        val baseUrl = session.baseUrl.ifBlank { "https://${session.edupage}.edupage.org" }.trimEnd('/')
        val raw = withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url("$baseUrl/menu/")
                .post(form)
                .header("User-Agent", MOBILE_USER_AGENT)
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Referer", "$baseUrl/menu/")
                .header("Cookie", "ESID=${session.esid}")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Chyba objednávky (HTTP ${resp.code})")
                resp.body.string()
            }
        }
        val isHtml = raw.contains("<html", ignoreCase = true) || raw.contains("<form", ignoreCase = true)
        val parsed = if (!isHtml) runCatching { JSONObject(raw) }.getOrNull() else null
        val isInsufficient = parsed?.optString("status") == "insufficient_privileges" ||
            parsed?.optString("error") == "insufficient_privileges"
        if (isHtml || isInsufficient) {
            if (retryOnAuth) {
                val refreshed = refreshSession(accountId, session, force = true)
                if (refreshed != null) {
                    return executeOrderCanteenMeal(accountId, refreshed, form, retryOnAuth = false)
                }
            }
            throw IllegalStateException("Přímá EduPage relace vypršela.")
        }
        val err = parsed?.optString("error").orEmpty().trim()
        if (err.isNotBlank()) throw IllegalStateException(err)
    }

    suspend fun fetchHistory(accountId: String): Result<List<HistorySubjectGroup>> = runCatching {
        val session = getValidSession(accountId)
            ?: throw IllegalStateException("Přímá EduPage relace není dostupná.")
        val year = currentSchoolYear()
        val yearKey = "${session.baseUrl}|$year"
        val cached = dbiCache[yearKey]?.takeIf { System.currentTimeMillis() - it.fetchedAtMs < DBI_CACHE_TTL_MS }
        val dates = (0..3).flatMap { w ->
            EdupageTimetableMapper.getWeekDates(LocalDate.now().minusWeeks(w.toLong()).toString())
        }.distinct().sorted()
        val tablesReq = JSONObject()
            .put("DailyPlan", JSONObject().put("keys", org.json.JSONArray(dates)))
        if (cached == null) {
            tablesReq.put("TtDbi", JSONObject().put("keys", org.json.JSONArray().put("")))
            tablesReq.put("Dbi", JSONObject().put("keys", org.json.JSONArray().put("")))
        }
        val syncTables = syncTables(accountId, session, tablesReq)
        val dbi = cached?.data ?: EdupageTimetableMapper.extractDbi(syncTables)
        val subjects = cached?.subjects ?: dbi.subjects
        val ttDays = EdupageTimetableMapper.mapDailyPlan(syncTables, dates, dbi)
        val bySubject = LinkedHashMap<String, MutableList<HistoryLessonEntry>>()
        for (d in ttDays) {
            val dStr = d.date.orEmpty()
            for (h in d.hours) {
                if (h.theme.isBlank()) continue
                val subName = h.subjectName.ifBlank { h.subject }.ifBlank { subjects[h.subject]?.name.orEmpty() }
                if (subName.isBlank()) continue
                bySubject.getOrPut(subName) { ArrayList() }.add(HistoryLessonEntry(date = dStr, theme = h.theme))
            }
        }
        bySubject.entries
            .sortedBy { it.key.lowercase() }
            .map { (sub, list) -> HistorySubjectGroup(subject = sub, entries = list.sortedByDescending { it.date }) }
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

    private suspend fun refreshSession(
        accountId: String,
        stale: EdupageDirectSession,
        force: Boolean = false
    ): EdupageDirectSession? {
        val mutex = refreshLocks.getOrPut(accountId) { Mutex() }
        return mutex.withLock {
            val latest = sessionStore.get(accountId) ?: stale
            val hasFreshWindow = latest.esid.isNotBlank() &&
                System.currentTimeMillis() < latest.expiryMs - SAFETY_WINDOW_MS
            // When force=true (e.g. EduPage rejected stale.esid with insufficient_privileges),
            // only skip /login/mauth if a concurrent coroutine ALREADY replaced the ESID.
            if (hasFreshWindow && (!force || latest.esid != stale.esid)) {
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
                    if (latest.typ == "Rodic" && !latest.loggedChild.isNullOrBlank()) {
                        relogin.add("plgc", latest.loggedChild)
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

    private suspend fun postTimelineAction(
        accountId: String,
        session: EdupageDirectSession,
        akcia: String,
        params: Map<String, String>,
        retryOnAuth: Boolean = true
    ): Unit = withContext(Dispatchers.IO) {
        val baseUrl = session.baseUrl.ifBlank { "https://${session.edupage}.edupage.org" }.trimEnd('/')
        val form = FormBody.Builder().apply { params.forEach { (k, v) -> add(k, v) } }.build()
        val req = Request.Builder()
            .url("$baseUrl/timeline/?akcia=${enc(akcia)}")
            .post(form)
            .header("User-Agent", MOBILE_USER_AGENT)
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Referer", "$baseUrl/timeline/")
            .header("Cookie", "ESID=${session.esid}")
            .build()
        val rawBody = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("EduPage timeline HTTP ${resp.code}")
            resp.body.string()
        }
        val isHtml = rawBody.contains("<html", ignoreCase = true) || rawBody.contains("<form", ignoreCase = true)
        val parsed = if (!isHtml) runCatching { JSONObject(rawBody) }.getOrNull() else null
        val isInsufficient = parsed?.optString("status") == "insufficient_privileges" ||
            parsed?.optString("error") == "insufficient_privileges"
        if (isHtml || isInsufficient) {
            if (retryOnAuth) {
                val refreshed = refreshSession(accountId, session, force = true)
                if (refreshed != null) {
                    postTimelineAction(accountId, refreshed, akcia, params, retryOnAuth = false)
                    return@withContext
                }
            }
            throw IllegalStateException("Přímá EduPage relace vypršela.")
        }
    }

    private fun schoolYearMonthKeys(year: Int): List<String> {
        val out = ArrayList<String>(10)
        for (m in 9..12) out.add(String.format("%04d-%02d", year, m))
        for (m in 1..6) out.add(String.format("%04d-%02d", year + 1, m))
        return out
    }

    private fun homeworkMonthKeys(year: Int, historyYears: Int = 4): List<String> {
        val minYear = maxOf(2022, year - historyYears)
        val out = ArrayList<String>()
        for (y in year downTo minYear) {
            out.addAll(schoolYearMonthKeys(y))
        }
        return out
    }

    private fun currentYearGradeKeys(year: Int): List<String> =
        listOf("%", "$year#P1", "$year#P2", "$year#V1", "$year#V2")

    private fun historicalCertGradeKeys(year: Int): List<String> = buildList {
        for (yr in (year - 1) downTo (year - 9)) {
            add("$yr#V1")
            add("$yr#V2")
        }
    }

    private suspend fun syncTables(
        accountId: String,
        initialSession: EdupageDirectSession,
        tablesReq: JSONObject,
        retryOnAuth: Boolean = true,
        actionsObj: JSONObject? = null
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
            .add("actions", if (actionsObj != null && actionsObj.length() > 0) actionsObj.toString() else "[]")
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
                val refreshed = refreshSession(accountId, initialSession, force = true)
                if (refreshed != null) {
                    return@withContext syncTables(accountId, refreshed, tablesReq, retryOnAuth = false, actionsObj = actionsObj)
                }
            }
            throw IllegalStateException("Přímá EduPage relace vypršela.")
        }
        if (actionsObj != null && actionsObj.length() > 0) {
            val err = parsed.optString("error").ifBlank { parsed.optString("message") }
            if (parsed.optString("status") == "error" || (parsed.has("error") && err.isNotBlank() && err != "null")) {
                throw IllegalStateException(err.ifBlank { "EduPage akci odmítlo." })
            }
            val actResults = parsed.optJSONObject("actions")
            if (actResults != null) {
                val keys = actResults.keys()
                while (keys.hasNext()) {
                    val resObj = actResults.optJSONObject(keys.next()) ?: continue
                    val actErr = resObj.optString("error").ifBlank { resObj.optString("message") }
                    if (resObj.optString("status") == "error" || (resObj.has("error") && actErr.isNotBlank() && actErr != "null")) {
                        throw IllegalStateException(actErr.ifBlank { "EduPage akci odmítlo." })
                    }
                }
            }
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
        private const val DBI_CACHE_TTL_MS = 24L * 60L * 60L * 1000L
        private const val CERT_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
        private const val RECENT_DAILY_PLAN_TTL_MS = 15_000L
    }
}
