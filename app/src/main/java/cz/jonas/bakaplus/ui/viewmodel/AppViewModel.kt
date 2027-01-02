package cz.jonas.bakaplus.ui.viewmodel

import android.content.SharedPreferences
import android.os.Build
import android.provider.Settings
import android.text.Html
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.jonas.bakaplus.BuildConfig
import cz.jonas.bakaplus.data.model.AbsenceData
import cz.jonas.bakaplus.data.model.AbsenceDetailsResponse
import cz.jonas.bakaplus.data.model.CentralUser
import cz.jonas.bakaplus.data.model.CertificateTerm
import cz.jonas.bakaplus.data.model.DashboardDataResponse
import cz.jonas.bakaplus.data.model.HistorySubjectGroup
import cz.jonas.bakaplus.data.model.HomeworkItem
import cz.jonas.bakaplus.data.model.KomensMessage
import cz.jonas.bakaplus.data.model.KomensMessageTypeRaw
import cz.jonas.bakaplus.data.model.LatestReleaseInfo
import cz.jonas.bakaplus.data.model.LegalTermsDocument
import cz.jonas.bakaplus.data.model.LinkChoice
import cz.jonas.bakaplus.data.model.LinkedSchoolAccount
import cz.jonas.bakaplus.data.model.MarkItem
import cz.jonas.bakaplus.data.model.MarkSubject
import cz.jonas.bakaplus.data.model.MessageAttachment
import cz.jonas.bakaplus.data.model.PedagogicalMeasure
import cz.jonas.bakaplus.data.model.SavedCentralAccount
import cz.jonas.bakaplus.data.model.SchoolInfo
import cz.jonas.bakaplus.data.model.SessionPayload
import cz.jonas.bakaplus.data.model.StravaCanteen
import cz.jonas.bakaplus.data.model.StravaMealItem
import cz.jonas.bakaplus.data.model.StravaMealStatus
import cz.jonas.bakaplus.data.model.StravaParsedData
import cz.jonas.bakaplus.data.model.StravaSummary
import cz.jonas.bakaplus.data.model.PinnedTransitConnection
import cz.jonas.bakaplus.data.model.TimetableDay
import cz.jonas.bakaplus.data.model.TransitConfig
import cz.jonas.bakaplus.data.model.TransitConnection
import cz.jonas.bakaplus.data.model.TransitRecentRoute
import cz.jonas.bakaplus.data.model.TransitStop
import cz.jonas.bakaplus.data.model.connectionKey
import cz.jonas.bakaplus.data.migration.LegacyWebViewMigration
import cz.jonas.bakaplus.data.network.ApiException
import cz.jonas.bakaplus.data.network.BffApiClient
import cz.jonas.bakaplus.data.network.NetworkException
import cz.jonas.bakaplus.data.qero.QeroManager
import cz.jonas.bakaplus.data.qero.QeroUiState
import cz.jonas.bakaplus.ui.components.ToastMessage
import cz.jonas.bakaplus.ui.components.ToastTone
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import cz.jonas.bakaplus.data.repository.AppThemeMode
import cz.jonas.bakaplus.data.repository.ALL_BOTTOM_NAV_TAB_IDS
import cz.jonas.bakaplus.data.repository.DEFAULT_BOTTOM_NAV_ORDER
import cz.jonas.bakaplus.data.repository.DashboardWidgetSize
import cz.jonas.bakaplus.data.repository.DashboardWidgetTile
import cz.jonas.bakaplus.data.repository.DashboardWidgetType
import cz.jonas.bakaplus.data.repository.DashboardWidgetsPrefs
import cz.jonas.bakaplus.data.repository.HIDEABLE_MENU_SECTION_KEYS
import cz.jonas.bakaplus.data.repository.MAX_BOTTOM_NAV_TABS
import cz.jonas.bakaplus.data.repository.MIN_BOTTOM_NAV_TABS
import cz.jonas.bakaplus.data.repository.REQUIRED_BOTTOM_NAV_TABS
import cz.jonas.bakaplus.data.repository.navTabLabel
import cz.jonas.bakaplus.data.repository.decodeStringListJson
import cz.jonas.bakaplus.data.repository.decodeWidgetLayoutJson
import cz.jonas.bakaplus.data.repository.encodeStringListJson
import cz.jonas.bakaplus.data.repository.encodeWidgetLayoutJson
import cz.jonas.bakaplus.data.repository.normalizeBottomNavOrder
import cz.jonas.bakaplus.data.repository.MainTab
import cz.jonas.bakaplus.data.repository.SettingsRepository
import cz.jonas.bakaplus.data.repository.SettingsRepositoryImpl
import cz.jonas.bakaplus.data.repository.StudentRepository
import cz.jonas.bakaplus.data.edupage.EdupageDirectClient
import cz.jonas.bakaplus.data.edupage.EdupageSessionStore
import cz.jonas.bakaplus.data.repository.StudentRepositoryImpl
import cz.jonas.bakaplus.notifications.AccountNotifConfig
import cz.jonas.bakaplus.notifications.LessonAlarmScheduler
import cz.jonas.bakaplus.notifications.NotificationPrefs
import cz.jonas.bakaplus.studentApp
import cz.jonas.bakaplus.widget.MealWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val CZ_DOT_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d.M.yyyy")

