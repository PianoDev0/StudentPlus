package cz.jonas.bakaplus.data.qero

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import cz.jonas.bakaplus.data.network.BffApiClient
import cz.jonas.bakaplus.data.network.NetworkException
import cz.jonas.bakaplus.data.network.NetworkMonitor
import cz.jonas.bakaplus.data.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class QeroApiError(val status: Int, override val message: String) : IOException(message)

/**
 * Self-contained Qero Chat client & state holder (REST + STOMP WebSocket + Student+ BFF session sync).
 */
class QeroManager(
    private val httpClient: OkHttpClient,
    private val bffApi: BffApiClient,
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
    private val networkMonitor: NetworkMonitor,
    private val onToast: (String, Boolean) -> Unit,
    private val onClearNotification: (String?) -> Unit = {},
    private val onIncomingNotification: (QeroNotification) -> Unit = {}
) {
    private val qeroHttpClient: OkHttpClient = httpClient.newBuilder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val _state = MutableStateFlow(
        QeroUiState(
            apiHost = loadSavedHost(null),
            isOffline = !networkMonitor.checkOnlineNow(),
            mutedContactIds = cz.jonas.bakaplus.notifications.QeroNotificationHelper.getMutedContactIds(settings.prefs)
        )
    )
    val state: StateFlow<QeroUiState> = _state.asStateFlow()

    private val refreshMutex = Mutex()
    private var tokenRefreshJob: Job? = null
    private var syncJob: Job? = null
    private var autoReconnectJob: Job? = null
    private var refreshJob: Job? = null
    private var offlineDebounceJob: Job? = null
    private var backgroundDisconnectJob: Job? = null
    @Volatile
    private var isAppInForeground: Boolean = true
    private var pendingOnlineSync: Boolean = false
    @Volatile
    private var lastFullSyncAtMs: Long = 0L
    private var lastAutoRegisteredFcmKey: String = ""
    private var lastMsgBackfillDone: Boolean = false
    private var lastMsgBackfillJob: Job? = null
    @Volatile
    private var skipNextWsConnectedRefresh: Boolean = false
    private var lastSyncedBackendToken: String = ""
    private var studentUserId: String? = null
    val currentStudentUserId: String? get() = studentUserId
    private var studentSessionToken: String = ""
    private var isGuestAccount: Boolean = true
    private var currentToken: String = ""

    private val lastSentTypingAt = ConcurrentHashMap<String, Long>()
    private val stopTypingJobs = ConcurrentHashMap<String, Job>()
    private val remoteTypingResetJobs = ConcurrentHashMap<String, Job>()
    private val activeTypingChats = ConcurrentHashMap.newKeySet<String>()
    private val pendingUploadJobs = ConcurrentHashMap<String, Job>()

    private val stomp = QeroStompClient(
        httpClient = httpClient,
        scope = scope,
        onStateChange = { wsState, err ->
            _state.update { cur ->
                when (wsState) {
                    QeroWsState.CONNECTED -> cur.copy(
                        wsState = wsState,
                        wsError = null,
                        isOffline = false,
                        connectionError = false
                    )
                    else -> cur.copy(wsState = wsState, wsError = err)
                }
            }
            if (wsState == QeroWsState.CONNECTED) {
                cancelAutoReconnect()
            } else if (wsState == QeroWsState.DISCONNECTED && _state.value.isAuthenticated && isAppInForeground) {
                scheduleAutoReconnect()
            }
        },
        onConnected = {
            syncStompSubscriptions()
            // Skip immediate duplicate fetch right after completeAuthSession() loaded initial data.
            val skipRefresh = skipNextWsConnectedRefresh &&
                (System.currentTimeMillis() - lastFullSyncAtMs) < 15_000L
            skipNextWsConnectedRefresh = false
            if (!skipRefresh) {
                scope.launch {
                    refreshAll()
                    _state.value.activeChatId?.let { openChat(it) }
                }
            }
        },
        onMessage = { dest, body -> handleStompMessage(dest, body) },
        onAuthError = {
            scope.launch {
                val next = refreshToken(currentToken)
                if (next != null) {
                    connectWs()
                }
            }
        },
        isOnline = { networkMonitor.checkOnlineNow() }
    )

    private fun tokenPrefKey(uid: String?) = if (!uid.isNullOrBlank()) "qero_token_$uid" else "qero_token"
    private fun hostPrefKey(uid: String?) = if (!uid.isNullOrBlank()) "qero_host_$uid" else "qero_host"
    private fun lastContactPrefKey(uid: String?) = if (!uid.isNullOrBlank()) "qero_last_contact_$uid" else "qero_last_contact"
    private fun lastMsgTsPrefKey(uid: String?) = if (!uid.isNullOrBlank()) "qero_last_msg_ts_$uid" else "qero_last_msg_ts"

    private fun loadLastMessageTsMap(uid: String?): Map<String, Long> {
        val raw = settings.prefs.getString(lastMsgTsPrefKey(uid), null)?.takeIf { it.isNotBlank() } ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = HashMap<String, Long>(obj.length())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optLong(k, 0L)
                if (k.isNotBlank() && v > 0L) map[k] = v
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun saveLastMessageTsMap(map: Map<String, Long>) {
        val key = lastMsgTsPrefKey(studentUserId)
        if (map.isEmpty()) {
            settings.prefs.edit().remove(key).apply()
            return
        }
        val obj = JSONObject()
        for ((k, v) in map) {
            if (k.isNotBlank() && v > 0L) obj.put(k, v)
        }
        settings.prefs.edit().putString(key, obj.toString()).apply()
    }

    private fun recordChatActivity(chatId: String, timestampMs: Long) {
        if (chatId.isBlank() || timestampMs <= 0L) return
        var updatedMap: Map<String, Long>? = null
        _state.update { s ->
            val prev = s.lastMessageTsByChat[chatId] ?: 0L
            if (timestampMs <= prev) return@update s
            val next = s.lastMessageTsByChat + (chatId to timestampMs)
            updatedMap = next
            s.copy(lastMessageTsByChat = next)
        }
        updatedMap?.let(::saveLastMessageTsMap)
    }

    private fun loadLastContactId(uid: String?): String? =
        settings.prefs.getString(lastContactPrefKey(uid), null)?.takeIf { it.isNotBlank() }

    private fun saveLastContactId(contactId: String?) {
        val key = lastContactPrefKey(studentUserId)
        val clean = contactId?.trim().orEmpty()
        settings.prefs.edit().apply {
            if (clean.isNotEmpty()) putString(key, clean) else remove(key)
        }.apply()
    }

    private fun loadSavedHost(uid: String?): String {
        val raw = settings.prefs.getString(hostPrefKey(uid), null)
            ?: settings.prefs.getString("qero_host", null)
        return normalizeQeroHost(raw)
    }

    fun normalizeQeroHost(raw: String?): String {
        var valStr = raw.orEmpty().trim().trimEnd('/')
        if (valStr.isBlank()) return DEFAULT_QERO_HOST
        if (valStr.endsWith("/v1")) valStr = valStr.removeSuffix("/v1").trimEnd('/')
        if (!Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(valStr)) {
            val isLocal = Regex("^(localhost|127\\.0\\.0\\.1|192\\.168\\.|10\\.)", RegexOption.IGNORE_CASE)
                .containsMatchIn(valStr)
            valStr = "${if (isLocal) "http" else "https"}://$valStr"
        }
        return valStr
    }

    fun setApiHost(nextHost: String) {
        val normalized = normalizeQeroHost(nextHost)
        settings.prefs.edit()
            .putString("qero_host", normalized)
            .apply {
                studentUserId?.takeIf { it.isNotBlank() }?.let { putString(hostPrefKey(it), normalized) }
            }
            .apply()
        _state.update { it.copy(apiHost = normalized) }
    }

    private fun canSyncWithStudentAccount(): Boolean =
        !isGuestAccount && studentSessionToken.isNotBlank() &&
            normalizeQeroHost(_state.value.apiHost) == DEFAULT_QERO_HOST

    fun syncStudentContext(
        userId: String?,
        sessionToken: String,
        isGuest: Boolean,
        deferNetwork: Boolean = false
    ) {
        val cleanUid = userId?.trim()?.takeIf { it.isNotEmpty() }
        val contextChanged = cleanUid != studentUserId || sessionToken != studentSessionToken || isGuest != isGuestAccount
        studentUserId = cleanUid
        studentSessionToken = sessionToken
        isGuestAccount = isGuest

        if (!contextChanged && (_state.value.isAuthenticated || _state.value.initializing)) {
            return
        }

        syncJob?.cancel()
        syncJob = null
        clearSessionState(clearSavedToken = false)
        val host = loadSavedHost(cleanUid)
        val savedTok = settings.prefs.getString(tokenPrefKey(cleanUid), "").orEmpty()
        currentToken = savedTok

        if (isGuest || sessionToken.isBlank()) {
            pendingOnlineSync = false
            _state.update {
                it.copy(
                    apiHost = host,
                    initializing = false,
                    sessionChecked = true,
                    authError = null,
                    captchaRequired = false,
                    hasSavedSession = false,
                    isOffline = !networkMonitor.checkOnlineNow()
                )
            }
            return
        }

        val online = networkMonitor.checkOnlineNow()
        if (!online || deferNetwork) {
            stomp.pauseForOffline()
            pendingOnlineSync = true
            _state.update {
                it.copy(
                    apiHost = host,
                    initializing = false,
                    sessionChecked = true,
                    authError = null,
                    captchaRequired = false,
                    isOffline = !online,
                    connectionError = online && deferNetwork,
                    hasSavedSession = savedTok.isNotBlank() || canSyncWithStudentAccount()
                )
            }
            scheduleAutoReconnect()
            return
        }

        pendingOnlineSync = false
        _state.update {
            it.copy(
                apiHost = host,
                initializing = true,
                sessionChecked = false,
                authError = null,
                captchaRequired = false,
                isOffline = false,
                connectionError = false,
                hasSavedSession = savedTok.isNotBlank() || canSyncWithStudentAccount()
            )
        }

        syncJob = scope.launch {
            if (canSyncWithStudentAccount()) {
                val linkedRes = runCatching {
                    bffApi.get(
                        "/api/qero/session",
                        QeroStudentSessionResponse.serializer(),
                        token = sessionToken,
                        callTimeoutSeconds = 8L
                    )
                }
                val linkedErr = linkedRes.exceptionOrNull()
                if (linkedErr != null) {
                    val stillOnline = networkMonitor.checkOnlineNow()
                    pendingOnlineSync = true
                    _state.update {
                        it.copy(
                            initializing = false,
                            isOffline = !stillOnline,
                            connectionError = stillOnline,
                            hasSavedSession = true,
                            authError = linkedErr.message ?: "Nepodařilo se načíst propojený účet Qero."
                        )
                    }
                    scheduleAutoReconnect()
                    return@launch
                }
                val linked = linkedRes.getOrNull()
                if (linked != null) {
                    if (linked.linked && !linked.token.isNullOrBlank()) {
                        linked.apiHost?.let { setApiHost(it) }
                        saveToken(linked.token)
                        lastSyncedBackendToken = linked.token
                        _state.update { it.copy(accountLinked = true, hasSavedSession = true) }
                    } else if (linked.expired) {
                        saveToken("")
                        _state.update {
                            it.copy(
                                initializing = false,
                                sessionChecked = true,
                                accountLinked = false,
                                connectionError = false,
                                hasSavedSession = false,
                                authError = linked.message ?: "Přihlášení v Qero vypršelo, přihlas se prosím znovu."
                            )
                        }
                        return@launch
                    } else if (currentToken.isBlank() || !hasJwtSessionId(currentToken)) {
                        saveToken("")
                        _state.update { it.copy(initializing = false, sessionChecked = true, connectionError = false, hasSavedSession = false) }
                        return@launch
                    }
                }
            }

            if (currentToken.isBlank()) {
                _state.update { it.copy(initializing = false, sessionChecked = true, connectionError = false, hasSavedSession = false) }
                return@launch
            }
            restoreSession()
        }
    }

    private fun scheduleAutoReconnect() {
        if (!isAppInForeground) return
        if (autoReconnectJob?.isActive == true) return
        autoReconnectJob = scope.launch {
            val backoffs = longArrayOf(5_000L, 10_000L, 20_000L, 30_000L)
            var attempt = 0
            while (true) {
                val delayMs = backoffs[attempt.coerceAtMost(backoffs.lastIndex)]
                attempt++
                delay(delayMs)

                val s = _state.value
                val needsUnauthReconnect = !s.isAuthenticated &&
                    (pendingOnlineSync || s.connectionError || s.isOffline) &&
                    (s.hasSavedSession || currentToken.isNotBlank() || canSyncWithStudentAccount())
                val needsWsReconnect = s.isAuthenticated &&
                    (s.isOffline || s.wsState == QeroWsState.DISCONNECTED)

                if (!needsUnauthReconnect && !needsWsReconnect) {
                    break
                }

                if (!networkMonitor.checkOnlineNow()) {
                    continue
                }

                if (needsUnauthReconnect) {
                    if (!s.initializing) {
                        if (canSyncWithStudentAccount()) {
                            pendingOnlineSync = false
                            syncStudentContext(studentUserId, studentSessionToken, isGuestAccount, deferNetwork = false)
                        } else if (currentToken.isNotBlank()) {
                            _state.update { it.copy(initializing = true, isOffline = false, connectionError = false) }
                            restoreSession()
                        }
                    }
                } else if (needsWsReconnect) {
                    _state.update { it.copy(isOffline = false) }
                    stomp.resumeIfOnline()
                    if (_state.value.wsState == QeroWsState.DISCONNECTED) {
                        connectWs()
                    }
                }
            }
        }
    }

    private fun cancelAutoReconnect() {
        autoReconnectJob?.cancel()
        autoReconnectJob = null
    }

    fun onAppBackgrounded() {
        isAppInForeground = false
        cz.jonas.bakaplus.notifications.QeroNotificationHelper.isAppInForeground = false
        backgroundDisconnectJob?.cancel()
        backgroundDisconnectJob = null
        cancelAutoReconnect()
        // Disconnect immediately so the server stops routing only via WebSocket and sends FCM pushes right away
        stomp.disconnect()
    }

    fun onAppResumed() {
        isAppInForeground = true
        cz.jonas.bakaplus.notifications.QeroNotificationHelper.isAppInForeground = true
        backgroundDisconnectJob?.cancel()
        backgroundDisconnectJob = null
        val online = networkMonitor.checkOnlineNow()
        if (!online) {
            // Re-check after a short grace window instead of flashing fake offline during Doze/resume wake-up.
            offlineDebounceJob?.cancel()
            offlineDebounceJob = scope.launch {
                delay(1800L)
                if (networkMonitor.checkOnlineNow()) {
                    _state.update { it.copy(isOffline = false) }
                    if (isAppInForeground) {
                        if (_state.value.isAuthenticated && currentToken.isNotBlank()) {
                            stomp.resumeIfOnline()
                            if (_state.value.wsState == QeroWsState.DISCONNECTED) connectWs()
                        } else {
                            retryIfPending()
                        }
                    }
                } else {
                    _state.update { it.copy(isOffline = true) }
                    scheduleAutoReconnect()
                }
            }
            return
        }
        offlineDebounceJob?.cancel()
        offlineDebounceJob = null
        if (_state.value.isOffline) {
            _state.update { it.copy(isOffline = false) }
        }
        cancelAutoReconnect()
        if (_state.value.isAuthenticated && currentToken.isNotBlank()) {
            when (_state.value.wsState) {
                QeroWsState.CONNECTED -> stomp.reconnectNow()
                QeroWsState.CONNECTING -> Unit
                QeroWsState.DISCONNECTED, QeroWsState.RECONNECTING -> connectWs()
            }
        } else {
            retryIfPending()
        }
    }

    fun retryIfPending() {
        if (!_state.value.isAuthenticated &&
            !_state.value.initializing &&
            (pendingOnlineSync || _state.value.connectionError) &&
            networkMonitor.checkOnlineNow() &&
            !isGuestAccount &&
            studentSessionToken.isNotBlank()
        ) {
            pendingOnlineSync = false
            syncStudentContext(studentUserId, studentSessionToken, isGuestAccount, deferNetwork = false)
        }
    }

    fun onNetworkChanged(online: Boolean) {
        if (!online) {
            // Debounce brief connectivity flickers on wake-up / Wi-Fi↔mobile handoff before tearing down WS.
            offlineDebounceJob?.cancel()
            offlineDebounceJob = scope.launch {
                delay(1500L)
                if (networkMonitor.checkOnlineNow()) return@launch
                _state.update { it.copy(isOffline = true) }
                syncJob?.cancel()
                syncJob = null
                tokenRefreshJob?.cancel()
                tokenRefreshJob = null
                stomp.pauseForOffline()
                _state.update { it.copy(initializing = false, refreshing = false) }
                if (_state.value.hasSavedSession || currentToken.isNotBlank() || canSyncWithStudentAccount()) {
                    scheduleAutoReconnect()
                }
            }
            return
        }
        offlineDebounceJob?.cancel()
        offlineDebounceJob = null
        _state.update { it.copy(isOffline = false) }
        if (_state.value.isAuthenticated) {
            if (isAppInForeground) {
                stomp.resumeIfOnline()
                if (_state.value.wsState == QeroWsState.DISCONNECTED) {
                    connectWs()
                }
            }
        } else {
            if (pendingOnlineSync || _state.value.connectionError) {
                retryIfPending()
            } else if (currentToken.isNotBlank() && !isGuestAccount && studentSessionToken.isNotBlank() && !_state.value.initializing) {
                syncStudentContext(studentUserId, studentSessionToken, isGuestAccount, deferNetwork = false)
            }
        }
    }

    fun clearAllOnStudentLogout() {
        cancelAutoReconnect()
        syncJob?.cancel()
        syncJob = null
        pendingOnlineSync = false
        studentUserId = null
        studentSessionToken = ""
        isGuestAccount = true
        clearSessionState(clearSavedToken = false)
    }

    fun retryConnection() {
        scope.launch {
            _state.update { it.copy(isOffline = false, connectionError = false, authError = null) }
            if (_state.value.isAuthenticated) {
                refreshAll()
                connectWs()
            } else if (!isGuestAccount && studentSessionToken.isNotBlank()) {
                pendingOnlineSync = false
                syncStudentContext(studentUserId, studentSessionToken, isGuestAccount, deferNetwork = false)
            } else if (currentToken.isNotBlank()) {
                _state.update { it.copy(initializing = true) }
                restoreSession()
            } else {
                val online = networkMonitor.checkOnlineNow()
                _state.update {
                    it.copy(
                        isOffline = !online,
                        connectionError = false,
                        initializing = false,
                        sessionChecked = online,
                        authError = if (!online) "Jsi offline — zkontroluj připojení k internetu." else null
                    )
                }
            }
            if (!_state.value.isAuthenticated && (_state.value.isOffline || _state.value.connectionError)) {
                scheduleAutoReconnect()
            }
        }
    }

    private suspend fun restoreSession(): Boolean {
        if (currentToken.isBlank()) {
            _state.update { it.copy(initializing = false, sessionChecked = true, connectionError = false) }
            return false
        }
        val expMs = getJwtExpMs(currentToken)
        if (expMs != null && expMs - System.currentTimeMillis() <= 60_000L) {
            val refreshed = refreshToken(currentToken)
            if (refreshed == null) {
                val stillOnline = networkMonitor.checkOnlineNow()
                val hasTok = currentToken.isNotBlank()
                if (hasTok) pendingOnlineSync = true
                _state.update {
                    it.copy(
                        initializing = false,
                        sessionChecked = !hasTok,
                        isOffline = !stillOnline && hasTok,
                        connectionError = stillOnline && hasTok,
                        hasSavedSession = hasTok,
                        authError = if (hasTok) "Chat je dočasně nedostupný." else it.authError
                    )
                }
                return false
            }
        }

        return try {
            val wrapper = request("/users/me", QeroUserWrapper.serializer())
            val user = wrapper.user ?: throw QeroApiError(500, "Neplatná odpověď serveru.")
            completeAuthSession(currentToken, user)
            true
        } catch (err: QeroApiError) {
            if (err.status == 401) {
                handleUnauthorized(null)
            } else {
                val stillOnline = networkMonitor.checkOnlineNow()
                pendingOnlineSync = true
                _state.update {
                    it.copy(
                        isOffline = !stillOnline,
                        connectionError = stillOnline,
                        hasSavedSession = true,
                        authError = err.message
                    )
                }
            }
            false
        } catch (e: Exception) {
            val stillOnline = networkMonitor.checkOnlineNow()
            pendingOnlineSync = true
            _state.update {
                it.copy(
                    isOffline = !stillOnline,
                    connectionError = stillOnline,
                    hasSavedSession = true,
                    authError = e.message ?: "Nepodařilo se připojit k chatu."
                )
            }
            scheduleAutoReconnect()
            false
        } finally {
            _state.update { it.copy(initializing = false) }
        }
    }

    fun loginWithPassword(email: String, password: String, captchaToken: String = "", remember: Boolean = true) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || password.isBlank()) {
            _state.update { it.copy(authError = "Vyplň e-mail a heslo.") }
            return
        }
        scope.launch {
            _state.update { it.copy(authLoading = true, authError = null) }
            try {
                val payload = JSONObject()
                    .put("email", cleanEmail)
                    .put("password", password)
                    .put("remember", remember)
                    .apply {
                        if (captchaToken.isNotBlank()) put("captchaToken", captchaToken.trim())
                    }
                    .toString()
                val res = request("/auth/login", QeroAuthResponse.serializer(), method = "POST", bodyJson = payload, auth = false)
                val user = res.user ?: throw QeroApiError(500, "Chybí profil uživatele.")
                completeAuthSession(res.token, user)
                onToast("Přihlášeno do Qero chatu.", false)
            } catch (e: Exception) {
                val msg = e.message ?: "Přihlášení se nezdařilo."
                val needCaptcha = msg.contains("robot", true) || msg.contains("captcha", true) || msg.contains("turnstile", true)
                _state.update { it.copy(authError = msg, captchaRequired = needCaptcha) }
            } finally {
                _state.update { it.copy(authLoading = false) }
            }
        }
    }

    fun register(
        name: String,
        email: String,
        password: String,
        agreeTerms: Boolean,
        ageConfirmed: Boolean,
        captchaToken: String = ""
    ) {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        val pwErr = validateQeroPassword(password)
        val validationErr = when {
            cleanName.length !in 3..20 -> "Jméno musí mít 3 až 20 znaků."
            cleanEmail.isBlank() -> "Vyplň platný e-mail."
            pwErr != null -> pwErr
            !agreeTerms || !ageConfirmed -> "Pro registraci potvrď podmínky používání i věkovou hranici."
            else -> null
        }
        if (validationErr != null) {
            _state.update { it.copy(authError = validationErr) }
            return
        }

        scope.launch {
            _state.update { it.copy(authLoading = true, authError = null) }
            try {
                val payload = JSONObject()
                    .put("name", cleanName)
                    .put("email", cleanEmail)
                    .put("password", password)
                    .put("agreeTerms", true)
                    .put("ageConfirmed", true)
                    .put("agreeNews", false)
                    .put("remember", true)
                    .put("termsVersion", QERO_TERMS_VERSION)
                    .apply {
                        if (captchaToken.isNotBlank()) put("captchaToken", captchaToken.trim())
                    }
                    .toString()
                val res = request("/auth/register", QeroAuthResponse.serializer(), method = "POST", bodyJson = payload, auth = false)
                val user = res.user ?: throw QeroApiError(500, "Chybí profil uživatele.")
                completeAuthSession(res.token, user)
                onToast("Účet v Qero vytvořen!", false)
            } catch (e: Exception) {
                val msg = e.message ?: "Registrace se nezdařila."
                val needCaptcha = msg.contains("robot", true) || msg.contains("captcha", true) || msg.contains("turnstile", true)
                _state.update { it.copy(authError = msg, captchaRequired = needCaptcha) }
            } finally {
                _state.update { it.copy(authLoading = false) }
            }
        }
    }

    fun loginWithToken(rawToken: String) {
        val clean = rawToken.trim().replace(Regex("^Bearer\\s+", RegexOption.IGNORE_CASE), "")
        if (clean.isBlank()) {
            _state.update { it.copy(authError = "Vlož platný JWT token.") }
            return
        }
        scope.launch {
            _state.update { it.copy(authLoading = true, authError = null) }
            try {
                val wrapper = request("/users/me", QeroUserWrapper.serializer(), tokenOverride = clean)
                val user = wrapper.user ?: throw QeroApiError(401, "Neplatný JWT token.")
                completeAuthSession(clean, user)
                onToast("Qero token ověřen a chat připojen.", false)
            } catch (e: Exception) {
                _state.update { it.copy(authError = e.message ?: "Neplatný JWT token.") }
            } finally {
                _state.update { it.copy(authLoading = false) }
            }
        }
    }

    fun forgotPassword(email: String, captchaToken: String = "", onDone: (Boolean, String) -> Unit) {
        val clean = email.trim().lowercase()
        if (clean.isBlank()) {
            onDone(false, "Zadej e-mail.")
            return
        }
        scope.launch {
            try {
                val body = JSONObject().put("email", clean).apply {
                    if (captchaToken.isNotBlank()) put("captchaToken", captchaToken.trim())
                }.toString()
                val res = request(
                    "/auth/forgot-password",
                    JsonObject.serializer(),
                    method = "POST",
                    bodyJson = body,
                    auth = false
                )
                val msg = res["message"]?.jsonPrimitive?.content ?: "Pokud účet existuje, e-mail s pokyny byl odeslán."
                onDone(true, msg)
            } catch (e: Exception) {
                onDone(false, e.message ?: "Odeslání selhalo.")
            }
        }
    }

    fun resetPassword(token: String, newPassword: String, onDone: (Boolean, String) -> Unit) {
        val pwErr = validateQeroPassword(newPassword)
        if (token.isBlank() || pwErr != null) {
            onDone(false, pwErr ?: "Vyplň token z e-mailu.")
            return
        }
        scope.launch {
            try {
                val body = JSONObject().put("token", token.trim()).put("newPassword", newPassword).toString()
                val res = request("/auth/reset-password", JsonObject.serializer(), method = "POST", bodyJson = body, auth = false)
                val msg = res["message"]?.jsonPrimitive?.content ?: "Reset hesla proběhl úspěšně."
                onDone(true, msg)
            } catch (e: Exception) {
                onDone(false, e.message ?: "Reset hesla selhal.")
            }
        }
    }

    fun logout() {
        cancelAutoReconnect()
        onClearNotification(null)
        val tok = currentToken
        val fcmOnLogout = settings.fcmToken
        val wasLinked = _state.value.accountLinked && canSyncWithStudentAccount()
        clearSessionState(clearSavedToken = true, sessionChecked = true)
        _state.update { it.copy(accountLinked = false, authError = null, captchaRequired = false) }

        scope.launch {
            if (tok.isNotBlank() && fcmOnLogout.isNotBlank()) {
                val encTok = runCatching { URLEncoder.encode(fcmOnLogout, "UTF-8") }.getOrDefault("")
                if (encTok.isNotBlank()) {
                    runCatching {
                        requestUnit("/notifications/devices?token=$encTok", method = "DELETE", tokenOverride = tok, skipAuthRefresh = true)
                    }
                }
            }
            if (wasLinked) {
                runCatching {
                    bffApi.delete(
                        "/api/qero/session",
                        token = studentSessionToken,
                        payloadJson = JSONObject().put("revokeRemote", true).toString()
                    )
                }
                onToast("Qero účet odpojen ze Student+.", false)
            } else {
                if (tok.isNotBlank()) {
                    runCatching {
                        requestUnit("/auth/logout", method = "POST", tokenOverride = tok, skipAuthRefresh = true)
                    }
                }
                onToast("Odhlášeno z Qero chatu.", false)
            }
        }
    }

    fun refreshAll(showFeedback: Boolean = false) {
        if (currentToken.isBlank()) return
        if (!networkMonitor.checkOnlineNow()) {
            _state.update { it.copy(isOffline = true, refreshing = false) }
            if (showFeedback) onToast("Jsi offline", true)
            return
        }
        if (refreshJob?.isActive == true) return
        refreshJob = scope.launch {
            _state.update { it.copy(refreshing = true) }
            var allOk = false
            try {
                coroutineScope {
                    val fJob = async { runCatching { fetchFriends() }.isSuccess }
                    val cJob = async { runCatching { fetchChats() }.isSuccess }
                    val rJob = async { runCatching { fetchRequests() }.isSuccess }
                    val nJob = async { fetchNotificationsSilent() }
                    allOk = fJob.await() && cJob.await() && rJob.await()
                    nJob.await()
                }
                if (allOk) lastFullSyncAtMs = System.currentTimeMillis()
                syncStompSubscriptions()
                autoRegisterPushDeviceIfNeeded()
            } finally {
                _state.update { it.copy(refreshing = false) }
            }
            if (showFeedback) {
                onToast(if (allOk) "Chat aktualizován" else "Aktualizace chatu selhala", !allOk)
            }
        }
    }

    fun selectContact(contactId: String) {
        saveLastContactId(contactId)
        _state.update { it.copy(selectedContactId = contactId, showFriendsPanel = false) }
    }

    fun setShowFriendsPanel(show: Boolean) {
        _state.update { it.copy(showFriendsPanel = show) }
    }

    fun openChat(chatId: String) {
        onClearNotification(chatId)
        markLocalChatNotificationsRead(chatId)
        val prev = _state.value.activeChatId
        if (prev != null && prev != chatId) {
            stopTypingImmediately(prev)
        }
        val targetChat = _state.value.chats.firstOrNull { it.id == chatId }
        targetChat?.contactId?.takeIf { it.isNotBlank() }?.let { saveLastContactId(it) }
        _state.update { s ->
            s.copy(
                activeChatId = chatId,
                selectedContactId = targetChat?.contactId ?: s.selectedContactId,
                showFriendsPanel = false,
                loadingMessagesByChat = s.loadingMessagesByChat + (chatId to true)
            )
        }
        scope.launch {
            try {
                val page = request("/conversations/$chatId/messages?limit=40", QeroMessagesPage.serializer())
                _state.update { s ->
                    val existing = s.messagesByChat[chatId].orEmpty()
                    val merged = mergeDedupeMessages(existing, page.messages)
                    val latestTs = merged.lastOrNull()?.createdAt?.let(::parseQeroTimestampMs) ?: 0L
                    val nextTsMap = if (latestTs > (s.lastMessageTsByChat[chatId] ?: 0L)) {
                        s.lastMessageTsByChat + (chatId to latestTs)
                    } else s.lastMessageTsByChat
                    s.copy(
                        messagesByChat = s.messagesByChat + (chatId to merged),
                        lastMessageTsByChat = nextTsMap,
                        hasMoreByChat = s.hasMoreByChat + (chatId to page.hasMore)
                    )
                }
                saveLastMessageTsMap(_state.value.lastMessageTsByChat)
                markChatRead(chatId)
            } catch (e: Exception) {
                onToast(e.message ?: "Nepodařilo se načíst zprávy.", true)
            } finally {
                _state.update { s ->
                    s.copy(loadingMessagesByChat = s.loadingMessagesByChat + (chatId to false))
                }
            }
        }
    }

    fun closeChat() {
        _state.value.activeChatId?.let { stopTypingImmediately(it) }
        _state.update { it.copy(activeChatId = null) }
    }

    fun loadOlderMessages(chatId: String) {
        scope.launch {
            loadOlderMessagesPage(chatId, showErrorToast = true)
        }
    }

    /**
     * Loads a single older page of messages and merges it into state.
     * Returns true if the request succeeded and added progress (or more pages remain).
     */
    suspend fun loadOlderMessagesPage(chatId: String, showErrorToast: Boolean = false): Boolean {
        val s = _state.value
        if (s.hasMoreByChat[chatId] != true) return false
        if (s.loadingOlderByChat[chatId] == true) {
            // Wait briefly for the in-flight page load to complete instead of giving up
            var waited = 0
            while (_state.value.loadingOlderByChat[chatId] == true && waited < 40) {
                delay(100L)
                waited++
            }
            return true
        }
        val oldest = s.messagesByChat[chatId]?.firstOrNull() ?: return false
        _state.update { it.copy(loadingOlderByChat = it.loadingOlderByChat + (chatId to true)) }
        return try {
            val encodedBefore = URLEncoder.encode(oldest.createdAt, "UTF-8")
            val page = request("/conversations/$chatId/messages?limit=40&before=$encodedBefore", QeroMessagesPage.serializer())
            val prevCount = _state.value.messagesByChat[chatId]?.size ?: 0
            _state.update { cur ->
                val currentMsgs = cur.messagesByChat[chatId].orEmpty()
                cur.copy(
                    messagesByChat = cur.messagesByChat + (chatId to mergeDedupeMessages(page.messages, currentMsgs)),
                    hasMoreByChat = cur.hasMoreByChat + (chatId to page.hasMore)
                )
            }
            val newCount = _state.value.messagesByChat[chatId]?.size ?: 0
            page.hasMore || newCount > prevCount
        } catch (e: Exception) {
            if (showErrorToast) {
                onToast(e.message ?: "Nepodařilo se načíst starší zprávy.", true)
            }
            false
        } finally {
            _state.update { it.copy(loadingOlderByChat = it.loadingOlderByChat + (chatId to false)) }
        }
    }

    suspend fun loadInitialMessagesIfMissing(chatId: String): Boolean {
        val existing = _state.value.messagesByChat[chatId]
        if (!existing.isNullOrEmpty()) return false
        return try {
            val page = request("/conversations/$chatId/messages?limit=30", QeroMessagesPage.serializer())
            _state.update { cur ->
                val curMsgs = cur.messagesByChat[chatId].orEmpty()
                cur.copy(
                    messagesByChat = cur.messagesByChat + (chatId to mergeDedupeMessages(page.messages, curMsgs)),
                    hasMoreByChat = cur.hasMoreByChat + (chatId to page.hasMore)
                )
            }
            page.messages.isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    fun getCurrentAuthToken(): String = currentToken

    fun resolveAttachmentUrl(attachment: QeroAttachment): String =
        resolveRelativeHostUrl(attachment.url)

    fun resolveAttachmentThumbnailUrl(attachment: QeroAttachment): String {
        val thumb = attachment.thumbnailUrl?.trim().orEmpty()
        return if (thumb.isNotEmpty()) resolveRelativeHostUrl(thumb) else resolveAttachmentUrl(attachment)
    }

    private fun resolveRelativeHostUrl(rawInput: String): String {
        val raw = rawInput.trim()
        if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
            return raw
        }
        val host = normalizeQeroHost(_state.value.apiHost)
        val path = if (raw.startsWith("/")) raw else "/$raw"
        return "$host$path"
    }

    fun sendMessage(
        chatId: String,
        text: String,
        replyToId: String? = null,
        replyPreview: QeroMessage? = null,
        attachmentIds: List<String> = emptyList(),
        attachmentsPreview: List<QeroAttachment> = emptyList(),
        onSent: () -> Unit = {},
        onFailed: (String) -> Unit = {}
    ) {
        val trimmed = text.trim()
        val cleanAttIds = attachmentIds.filter { it.isNotBlank() }.distinct()
        if ((trimmed.isEmpty() && cleanAttIds.isEmpty()) || trimmed.length > 1000) return
        stopTypingImmediately(chatId)
        val myId = _state.value.user?.id.orEmpty()
        val tempId = "pending-${System.nanoTime()}"
        val optimistic = QeroMessage(
            id = tempId,
            replyTo = replyPreview?.let {
                QeroReply(id = it.id, authorId = it.authorId, text = it.text.take(200), edited = it.edited)
            },
            authorId = myId,
            text = trimmed,
            createdAt = java.time.Instant.now().toString(),
            edited = false,
            attachments = attachmentsPreview
        )
        // Optimistically insert so the bubble animates in instantly with zero network lag
        val optimisticTs = parseQeroTimestampMs(optimistic.createdAt).takeIf { it > 0L } ?: System.currentTimeMillis()
        _state.update { s ->
            val cur = s.messagesByChat[chatId].orEmpty()
            val nextTsMap = if (optimisticTs > (s.lastMessageTsByChat[chatId] ?: 0L)) {
                s.lastMessageTsByChat + (chatId to optimisticTs)
            } else s.lastMessageTsByChat
            s.copy(
                sendingMessage = true,
                messagesByChat = s.messagesByChat + (chatId to cur + optimistic),
                lastMessageTsByChat = nextTsMap
            )
        }
        saveLastMessageTsMap(_state.value.lastMessageTsByChat)

        scope.launch {
            try {
                val body = JSONObject().apply {
                    put("text", trimmed)
                    if (!replyToId.isNullOrBlank()) put("replyToId", replyToId)
                    if (cleanAttIds.isNotEmpty()) {
                        val arr = org.json.JSONArray()
                        cleanAttIds.forEach { arr.put(it) }
                        put("attachmentIds", arr)
                    }
                }.toString()
                val msg = request("/conversations/$chatId/messages", QeroMessage.serializer(), method = "POST", bodyJson = body)
                val confirmedTs = parseQeroTimestampMs(msg.createdAt)
                _state.update { s ->
                    val withoutTemp = s.messagesByChat[chatId].orEmpty().filterNot { it.id == tempId }
                    val nextTsMap = if (confirmedTs > (s.lastMessageTsByChat[chatId] ?: 0L)) {
                        s.lastMessageTsByChat + (chatId to confirmedTs)
                    } else s.lastMessageTsByChat
                    val remainingPending = s.pendingAttachmentsByChat[chatId].orEmpty()
                        .filterNot { it.uploaded?.id in cleanAttIds }
                    s.copy(
                        messagesByChat = s.messagesByChat + (chatId to mergeDedupeMessages(withoutTemp, listOf(msg))),
                        lastMessageTsByChat = nextTsMap,
                        pendingAttachmentsByChat = s.pendingAttachmentsByChat + (chatId to remainingPending)
                    )
                }
                saveLastMessageTsMap(_state.value.lastMessageTsByChat)
                onSent()
            } catch (e: Exception) {
                _state.update { s ->
                    val withoutTemp = s.messagesByChat[chatId].orEmpty().filterNot { it.id == tempId }
                    s.copy(messagesByChat = s.messagesByChat + (chatId to withoutTemp))
                }
                onToast(e.message ?: "Zprávu se nepodařilo odeslat.", true)
                onFailed(trimmed)
            } finally {
                _state.update { it.copy(sendingMessage = false) }
            }
        }
    }

    fun editMessage(chatId: String, messageId: String, newText: String, onDone: (Boolean) -> Unit = {}) {
        val trimmed = newText.trim()
        if (trimmed.isEmpty() || trimmed.length > 1000) {
            onDone(false)
            return
        }
        scope.launch {
            try {
                val body = JSONObject().put("text", trimmed).toString()
                val updated = request("/conversations/$chatId/messages/$messageId", QeroMessage.serializer(), method = "PATCH", bodyJson = body)
                applyMessageEdited(chatId, messageId, updated.text.ifBlank { trimmed })
                onDone(true)
            } catch (e: Exception) {
                onToast(e.message ?: "Úprava zprávy se nezdařila.", true)
                onDone(false)
            }
        }
    }

    fun deleteMessage(chatId: String, messageId: String) {
        scope.launch {
            try {
                requestUnit("/conversations/$chatId/messages/$messageId", method = "DELETE")
                applyMessageDeleted(chatId, messageId)
            } catch (e: Exception) {
                onToast(e.message ?: "Smazání zprávy se nezdařilo.", true)
            }
        }
    }

    fun sendFriendRequest(code: String, onDone: (Boolean) -> Unit = {}) {
        val clean = code.trim()
        if (clean.isBlank()) return
        scope.launch {
            try {
                val req = request(
                    "/friends/requests",
                    QeroFriendRequest.serializer(),
                    method = "POST",
                    bodyJson = JSONObject().put("code", clean).toString()
                )
                _state.update { s ->
                    s.copy(outgoingRequests = listOf(req) + s.outgoingRequests.filter { it.id != req.id })
                }
                onToast("Žádost o přátelství odeslána.", false)
                onDone(true)
            } catch (e: Exception) {
                onToast(e.message ?: "Žádost se nepodařilo odeslat.", true)
                onDone(false)
            }
        }
    }

    fun sendFriendRequestByContactId(contactId: String, onDone: (ok: Boolean, needsCodeFallback: Boolean) -> Unit = { _, _ -> }) {
        val clean = contactId.trim()
        if (clean.isBlank()) return
        scope.launch {
            try {
                val req = request(
                    "/friends/requests",
                    QeroFriendRequest.serializer(),
                    method = "POST",
                    bodyJson = JSONObject().put("contactId", clean).toString()
                )
                _state.update { s ->
                    s.copy(outgoingRequests = listOf(req) + s.outgoingRequests.filter { it.id != req.id })
                }
                onToast("Žádost o přátelství odeslána.", false)
                onDone(true, false)
            } catch (e: Exception) {
                val msg = e.message.orEmpty()
                val olderServerNeedsCode = msg.contains("kód", ignoreCase = true) ||
                    msg.contains("code", ignoreCase = true) ||
                    msg.contains("blank", ignoreCase = true) ||
                    msg.contains("must not", ignoreCase = true)
                if (!olderServerNeedsCode) {
                    onToast(msg.ifBlank { "Žádost se nepodařilo odeslat." }, true)
                }
                onDone(false, olderServerNeedsCode)
            }
        }
    }

    fun respondFriendRequest(requestId: Long, accept: Boolean) {
        scope.launch {
            try {
                requestUnit(
                    "/friends/requests/$requestId/respond",
                    method = "POST",
                    bodyJson = JSONObject().put("accept", accept).toString()
                )
                _state.update { s ->
                    s.copy(incomingRequests = s.incomingRequests.filterNot { it.id == requestId })
                }
                if (accept) {
                    refreshAll()
                    onToast("Přítel přidán!", false)
                } else {
                    onToast("Žádost odmítnuta.", false)
                }
            } catch (e: Exception) {
                onToast(e.message ?: "Nepodařilo se zpracovat žádost.", true)
            }
        }
    }

    fun cancelFriendRequest(requestId: Long) {
        scope.launch {
            try {
                requestUnit("/friends/requests/$requestId", method = "DELETE")
                _state.update { s ->
                    s.copy(
                        incomingRequests = s.incomingRequests.filterNot { it.id == requestId },
                        outgoingRequests = s.outgoingRequests.filterNot { it.id == requestId }
                    )
                }
                onToast("Žádost zrušena.", false)
            } catch (e: Exception) {
                onToast(e.message ?: "Nepodařilo se zrušit žádost.", true)
            }
        }
    }

    fun removeFriend(contactId: String) {
        scope.launch {
            try {
                requestUnit("/friends/$contactId", method = "DELETE")
                fetchFriends()
                onToast("Kontakt odebrán z přátel.", false)
            } catch (e: Exception) {
                onToast(e.message ?: "Odebrání přítele se nezdařilo.", true)
            }
        }
    }

    fun setContactBlocked(contactId: String, blocked: Boolean) {
        scope.launch {
            try {
                val path = if (blocked) "/users/$contactId/block" else "/users/$contactId/unblock"
                requestUnit(path, method = "POST")
                fetchFriends()
                onToast(if (blocked) "Uživatel zablokován." else "Uživatel odblokován.", false)
            } catch (e: Exception) {
                onToast(e.message ?: "Změna blokace se nezdařila.", true)
            }
        }
    }

    fun createChat(contactId: String, name: String, icon: String?, onDone: (Boolean) -> Unit = {}) {
        val cleanName = name.trim().take(40)
        if (cleanName.isBlank()) return
        scope.launch {
            try {
                val body = JSONObject()
                    .put("contactId", contactId)
                    .put("name", cleanName)
                    .put("icon", icon?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
                    .toString()
                requestUnit("/chats", method = "POST", bodyJson = body)
                val list = fetchChats()
                val created = list.firstOrNull { it.contactId == contactId && !it.global && it.name.equals(cleanName, true) }
                if (created != null) {
                    openChat(created.id)
                }
                syncStompSubscriptions()
                onToast("Kanál vytvořen.", false)
                onDone(true)
            } catch (e: Exception) {
                onToast(e.message ?: "Vytvoření kanálu selhalo.", true)
                onDone(false)
            }
        }
    }

    fun updateChat(chatId: String, name: String, icon: String?, onDone: (Boolean) -> Unit = {}) {
        val cleanName = name.trim().take(40)
        if (cleanName.isBlank()) return
        scope.launch {
            try {
                val body = JSONObject()
                    .put("name", cleanName)
                    .put("icon", icon?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
                    .toString()
                requestUnit("/chats/$chatId", method = "PATCH", bodyJson = body)
                fetchChats()
                onToast("Kanál upraven.", false)
                onDone(true)
            } catch (e: Exception) {
                onToast(e.message ?: "Úprava kanálu selhala.", true)
                onDone(false)
            }
        }
    }

    fun deleteChat(chatId: String, onDone: () -> Unit = {}) {
        scope.launch {
            try {
                requestUnit("/chats/$chatId", method = "DELETE")
                _state.update { s ->
                    s.copy(
                        activeChatId = if (s.activeChatId == chatId) null else s.activeChatId,
                        messagesByChat = s.messagesByChat - chatId
                    )
                }
                fetchChats()
                syncStompSubscriptions()
                onToast("Kanál smazán.", false)
                onDone()
            } catch (e: Exception) {
                onToast(e.message ?: "Smazání kanálu selhalo.", true)
            }
        }
    }

    fun updateProfile(
        name: String,
        status: QeroStatus,
        statusText: String?,
        avatarUrl: String? = _state.value.user?.avatarUrl,
        bannerUrl: String? = _state.value.user?.bannerUrl,
        onDone: (Boolean) -> Unit = {}
    ) {
        val clean = name.trim()
        if (clean.length !in 3..20) {
            onToast("Jméno musí mít 3 až 20 znaků.", true)
            onDone(false)
            return
        }
        scope.launch {
            try {
                val body = JSONObject()
                    .put("name", clean)
                    .put("status", status.name)
                    .put("statusText", statusText?.trim()?.takeIf { it.isNotEmpty() } ?: "")
                    .put("avatarUrl", avatarUrl ?: JSONObject.NULL)
                    .put("bannerUrl", bannerUrl ?: JSONObject.NULL)
                    .toString()
                val res = request("/users/me", QeroUserWrapper.serializer(), method = "PATCH", bodyJson = body)
                res.user?.let { u -> _state.update { it.copy(user = u) } }
                onToast("Qero profil uložen.", false)
                onDone(true)
            } catch (e: Exception) {
                onToast(e.message ?: "Uložení profilu selhalo.", true)
                onDone(false)
            }
        }
    }

    fun uploadAttachment(
        chatId: String,
        context: Context,
        uri: Uri,
        originalQuality: Boolean = false
    ) {
        val tok = currentToken
        if (tok.isBlank()) {
            onToast("Nejsi přihlášen k Qero.", true)
            return
        }
        val existingCount = _state.value.pendingAttachmentsByChat[chatId].orEmpty().count { it.error == null }
        if (existingCount >= 5) {
            onToast("K jedné zprávě můžeš přiložit nejvýše 5 souborů.", true)
            return
        }
        if (!networkMonitor.checkOnlineNow()) {
            _state.update { it.copy(isOffline = true) }
            onToast("Jsi offline — soubor nelze nahrát.", true)
            return
        }

        val (initialName, initialMime) = runCatching { QeroAttachmentCompressor.peekMeta(context, uri) }
            .getOrDefault("Zpracovávám…" to "application/octet-stream")
        val localId = "att-${System.nanoTime()}"
        val placeholder = QeroPendingAttachment(
            localId = localId,
            fileName = initialName,
            contentType = initialMime,
            sizeBytes = 0L,
            originalQuality = originalQuality,
            localUri = uri.toString(),
            uploading = true
        )
        _state.update { s ->
            val cur = s.pendingAttachmentsByChat[chatId].orEmpty()
            s.copy(pendingAttachmentsByChat = s.pendingAttachmentsByChat + (chatId to (cur + placeholder)))
        }
        launchPendingUpload(
            chatId = chatId,
            localId = localId,
            context = context,
            uri = uri,
            originalQuality = originalQuality,
            fallback = null
        )
    }

    fun setPendingAttachmentQuality(
        chatId: String,
        localId: String,
        context: Context,
        originalQuality: Boolean
    ) {
        val current = _state.value.pendingAttachmentsByChat[chatId].orEmpty()
            .firstOrNull { it.localId == localId } ?: return
        if (current.originalQuality == originalQuality) return
        val uriStr = current.localUri ?: return
        if (originalQuality && current.originalSizeBytes > QeroAttachmentCompressor.MAX_IMAGE_ORIGINAL_BYTES) {
            onToast("HD obrázek přesahuje limit 15 MB.", true)
            return
        }
        if (!networkMonitor.checkOnlineNow()) {
            _state.update { it.copy(isOffline = true) }
            onToast("Jsi offline — kvalitu nelze změnit.", true)
            return
        }
        val uri = Uri.parse(uriStr)
        pendingUploadJobs.remove(localId)?.cancel()
        _state.update { s ->
            val updated = s.pendingAttachmentsByChat[chatId].orEmpty().map {
                if (it.localId == localId) {
                    it.copy(
                        originalQuality = originalQuality,
                        wasCompressed = false,
                        uploading = true,
                        uploaded = null,
                        error = null
                    )
                } else it
            }
            s.copy(pendingAttachmentsByChat = s.pendingAttachmentsByChat + (chatId to updated))
        }
        launchPendingUpload(
            chatId = chatId,
            localId = localId,
            context = context,
            uri = uri,
            originalQuality = originalQuality,
            fallback = current
        )
    }

    private fun launchPendingUpload(
        chatId: String,
        localId: String,
        context: Context,
        uri: Uri,
        originalQuality: Boolean,
        fallback: QeroPendingAttachment?
    ) {
        val tok = currentToken
        val job = scope.launch {
            var prepared: PreparedAttachment? = null
            try {
                prepared = QeroAttachmentCompressor.prepareForUpload(
                    context = context,
                    uri = uri,
                    originalQuality = originalQuality
                ).getOrThrow()
                val readyPrepared = prepared
                _state.update { s ->
                    val updated = s.pendingAttachmentsByChat[chatId].orEmpty().map {
                        if (it.localId == localId) {
                            it.copy(
                                fileName = readyPrepared.fileName,
                                contentType = readyPrepared.mimeType,
                                sizeBytes = readyPrepared.sizeBytes,
                                originalSizeBytes = readyPrepared.originalSizeBytes,
                                wasCompressed = readyPrepared.wasCompressed,
                                originalQuality = originalQuality
                            )
                        } else it
                    }
                    s.copy(pendingAttachmentsByChat = s.pendingAttachmentsByChat + (chatId to updated))
                }

                val uploaded = withContext(Dispatchers.IO) {
                    val host = normalizeQeroHost(_state.value.apiHost)
                    val mediaType = readyPrepared.mimeType.ifBlank { "application/octet-stream" }.toMediaType()
                    val partBody = readyPrepared.file?.asRequestBody(mediaType)
                        ?: (readyPrepared.bytes ?: ByteArray(0)).toRequestBody(mediaType)
                    val body = MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("file", readyPrepared.fileName, partBody)
                        .build()
                    val req = Request.Builder()
                        .url("$host/v1/conversations/$chatId/attachments")
                        .header("Authorization", "Bearer $tok")
                        .post(body)
                        .build()
                    try {
                        qeroHttpClient.newBuilder()
                            .writeTimeout(180, TimeUnit.SECONDS)
                            .readTimeout(60, TimeUnit.SECONDS)
                            .callTimeout(240, TimeUnit.SECONDS)
                            .build()
                            .newCall(req).execute().use { resp ->
                                val raw = resp.body.string()
                                if (!resp.isSuccessful) {
                                    val msg = when (resp.code) {
                                        404 -> "Tento Qero server zatím nepodporuje přílohy v chatu."
                                        413 -> "Soubor je pro server příliš velký (413). Zkontroluj limit nahrávání na proxy/serveru."
                                        else -> runCatching {
                                            val obj = JSONObject(raw)
                                            obj.optString("error").ifBlank { obj.optString("message") }
                                        }.getOrNull().orEmpty().trim().ifBlank { "Nahrání přílohy selhalo (${resp.code})." }
                                    }
                                    throw QeroApiError(resp.code, msg)
                                }
                                json.decodeFromString(QeroAttachment.serializer(), raw)
                            }
                    } catch (e: IOException) {
                        throw NetworkMonitor.mapNetworkException(e, networkMonitor.checkOnlineNow())
                    }
                }

                _state.update { s ->
                    val updated = s.pendingAttachmentsByChat[chatId].orEmpty().map {
                        if (it.localId == localId) {
                            it.copy(
                                uploading = false,
                                uploaded = uploaded,
                                sizeBytes = uploaded.sizeBytes,
                                originalSizeBytes = readyPrepared.originalSizeBytes,
                                fileName = uploaded.fileName,
                                contentType = uploaded.contentType
                            )
                        } else it
                    }
                    s.copy(pendingAttachmentsByChat = s.pendingAttachmentsByChat + (chatId to updated))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (fallback != null) {
                    _state.update { s ->
                        val updated = s.pendingAttachmentsByChat[chatId].orEmpty().map {
                            if (it.localId == localId) fallback else it
                        }
                        s.copy(pendingAttachmentsByChat = s.pendingAttachmentsByChat + (chatId to updated))
                    }
                } else {
                    removePendingAttachment(chatId, localId)
                }
                onToast(e.message ?: "Nahrání souboru selhalo.", true)
            } finally {
                prepared?.deleteTempFile()
                pendingUploadJobs.remove(localId)
            }
        }
        pendingUploadJobs[localId] = job
    }

    fun removePendingAttachment(chatId: String, localId: String) {
        pendingUploadJobs.remove(localId)?.cancel()
        _state.update { s ->
            val next = s.pendingAttachmentsByChat[chatId].orEmpty().filterNot { it.localId == localId }
            s.copy(pendingAttachmentsByChat = s.pendingAttachmentsByChat + (chatId to next))
        }
    }

    private fun fetchRemoteMediaToCache(context: Context, url: String, fileName: String, cacheKey: String): java.io.File {
        val dir = java.io.File(context.cacheDir, "qero_attachments").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "soubor" }
        val target = java.io.File(dir, "${cacheKey.take(16)}_$safeName")
        if (!target.exists() || target.length() <= 0L) {
            if (!networkMonitor.checkOnlineNow()) error("Jsi offline — soubor nelze stáhnout.")
            val tok = currentToken
            val reqBuilder = Request.Builder().url(url).get()
            if (tok.isNotBlank() && url.startsWith(normalizeQeroHost(_state.value.apiHost), ignoreCase = true)) {
                reqBuilder.header("Authorization", "Bearer $tok")
            }
            val tempFile = java.io.File(dir, "${cacheKey.take(16)}_$safeName.part")
            try {
                qeroHttpClient.newBuilder()
                    .readTimeout(120, TimeUnit.SECONDS)
                    .callTimeout(180, TimeUnit.SECONDS)
                    .build()
                    .newCall(reqBuilder.build()).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            val msg = when (resp.code) {
                                401 -> "Relace Qero vypršela — zkus to znovu."
                                403 -> "Nemáš oprávnění stáhnout tento soubor."
                                404 -> "Soubor už na serveru neexistuje (404)."
                                else -> "Stažení souboru selhalo (${resp.code})."
                            }
                            error(msg)
                        }
                        resp.body.byteStream().use { input ->
                            tempFile.outputStream().use { output ->
                                input.copyTo(output, bufferSize = 32 * 1024)
                            }
                        }
                    }
                if (tempFile.length() <= 0L) error("Stažený soubor je prázdný.")
                if (target.exists()) target.delete()
                if (!tempFile.renameTo(target)) {
                    tempFile.copyTo(target, overwrite = true)
                    tempFile.delete()
                }
            } catch (e: Exception) {
                tempFile.delete()
                throw e
            }
        }
        return target
    }

    fun downloadAndOpenAttachment(context: Context, attachment: QeroAttachment) {
        val tok = currentToken
        if (tok.isBlank()) {
            onToast("Nejsi přihlášen k Qero.", true)
            return
        }
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    fetchRemoteMediaToCache(context, resolveAttachmentUrl(attachment), attachment.fileName, attachment.id)
                }
                val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, attachment.contentType.ifBlank { "*/*" })
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }.onFailure {
                    onToast("V telefonu není aplikace pro otevření tohoto typu souboru.", true)
                }
            } catch (e: Exception) {
                onToast(e.message ?: "Otevření přílohy selhalo.", true)
            }
        }
    }

    /** Downloads authenticated media and saves it into the device Downloads collection (no storage permission needed on API 31+). */
    fun saveMediaToDownloads(
        context: Context,
        url: String,
        fileName: String,
        contentType: String,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        scope.launch {
            try {
                val rawMime = contentType.substringBefore(';').trim().lowercase()
                val mime = when {
                    rawMime == "image/jpg" -> "image/jpeg"
                    rawMime.isNotBlank() -> rawMime
                    else -> "application/octet-stream"
                }
                val displayName = fileName.trim().ifBlank {
                    when {
                        mime.startsWith("video/") -> "qero_video.mp4"
                        mime.startsWith("audio/") -> "qero_audio.mp3"
                        mime.startsWith("image/") -> "qero_obrazek.jpg"
                        else -> "qero_soubor"
                    }
                }
                val cacheKey = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(url.toByteArray(Charsets.UTF_8))
                    .take(8)
                    .joinToString("") { "%02x".format(it) }
                withContext(Dispatchers.IO) {
                    val cached = fetchRemoteMediaToCache(context, url, displayName, cacheKey)
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                        put(MediaStore.Downloads.MIME_TYPE, mime)
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/StudentPlus")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: error("Nepodařilo se vytvořit soubor ve Stažených.")
                    try {
                        resolver.openOutputStream(uri)?.use { out ->
                            cached.inputStream().use { input -> input.copyTo(out, bufferSize = 32 * 1024) }
                        } ?: error("Nelze zapsat do Stažených.")
                        values.clear()
                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                    } catch (e: Exception) {
                        resolver.delete(uri, null, null)
                        throw e
                    }
                }
                val okMsg = "Uloženo do Stažených (StudentPlus)"
                if (onResult != null) onResult(true, okMsg) else onToast(okMsg, false)
            } catch (e: Exception) {
                val errMsg = e.message ?: "Uložení souboru selhalo."
                if (onResult != null) onResult(false, errMsg) else onToast(errMsg, true)
            }
        }
    }

    /** Shares a remote authenticated attachment via the Android system share sheet. */
    fun shareRemoteMedia(context: Context, url: String, fileName: String, contentType: String) {
        scope.launch {
            try {
                val cacheKey = url.hashCode().toUInt().toString(16)
                val file = withContext(Dispatchers.IO) {
                    fetchRemoteMediaToCache(context, url, fileName, cacheKey)
                }
                val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = contentType.ifBlank { "*/*" }
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(share, "Sdílet soubor").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            } catch (e: Exception) {
                onToast(e.message ?: "Sdílení selhalo.", true)
            }
        }
    }

    /** Forwards text and/or an attachment to another Qero chat by re-uploading the attachment into the target chat. */
    fun forwardToChat(
        context: Context,
        targetChatId: String,
        text: String,
        attachmentUrl: String?,
        fileName: String,
        contentType: String
    ) {
        val tok = currentToken
        if (tok.isBlank()) {
            onToast("Nejsi přihlášen k Qero.", true)
            return
        }
        val cleanText = text.trim()
        if (cleanText.isEmpty() && attachmentUrl.isNullOrBlank()) return
        if (!networkMonitor.checkOnlineNow()) {
            _state.update { it.copy(isOffline = true) }
            onToast("Jsi offline — zprávu nelze přeposlat.", true)
            return
        }
        scope.launch {
            try {
                val uploadedAtt = if (!attachmentUrl.isNullOrBlank()) {
                    withContext(Dispatchers.IO) {
                        val cacheKey = attachmentUrl.hashCode().toUInt().toString(16)
                        val cached = fetchRemoteMediaToCache(context, attachmentUrl, fileName, cacheKey)
                        val host = normalizeQeroHost(_state.value.apiHost)
                        val mime = contentType.ifBlank { "application/octet-stream" }
                        val body = MultipartBody.Builder()
                            .setType(MultipartBody.FORM)
                            .addFormDataPart("file", fileName.ifBlank { "soubor" }, cached.readBytes().toRequestBody(mime.toMediaType()))
                            .build()
                        val req = Request.Builder()
                            .url("$host/v1/conversations/$targetChatId/attachments")
                            .header("Authorization", "Bearer $tok")
                            .post(body)
                            .build()
                        qeroHttpClient.newBuilder()
                            .writeTimeout(45, TimeUnit.SECONDS)
                            .readTimeout(45, TimeUnit.SECONDS)
                            .callTimeout(60, TimeUnit.SECONDS)
                            .build()
                            .newCall(req).execute().use { resp ->
                                val raw = resp.body.string()
                                if (!resp.isSuccessful) {
                                    throw QeroApiError(resp.code, "Přeposlání přílohy selhalo (${resp.code}).")
                                }
                                json.decodeFromString(QeroAttachment.serializer(), raw)
                            }
                    }
                } else null

                sendMessage(
                    chatId = targetChatId,
                    text = cleanText,
                    attachmentIds = uploadedAtt?.let { listOf(it.id) }.orEmpty(),
                    attachmentsPreview = uploadedAtt?.let { listOf(it) }.orEmpty(),
                    onSent = { onToast("Přeposláno", false) },
                    onFailed = { err -> onToast(err.ifBlank { "Přeposlání selhalo." }, true) }
                )
            } catch (e: Exception) {
                onToast(e.message ?: "Přeposlání selhalo.", true)
            }
        }
    }

    fun toggleReaction(chatId: String, messageId: String, emoji: String) {
        val clean = emoji.trim()
        if (clean.isEmpty() || messageId.startsWith("pending-")) return
        val myId = _state.value.user?.id.orEmpty()
        val prevList = _state.value.messagesByChat[chatId] ?: return
        val targetMsg = prevList.firstOrNull { it.id == messageId } ?: return
        val previousReactions = targetMsg.reactions

        // Optimistically toggle locally
        val optimistic = applyLocalReactionToggle(previousReactions, clean, myId)
        updateMessageReactions(chatId, messageId, optimistic)

        scope.launch {
            try {
                val body = JSONObject().put("emoji", clean).toString()
                val res = request(
                    "/conversations/$chatId/messages/$messageId/reactions/toggle",
                    QeroReactionToggleResponse.serializer(),
                    method = "POST",
                    bodyJson = body
                )
                updateMessageReactions(chatId, messageId, res.reactions)
            } catch (e: QeroApiError) {
                updateMessageReactions(chatId, messageId, previousReactions)
                val msg = if (e.status == 404) "Tento Qero server zatím nepodporuje reakce." else e.message
                onToast(msg, true)
            } catch (e: Exception) {
                updateMessageReactions(chatId, messageId, previousReactions)
                onToast(e.message ?: "Reakci se nepodařilo uložit.", true)
            }
        }
    }

    private fun applyLocalReactionToggle(current: List<QeroReaction>, emoji: String, myId: String): List<QeroReaction> {
        val mutable = current.toMutableList()
        val idx = mutable.indexOfFirst { it.emoji == emoji }
        if (idx >= 0) {
            val existing = mutable[idx]
            if (existing.reactedByMe || myId in existing.userIds) {
                val nextUsers = existing.userIds.filterNot { it == myId }
                val nextCount = (existing.count - 1).coerceAtLeast(0)
                if (nextCount == 0) mutable.removeAt(idx)
                else mutable[idx] = existing.copy(count = nextCount, reactedByMe = false, userIds = nextUsers)
            } else {
                mutable[idx] = existing.copy(
                    count = existing.count + 1,
                    reactedByMe = true,
                    userIds = existing.userIds + myId
                )
            }
        } else {
            mutable.add(QeroReaction(emoji = emoji, count = 1, reactedByMe = true, userIds = if (myId.isNotBlank()) listOf(myId) else emptyList()))
        }
        return mutable.sortedWith(compareByDescending<QeroReaction> { it.count }.thenBy { it.emoji })
    }

    private fun updateMessageReactions(chatId: String, messageId: String, reactions: List<QeroReaction>) {
        val myId = _state.value.user?.id.orEmpty()
        val normalized = reactions.map { r ->
            r.copy(reactedByMe = r.reactedByMe || (myId.isNotBlank() && myId in r.userIds))
        }
        _state.update { s ->
            val list = s.messagesByChat[chatId] ?: return@update s
            val updated = list.map { if (it.id == messageId) it.copy(reactions = normalized) else it }
            s.copy(messagesByChat = s.messagesByChat + (chatId to updated))
        }
    }

    /** Silently registers the device's FCM token once per user/token when the backend supports notifications. */
    private fun autoRegisterPushDeviceIfNeeded() {
        val tok = currentToken
        val fcm = settings.fcmToken
        val qeroUid = _state.value.user?.id.orEmpty()
        if (tok.isBlank() || fcm.isBlank() || qeroUid.isBlank() || !_state.value.notificationsSupported) return
        val key = "$qeroUid:$fcm"
        if (lastAutoRegisteredFcmKey == key) return
        lastAutoRegisteredFcmKey = key
        scope.launch {
            try {
                val body = JSONObject()
                    .put("token", fcm)
                    .put("platform", "ANDROID")
                    .put("deviceName", (android.os.Build.MODEL ?: "Android").take(120))
                    .toString()
                request("/notifications/devices", QeroNotificationDevice.serializer(), method = "POST", bodyJson = body)
            } catch (e: QeroApiError) {
                if (e.status == 404) {
                    _state.update { it.copy(notificationsSupported = false) }
                } else {
                    lastAutoRegisteredFcmKey = ""
                }
            } catch (_: Exception) {
                lastAutoRegisteredFcmKey = ""
            }
        }
    }

    private suspend fun fetchNotificationsSilent() {
        if (currentToken.isBlank()) return
        try {
            val res = request("/notifications?limit=30", QeroNotificationsResponse.serializer())
            _state.update {
                it.copy(
                    notifications = res.notifications,
                    unreadNotificationsCount = res.unreadCount,
                    notificationsSupported = true
                )
            }
        } catch (e: QeroApiError) {
            if (e.status == 404) {
                _state.update { it.copy(notificationsSupported = false) }
            }
        } catch (_: Exception) {
        }
    }

    fun loadNotifications() {
        if (currentToken.isBlank()) return
        scope.launch {
            _state.update { it.copy(notificationsLoading = true) }
            try {
                val res = request("/notifications?limit=40", QeroNotificationsResponse.serializer())
                _state.update {
                    it.copy(
                        notifications = res.notifications,
                        unreadNotificationsCount = res.unreadCount,
                        notificationsSupported = true
                    )
                }
            } catch (e: QeroApiError) {
                if (e.status == 404) {
                    _state.update { it.copy(notificationsSupported = false) }
                } else {
                    onToast(e.message, true)
                }
            } catch (_: Exception) {
            } finally {
                _state.update { it.copy(notificationsLoading = false) }
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        _state.update { s ->
            val nextList = s.notifications.map { if (it.id == notificationId) it.copy(read = true) else it }
            val nextUnread = nextList.count { !it.read }.toLong().coerceAtMost(s.unreadNotificationsCount)
            s.copy(notifications = nextList, unreadNotificationsCount = nextUnread)
        }
        scope.launch {
            runCatching { requestUnit("/notifications/$notificationId/read", method = "POST") }
        }
    }

    fun markAllNotificationsRead() {
        _state.update { s ->
            s.copy(
                notifications = s.notifications.map { it.copy(read = true) },
                unreadNotificationsCount = 0L
            )
        }
        scope.launch {
            runCatching { requestUnit("/notifications/read-all", method = "POST") }
        }
    }

    fun loadNotificationSettings() {
        if (currentToken.isBlank()) return
        scope.launch {
            try {
                val prefs = request("/notifications/preferences", QeroNotificationPreferences.serializer())
                val devices = runCatching {
                    request("/notifications/devices", ListSerializer(QeroNotificationDevice.serializer()))
                }.getOrDefault(emptyList())
                _state.update {
                    it.copy(
                        notificationPreferences = prefs,
                        notificationDevices = devices,
                        notificationsSupported = true
                    )
                }
            } catch (e: QeroApiError) {
                if (e.status == 404) _state.update { it.copy(notificationsSupported = false) }
            } catch (_: Exception) {
            }
        }
    }

    fun updateNotificationPreferences(next: QeroNotificationPreferences, clearMute: Boolean = false) {
        val prev = _state.value.notificationPreferences
        _state.update { it.copy(notificationPreferences = if (clearMute) next.copy(mutedUntil = null) else next) }
        scope.launch {
            try {
                val body = JSONObject().apply {
                    put("messagesEnabled", next.messagesEnabled)
                    put("reactionsEnabled", next.reactionsEnabled)
                    put("friendRequestsEnabled", next.friendRequestsEnabled)
                    put("includePreview", next.includePreview)
                    if (clearMute) put("clearMute", true)
                    else if (!next.mutedUntil.isNullOrBlank()) put("mutedUntil", next.mutedUntil)
                }.toString()
                val saved = request(
                    "/notifications/preferences",
                    QeroNotificationPreferences.serializer(),
                    method = "PUT",
                    bodyJson = body
                )
                _state.update { it.copy(notificationPreferences = saved) }
            } catch (e: Exception) {
                _state.update { it.copy(notificationPreferences = prev) }
                onToast(e.message ?: "Uložení nastavení notifikací selhalo.", true)
            }
        }
    }

    fun registerCurrentPushDevice(deviceName: String = android.os.Build.MODEL ?: "Android") {
        val fcm = settings.fcmToken
        if (fcm.isBlank()) {
            onToast("FCM token ještě není připravený.", true)
            return
        }
        scope.launch {
            try {
                val body = JSONObject()
                    .put("token", fcm)
                    .put("platform", "ANDROID")
                    .put("deviceName", deviceName.take(120))
                    .toString()
                request("/notifications/devices", QeroNotificationDevice.serializer(), method = "POST", bodyJson = body)
                loadNotificationSettings()
                onToast("Zařízení zaregistrováno pro Qero notifikace.", false)
            } catch (e: QeroApiError) {
                val msg = if (e.status == 404) "Tento Qero server zatím nepodporuje push notifikace." else e.message
                onToast(msg, true)
            } catch (e: Exception) {
                onToast(e.message ?: "Registrace zařízení selhala.", true)
            }
        }
    }

    fun unregisterNotificationDevice(deviceId: String) {
        scope.launch {
            try {
                requestUnit("/notifications/devices/$deviceId", method = "DELETE")
                _state.update { s -> s.copy(notificationDevices = s.notificationDevices.filterNot { it.id == deviceId }) }
                onToast("Zařízení odebráno.", false)
            } catch (e: Exception) {
                onToast(e.message ?: "Odebrání zařízení selhalo.", true)
            }
        }
    }

    fun uploadImage(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        fileType: String,
        silentToast: Boolean = false,
        onDone: (String?) -> Unit
    ) {
        val tok = currentToken
        if (tok.isBlank()) {
            onToast("Nejsi přihlášen k Qero.", true)
            onDone(null)
            return
        }
        val maxBytes = 8 * 1024 * 1024
        if (bytes.size > maxBytes) {
            onToast("Obrázek je příliš velký (max 8 MB).", true)
            onDone(null)
            return
        }
        if (!networkMonitor.checkOnlineNow()) {
            _state.update { it.copy(isOffline = true) }
            onToast("Jsi offline — zkontroluj připojení k internetu.", true)
            onDone(null)
            return
        }
        scope.launch {
            try {
                val url = withContext(Dispatchers.IO) {
                    val host = normalizeQeroHost(_state.value.apiHost)
                    val mediaType = mimeType.ifBlank { "image/jpeg" }.toMediaType()
                    val body = MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("file", fileName.ifBlank { "image.jpg" }, bytes.toRequestBody(mediaType))
                        .addFormDataPart("fileType", fileType)
                        .build()
                    val req = Request.Builder()
                        .url("$host/v1/upload")
                        .header("Authorization", "Bearer $tok")
                        .post(body)
                        .build()
                    try {
                        qeroHttpClient.newCall(req).execute().use { resp ->
                            val raw = resp.body?.string().orEmpty()
                            if (!resp.isSuccessful) {
                                val serverMsg = runCatching {
                                    val obj = JSONObject(raw)
                                    obj.optString("error").ifBlank { obj.optString("message") }
                                }.getOrNull().orEmpty().trim()
                                val msg = serverMsg.ifBlank { "Nahrání obrázku selhalo (${resp.code})." }
                                throw QeroApiError(resp.code, msg)
                            }
                            JSONObject(raw).optString("url", "").takeIf { it.isNotBlank() }
                        }
                    } catch (e: IOException) {
                        throw NetworkMonitor.mapNetworkException(e, networkMonitor.checkOnlineNow())
                    }
                }
                if (url != null) {
                    if (!silentToast) {
                        onToast("Obrázek nahrán — ulož profil pro potvrzení.", false)
                    }
                    onDone(url)
                } else {
                    onToast("Server nevrátil URL obrázku.", true)
                    onDone(null)
                }
            } catch (e: Exception) {
                onToast(e.message ?: "Nahrání obrázku selhalo.", true)
                onDone(null)
            }
        }
    }

    fun deleteAvatar(onDone: (Boolean) -> Unit = {}) {
        scope.launch {
            try {
                val res = request("/users/me/avatar", QeroUserWrapper.serializer(), method = "DELETE")
                res.user?.let { u -> _state.update { it.copy(user = u) } }
                onToast("Profilový obrázek odstraněn.", false)
                onDone(true)
            } catch (e: Exception) {
                onToast(e.message ?: "Odstranění profilovky selhalo.", true)
                onDone(false)
            }
        }
    }

    fun deleteBanner(onDone: (Boolean) -> Unit = {}) {
        scope.launch {
            try {
                val res = request("/users/me/banner", QeroUserWrapper.serializer(), method = "DELETE")
                res.user?.let { u -> _state.update { it.copy(user = u) } }
                onToast("Banner odstraněn.", false)
                onDone(true)
            } catch (e: Exception) {
                onToast(e.message ?: "Odstranění banneru selhalo.", true)
                onDone(false)
            }
        }
    }

    fun regenerateFriendCode() {
        scope.launch {
            try {
                val res = request("/users/me/friend-code", JsonObject.serializer(), method = "POST")
                val code = res["friendCode"]?.jsonPrimitive?.content ?: return@launch
                _state.update { s -> s.copy(user = s.user?.copy(friendCode = code)) }
                onToast("Vygenerován nový friend kód.", false)
            } catch (e: Exception) {
                onToast(e.message ?: "Obnovení kódu selhalo.", true)
            }
        }
    }

    fun changePassword(oldPassword: String, newPassword: String, onDone: (Boolean, String?) -> Unit) {
        val pwErr = validateQeroPassword(newPassword)
        if (oldPassword.isBlank() || pwErr != null) {
            onDone(false, pwErr ?: "Zadej současné heslo.")
            return
        }
        scope.launch {
            try {
                val body = JSONObject().put("oldPassword", oldPassword).put("newPassword", newPassword).toString()
                val res = request("/users/me/change-password", JsonObject.serializer(), method = "POST", bodyJson = body)
                val newTok = res["token"]?.jsonPrimitive?.content
                if (!newTok.isNullOrBlank()) {
                    saveToken(newTok)
                    if (canSyncWithStudentAccount() && hasJwtSessionId(newTok)) {
                        pushSessionToStudentAccount(newTok, _state.value.user)
                    }
                    connectWs(forceReconnect = true)
                }
                onToast("Heslo změněno.", false)
                onDone(true, null)
            } catch (e: Exception) {
                onDone(false, e.message ?: "Změna hesla selhala.")
            }
        }
    }

    fun loadSessions() {
        scope.launch {
            _state.update { it.copy(sessionsLoading = true) }
            try {
                val list = request("/users/me/sessions", ListSerializer(QeroSession.serializer()))
                _state.update { it.copy(sessions = list) }
            } catch (e: Exception) {
                onToast(e.message ?: "Nepodařilo se načíst relace.", true)
            } finally {
                _state.update { it.copy(sessionsLoading = false) }
            }
        }
    }

    fun revokeSession(sessionId: String) {
        scope.launch {
            try {
                requestUnit("/users/me/sessions/${URLEncoder.encode(sessionId, "UTF-8")}", method = "DELETE")
                _state.update { s -> s.copy(sessions = s.sessions.filterNot { it.id == sessionId }) }
                onToast("Relace ukončena.", false)
            } catch (e: Exception) {
                onToast(e.message ?: "Ukončení relace selhalo.", true)
            }
        }
    }

    fun revokeOtherSessions() {
        scope.launch {
            try {
                requestUnit("/users/me/sessions", method = "DELETE")
                _state.update { s -> s.copy(sessions = s.sessions.filter { it.current }) }
                onToast("Ostatní relace odhlášeny.", false)
            } catch (e: Exception) {
                onToast(e.message ?: "Odhlášení selhalo.", true)
            }
        }
    }

    fun notifyTyping(chatId: String) {
        val now = System.currentTimeMillis()
        val last = lastSentTypingAt[chatId] ?: 0L
        if (!activeTypingChats.contains(chatId) || now - last >= 2800L) {
            stomp.publish("/app/chat/$chatId/typing", "true")
            lastSentTypingAt[chatId] = now
            activeTypingChats.add(chatId)
        }
        stopTypingJobs[chatId]?.cancel()
        stopTypingJobs[chatId] = scope.launch {
            delay(2000)
            stopTypingImmediately(chatId)
        }
    }

    private fun stopTypingImmediately(chatId: String) {
        stopTypingJobs.remove(chatId)?.cancel()
        if (activeTypingChats.remove(chatId)) {
            stomp.publish("/app/chat/$chatId/typing", "false")
        }
        lastSentTypingAt.remove(chatId)
    }

    private suspend fun completeAuthSession(token: String, user: QeroUser) {
        cancelAutoReconnect()
        pendingOnlineSync = false
        saveToken(token)
        _state.update {
            it.copy(
                user = user,
                authError = null,
                captchaRequired = false,
                initializing = false,
                sessionChecked = true,
                isOffline = false,
                connectionError = false,
                hasSavedSession = true
            )
        }
        if (canSyncWithStudentAccount() && hasJwtSessionId(token) && token != lastSyncedBackendToken) {
            pushSessionToStudentAccount(token, user)
        }
        val initialSyncOk = coroutineScope {
            val f = async { runCatching { fetchFriends() }.isSuccess }
            val c = async { runCatching { fetchChats() }.isSuccess }
            val r = async { runCatching { fetchRequests() }.isSuccess }
            f.await() && c.await() && r.await()
        }
        if (initialSyncOk) {
            lastFullSyncAtMs = System.currentTimeMillis()
            skipNextWsConnectedRefresh = true
        }
        connectWs(forceReconnect = true)
    }

    private suspend fun pushSessionToStudentAccount(token: String, user: QeroUser?) {
        runCatching {
            val body = JSONObject()
                .put("token", token)
                .put("apiHost", normalizeQeroHost(_state.value.apiHost))
                .put("qeroUserId", user?.id ?: JSONObject.NULL)
                .put("qeroName", user?.name ?: JSONObject.NULL)
                .toString()
            bffApi.putJson("/api/qero/session", body, token = studentSessionToken)
            lastSyncedBackendToken = token
            _state.update { it.copy(accountLinked = true) }
        }
    }

    private fun connectWs(forceReconnect: Boolean = false) {
        if (currentToken.isBlank() || !isAppInForeground) return
        if (forceReconnect) stomp.disconnect()
        val wsUrl = normalizeQeroHost(_state.value.apiHost)
            .replace(Regex("^http", RegexOption.IGNORE_CASE), "ws") + "/qero-websocket"
        stomp.connect(wsUrl) {
            val expMs = getJwtExpMs(currentToken)
            if (expMs != null && expMs - System.currentTimeMillis() <= 60_000L) {
                refreshToken(currentToken)
            }
            currentToken.takeIf { it.isNotBlank() }
        }
    }

    private fun syncStompSubscriptions() {
        val personal = setOf(
            "/user/queue/presence",
            "/user/queue/chats",
            "/user/queue/friend_request",
            "/user/queue/request_responded",
            "/user/queue/friend_removed",
            "/user/queue/blocked",
            "/user/queue/unblocked",
            "/user/queue/notifications"
        )
        val chatTopics = _state.value.chats.map { "/topic/chat/${it.id}" }
        stomp.syncSubscriptions(personal + chatTopics)
    }

    private fun handleStompMessage(dest: String, rawBody: String) {
        val obj = runCatching { json.parseToJsonElement(rawBody).jsonObject }.getOrNull() ?: return
        when {
            dest == "/user/queue/presence" -> {
                val uEl = obj["user"] ?: return
                val u = runCatching { json.decodeFromJsonElement(QeroUser.serializer(), uEl) }.getOrNull() ?: return
                _state.update { s ->
                    if (s.user?.id == u.id) {
                        s.copy(user = u)
                    } else {
                        s.copy(
                            contacts = s.contacts.map { c ->
                                if (c.userId == u.id) {
                                    c.copy(
                                        name = if (u.deleted) "Smazaný uživatel" else u.name,
                                        avatarUrl = if (u.deleted) null else u.avatarUrl,
                                        bannerUrl = if (u.deleted) null else u.bannerUrl,
                                        badges = u.badges,
                                        status = u.status,
                                        statusText = u.statusText,
                                        deleted = u.deleted
                                    )
                                } else c
                            }
                        )
                    }
                }
            }
            dest == "/user/queue/chats" -> {
                val type = obj["type"]?.jsonPrimitive?.content ?: return
                when (type) {
                    "chat_created" -> {
                        val chat = obj["chat"]?.let { runCatching { json.decodeFromJsonElement(QeroChat.serializer(), it) }.getOrNull() } ?: return
                        _state.update { s ->
                            val next = s.chats.map { if (it.id == chat.id) it else it }
                            if (s.chats.any { it.id == chat.id }) s else s.copy(chats = next + chat)
                        }
                        syncMutedChatIds(_state.value.chats)
                        syncChatAvatarCache(_state.value.contacts, _state.value.chats)
                        syncStompSubscriptions()
                    }
                    "chat_updated" -> {
                        val chat = obj["chat"]?.let { runCatching { json.decodeFromJsonElement(QeroChat.serializer(), it) }.getOrNull() } ?: return
                        _state.update { s ->
                            s.copy(chats = s.chats.map { if (it.id == chat.id) chat else it })
                        }
                    }
                    "chat_deleted" -> {
                        val chatId = obj["chatId"]?.jsonPrimitive?.content ?: return
                        _state.update { s ->
                            val closing = s.activeChatId == chatId
                            if (closing) onToast("Tento chat byl smazán.", false)
                            s.copy(
                                chats = s.chats.filterNot { it.id == chatId },
                                activeChatId = if (closing) null else s.activeChatId
                            )
                        }
                        syncStompSubscriptions()
                    }
                }
            }
            dest == "/user/queue/friend_request" -> {
                val reqEl = obj["request"] ?: return
                val req = runCatching { json.decodeFromJsonElement(QeroFriendRequest.serializer(), reqEl) }.getOrNull() ?: return
                _state.update { s ->
                    s.copy(incomingRequests = listOf(req) + s.incomingRequests.filterNot { it.id == req.id })
                }
                onToast("Nová žádost o přátelství od ${req.name}", false)
            }
            dest == "/user/queue/request_responded" -> {
                val type = obj["type"]?.jsonPrimitive?.content ?: return
                if (type == "request_responded") {
                    val reqId = obj["requestId"]?.jsonPrimitive?.content?.toLongOrNull()
                    val accepted = obj["accepted"]?.jsonPrimitive?.booleanOrNull == true
                    if (reqId != null) {
                        _state.update { s -> s.copy(outgoingRequests = s.outgoingRequests.filterNot { it.id == reqId }) }
                    }
                    if (accepted) {
                        refreshAll()
                        onToast("Žádost o přátelství byla přijata!", false)
                    }
                } else if (type == "friend_added") {
                    refreshAll()
                    obj["friendName"]?.jsonPrimitive?.content?.let {
                        onToast("$it je nyní tvůj přítel!", false)
                    }
                }
            }
            dest == "/user/queue/friend_removed" -> {
                val uid = obj["userId"]?.jsonPrimitive?.content ?: return
                _state.update { s ->
                    s.copy(
                        contacts = s.contacts.map {
                            if (it.userId == uid) it.copy(removedMe = true, status = QeroStatus.OFFLINE, statusText = null) else it
                        }
                    )
                }
                scope.launch { runCatching { fetchFriends() } }
            }
            dest == "/user/queue/blocked" || dest == "/user/queue/unblocked" -> {
                scope.launch { runCatching { fetchFriends() } }
            }
            dest == "/user/queue/notifications" -> {
                val nEl = obj["notification"] ?: return
                val notif = runCatching { json.decodeFromJsonElement(QeroNotification.serializer(), nEl) }.getOrNull() ?: return
                val viewingSameChat = isAppInForeground &&
                    !notif.chatId.isNullOrBlank() &&
                    notif.chatId == _state.value.activeChatId &&
                    notif.type.equals("MESSAGE", ignoreCase = true)
                if (viewingSameChat) {
                    val readNotif = notif.copy(read = true)
                    _state.update { s ->
                        val nextList = listOf(readNotif) + s.notifications.filterNot { it.id == notif.id }
                        s.copy(notifications = nextList)
                    }
                    scope.launch {
                        runCatching { requestUnit("/notifications/${notif.id}/read", method = "POST") }
                    }
                } else {
                    _state.update { s ->
                        val exists = s.notifications.any { it.id == notif.id }
                        val nextList = listOf(notif) + s.notifications.filterNot { it.id == notif.id }
                        val nextUnread = if (!exists && !notif.read) s.unreadNotificationsCount + 1 else s.unreadNotificationsCount
                        s.copy(notifications = nextList, unreadNotificationsCount = nextUnread)
                    }
                    if (!isAppInForeground && !notif.read && notif.type.equals("MESSAGE", ignoreCase = true)) {
                        onIncomingNotification(notif)
                    }
                }
            }
            dest.startsWith("/topic/chat/") -> {
                val topicChatId = dest.removePrefix("/topic/chat/")
                val type = obj["type"]?.jsonPrimitive?.content ?: return
                val chatId = obj["chatId"]?.jsonPrimitive?.content ?: topicChatId
                when (type) {
                    "message" -> {
                        val msgEl = obj["message"] ?: return
                        val msg = runCatching { json.decodeFromJsonElement(QeroMessage.serializer(), msgEl) }.getOrNull() ?: return
                        val curState = _state.value
                        val exists = curState.messagesByChat[chatId]?.any { it.id == msg.id } == true
                        recordChatActivity(chatId, parseQeroTimestampMs(msg.createdAt).takeIf { it > 0L } ?: System.currentTimeMillis())
                        if (!exists && (curState.activeChatId == chatId || curState.messagesByChat.containsKey(chatId))) {
                            upsertMessage(chatId, msg)
                        }
                        setRemoteTyping(chatId, msg.authorId, false)
                        if (curState.activeChatId == chatId) {
                            if (msg.authorId != curState.user?.id) {
                                scope.launch { markChatRead(chatId) }
                            }
                        } else if (!exists && msg.authorId != curState.user?.id) {
                            _state.update { s ->
                                s.copy(chats = s.chats.map { if (it.id == chatId) it.copy(unread = it.unread + 1) else it })
                            }
                        }
                    }
                    "message_edited" -> {
                        val mid = obj["messageId"]?.jsonPrimitive?.content ?: return
                        val txt = obj["text"]?.jsonPrimitive?.content.orEmpty()
                        applyMessageEdited(chatId, mid, txt)
                    }
                    "message_deleted" -> {
                        val mid = obj["messageId"]?.jsonPrimitive?.content ?: return
                        applyMessageDeleted(chatId, mid)
                    }
                    "message_reaction" -> {
                        val mid = obj["messageId"]?.jsonPrimitive?.content ?: return
                        val arrEl = obj["reactions"]
                        val reactions = if (arrEl is JsonArray) {
                            runCatching { json.decodeFromJsonElement(ListSerializer(QeroReaction.serializer()), arrEl) }.getOrDefault(emptyList())
                        } else emptyList()
                        updateMessageReactions(chatId, mid, reactions)
                    }
                    "typing" -> {
                        val uid = obj["userId"]?.jsonPrimitive?.content ?: return
                        if (uid == _state.value.user?.id) return
                        val isTyping = obj["typing"]?.jsonPrimitive?.booleanOrNull == true
                        setRemoteTyping(chatId, uid, isTyping)
                    }
                }
            }
        }
    }

    private fun setRemoteTyping(chatId: String, userId: String, isTyping: Boolean) {
        val key = "$chatId:$userId"
        remoteTypingResetJobs.remove(key)?.cancel()
        _state.update { s ->
            val current = s.typingUsersByChat[chatId].orEmpty()
            val next = if (isTyping) {
                if (userId in current) current else current + userId
            } else {
                current.filterNot { it == userId }
            }
            s.copy(typingUsersByChat = s.typingUsersByChat + (chatId to next))
        }
        if (isTyping) {
            remoteTypingResetJobs[key] = scope.launch {
                delay(5000)
                setRemoteTyping(chatId, userId, false)
            }
        }
    }

    private fun upsertMessage(chatId: String, msg: QeroMessage) {
        _state.update { s ->
            val cur = s.messagesByChat[chatId].orEmpty()
            s.copy(messagesByChat = s.messagesByChat + (chatId to mergeDedupeMessages(cur, listOf(msg))))
        }
    }

    private fun applyMessageEdited(chatId: String, messageId: String, text: String) {
        val snippet = if (text.length > 200) text.take(200) else text
        _state.update { s ->
            val list = s.messagesByChat[chatId] ?: return@update s
            val updatedList = list.map { m ->
                var item = if (m.id == messageId) m.copy(text = text, edited = true) else m
                val r = item.replyTo
                if (r != null && r.id == messageId) {
                    item = item.copy(replyTo = r.copy(text = snippet, edited = true))
                }
                item
            }
            s.copy(messagesByChat = s.messagesByChat + (chatId to updatedList))
        }
    }

    private fun applyMessageDeleted(chatId: String, messageId: String) {
        _state.update { s ->
            val list = s.messagesByChat[chatId] ?: return@update s
            val updatedList = list.filterNot { it.id == messageId }.map { m ->
                val r = m.replyTo
                if (r != null && r.id == messageId) {
                    m.copy(replyTo = QeroReply(id = r.id, authorId = null, text = null, edited = false, deleted = true))
                } else m
            }
            s.copy(messagesByChat = s.messagesByChat + (chatId to updatedList))
        }
    }

    private fun mergeDedupeMessages(a: List<QeroMessage>, b: List<QeroMessage>): List<QeroMessage> {
        val map = LinkedHashMap<String, QeroMessage>()
        for (m in a) if (m.id.isNotBlank()) map[m.id] = m
        for (m in b) if (m.id.isNotBlank()) map[m.id] = m
        return map.values.sortedWith(compareBy<QeroMessage> { parseQeroTimestampMs(it.createdAt) }.thenBy { it.createdAt })
    }

    private suspend fun fetchFriends(): List<QeroContact> {
        val list = request("/friends", ListSerializer(QeroContact.serializer()))
        _state.update { s ->
            val nextSelected = ensureSelectedContact(list, s.chats, s.selectedContactId)
            s.copy(contacts = list, selectedContactId = nextSelected)
        }
        syncChatAvatarCache(list, _state.value.chats)
        return list
    }

    private suspend fun fetchChats(): List<QeroChat> {
        val list = request("/chats", ListSerializer(QeroChat.serializer()))
        val cachedTs = loadLastMessageTsMap(studentUserId)
        val mergedTs = HashMap<String, Long>(cachedTs)
        for ((k, v) in _state.value.lastMessageTsByChat) {
            if (v > (mergedTs[k] ?: 0L)) mergedTs[k] = v
        }
        for (ch in list) {
            val serverTs = parseQeroTimestampMs(ch.lastMessageAt)
            if (serverTs > (mergedTs[ch.id] ?: 0L)) mergedTs[ch.id] = serverTs
            val loadedTs = _state.value.messagesByChat[ch.id]?.lastOrNull()?.createdAt?.let(::parseQeroTimestampMs) ?: 0L
            if (loadedTs > (mergedTs[ch.id] ?: 0L)) mergedTs[ch.id] = loadedTs
        }
        // Drop entries for chats that no longer exist.
        val validIds = list.map { it.id }.toSet()
        val prunedTs = mergedTs.filterKeys { it in validIds }
        saveLastMessageTsMap(prunedTs)

        _state.update { s ->
            val activeStillExists = s.activeChatId != null && list.any { it.id == s.activeChatId }
            val nextSelected = ensureSelectedContact(s.contacts, list, s.selectedContactId)
            s.copy(
                chats = list,
                lastMessageTsByChat = prunedTs,
                activeChatId = if (activeStillExists) s.activeChatId else null,
                selectedContactId = nextSelected
            )
        }
        syncMutedChatIds(list)
        syncChatAvatarCache(_state.value.contacts, list)
        backfillLatestMessageTimestamps(list)
        return list
    }

    /** Fetches only the single latest message per chat to accurately sort contacts by recent activity. */
    private fun backfillLatestMessageTimestamps(chats: List<QeroChat>) {
        if (chats.isEmpty() || currentToken.isBlank()) return
        val existingTs = _state.value.lastMessageTsByChat
        val targets = chats.filter { ch ->
            val hasServerTs = parseQeroTimestampMs(ch.lastMessageAt) > 0L
            !hasServerTs && (!lastMsgBackfillDone || (existingTs[ch.id] ?: 0L) <= 0L || ch.unread > 0)
        }
        if (targets.isEmpty()) return
        lastMsgBackfillDone = true
        lastMsgBackfillJob?.cancel()
        lastMsgBackfillJob = scope.launch {
            val sem = Semaphore(4)
            val updates = ConcurrentHashMap<String, Long>()
            coroutineScope {
                for (ch in targets) {
                    launch {
                        sem.withPermit {
                            runCatching {
                                val page = request("/conversations/${ch.id}/messages?limit=1", QeroMessagesPage.serializer())
                                val ts = page.messages.lastOrNull()?.createdAt?.let(::parseQeroTimestampMs) ?: 0L
                                if (ts > 0L) updates[ch.id] = ts
                            }
                        }
                    }
                }
            }
            if (updates.isEmpty()) return@launch
            var finalMap: Map<String, Long>? = null
            _state.update { s ->
                val next = s.lastMessageTsByChat.toMutableMap()
                var changed = false
                for ((chatId, ts) in updates) {
                    if (ts > (next[chatId] ?: 0L)) {
                        next[chatId] = ts
                        changed = true
                    }
                }
                if (!changed) return@update s
                finalMap = next
                s.copy(lastMessageTsByChat = next)
            }
            finalMap?.let(::saveLastMessageTsMap)
        }
    }

    private suspend fun fetchRequests() {
        val data = request("/friends/requests", QeroFriendRequestsResponse.serializer())
        _state.update { it.copy(incomingRequests = data.incoming, outgoingRequests = data.outgoing) }
    }

    fun toggleMuteContact(contactId: String) {
        if (contactId.isBlank()) return
        var nowMuted = false
        var affectedChatIds: List<String> = emptyList()
        _state.update { s ->
            val next = s.mutedContactIds.toMutableSet()
            nowMuted = if (contactId in next) {
                next.remove(contactId)
                false
            } else {
                next.add(contactId)
                true
            }
            val mutedChats = s.chats.filter { it.contactId in next }.map { it.id }.toSet()
            affectedChatIds = s.chats.filter { it.contactId == contactId }.map { it.id }
            cz.jonas.bakaplus.notifications.QeroNotificationHelper.saveMutedContactsAndChats(
                settings.prefs,
                next,
                mutedChats
            )
            s.copy(mutedContactIds = next)
        }
        if (nowMuted) {
            affectedChatIds.forEach { onClearNotification(it) }
            onToast("Notifikace od tohoto uživatele ztlumeny.", false)
        } else {
            onToast("Notifikace od tohoto uživatele opět zapnuty.", false)
        }
    }

    private fun syncMutedChatIds(chats: List<QeroChat>) {
        val mutedContacts = _state.value.mutedContactIds
        val mutedChats = chats.filter { it.contactId in mutedContacts }.map { it.id }.toSet()
        cz.jonas.bakaplus.notifications.QeroNotificationHelper.saveMutedContactsAndChats(
            settings.prefs,
            mutedContacts,
            mutedChats
        )
    }

    private fun syncChatAvatarCache(contacts: List<QeroContact>, chats: List<QeroChat>) {
        if (chats.isEmpty()) return
        val avatarByContact = contacts.associate { c ->
            c.id to (if (c.deleted) "" else c.avatarUrl.orEmpty().trim())
        }
        val chatAvatarMap = HashMap<String, String>(chats.size)
        for (ch in chats) {
            val url = avatarByContact[ch.contactId].orEmpty()
            if (url.isNotBlank()) chatAvatarMap[ch.id] = url
        }
        cz.jonas.bakaplus.notifications.QeroNotificationHelper.saveChatAvatarMap(settings.prefs, chatAvatarMap)
        cz.jonas.bakaplus.notifications.QeroNotificationHelper.saveChatOwners(
            settings.prefs,
            studentUserId,
            chats.map { it.id }
        )
    }

    private fun markLocalChatNotificationsRead(chatId: String) {
        if (chatId.isBlank()) return
        var toMarkRemote: List<String> = emptyList()
        _state.update { s ->
            val unreadForChat = s.notifications.filter { it.chatId == chatId && !it.read }
            if (unreadForChat.isEmpty()) return@update s
            toMarkRemote = unreadForChat.map { it.id }
            val ids = toMarkRemote.toSet()
            val nextList = s.notifications.map { if (it.id in ids) it.copy(read = true) else it }
            val nextUnread = (s.unreadNotificationsCount - unreadForChat.size.toLong()).coerceAtLeast(0L)
            s.copy(notifications = nextList, unreadNotificationsCount = nextUnread)
        }
        if (toMarkRemote.isNotEmpty() && currentToken.isNotBlank()) {
            scope.launch {
                toMarkRemote.forEach { notifId ->
                    runCatching { requestUnit("/notifications/$notifId/read", method = "POST") }
                }
            }
        }
    }

    private suspend fun markChatRead(chatId: String) {
        onClearNotification(chatId)
        markLocalChatNotificationsRead(chatId)
        _state.update { s ->
            s.copy(chats = s.chats.map { if (it.id == chatId) it.copy(unread = 0) else it })
        }
        runCatching { requestUnit("/chats/$chatId/read", method = "POST") }
    }

    private fun ensureSelectedContact(contacts: List<QeroContact>, chats: List<QeroChat>, currentId: String?): String? {
        if (contacts.isEmpty()) return null
        if (currentId != null && contacts.any { it.id == currentId }) return currentId
        val savedId = loadLastContactId(studentUserId)
        if (savedId != null && contacts.any { it.id == savedId }) return savedId
        val tsMap = _state.value.lastMessageTsByChat
        val chatsByContact = chats.groupBy { it.contactId }
        val sorted = contacts.sortedWith(
            compareByDescending<QeroContact> { c ->
                chatsByContact[c.id].orEmpty().maxOfOrNull { tsMap[it.id] ?: 0L } ?: 0L
            }
                .thenByDescending { c -> chatsByContact[c.id].orEmpty().sumOf { it.unread.coerceAtLeast(0) } }
                .thenBy { it.isDisabled }
        )
        return sorted.firstOrNull()?.id
    }

    private fun saveToken(nextToken: String) {
        currentToken = nextToken
        val key = tokenPrefKey(studentUserId)
        settings.prefs.edit().apply {
            if (nextToken.isNotBlank()) putString(key, nextToken)
            else {
                remove(key)
                if (!studentUserId.isNullOrBlank()) remove("qero_token")
            }
        }.apply()

        tokenRefreshJob?.cancel()
        tokenRefreshJob = null
        if (nextToken.isNotBlank()) {
            val expMs = getJwtExpMs(nextToken) ?: return
            val delayMs = (expMs - System.currentTimeMillis() - 60_000L).coerceAtLeast(5_000L)
            tokenRefreshJob = scope.launch {
                delay(delayMs)
                if (currentToken == nextToken && networkMonitor.checkOnlineNow()) refreshToken(nextToken)
            }
        }
    }

    private suspend fun refreshToken(expectedToken: String?): String? = refreshMutex.withLock {
        val tok = currentToken.ifBlank { expectedToken.orEmpty() }
        if (tok.isBlank()) return@withLock null

        if (canSyncWithStudentAccount() && _state.value.accountLinked) {
            try {
                val raw = bffApi.postJson(
                    "/api/qero/session/refresh",
                    JSONObject().put("failedToken", tok).toString(),
                    JsonObject.serializer(),
                    token = studentSessionToken
                )
                val newTok = raw["token"]?.jsonPrimitive?.content
                if (!newTok.isNullOrBlank()) {
                    saveToken(newTok)
                    return@withLock newTok
                }
            } catch (err: cz.jonas.bakaplus.data.network.ApiException) {
                if (err.statusCode == 401 || err.statusCode == 404) {
                    _state.update { it.copy(accountLinked = false) }
                    handleUnauthorized(err.message)
                    return@withLock null
                }
            } catch (_: Exception) {
            }
            return@withLock null
        }

        return@withLock try {
            val res = request(
                "/auth/refresh",
                JsonObject.serializer(),
                method = "POST",
                tokenOverride = tok,
                skipAuthRefresh = true
            )
            val newTok = res["token"]?.jsonPrimitive?.content
            if (!newTok.isNullOrBlank()) {
                saveToken(newTok)
                newTok
            } else null
        } catch (err: QeroApiError) {
            if (err.status == 401) handleUnauthorized(err.message)
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun handleUnauthorized(message: String?) {
        clearSessionState(clearSavedToken = true, sessionChecked = true)
        _state.update {
            it.copy(
                accountLinked = false,
                authError = message ?: "Přihlášení v Qero vypršelo, přihlas se prosím znovu."
            )
        }
    }

    private fun clearSessionState(clearSavedToken: Boolean, sessionChecked: Boolean = false) {
        stomp.disconnect()
        tokenRefreshJob?.cancel()
        tokenRefreshJob = null
        refreshJob?.cancel()
        refreshJob = null
        skipNextWsConnectedRefresh = false
        lastFullSyncAtMs = 0L
        lastAutoRegisteredFcmKey = ""
        lastMsgBackfillDone = false
        lastMsgBackfillJob?.cancel()
        lastMsgBackfillJob = null
        lastSyncedBackendToken = ""
        stopTypingJobs.values.forEach { it.cancel() }
        stopTypingJobs.clear()
        remoteTypingResetJobs.values.forEach { it.cancel() }
        remoteTypingResetJobs.clear()
        activeTypingChats.clear()
        lastSentTypingAt.clear()
        if (clearSavedToken) saveToken("") else currentToken = ""
        _state.update { s ->
            QeroUiState(
                apiHost = s.apiHost,
                initializing = false,
                sessionChecked = sessionChecked
            )
        }
    }

    private suspend fun <T> request(
        path: String,
        deserializer: DeserializationStrategy<T>,
        method: String = "GET",
        bodyJson: String? = null,
        auth: Boolean = true,
        tokenOverride: String? = null,
        skipAuthRefresh: Boolean = false
    ): T {
        val raw = executeRaw(path, method, bodyJson, auth, tokenOverride, skipAuthRefresh)
        return withContext(Dispatchers.Default) {
            json.decodeFromString(deserializer, raw)
        }
    }

    private suspend fun requestUnit(
        path: String,
        method: String = "POST",
        bodyJson: String? = null,
        tokenOverride: String? = null,
        skipAuthRefresh: Boolean = false
    ) {
        executeRaw(path, method, bodyJson, auth = true, tokenOverride = tokenOverride, skipAuthRefresh = skipAuthRefresh)
    }

    private suspend fun executeRaw(
        path: String,
        method: String,
        bodyJson: String?,
        auth: Boolean,
        tokenOverride: String?,
        skipAuthRefresh: Boolean
    ): String {
        if (!networkMonitor.checkOnlineNow()) {
            _state.update { it.copy(isOffline = true) }
            throw NetworkException(
                isTimeout = false,
                isOffline = true,
                message = "Jsi offline — zkontroluj připojení k internetu."
            )
        }
        val tok = tokenOverride ?: currentToken
        val url = "${normalizeQeroHost(_state.value.apiHost)}/v1$path"
        val pair = try {
            withContext(Dispatchers.IO) {
                val builder = Request.Builder().url(url).header("Accept", "application/json")
                if (auth && tok.isNotBlank()) builder.header("Authorization", "Bearer $tok")
                val body = bodyJson?.toRequestBody(JSON_MEDIA_TYPE)
                when (method) {
                    "GET" -> builder.get()
                    "DELETE" -> if (body != null) builder.delete(body) else builder.delete()
                    else -> builder.method(method, body ?: "{}".toRequestBody(JSON_MEDIA_TYPE))
                }
                qeroHttpClient.newCall(builder.build()).execute().use { resp ->
                    resp.code to resp.body.string()
                }
            }
        } catch (e: IOException) {
            throw NetworkMonitor.mapNetworkException(e, networkMonitor.checkOnlineNow())
        }
        val (code, rawBody) = pair
        // Any real HTTP response from Qero proves connectivity — clear stale offline flags
        if (_state.value.isOffline || _state.value.connectionError) {
            _state.update { it.copy(isOffline = false, connectionError = false) }
            if (_state.value.isAuthenticated && _state.value.wsState == QeroWsState.DISCONNECTED) {
                scheduleAutoReconnect()
            }
        }
        if (code == 401 && auth && !skipAuthRefresh) {
            val newTok = refreshToken(tok)
            if (!newTok.isNullOrBlank()) {
                return executeRaw(path, method, bodyJson, auth = true, tokenOverride = newTok, skipAuthRefresh = true)
            }
        }
        if (code !in 200..299) {
            val msg = runCatching {
                val el = json.parseToJsonElement(rawBody).jsonObject
                el["message"]?.jsonPrimitive?.content ?: el["error"]?.jsonPrimitive?.content
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Chyba komunikace ($code)"
            throw QeroApiError(code, msg)
        }
        return rawBody
    }

    companion object {
        const val QERO_TURNSTILE_SITE_KEY = "0x4AAAAAAGZ70riNbZbSsoDc"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun validateQeroPassword(password: String): String? {
            if (password.length !in 6..50) return "Heslo musí mít 6 až 50 znaků."
            if (password.toByteArray(Charsets.UTF_8).size > 72) return "Heslo může mít maximálně 72 bajtů."
            return null
        }

        private fun decodeJwtJson(token: String): JSONObject? = runCatching {
            val parts = token.split('.')
            if (parts.size < 2) return null
            val bytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            JSONObject(String(bytes, Charsets.UTF_8))
        }.getOrNull()

        private fun getJwtExpMs(token: String): Long? {
            val exp = decodeJwtJson(token)?.optDouble("exp", -1.0) ?: -1.0
            return if (exp > 0) (exp * 1000.0).toLong() else null
        }

        private fun hasJwtSessionId(token: String): Boolean =
            !decodeJwtJson(token)?.optString("sid", "").isNullOrBlank()

        private val subMilliRegex = Regex("\\.(\\d{3})\\d+")

        fun parseQeroTimestampMs(raw: String?): Long {
            if (raw.isNullOrBlank()) return 0L
            val trimmed = raw.trim()
            trimmed.toLongOrNull()?.let { num ->
                return if (num < 1_000_000_000_000L) num * 1000L else num
            }
            val normalized = trimmed
                .replace(Regex("^(\\d{4}-\\d{2}-\\d{2})\\s+"), "$1T")
                .replace(subMilliRegex, ".$1")
            return runCatching { Instant.parse(normalized).toEpochMilli() }
                .recoverCatching { OffsetDateTime.parse(normalized).toInstant().toEpochMilli() }
                .recoverCatching {
                    LocalDateTime.parse(normalized)
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
                .recoverCatching {
                    Instant.parse(trimmed).toEpochMilli()
                }
                .getOrDefault(0L)
        }

        fun formatQeroTime(raw: String?): String {
            val ms = parseQeroTimestampMs(raw)
            if (ms <= 0L) return ""
            val ldt = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime()
            return ldt.format(DateTimeFormatter.ofPattern("HH:mm"))
        }

        fun formatQeroDayKey(raw: String?): String {
            val ms = parseQeroTimestampMs(raw)
            if (ms <= 0L) return ""
            return Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        }

        fun formatQeroDayLabel(raw: String?): String {
            val ms = parseQeroTimestampMs(raw)
            if (ms <= 0L) return ""
            val d = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
            val today = LocalDate.now()
            return when (d) {
                today -> "Dnes"
                today.minusDays(1) -> "Včera"
                else -> "${d.dayOfMonth}. ${d.monthValue}. ${d.year}"
            }
        }

        fun initials(name: String?): String {
            val clean = name.orEmpty().trim()
            if (clean.isEmpty()) return "?"
            val parts = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
            return if (parts.size >= 2) "${parts[0][0]}${parts[1][0]}".uppercase()
            else clean.take(2).uppercase()
        }
    }
}
