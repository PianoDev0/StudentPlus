package cz.jonas.bakaplus.data.repository

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import cz.jonas.bakaplus.data.cache.FileRegistryCache
import cz.jonas.bakaplus.data.edupage.EdupageDirectClient
import cz.jonas.bakaplus.data.edupage.EdupageDirectLoginResult
import cz.jonas.bakaplus.data.model.AbsenceDetailsResponse
import cz.jonas.bakaplus.data.model.CentralProfileResponse
import cz.jonas.bakaplus.data.model.DashboardDataResponse
import cz.jonas.bakaplus.data.model.HistoryLessonEntry
import cz.jonas.bakaplus.data.model.HistorySubjectGroup
import cz.jonas.bakaplus.data.model.KomensMessage
import cz.jonas.bakaplus.data.model.KomensMessageTypeRaw
import cz.jonas.bakaplus.data.model.LegalTermsDocument
import cz.jonas.bakaplus.data.model.LatestReleaseInfo
import cz.jonas.bakaplus.data.model.LinkAccountResponse
import cz.jonas.bakaplus.data.model.SchoolInfo
import cz.jonas.bakaplus.data.model.SessionPayload
import cz.jonas.bakaplus.data.model.StravaCanteen
import cz.jonas.bakaplus.data.model.StravaDayGroup
import cz.jonas.bakaplus.data.model.StravaMealItem
import cz.jonas.bakaplus.data.model.StravaParsedData
import cz.jonas.bakaplus.data.model.StravaStageUpdate
import cz.jonas.bakaplus.data.model.StravaSummary
import cz.jonas.bakaplus.data.model.TimetableDay
import cz.jonas.bakaplus.data.model.TransitConnectionsResponse
import cz.jonas.bakaplus.data.model.TransitStop
import cz.jonas.bakaplus.data.model.TransitStopsResponse
import cz.jonas.bakaplus.data.network.BffApiClient
import cz.jonas.bakaplus.widget.TimetableWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.time.DayOfWeek
import java.time.LocalDate

