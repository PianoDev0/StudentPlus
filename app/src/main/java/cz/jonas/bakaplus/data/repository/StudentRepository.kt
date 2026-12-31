package cz.jonas.bakaplus.data.repository

import android.content.Context
import android.net.Uri
import cz.jonas.bakaplus.data.model.AbsenceDetailsResponse
import cz.jonas.bakaplus.data.model.CentralProfileResponse
import cz.jonas.bakaplus.data.model.DashboardDataResponse
import cz.jonas.bakaplus.data.model.HistorySubjectGroup
import cz.jonas.bakaplus.data.model.KomensMessage
import cz.jonas.bakaplus.data.model.KomensMessageTypeRaw
import cz.jonas.bakaplus.data.model.LegalTermsDocument
import cz.jonas.bakaplus.data.model.LatestReleaseInfo
import cz.jonas.bakaplus.data.model.LinkAccountResponse
import cz.jonas.bakaplus.data.model.SchoolInfo
import cz.jonas.bakaplus.data.model.SessionPayload
import cz.jonas.bakaplus.data.model.StravaCanteen
import cz.jonas.bakaplus.data.model.StravaParsedData
import cz.jonas.bakaplus.data.model.StravaStageUpdate
import cz.jonas.bakaplus.data.model.StravaSummary
import cz.jonas.bakaplus.data.model.TimetableDay
import cz.jonas.bakaplus.data.model.TransitConnectionsResponse
import cz.jonas.bakaplus.data.model.TransitStop
import kotlinx.coroutines.flow.Flow

data class DownloadedAttachment(
    val uri: Uri,
    val fileName: String,
    val mimeType: String
)

interface StudentRepository {
    suspend fun getSchools(): Result<List<SchoolInfo>>
    suspend fun getLegalTerms(): Result<LegalTermsDocument>
    suspend fun sendDailyPing(version: String): Result<Unit>

    suspend fun loginCentral(identifier: String, password: String): Result<SessionPayload>
    suspend fun registerCentral(
        email: String,
        username: String,
        password: String,
        displayName: String,
        acceptedTerms: Boolean = true,
        termsVersion: String = "1.0"
    ): Result<SessionPayload>
    suspend fun loginOneTime(
        baseUrl: String,
        username: String,
        password: String,
        provider: String = "bakalari",
        selectedSubdomain: String? = null,
        selectedUserId: String? = null
    ): Result<SessionPayload>

    suspend fun getSessionMe(token: String): Result<SessionPayload>
    suspend fun getCachedSession(userId: String = ""): SessionPayload?
    suspend fun cacheSession(payload: SessionPayload)
    suspend fun clearCachedSession(userId: String)

    suspend fun linkSchoolAccount(
        token: String,
        baseUrl: String,
        username: String,
        password: String,
        provider: String = "bakalari",
        selectedSubdomain: String? = null,
        selectedUserId: String? = null
    ): Result<LinkAccountResponse>

    suspend fun setPrimaryAccount(token: String, accountId: String): Result<SessionPayload>
    suspend fun removeSchoolAccount(token: String, accountId: String): Result<SessionPayload>
    suspend fun logout(token: String, fcmToken: String?): Result<Unit>

    suspend fun updateCentralProfile(
        token: String,
        displayName: String,
        username: String,
        email: String,
        currentPassword: String?
    ): Result<CentralProfileResponse>
    suspend fun verifyEmailCode(token: String, code: String): Result<CentralProfileResponse>
    suspend fun resendVerificationEmail(token: String): Result<String?>
    suspend fun requestPasswordReset(identifier: String): Result<Pair<String, String?>>
    suspend fun confirmPasswordReset(identifier: String, code: String, newPassword: String): Result<Unit>
    suspend fun confirmPasswordResetWithToken(token: String, newPassword: String): Result<String?>
    suspend fun verifyEmailWithLinkToken(token: String): Result<String?>
    suspend fun deleteCentralAccount(token: String, password: String): Result<Unit>
    suspend fun saveCentralSettings(token: String, settingsJson: String): Result<Unit>
    suspend fun setAccountSyncSettings(token: String, accountId: String, syncEnabled: Boolean, settingsJson: String? = null): Result<Unit>

