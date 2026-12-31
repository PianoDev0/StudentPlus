package cz.jonas.bakaplus.data.edupage

import android.util.Base64
import cz.jonas.bakaplus.data.model.AbsenceDailyDetail
import cz.jonas.bakaplus.data.model.AbsenceData
import cz.jonas.bakaplus.data.model.AbsenceDay
import cz.jonas.bakaplus.data.model.AbsenceDaySummary
import cz.jonas.bakaplus.data.model.AbsenceDetailsResponse
import cz.jonas.bakaplus.data.model.AbsenceLessonDetail
import cz.jonas.bakaplus.data.model.AbsenceSubject
import cz.jonas.bakaplus.data.model.CertificateMark
import cz.jonas.bakaplus.data.model.CertificateTerm
import cz.jonas.bakaplus.data.model.DashboardDataResponse
import cz.jonas.bakaplus.data.model.HomeworkItem
import cz.jonas.bakaplus.data.model.KomensMessage
import cz.jonas.bakaplus.data.model.KomensMessageTypeRaw
import cz.jonas.bakaplus.data.model.KomensRecipientRaw
import cz.jonas.bakaplus.data.model.KomensRecipientTypeRaw
import cz.jonas.bakaplus.data.model.MarkItem
import cz.jonas.bakaplus.data.model.MarkSubject
import cz.jonas.bakaplus.data.model.MessageAttachment
import cz.jonas.bakaplus.data.model.PedagogicalMeasure
import cz.jonas.bakaplus.data.model.StudentUserSummary
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

/**
 * Pure stateless mapper converting EduPage sync tables into clean domain models.
 * Mirrors EdupageAdapter.js so UI, cache, and ViewModel never touch raw EduPage JSON.
 */
object EdupageDashboardMapper {

    data class HomeworkActionMeta(
        val typ: String,
        val date: String,
        val superId: String?,
        val hwkId: String?
    )

    data class ResolvedUser(
        val numericId: String,
        val classId: String,
        val name: String,
        val typ: String
    )

    private val NUMERIC_ID_RE = Regex("^(?:Student|Rodic|Ucitel|Parent)?(-?\\d+)$", RegexOption.IGNORE_CASE)
    private val PAREN_GRADE_RE = Regex("^([^\\s(]+)\\s*\\((.+)\\)$")
    private val SPACE_GRADE_RE = Regex("^([0-9][+\\-*]?|N|A|X|[0-9]+(?:[.,][0-9]+)?/[0-9]+|[0-9]+%)\\s+(.+)$", RegexOption.IGNORE_CASE)
    private val HYPHEN_GRADE_RE = Regex("^([1-5][+]?)-([a-zA-Záčďéěíňóřšťúůýž].*)$")
    private val REAL_GRADE_RE = Regex(
        "^(?:[0-9]+(?:[.,][0-9]+)?[+\\-*]?|[0-9]+(?:[.,][0-9]+)?(?:\\s*/\\s*[0-9]+(?:[.,][0-9]+)?|%|\\s*b\\.?)|N|A|X|S|U|Z|NZ|CH|ABS|[!?✓+–-])$",
        RegexOption.IGNORE_CASE
    )
    private val FINAL_TERM_RE = Regex("^(V|KL)", RegexOption.IGNORE_CASE)
    private val CHANGED_PREFIX_RE = Regex("^(Změněné|Zmenené)\\s*:\\s*", RegexOption.IGNORE_CASE)
    private val HTML_TAG_RE = Regex("<[^>]+>")
    private val BR_RE = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
    private val HAS_HTML_RE = Regex("<(?:p|div|br|a|b|strong|i|em|u|ul|ol|li|table|tr|td|th|h[1-6]|img|blockquote|hr)\\b", RegexOption.IGNORE_CASE)
    private val ARABIC_NUM_RE = Regex("(\\d+)")
    private val ROMAN_NUM_RE = Regex("^(IX|VIII|VII|VI|IV|V|III|II|I)(?:[^A-Z]|$)")
    private val ALLOWED_WORK_TYPES = setOf("etesthw|hw", "homework", "du", "hw")

    fun extractNumericId(raw: String?): String {
        val str = raw?.trim().orEmpty()
        if (str.isEmpty()) return ""
        return NUMERIC_ID_RE.matchEntire(str)?.groupValues?.getOrNull(1)
            ?: str.replace(Regex("^(Student|Rodic|Ucitel)", RegexOption.IGNORE_CASE), "")
    }

    fun resolveUser(dbi: EdupageTimetableMapper.DbiCacheData, session: EdupageDirectSession): ResolvedUser {
        val rawTarget = if (session.typ == "Rodic" && !session.loggedChild.isNullOrBlank()) {
            session.loggedChild
        } else {
            session.userid
        }
        val targetId = extractNumericId(rawTarget)
        val studentObj = if (targetId.isNotBlank()) dbi.students[targetId] else null
        if (studentObj != null) {
            val id = clean(studentObj.optString("id")).ifBlank { targetId }
            val name = "${clean(studentObj.optString("firstname"))} ${clean(studentObj.optString("lastname"))}"
                .trim()
                .ifBlank { clean(studentObj.optString("name")) }
                .ifBlank { session.displayName.ifBlank { session.edumeno } }
            return ResolvedUser(
                numericId = id,
                classId = clean(studentObj.optString("classid")),
                name = name,
                typ = session.typ.ifBlank { "Student" }
            )
        }
        val lowerUser = session.edumeno.lowercase()
        val lowerDisp = session.displayName.lowercase()
        for ((id, s) in dbi.students) {
            val full = "${clean(s.optString("firstname"))} ${clean(s.optString("lastname"))}".trim()
            if (id == targetId ||
                "student$id" == lowerUser ||
                clean(s.optString("email")).lowercase() == lowerUser ||
                (lowerDisp.isNotBlank() && full.lowercase() == lowerDisp)
            ) {
                return ResolvedUser(
                    numericId = id,
                    classId = clean(s.optString("classid")),
                    name = full.ifBlank { session.displayName.ifBlank { session.edumeno } },
                    typ = session.typ.ifBlank { "Student" }
                )
            }
        }
        return ResolvedUser(
            numericId = targetId,
            classId = "",
            name = session.displayName.ifBlank { session.edumeno.ifBlank { "Student" } },
            typ = session.typ.ifBlank { "Student" }
        )
    }