internal fun parseMarkDateMillis(raw: String?): Long {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty()) return 0L
    runCatching { return Instant.parse(s).toEpochMilli() }
    runCatching { return OffsetDateTime.parse(s).toInstant().toEpochMilli() }
    runCatching { return LocalDateTime.parse(s).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
    if (s.length >= 10 && s[4] == '-' && s[7] == '-') {
        runCatching {
            return LocalDate.parse(s.take(10)).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
    }
    val compact = s.replace(" ", "")
    runCatching {
        return LocalDate.parse(compact, CZ_DOT_DATE_FORMATTER).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    return 0L
}

sealed interface UiEffect {
    data class Toast(val message: String, val isError: Boolean = false) : UiEffect
    data class TriggerApkUpdate(val apkUrl: String) : UiEffect
}

@Immutable
data class UiHomework(
    val id: String,
    val subject: String,
    val plainText: String,
    val deadlineIso: String,
    val deadlineLabel: String,
    val formattedDate: String,
    val schoolYearTermLabel: String,
    val deadlineDaysDelta: Long,
    val isDone: Boolean,
    val isLocked: Boolean
)

@Immutable
data class UiKomensMessage(
    val raw: KomensMessage,
    val plainPreview: String,
    val plainFull: String,
    val formattedDate: String
)

@Immutable
data class UiMarkEntry(
    val raw: MarkItem,
    val displayGrade: String,
    val numericValue: Double?,
    val effectiveWeight: Double = raw.weight,
    val hasCustomWeight: Boolean = false,
    val isExcluded: Boolean = false,
    val isSimulated: Boolean = false
)

@Immutable
data class UiMarkSubject(
    val subjectName: String,
    val subjectAbbrev: String,
    val isPointsOnly: Boolean,
    val serverAverage: String,
    val computedAverage: String,
    val entries: List<UiMarkEntry>
)

enum class MenuSection(val title: String, val key: String) {
    MAIN("Menu", "main"),
    MARKS("Známky", "marks"),
    HOMEWORKS("Úkoly", "homeworks"),
    KOMENS("Komens", "komens"),
    HISTORY("Učivo", "history"),
    ABSENCE("Absence", "absence"),
    MEASURES("Opatření", "measures"),
    OMLUVENKY("Omluvenky", "omluvenky"),
    STRAVA("Jídelna", "strava"),
    TRANSIT("Spoje", "transit"),
    SETTINGS("Nastavení", "settings"),
    CHAT("Chat", "chat");

    companion object {
        val HIDEABLE_SECTIONS: List<MenuSection> = listOf(
            KOMENS, HISTORY, ABSENCE, MEASURES, OMLUVENKY, STRAVA, TRANSIT
        )
    }
}

@Immutable
data class TabNavRequest(
    val tabId: String,
    val seq: Long
)

@Immutable
data class NotificationDeepLink(
    val targetTab: String,
    val targetSubject: String? = null,
    val messageId: String? = null,
    val chatId: String? = null,
    val accountId: String? = null,
    val userId: String? = null,
    val seq: Long = System.nanoTime()
)

@Immutable
data class TransitSearchState(
    val fromStop: TransitStop? = null,
    val toStop: TransitStop? = null,
    val dateIso: String = "",
    val timeHm: String = "",
    val useNow: Boolean = true,
    val arriveBy: Boolean = false,
    val transportModes: String = "all",
    val maxTransfers: Int = -1,
    val connections: List<TransitConnection> = emptyList(),
    val idosUrl: String = "",
    val loading: Boolean = false,
    val loadingEarlier: Boolean = false,
    val loadingLater: Boolean = false,
    val canLoadEarlier: Boolean = true,
    val canLoadLater: Boolean = true,
    val prevCursor: String = "",
    val nextCursor: String = "",
    val error: String? = null,
    val hasSearched: Boolean = false,
    val queryNonce: Int = 0,
    val recentRoutes: List<TransitRecentRoute> = emptyList()
)

@Immutable
data class AppUiState(
    val isBootstrapped: Boolean = false,
    val isAuthenticated: Boolean = false,
    val isUnlocked: Boolean = true,
    val isGuest: Boolean = false,
    val centralUser: CentralUser? = null,
    val linkedAccounts: List<LinkedSchoolAccount> = emptyList(),
    val activeAccountId: String = "",
    val studentDisplayName: String = "",
    val schools: List<SchoolInfo> = emptyList(),
    val legalTerms: LegalTermsDocument? = null,
    val pendingLinkChoices: List<LinkChoice> = emptyList(),

    val activeMenuSection: MenuSection = MenuSection.MAIN,
    val savedCentralAccounts: List<SavedCentralAccount> = emptyList(),
    val primaryCentralUserId: String = "",
    val autoLoginEnabled: Boolean = true,
    val showAccountSwitcher: Boolean = false,
    val openAccountSwitcherOnSchoolManager: Boolean = false,
    val openTransitOnSettings: Boolean = false,
    val isAddingAccount: Boolean = false,
    val pendingDeepLink: NotificationDeepLink? = null,

    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isTimetableLoading: Boolean = false,
    val authLoading: Boolean = false,
    val authError: String? = null,

    val weekOffset: Int = 0,
    val isPermanentTimetable: Boolean = false,
    val timetableDays: List<TimetableDay> = emptyList(),

    val subjects: List<UiMarkSubject> = emptyList(),
    val overallAverage: String = "—",
    val customWeights: Map<String, Double> = emptyMap(),
    val activeHomeworks: List<UiHomework> = emptyList(),
    val historyHomeworks: List<UiHomework> = emptyList(),
    val pendingHomeworkCount: Int = 0,

    val receivedMessages: List<UiKomensMessage> = emptyList(),
    val sentMessages: List<UiKomensMessage> = emptyList(),
    val noticeboardMessages: List<UiKomensMessage> = emptyList(),
    val unreadMessagesCount: Int = 0,
    val isNoticeboardLoading: Boolean = false,
    val noticeboardError: String? = null,
    val komensMessageTypes: List<KomensMessageTypeRaw> = emptyList(),
    val komensMessageTypesLoading: Boolean = false,
    val komensSending: Boolean = false,
    val downloadingAttachmentId: String? = null,
    val canExcuse: Boolean = false,

    val certificates: List<CertificateTerm> = emptyList(),
    val absence: AbsenceData? = null,
    val isAbsenceDetailsLoading: Boolean = false,
    val measures: List<PedagogicalMeasure> = emptyList(),
    val stravaCanteens: List<StravaCanteen> = emptyList(),
    val stravaSummary: StravaSummary = StravaSummary(),
    val stravaData: StravaParsedData? = null,
    val stravaChanges: Map<String, Int> = emptyMap(),
    val stravaLoading: Boolean = false,
    val stravaSaving: Boolean = false,
    val stravaStagingVeta: String? = null,
    val historySubjects: List<HistorySubjectGroup> = emptyList(),
    val historyLoading: Boolean = false,
    val excuseSubmitting: Boolean = false,

    val transitConfig: TransitConfig = TransitConfig(),
    val transitMode: String = "after_school",
    val transitModeManual: Boolean = false,
    val transitTargetArriveBy: Boolean = false,
    val transitTargetIso: String = "",
    val transitContextLabel: String = "",
    val transitConnections: List<TransitConnection> = emptyList(),
    val transitIdosUrl: String = "",
    val transitLoading: Boolean = false,
    val transitLoadingEarlier: Boolean = false,
    val transitLoadingLater: Boolean = false,
    val transitCanLoadEarlier: Boolean = true,
    val transitCanLoadLater: Boolean = true,
    val transitError: String? = null,
    val transitHasManualAnchor: Boolean = false,
    val transitPrevCursor: String = "",
    val transitNextCursor: String = "",
    val recommendedTransit: TransitConnection? = null,
    val pinnedTransit: PinnedTransitConnection? = null,
    val transitScheduleVersion: Int = 0,
    val transitSearch: TransitSearchState = TransitSearchState(),

    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val defaultTab: MainTab = MainTab.TIMETABLE,
    val defaultTabId: String = "dashboard",
    val defaultMarksView: String = "subjects",
    val colorMarks: Boolean = false,
    val chatPlacement: String = "menu",
    val hiddenMenuSections: Set<String> = emptySet(),
    val bottomNavOrder: List<String> = DEFAULT_BOTTOM_NAV_ORDER,
    val hapticsEnabled: Boolean = true,
    val enableBlur: Boolean = false,
    val biometricLock: Boolean = false,
    val privacyBlur: Boolean = false,
    val isPrivacyBlurred: Boolean = false,
    val blurName: Boolean = false,
    val customDisplayName: String = "",
    val showRecordedHighlight: Boolean = true,
    val hideTips: Boolean = false,
    val includePointMarks: Boolean = false,
    val defaultSimWeight: Int = 1,
    val widgetsPrefs: DashboardWidgetsPrefs = DashboardWidgetsPrefs(),
    val notifConfig: AccountNotifConfig = AccountNotifConfig(),
    val latestRelease: LatestReleaseInfo? = null,
    val showUpdateModal: Boolean = false,
    val updateProgress: Int? = null,
    val pendingResetPasswordToken: String? = null,
    val devVerificationCode: String? = null,
    val isOnline: Boolean = true
)

class AppViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val settings: SettingsRepository = SettingsRepositoryImpl(studentApp)
    private val bffApi = BffApiClient(studentApp.httpClient, networkMonitor = studentApp.networkMonitor)
    private val edupageDirectClient = EdupageDirectClient(
        baseHttpClient = studentApp.httpClient,
        sessionStore = EdupageSessionStore(studentApp),
        cache = studentApp.registryCache
    )
    private val repo: StudentRepository = StudentRepositoryImpl(
        context = studentApp,
        api = bffApi,
        cache = studentApp.registryCache,
        edupageDirect = edupageDirectClient
    )
    private val jsonCodec = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

    val qeroManager: QeroManager = QeroManager(
        httpClient = studentApp.httpClient,
        bffApi = bffApi,
        settings = settings,
        scope = viewModelScope,
        networkMonitor = studentApp.networkMonitor,
        onToast = ::notifyToast,
        onClearNotification = { chatId ->
            if (chatId == null) {
                cz.jonas.bakaplus.notifications.QeroNotificationHelper.cancelAll(studentApp)
            } else {
                cz.jonas.bakaplus.notifications.QeroNotificationHelper.cancelForChat(studentApp, chatId)
            }
        },
        onIncomingNotification = { notif ->
            val chatId = notif.chatId?.trim().orEmpty()
            if (notif.type.equals("MESSAGE", ignoreCase = true) &&
                chatId.isNotBlank() &&
                !cz.jonas.bakaplus.notifications.QeroNotificationHelper.isChatMuted(studentApp, chatId)
            ) {
                val notifId = cz.jonas.bakaplus.notifications.QeroNotificationHelper.notificationIdForChat(chatId)
                val ts = cz.jonas.bakaplus.data.qero.QeroManager.parseQeroTimestampMs(notif.createdAt)
                    .takeIf { it > 0L } ?: System.currentTimeMillis()
                viewModelScope.launch(Dispatchers.IO) {
                    cz.jonas.bakaplus.notifications.QeroNotificationHelper.showChatMessageNotification(
                        context = studentApp,
                        chatId = chatId,
                        messageId = notif.messageId.orEmpty(),
                        rawTitle = notif.title,
                        body = notif.body.orEmpty(),
                        timestampMs = ts,
                        pendingIntent = cz.jonas.bakaplus.notifications.QeroNotificationHelper.buildContentPendingIntent(
                            context = studentApp,
                            chatId = chatId,
                            notifId = notifId,
                            messageId = notif.messageId,
                            userId = qeroManager.currentStudentUserId ?: _uiState.value.centralUser?.id
                        )
                    )
                }
            }
        }
    )
    val qeroState: StateFlow<QeroUiState> = qeroManager.state

    private val dataMutex = Mutex()
    private var refreshJob: Job? = null
    private var timetableJob: Job? = null
    private var historyJob: Job? = null
    private var transitSearchMainJob: Job? = null
    private var transitSearchPageJob: Job? = null
    private var transitLoadJob: Job? = null
    private var lastTransitFetchAtMs: Long = 0L
    private var lastTransitFetchKey: String = ""
    private var switchCentralJob: Job? = null
    private var bootedOffline: Boolean = false

    private var rawDashboard: DashboardDataResponse? = null
    private val excludedMarkKeys = mutableMapOf<String, Set<Int>>()
    private val simulatedMarks = mutableMapOf<String, List<Pair<Double, Double>>>()
    private var customWeightsMap = mutableMapOf<String, Double>()
    private var manualTransitAnchorIso: String? = null
    private var manualTransitAnchorMode: String? = null
    private var dismissedUpdateVersion: String? = null

    private val _uiState = MutableStateFlow(readInitialSettingsState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val _effects = Channel<UiEffect>(Channel.BUFFERED)
    val effects: Flow<UiEffect> = _effects.receiveAsFlow()

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        syncSettingsIntoState()
    }

    init {
        settings.registerListener(prefsListener)
        viewModelScope.launch {
            var prevOnline = studentApp.networkMonitor.checkOnlineNow()
            var offlineUiJob: Job? = null
            studentApp.networkMonitor.isOnline.collect { online ->
                val wasOnline = prevOnline
                prevOnline = online
                qeroManager.onNetworkChanged(online)
                if (online) {
                    offlineUiJob?.cancel()
                    offlineUiJob = null
                    _uiState.update { it.copy(isOnline = true) }
                    if (!wasOnline && _uiState.value.isAuthenticated &&
                        (bootedOffline || rawDashboard == null)
                    ) {
                        bootedOffline = false
                        refreshAll(silent = true)
                    }
                } else {
                    // Debounce transient offline flickers on wake-up / resume before flipping UI state or showing offline toast.
                    offlineUiJob?.cancel()
                    offlineUiJob = viewModelScope.launch {
                        kotlinx.coroutines.delay(1800L)
                        if (!studentApp.networkMonitor.checkOnlineNow()) {
                            _uiState.update { it.copy(isOnline = false) }
                            if (wasOnline && _uiState.value.isAuthenticated) {
                                if (rawDashboard != null || _uiState.value.timetableDays.isNotEmpty()) {
                                    notifyToast("Offline · uložená data")
                                } else {
                                    notifyToast("Jsi offline", true)
                                }
                            }
                        }
                    }
                }
            }
        }
        bootstrap()
    }

    override fun onCleared() {
        settings.unregisterListener(prefsListener)
    }

    private fun loadSavedCentralAccounts(): List<SavedCentralAccount> = runCatching {
        val raw = settings.savedCentralAccountsJson
        if (raw.isBlank()) emptyList()
        else jsonCodec.decodeFromString(ListSerializer(SavedCentralAccount.serializer()), raw)
    }.getOrDefault(emptyList())

    private fun saveSavedCentralAccounts(list: List<SavedCentralAccount>) {
        runCatching {
            settings.savedCentralAccountsJson = jsonCodec.encodeToString(ListSerializer(SavedCentralAccount.serializer()), list)
        }
        _uiState.update { it.copy(savedCentralAccounts = list) }
    }

    private fun loadTransitConfig(userId: String): TransitConfig = runCatching {
        val raw = settings.getTransitConfigJson(userId)
        if (raw.isBlank()) TransitConfig()
        else jsonCodec.decodeFromString(TransitConfig.serializer(), raw)
    }.getOrDefault(TransitConfig())

    private fun loadRecentTransitRoutes(userId: String): List<TransitRecentRoute> = runCatching {
        val raw = settings.getRecentTransitRoutesJson(userId)
        if (raw.isBlank()) emptyList()
        else jsonCodec.decodeFromString(ListSerializer(TransitRecentRoute.serializer()), raw)
    }.getOrDefault(emptyList())

    private fun saveRecentTransitRoute(from: TransitStop, to: TransitStop) {
        if (from.id.isBlank() || to.id.isBlank()) return
        val userId = _uiState.value.centralUser?.id ?: settings.activeUserId
        val cur = _uiState.value.transitSearch.recentRoutes
        val updated = (listOf(TransitRecentRoute(from = from, to = to)) + cur.filterNot {
            it.from.id == from.id && it.to.id == to.id
        }).take(5)
        runCatching {
            settings.setRecentTransitRoutesJson(
                userId,
                jsonCodec.encodeToString(ListSerializer(TransitRecentRoute.serializer()), updated)
            )
        }
        _uiState.update { it.copy(transitSearch = it.transitSearch.copy(recentRoutes = updated)) }
    }

    fun isPinnedTransitValid(pinned: PinnedTransitConnection?): Boolean {
        if (pinned == null || pinned.key.isBlank()) return false
        if (pinned.dateIso != LocalDate.now().toString()) return false
        val depIso = pinned.connection.firstBoardTime.ifBlank { pinned.connection.startTime }
        val ts = runCatching { Instant.parse(depIso) }.getOrNull() ?: return false
        return !ts.isBefore(Instant.now().minusSeconds(300))
    }

    private fun loadPinnedTransit(userId: String): PinnedTransitConnection? {
        val raw = settings.getPinnedTransitJson(userId)
        if (raw.isBlank()) return null
        val parsed = runCatching {
            jsonCodec.decodeFromString(PinnedTransitConnection.serializer(), raw)
        }.getOrNull()
        return if (isPinnedTransitValid(parsed)) parsed else {
            settings.setPinnedTransitJson(userId, "")
            null
        }
    }

    fun pinTransitConnection(conn: TransitConnection) {
        val key = conn.connectionKey()
        val cur = _uiState.value.pinnedTransit
        if (cur != null && cur.key == key && isPinnedTransitValid(cur)) {
            unpinTransitConnection(showToast = true)
            return
        }
        val userId = _uiState.value.centralUser?.id ?: settings.activeUserId
        val pinned = PinnedTransitConnection(
            dateIso = LocalDate.now().toString(),
            mode = _uiState.value.transitMode,
            key = key,
            connection = conn
        )
        runCatching {
            settings.setPinnedTransitJson(userId, jsonCodec.encodeToString(PinnedTransitConnection.serializer(), pinned))
        }
        _uiState.update { it.copy(pinnedTransit = pinned) }
        val depIso = conn.firstBoardTime.ifBlank { conn.startTime }
        val clock = runCatching {
            val zdt = Instant.parse(depIso).atZone(ZoneId.systemDefault())
            "${zdt.hour}:${zdt.minute.toString().padStart(2, '0')}"
        }.getOrDefault("")
        notifyToast(if (clock.isNotBlank()) "Vybrán spoj v $clock" else "Spoj vybrán na dnešek")
    }

    fun unpinTransitConnection(showToast: Boolean = true) {
        val userId = _uiState.value.centralUser?.id ?: settings.activeUserId
        settings.setPinnedTransitJson(userId, "")
        _uiState.update { it.copy(pinnedTransit = null) }
        if (showToast) notifyToast("Výběr spoje zrušen")
    }

    private fun loadCustomWeights(accountId: String): Map<String, Double> = runCatching {
        val raw = settings.getCustomWeightsJson(accountId)
        if (raw.isBlank()) return@runCatching emptyMap()
        val obj = JSONObject(raw)
        buildMap {
            obj.keys().forEach { k ->
                val v = obj.optDouble(k, Double.NaN)
                if (!v.isNaN() && v > 0.0) put(k, v)
            }
        }
    }.getOrDefault(emptyMap())

    private fun saveCustomWeights(accountId: String, map: Map<String, Double>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> if (v > 0.0) obj.put(k, v) }
        settings.setCustomWeightsJson(accountId, obj.toString())
    }

    fun customWeightKey(subjectName: String, mark: MarkItem): String =
        "${subjectName}_${mark.desc}_${mark.date.orEmpty()}"

    private fun flushAccountData(
        nextDisplayName: String = "",
        keepMenuOpen: Boolean = false,
        clearCentralUser: Boolean = false
    ) {
        settingsSyncJob?.cancel()
        hasPendingLocalSettingsSync = false
        refreshJob?.cancel()
        timetableJob?.cancel()
        historyJob?.cancel()
        transitLoadJob?.cancel()
        lastTransitFetchAtMs = 0L
        lastTransitFetchKey = ""
        rawDashboard = null
        excludedMarkKeys.clear()
        simulatedMarks.clear()
        customWeightsMap.clear()
        cachedUpcomingTimetableByDate.clear()
        _uiState.update {
            it.copy(
                centralUser = if (clearCentralUser) null else it.centralUser,
                linkedAccounts = if (clearCentralUser) emptyList() else it.linkedAccounts,
                transitConfig = if (clearCentralUser) TransitConfig() else it.transitConfig,
                showAccountSwitcher = false,
                isLoading = true,
                isRefreshing = false,
                isTimetableLoading = true,
                activeMenuSection = if (keepMenuOpen) it.activeMenuSection else MenuSection.MAIN,
                studentDisplayName = nextDisplayName,
                weekOffset = 0,
                isPermanentTimetable = false,
                timetableDays = emptyList(),
                subjects = emptyList(),
                overallAverage = "—",
                customWeights = emptyMap(),
                activeHomeworks = emptyList(),
                historyHomeworks = emptyList(),
                pendingHomeworkCount = 0,
                receivedMessages = emptyList(),
                sentMessages = emptyList(),
                noticeboardMessages = emptyList(),
                unreadMessagesCount = 0,
                isNoticeboardLoading = false,
                noticeboardError = null,
                komensMessageTypes = emptyList(),
                downloadingAttachmentId = null,
                canExcuse = false,
                certificates = emptyList(),
                absence = null,
                isAbsenceDetailsLoading = false,
                measures = emptyList(),
                stravaData = null,
                stravaChanges = emptyMap(),
                stravaStagingVeta = null,
                historySubjects = emptyList(),
                historyLoading = false,
                transitConnections = emptyList(),
                transitError = null,
                transitLoading = false,
                transitLoadingEarlier = false,
                transitLoadingLater = false,
                transitCanLoadEarlier = true,
                transitCanLoadLater = true,
                transitContextLabel = "",
                transitModeManual = false,
                transitTargetArriveBy = false,
                transitTargetIso = "",
                transitPrevCursor = "",
                transitNextCursor = "",
                recommendedTransit = null,
                pinnedTransit = null,
                transitSearch = TransitSearchState()
            )
        }
    }

    private fun readInitialSettingsState(): AppUiState {
        val token = settings.sessionToken
        val lock = settings.biometricLock && token.isNotBlank()
        val savedAccounts = loadSavedCentralAccounts()
        val userId = settings.activeUserId
        val initialAccId = settings.activeAccountId
        val initialWeights = loadCustomWeights(initialAccId)
        val initialTransitCfg = loadTransitConfig(userId)
        customWeightsMap = initialWeights.toMutableMap()
        return AppUiState(
            isAuthenticated = token.isNotBlank(),
            isUnlocked = !lock,
            isGuest = settings.isGuestSession,
            activeAccountId = initialAccId,
            savedCentralAccounts = savedAccounts,
            primaryCentralUserId = settings.primaryCentralUserId,
            autoLoginEnabled = settings.autoLoginEnabled,
            customWeights = initialWeights,
            transitConfig = initialTransitCfg,
            transitMode = resolveAutoTransitMode(initialTransitCfg, emptyList()),
            pinnedTransit = loadPinnedTransit(userId),
            transitSearch = TransitSearchState(recentRoutes = loadRecentTransitRoutes(userId)),
            themeMode = settings.themeMode,
            defaultTab = settings.defaultTab,
            defaultTabId = settings.defaultTabId,
            defaultMarksView = settings.defaultMarksView,
            colorMarks = settings.colorMarks,
            chatPlacement = settings.chatPlacement,
            hiddenMenuSections = settings.hiddenMenuSections,
            bottomNavOrder = settings.bottomNavOrder,
            hapticsEnabled = settings.hapticsEnabled,
            enableBlur = settings.enableBlur,
            biometricLock = settings.biometricLock,
            privacyBlur = settings.privacyBlur,
            isPrivacyBlurred = settings.privacyBlur,
            blurName = settings.blurName,
            customDisplayName = settings.customDisplayName,
            showRecordedHighlight = settings.showRecordedHighlight,
            hideTips = settings.hideTips,
            includePointMarks = settings.includePointMarks,
            defaultSimWeight = settings.defaultSimWeight,
            widgetsPrefs = settings.widgetsPrefs,
            notifConfig = NotificationPrefs.getForActiveAccount(settings.prefs),
            isOnline = studentApp.networkMonitor.checkOnlineNow()
        )
    }

    private fun syncSettingsIntoState() {
        _uiState.update {
            val effAccId = it.activeAccountId.ifBlank { settings.activeAccountId }
            val effUserId = it.centralUser?.id.orEmpty().ifBlank { settings.activeUserId }
            it.copy(
                themeMode = settings.themeMode,
                defaultTab = settings.defaultTab,
                defaultTabId = settings.defaultTabId,
                defaultMarksView = settings.defaultMarksView,
                colorMarks = settings.colorMarks,
                chatPlacement = settings.chatPlacement,
                hiddenMenuSections = settings.hiddenMenuSections,
                bottomNavOrder = settings.bottomNavOrder,
                hapticsEnabled = settings.hapticsEnabled,
                enableBlur = settings.enableBlur,
                biometricLock = settings.biometricLock,
                privacyBlur = settings.privacyBlur,
                isPrivacyBlurred = if (it.privacyBlur != settings.privacyBlur) settings.privacyBlur else it.isPrivacyBlurred,
                blurName = settings.blurName,
                customDisplayName = settings.customDisplayName,
                showRecordedHighlight = settings.showRecordedHighlight,
                hideTips = settings.hideTips,
                includePointMarks = settings.includePointMarks,
                defaultSimWeight = settings.defaultSimWeight,
                widgetsPrefs = settings.widgetsPrefs,
                primaryCentralUserId = settings.primaryCentralUserId,
                autoLoginEnabled = settings.autoLoginEnabled,
                notifConfig = NotificationPrefs.getForAccount(settings.prefs, effAccId, effUserId)
            )
        }
    }

    fun openMenuSection(section: MenuSection) {
        _uiState.update { it.copy(activeMenuSection = section) }
        ensureMenuSectionLoaded(section)
    }

    fun ensureMenuSectionLoaded(section: MenuSection) {
        when (section) {
            MenuSection.KOMENS -> {
                if (_uiState.value.receivedMessages.isEmpty() && !_uiState.value.isLoading && !_uiState.value.isRefreshing) {
                    refreshAll(silent = true)
                }
                if (_uiState.value.komensMessageTypes.isEmpty()) loadKomensMessageTypes()
            }
            MenuSection.ABSENCE -> {
                if (_uiState.value.absence?.dailyDetails.isNullOrEmpty()) loadAbsenceDetails()
            }
            MenuSection.OMLUVENKY -> {
                if (_uiState.value.komensMessageTypes.isEmpty()) loadKomensMessageTypes()
                if (_uiState.value.absence == null && !_uiState.value.isLoading && !_uiState.value.isRefreshing) {
                    refreshAll(silent = true)
                }
            }
            MenuSection.HISTORY -> if (_uiState.value.historySubjects.isEmpty()) loadHistory()
            MenuSection.STRAVA -> {
                val st = _uiState.value
                val activeProvider = st.linkedAccounts.firstOrNull { it.id == st.activeAccountId }?.provider ?: "bakalari"
                if (st.stravaData == null && (st.stravaSummary.isLinked || activeProvider == "edupage")) {
                    loadStravaMenu()
                }
            }
            MenuSection.TRANSIT -> {
                val cfg = _uiState.value.transitConfig
                if (cfg.fromStop != null && cfg.toStop != null && _uiState.value.transitConnections.isEmpty()) {
                    loadTransitConnections()
                }
            }
            else -> Unit
        }
    }

    fun onNavSlotVisited(slotId: String) {
        val sec = when (slotId) {
            "komens" -> MenuSection.KOMENS
            "absence" -> MenuSection.ABSENCE
            "omluvenky" -> MenuSection.OMLUVENKY
            "history" -> MenuSection.HISTORY
            "strava" -> MenuSection.STRAVA
            "transit" -> MenuSection.TRANSIT
            else -> return
        }
        ensureMenuSectionLoaded(sec)
    }

    fun closeMenuSection() {
        _uiState.update { it.copy(activeMenuSection = MenuSection.MAIN, openTransitOnSettings = false) }
    }

    fun requestTransitSettingsTab() {
        _uiState.update { it.copy(openTransitOnSettings = true) }
    }

    fun consumeTransitSettingsTab() {
        _uiState.update { it.copy(openTransitOnSettings = false) }
    }

    fun openAccountSwitcher() {
        _uiState.update { it.copy(showAccountSwitcher = true, openAccountSwitcherOnSchoolManager = false) }
    }

    fun openSchoolLinkSheet() {
        preloadSchools()
        _uiState.update { it.copy(showAccountSwitcher = true, openAccountSwitcherOnSchoolManager = true) }
    }

    fun closeAccountSwitcher() {
        _uiState.update { it.copy(showAccountSwitcher = false, openAccountSwitcherOnSchoolManager = false) }
    }

    fun startAddAccount() {
        _uiState.update { it.copy(showAccountSwitcher = false, isAddingAccount = true, authError = null) }
        preloadSchools()
    }

    fun cancelAddAccount() {
        _uiState.update { it.copy(isAddingAccount = false, authError = null) }
    }

    fun setChatPlacement(placement: String) {
        val norm = if (placement in setOf("navbar", "menu", "hidden")) placement else "menu"
        val currentTabs = settings.bottomNavOrder.toMutableList()
        if (norm == "navbar" && "chat" !in currentTabs) {
            if (currentTabs.size >= MAX_BOTTOM_NAV_TABS) {
                notifyToast("Spodní lišta je plná (max $MAX_BOTTOM_NAV_TABS) – nejdřív odeber jinou záložku", true)
                return
            }
            val menuPos = currentTabs.indexOf("menu")
            if (menuPos >= 0) currentTabs.add(menuPos, "chat") else currentTabs.add("chat")
        } else if (norm != "navbar" && "chat" in currentTabs) {
            currentTabs.remove("chat")
        }
        val normalizedTabs = normalizeBottomNavOrder(currentTabs)
        settings.chatPlacement = norm
        settings.bottomNavOrder = normalizedTabs
        val currentDefault = settings.defaultTabId
        val nextDefaultId = if (currentDefault in normalizedTabs) currentDefault else "dashboard"
        if (nextDefaultId != currentDefault) {
            settings.defaultTabId = nextDefaultId
        }
        _uiState.update { state ->
            val nextSection = if (norm != "menu" && state.activeMenuSection == MenuSection.CHAT) MenuSection.MAIN else state.activeMenuSection
            state.copy(
                chatPlacement = norm,
                bottomNavOrder = normalizedTabs,
                defaultTabId = nextDefaultId,
                defaultTab = MainTab.fromId(nextDefaultId),
                activeMenuSection = nextSection
            )
        }
        val label = when (norm) {
            "navbar" -> "V dolní liště"
            "menu" -> "V menu"
            else -> "Skrytý"
        }
        notifyToast("Umístění chatu: $label")
        scheduleCloudSettingsSync()
    }

    fun setMenuSectionHidden(section: MenuSection, hidden: Boolean) {
        if (section == MenuSection.CHAT && hidden) {
            setChatPlacement("hidden")
            return
        }
        if (section.key !in HIDEABLE_MENU_SECTION_KEYS) return
        val next = settings.hiddenMenuSections.toMutableSet().apply {
            if (hidden) add(section.key) else remove(section.key)
        }.toSet()
        settings.hiddenMenuSections = next
        _uiState.update { state ->
            val nextSection = if (hidden && state.activeMenuSection == section) MenuSection.MAIN else state.activeMenuSection
            state.copy(hiddenMenuSections = next, activeMenuSection = nextSection)
        }
        notifyToast(
            if (hidden) "${section.title} skryto z menu (zapneš v Nastavení)"
            else "${section.title} zobrazeno v menu"
        )
        scheduleCloudSettingsSync()
    }

    fun showAllMenuSections() {
        settings.hiddenMenuSections = emptySet()
        _uiState.update { it.copy(hiddenMenuSections = emptySet()) }
        notifyToast("Všechny stránky v Menu zobrazeny")
        scheduleCloudSettingsSync()
    }

    fun setBottomNavOrder(order: List<String>, toastMessage: String? = null) {
        val normalized = normalizeBottomNavOrder(order)
        settings.bottomNavOrder = normalized
        val nextChatPlacement = when {
            "chat" in normalized && settings.chatPlacement != "navbar" -> "navbar"
            "chat" !in normalized && settings.chatPlacement == "navbar" -> "menu"
            else -> settings.chatPlacement
        }
        if (nextChatPlacement != settings.chatPlacement) {
            settings.chatPlacement = nextChatPlacement
        }
        val currentDefault = settings.defaultTabId
        val nextDefaultId = if (currentDefault in normalized) currentDefault else "dashboard"
        if (nextDefaultId != currentDefault) {
            settings.defaultTabId = nextDefaultId
        }
        _uiState.update { state ->
            val nextSection = if (nextChatPlacement == "navbar" && state.activeMenuSection == MenuSection.CHAT) {
                MenuSection.MAIN
            } else {
                state.activeMenuSection
            }
            state.copy(
                bottomNavOrder = normalized,
                chatPlacement = nextChatPlacement,
                defaultTabId = nextDefaultId,
                defaultTab = MainTab.fromId(nextDefaultId),
                activeMenuSection = nextSection
            )
        }
        if (!toastMessage.isNullOrBlank()) notifyToast(toastMessage)
        scheduleCloudSettingsSync()
    }

    fun toggleBottomNavTab(tabId: String) {
        if (tabId !in ALL_BOTTOM_NAV_TAB_IDS || tabId in REQUIRED_BOTTOM_NAV_TABS) return
        val current = _uiState.value.bottomNavOrder
        if (tabId in current) {
            if (current.size <= MIN_BOTTOM_NAV_TABS) return
            setBottomNavOrder(current.filterNot { it == tabId }, "Odebráno ze spodní lišty")
        } else {
            if (current.size >= MAX_BOTTOM_NAV_TABS) {
                notifyToast("Spodní lišta je plná (max $MAX_BOTTOM_NAV_TABS) – uprav v Nastavení", true)
                return
            }
            val next = current.toMutableList()
            val menuPos = next.indexOf("menu")
            if (menuPos >= 0) next.add(menuPos, tabId) else next.add(tabId)
            setBottomNavOrder(next, "Připnuto do spodní lišty")
        }
    }

    fun resetBottomNavOrder() {
        setBottomNavOrder(DEFAULT_BOTTOM_NAV_ORDER, "Výchozí spodní lišta obnovena")
    }

    private fun effectiveDefaultTabId(): String {
        val st = _uiState.value
        val def = settings.defaultTabId
        val allowed = def in settings.bottomNavOrder && when (def) {
            "chat", "transit" -> !settings.isGuestSession && !st.isGuest
            "omluvenky" -> st.canExcuse
            else -> true
        }
        return if (allowed) def else "dashboard"
    }

    fun initialMainPage(): Int = MainTab.fromId(currentMainTabId()).index

    fun recordActiveTabId(tabId: String) {
        if (tabId !in ALL_BOTTOM_NAV_TAB_IDS) return
        savedStateHandle[KEY_SELECTED_TAB_ID] = tabId
        val mainTab = MainTab.entries.firstOrNull { it.id == tabId }
        if (mainTab != null) {
            selectMainPage(mainTab.index)
        }
    }

    fun currentMainTabId(): String {
        val savedId = savedStateHandle.get<String>(KEY_SELECTED_TAB_ID)
        if (!savedId.isNullOrBlank() && savedId in ALL_BOTTOM_NAV_TAB_IDS && savedId in settings.bottomNavOrder) {
            return savedId
        }
        return effectiveDefaultTabId()
    }

    private var nextTabNavSeq = 1L
    private val _pendingTabNav = MutableStateFlow<TabNavRequest?>(null)
    val pendingTabNav: StateFlow<TabNavRequest?> = _pendingTabNav.asStateFlow()

    fun consumeTabNavRequest(seq: Long) {
        _pendingTabNav.update { cur -> if (cur?.seq == seq) null else cur }
    }

    private val _toasts = MutableStateFlow<List<ToastMessage>>(emptyList())
    val toasts: StateFlow<List<ToastMessage>> = _toasts.asStateFlow()
    private var nextToastSeq = 1L
    private var lastToastText = ""
    private var lastToastAtMs = 0L

    fun selectMainPage(page: Int) {
        savedStateHandle[KEY_SELECTED_PAGE] = page.coerceIn(0, MainTab.entries.lastIndex)
    }

    fun selectMainTabById(tabId: String) {
        val normalized = if (tabId in ALL_BOTTOM_NAV_TAB_IDS) tabId else "dashboard"
        recordActiveTabId(normalized)
        _pendingTabNav.value = TabNavRequest(normalized, nextTabNavSeq++)
    }

    private fun isTabPinnedAndVisible(tabId: String, state: AppUiState): Boolean {
        if (tabId !in state.bottomNavOrder) return false
        return when (tabId) {
            "chat", "transit" -> !state.isGuest
            "omluvenky" -> state.canExcuse
            else -> true
        }
    }

    private fun openTabOrMenuSection(tabId: String, section: MenuSection, state: AppUiState) {
        if (isTabPinnedAndVisible(tabId, state)) {
            closeMenuSection()
            selectMainTabById(tabId)
            ensureMenuSectionLoaded(section)
        } else {
            openMenuSection(section)
            selectMainTabById("menu")
        }
    }

    fun openMarksForSubject(subject: String) {
        val cleanSubject = subject.trim().takeIf { it.isNotBlank() }
        openTabOrMenuSection("marks", MenuSection.MARKS, _uiState.value)
        _uiState.update {
            it.copy(
                pendingDeepLink = NotificationDeepLink(
                    targetTab = "marks",
                    targetSubject = cleanSubject
                )
            )
        }
    }

    fun handleNotificationDeepLink(
        targetTab: String,
        targetSubject: String? = null,
        messageId: String? = null,
        chatId: String? = null,
        accountId: String? = null,
        userId: String? = null
    ) {
        val state = _uiState.value
        val rawTab = targetTab.trim().lowercase()
        val rawSubject = targetSubject?.trim().orEmpty()
        val cleanTab = if (rawTab == "komens" || (rawTab == "menu" && rawSubject.startsWith("komens", ignoreCase = true))) {
            "komens"
        } else {
            rawTab
        }
        val cleanChatId = chatId?.trim()?.takeIf { it.isNotBlank() }
        val resolvedUserId = userId?.trim()?.takeIf { it.isNotBlank() }
            ?: if (cleanTab == "chat" && cleanChatId != null) {
                cz.jonas.bakaplus.notifications.QeroNotificationHelper.lookupChatOwnerUserId(studentApp, cleanChatId)
            } else {
                null
            }
        val switchingCentral = !resolvedUserId.isNullOrBlank() &&
            resolvedUserId != state.centralUser?.id &&
            state.savedCentralAccounts.any { it.userId == resolvedUserId }

        if (switchingCentral) {
            switchCentralAccount(
                userId = resolvedUserId!!,
                targetTabOverride = cleanTab,
                keepMenuOpen = (cleanTab == "chat" && state.activeMenuSection == MenuSection.CHAT)
            )
        } else if (!accountId.isNullOrBlank() && accountId != state.activeAccountId && state.linkedAccounts.any { it.id == accountId }) {
            switchAccount(accountId)
        } else {
            refreshAll(silent = true)
        }

        val resolvedMsgId = messageId?.trim()?.takeIf { it.isNotBlank() }
            ?: rawSubject.takeIf { it.startsWith("komens:", ignoreCase = true) }
                ?.substringAfter(":")
                ?.trim()
                ?.takeIf { it.isNotBlank() }

        if (!switchingCentral) {
            when (cleanTab) {
                "komens" -> openTabOrMenuSection("komens", MenuSection.KOMENS, state)
                "absence" -> openTabOrMenuSection("absence", MenuSection.ABSENCE, state)
                "transit" -> openTabOrMenuSection("transit", MenuSection.TRANSIT, state)
                "strava" -> openTabOrMenuSection("strava", MenuSection.STRAVA, state)
                "history" -> openTabOrMenuSection("history", MenuSection.HISTORY, state)
                "measures" -> openTabOrMenuSection("measures", MenuSection.MEASURES, state)
                "omluvenky" -> openTabOrMenuSection("omluvenky", MenuSection.OMLUVENKY, state)
                "chat" -> openTabOrMenuSection("chat", MenuSection.CHAT, state)
                "marks" -> openTabOrMenuSection("marks", MenuSection.MARKS, state)
                "homeworks" -> openTabOrMenuSection("homeworks", MenuSection.HOMEWORKS, state)
                "dashboard", "menu" -> {
                    closeMenuSection()
                    selectMainTabById(cleanTab)
                }
                else -> {
                    closeMenuSection()
                    selectMainTabById("dashboard")
                }
            }
        }

        _uiState.update {
            it.copy(
                pendingDeepLink = NotificationDeepLink(
                    targetTab = cleanTab,
                    targetSubject = rawSubject.takeIf { s -> s.isNotBlank() && !s.startsWith("komens", ignoreCase = true) },
                    messageId = resolvedMsgId,
                    chatId = cleanChatId,
                    accountId = accountId?.takeIf { s -> s.isNotBlank() },
                    userId = resolvedUserId
                )
            )
        }
    }

    fun consumeDeepLink() {
        _uiState.update { it.copy(pendingDeepLink = null) }
    }

    fun dismissToast(id: Long) {
        _toasts.update { list -> list.filterNot { it.id == id } }
    }

    fun setUnlocked(unlocked: Boolean) {
        _uiState.update { it.copy(isUnlocked = unlocked) }
    }

    fun bootstrap() {
        viewModelScope.launch {
            val migrated = LegacyWebViewMigration.migrateIfNeeded(studentApp, settings)
            if (migrated) {
                val initialAccId = settings.activeAccountId
                customWeightsMap = loadCustomWeights(initialAccId).toMutableMap()
                _uiState.value = readInitialSettingsState()
            }
            val savedAccounts = loadSavedCentralAccounts()
            val multiAccount = savedAccounts.size > 1
            var token = settings.sessionToken
            val prevActiveUserId = settings.activeUserId
            val primaryId = settings.primaryCentralUserId
            val autoLoginAllowed = settings.autoLoginEnabled && (!multiAccount || savedAccounts.any { it.userId == primaryId })

            if (autoLoginAllowed && primaryId.isNotBlank()) {
                val primary = savedAccounts.firstOrNull { it.userId == primaryId && it.token.isNotBlank() }
                if (primary != null && (token.isBlank() || (multiAccount && token != primary.token))) {
                    token = primary.token
                    settings.saveSession(token, primary.userId, "", false)
                    syncSettingsIntoState()
                }
            } else if (multiAccount && !autoLoginAllowed && token.isNotBlank()) {
                // Keep saved accounts but respect auto-login disabled with multiple accounts
                settings.clearSession()
                token = ""
            }
            // Keep per-account disk caches intact when switching to primary account so offline switching works.

            if (token.isBlank()) {
                _uiState.update { it.copy(isBootstrapped = true, isAuthenticated = false) }
                if (studentApp.networkMonitor.checkOnlineNow()) {
                    preloadSchools()
                    checkForUpdates(silent = true)
                }
                return@launch
            }

            _uiState.update { it.copy(isBootstrapped = true, isLoading = true, isTimetableLoading = true) }

            val targetUserId = settings.activeUserId

            // Fast offline boot from cache without waiting for network or Qero
            if (!studentApp.networkMonitor.checkOnlineNow()) {
                bootedOffline = true
                val cachedSession = repo.getCachedSession(targetUserId)
                val resolvedAccId = resolveAccountId(cachedSession, settings.activeAccountId)
                if (cachedSession != null) {
                    applySessionPayload(cachedSession, resolvedAccId, persistToken = false, applySettings = false)
                    qeroManager.syncStudentContext(cachedSession.user?.id, token, cachedSession.isGuest, deferNetwork = true)
                }
                val cachedDash = if (cachedSession != null) repo.getCachedDashboard(resolvedAccId) else null
                val cachedTt = if (cachedSession != null) repo.getCachedTimetable(resolvedAccId, currentWeekDateIso(0)) else null
                if (cachedDash != null || cachedTt != null) {
                    publishComputedData(cachedDash, cachedTt ?: emptyList())
                    notifyToast("Offline · uložená data")
                } else {
                    notifyToast("Jsi offline", true)
                }
                _uiState.update { it.copy(isLoading = false, isRefreshing = false, isOnline = false) }
                return@launch
            }

            // Parallel startup: getSessionMe + fetchDashboard + fetchTimetable run concurrently (saves 1 full RTT).
            // SWR for dashboard only (marks, homeworks, Komens); timetable stays strictly network-first (emptyList until network responds).
            val cachedSessionHint = repo.getCachedSession(targetUserId)
            val hintedAccId = if (cachedSessionHint != null) resolveAccountId(cachedSessionHint, settings.activeAccountId) else ""
            if (cachedSessionHint != null && hintedAccId.isNotBlank()) {
                val cachedDash = withContext(Dispatchers.IO) { repo.getCachedDashboard(hintedAccId) }
                if (cachedDash != null) {
                    applySessionPayload(cachedSessionHint, hintedAccId, persistToken = false, applySettings = false)
                    publishComputedData(cachedDash, emptyList())
                }
            }

            val weekIso = currentWeekDateIso(0)
            val parallelDataAllowed = hintedAccId.isNotBlank()
            coroutineScope {
                val sessionDef = async { repo.getSessionMe(token) }
                val earlyDashDef = if (parallelDataAllowed) async { repo.fetchDashboard(token, hintedAccId) } else null
                val earlyTtDef = if (parallelDataAllowed) async { repo.fetchTimetable(token, hintedAccId, "actual", weekIso) } else null
                var sessionExpiredEarly = false
                var sessionAccountMismatch = false
                var earlyTtArrivedDays: List<TimetableDay>? = null

                // Publish network-first timetable as soon as it arrives instead of waiting for /api/auth/me or dashboard.
                val earlyTtPublishJob = if (parallelDataAllowed && earlyTtDef != null) {
                    launch {
                        earlyTtDef.await()
                            .onSuccess { days ->
                                if (sessionExpiredEarly || sessionAccountMismatch) return@onSuccess
                                val curAcc = _uiState.value.activeAccountId
                                if (curAcc.isNotBlank() && curAcc != hintedAccId) return@onSuccess
                                earlyTtArrivedDays = days
                                recordTimetableDaysForTransit(days, permanent = false)
                                _uiState.update { st ->
                                    st.copy(timetableDays = days, isTimetableLoading = false)
                                }
                            }
                            .onFailure {
                                if (sessionExpiredEarly || sessionAccountMismatch) return@onFailure
                                val curAcc = _uiState.value.activeAccountId
                                if (curAcc.isNotBlank() && curAcc != hintedAccId) return@onFailure
                                val offlineTt = withContext(Dispatchers.IO) { repo.getCachedTimetable(hintedAccId, weekIso) }
                                _uiState.update { st ->
                                    st.copy(
                                        timetableDays = offlineTt ?: st.timetableDays,
                                        isTimetableLoading = false
                                    )
                                }
                            }
                    }
                } else null

                val sessionRes = sessionDef.await()
                sessionRes
                    .onSuccess { session ->
                        bootedOffline = false
                        val accId = resolveAccountId(session, settings.activeAccountId)
                        repo.cacheSession(session)
                        applySessionPayload(session, accId, persistToken = false)
                        upsertSavedCentralAccount(token, session)
                        qeroManager.syncStudentContext(session.user?.id, token, session.isGuest)
                        checkForUpdates(silent = true)
                        if (accId.isNotBlank()) {
                            registerPushIfPossible(token, accId)
                            if (parallelDataAllowed && accId == hintedAccId && earlyDashDef != null && earlyTtPublishJob != null) {
                                val dashJob = launch {
                                    earlyDashDef.await()
                                        .onSuccess { dash ->
                                            if (_uiState.value.activeAccountId != accId) return@onSuccess
                                            publishComputedData(dash, _uiState.value.timetableDays)
                                            qeroManager.retryIfPending()
                                        }
                                        .onFailure { err ->
                                            if (isCancelledError(err)) return@onFailure
                                            if (err is ApiException && err.isSessionExpired) {
                                                handleExpiredSession()
                                            } else if (err is ApiException && err.isProviderAuthExpired) {
                                                notifyToast("Relace školního účtu vypršela — obnov přihlášení v Účtech", true)
                                            } else if (rawDashboard == null) {
                                                notifyToast(err.message ?: "Nepodařilo se načíst data", true)
                                            }
                                        }
                                }
                                earlyTtPublishJob.join()
                                earlyTtArrivedDays?.let { days ->
                                    if (_uiState.value.activeAccountId == accId) {
                                        syncWidgetWithWeeks(accId, days, allowNetworkNextWeek = true)
                                    }
                                }
                                dashJob.join()
                                if (_uiState.value.activeAccountId == accId) {
                                    _uiState.update { it.copy(isLoading = false, isRefreshing = false, isTimetableLoading = false) }
                                    val cfg = _uiState.value.transitConfig
                                    if (cfg.enabled && cfg.fromStop != null && cfg.toStop != null && _uiState.value.transitConnections.isEmpty()) {
                                        loadTransitConnections()
                                    }
                                }
                            } else {
                                sessionAccountMismatch = true
                                earlyTtPublishJob?.cancel()
                                earlyDashDef?.cancel()
                                earlyTtDef?.cancel()
                                refreshAll(silent = false)
                            }
                        } else {
                            sessionAccountMismatch = true
                            earlyTtPublishJob?.cancel()
                            earlyDashDef?.cancel()
                            earlyTtDef?.cancel()
                            _uiState.update { it.copy(isLoading = false, isTimetableLoading = false) }
                        }
                    }
                    .onFailure { err ->
                        sessionExpiredEarly = err is ApiException && err.isSessionExpired
                        earlyTtPublishJob?.cancel()
                        earlyDashDef?.cancel()
                        earlyTtDef?.cancel()
                        if (err is ApiException && err.isSessionExpired) {
                            handleExpiredSession()
                        } else {
                            bootedOffline = true
                            val cachedSession = (cachedSessionHint ?: repo.getCachedSession())?.takeIf {
                                targetUserId.isBlank() || it.user?.id == targetUserId
                            }
                            val resolvedAccId = if (cachedSession != null) resolveAccountId(cachedSession, settings.activeAccountId) else ""
                            if (cachedSession != null) {
                                applySessionPayload(cachedSession, resolvedAccId, persistToken = false, applySettings = false)
                                qeroManager.syncStudentContext(
                                    cachedSession.user?.id,
                                    token,
                                    cachedSession.isGuest,
                                    deferNetwork = !studentApp.networkMonitor.checkOnlineNow() || err is NetworkException
                                )
                            }
                            val cachedDash = if (cachedSession != null) (rawDashboard ?: repo.getCachedDashboard(resolvedAccId)) else null
                            val cachedTt = if (cachedSession != null) {
                                _uiState.value.timetableDays.takeIf { it.isNotEmpty() }
                                    ?: repo.getCachedTimetable(resolvedAccId, currentWeekDateIso(0))
                            } else null
                            if (cachedDash != null || cachedTt != null) {
                                publishComputedData(cachedDash, cachedTt ?: emptyList())
                                notifyToast(fallbackCacheToastMessage(err))
                            } else {
                                notifyToast(err.message ?: "Nepodařilo se spojit se serverem", true)
                            }
                            _uiState.update { it.copy(isLoading = false, isRefreshing = false, isTimetableLoading = false) }
                        }
                    }
            }
        }
    }

    fun preloadSchools() {
        if (_uiState.value.schools.isNotEmpty()) return
        viewModelScope.launch {
            repo.getSchools().onSuccess { list ->
                _uiState.update { it.copy(schools = list) }
            }
        }
    }

    fun preloadLegalTerms() {
        if (_uiState.value.legalTerms != null) return
        viewModelScope.launch {
            repo.getLegalTerms().onSuccess { doc ->
                if (doc.sections.isNotEmpty()) {
                    _uiState.update { it.copy(legalTerms = doc) }
                }
            }
        }
    }

    private var dailyPingInFlight = false

    // Global (non-account-scoped) once-per-day anonymous ping; server stores aggregate counts only.
    fun sendDailyPingIfNeeded() {
        if (dailyPingInFlight) return
        val today = runCatching { LocalDate.now(ZoneId.of("Europe/Prague")).toString() }
            .getOrElse { LocalDate.now().toString() }
        val key = "last_daily_ping_day"
        if (settings.prefs.getString(key, null) == today) return
        dailyPingInFlight = true
        viewModelScope.launch {
            try {
                if (!studentApp.networkMonitor.checkOnlineNow()) return@launch
                repo.sendDailyPing(BuildConfig.VERSION_NAME).onSuccess {
                    settings.prefs.edit().putString(key, today).apply()
                }
            } finally {
                dailyPingInFlight = false
            }
        }
    }

    fun loginCentral(identifier: String, password: String) {
        if (identifier.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(authError = "Vyplň jméno/e-mail i heslo.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            repo.loginCentral(identifier, password)
                .onSuccess { res ->
                    onAuthSucceeded(res, isGuest = false)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authLoading = false, authError = err.message ?: "Přihlášení selhalo.") }
                }
        }
    }

    fun registerCentral(
        email: String,
        username: String,
        password: String,
        displayName: String,
        acceptedTerms: Boolean = true,
        termsVersion: String = "1.0"
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            repo.registerCentral(email, username, password, displayName, acceptedTerms, termsVersion)
                .onSuccess { res ->
                    onAuthSucceeded(res, isGuest = false)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authLoading = false, authError = err.message ?: "Registrace selhala.") }
                }
        }
    }

    fun loginOneTime(
        baseUrl: String,
        username: String,
        password: String,
        provider: String,
        selectedSubdomain: String? = null,
        selectedUserId: String? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            repo.loginOneTime(baseUrl, username, password, provider, selectedSubdomain, selectedUserId)
                .onSuccess { res ->
                    onAuthSucceeded(res, isGuest = true)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authLoading = false, authError = err.message ?: "Školní přihlášení selhalo.") }
                }
        }
    }

    private fun upsertSavedCentralAccount(token: String, payload: SessionPayload) {
        if (payload.isGuest || token.isBlank()) return
        val u = payload.user ?: return
        if (u.id.isBlank()) return
        val primarySchool = payload.linkedAccounts.firstOrNull { it.id == u.primaryAccountId }
            ?: payload.linkedAccounts.firstOrNull()
        val current = loadSavedCentralAccounts().toMutableList()
        val existingIdx = current.indexOfFirst { it.userId == u.id }
        val prevNotif = if (existingIdx != -1) current[existingIdx].notificationsEnabled else true
        val item = SavedCentralAccount(
            userId = u.id,
            username = u.username.orEmpty(),
            email = u.email.orEmpty(),
            displayName = u.displayName?.ifBlank { u.username.orEmpty() }.orEmpty().ifBlank { u.username.orEmpty() },
            token = token,
            linkedSchoolName = primarySchool?.name?.ifBlank { primarySchool.username }.orEmpty(),
            linkedSchoolProvider = primarySchool?.provider.orEmpty(),
            notificationsEnabled = prevNotif
        )
        if (existingIdx != -1) current[existingIdx] = item else current.add(item)
        saveSavedCentralAccounts(current)
    }

    fun switchCentralAccount(
        userId: String,
        targetTabOverride: String? = null,
        keepMenuOpen: Boolean = false
    ) {
        val target = loadSavedCentralAccounts().firstOrNull { it.userId == userId } ?: return
        if (target.token.isBlank()) {
            notifyToast("Token účtu chybí, přihlas se znovu", true)
            return
        }
        if (userId == _uiState.value.centralUser?.id) {
            closeAccountSwitcher()
            return
        }
        switchCentralJob?.cancel()
        switchCentralJob = viewModelScope.launch {
            val isOnline = studentApp.networkMonitor.checkOnlineNow()
            val cachedSession = withContext(Dispatchers.IO) { repo.getCachedSession(userId) }
            val cachedAccId = if (cachedSession != null) resolveAccountId(cachedSession, "") else ""
            val cachedDash = if (cachedAccId.isNotBlank()) withContext(Dispatchers.IO) { repo.getCachedDashboard(cachedAccId) } else null
            val cachedTt = if (cachedAccId.isNotBlank()) withContext(Dispatchers.IO) { repo.getCachedTimetable(cachedAccId, currentWeekDateIso(0)) } else null
            val targetName = target.displayName.ifBlank { target.username }

            if (!isOnline && cachedSession == null && cachedDash == null && cachedTt == null) {
                notifyToast("Jsi offline — tento účet ještě nemá uložená data", true)
                return@launch
            }

            closeAccountSwitcher()
            flushAccountData(
                nextDisplayName = targetName,
                keepMenuOpen = keepMenuOpen,
                clearCentralUser = true
            )
            settings.saveSession(target.token, target.userId, cachedAccId, false)
            _uiState.update {
                it.copy(
                    transitConfig = loadTransitConfig(target.userId),
                    pinnedTransit = loadPinnedTransit(target.userId),
                    transitSearch = TransitSearchState(recentRoutes = loadRecentTransitRoutes(target.userId)),
                    activeAccountId = cachedAccId
                )
            }
            syncSettingsIntoState()

            if (cachedSession != null) {
                customWeightsMap = loadCustomWeights(cachedAccId).toMutableMap()
                applySessionPayload(cachedSession, cachedAccId, persistToken = false, applySettings = false)
                qeroManager.syncStudentContext(cachedSession.user?.id, target.token, false, deferNetwork = !isOnline)
            }
            if (targetTabOverride == "chat") {
                openTabOrMenuSection("chat", MenuSection.CHAT, _uiState.value)
            } else if (!targetTabOverride.isNullOrBlank()) {
                val section = when (targetTabOverride) {
                    "komens" -> MenuSection.KOMENS
                    "absence" -> MenuSection.ABSENCE
                    "transit" -> MenuSection.TRANSIT
                    "strava" -> MenuSection.STRAVA
                    "history" -> MenuSection.HISTORY
                    "measures" -> MenuSection.MEASURES
                    "omluvenky" -> MenuSection.OMLUVENKY
                    "marks" -> MenuSection.MARKS
                    "homeworks" -> MenuSection.HOMEWORKS
                    else -> null
                }
                if (section != null) {
                    openTabOrMenuSection(targetTabOverride, section, _uiState.value)
                } else {
                    closeMenuSection()
                    selectMainTabById(targetTabOverride)
                }
            } else {
                selectMainTabById(effectiveDefaultTabId())
            }
            if (cachedDash != null || cachedTt != null) {
                publishComputedData(cachedDash, cachedTt ?: emptyList())
            }

            if (!isOnline) {
                _uiState.update { it.copy(isLoading = false, isRefreshing = false, isTimetableLoading = false, isOnline = false) }
                closeAccountSwitcher()
                notifyToast("Přepnuto na $targetName (offline data)")
                return@launch
            }

            repo.getSessionMe(target.token)
                .onSuccess { session ->
                    if (settings.activeUserId != target.userId) return@onSuccess
                    val accId = resolveAccountId(session, "")
                    settings.activeAccountId = accId
                    customWeightsMap = loadCustomWeights(accId).toMutableMap()
                    repo.cacheSession(session)
                    applySessionPayload(session, accId, persistToken = true)
                    upsertSavedCentralAccount(target.token, session)
                    qeroManager.syncStudentContext(session.user?.id, target.token, false)
                    if (accId.isNotBlank()) {
                        refreshAll(silent = false)
                        registerPushIfPossible(target.token, accId)
                    } else {
                        _uiState.update { it.copy(isLoading = false, isTimetableLoading = false) }
                    }
                    notifyToast("Přepnuto na $targetName")
                }
                .onFailure { err ->
                    if (settings.activeUserId != target.userId) return@onFailure
                    _uiState.update { it.copy(isLoading = false, isRefreshing = false, isTimetableLoading = false) }
                    if (cachedSession != null || cachedDash != null || cachedTt != null) {
                        notifyToast("Přepnuto na $targetName (uložená data)")
                    } else {
                        notifyToast(err.message ?: "Přepnutí účtu selhalo", true)
                    }
                }
        }
    }

    fun togglePrimaryCentralAccount(userId: String) {
        val next = if (settings.primaryCentralUserId == userId) "" else userId
        settings.primaryCentralUserId = next
        val multi = loadSavedCentralAccounts().size > 1
        val autoMsg = if (next.isNotBlank() && !settings.autoLoginEnabled) {
            settings.autoLoginEnabled = true
            " · automatické přihlášení zapnuto"
        } else if (multi && next.isBlank() && settings.autoLoginEnabled) {
            settings.autoLoginEnabled = false
            " · automatické přihlášení vypnuto"
        } else {
            ""
        }
        syncSettingsIntoState()
        notifyToast((if (next.isNotBlank()) "Primární účet nastaven" else "Primární účet zrušen") + autoMsg)
    }

    fun toggleCentralAccountNotifications(userId: String) {
        val updated = loadSavedCentralAccounts().map { acc ->
            if (acc.userId == userId) acc.copy(notificationsEnabled = !acc.notificationsEnabled) else acc
        }
        saveSavedCentralAccounts(updated)
        val item = updated.firstOrNull { it.userId == userId }
        if (item != null) {
            notifyToast(if (item.notificationsEnabled) "Notifikace pro účet zapnuty" else "Notifikace pro účet vypnuty")
        }
    }

    fun removeSavedCentralAccount(userId: String) {
        if (userId == _uiState.value.centralUser?.id) {
            notifyToast("Aktivní účet nelze odebrat – nejdřív se přepni nebo odhlas", true)
            return
        }
        val remaining = loadSavedCentralAccounts().filterNot { it.userId == userId }
        saveSavedCentralAccounts(remaining)
        if (settings.primaryCentralUserId == userId) {
            settings.primaryCentralUserId = ""
        }
        if (remaining.size > 1 && settings.primaryCentralUserId.isBlank() && settings.autoLoginEnabled) {
            settings.autoLoginEnabled = false
        }
        syncSettingsIntoState()
        notifyToast("Účet odebrán ze zařízení")
    }

    fun setAutoLoginEnabled(enabled: Boolean) {
        val saved = loadSavedCentralAccounts()
        val hasPrimary = settings.primaryCentralUserId.isNotBlank() && saved.any { it.userId == settings.primaryCentralUserId }
        if (enabled && saved.size > 1 && !hasPrimary) {
            notifyToast("Pro automatické přihlášení je třeba zvolit primární účet", true)
            return
        }
        settings.autoLoginEnabled = enabled
        syncSettingsIntoState()
        notifyToast(if (enabled) "Automatické přihlášení zapnuto" else "Automatické přihlášení vypnuto")
    }

    private suspend fun onAuthSucceeded(res: SessionPayload, isGuest: Boolean) {
        val token = res.sessionToken ?: settings.sessionToken
        val prevUserId = _uiState.value.centralUser?.id ?: settings.activeUserId
        val nextUserId = res.user?.id.orEmpty()
        val accId = resolveAccountId(res, "")
        val nextDisplay = res.linkedAccounts.firstOrNull { it.id == accId }?.let { it.name.ifBlank { it.username } }
            ?: res.user?.displayName?.ifBlank { res.user.username.orEmpty() }.orEmpty()

        // Clear in-memory state immediately so old data never flashes while loading.
        // Only wipe disk cache for guest sessions; keep per-account disk caches intact for offline switching.
        flushAccountData(nextDisplayName = nextDisplay, clearCentralUser = true)
        if (isGuest) {
            withContext(Dispatchers.IO) { repo.clearAllCache() }
        }
        settings.saveSession(token, nextUserId, accId, isGuest)
        customWeightsMap = loadCustomWeights(accId).toMutableMap()
        repo.cacheSession(res)
        applySessionPayload(res, accId, persistToken = false)
        if (!isGuest) {
            upsertSavedCentralAccount(token, res)
        }
        qeroManager.syncStudentContext(res.user?.id, token, isGuest)
        selectMainTabById(effectiveDefaultTabId())
        _uiState.update {
            it.copy(
                authLoading = false,
                authError = null,
                isAuthenticated = true,
                isUnlocked = true,
                isGuest = isGuest,
                isAddingAccount = false,
                showAccountSwitcher = false,
                activeMenuSection = MenuSection.MAIN,
                isLoading = accId.isNotBlank(),
                isTimetableLoading = accId.isNotBlank(),
                customWeights = customWeightsMap.toMap(),
                transitConfig = loadTransitConfig(nextUserId),
                pinnedTransit = loadPinnedTransit(nextUserId),
                transitSearch = TransitSearchState(recentRoutes = loadRecentTransitRoutes(nextUserId))
            )
        }
        if (accId.isNotBlank()) {
            refreshAll(silent = false)
            registerPushIfPossible(token, accId)
        }
    }

    fun linkSchoolAccount(
        baseUrl: String,
        username: String,
        password: String,
        provider: String,
        selectedSubdomain: String? = null,
        selectedUserId: String? = null,
        onLinked: () -> Unit = {}
    ) {
        val token = settings.sessionToken
        if (token.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            repo.linkSchoolAccount(token, baseUrl, username, password, provider, selectedSubdomain, selectedUserId)
                .onSuccess { res ->
                    if (res.needAccountPick) {
                        _uiState.update {
                            it.copy(authLoading = false, pendingLinkChoices = res.choices)
                        }
                    } else {
                        val updatedPayload = SessionPayload(
                            user = res.user ?: _uiState.value.centralUser,
                            linkedAccounts = res.linkedAccounts,
                            strava = res.strava
                        )
                        val newActive = res.linkedAccounts.lastOrNull()?.id.orEmpty().ifBlank {
                            resolveAccountId(updatedPayload, settings.activeAccountId)
                        }
                        repo.cacheSession(updatedPayload)
                        applySessionPayload(updatedPayload, newActive, persistToken = true)
                        _uiState.update {
                            it.copy(authLoading = false, pendingLinkChoices = emptyList())
                        }
                        notifyToast("Školní účet připojen")
                        onLinked()
                        refreshAll(silent = false)
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authLoading = false, authError = err.message ?: "Připojení účtu selhalo.") }
                }
        }
    }

    fun quickLoginSavedAccount(userId: String) {
        val target = loadSavedCentralAccounts().firstOrNull { it.userId == userId } ?: return
        if (target.token.isBlank()) {
            _uiState.update { it.copy(authError = "Platnost relace pro @${target.username} vypršela, přihlas se heslem.") }
            return
        }
        switchCentralJob?.cancel()
        viewModelScope.launch {
            flushAccountData(
                nextDisplayName = target.displayName.ifBlank { target.username },
                clearCentralUser = true
            )
            _uiState.update { it.copy(authLoading = true, authError = null) }
            repo.getSessionMe(target.token)
                .onSuccess { session ->
                    val accId = resolveAccountId(session, "")
                    settings.saveSession(target.token, target.userId, accId, false)
                    customWeightsMap = loadCustomWeights(accId).toMutableMap()
                    repo.cacheSession(session)
                    applySessionPayload(session, accId, persistToken = true)
                    upsertSavedCentralAccount(target.token, session)
                    qeroManager.syncStudentContext(session.user?.id, target.token, false)
                    selectMainTabById(effectiveDefaultTabId())
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = null,
                            isAuthenticated = true,
                            isUnlocked = true,
                            isGuest = false,
                            isAddingAccount = false,
                            customWeights = customWeightsMap.toMap(),
                            transitConfig = loadTransitConfig(target.userId),
                            pinnedTransit = loadPinnedTransit(target.userId),
                            transitSearch = TransitSearchState(recentRoutes = loadRecentTransitRoutes(target.userId))
                        )
                    }
                    if (accId.isNotBlank()) {
                        refreshAll(silent = false)
                        registerPushIfPossible(target.token, accId)
                    }
                }
                .onFailure { err ->
                    if (err is ApiException && err.isSessionExpired) {
                        removeSavedCentralAccount(userId)
                        _uiState.update {
                            it.copy(
                                authLoading = false,
                                isLoading = false,
                                isTimetableLoading = false,
                                authError = "Platnost relace pro @${target.username} vypršela, přihlas se prosím heslem."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                authLoading = false,
                                isLoading = false,
                                isTimetableLoading = false,
                                authError = err.message ?: "Přihlášení selhalo."
                            )
                        }
                    }
                }
        }
    }

    fun requestPasswordReset(identifier: String, onDone: (Boolean, String, String?) -> Unit) {
        if (identifier.isBlank()) {
            onDone(false, "Zadej svůj e-mail nebo uživatelské jméno.", null)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            repo.requestPasswordReset(identifier)
                .onSuccess { (msg, devCode) ->
                    _uiState.update { it.copy(authLoading = false) }
                    onDone(true, msg, devCode)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authLoading = false) }
                    onDone(false, err.message ?: "Nepodařilo se odeslat pokyny pro obnovení hesla.", null)
                }
        }
    }

    fun confirmPasswordReset(identifier: String, code: String, newPassword: String, onDone: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            repo.confirmPasswordReset(identifier, code, newPassword)
                .onSuccess {
                    _uiState.update { it.copy(authLoading = false) }
                    notifyToast("Heslo bylo úspěšně změněno. Přihlas se novým heslem.")
                    onDone(true, null)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authLoading = false) }
                    onDone(false, err.message ?: "Obnovení hesla se nezdařilo.")
                }
        }
    }

    fun handleAppLinkUri(uri: android.net.Uri) {
        val path = uri.path.orEmpty()
        val token = uri.getQueryParameter("token")?.trim().orEmpty()
        when {
            path.startsWith("/reset-password") -> {
                if (token.isBlank()) {
                    notifyToast("V odkazu chybí token pro obnovení hesla", true)
                } else {
                    _uiState.update { it.copy(pendingResetPasswordToken = token) }
                }
            }
            path.startsWith("/verify-email") -> {
                if (token.isBlank()) {
                    notifyToast("V odkazu chybí ověřovací token", true)
                } else {
                    viewModelScope.launch {
                        repo.verifyEmailWithLinkToken(token)
                            .onSuccess {
                                notifyToast("E-mail byl úspěšně ověřen")
                                val sessionTok = settings.sessionToken
                                if (sessionTok.isNotBlank() && !_uiState.value.isGuest) {
                                    repo.getSessionMe(sessionTok).onSuccess { session ->
                                        repo.cacheSession(session)
                                        applySessionPayload(session, settings.activeAccountId, persistToken = false)
                                    }
                                }
                            }
                            .onFailure { err ->
                                notifyToast(err.message ?: "Ověření e-mailu selhalo", true)
                            }
                    }
                }
            }
        }
    }

    fun dismissResetPasswordLink() {
        _uiState.update { it.copy(pendingResetPasswordToken = null) }
    }

    fun confirmPasswordResetWithToken(token: String, newPassword: String, onDone: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            repo.confirmPasswordResetWithToken(token, newPassword)
                .onSuccess {
                    _uiState.update { it.copy(pendingResetPasswordToken = null) }
                    notifyToast("Heslo bylo úspěšně změněno. Přihlas se novým heslem.")
                    onDone(true, null)
                }
                .onFailure { err ->
                    onDone(false, err.message ?: "Obnovení hesla se nezdařilo.")
                }
        }
    }

    fun clearLinkChoices() {
        _uiState.update { it.copy(pendingLinkChoices = emptyList(), authError = null) }
    }

    fun switchAccount(accountId: String) {
        if (accountId == _uiState.value.activeAccountId) return
        val nextAcc = _uiState.value.linkedAccounts.firstOrNull { it.id == accountId }
        val nextName = nextAcc?.name?.ifBlank { nextAcc.username }.orEmpty()
        switchCentralJob?.cancel()
        viewModelScope.launch {
            flushAccountData(nextDisplayName = nextName)
            settings.activeAccountId = accountId
            val weights = loadCustomWeights(accountId)
            customWeightsMap = weights.toMutableMap()
            _uiState.update {
                it.copy(
                    activeAccountId = accountId,
                    customWeights = weights,
                    notifConfig = NotificationPrefs.getForActiveAccount(settings.prefs)
                )
            }
            closeAccountSwitcher()
            selectMainTabById(effectiveDefaultTabId())
            refreshAll(silent = false)
        }
    }

    fun setPrimaryAccount(accountId: String) {
        val token = settings.sessionToken
        if (token.isBlank()) return
        viewModelScope.launch {
            repo.setPrimaryAccount(token, accountId)
                .onSuccess { session ->
                    repo.cacheSession(session)
                    applySessionPayload(session, settings.activeAccountId, persistToken = false)
                    notifyToast("Primární účet uložen")
                }
                .onFailure { err ->
                    notifyToast(err.message ?: "Nepodařilo se uložit primární účet", true)
                }
        }
    }

    fun removeSchoolAccount(accountId: String) {
        val token = settings.sessionToken
        if (token.isBlank()) return
        viewModelScope.launch {
            repo.removeSchoolAccount(token, accountId)
                .onSuccess { session ->
                    val nextActive = resolveAccountId(session, "")
                    flushAccountData()
                    repo.cacheSession(session)
                    applySessionPayload(session, nextActive, persistToken = true)
                    notifyToast("Školní účet odebrán")
                    if (nextActive.isNotBlank()) refreshAll(silent = false)
                    else _uiState.update { it.copy(isLoading = false, isTimetableLoading = false) }
                }
                .onFailure { err ->
                    notifyToast(err.message ?: "Odebrání účtu selhalo", true)
                }
        }
    }

    fun refreshAll(silent: Boolean = false, showFeedback: Boolean = false) {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return

        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val reqWeekOffset = _uiState.value.weekOffset
            val reqPermanent = _uiState.value.isPermanentTimetable
            val ttCacheKey = if (permanentOrActualKey(reqPermanent, reqWeekOffset)) "permanent" else currentWeekDateIso(reqWeekOffset)

            if (!studentApp.networkMonitor.checkOnlineNow()) {
                var dash = rawDashboard
                var tt = _uiState.value.timetableDays
                if (dash == null) dash = repo.getCachedDashboard(accountId)
                if (tt.isEmpty()) tt = repo.getCachedTimetable(accountId, ttCacheKey) ?: emptyList()
                if (dash != null || tt.isNotEmpty()) {
                    publishComputedData(dash, tt)
                }
                _uiState.update { it.copy(isLoading = false, isRefreshing = false, isTimetableLoading = false, isOnline = false) }
                if (showFeedback || !silent) {
                    if (dash != null || tt.isNotEmpty()) {
                        notifyToast("Offline · uložená data")
                    } else {
                        notifyToast("Jsi offline", true)
                    }
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    isLoading = !silent && rawDashboard == null,
                    isTimetableLoading = !silent && it.timetableDays.isEmpty(),
                    isRefreshing = true
                )
            }
            val dateIso = if (reqPermanent) null else currentWeekDateIso(reqWeekOffset)
            val type = if (reqPermanent) "permanent" else "actual"

            coroutineScope {
                val dashDef = async { repo.fetchDashboard(token, accountId) }
                val ttDef = async { repo.fetchTimetable(token, accountId, type, dateIso) }
                var dash = rawDashboard
                var tt = _uiState.value.timetableDays
                var hadError = false
                var dashSucceeded = false

                // Progressive publish — render timetable immediately on arrival without waiting for slower dashboard
                val ttPublishJob = launch {
                    val ttRes = ttDef.await()
                    if (_uiState.value.activeAccountId != accountId) return@launch
                    ttRes
                        .onSuccess { days ->
                            tt = days
                            recordTimetableDaysForTransit(days, reqPermanent)
                            if (_uiState.value.weekOffset == reqWeekOffset && _uiState.value.isPermanentTimetable == reqPermanent) {
                                _uiState.update { st ->
                                    st.copy(timetableDays = days, isTimetableLoading = false)
                                }
                            }
                            if (reqWeekOffset == 0 && !reqPermanent) {
                                syncWidgetWithWeeks(accountId, days, allowNetworkNextWeek = true)
                            } else if (reqWeekOffset == 1 && !reqPermanent) {
                                syncWidgetWithWeeks(accountId, days, allowNetworkNextWeek = false)
                            }
                        }
                        .onFailure {
                            if (tt.isEmpty()) {
                                val offlineTt = withContext(Dispatchers.IO) { repo.getCachedTimetable(accountId, ttCacheKey) }
                                if (offlineTt != null && _uiState.value.activeAccountId == accountId) {
                                    tt = offlineTt
                                    _uiState.update { it.copy(timetableDays = offlineTt, isTimetableLoading = false) }
                                }
                            }
                        }
                }

                val dashPublishJob = launch {
                    val dashRes = dashDef.await()
                    if (_uiState.value.activeAccountId != accountId) return@launch
                    dashRes
                        .onSuccess { freshDash ->
                            dashSucceeded = true
                            dash = freshDash
                            publishComputedData(freshDash, _uiState.value.timetableDays.ifEmpty { tt })
                            qeroManager.retryIfPending()
                        }
                        .onFailure { err ->
                            if (isCancelledError(err)) return@onFailure
                            hadError = true
                            if (err is ApiException && err.isSessionExpired) {
                                handleExpiredSession()
                            } else if (err is ApiException && err.isProviderAuthExpired) {
                                notifyToast("Relace školního účtu vypršela — obnov přihlášení v Účtech", true)
                            } else {
                                val offlineDash = if (dash == null) withContext(Dispatchers.IO) { repo.getCachedDashboard(accountId) } else null
                                if (offlineDash != null) {
                                    dash = offlineDash
                                    publishComputedData(offlineDash, _uiState.value.timetableDays.ifEmpty { tt })
                                    if (!silent) {
                                        notifyToast(fallbackCacheToastMessage(err))
                                    }
                                } else if (!silent) {
                                    notifyToast(err.message ?: "Nepodařilo se načíst data", true)
                                }
                            }
                        }
                }

                ttPublishJob.join()
                dashPublishJob.join()
                if (showFeedback && !hadError && dashSucceeded && _uiState.value.activeAccountId == accountId) {
                    notifyToast("Data aktualizována")
                }
            }
            if (_uiState.value.activeAccountId == accountId) {
                _uiState.update { it.copy(isLoading = false, isRefreshing = false, isTimetableLoading = false) }
                val cfg = _uiState.value.transitConfig
                if (cfg.enabled && cfg.fromStop != null && cfg.toStop != null) {
                    ensureTransitConnectionsLoaded()
                }
                val w = _uiState.value.widgetsPrefs
                if (w.showMeal ||
                    w.effectiveLayout().any { it.type == DashboardWidgetType.MEAL } ||
                    MealWidgetProvider.hasPinnedWidget(studentApp)
                ) {
                    ensureStravaLoadedForWidget()
                }
            }
        }
    }

    private fun permanentOrActualKey(permanent: Boolean, weekOffset: Int): Boolean = permanent

    fun loadTimetableWeek(weekOffset: Int, permanent: Boolean = false) {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return

        timetableJob?.cancel()
        timetableJob = viewModelScope.launch {
            val dateIso = if (permanent) null else currentWeekDateIso(weekOffset)
            val type = if (permanent) "permanent" else "actual"
            val cacheKey = if (permanent) "permanent" else (dateIso ?: "actual")

            // Fail fast when offline without clearing the current timetable or waiting for a timeout.
            if (!studentApp.networkMonitor.checkOnlineNow()) {
                val cached = withContext(Dispatchers.IO) { repo.getCachedTimetable(accountId, cacheKey) }
                if (cached != null) {
                    recordTimetableDaysForTransit(cached, permanent)
                }
                _uiState.update { st ->
                    st.copy(
                        weekOffset = weekOffset,
                        isPermanentTimetable = permanent,
                        timetableDays = cached ?: emptyList(),
                        isTimetableLoading = false,
                        isOnline = false
                    )
                }
                if (cached != null) {
                    notifyToast("Offline · uložený rozvrh")
                } else {
                    notifyToast("Offline · týden není uložen", true)
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    weekOffset = weekOffset,
                    isPermanentTimetable = permanent,
                    timetableDays = emptyList(),
                    isTimetableLoading = true
                )
            }

            // Network-first — local cache is used only as a fallback on error/offline
            repo.fetchTimetable(token, accountId, type, dateIso)
                .onSuccess { days ->
                    if (_uiState.value.activeAccountId != accountId) return@onSuccess
                    recordTimetableDaysForTransit(days, permanent)
                    _uiState.update { st ->
                        st.copy(timetableDays = days, isTimetableLoading = false)
                    }
                    if (weekOffset == 0 && !permanent) {
                        syncWidgetWithWeeks(accountId, days, allowNetworkNextWeek = true)
                    } else if (weekOffset == 1 && !permanent) {
                        syncWidgetWithWeeks(accountId, days, allowNetworkNextWeek = false)
                    }
                }
                .onFailure { err ->
                    if (isCancelledError(err) || _uiState.value.activeAccountId != accountId) return@onFailure
                    val cached = withContext(Dispatchers.IO) { repo.getCachedTimetable(accountId, cacheKey) }
                    if (cached != null) {
                        recordTimetableDaysForTransit(cached, permanent)
                        _uiState.update { it.copy(timetableDays = cached, isTimetableLoading = false) }
                        notifyToast(fallbackCacheToastMessage(err, isTimetableOnly = true))
                    } else {
                        _uiState.update { it.copy(isTimetableLoading = false) }
                        notifyToast(err.message ?: "Chyba načítání rozvrhu", true)
                    }
                }
        }
    }

    fun toggleHomework(hw: UiHomework) {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank() || hw.isLocked) return

        val nextDone = !hw.isDone
        viewModelScope.launch {
            dataMutex.withLock {
                val updatedRaw = rawDashboard?.let { dash ->
                    dash.copy(
                        homeworksList = dash.homeworksList.map { item ->
                            if (item.id == hw.id) item.copy(bakalariDone = nextDone) else item
                        }
                    )
                }
                if (updatedRaw != null) {
                    rawDashboard = updatedRaw
                    publishComputedDataLocked(updatedRaw, _uiState.value.timetableDays)
                }
            }
            rawDashboard?.let { repo.saveCachedDashboard(accountId, it) }
            repo.setHomeworkDone(token, accountId, hw.id, nextDone)
                .onFailure { err ->
                    notifyToast(err.message ?: "Uložení úkolu selhalo", true)
                    refreshAll(silent = true)
                }
        }
    }

    fun setAllActiveHomeworksDone(done: Boolean) {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return
        val targets = _uiState.value.activeHomeworks.filter { !it.isLocked && it.isDone != done }
        if (targets.isEmpty()) {
            notifyToast(if (done) "Žádné čekající úkoly" else "Žádné hotové úkoly")
            return
        }
        val targetIds = targets.map { it.id }.toSet()
        viewModelScope.launch {
            dataMutex.withLock {
                val updatedRaw = rawDashboard?.let { dash ->
                    dash.copy(
                        homeworksList = dash.homeworksList.map { item ->
                            if (item.id in targetIds) item.copy(bakalariDone = done) else item
                        }
                    )
                }
                if (updatedRaw != null) {
                    rawDashboard = updatedRaw
                    publishComputedDataLocked(updatedRaw, _uiState.value.timetableDays)
                }
            }
            rawDashboard?.let { repo.saveCachedDashboard(accountId, it) }
            repo.setHomeworksDoneBulk(token, accountId, targetIds.toList(), done)
                .onSuccess { failed ->
                    if (failed > 0) {
                        notifyToast("Nepodařilo se uložit $failed úkolů", true)
                        refreshAll(silent = true)
                    } else {
                        notifyToast(
                            if (done) "Označeno jako hotové (${targets.size})"
                            else "Označeno jako nehotové (${targets.size})"
                        )
                    }
                }
                .onFailure { err ->
                    notifyToast(err.message ?: "Hromadné uložení úkolů selhalo", true)
                    refreshAll(silent = true)
                }
        }
    }

    fun markAllKomensRead() {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return
        val targets = _uiState.value.receivedMessages.filter { it.raw.unread }
        if (targets.isEmpty()) {
            notifyToast("Všechny zprávy jsou už přečtené")
            return
        }
        val targetIds = targets.map { it.raw.id }.toSet()
        viewModelScope.launch {
            dataMutex.withLock {
                val updated = rawDashboard?.let { dash ->
                    dash.copy(
                        messages = dash.messages.map {
                            if (it.id in targetIds) it.copy(unread = false) else it
                        }
                    )
                }
                if (updated != null) {
                    rawDashboard = updated
                    publishComputedDataLocked(updated, _uiState.value.timetableDays)
                }
            }
            rawDashboard?.let { repo.saveCachedDashboard(accountId, it) }
            repo.markMessagesReadBulk(token, accountId, targetIds.toList())
                .onSuccess { failed ->
                    if (failed > 0) {
                        notifyToast("Nepodařilo se označit $failed zpráv", true)
                        refreshAll(silent = true)
                    } else {
                        notifyToast("Označeno jako přečtené (${targets.size})")
                    }
                }
                .onFailure { err ->
                    notifyToast(err.message ?: "Hromadné označení zpráv selhalo", true)
                    refreshAll(silent = true)
                }
        }
    }

    fun confirmAllKomensMessages() {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return
        val targets = _uiState.value.receivedMessages.filter { it.raw.canConfirm && !it.raw.confirmed }
        if (targets.isEmpty()) {
            notifyToast("Žádné zprávy k potvrzení")
            return
        }
        val targetIds = targets.map { it.raw.id }.toSet()
        viewModelScope.launch {
            dataMutex.withLock {
                val updated = rawDashboard?.let { dash ->
                    dash.copy(
                        messages = dash.messages.map {
                            if (it.id in targetIds) it.copy(confirmed = true, unread = false) else it
                        }
                    )
                }
                if (updated != null) {
                    rawDashboard = updated
                    publishComputedDataLocked(updated, _uiState.value.timetableDays)
                }
            }
            rawDashboard?.let { repo.saveCachedDashboard(accountId, it) }
            repo.confirmMessagesBulk(token, accountId, targetIds.toList())
                .onSuccess { failed ->
                    if (failed > 0) {
                        notifyToast("Nepodařilo se potvrdit $failed zpráv", true)
                        refreshAll(silent = true)
                    } else {
                        notifyToast("Potvrzeno zpráv: ${targets.size}")
                    }
                }
                .onFailure { err ->
                    notifyToast(err.message ?: "Hromadné potvrzení zpráv selhalo", true)
                    refreshAll(silent = true)
                }
        }
    }

    fun toggleExcludeMark(subjectName: String, markIndex: Int) {
        viewModelScope.launch {
            val current = excludedMarkKeys[subjectName].orEmpty()
            excludedMarkKeys[subjectName] = if (markIndex in current) current - markIndex else current + markIndex
            publishComputedData(rawDashboard, _uiState.value.timetableDays)
        }
    }

    fun addSimulatedMark(subjectName: String, grade: Double, weight: Double = 1.0) {
        viewModelScope.launch {
            val w = if (weight > 0.0) weight else 1.0
            val list = simulatedMarks[subjectName].orEmpty() + (grade to w)
            simulatedMarks[subjectName] = list
            publishComputedData(rawDashboard, _uiState.value.timetableDays)
        }
    }

    fun removeSimulatedMark(subjectName: String, simIndex: Int) {
        viewModelScope.launch {
            val cur = simulatedMarks[subjectName].orEmpty()
            if (simIndex in cur.indices) {
                simulatedMarks[subjectName] = cur.filterIndexed { i, _ -> i != simIndex }
                publishComputedData(rawDashboard, _uiState.value.timetableDays)
            }
        }
    }

    fun resetSubjectSimulation(subjectName: String) {
        viewModelScope.launch {
            excludedMarkKeys.remove(subjectName)
            simulatedMarks.remove(subjectName)
            publishComputedData(rawDashboard, _uiState.value.timetableDays)
        }
    }

    fun setCustomMarkWeight(subjectName: String, mark: MarkItem, weight: Double?) {
        val accountId = _uiState.value.activeAccountId
        val key = customWeightKey(subjectName, mark)
        if (weight == null || weight <= 0.0) {
            customWeightsMap.remove(key)
            notifyToast("Vlastní váha odstraněna")
        } else {
            val clamped = weight.coerceIn(0.1, 100.0)
            customWeightsMap[key] = clamped
            val formatted = if (clamped % 1.0 == 0.0) clamped.toInt().toString()
            else String.format(Locale.US, "%.1f", clamped)
            notifyToast("Vlastní váha nastavena: $formatted")
        }
        val snapshot = customWeightsMap.toMap()
        if (accountId.isNotBlank()) saveCustomWeights(accountId, snapshot)
        _uiState.update { it.copy(customWeights = snapshot) }
        scheduleCloudSettingsSync()
        viewModelScope.launch {
            publishComputedData(rawDashboard, _uiState.value.timetableDays)
        }
    }

    fun markMessageRead(msg: UiKomensMessage) {
        if (!msg.raw.unread) return
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return
        viewModelScope.launch {
            var updatedSnapshot: DashboardDataResponse? = null
            dataMutex.withLock {
                val updated = rawDashboard?.let { dash ->
                    dash.copy(
                        messages = dash.messages.map {
                            if (it.id == msg.raw.id) it.copy(unread = false) else it
                        }
                    )
                }
                if (updated != null) {
                    rawDashboard = updated
                    updatedSnapshot = updated
                    publishComputedDataLocked(updated, _uiState.value.timetableDays)
                }
            }
            updatedSnapshot?.let { repo.saveCachedDashboard(accountId, it) }
            repo.markMessageRead(token, accountId, msg.raw.id).onFailure { err ->
                notifyToast(err.message ?: "Označení zprávy jako přečtené selhalo", true)
                refreshAll(silent = true)
            }
        }
    }

    fun confirmMessage(msg: UiKomensMessage) {
        if (!msg.raw.canConfirm || msg.raw.confirmed) return
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return
        viewModelScope.launch {
            var updatedSnapshot: DashboardDataResponse? = null
            dataMutex.withLock {
                val updated = rawDashboard?.let { dash ->
                    dash.copy(
                        messages = dash.messages.map {
                            if (it.id == msg.raw.id) it.copy(confirmed = true, unread = false) else it
                        }
                    )
                }
                if (updated != null) {
                    rawDashboard = updated
                    updatedSnapshot = updated
                    publishComputedDataLocked(updated, _uiState.value.timetableDays)
                }
            }
            updatedSnapshot?.let { repo.saveCachedDashboard(accountId, it) }
            repo.confirmMessage(token, accountId, msg.raw.id)
                .onSuccess { notifyToast("Zpráva potvrzena") }
                .onFailure { err ->
                    notifyToast(err.message ?: "Potvrzení zprávy selhalo", true)
                    refreshAll(silent = true)
                }
        }
    }

    fun downloadKomensAttachment(
        attachment: MessageAttachment,
        onOpened: (android.net.Uri, String) -> Unit
    ) {
        val attId = attachment.id.trim()
        if (attId.isBlank()) {
            notifyToast("Neplatná příloha", true)
            return
        }
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) {
            notifyToast("Nejste přihlášeni ke školnímu účtu", true)
            return
        }
        if (!studentApp.networkMonitor.checkOnlineNow()) {
            notifyToast("Jsi offline — přílohu nelze stáhnout", true)
            return
        }
        if (_uiState.value.downloadingAttachmentId != null) return

        val label = attachment.name.ifBlank { "přílohu" }
        _uiState.update { it.copy(downloadingAttachmentId = attId) }
        notifyToast("Stahuji $label…")

        viewModelScope.launch {
            repo.downloadKomensAttachment(
                context = studentApp,
                token = token,
                accountId = accountId,
                attachmentId = attId,
                suggestedName = attachment.name,
                suggestedMime = attachment.type
            ).onSuccess { res ->
                _uiState.update { it.copy(downloadingAttachmentId = null) }
                notifyToast("Uloženo do Stažené/StudentPlus: ${res.fileName}")
                onOpened(res.uri, res.mimeType)
            }.onFailure { err ->
                _uiState.update { it.copy(downloadingAttachmentId = null) }
                if (err is ApiException && (err.isSessionExpired || err.isProviderAuthExpired)) {
                    notifyToast(err.message, true)
                } else {
                    notifyToast(err.message ?: "Přílohu se nepodařilo stáhnout", true)
                }
            }
        }
    }

    fun loadNoticeboard(force: Boolean = false) {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return
        if (!force && _uiState.value.noticeboardMessages.isNotEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isNoticeboardLoading = true, noticeboardError = null) }
            repo.fetchNoticeboard(token, accountId)
                .onSuccess { list ->
                    if (_uiState.value.activeAccountId != accountId) return@onSuccess
                    val uiList = withContext(Dispatchers.Default) { list.map(::toUiKomens) }
                    _uiState.update { it.copy(noticeboardMessages = uiList, isNoticeboardLoading = false, noticeboardError = null) }
                }
                .onFailure { err ->
                    if (_uiState.value.activeAccountId != accountId) return@onFailure
                    _uiState.update {
                        it.copy(
                            isNoticeboardLoading = false,
                            noticeboardError = err.message ?: "Nástěnku se nepodařilo načíst."
                        )
                    }
                }
        }
    }

    fun loadKomensMessageTypes() {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return
        if (_uiState.value.komensMessageTypesLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(komensMessageTypesLoading = true) }
            repo.fetchKomensMessageTypes(token, accountId)
                .onSuccess { types ->
                    val hasExcuseType = types.any { mt ->
                        val code = mt.effectiveCode().uppercase()
                        val ab = mt.abbreviation.uppercase()
                        val nm = mt.name.lowercase()
                        code.contains("OMLUV") || ab.contains("OMLUV") || nm.contains("omluv")
                    }
                    _uiState.update {
                        it.copy(
                            komensMessageTypes = if (types.isNotEmpty()) types else it.komensMessageTypes,
                            canExcuse = it.canExcuse || hasExcuseType,
                            komensMessageTypesLoading = false
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(komensMessageTypesLoading = false) }
                }
        }
    }

    fun sendKomensMessage(
        messageType: String,
        title: String,
        text: String,
        recipientType: String,
        recipients: List<String>,
        onSuccess: () -> Unit = {}
    ) {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return
        if (recipients.isEmpty() || text.isBlank()) {
            notifyToast("Vyber příjemce a napiš text zprávy.", true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(komensSending = true) }
            repo.sendKomensMessage(token, accountId, messageType, title.trim(), text.trim(), recipientType, recipients)
                .onSuccess {
                    _uiState.update { it.copy(komensSending = false) }
                    notifyToast("Zpráva odeslána")
                    onSuccess()
                    refreshAll(silent = true)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(komensSending = false) }
                    notifyToast(err.message ?: "Odeslání zprávy selhalo", true)
                }
        }
    }

    fun loadAbsenceDetails(showFeedback: Boolean = false) {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return
        if (_uiState.value.isAbsenceDetailsLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAbsenceDetailsLoading = true) }
            repo.fetchAbsenceDetails(token, accountId)
                .onSuccess { details ->
                    if (_uiState.value.activeAccountId != accountId) return@onSuccess
                    _uiState.update { state ->
                        val baseAbs = state.absence ?: AbsenceData()
                        state.copy(
                            isAbsenceDetailsLoading = false,
                            absence = baseAbs.copy(
                                dailyDetails = details.dailyDetails.ifEmpty { baseAbs.dailyDetails },
                                unresolvedHours = details.unresolvedHours.ifEmpty { baseAbs.unresolvedHours },
                                absences = details.absences.ifEmpty { baseAbs.absences },
                                absencesPerSubject = details.absencesPerSubject.ifEmpty { baseAbs.absencesPerSubject }
                            )
                        )
                    }
                    if (showFeedback) notifyToast("Absence aktualizována")
                }
                .onFailure {
                    if (_uiState.value.activeAccountId != accountId) return@onFailure
                    _uiState.update { it.copy(isAbsenceDetailsLoading = false) }
                    if (showFeedback) notifyToast("Nepodařilo se aktualizovat absenci", true)
                }
        }
    }

    fun clearTransitManualAnchor() {
        manualTransitAnchorIso = null
        manualTransitAnchorMode = null
        _uiState.update { it.copy(transitHasManualAnchor = false) }
    }

    fun updateTransitConfig(transform: (TransitConfig) -> TransitConfig) {
        val prev = _uiState.value.transitConfig
        val next = transform(prev)
        val userId = _uiState.value.centralUser?.id ?: settings.activeUserId
        runCatching {
            settings.setTransitConfigJson(userId, jsonCodec.encodeToString(TransitConfig.serializer(), next))
        }
        val stopsChanged = prev.fromStop?.id != next.fromStop?.id || prev.toStop?.id != next.toStop?.id
        if (stopsChanged) {
            settings.setPinnedTransitJson(userId, "")
        }
        lastTransitFetchAtMs = 0L
        lastTransitFetchKey = ""
        transitLoadJob?.cancel()
        clearTransitManualAnchor()
        _uiState.update {
            it.copy(
                transitConfig = next,
                transitModeManual = false,
                transitPrevCursor = if (stopsChanged) "" else it.transitPrevCursor,
                transitNextCursor = if (stopsChanged) "" else it.transitNextCursor,
                transitCanLoadEarlier = if (stopsChanged) true else it.transitCanLoadEarlier,
                transitCanLoadLater = if (stopsChanged) true else it.transitCanLoadLater,
                recommendedTransit = if (stopsChanged) null else it.recommendedTransit,
                pinnedTransit = if (stopsChanged) null else it.pinnedTransit
            )
        }
        if (next.enabled && next.fromStop != null && next.toStop != null) {
            loadTransitConnections()
        }
        scheduleCloudSettingsSync()
    }

    fun toggleTransitMode(mode: String) {
        val norm = when (mode) {
            "morning" -> "morning"
            "now" -> "now"
            else -> "after_school"
        }
        lastTransitFetchAtMs = 0L
        lastTransitFetchKey = ""
        transitLoadJob?.cancel()
        clearTransitManualAnchor()
        _uiState.update {
            it.copy(
                transitMode = norm,
                transitModeManual = true,
                transitConnections = emptyList(),
                transitPrevCursor = "",
                transitNextCursor = "",
                transitLoadingEarlier = false,
                transitLoadingLater = false,
                transitCanLoadEarlier = true,
                transitCanLoadLater = true
            )
        }
        loadTransitConnections()
    }

    private fun parseHourClock(raw: String): LocalTime? = runCatching {
        val clean = raw.trim().take(5)
        val parts = clean.split(":")
        if (parts.size >= 2) LocalTime.of(parts[0].toInt(), parts[1].toInt()) else null
    }.getOrNull()

    private fun hasAfternoonLunchBreak(hours: List<cz.jonas.bakaplus.data.model.TimetableHour>): Boolean {
        val sorted = hours
            .mapNotNull { h ->
                val b = parseHourClock(h.beginTime) ?: return@mapNotNull null
                val e = parseHourClock(h.endTime) ?: return@mapNotNull null
                b to e
            }
            .sortedBy { it.first }
        for (i in 0 until sorted.lastIndex) {
            val prevEnd = sorted[i].second
            val nextBegin = sorted[i + 1].first
            val gapMin = java.time.Duration.between(prevEnd, nextBegin).toMinutes()
            if (gapMin >= 30 && prevEnd.hour >= 11) return true
        }
        return false
    }

    private fun effectiveAfterSchoolBufferMinutes(
        cfg: TransitConfig,
        ld: LocalDate,
        hours: List<cz.jonas.bakaplus.data.model.TimetableHour>?
    ): Int {
        val dow = ld.dayOfWeek.value // 1=Mon .. 7=Sun
        if (dow in cfg.noLunchDays) return cfg.afternoonBufferMinutes
        if (cfg.skipLunchOnAfternoon && hours != null && hasAfternoonLunchBreak(hours)) {
            return cfg.afternoonBufferMinutes
        }
        return cfg.lunchMinutes
    }

    private fun resolveAutoTransitMode(
        cfg: TransitConfig,
        timetableDays: List<TimetableDay> = _uiState.value.timetableDays
    ): String {
        val forced = cfg.defaultMode
        if (forced == "morning" && cfg.morningEnabled) return "morning"
        if (forced == "after_school") return "after_school"
        if (forced == "now") return "now"

        if (!cfg.morningEnabled) return "after_school"
        val zone = ZoneId.systemDefault()
        val now = Instant.now().atZone(zone)
        val today = now.toLocalDate()
        val dow = today.dayOfWeek.value
        if (dow == 6 || dow == 7) return "morning"

        val todayDay = timetableDays.firstOrNull { it.date?.take(10) == today.toString() }
        val todayHours = todayDay?.hours
            ?.filter { !it.isEmpty && !it.change?.type.equals("Canceled", true) && !it.change?.type.equals("Removed", true) }
            .orEmpty()
        if (todayDay != null && (todayDay.isHoliday || todayHours.isEmpty())) {
            return "morning"
        }

        val firstStart = todayHours.mapNotNull { parseHourClock(it.beginTime) }.minOrNull()
            ?: parseHourClock(cfg.morningFallbackTime)
            ?: LocalTime.of(8, 0)
        if (now.toLocalTime().isBefore(firstStart)) return "morning"

        val lastEnd = if (cfg.useTimetableEnd && todayHours.isNotEmpty()) {
            todayHours.mapNotNull { parseHourClock(it.endTime) }.maxOrNull()
        } else {
            cfg.customEndTimes[dow]?.let(::parseHourClock)
        }
        val postDelay = effectiveAfterSchoolBufferMinutes(cfg, today, todayHours.takeIf { it.isNotEmpty() })
        if (lastEnd != null) {
            val switchAt = today.atTime(lastEnd)
                .plusMinutes((postDelay + cfg.eveningSwitchMinutes).toLong())
                .atZone(zone)
            if (now.isAfter(switchAt)) return "morning"
        }
        return "after_school"
    }

    data class TransitTarget(val iso: String, val arriveBy: Boolean, val label: String)

    private fun isDayFree(day: TimetableDay): Boolean =
        day.isHoliday || day.hours.none {
            !it.isEmpty &&
                !it.change?.type.equals("Canceled", true) &&
                !it.change?.type.equals("Removed", true)
        }

    fun isCurrentWeekAllFree(days: List<TimetableDay> = _uiState.value.timetableDays): Boolean {
        // Always evaluate the real current week (Mon-Sun around today) from the persistent transit cache
        // so browsing other weeks or toggling the permanent timetable never alters transit state.
        val today = LocalDate.now(ZoneId.systemDefault())
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val sunday = monday.plusDays(6)
        val cachedWeekDays = cachedUpcomingTimetableByDate.entries.mapNotNull { (iso, day) ->
            val ld = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return@mapNotNull null
            if (!ld.isBefore(monday) && !ld.isAfter(sunday)) day else null
        }
        if (cachedWeekDays.isNotEmpty()) {
            return cachedWeekDays.all(::isDayFree)
        }
        val st = _uiState.value
        if (st.isPermanentTimetable || st.weekOffset != 0 || days.isEmpty()) return false
        return days.all(::isDayFree)
    }

    fun parseTransitInstant(iso: String): Instant? {
        val clean = iso.trim()
        if (clean.isEmpty()) return null
        runCatching { return Instant.parse(clean) }
        runCatching { return OffsetDateTime.parse(clean).toInstant() }
        return runCatching { LocalDateTime.parse(clean.take(19)).atZone(ZoneId.systemDefault()).toInstant() }.getOrNull()
    }

    private fun parseTransitLocalDate(iso: String): LocalDate? =
        parseTransitInstant(iso)?.atZone(ZoneId.systemDefault())?.toLocalDate()
            ?: runCatching { LocalDate.parse(iso.trim().take(10)) }.getOrNull()

    private val cachedUpcomingTimetableByDate = LinkedHashMap<String, TimetableDay>()

    private fun recordTimetableDaysForTransit(days: List<TimetableDay>, permanent: Boolean) {
        if (permanent) return
        var changed = false
        days.forEach { d ->
            val iso = d.date?.take(10)?.takeIf { it.length == 10 } ?: return@forEach
            if (cachedUpcomingTimetableByDate[iso] != d) {
                cachedUpcomingTimetableByDate[iso] = d
                changed = true
            }
        }
        if (changed) {
            _uiState.update { it.copy(transitScheduleVersion = it.transitScheduleVersion + 1) }
        }
    }

    // Merge current week (0) and next week (1) for the home screen widget so weekends and Friday evenings show next Monday accurately.
    private suspend fun syncWidgetWithWeeks(
        accountId: String,
        primaryDays: List<TimetableDay>,
        allowNetworkNextWeek: Boolean
    ) {
        recordTimetableDaysForTransit(primaryDays, permanent = false)
        val week0Iso = currentWeekDateIso(0)
        val week1Iso = currentWeekDateIso(1)
        val nextSundayIso = LocalDate.now()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .plusDays(13)
            .format(DateTimeFormatter.ISO_LOCAL_DATE)

        val mergedNow = withContext(Dispatchers.IO) {
            val map = LinkedHashMap<String, TimetableDay>()
            repo.getCachedTimetable(accountId, week0Iso)?.forEach { d ->
                val iso = d.date?.take(10)?.takeIf { it.length == 10 } ?: return@forEach
                map[iso] = d
            }
            repo.getCachedTimetable(accountId, week1Iso)?.forEach { d ->
                val iso = d.date?.take(10)?.takeIf { it.length == 10 } ?: return@forEach
                map[iso] = d
            }
            primaryDays.forEach { d ->
                val iso = d.date?.take(10)?.takeIf { it.length == 10 } ?: return@forEach
                map[iso] = d
            }
            val list = map.entries
                .filter { it.key in week0Iso..nextSundayIso }
                .sortedBy { it.key }
                .map { it.value }
            val result = list.ifEmpty { primaryDays }
            repo.syncTimetableWidget(result)
            list
        }

        val hasWeek1 = mergedNow.any { (it.date?.take(10) ?: "") >= week1Iso }
        val now = LocalTime.now()
        val dow = LocalDate.now().dayOfWeek
        val needsFreshNextWeek = dow == DayOfWeek.SATURDAY ||
            dow == DayOfWeek.SUNDAY ||
            (dow == DayOfWeek.FRIDAY && now.hour >= 16) ||
            !hasWeek1

        val token = settings.sessionToken
        if (allowNetworkNextWeek && needsFreshNextWeek && token.isNotBlank() && accountId.isNotBlank()) {
            viewModelScope.launch(Dispatchers.IO) {
                repo.fetchTimetable(token, accountId, "actual", week1Iso).onSuccess { nextWeekDays ->
                    if (_uiState.value.activeAccountId != accountId) return@onSuccess
                    withContext(Dispatchers.Main) {
                        recordTimetableDaysForTransit(nextWeekDays, permanent = false)
                    }
                    val map = LinkedHashMap<String, TimetableDay>()
                    mergedNow.forEach { d ->
                        val iso = d.date?.take(10)?.takeIf { it.length == 10 } ?: return@forEach
                        map[iso] = d
                    }
                    nextWeekDays.forEach { d ->
                        val iso = d.date?.take(10)?.takeIf { it.length == 10 } ?: return@forEach
                        map[iso] = d
                    }
                    val updated = map.entries
                        .filter { it.key in week0Iso..nextSundayIso }
                        .sortedBy { it.key }
                        .map { it.value }
                    if (updated.isNotEmpty()) {
                        repo.syncTimetableWidget(updated)
                    }
                }
            }
        }
    }

    private suspend fun warmUpcomingTimetableCacheForTransit(accountId: String) {
        if (accountId.isBlank()) return
        val weeks = withContext(Dispatchers.IO) {
            (0..3).mapNotNull { off ->
                repo.getCachedTimetable(accountId, currentWeekDateIso(off))
            }
        }
        if (_uiState.value.activeAccountId != accountId) return
        weeks.forEach { recordTimetableDaysForTransit(it, permanent = false) }
    }

    private fun mergedTransitTimetableDays(primaryDays: List<TimetableDay> = _uiState.value.timetableDays): List<TimetableDay> {
        val map = LinkedHashMap<String, TimetableDay>()
        cachedUpcomingTimetableByDate.forEach { (iso, day) -> map[iso] = day }
        if (!_uiState.value.isPermanentTimetable) {
            primaryDays.forEach { d ->
                val iso = d.date?.take(10)?.takeIf { it.length == 10 } ?: return@forEach
                map[iso] = d
            }
        }
        return if (map.isNotEmpty()) map.values.toList() else primaryDays
    }

    fun isDateFreeInTimetable(ld: LocalDate, days: List<TimetableDay> = _uiState.value.timetableDays): Boolean {
        val iso = ld.toString()
        val cachedDay = cachedUpcomingTimetableByDate[iso]
        if (cachedDay != null) return isDayFree(cachedDay)
        val liveDay = if (!_uiState.value.isPermanentTimetable) {
            days.firstOrNull { it.date?.take(10) == iso }
        } else null
        return liveDay?.let(::isDayFree) ?: false
    }

    fun isConnectionOnFreeDay(conn: TransitConnection?, days: List<TimetableDay> = _uiState.value.timetableDays): Boolean {
        if (conn == null) return false
        val iso = conn.firstBoardTime.ifBlank { conn.startTime }
        if (iso.isBlank()) return false
        val ld = parseTransitLocalDate(iso) ?: return false
        return isDateFreeInTimetable(ld, days)
    }

    fun computeTransitDepartureTarget(mode: String): TransitTarget {
        val cfg = _uiState.value.transitConfig
        val zone = ZoneId.systemDefault()
        val now = Instant.now().atZone(zone)
        val today = now.toLocalDate()

        if (mode == "now") {
            return TransitTarget(Instant.now().toString(), false, "Odjezd nyní")
        }

        val days = mergedTransitTimetableDays(_uiState.value.timetableDays)
        val candidateDay = days
            .filter { !it.isHoliday && !it.date.isNullOrBlank() }
            .mapNotNull { d ->
                val ld = runCatching { LocalDate.parse(d.date!!.take(10)) }.getOrNull() ?: return@mapNotNull null
                if (ld.isBefore(today)) return@mapNotNull null
                val validHours = d.hours.filter { h ->
                    !h.isEmpty && !h.change?.type.equals("Canceled", true) && !h.change?.type.equals("Removed", true)
                }
                if (validHours.isEmpty()) null else Triple(ld, d, validHours)
            }
            .sortedBy { it.first }
            .firstOrNull { (ld, _, hours) ->
                if (ld.isAfter(today)) true
                else {
                    val boundary = if (mode == "morning") {
                        hours.mapNotNull { parseHourClock(it.beginTime) }.minOrNull()
                    } else {
                        hours.mapNotNull { parseHourClock(it.endTime) }.maxOrNull()
                    }
                    if (boundary == null) true
                    else {
                        val dt = ld.atTime(boundary).atZone(zone)
                        if (mode == "morning") dt.isAfter(now)
                        else dt.plusMinutes(effectiveAfterSchoolBufferMinutes(cfg, ld, hours).toLong()).isAfter(now)
                    }
                }
            }

        if (mode == "morning") {
            var ld = candidateDay?.first ?: if (now.hour >= 12) today.plusDays(1) else today
            if (candidateDay == null) {
                var guard = 0
                while (guard < 14 && (ld.dayOfWeek.value > 5 || isDateFreeInTimetable(ld, days))) {
                    ld = ld.plusDays(1)
                    guard++
                }
            }
            val firstBegin = candidateDay?.third?.mapNotNull { parseHourClock(it.beginTime) }?.minOrNull()
                ?: parseHourClock(cfg.morningFallbackTime) ?: LocalTime.of(8, 0)
            val arriveDt = ld.atTime(firstBegin).minusMinutes(cfg.morningBufferMinutes.toLong()).atZone(zone)
            val finalDt = if (arriveDt.toInstant().isBefore(Instant.now())) Instant.now() else arriveDt.toInstant()
            val dayPrefix = if (ld == today) "Dnes" else if (ld == today.plusDays(1)) "Zítra" else "${ld.dayOfMonth}. ${ld.monthValue}."
            val arrTime = arriveDt.toLocalTime()
            val label = "Příjezd do ${arrTime.hour}:${arrTime.minute.toString().padStart(2, '0')} ($dayPrefix)"
            return TransitTarget(finalDt.toString(), true, label)
        }

        // after_school
        if (candidateDay != null && cfg.useTimetableEnd) {
            val (ld, _, hours) = candidateDay
            val lastEnd = hours.mapNotNull { parseHourClock(it.endTime) }.maxOrNull()
            if (lastEnd != null) {
                val buf = effectiveAfterSchoolBufferMinutes(cfg, ld, hours)
                val depDt = ld.atTime(lastEnd).plusMinutes(buf.toLong()).atZone(zone)
                val finalDt = if (depDt.toInstant().isBefore(Instant.now())) Instant.now() else depDt.toInstant()
                val dayPrefix = if (ld == today) "Po škole" else if (ld == today.plusDays(1)) "Zítra po škole" else "${ld.dayOfMonth}. ${ld.monthValue}."
                val t = depDt.toLocalTime()
                val label = "$dayPrefix · od ${t.hour}:${t.minute.toString().padStart(2, '0')}"
                return TransitTarget(finalDt.toString(), false, label)
            }
        }
        // Fallback or manual customEndTimes
        var fallbackDate = today
        var customEnd = if (isDateFreeInTimetable(fallbackDate, days)) null else cfg.customEndTimes[fallbackDate.dayOfWeek.value]?.let(::parseHourClock)
        if (customEnd != null) {
            val buf = effectiveAfterSchoolBufferMinutes(cfg, fallbackDate, null)
            val depDt = fallbackDate.atTime(customEnd).plusMinutes(buf.toLong()).atZone(zone)
            if (depDt.isAfter(now)) {
                val t = depDt.toLocalTime()
                return TransitTarget(depDt.toInstant().toString(), false, "Po škole · od ${t.hour}:${t.minute.toString().padStart(2, '0')}")
            }
        }
        fallbackDate = today.plusDays(1)
        var afterGuard = 0
        while (afterGuard < 14 && (fallbackDate.dayOfWeek.value > 5 || isDateFreeInTimetable(fallbackDate, days))) {
            fallbackDate = fallbackDate.plusDays(1)
            afterGuard++
        }
        customEnd = cfg.customEndTimes[fallbackDate.dayOfWeek.value]?.let(::parseHourClock)
        if (customEnd != null && !cfg.useTimetableEnd) {
            val buf = effectiveAfterSchoolBufferMinutes(cfg, fallbackDate, null)
            val depDt = fallbackDate.atTime(customEnd).plusMinutes(buf.toLong()).atZone(zone)
            val t = depDt.toLocalTime()
            val dayPrefix = if (fallbackDate == today.plusDays(1)) "Zítra po škole" else "${fallbackDate.dayOfMonth}. ${fallbackDate.monthValue}."
            return TransitTarget(depDt.toInstant().toString(), false, "$dayPrefix · od ${t.hour}:${t.minute.toString().padStart(2, '0')}")
        }
        return TransitTarget(Instant.now().toString(), false, "Nejbližší spoje")
    }

    fun getUpcomingTransitConnections(): List<TransitConnection> {
        val list = _uiState.value.transitConnections
        if (list.isEmpty()) return emptyList()
        val cutoff = Instant.now().minusSeconds(60)
        val upcoming = list.filter { c ->
            val iso = c.firstBoardTime.ifBlank { c.startTime }
            val ts = runCatching { Instant.parse(iso) }.getOrNull()
            ts == null || !ts.isBefore(cutoff)
        }
        return upcoming.ifEmpty { list }
    }

    fun pickBestTransitConnection(
        connections: List<TransitConnection>,
        cutoff: Instant = Instant.now().minusSeconds(60),
        arriveByDeadline: Instant? = null
    ): TransitConnection? {
        if (connections.isEmpty()) return null
        val upcoming = connections.filter { c ->
            val iso = c.firstBoardTime.ifBlank { c.startTime }
            val ts = parseTransitInstant(iso)
            ts == null || !ts.isBefore(cutoff)
        }.ifEmpty { connections }

        fun hasWalk(c: TransitConnection): Boolean =
            c.legs.any { it.isWalk || it.mode.equals("WALK", ignoreCase = true) }

        fun nonWalkLegCount(c: TransitConnection): Int =
            c.legs.count { !it.isWalk && !it.mode.equals("WALK", ignoreCase = true) }

        fun isDirect(c: TransitConnection): Boolean =
            c.transfers == 0 && nonWalkLegCount(c) <= 1

        if (arriveByDeadline != null) {
            val deadlinePlusSlack = arriveByDeadline.plusSeconds(60)
            val onTime = upcoming.filter { c ->
                val arrIso = c.endTime.ifBlank { c.tripEndTime }
                val arrTs = parseTransitInstant(arrIso)
                arrTs != null && !arrTs.isAfter(deadlinePlusSlack)
            }
            if (onTime.isNotEmpty()) {
                fun boardEpoch(c: TransitConnection): Long =
                    parseTransitInstant(c.firstBoardTime.ifBlank { c.startTime })?.epochSecond ?: 0L
                return onTime.filter { isDirect(it) && !hasWalk(it) }.maxByOrNull(::boardEpoch)
                    ?: onTime.filter { isDirect(it) }.maxByOrNull(::boardEpoch)
                    ?: onTime.filter { !hasWalk(it) }.minWithOrNull(compareBy<TransitConnection> { it.transfers }.thenByDescending(::boardEpoch))
                    ?: onTime.maxByOrNull(::boardEpoch)
            }
        }

        return upcoming.firstOrNull { isDirect(it) && !hasWalk(it) }
            ?: upcoming.firstOrNull { isDirect(it) }
            ?: upcoming.filter { !hasWalk(it) }.minByOrNull { it.transfers }
            ?: upcoming.firstOrNull()
    }

    suspend fun searchTransitStops(query: String): List<TransitStop> {
        if (query.trim().length < 2) return emptyList()
        return repo.searchTransitStops(settings.sessionToken.takeIf { it.isNotBlank() }, query).getOrDefault(emptyList())
    }

    fun loadEarlierTransitConnections() {
        val state = _uiState.value
        if (state.transitLoading || state.transitLoadingEarlier || !state.transitCanLoadEarlier || state.transitConnections.isEmpty()) return
        val firstIso = state.transitConnections.first().let { it.firstBoardTime.ifBlank { it.startTime } }
        val firstTs = runCatching { Instant.parse(firstIso) }.getOrNull()
        val cursor = state.transitPrevCursor.ifBlank {
            if (firstTs != null) "EARLIER|${firstTs.epochSecond - 60}" else ""
        }
        loadTransitConnections(
            timeIso = firstIso,
            arriveBy = false,
            numItineraries = 6,
            prepend = true,
            pageCursor = cursor,
            allowPast = true
        )
    }

    fun loadLaterTransitConnections() {
        val state = _uiState.value
        if (state.transitLoading || state.transitLoadingLater || !state.transitCanLoadLater || state.transitConnections.isEmpty()) return
        val lastIso = state.transitConnections.last().let { it.firstBoardTime.ifBlank { it.startTime } }
        val lastTs = runCatching { Instant.parse(lastIso) }.getOrNull()
        val cursor = state.transitNextCursor.ifBlank {
            if (lastTs != null) "LATER|${lastTs.epochSecond + 60}" else ""
        }
        loadTransitConnections(
            timeIso = lastIso,
            arriveBy = false,
            numItineraries = 6,
            append = true,
            pageCursor = cursor,
            allowPast = false
        )
    }

    fun ensureTransitConnectionsLoaded(maxAgeMs: Long = 120_000L) {
        val st = _uiState.value
        val cfg = st.transitConfig
        if (!cfg.enabled || cfg.fromStop == null || cfg.toStop == null) return
        val activeMode = if (!st.transitModeManual) resolveAutoTransitMode(cfg, mergedTransitTimetableDays()) else st.transitMode
        val isMorning = activeMode == "morning"
        val from = if (isMorning) cfg.toStop else cfg.fromStop
        val to = if (isMorning) cfg.fromStop else cfg.toStop
        if (from == null || to == null || from.id.isBlank() || to.id.isBlank()) return
        val fetchKey = "${st.activeAccountId}|$activeMode|${from.id}|${to.id}"
        if (st.transitLoading && lastTransitFetchKey == fetchKey) return
        val ageMs = System.currentTimeMillis() - lastTransitFetchAtMs
        if (st.transitConnections.isNotEmpty() &&
            st.transitError == null &&
            lastTransitFetchKey == fetchKey &&
            ageMs in 0 until maxAgeMs
        ) {
            return
        }
        loadTransitConnections()
    }

    fun loadTransitConnections(
        timeIso: String? = null,
        arriveBy: Boolean? = null,
        numItineraries: Int? = null,
        append: Boolean = false,
        prepend: Boolean = false,
        showFeedback: Boolean = false,
        pageCursor: String = "",
        allowPast: Boolean = false
    ) {
        val reqAccountId = _uiState.value.activeAccountId
        val cfg = _uiState.value.transitConfig
        var activeMode = _uiState.value.transitMode
        if (!_uiState.value.transitModeManual && timeIso == null) {
            activeMode = resolveAutoTransitMode(cfg, mergedTransitTimetableDays())
            if (activeMode != _uiState.value.transitMode) {
                _uiState.update { it.copy(transitMode = activeMode) }
            }
        }
        val isMorning = activeMode == "morning"
        val from = if (isMorning) cfg.toStop else cfg.fromStop
        val to = if (isMorning) cfg.fromStop else cfg.toStop
        if (from == null || to == null || from.id.isBlank() || to.id.isBlank()) {
            _uiState.update {
                it.copy(
                    transitConnections = emptyList(),
                    transitError = null,
                    transitLoading = false,
                    transitContextLabel = "",
                    recommendedTransit = null
                )
            }
            return
        }

        if (timeIso == null && !_uiState.value.transitModeManual && activeMode != "now" && !showFeedback && isCurrentWeekAllFree()) {
            _uiState.update {
                it.copy(
                    transitConnections = emptyList(),
                    transitError = null,
                    transitLoading = false,
                    transitTargetArriveBy = false,
                    transitTargetIso = "",
                    transitContextLabel = "Volno",
                    recommendedTransit = null
                )
            }
            return
        }

        if (!studentApp.networkMonitor.checkOnlineNow()) {
            _uiState.update { it.copy(transitLoading = false, transitError = "Jsi offline") }
            if (showFeedback) notifyToast("Jsi offline", true)
            return
        }

        val fetchKey = "$reqAccountId|$activeMode|${from.id}|${to.id}"
        val isPrimaryFetch = !prepend && !append && timeIso == null
        if (isPrimaryFetch) {
            transitLoadJob?.cancel()
            lastTransitFetchKey = fetchKey
        }
        val job = viewModelScope.launch {
            if (timeIso == null) {
                warmUpcomingTimetableCacheForTransit(reqAccountId)
            }
            if (_uiState.value.activeAccountId != reqAccountId) return@launch
            val target = computeTransitDepartureTarget(activeMode)
            val effectiveTime = timeIso ?: target.iso
            val effectiveArriveBy = arriveBy ?: if (timeIso == null) target.arriveBy else false
            val limit = (numItineraries ?: cfg.maxResults).coerceIn(2, 12)
            _uiState.update {
                when {
                    prepend -> it.copy(transitLoadingEarlier = true, transitError = null)
                    append -> it.copy(transitLoadingLater = true, transitError = null)
                    else -> it.copy(
                        transitLoading = true,
                        transitLoadingEarlier = false,
                        transitLoadingLater = false,
                        transitCanLoadEarlier = true,
                        transitCanLoadLater = true,
                        transitError = null,
                        transitHasManualAnchor = false,
                        transitTargetArriveBy = if (timeIso == null) effectiveArriveBy else it.transitTargetArriveBy,
                        transitTargetIso = if (timeIso == null) effectiveTime else it.transitTargetIso,
                        transitContextLabel = if (timeIso == null) target.label else it.transitContextLabel
                    )
                }
            }
            repo.fetchTransitConnections(
                token = settings.sessionToken.takeIf { it.isNotBlank() },
                fromId = from.id,
                toId = to.id,
                fromName = from.name,
                toName = to.name,
                timeIso = effectiveTime,
                arriveBy = effectiveArriveBy,
                numItineraries = limit,
                maxTransfers = cfg.maxTransfers,
                transportModes = cfg.transportModes,
                pageCursor = pageCursor,
                allowPast = allowPast
            ).onSuccess { res ->
                if (_uiState.value.activeAccountId != reqAccountId) return@onSuccess
                if (isPrimaryFetch) {
                    lastTransitFetchAtMs = System.currentTimeMillis()
                    lastTransitFetchKey = fetchKey
                }
                _uiState.update { state ->
                    val merged = when {
                        prepend || append -> {
                            val map = LinkedHashMap<String, TransitConnection>()
                            val src = if (prepend) res.connections + state.transitConnections else state.transitConnections + res.connections
                            src.forEach { c ->
                                val key = "${c.firstBoardTime.ifBlank { c.startTime }}|${c.endTime}|${c.summaryLines.joinToString(",")}"
                                map[key] = c
                            }
                            map.values.sortedBy { it.firstBoardTime.ifBlank { it.startTime } }
                        }
                        else -> res.connections
                    }
                    val nextPrevCursor = when {
                        prepend -> res.previousPageCursor.ifBlank { state.transitPrevCursor }
                        append -> state.transitPrevCursor
                        else -> res.previousPageCursor
                    }
                    val nextNextCursor = when {
                        append -> res.nextPageCursor.ifBlank { state.transitNextCursor }
                        prepend -> state.transitNextCursor
                        else -> res.nextPageCursor
                    }
                    val cutoff = Instant.now().minusSeconds(60)
                    fun isStillUpcoming(c: TransitConnection?): Boolean {
                        if (c == null) return false
                        val iso = c.firstBoardTime.ifBlank { c.startTime }
                        val ts = runCatching { Instant.parse(iso) }.getOrNull() ?: return true
                        return !ts.isBefore(cutoff)
                    }
                    val arriveDeadline = if (effectiveArriveBy && timeIso == null) parseTransitInstant(effectiveTime) else if (state.transitTargetArriveBy) parseTransitInstant(state.transitTargetIso) else null
                    val nextRecommended = if (!prepend && !append && timeIso == null) {
                        pickBestTransitConnection(merged, cutoff, arriveByDeadline = arriveDeadline)
                    } else if (isStillUpcoming(state.recommendedTransit)) {
                        state.recommendedTransit
                    } else {
                        pickBestTransitConnection(merged, cutoff, arriveByDeadline = arriveDeadline)
                    }
                    val userId = _uiState.value.centralUser?.id ?: settings.activeUserId
                    val curPinned = state.pinnedTransit
                    val updatedPinned = when {
                        curPinned == null -> null
                        !isPinnedTransitValid(curPinned) -> {
                            settings.setPinnedTransitJson(userId, "")
                            null
                        }
                        else -> {
                            val fresh = merged.firstOrNull { it.connectionKey() == curPinned.key }
                            if (fresh != null) {
                                val nextPinned = curPinned.copy(connection = fresh)
                                runCatching {
                                    settings.setPinnedTransitJson(userId, jsonCodec.encodeToString(PinnedTransitConnection.serializer(), nextPinned))
                                }
                                nextPinned
                            } else curPinned
                        }
                    }
                    val addedCount = merged.size - state.transitConnections.size
                    val nextCanEarlier = if (prepend && addedCount == 0) false else if (!prepend && !append) true else state.transitCanLoadEarlier
                    val nextCanLater = if (append && addedCount == 0) false else if (!prepend && !append) true else state.transitCanLoadLater
                    state.copy(
                        transitConnections = merged,
                        transitIdosUrl = res.idosUrl,
                        transitLoading = if (!prepend && !append) false else state.transitLoading,
                        transitLoadingEarlier = if (prepend) false else state.transitLoadingEarlier,
                        transitLoadingLater = if (append) false else state.transitLoadingLater,
                        transitCanLoadEarlier = nextCanEarlier,
                        transitCanLoadLater = nextCanLater,
                        transitError = null,
                        transitHasManualAnchor = false,
                        transitPrevCursor = nextPrevCursor,
                        transitNextCursor = nextNextCursor,
                        recommendedTransit = nextRecommended,
                        pinnedTransit = updatedPinned
                    )
                }
                if (showFeedback) notifyToast("Spoje aktualizovány")
            }.onFailure { err ->
                if (isCancelledError(err) || _uiState.value.activeAccountId != reqAccountId) return@onFailure
                _uiState.update {
                    it.copy(
                        transitLoading = if (!prepend && !append) false else it.transitLoading,
                        transitLoadingEarlier = if (prepend) false else it.transitLoadingEarlier,
                        transitLoadingLater = if (append) false else it.transitLoadingLater,
                        transitCanLoadEarlier = if (prepend) false else it.transitCanLoadEarlier,
                        transitCanLoadLater = if (append) false else it.transitCanLoadLater,
                        transitError = err.message ?: "Nepodařilo se načíst spoje."
                    )
                }
                if (showFeedback) notifyToast(err.message ?: "Nepodařilo se načíst spoje", true)
            }
        }
        if (isPrimaryFetch) {
            transitLoadJob = job
        }
    }

    // ---- IDOS-style arbitrary connection planner (completely separate from dashboard widget) ----

    fun initTransitPlannerIfNeeded() {
        val state = _uiState.value
        val s = state.transitSearch
        if (s.fromStop != null || s.toStop != null || s.hasSearched) return
        val cfg = state.transitConfig
        if (cfg.fromStop == null || cfg.toStop == null) return
        val autoMode = resolveAutoTransitMode(cfg)
        val isMorning = autoMode == "morning"
        val prefillFrom = if (isMorning) cfg.toStop else cfg.fromStop
        val prefillTo = if (isMorning) cfg.fromStop else cfg.toStop
        _uiState.update {
            it.copy(
                transitSearch = it.transitSearch.copy(
                    fromStop = prefillFrom,
                    toStop = prefillTo,
                    transportModes = cfg.transportModes,
                    maxTransfers = cfg.maxTransfers,
                    useNow = true,
                    arriveBy = false
                )
            )
        }
        searchCustomTransit(fromOverride = prefillFrom, toOverride = prefillTo, showFeedback = false)
    }

    fun updateTransitSearch(transform: (TransitSearchState) -> TransitSearchState) {
        _uiState.update { it.copy(transitSearch = transform(it.transitSearch)) }
    }

    fun swapTransitSearchStops() {
        _uiState.update {
            val s = it.transitSearch
            it.copy(transitSearch = s.copy(fromStop = s.toStop, toStop = s.fromStop))
        }
    }

    fun applyTransitSearchPreset(mode: String) {
        val cfg = _uiState.value.transitConfig
        val isMorning = mode == "morning"
        val from = if (isMorning) cfg.toStop else cfg.fromStop
        val to = if (isMorning) cfg.fromStop else cfg.toStop
        if (from == null || to == null) {
            notifyToast("Nejdřív nastav zastávky v záložce Widget", true)
            return
        }
        val target = computeTransitDepartureTarget(mode)
        val zone = ZoneId.systemDefault()
        val dt = runCatching { Instant.parse(target.iso).atZone(zone) }.getOrNull() ?: Instant.now().atZone(zone)
        val dateIso = dt.toLocalDate().toString()
        val timeHm = "${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}"
        _uiState.update {
            it.copy(
                transitSearch = it.transitSearch.copy(
                    fromStop = from,
                    toStop = to,
                    dateIso = dateIso,
                    timeHm = timeHm,
                    useNow = false,
                    arriveBy = target.arriveBy
                )
            )
        }
        searchCustomTransit(fromOverride = from, toOverride = to, showFeedback = false)
    }

    fun applyRecentTransitRoute(route: TransitRecentRoute) {
        _uiState.update {
            it.copy(
                transitSearch = it.transitSearch.copy(
                    fromStop = route.from,
                    toStop = route.to,
                    useNow = true,
                    arriveBy = false
                )
            )
        }
        searchCustomTransit(fromOverride = route.from, toOverride = route.to, showFeedback = false)
    }

    fun removeRecentTransitRoute(route: TransitRecentRoute) {
        val userId = _uiState.value.centralUser?.id ?: settings.activeUserId
        val updated = _uiState.value.transitSearch.recentRoutes.filterNot {
            it.from.id == route.from.id && it.to.id == route.to.id
        }
        runCatching {
            settings.setRecentTransitRoutesJson(
                userId,
                jsonCodec.encodeToString(ListSerializer(TransitRecentRoute.serializer()), updated)
            )
        }
        _uiState.update { it.copy(transitSearch = it.transitSearch.copy(recentRoutes = updated)) }
    }

    private fun computeSearchEffectiveIso(s: TransitSearchState): String {
        if (s.useNow) return Instant.now().toString()
        val zone = ZoneId.systemDefault()
        val date = s.dateIso.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        } ?: LocalDate.now(zone)
        val time = s.timeHm.takeIf { it.isNotBlank() }?.let {
            parseHourClock(it)
        } ?: LocalTime.now(zone)
        return date.atTime(time).atZone(zone).toInstant().toString()
    }

    fun searchCustomTransit(
        fromOverride: TransitStop? = null,
        toOverride: TransitStop? = null,
        showFeedback: Boolean = false
    ) {
        val s = _uiState.value.transitSearch
        val from = fromOverride ?: s.fromStop
        val to = toOverride ?: s.toStop
        if (from == null || to == null || from.id.isBlank() || to.id.isBlank()) {
            notifyToast("Vyber počáteční i cílovou zastávku", true)
            return
        }
        if (fromOverride != null || toOverride != null) {
            _uiState.update {
                it.copy(transitSearch = it.transitSearch.copy(fromStop = from, toStop = to))
            }
        }
        val effectiveIso = computeSearchEffectiveIso(_uiState.value.transitSearch)
        val effectiveArriveBy = if (_uiState.value.transitSearch.useNow) false else _uiState.value.transitSearch.arriveBy
        executeTransitSearchFetch(
            from = from,
            to = to,
            timeIso = effectiveIso,
            arriveBy = effectiveArriveBy,
            pageCursor = "",
            allowPast = !_uiState.value.transitSearch.useNow,
            prepend = false,
            append = false,
            showFeedback = showFeedback
        )
    }

    fun loadEarlierSearchTransit() {
        val s = _uiState.value.transitSearch
        val from = s.fromStop ?: return
        val to = s.toStop ?: return
        if (s.loading || s.loadingEarlier || !s.canLoadEarlier || s.connections.isEmpty()) return
        val firstIso = s.connections.first().let { it.firstBoardTime.ifBlank { it.startTime } }
        val firstTs = runCatching { Instant.parse(firstIso) }.getOrNull()
        val cursor = s.prevCursor.ifBlank {
            if (firstTs != null) "EARLIER|${firstTs.epochSecond - 60}" else ""
        }
        executeTransitSearchFetch(
            from = from,
            to = to,
            timeIso = firstIso,
            arriveBy = false,
            pageCursor = cursor,
            allowPast = true,
            prepend = true,
            append = false,
            showFeedback = false
        )
    }

    fun loadLaterSearchTransit() {
        val s = _uiState.value.transitSearch
        val from = s.fromStop ?: return
        val to = s.toStop ?: return
        if (s.loading || s.loadingLater || !s.canLoadLater || s.connections.isEmpty()) return
        val lastIso = s.connections.last().let { it.firstBoardTime.ifBlank { it.startTime } }
        val lastTs = runCatching { Instant.parse(lastIso) }.getOrNull()
        val cursor = s.nextCursor.ifBlank {
            if (lastTs != null) "LATER|${lastTs.epochSecond + 60}" else ""
        }
        executeTransitSearchFetch(
            from = from,
            to = to,
            timeIso = lastIso,
            arriveBy = false,
            pageCursor = cursor,
            allowPast = !s.useNow || (lastTs != null && lastTs.isBefore(Instant.now())),
            prepend = false,
            append = true,
            showFeedback = false
        )
    }

    private fun executeTransitSearchFetch(
        from: TransitStop,
        to: TransitStop,
        timeIso: String,
        arriveBy: Boolean,
        pageCursor: String,
        allowPast: Boolean,
        prepend: Boolean,
        append: Boolean,
        showFeedback: Boolean
    ) {
        if (!studentApp.networkMonitor.checkOnlineNow()) {
            _uiState.update {
                it.copy(
                    transitSearch = it.transitSearch.copy(
                        loading = false,
                        loadingEarlier = false,
                        loadingLater = false,
                        error = "Jsi offline"
                    )
                )
            }
            if (showFeedback) notifyToast("Jsi offline", true)
            return
        }
        val snapshot = _uiState.value.transitSearch
        if (!prepend && !append) {
            transitSearchMainJob?.cancel()
            transitSearchPageJob?.cancel()
        } else {
            transitSearchPageJob?.cancel()
        }
        val launchedJob = viewModelScope.launch {
            _uiState.update { st ->
                val cur = st.transitSearch
                st.copy(
                    transitSearch = when {
                        prepend -> cur.copy(loadingEarlier = true, error = null)
                        append -> cur.copy(loadingLater = true, error = null)
                        else -> cur.copy(
                            loading = true,
                            loadingEarlier = false,
                            loadingLater = false,
                            canLoadEarlier = true,
                            canLoadLater = true,
                            error = null,
                            hasSearched = true
                        )
                    }
                )
            }
            repo.fetchTransitConnections(
                token = settings.sessionToken.takeIf { it.isNotBlank() },
                fromId = from.id,
                toId = to.id,
                fromName = from.name,
                toName = to.name,
                timeIso = timeIso,
                arriveBy = arriveBy,
                numItineraries = 6,
                maxTransfers = snapshot.maxTransfers,
                transportModes = snapshot.transportModes,
                pageCursor = pageCursor,
                allowPast = allowPast
            ).onSuccess { res ->
                if (!prepend && !append) {
                    saveRecentTransitRoute(from, to)
                }
                _uiState.update { st ->
                    val cur = st.transitSearch
                    val merged = when {
                        prepend || append -> {
                            val map = LinkedHashMap<String, TransitConnection>()
                            val src = if (prepend) res.connections + cur.connections else cur.connections + res.connections
                            src.forEach { c -> map[c.connectionKey()] = c }
                            map.values.sortedBy { it.firstBoardTime.ifBlank { it.startTime } }
                        }
                        else -> res.connections
                    }
                    val nextPrevCursor = when {
                        prepend -> res.previousPageCursor.ifBlank { cur.prevCursor }
                        append -> cur.prevCursor
                        else -> res.previousPageCursor
                    }
                    val nextNextCursor = when {
                        append -> res.nextPageCursor.ifBlank { cur.nextCursor }
                        prepend -> cur.nextCursor
                        else -> res.nextPageCursor
                    }
                    val addedCount = merged.size - cur.connections.size
                    val nextCanEarlier = if (prepend && addedCount == 0) false else if (!prepend && !append) true else cur.canLoadEarlier
                    val nextCanLater = if (append && addedCount == 0) false else if (!prepend && !append) true else cur.canLoadLater
                    st.copy(
                        transitSearch = cur.copy(
                            connections = merged,
                            idosUrl = res.idosUrl,
                            loading = if (!prepend && !append) false else cur.loading,
                            loadingEarlier = if (prepend) false else cur.loadingEarlier,
                            loadingLater = if (append) false else cur.loadingLater,
                            canLoadEarlier = nextCanEarlier,
                            canLoadLater = nextCanLater,
                            prevCursor = nextPrevCursor,
                            nextCursor = nextNextCursor,
                            error = null,
                            hasSearched = true,
                            queryNonce = if (!prepend && !append) cur.queryNonce + 1 else cur.queryNonce
                        )
                    )
                }
                if (showFeedback) notifyToast("Spoje vyhledány")
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) throw err
                _uiState.update { st ->
                    val cur = st.transitSearch
                    st.copy(
                        transitSearch = cur.copy(
                            loading = if (!prepend && !append) false else cur.loading,
                            loadingEarlier = if (prepend) false else cur.loadingEarlier,
                            loadingLater = if (append) false else cur.loadingLater,
                            canLoadEarlier = if (prepend) false else cur.canLoadEarlier,
                            canLoadLater = if (append) false else cur.canLoadLater,
                            error = err.message ?: "Nepodařilo se načíst spoje."
                        )
                    )
                }
                if (showFeedback) notifyToast(err.message ?: "Nepodařilo se načíst spoje", true)
            }
        }
        if (!prepend && !append) {
            transitSearchMainJob = launchedJob
        } else {
            transitSearchPageJob = launchedJob
        }
    }

    private fun isCancelledError(err: Throwable): Boolean =
        err is kotlinx.coroutines.CancellationException ||
            err.cause is kotlinx.coroutines.CancellationException ||
            err.message?.contains("canceled", ignoreCase = true) == true ||
            err.message?.contains("cancelled", ignoreCase = true) == true

    private fun fallbackCacheToastMessage(err: Throwable, isTimetableOnly: Boolean = false): String {
        val isOffline = (err is NetworkException && err.isOffline) || !studentApp.networkMonitor.checkOnlineNow()
        return when {
            isOffline -> if (isTimetableOnly) "Offline · uložený rozvrh" else "Offline · uložená data"
            err is NetworkException && err.isTimeout -> "Školní server neodpovídá"
            err is ApiException && err.statusCode >= 500 -> "Chyba školního serveru"
            else -> "Chyba školního serveru"
        }
    }

    fun notifyToast(message: String, isError: Boolean = false) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        val nowMs = android.os.SystemClock.elapsedRealtime()
        if (clean == lastToastText && nowMs - lastToastAtMs < 1500L) return
        lastToastText = clean
        lastToastAtMs = nowMs
        val id = nextToastSeq++
        val tone = when {
            isError -> ToastTone.ERROR
            clean.contains("offline", ignoreCase = true) ||
                clean.contains("školního serveru", ignoreCase = true) ||
                clean.contains("školní server", ignoreCase = true) -> ToastTone.INFO
            else -> ToastTone.SUCCESS
        }
        val msg = ToastMessage(id = id, text = clean, tone = tone)
        _toasts.update { cur -> (cur + msg).takeLast(1) }
        viewModelScope.launch {
            kotlinx.coroutines.delay(if (isError) 3600L else 2800L)
            dismissToast(id)
        }
    }

    fun loadStravaCanteens() {
        if (_uiState.value.stravaCanteens.isNotEmpty()) return
        viewModelScope.launch {
            repo.fetchStravaCanteens().onSuccess { list ->
                _uiState.update { it.copy(stravaCanteens = list) }
            }
        }
    }

    fun ensureStravaLoadedForWidget() {
        val st = _uiState.value
        if (st.stravaData != null || st.stravaLoading) return
        val activeProvider = st.linkedAccounts.firstOrNull { it.id == st.activeAccountId }?.provider ?: "bakalari"
        if (!st.stravaSummary.isLinked && activeProvider != "edupage") return
        if (!studentApp.networkMonitor.checkOnlineNow()) return
        loadStravaMenu()
    }

    fun loadStravaMenu(preferEdupage: Boolean = false, showFeedback: Boolean = false) {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return
        val initialProvider = _uiState.value.linkedAccounts
            .firstOrNull { it.id == accountId }?.provider ?: "bakalari"
        val initialCanHaveMenu = preferEdupage || _uiState.value.stravaSummary.isLinked || initialProvider == "edupage"
        if (!initialCanHaveMenu && !showFeedback) {
            _uiState.update { it.copy(stravaLoading = false) }
            return
        }
        viewModelScope.launch {
            if (initialCanHaveMenu) {
                _uiState.update { it.copy(stravaLoading = true) }
            }
            val activeProvider = _uiState.value.linkedAccounts
                .firstOrNull { it.id == accountId }?.provider ?: "bakalari"
            val summary = repo.getStravaStatus(token).getOrNull() ?: _uiState.value.stravaSummary
            val useEdupage = preferEdupage || (!summary.isLinked && activeProvider == "edupage")
            if (_uiState.value.activeAccountId != accountId) return@launch
            _uiState.update { it.copy(stravaSummary = summary) }
            if (!summary.isLinked && !useEdupage) {
                _uiState.update { it.copy(stravaData = null, stravaLoading = false, stravaChanges = emptyMap()) }
                if (showFeedback) notifyToast("Strava.cz není k účtu připojena")
                return@launch
            }
            repo.fetchStravaMenu(token, accountId, preferEdupage = useEdupage)
                .onSuccess { data ->
                    if (_uiState.value.activeAccountId != accountId) return@onSuccess
                    _uiState.update {
                        it.copy(
                            stravaData = data,
                            stravaLoading = false,
                            stravaChanges = emptyMap()
                        )
                    }
                    MealWidgetProvider.syncMealData(studentApp, data)
                    if (showFeedback) notifyToast("Jídelníček aktualizován")
                }
                .onFailure { err ->
                    if (_uiState.value.activeAccountId != accountId) return@onFailure
                    _uiState.update { it.copy(stravaLoading = false) }
                    if ((!useEdupage && summary.isLinked) || showFeedback) {
                        notifyToast(err.message ?: "Strava.cz není dostupná", true)
                    }
                }
        }
    }

    fun connectStrava(cislo: String, jmeno: String, heslo: String) {
        val token = settings.sessionToken
        if (token.isBlank()) return
        if (cislo.isBlank() || jmeno.isBlank() || heslo.isBlank()) {
            notifyToast("Vyplň číslo jídelny, uživatelské jméno i heslo.", true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(stravaLoading = true) }
            repo.saveStravaCredentials(token, cislo.trim(), jmeno.trim(), heslo)
                .onSuccess { summary ->
                    _uiState.update { it.copy(stravaSummary = summary) }
                    notifyToast("Jídelna Strava.cz připojena")
                    loadStravaMenu()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(stravaLoading = false) }
                    notifyToast(err.message ?: "Přihlášení ke Strava.cz selhalo", true)
                }
        }
    }

    fun unlinkStrava() {
        val token = settings.sessionToken
        if (token.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(stravaLoading = true) }
            repo.unlinkStrava(token)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            stravaSummary = StravaSummary(),
                            stravaData = null,
                            stravaChanges = emptyMap(),
                            stravaLoading = false
                        )
                    }
                    MealWidgetProvider.clearMealData(studentApp)
                    notifyToast("Strava.cz odpojena")
                }
                .onFailure { err ->
                    _uiState.update { it.copy(stravaLoading = false) }
                    notifyToast(err.message ?: "Odpojení selhalo", true)
                }
        }
    }

    fun getStravaMealStatus(meal: StravaMealItem, effectivePocet: Int): StravaMealStatus {
        val n = meal.name.lowercase()
        if (n.contains("prázdniny") || n.contains("svátek") || n.contains("ředitelské volno")) {
            return StravaMealStatus.HOLIDAY
        }
        if (!meal.isEdupage && meal.price <= 0.0) {
            return StravaMealStatus.FREE
        }
        if (meal.edupageStav == "V") return StravaMealStatus.LOCKED
        if (effectivePocet > 0 && meal.nelzeZm == "I") return StravaMealStatus.LOCKED
        if (effectivePocet <= 0 && meal.nelzeObj == "I") return StravaMealStatus.LOCKED
        return StravaMealStatus.ORDERABLE
    }

    fun toggleStravaMeal(meal: StravaMealItem, dayMeals: List<StravaMealItem>) {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || _uiState.value.stravaStagingVeta != null || _uiState.value.stravaLoading) return

        val effectivePocet = _uiState.value.stravaChanges[meal.veta] ?: meal.orderedCount
        if (getStravaMealStatus(meal, effectivePocet) != StravaMealStatus.ORDERABLE) return
        val targetPocet = if (effectivePocet > 0) 0 else 1

        viewModelScope.launch {
            _uiState.update { it.copy(stravaStagingVeta = meal.veta) }
            if (meal.isEdupage && !meal.edupageMetaJson.isNullOrBlank()) {
                repo.orderEdupageMeal(token, accountId, meal.edupageMetaJson, targetPocet)
                    .onSuccess {
                        _uiState.update { it.copy(stravaStagingVeta = null) }
                        notifyToast(if (targetPocet == 0) "Oběd odhlášen" else "Objednávka uložena")
                        loadStravaMenu(preferEdupage = true)
                    }
                    .onFailure { err ->
                        _uiState.update { it.copy(stravaStagingVeta = null) }
                        notifyToast(err.message ?: "Objednávku pro tento den nelze změnit", true)
                    }
                return@launch
            }

            repo.stageStravaMeal(token, meal.veta, targetPocet)
                .onSuccess { updates ->
                    _uiState.update { state ->
                        val newChanges = state.stravaChanges.toMutableMap()
                        var updatedData = state.stravaData
                        if (updates.isNotEmpty()) {
                            val updMap = updates.associateBy { it.veta }
                            updatedData = updatedData?.let { sd ->
                                sd.copy(days = sd.days.map { day ->
                                    if (day.datum != meal.datum) day else {
                                        day.copy(meals = day.meals.map { dm ->
                                            val upd = updMap[dm.veta] ?: return@map dm
                                            if (upd.pocet != null) {
                                                if (upd.pocet == dm.orderedCount) newChanges.remove(dm.veta)
                                                else newChanges[dm.veta] = upd.pocet
                                            }
                                            dm.copy(
                                                nelzeObj = upd.nelzeObj ?: dm.nelzeObj,
                                                nelzeZm = upd.nelzeZm ?: dm.nelzeZm
                                            )
                                        })
                                    }
                                })
                            }
                        } else {
                            if (targetPocet == 1) {
                                for (other in dayMeals) {
                                    if (other.veta != meal.veta) {
                                        val otherEff = newChanges[other.veta] ?: other.orderedCount
                                        if (otherEff > 0) newChanges[other.veta] = 0
                                    }
                                }
                            }
                            if (targetPocet == meal.orderedCount) newChanges.remove(meal.veta)
                            else newChanges[meal.veta] = targetPocet
                        }
                        state.copy(
                            stravaStagingVeta = null,
                            stravaData = updatedData,
                            stravaChanges = newChanges
                        )
                    }
                    _uiState.value.stravaData?.let { MealWidgetProvider.syncMealData(studentApp, it) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(stravaStagingVeta = null) }
                    notifyToast(err.message ?: "Nepodařilo se změnit objednávku", true)
                }
        }
    }

    fun clearStravaChanges() {
        if (_uiState.value.stravaChanges.isEmpty()) return
        _uiState.update { it.copy(stravaChanges = emptyMap()) }
        notifyToast("Neuložené změny jídelny zrušeny")
    }

    fun saveStravaChanges() {
        val token = settings.sessionToken
        val changes = _uiState.value.stravaChanges
        if (token.isBlank() || changes.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(stravaSaving = true) }
            repo.saveStravaOrders(token, changes.entries.map { it.key to it.value })
                .onSuccess {
                    _uiState.update { it.copy(stravaSaving = false, stravaChanges = emptyMap()) }
                    notifyToast("Objednávky jídelny uloženy")
                    loadStravaMenu()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(stravaSaving = false) }
                    notifyToast(err.message ?: "Uložení objednávek selhalo", true)
                }
        }
    }

    fun loadHistory(showFeedback: Boolean = false) {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            _uiState.update { it.copy(historySubjects = emptyList(), historyLoading = true) }
            val loaded = mutableListOf<HistorySubjectGroup>()
            try {
                repo.streamHistory(token, accountId).collect { group ->
                    if (_uiState.value.activeAccountId != accountId) return@collect
                    val existingIdx = loaded.indexOfFirst { it.subject == group.subject }
                    if (existingIdx >= 0) loaded[existingIdx] = group else loaded.add(group)
                    _uiState.update { it.copy(historySubjects = loaded.toList()) }
                }
                if (_uiState.value.activeAccountId == accountId) {
                    _uiState.update { it.copy(historyLoading = false) }
                    if (showFeedback) notifyToast("Historie učiva aktualizována")
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (err: Throwable) {
                if (_uiState.value.activeAccountId == accountId) {
                    _uiState.update { it.copy(historyLoading = false) }
                    notifyToast(err.message ?: "Nepodařilo se načíst historii učiva", true)
                }
            }
        }
    }

    fun submitExcuse(
        dateFrom: String,
        dateTo: String,
        text: String,
        messageType: String = "",
        recipientType: String = "",
        recipients: List<String> = emptyList(),
        periodFrom: Int? = null,
        periodTo: Int? = null,
        onSuccess: () -> Unit = {}
    ) {
        val token = settings.sessionToken
        val accountId = _uiState.value.activeAccountId
        if (token.isBlank() || accountId.isBlank()) return
        val fromClean = dateFrom.trim()
        val toClean = dateTo.trim()
        val textClean = text.trim()
        if (fromClean.isBlank() || toClean.isBlank() || textClean.isBlank()) {
            notifyToast("Vyplň datum i důvod omluvenky.", true)
            return
        }
        if (fromClean.length >= 10 && toClean.length >= 10 && toClean.take(10) < fromClean.take(10)) {
            notifyToast("Koncové datum nemůže být před počátečním.", true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(excuseSubmitting = true) }
            repo.submitAbsenceExcuse(
                token = token,
                accountId = accountId,
                dateFrom = fromClean,
                dateTo = toClean,
                text = textClean,
                messageType = messageType,
                recipientType = recipientType,
                recipients = recipients,
                periodFrom = periodFrom,
                periodTo = periodTo
            )
                .onSuccess {
                    _uiState.update { it.copy(excuseSubmitting = false) }
                    notifyToast("Omluvenka odeslána")
                    onSuccess()
                    refreshAll(silent = true)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(excuseSubmitting = false) }
                    notifyToast(err.message ?: "Odeslání omluvenky selhalo", true)
                }
        }
    }

    private var settingsSyncJob: Job? = null
    @Volatile
    private var hasPendingLocalSettingsSync: Boolean = false

    private fun scheduleCloudSettingsSync(immediate: Boolean = false) {
        val state = _uiState.value
        val expectedToken = settings.sessionToken
        val expectedUserId = state.centralUser?.id.orEmpty().ifBlank { settings.activeUserId }
        val expectedAccountId = state.activeAccountId
        if (state.isGuest || expectedToken.isBlank()) return
        val activeAcc = state.linkedAccounts.firstOrNull { it.id == expectedAccountId }
            ?: state.linkedAccounts.firstOrNull()
        if (activeAcc != null && !activeAcc.syncSettingsEnabled) return
        hasPendingLocalSettingsSync = true
        settingsSyncJob?.cancel()
        settingsSyncJob = viewModelScope.launch {
            if (!immediate) {
                kotlinx.coroutines.delay(250)
            }
            if (settings.sessionToken != expectedToken) return@launch
            val curUserId = _uiState.value.centralUser?.id.orEmpty().ifBlank { settings.activeUserId }
            if (expectedUserId.isNotBlank() && curUserId != expectedUserId) return@launch
            if (_uiState.value.activeAccountId != expectedAccountId) return@launch
            val payload = buildSyncSettingsJsonString(expectedAccountId)
            val centralRes = repo.saveCentralSettings(expectedToken, payload).onFailure { err ->
                android.util.Log.w("BakaPlusSync", "saveCentralSettings failed: ${err.message}")
            }
            if (expectedAccountId.isNotBlank() && (activeAcc == null || activeAcc.syncSettingsEnabled)) {
                repo.setAccountSyncSettings(
                    expectedToken,
                    expectedAccountId,
                    syncEnabled = true,
                    settingsJson = payload
                ).onFailure { err ->
                    android.util.Log.w("BakaPlusSync", "setAccountSyncSettings failed: ${err.message}")
                }
            }
            if (centralRes.isSuccess) {
                hasPendingLocalSettingsSync = false
            }
        }
    }

    private fun buildSyncSettingsJsonString(activeAccId: String = _uiState.value.activeAccountId): String {
        val w = settings.widgetsPrefs
        val activeWeightsObj = JSONObject().apply {
            customWeightsMap.forEach { (k, v) -> if (v > 0.0) put(k, v) }
        }
        val byAccountObj = JSONObject()
        _uiState.value.linkedAccounts.forEach { acc ->
            val map = if (acc.id == activeAccId) customWeightsMap else loadCustomWeights(acc.id)
            if (map.isNotEmpty()) {
                byAccountObj.put(
                    acc.id,
                    JSONObject().apply { map.forEach { (k, v) -> if (v > 0.0) put(k, v) } }
                )
            }
        }
        return JSONObject().apply {
            put("lightMode", settings.themeMode == AppThemeMode.LIGHT)
            put("amoledMode", settings.themeMode == AppThemeMode.DARK)
            put("nativeThemeMode", settings.themeMode.value)
            put("defaultTab", settings.defaultTabId)
            put("nativeDefaultTab", settings.defaultTabId)
            put("colorMarks", settings.colorMarks)
            put("defaultMarksView", settings.defaultMarksView)
            put("defaultSimWeight", settings.defaultSimWeight)
            put("includePointMarks", settings.includePointMarks)
            put("privacyBlur", settings.privacyBlur)
            put("blurName", settings.blurName)
            put("customDisplayName", settings.customDisplayName)
            put("chatPlacement", settings.chatPlacement)
            put("hiddenMenuSections", JSONArray(encodeStringListJson(settings.hiddenMenuSections.sorted())))
            put("bottomNavTabs", JSONArray(encodeStringListJson(settings.bottomNavOrder)))
            put("hideTips", settings.hideTips)
            put("showRecordedHighlight", settings.showRecordedHighlight)
            put("customWeights", activeWeightsObj)
            if (byAccountObj.length() > 0) put("customWeightsByAccount", byAccountObj)
            runCatching {
                val transitJson = jsonCodec.encodeToString(TransitConfig.serializer(), _uiState.value.transitConfig)
                put("transitConfig", JSONObject(transitJson))
            }
            put(
                "dashboardWidgets",
                JSONObject().apply {
                    put("average", w.showAverage)
                    put("homeworks", w.showHomeworks)
                    put("permanentTimetableBtn", w.showPermanentBtn)
                    put("downloadTimetableBtn", w.showDownloadBtn)
                    put("transit", w.showTransit)
                    put("meal", w.showMeal)
                    if (w.layout.isNotEmpty()) {
                        put("layout", JSONArray(encodeWidgetLayoutJson(w.layout)))
                    }
                }
            )
        }.toString()
    }

    private fun applyCloudSettingsObject(
        obj: JsonObject?,
        targetAccountId: String = _uiState.value.activeAccountId,
        targetUserId: String = settings.activeUserId
    ) {
        if (obj == null) return
        val nativeThemeVal = obj["nativeThemeMode"]?.jsonPrimitive?.intOrNull
        if (nativeThemeVal != null) {
            settings.themeMode = AppThemeMode.fromValue(nativeThemeVal)
        } else {
            val light = obj["lightMode"]?.jsonPrimitive?.booleanOrNull
            if (light != null) {
                settings.themeMode = if (light) AppThemeMode.LIGHT else AppThemeMode.DARK
            }
        }
        val syncedDefaultTab = (obj["nativeDefaultTab"] ?: obj["defaultTab"])?.jsonPrimitive?.content?.trim()
        if (syncedDefaultTab != null && syncedDefaultTab in ALL_BOTTOM_NAV_TAB_IDS) {
            settings.defaultTabId = syncedDefaultTab
        }
        obj["defaultMarksView"]?.jsonPrimitive?.content?.let {
            settings.defaultMarksView = it
        }
        obj["colorMarks"]?.jsonPrimitive?.booleanOrNull?.let { settings.colorMarks = it }
        obj["defaultSimWeight"]?.jsonPrimitive?.intOrNull?.let { settings.defaultSimWeight = it }
        obj["includePointMarks"]?.jsonPrimitive?.booleanOrNull?.let { settings.includePointMarks = it }
        obj["privacyBlur"]?.jsonPrimitive?.booleanOrNull?.let { settings.privacyBlur = it }
        obj["blurName"]?.jsonPrimitive?.booleanOrNull?.let { settings.blurName = it }
        obj["customDisplayName"]?.jsonPrimitive?.let {
            if (it.isString) settings.customDisplayName = it.content.trim().take(48)
        }
        obj["chatPlacement"]?.jsonPrimitive?.let {
            if (it.isString) settings.chatPlacement = it.content.trim()
        }
        obj["hiddenMenuSections"]?.let { el ->
            runCatching {
                val list = el.jsonArray.mapNotNull { it.jsonPrimitive.content.trim().takeIf { s -> s.isNotEmpty() } }
                settings.hiddenMenuSections = list.filter { it in HIDEABLE_MENU_SECTION_KEYS }.toSet()
            }
        }
        val tabsEl = obj["bottomNavTabs"]
        if (tabsEl != null) {
            runCatching {
                val list = tabsEl.jsonArray.mapNotNull { it.jsonPrimitive.content.trim().takeIf { s -> s.isNotEmpty() } }
                if (list.isNotEmpty()) {
                    val normalized = normalizeBottomNavOrder(list)
                    settings.bottomNavOrder = normalized
                    if ("chat" in normalized && settings.chatPlacement != "navbar") {
                        settings.chatPlacement = "navbar"
                    } else if ("chat" !in normalized && settings.chatPlacement == "navbar") {
                        settings.chatPlacement = "menu"
                    }
                }
            }
        } else {
            obj["bottomNavOrder"]?.let { el ->
                runCatching {
                    val list = el.jsonArray.mapNotNull { it.jsonPrimitive.content.trim().takeIf { s -> s.isNotEmpty() } }
                    if (list.isNotEmpty()) {
                        val filtered = if (settings.chatPlacement == "navbar") list else list.filterNot { it == "chat" }
                        settings.bottomNavOrder = normalizeBottomNavOrder(filtered)
                    }
                }
            }
        }
        if (settings.defaultTabId !in settings.bottomNavOrder) {
            settings.defaultTabId = "dashboard"
        }
        obj["hideTips"]?.jsonPrimitive?.booleanOrNull?.let { settings.hideTips = it }
        obj["showRecordedHighlight"]?.jsonPrimitive?.booleanOrNull?.let { settings.showRecordedHighlight = it }
        runCatching {
            val byAccObj = obj["customWeightsByAccount"]?.jsonObject
            val cwObj = byAccObj?.get(targetAccountId)?.jsonObject ?: obj["customWeights"]?.jsonObject
            if (cwObj != null && targetAccountId.isNotBlank()) {
                val restored = mutableMapOf<String, Double>()
                cwObj.entries.forEach { (k, v) ->
                    val d = v.jsonPrimitive.doubleOrNull
                    if (d != null && d > 0.0) restored[k] = d
                }
                if (restored.isNotEmpty() || byAccObj?.containsKey(targetAccountId) == true) {
                    customWeightsMap = restored
                    saveCustomWeights(targetAccountId, restored)
                    _uiState.update { it.copy(customWeights = restored.toMap()) }
                }
            }
        }
        runCatching {
            obj["dashboardWidgets"]?.jsonObject?.let { dw ->
                val cur = settings.widgetsPrefs
                val parsedLayout = runCatching {
                    dw["layout"]?.jsonArray?.let { arr ->
                        val seen = HashSet<DashboardWidgetType>()
                        arr.mapNotNull { el ->
                            val itemObj = el.jsonObject
                            val type = DashboardWidgetType.fromId(itemObj["id"]?.jsonPrimitive?.content) ?: return@mapNotNull null
                            if (!seen.add(type)) return@mapNotNull null
                            val sz = DashboardWidgetSize.fromId(itemObj["size"]?.jsonPrimitive?.content)
                            DashboardWidgetTile(type, if (sz in type.supportedSizes) sz else type.defaultSize)
                        }
                    }
                }.getOrNull().orEmpty()
                settings.widgetsPrefs = cur.copy(
                    showAverage = dw["average"]?.jsonPrimitive?.booleanOrNull ?: cur.showAverage,
                    showHomeworks = dw["homeworks"]?.jsonPrimitive?.booleanOrNull ?: cur.showHomeworks,
                    showPermanentBtn = dw["permanentTimetableBtn"]?.jsonPrimitive?.booleanOrNull ?: cur.showPermanentBtn,
                    showDownloadBtn = dw["downloadTimetableBtn"]?.jsonPrimitive?.booleanOrNull ?: cur.showDownloadBtn,
                    showTransit = dw["transit"]?.jsonPrimitive?.booleanOrNull ?: cur.showTransit,
                    showMeal = dw["meal"]?.jsonPrimitive?.booleanOrNull ?: cur.showMeal,
                    layout = parsedLayout.ifEmpty { cur.layout }
                )
            }
        }
        runCatching {
            obj["transitConfig"]?.jsonObject?.let { tcObj ->
                val parsed = jsonCodec.decodeFromJsonElement(TransitConfig.serializer(), tcObj)
                if (targetUserId.isNotBlank()) {
                    settings.setTransitConfigJson(targetUserId, jsonCodec.encodeToString(TransitConfig.serializer(), parsed))
                }
                _uiState.update { it.copy(transitConfig = parsed) }
                if (parsed.enabled && parsed.fromStop != null && parsed.toStop != null) {
                    loadTransitConnections()
                }
            }
        }
        syncSettingsIntoState()
    }

    fun updateTheme(mode: AppThemeMode) {
        settings.themeMode = mode
        notifyToast("Motiv: ${mode.label}")
        scheduleCloudSettingsSync()
    }

    fun updateDefaultTab(tab: MainTab) {
        updateDefaultTabId(tab.id)
    }

    fun updateDefaultTabId(tabId: String) {
        val clean = tabId.trim()
        val state = _uiState.value
        val visible = state.bottomNavOrder.filter { id ->
            when (id) {
                "chat", "transit" -> !state.isGuest
                "omluvenky" -> state.canExcuse
                else -> true
            }
        }
        val safeId = if (clean in visible) clean else "dashboard"
        settings.defaultTabId = safeId
        _uiState.update { it.copy(defaultTabId = safeId, defaultTab = MainTab.fromId(safeId)) }
        notifyToast("Výchozí obrazovka: ${navTabLabel(safeId)}")
        scheduleCloudSettingsSync(immediate = true)
    }

    fun updateDefaultMarksView(view: String) {
        val norm = if (view == "recent") "recent" else "subjects"
        settings.defaultMarksView = norm
        notifyToast(if (norm == "recent") "Výchozí pohled: Nejnovější známky" else "Výchozí pohled: Předměty")
        scheduleCloudSettingsSync()
    }

    fun setColorMarks(enabled: Boolean) {
        settings.colorMarks = enabled
        notifyToast(if (enabled) "Barevné známky zapnuty" else "Barevné známky vypnuty")
        scheduleCloudSettingsSync()
    }

    fun setHapticsEnabled(enabled: Boolean) {
        settings.hapticsEnabled = enabled
        notifyToast(if (enabled) "Haptická odezva zapnuta" else "Haptická odezva vypnuta")
    }

    fun setEnableBlur(enabled: Boolean) {
        settings.enableBlur = enabled
        notifyToast(if (enabled) "Blur zapnut" else "Blur vypnut")
    }

    fun setBiometricLock(enabled: Boolean) {
        settings.biometricLock = enabled
        _uiState.update { it.copy(biometricLock = enabled) }
        notifyToast(if (enabled) "Zamykání aplikace zapnuto" else "Zamykání aplikace vypnuto")
    }

    fun setPrivacyBlur(enabled: Boolean) {
        settings.privacyBlur = enabled
        _uiState.update { it.copy(privacyBlur = enabled, isPrivacyBlurred = enabled) }
        notifyToast(if (enabled) "Rozostření známek zapnuto" else "Rozostření známek vypnuto")
        scheduleCloudSettingsSync()
    }

    fun togglePrivacyBlurPeek() {
        _uiState.update { it.copy(isPrivacyBlurred = !it.isPrivacyBlurred) }
    }

    fun setBlurName(enabled: Boolean) {
        settings.blurName = enabled
        notifyToast(if (enabled) "Skrytí jména zapnuto" else "Skrytí jména vypnuto")
        scheduleCloudSettingsSync()
    }

    fun setCustomDisplayName(name: String) {
        val clean = name.trim().take(48)
        settings.customDisplayName = clean
        syncSettingsIntoState()
        notifyToast(if (clean.isNotBlank()) "Zobrazované jméno: $clean" else "Vlastní jméno zrušeno (skryto)")
        scheduleCloudSettingsSync()
    }

    fun setShowRecordedHighlight(enabled: Boolean) {
        settings.showRecordedHighlight = enabled
        notifyToast(if (enabled) "Zvýraznění zapsaných hodin zapnuto" else "Zvýraznění zapsaných hodin vypnuto")
        scheduleCloudSettingsSync()
    }

    fun setHideTips(hidden: Boolean) {
        settings.hideTips = hidden
        notifyToast(if (hidden) "Tipy byly trvale skryty (lze znovu zapnout v Nastavení)" else "Tipy v Menu znovu zapnuty")
        scheduleCloudSettingsSync()
    }

    fun setIncludePointMarks(enabled: Boolean) {
        settings.includePointMarks = enabled
        notifyToast(if (enabled) "Bodové známky zahrnuty v průměru" else "Bodové známky vyřazeny z průměru")
        scheduleCloudSettingsSync()
        viewModelScope.launch {
            publishComputedData(rawDashboard, _uiState.value.timetableDays)
        }
    }

    fun setDefaultSimWeight(weight: Int) {
        val clamped = weight.coerceIn(1, 100)
        settings.defaultSimWeight = clamped
        notifyToast("Výchozí váha simulátoru: $clamped")
        scheduleCloudSettingsSync()
    }

    fun setWidgetsPrefs(prefs: DashboardWidgetsPrefs, toastMessage: String? = null) {
        settings.widgetsPrefs = prefs
        _uiState.update { it.copy(widgetsPrefs = prefs) }
        if (!toastMessage.isNullOrBlank()) notifyToast(toastMessage)
        scheduleCloudSettingsSync()
    }

    fun updateNotifConfig(cfg: AccountNotifConfig, toastMessage: String? = null) {
        val state = _uiState.value
        val key = state.activeAccountId.ifBlank { settings.activeAccountId }.ifBlank { settings.activeUserId }
        if (state.activeAccountId.isNotBlank() && settings.activeAccountId != state.activeAccountId) {
            settings.activeAccountId = state.activeAccountId
        }
        NotificationPrefs.saveForAccount(settings.prefs, key, cfg)
        _uiState.update { it.copy(notifConfig = cfg) }
        LessonAlarmScheduler.scheduleFromPrefs(studentApp)
        if (!toastMessage.isNullOrBlank()) notifyToast(toastMessage)
    }

    fun updateCentralProfile(
        displayName: String,
        username: String,
        email: String,
        currentPassword: String?,
        onResult: (Boolean, String?) -> Unit
    ) {
        val token = settings.sessionToken
        if (token.isBlank()) return
        viewModelScope.launch {
            repo.updateCentralProfile(token, displayName, username, email, currentPassword)
                .onSuccess { res ->
                    val payload = SessionPayload(
                        user = res.user ?: _uiState.value.centralUser,
                        linkedAccounts = res.linkedAccounts.ifEmpty { _uiState.value.linkedAccounts },
                        strava = res.strava
                    )
                    applySessionPayload(payload, _uiState.value.activeAccountId, persistToken = false)
                    notifyToast(if (res.emailChanged) "Profil uložen. Nový e-mail je potřeba ověřit." else "Údaje účtu byly uloženy")
                    onResult(true, null)
                }
                .onFailure { err ->
                    onResult(false, err.message ?: "Uložení údajů se nezdařilo.")
                }
        }
    }

    fun verifyEmailCode(code: String, onResult: (Boolean, String?) -> Unit) {
        val token = settings.sessionToken
        if (token.isBlank()) return
        viewModelScope.launch {
            repo.verifyEmailCode(token, code)
                .onSuccess { res ->
                    val payload = SessionPayload(
                        user = res.user ?: _uiState.value.centralUser?.copy(emailVerified = true),
                        linkedAccounts = res.linkedAccounts.ifEmpty { _uiState.value.linkedAccounts },
                        strava = res.strava
                    )
                    applySessionPayload(payload, _uiState.value.activeAccountId, persistToken = false)
                    _uiState.update { it.copy(devVerificationCode = null) }
                    notifyToast("E-mail úspěšně ověřen")
                    onResult(true, null)
                }
                .onFailure { err ->
                    onResult(false, err.message ?: "Neplatný kód.")
                }
        }
    }

    fun resendVerificationEmail(onResult: (Boolean, String?) -> Unit) {
        val token = settings.sessionToken
        if (token.isBlank()) return
        viewModelScope.launch {
            repo.resendVerificationEmail(token)
                .onSuccess { devCode ->
                    _uiState.update { it.copy(devVerificationCode = devCode) }
                    notifyToast("Ověřovací e-mail byl odeslán")
                    onResult(true, null)
                }
                .onFailure { err ->
                    onResult(false, err.message ?: "Odeslání selhalo.")
                }
        }
    }

    fun toggleAccountSync(accountId: String) {
        val token = settings.sessionToken
        if (token.isBlank()) return
        val acc = _uiState.value.linkedAccounts.firstOrNull { it.id == accountId } ?: return
        val next = !acc.syncSettingsEnabled
        if (!next) {
            settingsSyncJob?.cancel()
        }
        _uiState.update { state ->
            state.copy(
                linkedAccounts = state.linkedAccounts.map {
                    if (it.id == accountId) it.copy(syncSettingsEnabled = next) else it
                }
            )
        }
        viewModelScope.launch {
            repo.setAccountSyncSettings(
                token = token,
                accountId = accountId,
                syncEnabled = next,
                settingsJson = if (next) buildSyncSettingsJsonString() else null
            ).onSuccess {
                notifyToast(if (next) "Sync nastavení zapnut" else "Sync nastavení vypnut")
            }.onFailure { err ->
                notifyToast(err.message ?: "Změna synchronizace selhala", true)
            }
        }
    }

    fun deleteCentralAccount(password: String, onResult: (Boolean, String?) -> Unit) {
        val token = settings.sessionToken
        if (token.isBlank()) return
        val deletedUserId = _uiState.value.centralUser?.id ?: settings.activeUserId
        viewModelScope.launch {
            repo.deleteCentralAccount(token, password)
                .onSuccess {
                    settingsSyncJob?.cancel()
                    pruneSavedCentralAccountAfterLogout(deletedUserId, token)
                    if (loadSavedCentralAccounts().isEmpty()) {
                        withContext(Dispatchers.IO) { repo.clearAllCache() }
                    } else {
                        withContext(Dispatchers.IO) { repo.clearCachedSession(deletedUserId) }
                    }
                    qeroManager.clearAllOnStudentLogout()
                    MealWidgetProvider.clearMealData(studentApp)
                    settings.clearSession()
                    rawDashboard = null
                    excludedMarkKeys.clear()
                    simulatedMarks.clear()
                    _uiState.value = readInitialSettingsState().copy(isBootstrapped = true, isAuthenticated = false)
                    notifyToast("Účet i všechna data byly trvale smazány")
                    onResult(true, null)
                }
                .onFailure { err ->
                    onResult(false, err.message ?: "Smazání účtu se nezdařilo.")
                }
        }
    }

    fun exportSettingsBackupJson(): String {
        val notif = NotificationPrefs.getForActiveAccount(settings.prefs)
        val settingsObj = JSONObject(buildSyncSettingsJsonString()).apply {
            put("biometricLock", settings.biometricLock)
            put("hapticsEnabled", settings.hapticsEnabled)
            put("enableBlur", settings.enableBlur)
            put("notifMarks", notif.notifMarks)
            put("notifTasks", notif.notifTasks)
            put("notifMessages", notif.notifMessages)
            put("notifNextLesson", notif.notifNextLesson)
            put("notifNextLessonMinutes", notif.notifNextLessonMinutes)
            put("notifWeightThreshold", notif.notifWeightThreshold.toDouble())
            put("notifQuietHours", notif.notifQuietHours)
        }
        return JSONObject().apply {
            put("app", "Student+ Native")
            put("version", BuildConfig.VERSION_NAME)
            put("exportedAt", System.currentTimeMillis())
            put("customWeights", JSONObject().apply { customWeightsMap.forEach { (k, v) -> put(k, v) } })
            put("settings", settingsObj)
        }.toString(2)
    }

    fun importSettingsBackupJson(rawJson: String) {
        runCatching {
            val root = JSONObject(rawJson)
            root.optJSONObject("customWeights")?.let { cw ->
                val accId = _uiState.value.activeAccountId
                if (accId.isNotBlank()) {
                    val restored = mutableMapOf<String, Double>()
                    cw.keys().forEach { k ->
                        val v = cw.optDouble(k, Double.NaN)
                        if (!v.isNaN() && v > 0.0) restored[k] = v
                    }
                    customWeightsMap = restored
                    saveCustomWeights(accId, restored)
                    _uiState.update { it.copy(customWeights = restored.toMap()) }
                }
            }
            val s = root.optJSONObject("settings") ?: root
            if (s.has("nativeThemeMode")) {
                settings.themeMode = AppThemeMode.fromValue(s.optInt("nativeThemeMode"))
            } else if (s.has("lightMode") || s.has("amoledMode")) {
                settings.themeMode = if (s.optBoolean("lightMode", false)) AppThemeMode.LIGHT else AppThemeMode.DARK
            }
            val backupDefaultTab = when {
                s.has("nativeDefaultTab") -> s.optString("nativeDefaultTab").trim()
                s.has("defaultTab") -> s.optString("defaultTab").trim()
                else -> ""
            }
            if (backupDefaultTab in ALL_BOTTOM_NAV_TAB_IDS) {
                settings.defaultTabId = backupDefaultTab
            }
            if (s.has("defaultMarksView")) settings.defaultMarksView = s.optString("defaultMarksView")
            if (s.has("colorMarks")) settings.colorMarks = s.optBoolean("colorMarks", false)
            if (s.has("hapticsEnabled")) settings.hapticsEnabled = s.optBoolean("hapticsEnabled", true)
            if (s.has("enableBlur")) settings.enableBlur = s.optBoolean("enableBlur", false)
            if (s.has("biometricLock")) settings.biometricLock = s.optBoolean("biometricLock", false)
            if (s.has("privacyBlur")) settings.privacyBlur = s.optBoolean("privacyBlur", false)
            if (s.has("blurName")) settings.blurName = s.optBoolean("blurName", false)
            if (s.has("customDisplayName")) settings.customDisplayName = s.optString("customDisplayName", "").trim().take(48)
            if (s.has("chatPlacement")) settings.chatPlacement = s.optString("chatPlacement", "menu")
            s.optJSONArray("hiddenMenuSections")?.let { arr ->
                settings.hiddenMenuSections = decodeStringListJson(arr.toString())
                    .filter { it in HIDEABLE_MENU_SECTION_KEYS }
                    .toSet()
            }
            val backupTabs = s.optJSONArray("bottomNavTabs")
            if (backupTabs != null) {
                val list = decodeStringListJson(backupTabs.toString())
                if (list.isNotEmpty()) {
                    val normalized = normalizeBottomNavOrder(list)
                    settings.bottomNavOrder = normalized
                    if ("chat" in normalized && settings.chatPlacement != "navbar") {
                        settings.chatPlacement = "navbar"
                    } else if ("chat" !in normalized && settings.chatPlacement == "navbar") {
                        settings.chatPlacement = "menu"
                    }
                }
            } else {
                s.optJSONArray("bottomNavOrder")?.let { arr ->
                    val list = decodeStringListJson(arr.toString())
                    if (list.isNotEmpty()) {
                        val filtered = if (settings.chatPlacement == "navbar") list else list.filterNot { it == "chat" }
                        settings.bottomNavOrder = normalizeBottomNavOrder(filtered)
                    }
                }
            }
            if (settings.defaultTabId !in settings.bottomNavOrder) {
                settings.defaultTabId = "dashboard"
            }
            if (s.has("hideTips")) settings.hideTips = s.optBoolean("hideTips", false)
            if (s.has("showRecordedHighlight")) settings.showRecordedHighlight = s.optBoolean("showRecordedHighlight", true)
            if (s.has("includePointMarks")) settings.includePointMarks = s.optBoolean("includePointMarks", false)
            if (s.has("defaultSimWeight")) settings.defaultSimWeight = s.optInt("defaultSimWeight", 1)
            s.optJSONObject("dashboardWidgets")?.let { dw ->
                val cur = settings.widgetsPrefs
                val parsedLayout = dw.optJSONArray("layout")?.let { decodeWidgetLayoutJson(it.toString()) }.orEmpty()
                settings.widgetsPrefs = cur.copy(
                    showAverage = dw.optBoolean("average", cur.showAverage),
                    showHomeworks = dw.optBoolean("homeworks", cur.showHomeworks),
                    showPermanentBtn = dw.optBoolean("permanentTimetableBtn", cur.showPermanentBtn),
                    showDownloadBtn = dw.optBoolean("downloadTimetableBtn", cur.showDownloadBtn),
                    showTransit = dw.optBoolean("transit", cur.showTransit),
                    showMeal = dw.optBoolean("meal", cur.showMeal),
                    layout = parsedLayout.ifEmpty { cur.layout }
                )
            }
            s.optJSONObject("transitConfig")?.let { tcJson ->
                runCatching {
                    val parsed = jsonCodec.decodeFromString(TransitConfig.serializer(), tcJson.toString())
                    val userId = _uiState.value.centralUser?.id ?: settings.activeUserId
                    settings.setTransitConfigJson(userId, jsonCodec.encodeToString(TransitConfig.serializer(), parsed))
                    _uiState.update { it.copy(transitConfig = parsed) }
                    if (parsed.enabled && parsed.fromStop != null && parsed.toStop != null) {
                        loadTransitConnections()
                    }
                }
            }
            val key = _uiState.value.activeAccountId.ifBlank { settings.activeUserId }
            val curNotif = NotificationPrefs.getForActiveAccount(settings.prefs)
            NotificationPrefs.saveForAccount(
                settings.prefs,
                key,
                curNotif.copy(
                    notifMarks = s.optBoolean("notifMarks", curNotif.notifMarks),
                    notifTasks = s.optBoolean("notifTasks", curNotif.notifTasks),
                    notifMessages = s.optBoolean("notifMessages", curNotif.notifMessages),
                    notifNextLesson = s.optBoolean("notifNextLesson", curNotif.notifNextLesson),
                    notifNextLessonMinutes = s.optInt("notifNextLessonMinutes", curNotif.notifNextLessonMinutes).coerceIn(1, 60),
                    notifWeightThreshold = s.optDouble("notifWeightThreshold", curNotif.notifWeightThreshold.toDouble()).toFloat().coerceAtLeast(1f),
                    notifQuietHours = s.optBoolean("notifQuietHours", curNotif.notifQuietHours)
                )
            )
            syncSettingsIntoState()
            LessonAlarmScheduler.scheduleFromPrefs(studentApp)
            scheduleCloudSettingsSync()
            viewModelScope.launch { publishComputedData(rawDashboard, _uiState.value.timetableDays) }
            notifyToast("Záloha obnovena")
        }.onFailure {
            notifyToast("Chybný soubor zálohy", true)
        }
    }

    private fun isRemoteVersionNewer(remoteRaw: String, localRaw: String): Boolean {
        val remoteClean = remoteRaw.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-').substringBefore('+').trim()
        val localClean = localRaw.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-').substringBefore('+').trim()
        if (remoteClean.isBlank()) return false
        if (!remoteClean.contains('.')) {
            val remoteCode = remoteClean.toIntOrNull() ?: return false
            return remoteCode > BuildConfig.VERSION_CODE
        }
        val rParts = remoteClean.split('.').map { it.toIntOrNull() ?: 0 }
        val lParts = localClean.split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (!studentApp.networkMonitor.checkOnlineNow()) {
            if (!silent) {
                notifyToast("Jsi offline — nelze zkontrolovat aktualizace", true)
            }
            return
        }
        viewModelScope.launch {
            repo.checkLatestRelease()
                .onSuccess { rel ->
                    val apk = rel.apkUrl ?: rel.downloadUrl
                    val remoteVer = rel.version.ifBlank { rel.tag }.trim().removePrefix("v").removePrefix("V")
                    val isNewer = rel.ok && !apk.isNullOrBlank() && isRemoteVersionNewer(remoteVer, BuildConfig.VERSION_NAME)
                    if (isNewer) {
                        val shouldShowModal = !silent || dismissedUpdateVersion != remoteVer
                        _uiState.update { it.copy(latestRelease = rel, showUpdateModal = shouldShowModal) }
                        if (!silent && !shouldShowModal) {
                            notifyToast("Dostupná aktualizace $remoteVer")
                        }
                    } else {
                        _uiState.update { it.copy(latestRelease = null, showUpdateModal = false) }
                        if (!silent) {
                            notifyToast("Používáš nejnovější verzi (${BuildConfig.VERSION_NAME})")
                        }
                    }
                }
                .onFailure {
                    if (!silent) {
                        notifyToast("Nepodařilo se zkontrolovat aktualizace", true)
                    }
                }
        }
    }

    fun dismissUpdateModal() {
        if (_uiState.value.updateProgress != null) return
        val remoteVer = _uiState.value.latestRelease?.let {
            it.version.ifBlank { it.tag }.trim().removePrefix("v").removePrefix("V")
        }
        if (!remoteVer.isNullOrBlank()) {
            dismissedUpdateVersion = remoteVer
        }
        _uiState.update { it.copy(showUpdateModal = false) }
    }

    fun installLatestRelease() {
        val rel = _uiState.value.latestRelease ?: return
        val apk = rel.apkUrl ?: rel.downloadUrl ?: return
        _uiState.update { it.copy(updateProgress = 0, showUpdateModal = true) }
        _effects.trySend(UiEffect.TriggerApkUpdate(apk))
    }

    fun setUpdateProgress(progress: Int?) {
        _uiState.update { it.copy(updateProgress = progress) }
    }

    fun clearLocalCache() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.clearAllCache()
            notifyToast("Mezipaměť vymazána")
            refreshAll(silent = false)
        }
    }

    fun logout(onLoggedOut: () -> Unit = {}) {
        switchCentralJob?.cancel()
        viewModelScope.launch {
            settingsSyncJob?.cancel()
            val token = settings.sessionToken
            val fcm = settings.fcmToken
            val removedUserId = _uiState.value.centralUser?.id ?: settings.activeUserId
            if (token.isNotBlank()) {
                repo.logout(token, fcm)
            }
            pruneSavedCentralAccountAfterLogout(removedUserId, token)
            if (loadSavedCentralAccounts().isEmpty()) {
                withContext(Dispatchers.IO) { repo.clearAllCache() }
            } else {
                withContext(Dispatchers.IO) { repo.clearCachedSession(removedUserId) }
            }
            qeroManager.clearAllOnStudentLogout()
            MealWidgetProvider.clearMealData(studentApp)
            settings.clearSession()
            rawDashboard = null
            excludedMarkKeys.clear()
            simulatedMarks.clear()
            _uiState.value = readInitialSettingsState().copy(isBootstrapped = true, isAuthenticated = false)
            onLoggedOut()
        }
    }

    private fun pruneSavedCentralAccountAfterLogout(userId: String, token: String) {
        val current = loadSavedCentralAccounts()
        if (current.isEmpty()) return
        val remaining = current.filterNot { acc ->
            (userId.isNotBlank() && acc.userId == userId) ||
                (token.isNotBlank() && acc.token == token)
        }
        if (remaining.size != current.size) {
            saveSavedCentralAccounts(remaining)
        }
        val currentPrimary = settings.primaryCentralUserId
        if (currentPrimary.isNotBlank() &&
            ((userId.isNotBlank() && currentPrimary == userId) || remaining.none { it.userId == currentPrimary })
        ) {
            settings.primaryCentralUserId = ""
        }
        if (remaining.size > 1 && settings.primaryCentralUserId.isBlank() && settings.autoLoginEnabled) {
            settings.autoLoginEnabled = false
        }
    }

    private fun handleExpiredSession() {
        switchCentralJob?.cancel()
        val token = settings.sessionToken
        val expiredUserId = _uiState.value.centralUser?.id ?: settings.activeUserId
        pruneSavedCentralAccountAfterLogout(expiredUserId, token)
        qeroManager.clearAllOnStudentLogout()
        settings.clearSession()
        rawDashboard = null
        _uiState.update {
            it.copy(
                isAuthenticated = false,
                isLoading = false,
                isRefreshing = false,
                isTimetableLoading = false,
                savedCentralAccounts = loadSavedCentralAccounts(),
                primaryCentralUserId = settings.primaryCentralUserId,
                autoLoginEnabled = settings.autoLoginEnabled,
                authError = "Relace vypršela, přihlas se prosím znovu."
            )
        }
    }

    private fun applySessionPayload(
        payload: SessionPayload,
        activeAccountId: String,
        persistToken: Boolean,
        applySettings: Boolean = true
    ) {
        val targetUserId = payload.user?.id.orEmpty().ifBlank { settings.activeUserId }
        if (!payload.isGuest && targetUserId.isNotBlank() && settings.activeUserId != targetUserId) {
            settings.activeUserId = targetUserId
        }
        if (activeAccountId.isNotBlank() && (persistToken || settings.activeAccountId != activeAccountId)) {
            settings.activeAccountId = activeAccountId
        }
        val activeAcc = payload.linkedAccounts.firstOrNull { it.id == activeAccountId }
            ?: payload.linkedAccounts.firstOrNull()
        val display = activeAcc?.name?.ifBlank { activeAcc.username }
            ?: payload.user?.displayName?.ifBlank { payload.user.username ?: "" }
            ?: "Student"

        val hasCloudSettings = payload.settings != null && !payload.isGuest && (activeAcc == null || activeAcc.syncSettingsEnabled)
        if (applySettings && hasCloudSettings && !hasPendingLocalSettingsSync) {
            applyCloudSettingsObject(payload.settings, activeAccountId, targetUserId)
        } else if (activeAccountId.isNotBlank()) {
            customWeightsMap = loadCustomWeights(activeAccountId).toMutableMap()
        }

        val resolvedTransitCfg = loadTransitConfig(targetUserId)
        val resolvedPinned = loadPinnedTransit(targetUserId)
        val resolvedRecents = loadRecentTransitRoutes(targetUserId)

        _uiState.update {
            it.copy(
                centralUser = payload.user,
                linkedAccounts = payload.linkedAccounts,
                activeAccountId = activeAccountId,
                studentDisplayName = display,
                stravaSummary = payload.strava,
                customWeights = customWeightsMap.toMap(),
                transitConfig = resolvedTransitCfg,
                pinnedTransit = resolvedPinned,
                transitSearch = it.transitSearch.copy(recentRoutes = resolvedRecents)
            )
        }
        syncSettingsIntoState()

        // Silently migrate existing EduPage accounts from Variant B (backend-only) to Variant A
        // (phone-direct ESID) in the background so interactive timetable requests bypass the VPS IP.
        if (!payload.isGuest && activeAcc != null && activeAcc.provider.equals("edupage", ignoreCase = true)) {
            val tok = settings.sessionToken
            if (tok.isNotBlank() && activeAcc.id.isNotBlank()) {
                viewModelScope.launch(Dispatchers.IO) {
                    repo.ensureEdupageDirectMigrated(tok, activeAcc.id)
                }
            }
        }
    }

    private fun resolveAccountId(payload: SessionPayload?, savedId: String): String {
        val accounts = payload?.linkedAccounts.orEmpty()
        if (savedId.isNotBlank() && accounts.any { it.id == savedId }) return savedId
        val primary = payload?.user?.primaryAccountId
        if (!primary.isNullOrBlank() && accounts.any { it.id == primary }) return primary
        return accounts.firstOrNull()?.id ?: savedId
    }

    private suspend fun publishComputedData(dash: DashboardDataResponse?, tt: List<TimetableDay>) {
        dataMutex.withLock {
            publishComputedDataLocked(dash, tt)
        }
    }

    private suspend fun publishComputedDataLocked(dash: DashboardDataResponse?, tt: List<TimetableDay>) {
        rawDashboard = dash
        val snapshotExcluded = excludedMarkKeys.toMap()
        val snapshotSim = simulatedMarks.toMap()
        val snapshotWeights = customWeightsMap.toMap()
        val includePoints = settings.includePointMarks

        val computed = withContext(Dispatchers.Default) {
            val marks = (dash?.marks ?: emptyList()).map { s ->
                computeSubjectMarks(
                    s,
                    snapshotExcluded[s.subjectName].orEmpty(),
                    snapshotSim[s.subjectName].orEmpty(),
                    snapshotWeights,
                    includePoints
                )
            }
            val numericSubjectAvgs = marks.mapNotNull { it.computedAverage.replace(",", ".").toDoubleOrNull() }
            val overallAvg = if (numericSubjectAvgs.isNotEmpty()) {
                String.format(Locale.US, "%.2f", numericSubjectAvgs.average())
            } else {
                "—"
            }

            val today = LocalDate.now()
            val schoolYearStart = computeSchoolYearStart(today)
            val mappedHomeworks = (dash?.homeworksList ?: emptyList()).map { hw -> toUiHomework(hw, today, schoolYearStart) }
            val activeHw = mappedHomeworks.filter { !it.isLocked }
                .sortedByDescending { it.deadlineIso }
            val historyHw = mappedHomeworks.filter { it.isLocked }
                .sortedByDescending { it.deadlineIso }
            val pendingCount = activeHw.count { !it.isDone }

            val received = (dash?.messages ?: emptyList()).map(::toUiKomens)
            val sent = (dash?.sentMessages ?: emptyList()).map(::toUiKomens)
            val unreadCount = received.count { it.raw.unread || (it.raw.canConfirm && !it.raw.confirmed) }
            val resolvedCanExcuse = dash?.canExcuse ?: (
                (dash?.messageTypes ?: emptyList()).any { mt ->
                    val eff = mt.effectiveCode().uppercase()
                    val ab = mt.abbrev.uppercase()
                    val abbr = mt.abbreviation.uppercase()
                    val cd = mt.code.uppercase()
                    val nm = mt.name.lowercase()
                    val id = mt.id.uppercase()
                    eff.contains("OMLUV") || ab.contains("OMLUV") || abbr.contains("OMLUV") ||
                        cd.contains("OMLUV") || id.contains("OMLUV") || nm.contains("omluv")
                } || dash?.user?.userType.equals("parents", ignoreCase = true)
            )

            ComputedSnapshot(
                subjects = marks,
                overallAverage = overallAvg,
                activeHomeworks = activeHw,
                historyHomeworks = historyHw,
                pendingCount = pendingCount,
                received = received,
                sent = sent,
                unreadCount = unreadCount,
                displayName = dash?.user?.displayName?.takeIf { it.isNotBlank() },
                canExcuse = resolvedCanExcuse,
                messageTypes = dash?.messageTypes ?: emptyList()
            )
        }

        _uiState.update { state ->
            // Preserve lazy-loaded absence details for the same account across dashboard refreshes.
            val mergedAbsence = if (dash == null) null else dash.absence?.let { freshAbs ->
                val prevAbs = state.absence
                if (freshAbs.dailyDetails.isEmpty() && prevAbs != null && prevAbs.dailyDetails.isNotEmpty()) {
                    freshAbs.copy(
                        dailyDetails = prevAbs.dailyDetails,
                        unresolvedHours = freshAbs.unresolvedHours.ifEmpty { prevAbs.unresolvedHours }
                    )
                } else {
                    freshAbs
                }
            }
            state.copy(
                timetableDays = tt,
                subjects = computed.subjects,
                overallAverage = computed.overallAverage,
                activeHomeworks = computed.activeHomeworks,
                historyHomeworks = computed.historyHomeworks,
                pendingHomeworkCount = computed.pendingCount,
                receivedMessages = computed.received,
                sentMessages = computed.sent,
                unreadMessagesCount = computed.unreadCount,
                canExcuse = computed.canExcuse,
                komensMessageTypes = if (dash == null) emptyList() else computed.messageTypes.ifEmpty { state.komensMessageTypes },
                certificates = if (dash == null) emptyList() else dash.certificates,
                absence = mergedAbsence,
                measures = if (dash == null) emptyList() else dash.measures,
                studentDisplayName = computed.displayName ?: state.studentDisplayName
            )
        }
    }

    private fun registerPushIfPossible(token: String, accountId: String) {
        val fcm = settings.fcmToken
        if (token.isBlank() || fcm.isBlank()) return
        val deviceId = Settings.Secure.getString(studentApp.contentResolver, Settings.Secure.ANDROID_ID)
            ?: "${Build.MANUFACTURER}-${Build.MODEL}"
        viewModelScope.launch {
            repo.registerPushDevice(token, accountId, fcm, deviceId)
        }
    }

    private fun computeSubjectMarks(
        subject: MarkSubject,
        excluded: Set<Int>,
        simulated: List<Pair<Double, Double>>,
        customWeights: Map<String, Double>,
        includePoints: Boolean
    ): UiMarkSubject {
        var weightedSum = 0.0
        var totalWeight = 0.0
        val sortedMarks = subject.marks.sortedByDescending { parseMarkDateMillis(it.date) }
        val entries = sortedMarks.mapIndexed { idx, mark ->
            val numeric = parseGradeValue(mark.grade)
            val isExcl = idx in excluded
            val cwKey = customWeightKey(subject.subjectName, mark)
            val customW = customWeights[cwKey]?.takeIf { it > 0.0 }
            val effectiveW = customW ?: if (mark.weight > 0.0) mark.weight else 1.0
            val includeThisMark = (!subject.isPointsOnly && !mark.isPoints) || (includePoints && mark.isPoints && numeric != null)
            if (includeThisMark && !isExcl && numeric != null) {
                weightedSum += numeric * effectiveW
                totalWeight += effectiveW
            }
            UiMarkEntry(
                raw = mark,
                displayGrade = mark.grade,
                numericValue = numeric,
                effectiveWeight = effectiveW,
                hasCustomWeight = customW != null,
                isExcluded = isExcl
            )
        } + simulated.map { (simVal, simWeight) ->
            val w = if (simWeight > 0.0) simWeight else 1.0
            weightedSum += simVal * w
            totalWeight += w
            val label = when (simVal) {
                1.5 -> "1-"
                2.5 -> "2-"
                3.5 -> "3-"
                4.5 -> "4-"
                else -> if (simVal % 1.0 == 0.0) simVal.toInt().toString() else String.format(Locale.US, "%.1f", simVal)
            }
            UiMarkEntry(
                raw = MarkItem(grade = label, caption = "Simulace", weight = w),
                displayGrade = label,
                numericValue = simVal,
                effectiveWeight = w,
                hasCustomWeight = false,
                isSimulated = true
            )
        }

        val avg = when {
            subject.isPointsOnly -> subject.average
            totalWeight > 0.0 -> String.format(Locale.US, "%.2f", weightedSum / totalWeight)
            else -> subject.average.ifBlank { "-" }
        }
        return UiMarkSubject(
            subjectName = subject.subjectName,
            subjectAbbrev = subject.subjectAbbrev,
            isPointsOnly = subject.isPointsOnly,
            serverAverage = subject.average,
            computedAverage = avg,
            entries = entries
        )
    }

    private fun parseGradeValue(grade: String): Double? {
        val clean = grade.trim().replace(",", ".")
        if (clean.isEmpty()) return null
        if (clean.endsWith("-")) {
            return clean.dropLast(1).toDoubleOrNull()?.let { it + 0.5 }
        }
        if (clean.endsWith("+")) {
            return clean.dropLast(1).toDoubleOrNull()?.let { (it - 0.25).coerceAtLeast(1.0) }
        }
        return clean.toDoubleOrNull()
    }

    private fun computeSchoolYearStart(today: LocalDate): LocalDate {
        val m = today.monthValue
        val y = today.year
        return when {
            m == 7 || m == 8 -> LocalDate.of(y, 7, 1)
            m < 7 -> LocalDate.of(y - 1, 9, 1)
            else -> LocalDate.of(y, 9, 1)
        }
    }

    private fun parseHomeworkDeadline(raw: String): LocalDate? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        val iso = runCatching { LocalDate.parse(clean.take(10)) }.getOrNull()
        if (iso != null) return iso
        val match = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})""").find(clean) ?: return null
        val (y, m, d) = match.destructured
        return runCatching { LocalDate.of(y.toInt(), m.toInt(), d.toInt()) }.getOrNull()
    }

    private fun toUiHomework(hw: HomeworkItem, today: LocalDate, schoolYearStart: LocalDate): UiHomework {
        val parsedDate = parseHomeworkDeadline(hw.deadline)
        val delta = parsedDate?.let { java.time.temporal.ChronoUnit.DAYS.between(today, it) } ?: 99L
        val label = when {
            delta == 0L -> "Dnes"
            delta == 1L -> "Zítra"
            delta == -1L -> "Včera"
            parsedDate != null -> "${parsedDate.dayOfMonth}. ${parsedDate.monthValue}. ${parsedDate.year}"
            else -> ""
        }
        val formattedDate = parsedDate?.let { "${it.dayOfMonth}. ${it.monthValue}. ${it.year}" }.orEmpty()
        val termLabel = if (parsedDate != null) {
            val y = parsedDate.year
            val m = parsedDate.monthValue
            val sy = if (m >= 9 || m == 1) (if (m == 1) y - 1 else y) else y - 1
            val term = if (m >= 9 || m == 1) "1. pololetí" else "2. pololetí"
            "Školní rok $sy/${sy + 1} • $term"
        } else "Archiv"
        // Treat missing/unparseable deadlines as archived so they never inflate the active count.
        val locked = parsedDate == null || parsedDate.isBefore(schoolYearStart)
        return UiHomework(
            id = hw.id,
            subject = hw.subject,
            plainText = stripHtml(hw.text),
            deadlineIso = hw.deadline,
            deadlineLabel = label,
            formattedDate = formattedDate,
            schoolYearTermLabel = termLabel,
            deadlineDaysDelta = delta,
            isDone = hw.bakalariDone,
            isLocked = locked
        )
    }

    private fun toUiKomens(msg: KomensMessage): UiKomensMessage {
        val plain = stripHtml(msg.text)
        val preview = plain.replace("\n", " ").take(160)
        val date = runCatching {
            val ld = LocalDate.parse(msg.date?.take(10))
            "${ld.dayOfMonth}. ${ld.monthValue}. ${ld.year}"
        }.getOrDefault("")
        return UiKomensMessage(
            raw = msg,
            plainPreview = preview,
            plainFull = plain,
            formattedDate = date
        )
    }

    private fun stripHtml(raw: String): String {
        if (raw.isBlank()) return ""
        return Html.fromHtml(raw, Html.FROM_HTML_MODE_COMPACT)
            .toString()
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun currentWeekDateIso(weekOffset: Int): String {
        val monday = LocalDate.now()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .plusWeeks(weekOffset.toLong())
        return monday.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    private data class ComputedSnapshot(
        val subjects: List<UiMarkSubject>,
        val overallAverage: String,
        val activeHomeworks: List<UiHomework>,
        val historyHomeworks: List<UiHomework>,
        val pendingCount: Int,
        val received: List<UiKomensMessage>,
        val sent: List<UiKomensMessage>,
        val unreadCount: Int,
        val displayName: String?,
        val canExcuse: Boolean,
        val messageTypes: List<KomensMessageTypeRaw>
    )

    companion object {
        private const val KEY_SELECTED_PAGE = "selected_main_page"
        private const val KEY_SELECTED_TAB_ID = "selected_main_tab_id"
    }
}
