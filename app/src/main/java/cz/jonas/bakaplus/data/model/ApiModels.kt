package cz.jonas.bakaplus.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SchoolInfo(
    val id: String = "",
    @JsonNames("Name") val name: String = "",
    @JsonNames("Url") val url: String = "",
    @JsonNames("City") val city: String = ""
)

@Serializable
data class CentralUser(
    val id: String = "",
    val username: String? = null,
    val email: String? = null,
    val displayName: String? = null,
    val primaryAccountId: String? = null,
    val createdAt: Long = 0L,
    val emailVerified: Boolean = false,
    val isGuest: Boolean = false
)

@Serializable
data class LinkedSchoolAccount(
    val id: String = "",
    val baseUrl: String = "",
    val username: String = "",
    val name: String = "",
    val className: String = "",
    val provider: String = "bakalari",
    val syncSettingsEnabled: Boolean = true
)

@Serializable
data class StravaSummary(
    val isLinked: Boolean = false,
    val cislo: String = "",
    val jmeno: String = ""
)

@Serializable
data class SessionPayload(
    val sessionToken: String? = null,
    val user: CentralUser? = null,
    val linkedSchool: LinkedSchoolAccount? = null,
    val linkedAccounts: List<LinkedSchoolAccount> = emptyList(),
    val strava: StravaSummary = StravaSummary(),
    val settings: kotlinx.serialization.json.JsonObject? = null,
    val isGuest: Boolean = false,
    val needAccountPick: Boolean = false,
    val error: String? = null
)

@Serializable
data class CentralProfileResponse(
    val success: Boolean = false,
    val emailChanged: Boolean = false,
    val user: CentralUser? = null,
    val linkedAccounts: List<LinkedSchoolAccount> = emptyList(),
    val strava: StravaSummary = StravaSummary(),
    val settings: kotlinx.serialization.json.JsonObject? = null,
    val error: String? = null
)

@Serializable
data class LinkChoice(
    val label: String = "",
    val selectedSubdomain: String? = null,
    val selectedUserId: String? = null
)

@Serializable
data class LinkAccountResponse(
    val needAccountPick: Boolean = false,
    val choices: List<LinkChoice> = emptyList(),
    val user: CentralUser? = null,
    val linkedAccounts: List<LinkedSchoolAccount> = emptyList(),
    val strava: StravaSummary = StravaSummary(),
    val error: String? = null,
    val message: String? = null
)

@Serializable
data class StudentUserSummary(
    @SerialName("FullName") val fullName: String? = null,
    val displayName: String? = null,
    val cleanClass: String? = null,
    @SerialName("UserType") val userType: String? = null
)

@Immutable
@Serializable
data class TimetableChange(
    @SerialName("Type") val type: String? = null,
    @SerialName("TypeName") val typeName: String? = null,
    @SerialName("Description") val description: String? = null
)

@Immutable
@Serializable
data class TimetableHour(
    val hour: Int = 0,
    val caption: String = "",
    val beginTime: String = "",
    val endTime: String = "",
    val subject: String = "",
    val subjectName: String = "",
    val room: String = "",
    val group: String = "",
    val teacher: String = "",
    val teacherName: String = "",
    val theme: String = "",
    val notice: String = "",
    val change: TimetableChange? = null,
    val isEmpty: Boolean = false,
    val recorded: Boolean = false
)

@Immutable
@Serializable
data class TimetableDay(
    val date: String? = null,
    val dayName: String = "",
    val isHoliday: Boolean = false,
    val description: String = "",
    val hours: List<TimetableHour> = emptyList()
)

@Immutable
@Serializable
data class MarkItem(
    val grade: String = "",
    val caption: String = "",
    val theme: String = "",
    val desc: String = "",
    val weight: Double = 1.0,
    val date: String? = null,
    val isPoints: Boolean = false,
    val maxPoints: Double = 0.0
)

@Immutable
@Serializable
data class MarkSubject(
    val subjectName: String = "",
    val subjectAbbrev: String = "",
    val average: String = "-",
    val isPointsOnly: Boolean = false,
    val marks: List<MarkItem> = emptyList()
)