    fun enrichSubjectsDict(
        tablesRoot: JSONObject,
        base: Map<String, EdupageTimetableMapper.SubjectEntry>
    ): Map<String, EdupageTimetableMapper.SubjectEntry> {
        val out = base.toMutableMap()
        val termMap = extractTableMap(tablesRoot.optJSONObject("StudentGrades"))
        for (term in termMap.values) {
            val predmety = term.optJSONObject("predmety") ?: continue
            val keys = predmety.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val p = predmety.optJSONObject(id) ?: continue
                val existing = out[id]
                val name = clean(p.optString("p_meno")).ifBlank { existing?.name.orEmpty() }
                val short = clean(p.optString("p_skratka")).ifBlank { existing?.short.orEmpty() }.ifBlank { name }
                out[id] = EdupageTimetableMapper.SubjectEntry(name = name, short = short)
            }
        }
        return out
    }

    fun mapDashboard(
        tablesRoot: JSONObject,
        dbi: EdupageTimetableMapper.DbiCacheData,
        subjects: Map<String, EdupageTimetableMapper.SubjectEntry>,
        session: EdupageDirectSession,
        user: ResolvedUser,
        schoolYear: Int,
        readMessageIds: Set<String>,
        onHomeworkMeta: (String, HomeworkActionMeta) -> Unit
    ): DashboardDataResponse {
        val rawClass = session.className.ifBlank {
            dbi.classes[user.classId]?.let { c ->
                clean(c.optString("short")).ifBlank { clean(c.optString("name")) }
            }.orEmpty()
        }
        val cleanClass = rawClass.replace(".", "").trim()
        val displayName = if (cleanClass.isNotBlank()) "$cleanClass. ${user.name}" else user.name

        val marks = mapMarks(tablesRoot.optJSONObject("StudentGrades"), subjects, schoolYear)
        val certificates = mapCertificates(tablesRoot.optJSONObject("StudentGrades"), subjects, rawClass, schoolYear)
        val homeworks = mapHomeworks(
            hwTable = tablesRoot.optJSONObject("Homework"),
            worksTable = tablesRoot.optJSONObject("Works"),
            timelineTable = tablesRoot.optJSONObject("Timeline"),
            subjects = subjects,
            studentClassId = user.classId.ifBlank { null },
            schoolYear = schoolYear,
            onHomeworkMeta = onHomeworkMeta
        )
        val messages = mapReceivedMessages(
            timelineTable = tablesRoot.optJSONObject("Timeline"),
            userPropsTable = tablesRoot.optJSONObject("TimelineUserProps"),
            readIds = readMessageIds,
            session = session
        )
        val sentMessages = mapSentMessages(
            timelineTable = tablesRoot.optJSONObject("Timeline"),
            absenceNotesTable = tablesRoot.optJSONObject("StudentAbsenceNotes"),
            dbi = dbi,
            user = user,
            session = session,
            schoolYear = schoolYear
        )
        val dailyPlan = extractTableMap(tablesRoot.optJSONObject("DailyPlan"))
        val absence = mapAbsence(
            attendanceTable = tablesRoot.optJSONObject("StudentAttendance"),
            absenceNotesTable = tablesRoot.optJSONObject("StudentAbsenceNotes"),
            timelineTable = tablesRoot.optJSONObject("Timeline"),
            dbi = dbi,
            user = user,
            dailyPlan = dailyPlan,
            subjects = subjects,
            worksTable = tablesRoot.optJSONObject("Works"),
            schoolYear = schoolYear
        )
        val measures = mapMeasures(tablesRoot.optJSONObject("Timeline"))
        val messageTypes = mapMessageTypes(dbi, user, session)
        val canExcuse = messageTypes.any { t ->
            t.effectiveCode().uppercase().contains("OMLUV") || t.name.lowercase().contains("omluv")
        } || session.typ == "Rodic"

        return DashboardDataResponse(
            user = StudentUserSummary(
                fullName = user.name,
                displayName = displayName,
                cleanClass = cleanClass,
                userType = session.typ.ifBlank { "Student" }
            ),
            marks = marks,
            messages = messages,
            sentMessages = sentMessages,
            unreadMessages = messages.count { it.unread },
            homeworksList = homeworks,
            certificates = certificates,
            absence = absence,
            measures = measures,
            messageTypes = messageTypes,
            canExcuse = canExcuse
        )
    }

    fun mapMarks(
        gradesTable: JSONObject?,
        subjects: Map<String, EdupageTimetableMapper.SubjectEntry>,
        schoolYear: Int
    ): List<MarkSubject> {
        val termMap = extractTableMap(gradesTable)
        val yearPrefix = "$schoolYear#"
        val termKeys = termMap.keys.filter { it == "%" || it.startsWith(yearPrefix) }.sortedWith { a, b ->
            when {
                a == "%" -> 1
                b == "%" -> -1
                else -> a.compareTo(b)
            }
        }
        val hasSpecific = termKeys.any { it.contains("#P") }

        val predmetMeta = HashMap<String, JSONObject>()
        val eventsMap = HashMap<String, JSONObject>()
        val seenIds = HashSet<String>()
        val rawMarks = ArrayList<JSONObject>()

        for (k in termKeys) {
            if (k == "%" && hasSpecific) continue
            val term = termMap[k] ?: continue
            term.optJSONObject("predmety")?.let { p ->
                val it = p.keys()
                while (it.hasNext()) {
                    val id = it.next()
                    p.optJSONObject(id)?.let { predmetMeta[id] = it }
                }
            }
            val udRoot = term.optJSONObject("udalosti")?.optJSONObject("edupage")
                ?: term.optJSONObject("udalosti")
            udRoot?.let { u ->
                val it = u.keys()
                while (it.hasNext()) {
                    val id = it.next()
                    u.optJSONObject(id)?.let { eventsMap[id] = it }
                }
            }
            val arr = term.optJSONArray("znamky") ?: continue
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val stav = clean(m.optString("stav"))
                if (stav == "z" || stav == "d") continue
                val mesiac = clean(m.optString("mesiac"))
                if (FINAL_TERM_RE.containsMatchIn(mesiac)) continue
                val zid = clean(m.optString("znamkaid")).ifBlank {
                    "${m.optString("predmetid")}_${m.optString("datum")}_${m.optString("data")}"
                }
                if (seenIds.add(zid)) rawMarks.add(m)
            }
        }

        data class MutableMark(
            var item: MarkItem,
            val udalostId: String,
            val tsMs: Long
        )
        data class SubjectBucket(
            val name: String,
            val abbrev: String,
            val order: Int,
            var sum: Double = 0.0,
            var weightSum: Double = 0.0,
            var pointsCount: Int = 0,
            val marks: MutableList<MutableMark> = ArrayList()
        )

        val buckets = LinkedHashMap<String, SubjectBucket>()
        val allSubIds = (predmetMeta.keys + rawMarks.map { clean(it.optString("predmetid")) }).toSet()
        for (subId in allSubIds) {
            val pInfo = predmetMeta[subId]
            val dict = subjects[subId]
            val name = clean(pInfo?.optString("p_meno")).ifBlank { dict?.name.orEmpty() }
            if (name.isBlank()) continue
            val short = clean(pInfo?.optString("p_skratka")).ifBlank { dict?.short.orEmpty() }.ifBlank { name }
            buckets[subId] = SubjectBucket(
                name = name,
                abbrev = short,
                order = pInfo?.optInt("poradie", 9999) ?: 9999
            )
        }

        rawMarks.sortBy { it.optLong("znamkaid", 0L) }
        for (m in rawMarks) {
            val subId = clean(m.optString("predmetid"))
            val bucket = buckets.getOrPut(subId) {
                SubjectBucket(
                    name = subjects[subId]?.name ?: "Předmět $subId",
                    abbrev = subjects[subId]?.short.orEmpty(),
                    order = 9999
                )
            }
            val event = eventsMap[clean(m.optString("udalostid")).ifBlank { "0" }]
            val typUdalosti = clean(event?.optString("p_typ_udalosti")).ifBlank { "1" }
            val isInfoOnly = typUdalosti == "4"
            val rawWeight = if (event != null && event.has("p_vaha")) event.optDouble("p_vaha", 20.0) else 20.0
            val weight = if (isInfoOnly) 0.0 else round((rawWeight / 10.0) * 100.0) / 100.0
            val maxPoints = event?.optDouble("p_max_bodov", 0.0) ?: 0.0
            val isPoints = typUdalosti == "2" || typUdalosti == "3" || maxPoints > 0.0

            val rawStr = clean(m.optString("data"))
            val udalostKey = clean(m.optString("udalostid")).ifBlank { "0" }
            val datumStr = clean(m.optString("datum"))
            val dateOnly = datumStr.takeIf { it.isNotBlank() }?.substringBefore(' ')?.substringBefore('T')
            val tsMs = parseIsoMs(datumStr)
            val (gradeText, inlineNote) = parseGradeText(rawStr)

            if (!REAL_GRADE_RE.matches(gradeText)) {
                val mergeTarget = bucket.marks.asReversed().firstOrNull { cand ->
                    cand.udalostId == udalostKey && (tsMs == 0L || cand.tsMs == 0L || abs(tsMs - cand.tsMs) <= 120_000L)
                }
                if (mergeTarget != null) {
                    val cur = mergeTarget.item
                    mergeTarget.item = if (cur.caption == "Hodnocení") {
                        cur.copy(caption = rawStr, desc = rawStr)
                    } else {
                        cur.copy(theme = if (cur.theme.isNotBlank()) "${cur.theme}, $rawStr" else rawStr)
                    }
                    continue
                }
                bucket.marks.add(
                    MutableMark(
                        item = MarkItem(
                            grade = "i",
                            caption = rawStr.ifBlank { "Informace" },
                            theme = "",
                            desc = rawStr.ifBlank { "Informace" },
                            weight = 0.0,
                            date = dateOnly,
                            isPoints = false,
                            maxPoints = 0.0
                        ),
                        udalostId = udalostKey,
                        tsMs = tsMs
                    )
                )
                continue
            }

            if (isPoints) bucket.pointsCount++
            val eventTitle = clean(event?.optString("p_meno")).takeIf { it != "Nezařazené" }.orEmpty()
            val caption = eventTitle.ifBlank { inlineNote }.ifBlank { "Hodnocení" }
            val theme = if (inlineNote.isNotBlank() && inlineNote != caption) inlineNote else ""

            val numericVal = gradeText.replace("-", ".5").replace("+", "").replace(",", ".").toDoubleOrNull()
            if (!isInfoOnly && weight > 0.0 && numericVal != null && gradeText.firstOrNull()?.isDigit() == true && !isPoints) {
                bucket.sum += numericVal * weight
                bucket.weightSum += weight
            }

            bucket.marks.add(
                MutableMark(
                    item = MarkItem(
                        grade = gradeText,
                        caption = caption,
                        theme = theme,
                        desc = caption,
                        weight = weight,
                        date = dateOnly,
                        isPoints = isPoints,
                        maxPoints = maxPoints
                    ),
                    udalostId = udalostKey,
                    tsMs = tsMs
                )
            )
        }

        return buckets.values
            .filter { it.marks.isNotEmpty() && !it.name.equals("chování", ignoreCase = true) }
            .sortedWith(compareBy<SubjectBucket> { it.order }.thenBy { it.name.lowercase(Locale.getDefault()) })
            .map { b ->
                val sorted = b.marks.map { it.item }.sortedByDescending { it.date.orEmpty() }
                MarkSubject(
                    subjectName = b.name,
                    subjectAbbrev = b.abbrev,
                    average = if (b.weightSum > 0.0) String.format(Locale.US, "%.2f", b.sum / b.weightSum) else "-",
                    isPointsOnly = b.pointsCount > 0 && b.pointsCount == sorted.size,
                    marks = sorted
                )
            }
    }

    fun mapCertificates(
        gradesTable: JSONObject?,
        subjects: Map<String, EdupageTimetableMapper.SubjectEntry>,
        rawClassName: String,
        schoolYear: Int
    ): List<CertificateTerm> {
        val termMap = extractTableMap(gradesTable)
        val baseGrade = parseGradeNumber(rawClassName)
        data class MutableCert(
            val grade: String,
            val schoolYear: String,
            val semester: String,
            val marks: MutableList<CertificateMark> = ArrayList()
        )
        val certs = LinkedHashMap<String, MutableCert>()

        for ((termKey, termData) in termMap) {
            val parts = termKey.split("#")
            val yr = parts.getOrNull(0)?.toIntOrNull() ?: schoolYear
            val keyTerm = parts.getOrNull(1).orEmpty()
            val predmety = termData.optJSONObject("predmety")
            val list = termData.optJSONArray("znamky") ?: continue
            for (i in 0 until list.length()) {
                val m = list.optJSONObject(i) ?: continue
                val mesiac = clean(m.optString("mesiac")).ifBlank { keyTerm }
                if (!mesiac.startsWith("V", ignoreCase = true)) continue
                val subId = clean(m.optString("predmetid"))
                val pObj = predmety?.optJSONObject(subId)
                val name = clean(pObj?.optString("p_meno")).ifBlank { subjects[subId]?.name.orEmpty() }
                if (name.isBlank()) continue
                val abbrev = clean(pObj?.optString("p_skratka")).ifBlank { subjects[subId]?.short.orEmpty() }.ifBlank { name.take(3) }
                val sem = if (mesiac.contains("2")) "2" else "1"
                val key = "$yr#$sem"
                val bucket = certs.getOrPut(key) {
                    val calc = baseGrade?.let { max(1, it - (schoolYear - yr)) }
                    MutableCert(
                        grade = calc?.let { "$it." } ?: "$yr/${yr + 1}",
                        schoolYear = "$yr/${yr + 1}",
                        semester = sem
                    )
                }
                val (gradeText, _) = parseGradeText(clean(m.optString("data")))
                bucket.marks.add(CertificateMark(subjectAbbrev = abbrev, subjectName = name, grade = gradeText))
            }
        }

        return certs.values
            .filter { it.marks.isNotEmpty() }
            .map { c ->
                var sum = 0.0
                var count = 0
                var hasFive = false
                var allOneOrTwo = true
                for (m in c.marks) {
                    if (m.subjectName.equals("chování", ignoreCase = true)) continue
                    val n = m.grade.replace(",", ".").toDoubleOrNull() ?: continue
                    sum += n
                    count++
                    if (n >= 5.0) hasFive = true
                    if (n > 2.0) allOneOrTwo = false
                }
                val avg = if (count > 0) sum / count else null
                val achievement = when {
                    hasFive -> "Neprospěl"
                    avg != null && avg <= 1.5 && allOneOrTwo -> "Prospěl s vyznamenáním"
                    else -> "Prospěl"
                }
                CertificateTerm(
                    schoolYear = c.schoolYear,
                    semester = c.semester,
                    grade = c.grade,
                    average = avg,
                    achievement = achievement,
                    marks = c.marks
                )
            }
            .sortedWith(compareByDescending<CertificateTerm> { it.schoolYear }.thenByDescending { it.semester.toIntOrNull() ?: 0 })
    }

    fun mapHomeworks(
        hwTable: JSONObject?,
        worksTable: JSONObject?,
        timelineTable: JSONObject?,
        subjects: Map<String, EdupageTimetableMapper.SubjectEntry>,
        studentClassId: String?,
        schoolYear: Int,
        onHomeworkMeta: (String, HomeworkActionMeta) -> Unit
    ): List<HomeworkItem> {
        val resultMap = LinkedHashMap<String, HomeworkItem>()
        val seenKeys = HashSet<String>()

        fun addKey(subName: String, deadline: String, text: String) {
            val dStr = deadline.substringBefore(' ').substringBefore('T')
            val cleanTxt = text.replace(CHANGED_PREFIX_RE, "").trim().lowercase()
            if (cleanTxt.isNotBlank()) seenKeys.add("${subName.lowercase()}|$dStr|$cleanTxt")
        }

        fun upsert(id: String, subject: String, text: String, deadline: String, done: Boolean, allowFallbackOnly: Boolean = true) {
            val normId = id.trim()
            if (normId.isEmpty()) return
            val existing = resultMap[normId]
            if (existing != null) {
                val mergedText = if (text.length > existing.text.length) text else existing.text
                val mergedDone = if (!allowFallbackOnly || done) done else existing.bakalariDone
                resultMap[normId] = existing.copy(text = mergedText, bakalariDone = mergedDone)
                return
            }
            resultMap[normId] = HomeworkItem(
                id = normId,
                subject = subject.ifBlank { "Domácí úkol" },
                text = text,
                deadline = deadline.ifBlank { Instant.now().toString() },
                bakalariDone = done
            )
        }

        for (h in extractTableObjects(hwTable)) {
            val subName = subjects[clean(h.optString("predmetid"))]?.name ?: clean(h.optString("predmet_meno"))
            val txt = clean(h.optString("nazov")).ifBlank { clean(h.optString("text")) }
            val dl = clean(h.optString("dateto")).ifBlank { clean(h.optString("date")) }.ifBlank { clean(h.optString("cas_udalosti")) }
            addKey(subName, dl, txt)
            val stav = clean(h.optString("stav"))
            val done = stav == "hotove" || stav == "1" || h.optBoolean("stav", false)
            upsert(clean(h.optString("homeworkid")).ifBlank { clean(h.optString("id")) }, subName, txt, dl, done)
        }

        val curYearStart = "$schoolYear-09-01"
        val worksItems = extractWorksItems(worksTable)
        for (w in worksItems) {
            val typ = clean(w.optString("typ"))
            if (typ.isNotBlank() && typ !in ALLOWED_WORK_TYPES) continue
            val dl = clean(w.optString("dateto")).ifBlank { clean(w.optString("date")) }
            val dlDate = dl.substringBefore(' ').substringBefore('T')
            val triedaId = clean(w.optString("triedaid"))
            if (!studentClassId.isNullOrBlank() && triedaId.isNotBlank() && (dlDate.isBlank() || dlDate >= curYearStart) && triedaId != studentClassId) {
                continue
            }
            val subName = subjects[clean(w.optString("predmetid"))]?.name.orEmpty()
            val rawName = clean(w.optString("nazov")).ifBlank { clean(w.optString("name")) }
            val details = clean(w.optString("details"))
            val fullText = if (details.isNotBlank() && details != rawName) "$rawName\n$details" else rawName
            val hwId = clean(w.optString("homeworkid"))
                .ifBlank { clean(w.optString("id")) }
                .ifBlank { clean(w.optString("superid")) }
            if (hwId.isNotBlank()) {
                onHomeworkMeta(
                    hwId,
                    HomeworkActionMeta(
                        typ = typ.ifBlank { "etesthw|hw" },
                        date = clean(w.optString("datefrom")).ifBlank { dl },
                        superId = clean(w.optString("e_superid")).ifBlank { clean(w.optString("superid")) }.takeIf { it.isNotBlank() },
                        hwkId = clean(w.optString("hwkid")).takeIf { it.isNotBlank() }
                    )
                )
            }
            val flagDone = clean(w.optString("flag_done"))
            val studentStav = clean(w.optJSONObject("studentStav")?.optString("stav"))
            val isDone = (flagDone.isNotBlank() && flagDone != "0" && flagDone != "false") ||
                clean(w.optString("stav")) == "hotove" ||
                studentStav == "done"
            addKey(subName, dl, rawName)
            upsert(hwId, subName, fullText, dl, isDone, allowFallbackOnly = false)
        }

        for (item in extractTimelineItems(timelineTable)) {
            val typ = clean(item.optString("typ"))
            if (typ != "homework" && typ != "du") continue
            val dObj = parseJson(item.opt("data"))
            val subName = subjects[clean(dObj.optString("predmetid"))]?.name
                ?: clean(item.optString("user_meno")).substringAfter("·", "").trim()
            val id = clean(item.optString("ineid")).ifBlank { clean(dObj.optString("id")) }.ifBlank { clean(item.optString("timelineid")) }
            val rawText = clean(dObj.optString("nazov")).ifBlank { clean(dObj.optString("text")) }.ifBlank { clean(item.optString("text")) }
            val cleanText = rawText.replace(CHANGED_PREFIX_RE, "").trim()
            val deadline = clean(dObj.optString("date")).ifBlank { clean(item.optString("cas_udalosti")) }.ifBlank { clean(item.optString("cas_pridania")) }
            val dStr = deadline.substringBefore(' ').substringBefore('T')
            val key = "${subName.lowercase()}|$dStr|${cleanText.lowercase()}"
            if (seenKeys.contains(key) || (CHANGED_PREFIX_RE.containsMatchIn(rawText) && worksItems.isNotEmpty())) {
                continue
            }
            val done = clean(item.optString("done")) == "1" || clean(dObj.optString("stav")) == "hotove"
            upsert(id, subName, cleanText, deadline, done)
        }

        return resultMap.values.sortedByDescending { it.deadline }
    }

    fun mapReceivedMessages(
        timelineTable: JSONObject?,
        userPropsTable: JSONObject?,
        readIds: Set<String>,
        session: EdupageDirectSession
    ): List<KomensMessage> {
        val items = extractTimelineItems(timelineTable)
        val userPropsRoot = userPropsTable?.optJSONObject("data")?.optJSONObject("")
            ?: userPropsTable?.optJSONObject("data")
        val confirmedIds = HashSet<String>()

        for (c in items) {
            if (clean(c.optString("typ")) != "confirmation") continue
            if (clean(c.optString("removed")) == "1") continue
            val cData = parseJson(c.opt("data"))
            val hasMyReceipt = cData.optJSONObject("myConfirmations")?.opt("receipt")?.toString()
                ?.let { it.isNotBlank() && it != "null" && it != "false" && it != "0" } == true
            if (isOwnMessage(c, session) || hasMyReceipt) {
                val targetId = clean(c.optString("reakcia_na")).ifBlank { clean(c.optString("ineid")) }
                if (targetId.isNotBlank()) confirmedIds.add(targetId)
            }
        }

        return items
            .filter { m ->
                val typ = clean(m.optString("typ"))
                (typ == "sprava" || typ == "chat") &&
                    clean(m.optString("removed")) != "1" &&
                    !isOwnMessage(m, session)
            }
            .map { m ->
                val id = clean(m.optString("timelineid")).ifBlank { clean(m.optString("id")) }
                val dataObj = parseJson(m.opt("data"))
                val (subject, htmlBody) = extractMessageBodyAndSubject(m, dataObj)
                val receiptFlag = clean(dataObj.optString("receipt"))
                val canConfirm = receiptFlag == "1" || receiptFlag.equals("true", ignoreCase = true)
                val hasMyReceipt = dataObj.optJSONObject("myConfirmations")?.opt("receipt")?.toString()
                    ?.let { it.isNotBlank() && it != "null" && it != "false" && it != "0" } == true
                val isConfirmed = hasMyReceipt || confirmedIds.contains(id) || clean(m.optString("confirmed")) == "1"

                val createdCas = clean(m.optString("cas_pridania_btc"))
                    .ifBlank { clean(m.optString("cas_pridania")) }
                    .ifBlank { clean(m.optString("timestamp")) }
                val lastReplyCas = clean(m.optString("posledna_reakcia_btc"))
                    .ifBlank { clean(m.optString("posledna_reakcia")) }
                val maxCas = if (lastReplyCas > createdCas) lastReplyCas else createdCas
                val doneMaxCas = clean(userPropsRoot?.optJSONObject(id)?.optString("doneMaxCas"))
                val isEdupageDone = doneMaxCas.isNotBlank() && maxCas.isNotBlank() && doneMaxCas >= maxCas

                val isRead = isConfirmed || isEdupageDone || readIds.contains(id) ||
                    clean(m.optString("done")) == "1" || clean(m.optString("seen")) == "1"

                val date = clean(m.optString("cas_pridania"))
                    .ifBlank { clean(m.optString("timestamp")) }
                    .ifBlank { Instant.now().toString() }

                KomensMessage(
                    id = id,
                    subject = subject,
                    date = date,
                    type = if (clean(m.optString("typ")) == "chat") "Chat" else "Obecná zpráva",
                    text = htmlBody,
                    sender = clean(m.optString("vlastnik_meno")).ifBlank { clean(m.optString("vlastnik")) }.ifBlank { "Škola" },
                    unread = !isRead,
                    canConfirm = canConfirm,
                    confirmed = isConfirmed,
                    attachments = extractAttachments(m)
                )
            }
            .sortedByDescending { it.date.orEmpty() }
    }

    fun mapSentMessages(
        timelineTable: JSONObject?,
        absenceNotesTable: JSONObject?,
        dbi: EdupageTimetableMapper.DbiCacheData,
        user: ResolvedUser,
        session: EdupageDirectSession,
        schoolYear: Int
    ): List<KomensMessage> {
        val items = extractTimelineItems(timelineTable)
        val notesMap = extractTableMap(absenceNotesTable)
        val dbKey = if (user.numericId.isNotBlank()) "${user.numericId}@$schoolYear" else ""
        val notesEntry = (if (dbKey.isNotBlank()) notesMap[dbKey] else null) ?: notesMap.values.firstOrNull()
        val notesById = HashMap<String, JSONObject>()
        notesEntry?.optJSONObject("absencenotes")?.let { nObj ->
            val keys = nObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                nObj.optJSONObject(k)?.let { notesById[k] = it }
            }
        }

        val seenNoteIds = HashSet<String>()
        val out = ArrayList<KomensMessage>()

        fun teacherName(rawId: String): String {
            val id = extractNumericId(rawId)
            val t = dbi.teachers[id] ?: return ""
            return "${clean(t.optString("firstname"))} ${clean(t.optString("lastname"))}".trim().ifBlank { clean(t.optString("short")) }
        }

        for (m in items) {
            val typ = clean(m.optString("typ"))
            if ((typ != "sprava" && typ != "ospravedlnenka") || clean(m.optString("removed")) == "1") continue
            if (!isOwnMessage(m, session)) continue
            val dObj = parseJson(m.opt("data"))
            if (typ == "ospravedlnenka") {
                val noteId = clean(m.optString("ineid")).ifBlank { clean(dObj.optString("id")) }
                val noteObj = if (noteId.isNotBlank()) notesById[noteId] else null
                if (noteId.isNotBlank()) seenNoteIds.add(noteId)
                val tName = teacherName(clean(noteObj?.optString("changedby"))).ifBlank { "Třídní učitel" }
                val dateFrom = clean(noteObj?.optString("datefrom")).ifBlank { clean(dObj.optString("datefrom")) }.takeIf { it.isNotBlank() }
                val dateTo = clean(noteObj?.optString("dateto")).ifBlank { clean(dObj.optString("dateto")) }.ifBlank { dateFrom.orEmpty() }.takeIf { it.isNotBlank() }
                out.add(
                    KomensMessage(
                        id = clean(m.optString("timelineid")).ifBlank { noteId }.ifBlank { clean(m.optString("id")) },
                        subject = "Omluvenka",
                        receiver = tName,
                        recipient = tName,
                        date = clean(noteObj?.optString("changed")).ifBlank { clean(m.optString("cas_pridania")) }.ifBlank { Instant.now().toString() },
                        dateFrom = dateFrom,
                        dateTo = dateTo,
                        type = "OMLUVENKA",
                        text = clean(noteObj?.optString("note")).ifBlank { clean(dObj.optString("text")) }.ifBlank { clean(m.optString("text")) }.ifBlank { "Omluvenka" }
                    )
                )
            } else {
                val (subject, htmlBody) = extractMessageBodyAndSubject(m, dObj)
                val recName = clean(dObj.optString("selectedUserName")).ifBlank { clean(m.optString("prijemca")) }.ifBlank { "Příjemce" }
                out.add(
                    KomensMessage(
                        id = clean(m.optString("timelineid")).ifBlank { clean(m.optString("id")) },
                        subject = subject,
                        receiver = recName,
                        recipient = recName,
                        date = clean(m.optString("cas_pridania")).ifBlank { clean(m.optString("timestamp")) }.ifBlank { Instant.now().toString() },
                        type = "Obecná zpráva",
                        text = htmlBody,
                        attachments = extractAttachments(m)
                    )
                )
            }
        }

        for ((id, noteObj) in notesById) {
            if (seenNoteIds.contains(id)) continue
            val tName = teacherName(clean(noteObj.optString("changedby"))).ifBlank { "Třídní učitel" }
            val dateFrom = clean(noteObj.optString("datefrom")).takeIf { it.isNotBlank() }
            out.add(
                KomensMessage(
                    id = "note_$id",
                    subject = "Omluvenka",
                    receiver = tName,
                    recipient = tName,
                    date = clean(noteObj.optString("changed")).ifBlank { dateFrom.orEmpty() }.ifBlank { Instant.now().toString() },
                    dateFrom = dateFrom,
                    dateTo = clean(noteObj.optString("dateto")).ifBlank { dateFrom.orEmpty() }.takeIf { it.isNotBlank() },
                    type = "OMLUVENKA",
                    text = clean(noteObj.optString("note")).ifBlank { "Omluvenka" }
                )
            )
        }

        return out.sortedByDescending { it.date.orEmpty() }
    }

    fun mapAbsence(
        attendanceTable: JSONObject?,
        absenceNotesTable: JSONObject?,
        timelineTable: JSONObject?,
        dbi: EdupageTimetableMapper.DbiCacheData,
        user: ResolvedUser,
        dailyPlan: Map<String, JSONObject>,
        subjects: Map<String, EdupageTimetableMapper.SubjectEntry>,
        worksTable: JSONObject?,
        schoolYear: Int
    ): AbsenceData {
        val dbKey = if (user.numericId.isNotBlank()) "${user.numericId}@$schoolYear" else ""
        val attMap = extractTableMap(attendanceTable)
        val notesMap = extractTableMap(absenceNotesTable)
        val attEntry = (if (dbKey.isNotBlank()) attMap[dbKey] else null) ?: attMap.values.firstOrNull()
        val rawByDate = attEntry?.optJSONObject("absences")
        val notesEntry = (if (dbKey.isNotBlank()) notesMap[dbKey] else null) ?: notesMap.values.firstOrNull()
        val notesById = notesEntry?.optJSONObject("absencenotes")

        val detailsMap = LinkedHashMap<String, AbsenceDailyDetail>()

        fun classify(code: String): String {
            val upper = code.trim().uppercase()
            return when {
                upper == "O" || upper == "OK" || upper == "EXCUSED" -> "ok"
                upper == "N" || upper == "NM" || upper == "MISS" -> "missed"
                upper == "NP" || upper == "L" || upper == "LATE" || upper.contains("PŘÍCHOD") || upper.contains("NESKOR") -> "late"
                else -> "unsolved"
            }
        }

        fun processDay(dateStr: String, periodObj: JSONObject, forceExcused: Boolean?) {
            if (dateStr.isBlank()) return
            val hourToSub = HashMap<String, EdupageTimetableMapper.SubjectEntry>()
            val planArr = dailyPlan[dateStr]?.optJSONArray("plan") ?: JSONArray()
            for (i in 0 until planArr.length()) {
                val p = planArr.optJSONObject(i) ?: continue
                val pid = clean(p.opt("period")?.toString().orEmpty().ifBlank { p.opt("uniperiod")?.toString().orEmpty() })
                val sId = clean(
                    p.optJSONArray("header")?.optJSONObject(0)?.optJSONObject("item")?.optString("subjectid")
                        .orEmpty().ifBlank { p.optJSONObject("flags")?.optJSONObject("dp0")?.optString("subjectid").orEmpty() }
                )
                val sub = subjects[sId]
                if (pid.isNotBlank() && sub != null) hourToSub[pid] = sub
            }

            val lessons = ArrayList<AbsenceLessonDetail>()
            var ok = 0; var missed = 0; var unsolved = 0; var late = 0
            val keys = periodObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (!k.startsWith("p_", ignoreCase = true) && !k.all { it.isDigit() }) continue
                val periodId = k.removePrefix("p_").removePrefix("P_")
                val rawVal = periodObj.opt(k) ?: continue
                val valStr = rawVal.toString().trim()
                if (valStr.isBlank() || valStr == "0" || valStr == "null") continue

                val bucket: String
                val reason: String
                var resolvedSubjId = ""
                if (rawVal is JSONObject) {
                    val tid = clean(rawVal.optString("studentabsent_typeid"))
                        .ifBlank { clean(rawVal.optString("typeid")) }
                        .ifBlank { clean(rawVal.optString("status")) }
                    bucket = classify(tid.ifBlank { if (rawVal.optBoolean("excused", false)) "o" else "a" })
                    reason = clean(rawVal.optString("sanote")).ifBlank { clean(rawVal.optString("note")) }
                    resolvedSubjId = clean(rawVal.optString("subjectid"))
                } else {
                    bucket = when (forceExcused) {
                        true -> "ok"
                        false -> "unsolved"
                        null -> classify(valStr)
                    }
                    reason = ""
                }

                when (bucket) {
                    "ok" -> ok++
                    "missed" -> missed++
                    "late" -> late++
                    else -> unsolved++
                }

                val pObj = dbi.periods[periodId]
                val sub = (if (resolvedSubjId.isNotBlank()) subjects[resolvedSubjId] else null) ?: hourToSub[periodId]
                val startT = clean(pObj?.optString("starttime"))
                val endT = clean(pObj?.optString("endtime"))
                val timeRange = if (startT.isNotBlank() && endT.isNotBlank()) "$startT - $endT" else ""
                val caption = clean(pObj?.optString("short")).ifBlank { periodId }

                lessons.add(
                    AbsenceLessonDetail(
                        date = dateStr,
                        hourIndex = periodId.toIntOrNull(),
                        hourCaption = caption,
                        beginTime = startT,
                        endTime = endT,
                        timeRange = timeRange,
                        subjectName = sub?.name ?: if (bucket == "ok") "Omluvená hodina" else "Absence",
                        subjectAbbrev = sub?.short.orEmpty(),
                        absentType = when (bucket) {
                            "ok" -> "AbsentOk"
                            "missed" -> "AbsentMiss"
                            "late" -> "AbsentLate"
                            else -> "Absent"
                        },
                        reason = reason,
                        isUnsolved = bucket == "unsolved",
                        isMissed = bucket == "missed",
                        isOk = bucket == "ok",
                        isLate = bucket == "late"
                    )
                )
            }

            if (lessons.isNotEmpty()) {
                lessons.sortBy { it.hourCaption.toIntOrNull() ?: 0 }
                detailsMap[dateStr] = AbsenceDailyDetail(
                    date = dateStr,
                    summary = AbsenceDaySummary(unsolved = unsolved, ok = ok, missed = missed, late = late),
                    lessons = lessons
                )
            }
        }

        if (rawByDate != null) {
            val keys = rawByDate.keys()
            while (keys.hasNext()) {
                val dateStr = keys.next()
                rawByDate.optJSONObject(dateStr)?.let { processDay(dateStr, it, null) }
            }
        }

        for (item in extractTimelineItems(timelineTable)) {
            if (clean(item.optString("typ")) != "student_absent") continue
            val dateStr = clean(item.optString("ineid")).ifBlank { clean(item.optString("cas_udalosti")) }.substringBefore(' ')
            if (dateStr.isBlank() || detailsMap.containsKey(dateStr)) continue
            val dObj = parseJson(item.opt("data"))
            val forceExcused = if (dObj.has("isExcused")) dObj.optBoolean("isExcused") else null
            processDay(dateStr, dObj, forceExcused)
        }

        if (notesById != null) {
            val keys = notesById.keys()
            while (keys.hasNext()) {
                val note = notesById.optJSONObject(keys.next()) ?: continue
                val txt = clean(note.optString("text")).ifBlank { clean(note.optString("note")) }
                if (txt.isBlank()) continue
                val from = clean(note.optString("datefrom"))
                val to = clean(note.optString("dateto")).ifBlank { from }
                for ((dStr, detail) in detailsMap.toMap()) {
                    if (dStr >= from && dStr <= to) {
                        val updated = detail.lessons.map { l -> if (l.reason.isBlank()) l.copy(reason = txt) else l }
                        detailsMap[dStr] = detail.copy(lessons = updated)
                    }
                }
            }
        }

        val dailyDetails = detailsMap.values.sortedByDescending { it.date }
        val absences = dailyDetails.map { d ->
            AbsenceDay(
                date = "${d.date}T00:00:00",
                unsolved = d.summary.unsolved,
                ok = d.summary.ok,
                missed = d.summary.missed,
                late = d.summary.late
            )
        }

        val ucivoCount = HashMap<String, Int>()
        val seenUcivo = HashSet<String>()
        val syStart = "$schoolYear-09-01"
        val syEnd = "${schoolYear + 1}-08-31"
        for (w in extractWorksItems(worksTable)) {
            if (clean(w.optString("typ")) != "ucivo") continue
            val itemDate = clean(w.optString("dateto")).ifBlank { clean(w.optString("datefrom")) }.ifBlank { clean(w.optString("date")) }.take(10)
            if (itemDate.isNotBlank() && (itemDate < syStart || itemDate > syEnd)) continue
            val sId = clean(w.optString("predmetid")).ifBlank { clean(w.optString("subjectid")) }
            val sName = subjects[sId]?.name ?: clean(w.optString("predmet_meno"))
            if (sName.isBlank()) continue
            val period = clean(w.opt("period")?.toString())
            if (itemDate.isNotBlank() && period.isNotBlank() && !seenUcivo.add("$itemDate|$period|$sId")) continue
            ucivoCount[sName] = (ucivoCount[sName] ?: 0) + 1
        }

        val elapsedWeeks = runCatching {
            ChronoUnit.WEEKS.between(LocalDate.of(schoolYear, 9, 1), LocalDate.now()).toInt()
        }.getOrDefault(12).coerceAtLeast(4)

        val perSubject = LinkedHashMap<String, AbsenceSubject>()
        val unresolvedHours = ArrayList<AbsenceLessonDetail>()
        for (day in dailyDetails) {
            for (l in day.lessons) {
                if (l.isUnsolved || l.isMissed) unresolvedHours.add(l)
                if (l.subjectName.isNotBlank() && l.subjectName != "Absence" && l.subjectName != "Omluvená hodina") {
                    val cur = perSubject[l.subjectName] ?: AbsenceSubject(
                        subjectName = l.subjectName,
                        lessonsCount = max(ucivoCount[l.subjectName] ?: (2 * elapsedWeeks), 1)
                    )
                    perSubject[l.subjectName] = if (l.isLate) {
                        cur.copy(late = cur.late + 1, lessonsCount = max(cur.lessonsCount, cur.base + cur.late + 1))
                    } else {
                        cur.copy(base = cur.base + 1, lessonsCount = max(cur.lessonsCount, cur.base + 1 + cur.late))
                    }
                }
            }
        }

        return AbsenceData(
            percentageThreshold = 0.25,
            absences = absences,
            absencesPerSubject = perSubject.values.toList(),
            dailyDetails = dailyDetails,
            unresolvedHours = unresolvedHours
        )
    }

    fun toAbsenceDetailsResponse(data: AbsenceData): AbsenceDetailsResponse = AbsenceDetailsResponse(
        dailyDetails = data.dailyDetails,
        unresolvedHours = data.unresolvedHours,
        absences = data.absences,
        absencesPerSubject = data.absencesPerSubject
    )

    fun mapMeasures(timelineTable: JSONObject?): List<PedagogicalMeasure> {
        return extractTimelineItems(timelineTable)
            .filter { val t = clean(it.optString("typ")); t == "vcelicka" || t == "poznamka" || t == "vychovne_opatrenie" }
            .map { item ->
                val dObj = parseJson(item.opt("data"))
                val typ = clean(item.optString("typ"))
                val rawLabel = clean(dObj.optString("typ_text")).ifBlank {
                    if (typ == "vcelicka") "Výchovné hodnocení" else "Výchovné opatření"
                }
                val fullText = clean(item.optString("text")).ifBlank { clean(dObj.optString("text")) }.ifBlank { rawLabel }
                val lowerAll = "$rawLabel $fullText".lowercase()
                val dTyp = clean(dObj.optString("typ"))
                val isPraise = dTyp == "11" || dTyp == "1" || lowerAll.contains("pochval") || lowerAll.contains("odměn") || lowerAll.contains("praise")
                val owner = clean(item.optString("vlastnik_meno"))
                PedagogicalMeasure(
                    title = rawLabel,
                    text = if (owner.isNotBlank()) "$fullText ($owner)" else fullText,
                    date = clean(item.optString("cas_pridania")).ifBlank { clean(item.optString("timestamp")) }.ifBlank { Instant.now().toString() },
                    typeId = if (isPraise) "P" else "N",
                    typeLabel = rawLabel
                )
            }
            .sortedByDescending { it.date.orEmpty() }
    }

    fun mapMessageTypes(
        dbi: EdupageTimetableMapper.DbiCacheData,
        user: ResolvedUser,
        session: EdupageDirectSession
    ): List<KomensMessageTypeRaw> {
        val classObj = dbi.classes[user.classId]
        val rawClassTeacherId = clean(classObj?.optString("teacherid")).ifBlank {
            classObj?.optJSONArray("teacherids")?.optString(0).orEmpty()
        }
        val classTeacherId = rawClassTeacherId.replace(Regex("^(Ucitel|Teacher)", RegexOption.IGNORE_CASE), "")

        val recipients = dbi.teachers.entries.map { (id, t) ->
            val name = "${clean(t.optString("firstname"))} ${clean(t.optString("lastname"))}"
                .trim()
                .ifBlank { clean(t.optString("short")) }
                .ifBlank { "Učitel $id" }
            KomensRecipientRaw(
                code = "Ucitel$id",
                displayName = name,
                name = name,
                isDefault = classTeacherId.isNotBlank() && id == classTeacherId
            )
        }.sortedBy { it.name.lowercase(Locale.getDefault()) }

        val out = mutableListOf(
            KomensMessageTypeRaw(
                abbreviation = "OBECNA",
                code = "OBECNA",
                name = "Obecná zpráva",
                recipientsTypes = listOf(KomensRecipientTypeRaw(code = "U", name = "Učitelé", recipients = recipients))
            )
        )
        if (session.typ == "Rodic" || user.typ == "Rodic") {
            out.add(
                KomensMessageTypeRaw(
                    abbreviation = "OMLUVENKA",
                    code = "OMLUVENKA",
                    name = "Omluvenka",
                    recipientsTypes = listOf(
                        KomensRecipientTypeRaw(code = "U", name = "Třídní učitel", recipients = recipients.filter { it.isDefault })
                    )
                )
            )
        }
        return out
    }

    private fun extractMessageBodyAndSubject(m: JSONObject, parsed: JSONObject): Pair<String, String> {
        if (clean(m.optString("typ")) == "chat") {
            val chatTitle = decodeEntities(clean(parsed.optString("chatNazov")).ifBlank { clean(m.optString("text")) }.ifBlank { "Chat" })
            val messagesObj = parsed.optJSONObject("messages")
            val body = if (messagesObj != null && messagesObj.length() > 0) {
                val entries = ArrayList<Pair<String, JSONObject>>()
                val keys = messagesObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    messagesObj.optJSONObject(k)?.let { entries.add(k to it) }
                }
                entries.sortBy { it.first }
                entries.takeLast(12).mapNotNull { (_, e) ->
                    val author = decodeEntities(clean(e.optString("meno")).ifBlank { "Uživatel" })
                    val txt = clean(e.optString("text")).let {
                        if (it.isNotBlank()) decodeEntities(it)
                        else when (clean(e.optString("att"))) {
                            "image" -> "[Obrázek]"
                            "" -> ""
                            else -> "[Příloha]"
                        }
                    }
                    "$author: $txt".trim().takeIf { it.isNotBlank() }
                }.joinToString("<br>")
            } else {
                decodeEntities(clean(m.optString("text")).ifBlank { clean(parsed.optString("text")) }).replace(Regex("\\r?\\n"), "<br>")
            }
            return chatTitle.take(120) to body
        }

        val rawText = clean(parsed.optString("messageContent"))
            .ifBlank { clean(m.optString("text")) }
            .ifBlank { clean(parsed.optString("text")) }
        val decoded = decodeEntities(rawText)
        val plainLines = decoded
            .replace(BR_RE, "\n")
            .replace(HTML_TAG_RE, " ")
            .split(Regex("\\r?\\n"))
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotBlank() }
        val explicitSubj = clean(parsed.optString("subject"))
            .ifBlank { clean(parsed.optString("title")) }
            .ifBlank { clean(parsed.optString("nazov")) }
        val subject = decodeEntities(explicitSubj.ifBlank { plainLines.firstOrNull().orEmpty() })
            .trim()
            .take(120)
            .ifBlank { "Zpráva" }
        val htmlBody = if (HAS_HTML_RE.containsMatchIn(decoded)) decoded else decoded.replace(Regex("\\r?\\n"), "<br>")
        return subject to htmlBody
    }

    private fun isOwnMessage(m: JSONObject, session: EdupageDirectSession): Boolean {
        val owner = clean(m.optString("vlastnik")).lowercase()
        if (owner.isBlank()) return false
        val myId = session.userid.lowercase()
        val myUser = session.edumeno.lowercase()
        return (myId.isNotBlank() && owner == myId) || (myUser.isNotBlank() && owner == myUser)
    }

    private fun extractAttachments(msg: JSONObject): List<MessageAttachment> {
        val parsed = parseJson(msg.opt("data"))
        val atts = parsed.opt("attachements") ?: parsed.opt("attachments") ?: return emptyList()
        val out = ArrayList<MessageAttachment>()
        when (atts) {
            is JSONArray -> {
                for (i in 0 until atts.length()) {
                    val a = atts.optJSONObject(i) ?: continue
                    val raw = clean(a.optString("src")).ifBlank { clean(a.optString("url")) }.ifBlank { i.toString() }
                    val name = clean(a.optString("name")).ifBlank { clean(a.optString("title")) }.ifBlank { "Příloha ${i + 1}" }
                    out.add(MessageAttachment(id = encodeBase64Url(raw), name = name))
                }
            }
            is JSONObject -> {
                val keys = atts.keys()
                while (keys.hasNext()) {
                    val pathKey = keys.next()
                    val v = atts.opt(pathKey)
                    val name = when (v) {
                        is String -> clean(v)
                        is JSONObject -> clean(v.optString("name"))
                        else -> ""
                    }.ifBlank { pathKey.substringAfterLast('/') }.ifBlank { "Příloha" }
                    out.add(MessageAttachment(id = encodeBase64Url(pathKey), name = name))
                }
            }
        }
        return out
    }

    private fun extractTableMap(tbl: JSONObject?): Map<String, JSONObject> {
        if (tbl == null) return emptyMap()
        val dataObj = tbl.optJSONObject("data")
        val out = LinkedHashMap<String, JSONObject>()
        if (dataObj != null) {
            val keys = dataObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                dataObj.optJSONObject(k)?.let { out[k] = it }
            }
            return out
        }
        val rows = tbl.optJSONArray("data_rows")
        if (rows != null) {
            for (i in 0 until rows.length()) {
                val r = rows.optJSONObject(i) ?: continue
                val key = clean(r.opt("id")?.toString()).ifBlank { clean(r.opt("key")?.toString()) }.ifBlank { i.toString() }
                out[key] = r
            }
        }
        return out
    }

    private fun extractTableObjects(tbl: JSONObject?): List<JSONObject> = extractTableMap(tbl).values.toList()

    private fun extractWorksItems(tbl: JSONObject?): List<JSONObject> {
        if (tbl == null) return emptyList()
        val dataObj = tbl.optJSONObject("data") ?: return emptyList()
        val out = ArrayList<JSONObject>()
        val keys = dataObj.keys()
        while (keys.hasNext()) {
            when (val v = dataObj.opt(keys.next())) {
                is JSONArray -> for (i in 0 until v.length()) v.optJSONObject(i)?.let { out.add(it) }
                is JSONObject -> out.add(v)
            }
        }
        return out
    }

    private fun extractTimelineItems(tbl: JSONObject?): List<JSONObject> {
        if (tbl == null) return emptyList()
        val src = tbl.opt("data") ?: tbl.opt("data_rows") ?: tbl
        val out = ArrayList<JSONObject>()
        when (src) {
            is JSONArray -> for (i in 0 until src.length()) src.optJSONObject(i)?.let { out.add(it) }
            is JSONObject -> {
                val items = src.optJSONArray("items")
                if (items != null) {
                    for (i in 0 until items.length()) items.optJSONObject(i)?.let { out.add(it) }
                } else {
                    val keys = src.keys()
                    while (keys.hasNext()) src.optJSONObject(keys.next())?.let { out.add(it) }
                }
            }
        }
        return out
    }

    private fun parseGradeText(rawData: String): Pair<String, String> {
        val str = rawData.trim()
        if (str.isEmpty()) return "" to ""
        PAREN_GRADE_RE.matchEntire(str)?.let { return it.groupValues[1].trim() to it.groupValues[2].trim() }
        SPACE_GRADE_RE.matchEntire(str)?.let { return it.groupValues[1].trim() to it.groupValues[2].trim() }
        HYPHEN_GRADE_RE.matchEntire(str)?.let { return it.groupValues[1].trim() to it.groupValues[2].trim() }
        return str to ""
    }

    private fun parseGradeNumber(className: String): Int? {
        val s = className.trim().uppercase()
        if (s.isEmpty()) return null
        ARABIC_NUM_RE.find(s)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }
        val roman = ROMAN_NUM_RE.find(s)?.groupValues?.getOrNull(1) ?: return null
        return mapOf("IX" to 9, "VIII" to 8, "VII" to 7, "VI" to 6, "IV" to 4, "V" to 5, "III" to 3, "II" to 2, "I" to 1)[roman]
    }

    private fun parseIsoMs(raw: String): Long =
        runCatching { Instant.parse(if (raw.endsWith("Z")) raw else raw.replace(" ", "T") + "Z").toEpochMilli() }.getOrDefault(0L)

    private fun encodeBase64Url(raw: String): String =
        Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private fun parseJson(raw: Any?): JSONObject = when (raw) {
        is JSONObject -> raw
        is String -> if (raw.trim().startsWith("{")) runCatching { JSONObject(raw) }.getOrDefault(JSONObject()) else JSONObject()
        else -> JSONObject()
    }

    private fun decodeEntities(str: String): String = str
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")

    private fun clean(raw: String?): String {
        val s = raw?.trim().orEmpty()
        return if (s == "null" || s == "undefined") "" else s
    }
}
