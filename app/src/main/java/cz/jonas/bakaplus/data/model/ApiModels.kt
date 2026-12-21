package cz.jonas.bakaplus.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SchoolInfo(
    val id: String = "",
    val name: String = "",
    val url: String = "",
    val city: String = ""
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

@Serializable
data class TimetableChange(
    @SerialName("Type") val type: String? = null,
    @SerialName("TypeName") val typeName: String? = null,
    @SerialName("Description") val description: String? = null
)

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

@Serializable
data class TimetableDay(
    val date: String? = null,
    val dayName: String = "",
    val isHoliday: Boolean = false,
    val description: String = "",
    val hours: List<TimetableHour> = emptyList()
)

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

@Serializable
data class MarkSubject(
    val subjectName: String = "",
    val subjectAbbrev: String = "",
    val average: String = "-",
    val isPointsOnly: Boolean = false,
    val marks: List<MarkItem> = emptyList()
)

@Serializable
data class HomeworkItem(
    val id: String = "",
    val subject: String = "",
    val text: String = "",
    val deadline: String = "",
    val bakalariDone: Boolean = false
)

@Serializable
data class MessageAttachment(
    val id: String = "",
    val name: String = ""
)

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
    val attachments: List<MessageAttachment> = emptyList()
)

@Serializable
data class CertificateMark(
    val subjectAbbrev: String = "",
    val subjectName: String = "",
    val grade: String = ""
)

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

@Serializable
data class AbsenceSubject(
    @SerialName("SubjectName") val subjectName: String = "",
    @SerialName("LessonsCount") val lessonsCount: Int = 0,
    @SerialName("Base") val base: Int = 0,
    @SerialName("Late") val late: Int = 0,
    @SerialName("Soon") val soon: Int = 0,
    @SerialName("School") val school: Int = 0
)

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

@Serializable
data class AbsenceData(
    val percentageThreshold: Double = 0.25,
    val absences: List<AbsenceDay> = emptyList(),
    val absencesPerSubject: List<AbsenceSubject> = emptyList()
)

@Serializable
data class PedagogicalMeasure(
    @SerialName("Title") val title: String = "",
    @SerialName("Text") val text: String = "",
    @SerialName("Date") val date: String? = null,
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
    val measures: List<PedagogicalMeasure> = emptyList()
)

@Serializable
data class StravaCanteen(
    val id: String = "",
    @SerialName("Name") val name: String = "",
    @SerialName("City") val city: String = "",
    @SerialName("Street") val street: String = ""
)

data class StravaMealItem(
    val veta: String,
    val datum: String,
    val kind: String,
    val name: String,
    val description: String,
    val allergens: String,
    val price: Double,
    val orderedCount: Int,
    val canOrder: Boolean,
    val canChange: Boolean,
    val isEdupage: Boolean = false
)

data class StravaDayGroup(
    val datum: String,
    val displayTitle: String,
    val meals: List<StravaMealItem>
)

data class StravaParsedData(
    val source: String, // "strava" | "edupage"
    val linked: Boolean,
    val available: Boolean,
    val credit: Double,
    val days: List<StravaDayGroup>
)

data class HistoryLessonEntry(
    val date: String,
    val theme: String
)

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
    val notes: String = ""
)