@Immutable
@Serializable
data class HomeworkItem(
    val id: String = "",
    val subject: String = "",
    val text: String = "",
    val deadline: String = "",
    val bakalariDone: Boolean = false
)

@Immutable
@Serializable
data class MessageAttachment(
    val id: String = "",
    val name: String = "",
    val type: String = ""
)

@Immutable
@Serializable
data class KomensMessage(
    val id: String = "",
    val subject: String = "",
    val date: String? = null,
    val type: String = "",
    val text: String = "",
    val sender: String = "",
    val receiver: String = "",
    val unread: Boolean = false,
    val canConfirm: Boolean = false,
    val confirmed: Boolean = false,
    val dateFrom: String? = null,
    val dateTo: String? = null,
    val recipient: String = "",
    val attachments: List<MessageAttachment> = emptyList()
)

@Immutable
@Serializable
data class CertificateMark(
    val subjectAbbrev: String = "",
    val subjectName: String = "",
    val grade: String = ""
)

@Immutable
@Serializable
data class CertificateTerm(
    val schoolYear: String = "",
    val semester: String = "",
    val grade: String = "",
    val average: Double? = null,
    val achievement: String? = null,
    val date: String? = null,
    val marks: List<CertificateMark> = emptyList()
)

@Immutable
@Serializable
data class AbsenceSubject(
    @SerialName("SubjectName") val subjectName: String = "",
    @SerialName("LessonsCount") val lessonsCount: Int = 0,
    @SerialName("Base") val base: Int = 0,
    @SerialName("Late") val late: Int = 0,
    @SerialName("Soon") val soon: Int = 0,
    @SerialName("School") val school: Int = 0
)

@Immutable
@Serializable
data class AbsenceDay(
    @SerialName("Date") val date: String? = null,
    @SerialName("Unsolved") val unsolved: Int = 0,
    @SerialName("Ok") val ok: Int = 0,
    @SerialName("Missed") val missed: Int = 0,
    @SerialName("Late") val late: Int = 0,
    @SerialName("Soon") val soon: Int = 0,
    @SerialName("School") val school: Int = 0
)

@Immutable
@Serializable
data class KomensRecipientTypeRaw(
    @SerialName("Code") val code: String = "",
    @SerialName("Name") val name: String = "",
    @SerialName("Recipients") val recipients: List<KomensRecipientRaw> = emptyList()
)

@Immutable
@Serializable
data class KomensMessageTypeRaw(
    @SerialName("Abbreviation") val abbreviation: String = "",
    @SerialName("Abbrev") val abbrev: String = "",
    @SerialName("Code") val code: String = "",
    @SerialName("Name") val name: String = "",
    @SerialName("Id") val id: String = "",
    @SerialName("RecipientsTypes") val recipientsTypes: List<KomensRecipientTypeRaw> = emptyList(),
    @SerialName("Recipients") val recipientsUpper: List<KomensRecipientRaw> = emptyList(),
    val recipients: List<KomensRecipientRaw> = emptyList()
) {
    fun effectiveCode(): String = abbreviation.ifBlank { abbrev.ifBlank { code.ifBlank { id } } }

    fun allRecipients(): List<Pair<String, KomensRecipientRaw>> {
        val out = LinkedHashMap<String, Pair<String, KomensRecipientRaw>>()
        fun addAll(groupCode: String, list: List<KomensRecipientRaw>) {
            val fallbackType = groupCode.ifBlank { "U" }
            list.forEach { rec ->
                val key = rec.code.ifBlank { rec.id.ifBlank { rec.displayName.ifBlank { rec.name } } }
                if (key.isNotBlank() && !out.containsKey(key)) {
                    out[key] = rec.type.ifBlank { fallbackType } to rec
                }
            }
        }
        recipientsTypes.forEach { rt -> addAll(rt.code, rt.recipients) }
        addAll("U", recipientsUpper)
        addAll("U", recipients)
        return out.values.toList()
    }
}