    suspend fun getCachedDashboard(accountId: String): DashboardDataResponse?
    suspend fun saveCachedDashboard(accountId: String, dashboard: DashboardDataResponse)
    suspend fun fetchDashboard(token: String, accountId: String): Result<DashboardDataResponse>

    suspend fun getCachedTimetable(accountId: String, cacheKey: String): List<TimetableDay>?
    suspend fun fetchTimetable(token: String, accountId: String, type: String = "actual", date: String? = null): Result<List<TimetableDay>>

    suspend fun setHomeworkDone(token: String, accountId: String, homeworkId: String, done: Boolean): Result<Unit>
    suspend fun setHomeworksDoneBulk(token: String, accountId: String, homeworkIds: List<String>, done: Boolean): Result<Int>
    suspend fun markMessageRead(token: String, accountId: String, messageId: String): Result<Unit>
    suspend fun markMessagesReadBulk(token: String, accountId: String, messageIds: List<String>): Result<Int>
    suspend fun confirmMessage(token: String, accountId: String, messageId: String): Result<Unit>
    suspend fun confirmMessagesBulk(token: String, accountId: String, messageIds: List<String>): Result<Int>
    suspend fun fetchNoticeboard(token: String, accountId: String): Result<List<KomensMessage>>
    suspend fun fetchKomensMessageTypes(token: String, accountId: String): Result<List<KomensMessageTypeRaw>>
    suspend fun sendKomensMessage(
        token: String,
        accountId: String,
        messageType: String,
        title: String,
        text: String,
        recipientType: String,
        recipients: List<String>
    ): Result<Unit>
    suspend fun downloadKomensAttachment(
        context: Context,
        token: String,
        accountId: String,
        attachmentId: String,
        suggestedName: String,
        suggestedMime: String = ""
    ): Result<DownloadedAttachment>
    suspend fun fetchAbsenceDetails(token: String, accountId: String): Result<AbsenceDetailsResponse>
    suspend fun searchTransitStops(token: String?, query: String): Result<List<TransitStop>>
    suspend fun fetchTransitConnections(
        token: String?,
        fromId: String,
        toId: String,
        fromName: String,
        toName: String,
        timeIso: String,
        arriveBy: Boolean,
        numItineraries: Int = 4,
        maxTransfers: Int = -1,
        transportModes: String = "all",
        pageCursor: String = "",
        allowPast: Boolean = false
    ): Result<TransitConnectionsResponse>

    suspend fun fetchStravaCanteens(): Result<List<StravaCanteen>>
    suspend fun getStravaStatus(token: String): Result<StravaSummary>
    suspend fun saveStravaCredentials(token: String, cislo: String, jmeno: String, heslo: String): Result<StravaSummary>
    suspend fun unlinkStrava(token: String): Result<Unit>
    suspend fun fetchStravaMenu(token: String, accountId: String, preferEdupage: Boolean = false): Result<StravaParsedData>
    suspend fun stageStravaMeal(token: String, veta: String, pocet: Int): Result<List<StravaStageUpdate>>
    suspend fun orderEdupageMeal(token: String, accountId: String, edupageMetaJson: String, targetPocet: Int): Result<Unit>
    suspend fun saveStravaOrders(token: String, changes: List<Pair<String, Int>>): Result<Unit>

    fun streamHistory(token: String, accountId: String): Flow<HistorySubjectGroup>
    suspend fun fetchHistory(token: String, accountId: String): Result<List<HistorySubjectGroup>>
    suspend fun submitAbsenceExcuse(
        token: String,
        accountId: String,
        dateFrom: String,
        dateTo: String,
        text: String,
        messageType: String = "",
        recipientType: String = "",
        recipients: List<String> = emptyList(),
        periodFrom: Int? = null,
        periodTo: Int? = null
    ): Result<Unit>

    suspend fun registerPushDevice(token: String, accountId: String, fcmToken: String, deviceId: String)
    suspend fun checkLatestRelease(): Result<LatestReleaseInfo>
    suspend fun ensureEdupageDirectMigrated(token: String, accountId: String)

    fun syncTimetableWidget(days: List<TimetableDay>)
    fun clearAllCache()
}