class StudentRepositoryImpl(
    private val context: Context,
    private val api: BffApiClient,
    private val cache: FileRegistryCache,
    private val edupageDirect: EdupageDirectClient? = null
) : StudentRepository {

    private val json: Json get() = api.json
    private val edupageMigrationLocks = ConcurrentHashMap<String, Mutex>()

    override suspend fun getSchools(): Result<List<SchoolInfo>> = runCatching {
        val cacheTtlMs = 24L * 60L * 60L * 1000L
        val now = System.currentTimeMillis()
        val cachedAt = runCatching { cache.read("schools_ts")?.toLongOrNull() }.getOrNull() ?: 0L
        val raw = runCatching { cache.read("schools") }.getOrNull()
        val cached = if (!raw.isNullOrBlank()) {
            withContext(Dispatchers.Default) {
                runCatching {
                    json.decodeFromString(ListSerializer(SchoolInfo.serializer()), raw)
                        .map { if (it.id.isBlank()) it.copy(id = it.url) else it }
                }.getOrNull()
            }
        } else null

        val hasValidCache = !cached.isNullOrEmpty() && cached.any { it.name.isNotBlank() }
        if (hasValidCache && (now - cachedAt) < cacheTtlMs) {
            return@runCatching cached!!
        }

        val remoteResult = runCatching {
            val remoteRaw = api.getString("/api/schools")
            val remote = withContext(Dispatchers.Default) {
                json.decodeFromString(ListSerializer(SchoolInfo.serializer()), remoteRaw)
                    .map { if (it.id.isBlank()) it.copy(id = it.url) else it }
            }
            if (remote.isNotEmpty() && remote.any { it.name.isNotBlank() }) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        cache.write("schools", remoteRaw)
                        cache.write("schools_ts", now.toString())
                    }
                }
            }
            remote
        }

        remoteResult.getOrElse { err ->
            if (hasValidCache) cached!! else throw err
        }
    }


    override suspend fun getLegalTerms(): Result<LegalTermsDocument> = runCatching {
        val raw = api.getString("/api/legal/terms")
        withContext(Dispatchers.Default) {
            json.decodeFromString(LegalTermsDocument.serializer(), raw)
        }
    }

    override suspend fun sendDailyPing(version: String): Result<Unit> = runCatching {
        val body = JSONObject()
            .put("platform", "android")
            .put("version", version)
            .toString()
        api.postJsonRaw("/api/ping", body)
        Unit
    }

    override suspend fun loginCentral(identifier: String, password: String): Result<SessionPayload> = runCatching {
        val body = JSONObject()
            .put("identifier", identifier.trim())
            .put("password", password)
            .toString()
        api.postJson("/api/auth/login", body, SessionPayload.serializer())
    }

    override suspend fun registerCentral(
        email: String,
        username: String,
        password: String,
        displayName: String,
        acceptedTerms: Boolean,
        termsVersion: String
    ): Result<SessionPayload> = runCatching {
        val body = JSONObject()
            .put("email", email.trim())
            .put("username", username.trim())
            .put("password", password)
            .put("displayName", displayName.trim())
            .put("acceptedTerms", acceptedTerms)
            .put("termsVersion", termsVersion.trim().ifBlank { "1.0" })
            .toString()
        api.postJson("/api/auth/register", body, SessionPayload.serializer())
    }

    override suspend fun loginOneTime(
        baseUrl: String,
        username: String,
        password: String,
        provider: String,
        selectedSubdomain: String?,
        selectedUserId: String?
    ): Result<SessionPayload> = runCatching {
        val body = JSONObject()
            .put("baseUrl", baseUrl.trim())
            .put("username", username.trim())
            .put("password", password)
            .put("provider", provider)
            .apply {
                if (!selectedSubdomain.isNullOrBlank()) put("selectedSubdomain", selectedSubdomain)
                if (!selectedUserId.isNullOrBlank()) put("selectedUserId", selectedUserId)
            }
            .toString()
        api.postJson("/api/auth/onetime", body, SessionPayload.serializer())
    }

    override suspend fun getSessionMe(token: String): Result<SessionPayload> = runCatching {
        api.get("/api/auth/me", SessionPayload.serializer(), token = token, callTimeoutSeconds = 8L)
    }

    override suspend fun getCachedSession(userId: String): SessionPayload? = withContext(Dispatchers.IO) {
        runCatching {
            if (userId.isNotBlank()) {
                val scopedRaw = cache.read("session_me_$userId")
                if (!scopedRaw.isNullOrBlank()) {
                    return@runCatching json.decodeFromString(SessionPayload.serializer(), scopedRaw)
                }
            }
            val raw = cache.read("session_me") ?: return@runCatching null
            val parsed = json.decodeFromString(SessionPayload.serializer(), raw)
            if (userId.isNotBlank() && parsed.user?.id != userId) null else parsed
        }.getOrNull()
    }

    override suspend fun cacheSession(payload: SessionPayload) = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = json.encodeToString(SessionPayload.serializer(), payload)
            cache.write("session_me", encoded)
            val uid = payload.user?.id.orEmpty()
            if (uid.isNotBlank() && !payload.isGuest) {
                cache.write("session_me_$uid", encoded)
            }
        }
        Unit
    }

    override suspend fun clearCachedSession(userId: String) = withContext(Dispatchers.IO) {
        runCatching {
            if (userId.isNotBlank()) cache.delete("session_me_$userId")
            val cur = cache.read("session_me")
            if (!cur.isNullOrBlank()) {
                val parsed = runCatching { json.decodeFromString(SessionPayload.serializer(), cur) }.getOrNull()
                if (userId.isBlank() || parsed?.user?.id == userId) {
                    cache.delete("session_me")
                }
            }
        }
        Unit
    }

    override suspend fun linkSchoolAccount(
        token: String,
        baseUrl: String,
        username: String,
        password: String,
        provider: String,
        selectedSubdomain: String?,
        selectedUserId: String?
    ): Result<LinkAccountResponse> = runCatching {
        if (provider.equals("edupage", ignoreCase = true) && edupageDirect != null) {
            val directLogin = edupageDirect.loginDirect(
                baseUrl = baseUrl,
                username = username,
                password = password,
                selectedSubdomain = selectedSubdomain,
                selectedUserId = selectedUserId
            ).getOrThrow()

            return@runCatching when (directLogin) {
                is EdupageDirectLoginResult.NeedAccountPick -> LinkAccountResponse(
                    needAccountPick = true,
                    choices = directLogin.choices
                )
                is EdupageDirectLoginResult.Success -> {
                    val sess = directLogin.session
                    // Send ONLY derived eduheslo + identity metadata to the backend so plaintext
                    // password and phone ESID/edid/deviceId never leave the device.
                    val pollBody = JSONObject()
                        .put("edumeno", sess.edumeno)
                        .put("eduheslo", sess.eduheslo)
                        .put("edupage", sess.edupage)
                        .put("userid", sess.userid)
                        .put("typ", sess.typ)
                        .put("displayName", sess.displayName)
                        .put("className", sess.className)
                        .apply {
                            if (!sess.loggedChild.isNullOrBlank()) put("loggedChild", sess.loggedChild)
                        }
                        .toString()
                    val resp = api.postJson(
                        "/api/links/edupage/register-polling",
                        pollBody,
                        LinkAccountResponse.serializer(),
                        token = token
                    )
                    val resolvedAccountId = resp.linkedAccounts
                        .firstOrNull { it.provider.equals("edupage", ignoreCase = true) && it.baseUrl.equals(sess.baseUrl, ignoreCase = true) }
                        ?.id
                        ?: resp.user?.primaryAccountId?.takeIf { it.isNotBlank() }
                        ?: resp.linkedAccounts.lastOrNull()?.id.orEmpty()
                    if (resolvedAccountId.isNotBlank()) {
                        edupageDirect.sessionStore.put(resolvedAccountId, sess)
                    }
                    resp
                }
            }
        }

        val body = JSONObject()
            .put("baseUrl", baseUrl.trim())
            .put("username", username.trim())
            .put("password", password)
            .put("provider", provider)
            .apply {
                if (!selectedSubdomain.isNullOrBlank()) put("selectedSubdomain", selectedSubdomain)
                if (!selectedUserId.isNullOrBlank()) put("selectedUserId", selectedUserId)
            }
            .toString()
        api.postJson("/api/links/school", body, LinkAccountResponse.serializer(), token = token)
    }

    override suspend fun ensureEdupageDirectMigrated(token: String, accountId: String) {
        val direct = edupageDirect ?: return
        if (token.isBlank() || accountId.isBlank()) return
        if (direct.hasSession(accountId)) return

        val lock = edupageMigrationLocks.getOrPut(accountId) { Mutex() }
        lock.withLock {
            if (direct.hasSession(accountId)) return@withLock
            val now = System.currentTimeMillis()
            val lastAttempt = direct.sessionStore.lastMigrationAttemptMs(accountId)
            // Short cooldown on failed attempts so transient network glitches retry quickly.
            if (now - lastAttempt < 60_000L) return@withLock
            direct.sessionStore.markMigrationAttempted(accountId, now)

            val result = runCatching {
                val reqBody = JSONObject().put("accountId", accountId).toString()
                val raw = api.postJsonRaw("/api/links/edupage/bootstrap", reqBody, token = token)
                val obj = JSONObject(raw)
                val edumeno = obj.optString("edumeno")
                val eduheslo = obj.optString("eduheslo")
                val edupage = obj.optString("edupage")
                val userid = obj.optString("userid")
                if (edumeno.isBlank() || eduheslo.isBlank() || edupage.isBlank() || userid.isBlank()) {
                    throw IllegalStateException("Incomplete EduPage bootstrap payload")
                }
                direct.bootstrapSession(
                    accountId = accountId,
                    baseUrl = obj.optString("baseUrl"),
                    edumeno = edumeno,
                    eduheslo = eduheslo,
                    edupage = edupage,
                    userid = userid,
                    typ = obj.optString("typ").ifBlank { "Student" },
                    loggedChild = obj.optString("loggedChild").takeIf { it.isNotBlank() && it != "null" },
                    displayName = obj.optString("displayName"),
                    className = obj.optString("className")
                ).getOrThrow()
            }
            if (result.isSuccess) {
                direct.sessionStore.clearMigrationAttempt(accountId)
            }
        }
    }

    override suspend fun setPrimaryAccount(token: String, accountId: String): Result<SessionPayload> = runCatching {
        val encoded = URLEncoder.encode(accountId, "UTF-8")
        val raw = api.putJson("/api/links/bakalari/$encoded/primary", "{}", token = token)
        withContext(Dispatchers.Default) { json.decodeFromString(SessionPayload.serializer(), raw) }
    }

    override suspend fun removeSchoolAccount(token: String, accountId: String): Result<SessionPayload> = runCatching {
        edupageDirect?.clearSession(accountId)
        val encoded = URLEncoder.encode(accountId, "UTF-8")
        val raw = api.delete("/api/links/bakalari/$encoded", token = token)
        withContext(Dispatchers.Default) { json.decodeFromString(SessionPayload.serializer(), raw) }
    }

    override suspend fun logout(token: String, fcmToken: String?): Result<Unit> = runCatching {
        val body = JSONObject()
            .apply { if (!fcmToken.isNullOrBlank()) put("fcmToken", fcmToken) }
            .toString()
        api.postJson("/api/auth/logout", body, SessionPayload.serializer(), token = token)
        Unit
    }

    override suspend fun updateCentralProfile(
        token: String,
        displayName: String,
        username: String,
        email: String,
        currentPassword: String?
    ): Result<CentralProfileResponse> = runCatching {
        val body = JSONObject()
            .put("displayName", displayName)
            .put("username", username)
            .put("email", email)
            .apply { if (!currentPassword.isNullOrBlank()) put("currentPassword", currentPassword) }
            .toString()
        val raw = api.patchJson("/api/auth/profile", body, token = token)
        withContext(Dispatchers.Default) { json.decodeFromString(CentralProfileResponse.serializer(), raw) }
    }

    override suspend fun verifyEmailCode(token: String, code: String): Result<CentralProfileResponse> = runCatching {
        val body = JSONObject().put("code", code.trim()).toString()
        api.postJson("/api/auth/verify-email", body, CentralProfileResponse.serializer(), token = token)
    }

    override suspend fun resendVerificationEmail(token: String): Result<String?> = runCatching {
        val raw = api.postJson("/api/auth/resend-verification", "{}", kotlinx.serialization.json.JsonObject.serializer(), token = token)
        raw["devCode"]?.toString()?.trim('"')?.takeIf { it.isNotBlank() }
    }

    override suspend fun requestPasswordReset(identifier: String): Result<Pair<String, String?>> = runCatching {
        val body = JSONObject().put("identifier", identifier.trim()).toString()
        val raw = api.postJson("/api/auth/forgot-password", body, kotlinx.serialization.json.JsonObject.serializer())
        val msg = raw["message"]?.toString()?.trim('"').orEmpty().ifBlank {
            "Pokud účet existuje, poslali jsme na e-mail pokyny pro obnovení hesla."
        }
        val devCode = raw["devCode"]?.toString()?.trim('"')?.takeIf { it.isNotBlank() }
        msg to devCode
    }

    override suspend fun confirmPasswordReset(identifier: String, code: String, newPassword: String): Result<Unit> = runCatching {
        val body = JSONObject()
            .put("identifier", identifier.trim())
            .put("code", code.trim())
            .put("newPassword", newPassword)
            .toString()
        api.postJson("/api/auth/reset-password", body, kotlinx.serialization.json.JsonObject.serializer())
        Unit
    }

    override suspend fun confirmPasswordResetWithToken(token: String, newPassword: String): Result<String?> = runCatching {
        val body = JSONObject()
            .put("token", token.trim())
            .put("newPassword", newPassword)
            .toString()
        val raw = api.postJson("/api/auth/reset-password", body, kotlinx.serialization.json.JsonObject.serializer())
        raw["email"]?.toString()?.trim('"')?.takeIf { it.isNotBlank() && it != "null" }
    }

    override suspend fun verifyEmailWithLinkToken(token: String): Result<String?> = runCatching {
        val body = JSONObject()
            .put("token", token.trim())
            .toString()
        val raw = api.postJson("/api/auth/verify-email-link", body, kotlinx.serialization.json.JsonObject.serializer())
        raw["email"]?.toString()?.trim('"')?.takeIf { it.isNotBlank() && it != "null" }
    }

    override suspend fun deleteCentralAccount(token: String, password: String): Result<Unit> = runCatching {
        val body = JSONObject().put("password", password).toString()
        api.delete("/api/auth/account", token = token, payloadJson = body)
        Unit
    }

    override suspend fun saveCentralSettings(token: String, settingsJson: String): Result<Unit> = runCatching {
        val body = JSONObject().put("settings", JSONObject(settingsJson)).toString()
        api.postJson("/api/auth/settings", body, kotlinx.serialization.json.JsonObject.serializer(), token = token)
        Unit
    }

    override suspend fun setAccountSyncSettings(
        token: String,
        accountId: String,
        syncEnabled: Boolean,
        settingsJson: String?
    ): Result<Unit> = runCatching {
        val body = JSONObject()
            .put("syncSettingsEnabled", syncEnabled)
            .apply { if (syncEnabled && settingsJson != null) put("settings", JSONObject(settingsJson)) }
            .toString()
        api.postJson("/api/account/settings", body, kotlinx.serialization.json.JsonObject.serializer(), token = token, accountId = accountId)
        Unit
    }

    override suspend fun getCachedDashboard(accountId: String): DashboardDataResponse? = withContext(Dispatchers.IO) {
        if (accountId.isBlank()) return@withContext null
        runCatching {
            val raw = cache.read("dash_$accountId") ?: return@runCatching null
            json.decodeFromString(DashboardDataResponse.serializer(), raw)
        }.getOrNull()
    }

    override suspend fun saveCachedDashboard(accountId: String, dashboard: DashboardDataResponse) {
        if (accountId.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatching {
                val encoded = json.encodeToString(DashboardDataResponse.serializer(), dashboard)
                cache.write("dash_$accountId", encoded)
            }
        }
    }

    private suspend fun isEdupageDirectAccount(token: String, accountId: String): Boolean {
        val direct = edupageDirect ?: return false
        val isEdu = accountId.contains(".edupage.org", ignoreCase = true) || direct.hasSession(accountId)
        if (!isEdu) return false
        if (!direct.hasSession(accountId)) {
            ensureEdupageDirectMigrated(token, accountId)
        }
        return true
    }

    override suspend fun fetchDashboard(token: String, accountId: String): Result<DashboardDataResponse> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            val parsed = edupageDirect!!.fetchDashboard(accountId).getOrThrow()
            saveCachedDashboard(accountId, parsed)
            return@runCatching parsed
        }
        val raw = api.getString("/api/dashboard-data", token = token, accountId = accountId, callTimeoutSeconds = 15L)
        val parsed = withContext(Dispatchers.Default) {
            json.decodeFromString(DashboardDataResponse.serializer(), raw)
        }
        withContext(Dispatchers.IO) {
            runCatching { cache.write("dash_$accountId", raw) }
        }
        parsed
    }

    override suspend fun getCachedTimetable(accountId: String, cacheKey: String): List<TimetableDay>? =
        withContext(Dispatchers.IO) {
            if (accountId.isBlank()) return@withContext null
            runCatching {
                val raw = cache.read("tt_${accountId}_$cacheKey") ?: return@runCatching null
                json.decodeFromString(ListSerializer(TimetableDay.serializer()), raw)
            }.getOrNull()
        }

    override suspend fun fetchTimetable(
        token: String,
        accountId: String,
        type: String,
        date: String?
    ): Result<List<TimetableDay>> = runCatching {
        val cacheKey = if (type == "permanent") "permanent" else (date ?: "actual")

        // All EduPage timetable traffic goes strictly from phone IP -> EduPage (never via VPS).
        if (isEdupageDirectAccount(token, accountId)) {
            val parsed = edupageDirect!!.fetchTimetable(accountId, type, date).getOrThrow()
            withContext(Dispatchers.IO) {
                runCatching {
                    val encoded = json.encodeToString(ListSerializer(TimetableDay.serializer()), parsed)
                    cache.write("tt_${accountId}_$cacheKey", encoded)
                }
            }
            return@runCatching parsed
        }

        val path = buildString {
            append("/api/timetable?type=").append(type)
            if (!date.isNullOrBlank() && type == "actual") {
                append("&date=").append(URLEncoder.encode(date, "UTF-8"))
            }
        }
        val raw = api.getString(path, token = token, accountId = accountId, callTimeoutSeconds = 8L)
        val parsed = withContext(Dispatchers.Default) {
            json.decodeFromString(ListSerializer(TimetableDay.serializer()), raw)
        }
        withContext(Dispatchers.IO) {
            runCatching { cache.write("tt_${accountId}_$cacheKey", raw) }
        }
        parsed
    }

    override suspend fun setHomeworkDone(
        token: String,
        accountId: String,
        homeworkId: String,
        done: Boolean
    ): Result<Unit> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            edupageDirect!!.setHomeworkDone(accountId, homeworkId, done).getOrThrow()
            return@runCatching Unit
        }
        val encoded = URLEncoder.encode(homeworkId, "UTF-8")
        val body = JSONObject().put("state", done).toString()
        api.putJson("/api/homeworks/$encoded/done", body, token = token, accountId = accountId)
        Unit
    }

    override suspend fun setHomeworksDoneBulk(
        token: String,
        accountId: String,
        homeworkIds: List<String>,
        done: Boolean
    ): Result<Int> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            return@runCatching edupageDirect!!.setHomeworksDoneBulk(accountId, homeworkIds, done).getOrThrow()
        }
        val idsArray = org.json.JSONArray().apply { homeworkIds.forEach { put(it) } }
        val body = JSONObject().put("ids", idsArray).put("state", done).toString()
        val raw = api.putJson("/api/homeworks/done-bulk", body, token = token, accountId = accountId, callTimeoutSeconds = 45L)
        JSONObject(raw).optInt("failed", 0)
    }

    override suspend fun markMessageRead(token: String, accountId: String, messageId: String): Result<Unit> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            edupageDirect!!.markMessageRead(accountId, messageId).getOrThrow()
            return@runCatching Unit
        }
        val encoded = URLEncoder.encode(messageId, "UTF-8")
        api.putJson("/api/messages/$encoded/read", "{}", token = token, accountId = accountId)
        Unit
    }

    override suspend fun markMessagesReadBulk(
        token: String,
        accountId: String,
        messageIds: List<String>
    ): Result<Int> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            return@runCatching edupageDirect!!.markMessagesReadBulk(accountId, messageIds).getOrThrow()
        }
        val idsArray = org.json.JSONArray().apply { messageIds.forEach { put(it) } }
        val body = JSONObject().put("ids", idsArray).toString()
        val raw = api.putJson("/api/messages/read-bulk", body, token = token, accountId = accountId, callTimeoutSeconds = 45L)
        JSONObject(raw).optInt("failed", 0)
    }

    override suspend fun confirmMessage(token: String, accountId: String, messageId: String): Result<Unit> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            edupageDirect!!.confirmMessage(accountId, messageId).getOrThrow()
            return@runCatching Unit
        }
        val encoded = URLEncoder.encode(messageId, "UTF-8")
        api.putJson("/api/messages/$encoded/confirm", "{}", token = token, accountId = accountId)
        Unit
    }

    override suspend fun confirmMessagesBulk(
        token: String,
        accountId: String,
        messageIds: List<String>
    ): Result<Int> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            return@runCatching edupageDirect!!.confirmMessagesBulk(accountId, messageIds).getOrThrow()
        }
        val idsArray = org.json.JSONArray().apply { messageIds.forEach { put(it) } }
        val body = JSONObject().put("ids", idsArray).toString()
        val raw = api.putJson("/api/messages/confirm-bulk", body, token = token, accountId = accountId, callTimeoutSeconds = 45L)
        JSONObject(raw).optInt("failed", 0)
    }

    override suspend fun fetchNoticeboard(token: String, accountId: String): Result<List<KomensMessage>> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            return@runCatching edupageDirect!!.fetchNoticeboard(accountId).getOrThrow()
        }
        val raw = api.getString("/api/komens/noticeboard", token = token, accountId = accountId).trim()
        withContext(Dispatchers.Default) {
            if (raw.startsWith("[")) {
                json.decodeFromString(ListSerializer(KomensMessage.serializer()), raw)
            } else {
                val obj = JSONObject(raw)
                val arr = obj.optJSONArray("messages")
                    ?: obj.optJSONArray("noticeboard")
                    ?: obj.optJSONArray("Messages")
                    ?: JSONArray()
                json.decodeFromString(ListSerializer(KomensMessage.serializer()), arr.toString())
            }
        }
    }

    override suspend fun fetchKomensMessageTypes(token: String, accountId: String): Result<List<KomensMessageTypeRaw>> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            return@runCatching edupageDirect!!.fetchKomensMessageTypes(accountId).getOrThrow()
        }
        val raw = api.getString("/api/komens/message-types", token = token, accountId = accountId).trim()
        withContext(Dispatchers.Default) {
            if (raw.startsWith("[")) {
                json.decodeFromString(ListSerializer(KomensMessageTypeRaw.serializer()), raw)
            } else {
                val obj = JSONObject(raw)
                val typesArr = obj.optJSONArray("MessageTypes")
                    ?: obj.optJSONArray("messageTypes")
                    ?: JSONArray()
                val recArr = obj.optJSONArray("Recipients")
                    ?: obj.optJSONArray("recipients")
                    ?: JSONArray()
                val parsedTypes = json.decodeFromString(ListSerializer(KomensMessageTypeRaw.serializer()), typesArr.toString())
                val topRecipients = if (recArr.length() > 0) {
                    json.decodeFromString(
                        ListSerializer(cz.jonas.bakaplus.data.model.KomensRecipientRaw.serializer()),
                        recArr.toString()
                    )
                } else {
                    emptyList()
                }
                when {
                    parsedTypes.isEmpty() && topRecipients.isNotEmpty() -> {
                        listOf(
                            KomensMessageTypeRaw(
                                abbreviation = "OBECNA",
                                code = "OBECNA",
                                name = "Obecná zpráva",
                                recipients = topRecipients
                            )
                        )
                    }
                    topRecipients.isNotEmpty() -> {
                        parsedTypes.map { t ->
                            if (t.allRecipients().isEmpty()) t.copy(recipients = topRecipients) else t
                        }
                    }
                    else -> parsedTypes
                }
            }
        }
    }

    override suspend fun sendKomensMessage(
        token: String,
        accountId: String,
        messageType: String,
        title: String,
        text: String,
        recipientType: String,
        recipients: List<String>
    ): Result<Unit> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            edupageDirect!!.sendKomensMessage(accountId, title, text, recipients).getOrThrow()
            return@runCatching Unit
        }
        val arr = JSONArray()
        recipients.forEach { if (it.isNotBlank()) arr.put(it.trim()) }
        val body = JSONObject()
            .put("MessageType", messageType.ifBlank { "OBECNA" })
            .put("Title", title)
            .put("Text", text)
            .put("RecipientType", recipientType.ifBlank { "U" })
            .put("Recipients", arr)
            .toString()
        api.postJson("/api/komens/send", body, kotlinx.serialization.json.JsonObject.serializer(), token = token, accountId = accountId)
        Unit
    }

    override suspend fun downloadKomensAttachment(
        context: Context,
        token: String,
        accountId: String,
        attachmentId: String,
        suggestedName: String,
        suggestedMime: String
    ): Result<DownloadedAttachment> = runCatching {
        val writer: (String?, String?, java.io.InputStream) -> DownloadedAttachment = { contentType, contentDisposition, stream ->
            val rawName = suggestedName.trim().ifBlank {
                parseContentDispositionFilename(contentDisposition) ?: "priloha"
            }
            val safeBaseName = rawName.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "priloha" }

            val serverMime = contentType
                ?.substringBefore(';')
                ?.trim()
                ?.lowercase()
                ?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
            val hintMime = suggestedMime
                .substringBefore(';')
                .trim()
                .lowercase()
                .takeIf { it.isNotBlank() && it != "application/octet-stream" }
            val extFromName = safeBaseName.substringAfterLast('.', "").lowercase()
                .takeIf { safeBaseName.contains('.') && it.length in 1..10 }
            val extMime = extFromName?.let { MimeTypeMap.getSingleton().getMimeTypeFromExtension(it) }
            val resolvedMime = serverMime ?: hintMime ?: extMime ?: "application/octet-stream"

            val finalFileName = if (extFromName == null) {
                val guessedExt = MimeTypeMap.getSingleton().getExtensionFromMimeType(resolvedMime)
                if (!guessedExt.isNullOrBlank()) "$safeBaseName.$guessedExt" else safeBaseName
            } else {
                safeBaseName
            }

            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, finalFileName)
                put(MediaStore.Downloads.MIME_TYPE, resolvedMime)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/StudentPlus")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Nepodařilo se vytvořit soubor v úložišti")
            try {
                val out = resolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Nepodařilo se otevřít soubor pro zápis")
                out.use { output ->
                    stream.copyTo(output, bufferSize = 16 * 1024)
                }
                val finishValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, finishValues, null, null)
                DownloadedAttachment(uri = uri, fileName = finalFileName, mimeType = resolvedMime)
            } catch (e: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
        }
        if (isEdupageDirectAccount(token, accountId)) {
            return@runCatching edupageDirect!!.downloadAttachment(accountId, attachmentId, writer).getOrThrow()
        }
        val encoded = Uri.encode(attachmentId)
        api.downloadStream(
            path = "/api/komens/attachment/$encoded",
            token = token,
            accountId = accountId,
            consumer = writer
        )
    }

    private fun parseContentDispositionFilename(header: String?): String? {
        if (header.isNullOrBlank()) return null
        val utf8Match = Regex("filename\\*\\s*=\\s*(?:UTF-8''|utf-8'')([^;]+)").find(header)
        if (utf8Match != null) {
            val raw = utf8Match.groupValues[1].trim().trim('"')
            return runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw).takeIf { it.isNotBlank() }
        }
        val plainMatch = Regex("filename\\s*=\\s*\"([^\"]+)\"|filename\\s*=\\s*([^;]+)", RegexOption.IGNORE_CASE).find(header)
        if (plainMatch != null) {
            return (plainMatch.groupValues[1].ifBlank { plainMatch.groupValues[2] }).trim().trim('"').takeIf { it.isNotBlank() }
        }
        return null
    }

    override suspend fun fetchAbsenceDetails(token: String, accountId: String): Result<AbsenceDetailsResponse> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            return@runCatching edupageDirect!!.fetchAbsenceDetails(accountId).getOrThrow()
        }
        api.get("/api/absence/details", AbsenceDetailsResponse.serializer(), token = token, accountId = accountId)
    }

    override suspend fun searchTransitStops(token: String?, query: String): Result<List<TransitStop>> = runCatching {
        val body = JSONObject().put("q", query.trim()).toString()
        val res = api.postJson("/api/transit/stops", body, TransitStopsResponse.serializer(), token = token)
        res.stops
    }

    override suspend fun fetchTransitConnections(
        token: String?,
        fromId: String,
        toId: String,
        fromName: String,
        toName: String,
        timeIso: String,
        arriveBy: Boolean,
        numItineraries: Int,
        maxTransfers: Int,
        transportModes: String,
        pageCursor: String,
        allowPast: Boolean
    ): Result<TransitConnectionsResponse> = runCatching {
        val body = JSONObject()
            .put("from", fromId)
            .put("to", toId)
            .put("fromName", fromName)
            .put("toName", toName)
            .put("time", timeIso)
            .put("arriveBy", arriveBy)
            .put("numItineraries", numItineraries)
            .put("maxTransfers", maxTransfers)
            .put("transportModes", transportModes)
            .apply {
                if (pageCursor.isNotBlank()) put("pageCursor", pageCursor)
                if (allowPast) put("allowPast", true)
            }
            .toString()
        api.postJson("/api/transit/connections", body, TransitConnectionsResponse.serializer(), token = token)
    }

    override suspend fun fetchStravaCanteens(): Result<List<StravaCanteen>> = runCatching {
        val raw = runCatching { cache.read("strava_canteens") }.getOrNull()
        if (!raw.isNullOrBlank()) {
            return@runCatching withContext(Dispatchers.Default) {
                json.decodeFromString(ListSerializer(StravaCanteen.serializer()), raw)
            }
        }
        val remoteRaw = api.getString("/api/strava/canteens")
        withContext(Dispatchers.IO) { runCatching { cache.write("strava_canteens", remoteRaw) } }
        withContext(Dispatchers.Default) {
            json.decodeFromString(ListSerializer(StravaCanteen.serializer()), remoteRaw)
        }
    }

    override suspend fun getStravaStatus(token: String): Result<StravaSummary> = runCatching {
        api.get("/api/strava/status", StravaSummary.serializer(), token = token)
    }

    override suspend fun saveStravaCredentials(
        token: String,
        cislo: String,
        jmeno: String,
        heslo: String
    ): Result<StravaSummary> = runCatching {
        val body = JSONObject()
            .put("stravaCislo", cislo.trim())
            .put("stravaJmeno", jmeno.trim())
            .put("stravaHeslo", heslo)
            .toString()
        api.postJson("/api/strava/credentials", body, StravaSummary.serializer(), token = token).copy(isLinked = true)
    }

    override suspend fun unlinkStrava(token: String): Result<Unit> = runCatching {
        api.delete("/api/strava/unlink", token = token)
        Unit
    }

    override suspend fun fetchStravaMenu(
        token: String,
        accountId: String,
        preferEdupage: Boolean
    ): Result<StravaParsedData> = runCatching {
        if (preferEdupage) {
            if (isEdupageDirectAccount(token, accountId)) {
                return@runCatching edupageDirect!!.fetchCanteenMenu(accountId).getOrThrow()
            }
            val rawEdu = api.getString("/api/strava/edupage/menu", token = token, accountId = accountId)
            return@runCatching withContext(Dispatchers.Default) { parseStravaOrEdupageJson(rawEdu, isEdupage = true) }
        }
        val raw = api.getString("/api/strava/menu", token = token)
        withContext(Dispatchers.Default) { parseStravaOrEdupageJson(raw, isEdupage = false) }
    }

    override suspend fun stageStravaMeal(token: String, veta: String, pocet: Int): Result<List<StravaStageUpdate>> = runCatching {
        val body = JSONObject().put("veta", veta).put("pocet", pocet).toString()
        val raw = api.postJsonRaw("/api/strava/stage", body, token = token)
        withContext(Dispatchers.Default) {
            val root = runCatching { JSONObject(raw) }.getOrNull()
            val arr = root?.optJSONObject("result")?.optJSONArray("produkt")
            if (arr == null || arr.length() == 0) {
                emptyList()
            } else {
                buildList {
                    for (i in 0 until arr.length()) {
                        val p = arr.optJSONObject(i) ?: continue
                        val attrs = p.optJSONObject("$") ?: p
                        val pVeta = attrs.optString("Veta", "").trim()
                        if (pVeta.isEmpty()) continue
                        val pocetVal = attrs.optString("Pocet", "").trim().toIntOrNull()
                        val nelzeObj = if (attrs.has("NelzeObj") && !attrs.isNull("NelzeObj")) attrs.optString("NelzeObj") else null
                        val nelzeZm = if (attrs.has("NelzeZm") && !attrs.isNull("NelzeZm")) attrs.optString("NelzeZm") else null
                        add(StravaStageUpdate(pVeta, pocetVal, nelzeObj, nelzeZm))
                    }
                }
            }
        }
    }

    override suspend fun orderEdupageMeal(
        token: String,
        accountId: String,
        edupageMetaJson: String,
        targetPocet: Int
    ): Result<Unit> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            edupageDirect!!.orderCanteenMeal(accountId, edupageMetaJson, targetPocet).getOrThrow()
            return@runCatching Unit
        }
        val meta = JSONObject(edupageMetaJson)
        val prevStav = meta.optString("stav", "")
        val prevObj = meta.optString("obj", "")
        meta.put("targetPocet", targetPocet)
        meta.put("prevStav", prevStav)
        meta.put("prevObj", prevObj)
        api.postJsonRaw("/api/strava/edupage/order", meta.toString(), token = token, accountId = accountId)
        Unit
    }

    override suspend fun saveStravaOrders(token: String, changes: List<Pair<String, Int>>): Result<Unit> = runCatching {
        val arr = JSONArray()
        changes.forEach { (veta, pocet) ->
            arr.put(JSONObject().put("veta", veta).put("pocet", pocet))
        }
        val body = JSONObject()
            .put("changes", arr)
            .put("alreadyStaged", true)
            .toString()
        api.postJsonRaw("/api/strava/save-all", body, token = token)
        Unit
    }

    override fun streamHistory(token: String, accountId: String): Flow<HistorySubjectGroup> = channelFlow {
        if (isEdupageDirectAccount(token, accountId)) {
            edupageDirect!!.fetchHistory(accountId).getOrThrow().forEach { send(it) }
            return@channelFlow
        }
        api.streamLines("/api/themes", token = token, accountId = accountId) { line ->
            val group = parseHistoryLine(line)
            if (group != null) send(group)
        }
    }

    override suspend fun fetchHistory(token: String, accountId: String): Result<List<HistorySubjectGroup>> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            return@runCatching edupageDirect!!.fetchHistory(accountId).getOrThrow()
        }
        val groups = mutableListOf<HistorySubjectGroup>()
        api.streamLines("/api/themes", token = token, accountId = accountId) { line ->
            parseHistoryLine(line)?.let { groups.add(it) }
        }
        groups
    }

    private fun parseHistoryLine(line: String): HistorySubjectGroup? = runCatching {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return@runCatching null
        val obj = JSONObject(trimmed)
        val subject = obj.optString("subject", "").trim()
        if (subject.isEmpty()) return@runCatching null
        val arr = obj.optJSONArray("history") ?: JSONArray()
        val entries = buildList {
            for (i in 0 until arr.length()) {
                val h = arr.optJSONObject(i) ?: continue
                add(
                    HistoryLessonEntry(
                        date = h.optString("date", ""),
                        theme = h.optString("theme", "")
                    )
                )
            }
        }
        HistorySubjectGroup(subject, entries)
    }.getOrNull()

    override suspend fun submitAbsenceExcuse(
        token: String,
        accountId: String,
        dateFrom: String,
        dateTo: String,
        text: String,
        messageType: String,
        recipientType: String,
        recipients: List<String>,
        periodFrom: Int?,
        periodTo: Int?
    ): Result<Unit> = runCatching {
        if (isEdupageDirectAccount(token, accountId)) {
            edupageDirect!!.submitAbsenceExcuse(accountId, dateFrom, dateTo, text, periodFrom, periodTo).getOrThrow()
            return@runCatching Unit
        }
        val bodyObj = JSONObject()
            .put("DateFrom", dateFrom)
            .put("DateTo", dateTo)
            .put("Text", text.trim())
        if (messageType.isNotBlank()) bodyObj.put("MessageType", messageType.trim())
        if (recipientType.isNotBlank()) bodyObj.put("RecipientType", recipientType.trim())
        if (recipients.isNotEmpty()) {
            val arr = JSONArray()
            recipients.filter { it.isNotBlank() }.forEach { arr.put(it.trim()) }
            if (arr.length() > 0) bodyObj.put("Recipients", arr)
        }
        if (periodFrom != null) bodyObj.put("periodfrom", periodFrom.toString())
        if (periodTo != null) bodyObj.put("periodto", periodTo.toString())
        api.postJson("/api/absence/excuse", bodyObj.toString(), SessionPayload.serializer(), token = token, accountId = accountId)
        Unit
    }

    private fun parseStravaOrEdupageJson(raw: String, isEdupage: Boolean): StravaParsedData {
        val root = JSONObject(raw)
        val available = if (isEdupage) root.optBoolean("available", false) else true
        val userObj = root.optJSONObject("user")
        val kontoStr = userObj?.optString("konto", "0")?.replace(",", ".") ?: "0"
        val credit = kontoStr.toDoubleOrNull() ?: 0.0
        val canteenName = userObj?.optString("nazevJidelny", "").orEmpty()
        val userName = userObj?.optString("jmeno", "").orEmpty().ifBlank { userObj?.optString("nazev", "").orEmpty() }
        val canteenNumber = userObj?.optString("cislo", "").orEmpty()
        val hasKonto = userObj?.optBoolean("hasKonto", true) ?: true

        val menuObj = root.optJSONObject("menu") ?: return StravaParsedData(
            source = if (isEdupage) "edupage" else "strava",
            linked = !isEdupage,
            available = available,
            credit = credit,
            canteenName = canteenName,
            userName = userName,
            canteenNumber = canteenNumber,
            hasKonto = hasKonto,
            days = emptyList()
        )
        val days = mutableListOf<StravaDayGroup>()
        val keys = menuObj.keys().asSequence().filter { it.startsWith("table") }.sortedBy {
            it.removePrefix("table").toIntOrNull() ?: 999
        }.toList()

        val inlineAllergenRegex = Regex("A\\s*:\\s*[\\d,\\s]+", RegexOption.IGNORE_CASE)

        for (key in keys) {
            val arr = menuObj.optJSONArray(key) ?: continue
            if (arr.length() == 0) continue
            val meals = mutableListOf<StravaMealItem>()
            var dayDatum = ""
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val datum = m.optString("datum", "")
                if (dayDatum.isEmpty()) dayDatum = datum
                val omezeni = m.optJSONObject("omezeniObj")
                val nelzeObj = omezeni?.optString("obj", "") ?: ""
                val nelzeZm = omezeni?.optString("zm", "") ?: ""
                val edupageMetaObj = m.optJSONObject("edupageMeta")
                val edupageMetaJson = edupageMetaObj?.toString()
                val edupageStav = edupageMetaObj?.optString("stav", "").orEmpty()

                var nameText = m.optString("nazev", "")
                var descText = m.optString("delsiPopis", "")
                var (allergensLabel, allergenDetails) = extractStravaAllergens(m)

                val descMatch = inlineAllergenRegex.find(descText)
                if (descMatch != null) {
                    if (allergensLabel.isEmpty()) {
                        allergensLabel = descMatch.value.trim().trimEnd(',').trim()
                    }
                    descText = descText.replace(inlineAllergenRegex, "").replace(Regex("\\s*[,-]\\s*$"), "").trim()
                } else {
                    val nameMatch = inlineAllergenRegex.find(nameText)
                    if (nameMatch != null) {
                        if (allergensLabel.isEmpty()) {
                            allergensLabel = nameMatch.value.trim().trimEnd(',').trim()
                        }
                        nameText = nameText.replace(inlineAllergenRegex, "").replace(Regex("\\s*[,-]\\s*$"), "").trim()
                    }
                }

                val price = m.optString("cena", "0").replace(",", ".").toDoubleOrNull() ?: 0.0
                meals.add(
                    StravaMealItem(
                        veta = m.optString("veta", "${datum}_$i"),
                        datum = datum,
                        kind = m.optString("druh_popis", "Oběd"),
                        name = nameText,
                        description = descText,
                        allergens = allergensLabel,
                        allergenDetails = allergenDetails,
                        price = price,
                        orderedCount = m.optInt("pocet", 0),
                        nelzeObj = nelzeObj,
                        nelzeZm = nelzeZm,
                        edupageMetaJson = edupageMetaJson,
                        edupageStav = edupageStav,
                        isEdupage = isEdupage || edupageMetaObj != null
                    )
                )
            }
            if (meals.isNotEmpty()) {
                val title = formatStravaDayTitle(dayDatum)
                days.add(StravaDayGroup(dayDatum, title, meals))
            }
        }
        return StravaParsedData(
            source = if (isEdupage) "edupage" else "strava",
            linked = true,
            available = available,
            credit = credit,
            canteenName = canteenName,
            userName = userName,
            canteenNumber = canteenNumber,
            hasKonto = hasKonto,
            days = days
        )
    }

    private fun extractStravaAllergens(m: JSONObject): Pair<String, List<Pair<String, String>>> {
        val arr = m.optJSONArray("alergeny")
        val details = mutableListOf<Pair<String, String>>()
        if (arr != null && arr.length() > 0) {
            val codes = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val item = arr.opt(i)
                when (item) {
                    is JSONArray -> {
                        val code = item.optString(0).trim()
                        val name = item.optString(1).trim()
                        if (code.isNotEmpty()) {
                            codes.add(code.trimStart('0').ifEmpty { code })
                            details.add(code to name)
                        }
                    }
                    is String -> {
                        val clean = item.trim()
                        if (clean.isNotEmpty()) {
                            codes.add(clean)
                            details.add(clean to "")
                        }
                    }
                }
            }
            if (codes.isNotEmpty()) return "A: ${codes.joinToString(", ")}" to details
        }
        val text = m.optString("alergeny_text", "").trim()
        if (text.isNotEmpty()) {
            val parts = text.split("|").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.isNotEmpty()) {
                return "Alergeny (${parts.size})" to parts.map { "" to it }
            }
        }
        return "" to emptyList()
    }

    private fun parseStravaLocalDate(raw: String): LocalDate? = runCatching {
        val clean = raw.trim()
        if (clean.contains(".")) {
            val parts = clean.split(".").map { it.trim() }
            if (parts.size >= 3) {
                val d = parts[0].toInt()
                val m = parts[1].toInt()
                val y = parts[2].take(4).toInt()
                return@runCatching LocalDate.of(y, m, d)
            }
        }
        LocalDate.parse(clean.take(10))
    }.getOrNull()

    private fun formatStravaDayTitle(raw: String): String {
        val d = parseStravaLocalDate(raw) ?: return raw.take(10)
        val dayNames = mapOf(
            DayOfWeek.MONDAY to "Pondělí",
            DayOfWeek.TUESDAY to "Úterý",
            DayOfWeek.WEDNESDAY to "Středa",
            DayOfWeek.THURSDAY to "Čtvrtek",
            DayOfWeek.FRIDAY to "Pátek",
            DayOfWeek.SATURDAY to "Sobota",
            DayOfWeek.SUNDAY to "Neděle"
        )
        return "${dayNames[d.dayOfWeek] ?: ""} ${d.dayOfMonth}. ${d.monthValue}."
    }

    override suspend fun registerPushDevice(token: String, accountId: String, fcmToken: String, deviceId: String) {
        if (token.isBlank() || fcmToken.isBlank()) return
        runCatching {
            val body = JSONObject()
                .put("fcmToken", fcmToken)
                .put("deviceId", deviceId)
                .apply { if (accountId.isNotBlank()) put("accountId", accountId) }
                .toString()
            api.postJson("/api/register-device", body, SessionPayload.serializer(), token = token, accountId = accountId)
        }
    }

    override suspend fun checkLatestRelease(): Result<LatestReleaseInfo> = runCatching {
        api.get("/api/app/latest-version", LatestReleaseInfo.serializer(), callTimeoutSeconds = 8L)
    }

    override fun syncTimetableWidget(days: List<TimetableDay>) {
        if (days.isEmpty()) return
        val daysArray = JSONArray()
        for (day in days) {
            val hoursArray = JSONArray()
            for (h in day.hours) {
                val changeType = h.change?.type?.lowercase().orEmpty()
                val isCanceled = changeType == "canceled" || h.change?.typeName?.contains("Odpad", ignoreCase = true) == true
                val isChanged = h.change != null && !isCanceled
                hoursArray.put(
                    JSONObject().apply {
                        put("hour", h.caption.ifBlank { h.hour.toString() })
                        put("beginTime", h.beginTime)
                        put("endTime", h.endTime)
                        put("subject", h.subject)
                        put("subjectName", h.subjectName)
                        put("room", h.room)
                        put("teacher", h.teacherName.ifBlank { h.teacher })
                        put("isCanceled", isCanceled)
                        put("isChanged", isChanged)
                        put("changeDesc", h.change?.description ?: h.change?.typeName ?: "")
                        put("isRecorded", h.recorded)
                        put("theme", h.theme)
                        put("isEmpty", h.isEmpty)
                    }
                )
            }
            val dayNum = day.date?.split("-")?.getOrNull(2)?.toIntOrNull()?.toString() ?: ""
            daysArray.put(
                JSONObject().apply {
                    put("date", day.date ?: "")
                    put("dayName", day.dayName)
                    put("dayNumber", dayNum)
                    put("isHoliday", day.isHoliday)
                    put("description", day.description)
                    put("hours", hoursArray)
                }
            )
        }
        val widgetJson = JSONObject().put("days", daysArray).toString()
        TimetableWidgetProvider.syncTimetableData(context, widgetJson)
    }

    override fun clearAllCache() {
        cache.clearAll()
        edupageDirect?.sessionStore?.clearAll()
    }
}