@Immutable
@Serializable
data class KomensRecipientRaw(
    @SerialName("Code") val code: String = "",
    @SerialName("Abbrev") val abbrev: String = "",
    @SerialName("DisplayName") val displayName: String = "",
    @SerialName("Name") val name: String = "",
    @SerialName("Id") val id: String = "",
    @SerialName("Type") val type: String = "",
    @SerialName("IsDefault") val isDefault: Boolean = false
)

@Immutable
@Serializable
data class AbsenceLessonDetail(
    val date: String = "",
    val start: Int? = null,
    val hourIndex: Int? = null,
    val hourCaption: String = "",
    val beginTime: String = "",
    val endTime: String = "",
    val timeRange: String = "",
    val subjectName: String = "",
    val subjectAbbrev: String = "",
    val absentType: String = "NoAbsent",
    val absentKindId: String = "",
    val reason: String = "",
    val notice: String = "",
    val isPresent: Boolean = false,
    val isUnsolved: Boolean = false,
    val isMissed: Boolean = false,
    val isOk: Boolean = false,
    val isLate: Boolean = false,
    val isSoon: Boolean = false,
    val isSchool: Boolean = false,
    val isDistance: Boolean = false,
    val minutes: Int = 0
)

@Immutable
@Serializable
data class AbsenceDaySummary(
    val unsolved: Int = 0,
    val ok: Int = 0,
    val missed: Int = 0,
    val late: Int = 0,
    val soon: Int = 0,
    val school: Int = 0,
    val distance: Int = 0
)

@Immutable
@Serializable
data class AbsenceDailyDetail(
    val date: String = "",
    val summary: AbsenceDaySummary = AbsenceDaySummary(),
    val lessons: List<AbsenceLessonDetail> = emptyList(),
    val schedule: List<AbsenceLessonDetail> = emptyList()
)

@Serializable
data class AbsenceDetailsResponse(
    val dailyDetails: List<AbsenceDailyDetail> = emptyList(),
    val unresolvedHours: List<AbsenceLessonDetail> = emptyList(),
    val absences: List<AbsenceDay> = emptyList(),
    val absencesPerSubject: List<AbsenceSubject> = emptyList()
)

@Immutable
@Serializable
data class AbsenceData(
    val percentageThreshold: Double = 0.25,
    val absences: List<AbsenceDay> = emptyList(),
    val absencesPerSubject: List<AbsenceSubject> = emptyList(),
    val dailyDetails: List<AbsenceDailyDetail> = emptyList(),
    val unresolvedHours: List<AbsenceLessonDetail> = emptyList()
)

@Immutable
@Serializable
data class PedagogicalMeasure(
    @SerialName("Title") val title: String = "",
    @SerialName("Text") val text: String = "",
    @SerialName("Date") val date: String? = null,
    @SerialName("TypeId") val typeId: String = "",
    @SerialName("TypeLabel") val typeLabel: String = ""
)

@Serializable
data class DashboardDataResponse(
    val user: StudentUserSummary? = null,
    val marks: List<MarkSubject> = emptyList(),
    val messages: List<KomensMessage> = emptyList(),
    val sentMessages: List<KomensMessage> = emptyList(),
    val unreadMessages: Int = 0,
    val homeworksList: List<HomeworkItem> = emptyList(),
    val certificates: List<CertificateTerm> = emptyList(),
    val absence: AbsenceData? = null,
    val measures: List<PedagogicalMeasure> = emptyList(),
    val messageTypes: List<KomensMessageTypeRaw> = emptyList(),
    val canExcuse: Boolean? = null
)

@Serializable
data class SavedCentralAccount(
    val userId: String = "",
    val username: String = "",
    val email: String = "",
    val displayName: String = "",
    val token: String = "",
    val linkedSchoolName: String = "",
    val linkedSchoolProvider: String = "",
    val notificationsEnabled: Boolean = true
)

@Immutable
@Serializable
data class TransitStop(
    val id: String = "",
    val name: String = "",
    val country: String = "",
    val area: String = ""
)

@Serializable
data class TransitStopsResponse(
    val stops: List<TransitStop> = emptyList()
)

@Immutable
@Serializable
data class TransitConfig(
    val enabled: Boolean = false,
    val fromStop: TransitStop? = null,
    val toStop: TransitStop? = null,
    val defaultMode: String = "auto",
    val eveningSwitchMinutes: Int = 60,
    val useTimetableEnd: Boolean = true,
    val lunchMinutes: Int = 30,
    val skipLunchOnAfternoon: Boolean = true,
    val afternoonBufferMinutes: Int = 5,
    val noLunchDays: List<Int> = emptyList(),
    val customEndTimes: Map<Int, String> = mapOf(
        1 to "14:00",
        2 to "14:00",
        3 to "14:00",
        4 to "14:00",
        5 to "13:00"
    ),
    val morningEnabled: Boolean = true,
    val morningBufferMinutes: Int = 10,
    val morningFallbackTime: String = "08:00",
    val maxTransfers: Int = -1,
    val maxResults: Int = 4,
    val transportModes: String = "all"
)

@Immutable
@Serializable
data class TransitIntermediateStop(
    val name: String = "",
    val time: String = "",
    val arrival: String = "",
    val departure: String = "",
    val track: String = ""
)

@Immutable
@Serializable
data class TransitLeg(
    val mode: String = "BUS",
    val line: String = "",
    val headsign: String = "",
    val from: String = "",
    val to: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val track: String = "",
    val toTrack: String = "",
    val distanceM: Int? = null,
    val agencyName: String = "",
    val isWalk: Boolean = false,
    val realTime: Boolean = false,
    val delayMin: Int = 0,
    val intermediateStops: List<TransitIntermediateStop> = emptyList()
)

@Immutable
@Serializable
data class TransitConnection(
    val startTime: String = "",
    val endTime: String = "",
    val tripStartTime: String = "",
    val tripEndTime: String = "",
    val durationMin: Int = 0,
    val transfers: Int = 0,
    val summaryLines: List<String> = emptyList(),
    val firstBoardTime: String = "",
    val firstStopName: String = "",
    val lastStopName: String = "",
    val legs: List<TransitLeg> = emptyList()
)

fun TransitConnection.connectionKey(): String =
    "${firstBoardTime.ifBlank { startTime }}|${endTime}|${summaryLines.joinToString(",")}"

@Immutable
@Serializable
data class PinnedTransitConnection(
    val dateIso: String = "",
    val mode: String = "after_school",
    val key: String = "",
    val connection: TransitConnection = TransitConnection()
)

@Immutable
@Serializable
data class TransitRecentRoute(
    val from: TransitStop,
    val to: TransitStop
)

@Serializable
data class TransitConnectionsResponse(
    val connections: List<TransitConnection> = emptyList(),
    val idosUrl: String = "",
    val requestedTime: String = "",
    val arriveBy: Boolean = false,
    val previousPageCursor: String = "",
    val nextPageCursor: String = ""
)

@Serializable
data class StravaCanteen(
    val id: String = "",
    @SerialName("Name") val name: String = "",
    @SerialName("City") val city: String = "",
    @SerialName("Street") val street: String = ""
)

enum class StravaMealStatus { HOLIDAY, FREE, LOCKED, ORDERABLE }

data class StravaStageUpdate(
    val veta: String,
    val pocet: Int?,
    val nelzeObj: String?,
    val nelzeZm: String?
)

@Immutable
data class StravaMealItem(
    val veta: String,
    val datum: String,
    val kind: String,
    val name: String,
    val description: String,
    val allergens: String,
    val allergenDetails: List<Pair<String, String>> = emptyList(),
    val price: Double,
    val orderedCount: Int,
    val nelzeObj: String = "",
    val nelzeZm: String = "",
    val edupageMetaJson: String? = null,
    val edupageStav: String = "",
    val isEdupage: Boolean = false
)

@Immutable
data class StravaDayGroup(
    val datum: String,
    val displayTitle: String,
    val meals: List<StravaMealItem>
)

@Immutable
data class StravaParsedData(
    val source: String, // "strava" | "edupage"
    val linked: Boolean,
    val available: Boolean,
    val credit: Double,
    val canteenName: String = "",
    val userName: String = "",
    val canteenNumber: String = "",
    val hasKonto: Boolean = true,
    val days: List<StravaDayGroup>
)

@Immutable
data class HistoryLessonEntry(
    val date: String,
    val theme: String
)

@Immutable
data class HistorySubjectGroup(
    val subject: String,
    val entries: List<HistoryLessonEntry>
)

@Serializable
data class LatestReleaseInfo(
    val ok: Boolean = false,
    val tag: String = "",
    val version: String = "",
    val apkUrl: String? = null,
    val downloadUrl: String? = null,
    val notes: String = "",
    val changelog: String = "",
    val releaseUrl: String? = null
)

@Immutable
@Serializable
data class LegalTermsSection(
    val id: String = "",
    val title: String = "",
    val body: String = ""
)

@Immutable
@Serializable
data class LegalTermsDocument(
    val version: String = "1.3",
    val updatedAt: String = "2026-12-27",
    val title: String = "Podmínky používání",
    val subtitle: String = "Pár řádků, ať má právník klid (i když žádného nemám).",
    val license: String = "MIT",
    val repoUrl: String = "https://github.com/PianoDev0/StudentPlus",
    val checkboxLabel: String = "Souhlasím s podmínkami používání",
    val sections: List<LegalTermsSection> = emptyList()
) {
    companion object {
        val FALLBACK = LegalTermsDocument(
            sections = listOf(
                LegalTermsSection(
                    id = "affiliation",
                    title = "Neoficiální projekt",
                    body = "Student+ je nezávislý komunitní klient pro systémy Bakaláři, EduPage, Strava.cz a volitelně Qero Chat. Není napojený, sponzorovaný ani schválený žádnou z těchto společností ani žádnou školou."
                ),
                LegalTermsSection(
                    id = "license",
                    title = "Licence MIT",
                    body = "Aplikace je zdarma a její zdrojový kód je veřejný pod licencí MIT na GitHubu. Službu poskytuji „tak, jak je“ bez záruky nepřetržité dostupnosti nebo bezchybnosti — za oficiální zdroj údajů vždy považuj svůj školní systém."
                ),
                LegalTermsSection(
                    id = "storage",
                    title = "Co ukládám na serveru",
                    body = "Ukládám uživatelské jméno, e-mail, zahashované heslo, aktivní relace a synchronizovaná nastavení (pokud jsou zapnutá — vypnutí syncu je ze serveru smaže). U propojených služeb držím jen šifrované přístupové tokeny (školní účet, Strava.cz, případně Qero Chat) a pro push notifikace token zařízení (FCM). Hesla ke škole ani ke Strava.cz po ověření neukládám. Pro detekci nových známek, úkolů a zpráv ukládám jen osolené hashe a ID přečtených zpráv. Jednou denně také počítám anonymní ping (datum, platforma a verze) pro hrubý přehled aktivních instalací — bez účtu, IP adresy nebo identifikátoru zařízení. Žádné reklamy, sledování ani prodej dat."
                ),
                LegalTermsSection(
                    id = "services",
                    title = "Využívané technologie a služby třetích stran",
                    body = "Push notifikace doručuje Firebase Cloud Messaging (Google) — Firebase Analytics ani Crashlytics nepoužívám. Transakční e-maily (ověření, obnova hesla) odchází přes Resend / SMTP. Spoje MHD, vlaků a autobusů hledám přes Transitous (api.transitous.org) a aktualizace APK kontroluji přes GitHub Releases. Podle toho, co si připojíš, komunikuje backend také se servery Bakalářů, EduPage, Strava.cz a Qero Chat. Samotný backend běží na Node.js, Express a SQLite."
                ),
                LegalTermsSection(
                    id = "deletion",
                    title = "Smazání účtu a dat",
                    body = "Svůj účet Student+ můžeš kdykoliv trvale smazat přímo v nastavení aplikace nebo webu. Tím se odstraní profil, relace, tokeny zařízení, uložené hashe, propojené školní tokeny a odhlásí se relace Strava.cz. U Qero Chatu se z mého serveru smaže jen uložené propojení a token — samotný účet v Qero Chatu to nesmaže, ten si případně musíš zrušit přímo u nich."
                )
            )
        )
    }
}
