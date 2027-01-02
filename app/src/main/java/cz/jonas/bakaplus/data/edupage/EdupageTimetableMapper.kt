package cz.jonas.bakaplus.data.edupage

import cz.jonas.bakaplus.data.model.TimetableChange
import cz.jonas.bakaplus.data.model.TimetableDay
import cz.jonas.bakaplus.data.model.TimetableHour
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object EdupageTimetableMapper {

    private val DAY_NAMES_CS = mapOf(
        DayOfWeek.MONDAY to "Pondělí",
        DayOfWeek.TUESDAY to "Úterý",
        DayOfWeek.WEDNESDAY to "Středa",
        DayOfWeek.THURSDAY to "Čtvrtek",
        DayOfWeek.FRIDAY to "Pátek",
        DayOfWeek.SATURDAY to "Sobota",
        DayOfWeek.SUNDAY to "Neděle"
    )

    private val EVENT_PREFIX_RE = Regex(
        "^(Školní událost|Školská udalosť|Akce|Akcia|Udalost|Událost)\\s*:\\s*",
        RegexOption.IGNORE_CASE
    )
    private val CANCELED_RE = Regex("^(Odpadlo|Zrušeno|Odpadá|Zrušená hodina)", RegexOption.IGNORE_CASE)
    private val SUBSTITUTED_RE = Regex("^(Suplování|Spojeno|Změna|Presun)", RegexOption.IGNORE_CASE)
    private val THEME_PREFIX_RE = Regex("^(Probrané učivo|Prebrané učivo|Látka|Téma)\\s*:\\s*", RegexOption.IGNORE_CASE)
    private val HIDDEN_THEME_RE = Regex("učitel nepovolil zobrazení|učiteľ nepovolil zobrazenie", RegexOption.IGNORE_CASE)
    private val NOTE_PREFIX_RE = Regex(
        "^(Poznámka k vyučovací hodině|Poznámka k hodině|Poznámka|Upozornění|Note)\\s*:\\s*",
        RegexOption.IGNORE_CASE
    )
    private val WHOLE_CLASS_RE = Regex(
        "^(\\*|cel[áa]\\s*(t[řr][ií]da|trieda)|entire\\s*class|whole\\s*class|v[šs]ichni|v[šs]etci)$",
        RegexOption.IGNORE_CASE
    )
    private val BRACKET_TAG_RE = Regex("\\s*\\[[^\\]]+]")
    private val NUMERIC_ID_RE = Regex("^(?:Student|Rodic|Ucitel|Parent)?(-?\\d+)$", RegexOption.IGNORE_CASE)

    data class DbiCacheData(
        val teachers: Map<String, JSONObject>,
        val classrooms: Map<String, JSONObject>,
        val subjects: Map<String, SubjectEntry>,
        val periods: Map<String, JSONObject>,
        val classes: Map<String, JSONObject>,
        val students: Map<String, JSONObject>,
        val parents: Map<String, JSONObject>
    )

    data class SubjectEntry(
        val name: String,
        val short: String
    )

    fun extractDbi(tablesRoot: JSONObject): DbiCacheData {
        val dbi = parseTableObject(tablesRoot.optJSONObject("Dbi"))
        val tt = parseTableObject(tablesRoot.optJSONObject("TtDbi"))
        val rawSubjects = normalizeDict(dbi.opt("subjects")) + normalizeDict(tt.opt("subjects"))
        val subjects = rawSubjects.mapValues { (_, obj) ->
            val name = cleanString(obj.optString("name").ifBlank { obj.optString("p_meno") })
            val short = cleanString(obj.optString("short").ifBlank { obj.optString("p_skratka") }.ifBlank { name })
            SubjectEntry(name = name, short = short)
        }
        return DbiCacheData(
            teachers = normalizeDict(dbi.opt("teachers")) + normalizeDict(tt.opt("teachers")),
            classrooms = normalizeDict(dbi.opt("classrooms")) + normalizeDict(tt.opt("classrooms")),
            subjects = subjects,
            periods = normalizeDict(dbi.opt("periods")) + normalizeDict(tt.opt("periods")),
            classes = normalizeDict(dbi.opt("classes")) + normalizeDict(tt.opt("classes")),
            students = normalizeDict(dbi.opt("students")) + normalizeDict(tt.opt("students")),
            parents = normalizeDict(dbi.opt("parents")) + normalizeDict(tt.opt("parents"))
        )
    }

    fun getWeekDates(dateStr: String): List<String> {
        val base = runCatching { LocalDate.parse(dateStr.take(10)) }.getOrElse { LocalDate.now() }
        val monday = base.with(DayOfWeek.MONDAY)
        return (0..6).map { monday.plusDays(it.toLong()).format(DateTimeFormatter.ISO_LOCAL_DATE) }
    }

    fun mapDailyPlan(
        tablesRoot: JSONObject,
        weekDates: List<String>,
        dbi: DbiCacheData
    ): List<TimetableDay> {
        val dailyPlanMap = extractTableMap(tablesRoot.optJSONObject("DailyPlan"))
        val sortedPeriods = dbi.periods.values.sortedBy { periodOrder(it) }
        val hourIdToPeriod = HashMap<String, JSONObject>()
        sortedPeriods.forEach { p ->
            val id = p.opt("id")?.toString()?.trim().orEmpty()
            if (id.isNotEmpty()) hourIdToPeriod[id] = p
        }
        val canonicalPeriodByHour = HashMap<Int, JSONObject>()
        sortedPeriods.forEach { p ->
            val h = extractLeadingInt(periodCaption(p))
                ?: p.optInt("id", Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }
            if (h != null && !canonicalPeriodByHour.containsKey(h)) {
                canonicalPeriodByHour[h] = p
            }
        }

        data class FallbackMeta(val caption: String, val beginTime: String, val endTime: String)
        data class ParsedDay(
            val date: String,
            val dayName: String,
            val holidayDesc: String,
            val atoms: List<TimetableHour>
        )

        val parsedDays = ArrayList<ParsedDay>()
        val usedHours = HashSet<Int>()
        val fallbackMeta = HashMap<Int, FallbackMeta>()
        val syntheticHoursByStart = HashMap<String, Int>()
        var nextSyntheticHour = (canonicalPeriodByHour.keys.maxOrNull() ?: 0).coerceAtLeast(1) + 1
        var minHour = 24
        var maxHour = 0
        var hasLessons = false

        data class ResolvedPeriod(val hourNum: Int, val caption: String, val beginTime: String, val endTime: String)

        fun resolvePeriod(item: JSONObject): ResolvedPeriod {
            val rawPeriod = cleanString(item.opt("period")?.toString())
            val rawUniPeriod = cleanString(item.opt("uniperiod")?.toString())
            val rawStart = cleanString(item.optString("starttime"))
            val rawEnd = cleanString(item.optString("endtime"))
            val itemStartMin = parseTimeMinutes(rawStart)
            val itemEndMin = parseTimeMinutes(rawEnd)

            fun isSuspiciousZero(p: JSONObject?, hourCandidate: Int?): Boolean {
                val h = hourCandidate ?: p?.optInt("id", Int.MIN_VALUE) ?: Int.MIN_VALUE
                if (h != 0 || itemStartMin == null || itemStartMin < 12 * 60) return false
                val pStartMin = parseTimeMinutes(cleanString(p?.optString("starttime")))
                return pStartMin == null || pStartMin < 12 * 60
            }

            val candidates = buildList {
                if (rawPeriod.isNotBlank()) add(rawPeriod)
                if (rawUniPeriod.isNotBlank() && rawUniPeriod != rawPeriod) add(rawUniPeriod)
                extractLeadingInt(rawPeriod)?.toString()?.let { if (!contains(it)) add(it) }
                extractLeadingInt(rawUniPeriod)?.toString()?.let { if (!contains(it)) add(it) }
            }

            var periodObj: JSONObject? = null
            var matchedInt: Int? = null
            for (cand in candidates) {
                val obj = hourIdToPeriod[cand]
                val candInt = extractLeadingInt(cand)
                if (obj != null && !isSuspiciousZero(obj, candInt)) {
                    periodObj = obj
                    matchedInt = obj.optInt("id", candInt ?: 0)
                    break
                }
            }

            var rangeCaption: String? = null
            if (periodObj == null && itemStartMin != null) {
                val exact = sortedPeriods.firstOrNull {
                    parseTimeMinutes(cleanString(it.optString("starttime"))) == itemStartMin
                }
                if (exact != null && !isSuspiciousZero(exact, null)) {
                    periodObj = exact
                    matchedInt = exact.optInt("id", Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }
                } else {
                    val effectiveEnd = itemEndMin ?: (itemStartMin + 45)
                    val overlapping = sortedPeriods.filter { p ->
                        val pStart = parseTimeMinutes(cleanString(p.optString("starttime"))) ?: return@filter false
                        val pEnd = parseTimeMinutes(cleanString(p.optString("endtime"))) ?: (pStart + 45)
                        pStart < effectiveEnd && pEnd > itemStartMin && !isSuspiciousZero(p, null)
                    }
                    if (overlapping.isNotEmpty()) {
                        periodObj = overlapping.first()
                        matchedInt = periodObj.optInt("id", Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }
                        if (overlapping.size > 1) {
                            val firstCap = periodCaption(overlapping.first())
                            val lastCap = periodCaption(overlapping.last())
                            if (firstCap.isNotBlank() && lastCap.isNotBlank() && firstCap != lastCap) {
                                rangeCaption = "$firstCap–$lastCap"
                            }
                        }
                    } else {
                        val nearby = sortedPeriods.minByOrNull { p ->
                            val pStart = parseTimeMinutes(cleanString(p.optString("starttime"))) ?: Int.MAX_VALUE
                            if (pStart == Int.MAX_VALUE) Int.MAX_VALUE else kotlin.math.abs(pStart - itemStartMin)
                        }
                        val nearbyStart = nearby?.let { parseTimeMinutes(cleanString(it.optString("starttime"))) }
                        if (nearby != null && nearbyStart != null && kotlin.math.abs(nearbyStart - itemStartMin) <= 15 && !isSuspiciousZero(nearby, null)) {
                            periodObj = nearby
                            matchedInt = nearby.optInt("id", Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }
                        }
                    }
                }
            }

            val beginTime = if (rawStart.isNotBlank() && rawEnd.isNotBlank()) {
                rawStart
            } else {
                cleanString(periodObj?.optString("starttime").orEmpty().ifBlank { rawStart })
            }
            val endTime = if (rawStart.isNotBlank() && rawEnd.isNotBlank()) {
                rawEnd
            } else {
                cleanString(periodObj?.optString("endtime").orEmpty().ifBlank { rawEnd })
            }

            val captionInt = periodObj?.let { p ->
                extractLeadingInt(periodCaption(p))?.takeIf { !isSuspiciousZero(p, it) }
            }
            val periodInt = extractLeadingInt(rawPeriod)?.takeIf { !isSuspiciousZero(null, it) }
            val uniInt = extractLeadingInt(rawUniPeriod)?.takeIf { !isSuspiciousZero(null, it) }
            val canonicalHour = captionInt ?: periodInt ?: uniInt ?: matchedInt

            val fallbackPositiveInt = candidates.mapNotNull { extractLeadingInt(it) }.firstOrNull { it > 0 }
            val hasLegitZero = candidates.any { extractLeadingInt(it) == 0 } && (itemStartMin == null || itemStartMin < 12 * 60)

            val hourNum: Int
            val caption: String
            when {
                periodObj != null && canonicalHour != null -> {
                    hourNum = canonicalHour
                    caption = rangeCaption ?: periodCaption(periodObj).ifBlank { hourNum.toString() }
                }
                canonicalHour != null && canonicalHour > 0 -> {
                    hourNum = canonicalHour
                    caption = canonicalHour.toString()
                }
                fallbackPositiveInt != null -> {
                    hourNum = fallbackPositiveInt
                    caption = fallbackPositiveInt.toString()
                }
                hasLegitZero -> {
                    hourNum = 0
                    caption = "0"
                }
                else -> {
                    val synKey = beginTime.ifBlank { endTime.ifBlank { rawPeriod.ifBlank { "extra" } } }
                    hourNum = syntheticHoursByStart.getOrPut(synKey) { nextSyntheticHour++ }
                    caption = "•"
                }
            }
            return ResolvedPeriod(hourNum, caption, beginTime, endTime)
        }

        for (dateStr in weekDates) {
            val dayData = dailyPlanMap[dateStr]
            val dt = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: continue
            val isWeekend = dt.dayOfWeek == DayOfWeek.SATURDAY || dt.dayOfWeek == DayOfWeek.SUNDAY
            val plan = dayData?.optJSONArray("plan") ?: JSONArray()
            val atoms = ArrayList<TimetableHour>()
            var holidayDesc = cleanString(
                dayData?.optString("holiday").orEmpty()
                    .ifBlank { dayData?.optString("holidayName").orEmpty() }
            ).replace(EVENT_PREFIX_RE, "").trim()

            for (idx in 0 until plan.length()) {
                val item = plan.optJSONObject(idx) ?: continue
                val type = item.optString("type")
                if (type == "period") continue

                val flags = item.optJSONObject("flags")
                val ev = flags?.optJSONObject("event")
                val isBgEvent = type == "event" && ev?.optBoolean("ttcancel", true) == false
                if (isBgEvent) {
                    if (holidayDesc.isBlank()) {
                        val rawTitle = cleanString(
                            ev?.optString("name").orEmpty().ifBlank {
                                item.optJSONArray("header")?.optJSONObject(0)?.optString("text").orEmpty()
                            }
                        )
                        val cleaned = rawTitle.replace(EVENT_PREFIX_RE, "").trim()
                        if (cleaned.isNotBlank()) holidayDesc = cleaned
                    }
                    continue
                }

                val headerArr = item.optJSONArray("header")
                val header0 = headerArr?.optJSONObject(0)
                val headerItem = header0?.optJSONObject("item") ?: JSONObject()
                val isReplacingEvent = type == "event" && ev?.optBoolean("ttcancel", false) == true
                val hasHeaderSubject = headerItem.optString("subjectid").isNotBlank() &&
                        headerItem.optString("subjectid") != "null"
                val hasContent = type == "lesson" || isReplacingEvent || hasHeaderSubject
                if (!hasContent) {
                    if (holidayDesc.isBlank()) {
                        val rawFallback = cleanString(
                            ev?.optString("name").orEmpty()
                                .ifBlank { header0?.optString("text").orEmpty() }
                                .ifBlank { item.optString("name").orEmpty() }
                                .ifBlank { item.optString("text").orEmpty() }
                        )
                        val cleaned = rawFallback.replace(EVENT_PREFIX_RE, "").trim()
                        if (cleaned.isNotBlank()) holidayDesc = cleaned
                    }
                    continue
                }

                val resolved = resolvePeriod(item)
                val hourNum = resolved.hourNum
                val caption = resolved.caption
                val beginTime = resolved.beginTime
                val endTime = resolved.endTime

                usedHours.add(hourNum)
                val existingFb = fallbackMeta[hourNum]
                if (existingFb == null || (existingFb.beginTime.isBlank() && beginTime.isNotBlank())) {
                    fallbackMeta[hourNum] = FallbackMeta(caption, beginTime, endTime)
                }

                val dp0 = flags?.optJSONObject("dp0") ?: JSONObject()
                val subjectId = cleanString(
                    headerItem.optString("subjectid")
                        .ifBlank { dp0.optString("subjectid") }
                        .ifBlank { item.optJSONArray("subjectids")?.optString(0).orEmpty() }
                )

                if (isReplacingEvent && subjectId.isBlank()) {
                    val evName = cleanString(
                        ev?.optString("name").orEmpty()
                            .ifBlank { header0?.optString("text").orEmpty() }
                            .ifBlank { "Školní akce" }
                    ).replace(EVENT_PREFIX_RE, "").trim().ifBlank { "Školní akce" }
                    val tIds = stringList(dp0.optJSONArray("teacherids")).ifEmpty {
                        stringList(item.optJSONArray("teacherids"))
                    }
                    val (_, tFull) = formatTeachers(tIds, dbi.teachers)
                    hasLessons = true
                    if (hourNum < minHour) minHour = hourNum
                    if (hourNum > maxHour) maxHour = hourNum
                    atoms.add(
                        TimetableHour(
                            hour = hourNum,
                            caption = caption,
                            beginTime = beginTime,
                            endTime = endTime,
                            subject = "Akce",
                            subjectName = evName,
                            teacherName = tFull,
                            theme = evName,
                            change = TimetableChange(
                                type = "Substituted",
                                typeName = "Školní akce",
                                description = evName
                            ),
                            isEmpty = false,
                            recorded = false
                        )
                    )
                    continue
                }

                var teacherIds = stringList(headerItem.optJSONArray("teacherids"))
                    .ifEmpty { stringList(dp0.optJSONArray("teacherids")) }
                    .ifEmpty { stringList(item.optJSONArray("teacherids")) }
                var roomIds = stringList(headerItem.optJSONArray("classroomids"))
                    .ifEmpty { stringList(dp0.optJSONArray("classroomids")) }
                    .ifEmpty { stringList(item.optJSONArray("classroomids")) }

                var isCanceled = dp0.optBoolean("cancelled", false) || dp0.optBoolean("canceled", false)
                var isSubstituted = dp0.optBoolean("changed", false)
                val changeTexts = ArrayList<String>()

                val infos = item.optJSONArray("infos") ?: JSONArray()
                for (i in 0 until infos.length()) {
                    val texts = infos.optJSONObject(i)?.optJSONArray("texts") ?: continue
                    for (j in 0 until texts.length()) {
                        val tObj = texts.optJSONObject(j) ?: continue
                        val tItem = tObj.optJSONObject("item")
                        if (tItem != null) {
                            if (teacherIds.isEmpty()) teacherIds = stringList(tItem.optJSONArray("teacherids"))
                            if (roomIds.isEmpty()) roomIds = stringList(tItem.optJSONArray("classroomids"))
                        }
                        val txt = cleanString(tObj.optString("text"))
                        when {
                            CANCELED_RE.containsMatchIn(txt) -> {
                                isCanceled = true
                                changeTexts.add(txt)
                            }
                            SUBSTITUTED_RE.containsMatchIn(txt) -> {
                                isSubstituted = true
                                changeTexts.add(txt)
                            }
                        }
                    }
                }

                val headerChanges = headerItem.optJSONArray("changes")
                if (headerChanges != null && headerChanges.length() > 0) {
                    if (type.isBlank() && dp0.optString("subjectid").isBlank() && subjectId.isNotBlank()) {
                        isCanceled = true
                    } else if (!isCanceled) {
                        isSubstituted = true
                    }
                }

                val theme = extractTeachingTheme(item)
                val notice = extractLessonNotice(item, theme)
                val sub = dbi.subjects[subjectId]
                val (teacherShort, teacherFull) = formatTeachers(teacherIds, dbi.teachers)
                val room = roomIds.mapNotNull { id -> formatClassroom(dbi.classrooms[id]) }
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                val group = formatGroupNames(
                    headerItem.opt("groupnames") ?: dp0.opt("groupnames") ?: item.opt("groupnames")
                )

                val change = when {
                    isCanceled -> TimetableChange(
                        type = "Canceled",
                        typeName = "Odpadá",
                        description = changeTexts.joinToString(" • ").ifBlank {
                            if (sub != null && sub.name.isNotBlank()) "Odpadlo: ${sub.name}" else "Hodina odpadá"
                        }
                    )
                    isSubstituted -> TimetableChange(
                        type = "Substituted",
                        typeName = "Suplování",
                        description = changeTexts.joinToString(" • ").ifBlank { "Změna v rozvrhu" }
                    )
                    else -> null
                }

                hasLessons = true
                if (hourNum < minHour) minHour = hourNum
                if (hourNum > maxHour) maxHour = hourNum

                atoms.add(
                    TimetableHour(
                        hour = hourNum,
                        caption = caption,
                        beginTime = beginTime,
                        endTime = endTime,
                        subject = sub?.short?.ifBlank { sub.name }.orEmpty(),
                        subjectName = sub?.name?.ifBlank { sub.short }.orEmpty(),
                        room = room,
                        group = group,
                        teacher = teacherShort,
                        teacherName = teacherFull,
                        theme = theme,
                        notice = notice,
                        change = change,
                        isEmpty = false,
                        recorded = theme.isNotBlank()
                    )
                )
            }

            if (isWeekend && atoms.isEmpty()) continue
            parsedDays.add(
                ParsedDay(
                    date = dateStr,
                    dayName = DAY_NAMES_CS[dt.dayOfWeek] ?: "Den",
                    holidayDesc = holidayDesc,
                    atoms = atoms
                )
            )
        }

        if (!hasLessons) {
            return parsedDays.map { d ->
                TimetableDay(
                    date = d.date,
                    dayName = d.dayName,
                    isHoliday = true,
                    description = d.holidayDesc.ifBlank { "Volno" },
                    hours = emptyList()
                )
            }
        }

        val activeHours = ArrayList<Int>()
        for (h in minHour..maxHour) {
            val pDef = canonicalPeriodByHour[h]
            val hasTimes = pDef != null && (
                    cleanString(pDef.optString("starttime")).isNotBlank() ||
                            cleanString(pDef.optString("endtime")).isNotBlank()
                    )
            if (usedHours.contains(h) || hasTimes) activeHours.add(h)
        }

        return parsedDays.map { d ->
            if (d.atoms.isEmpty()) {
                TimetableDay(
                    date = d.date,
                    dayName = d.dayName,
                    isHoliday = true,
                    description = d.holidayDesc.ifBlank { "Volno" },
                    hours = emptyList()
                )
            } else {
                val hours = ArrayList<TimetableHour>()
                for (h in activeHours) {
                    val slot = d.atoms.filter { it.hour == h }
                    if (slot.isNotEmpty()) {
                        hours.addAll(slot)
                    } else {
                        val pDef = canonicalPeriodByHour[h]
                        val fb = fallbackMeta[h]
                        hours.add(
                            TimetableHour(
                                hour = h,
                                caption = cleanString(
                                    pDef?.optString("short").orEmpty()
                                        .ifBlank { pDef?.optString("name").orEmpty() }
                                        .ifBlank { fb?.caption.orEmpty() }
                                        .ifBlank { h.toString() }
                                ),
                                beginTime = cleanString(
                                    pDef?.optString("starttime").orEmpty().ifBlank { fb?.beginTime.orEmpty() }
                                ),
                                endTime = cleanString(
                                    pDef?.optString("endtime").orEmpty().ifBlank { fb?.endTime.orEmpty() }
                                ),
                                isEmpty = true
                            )
                        )
                    }
                }
                TimetableDay(
                    date = d.date,
                    dayName = d.dayName,
                    isHoliday = false,
                    description = "",
                    hours = hours
                )
            }
        }
    }

    fun mapPermanentTimetable(
        tablesRoot: JSONObject,
        session: EdupageDirectSession,
        dbi: DbiCacheData
    ): List<TimetableDay>? {
        val ttMap = extractTableMap(tablesRoot.optJSONObject("Timetable"))
        if (ttMap.isEmpty()) return null
        val firstVal = ttMap[""] ?: ttMap.values.firstOrNull() ?: return null
        val accTables = firstVal.optJSONObject("regularData")
            ?.optJSONObject("dbiAccessorRes")
            ?.optJSONArray("tables") ?: return null

        val byId = HashMap<String, JSONArray>()
        for (i in 0 until accTables.length()) {
            val t = accTables.optJSONObject(i) ?: continue
            val id = t.optString("id")
            if (id.isNotBlank()) byId[id] = t.optJSONArray("data_rows") ?: JSONArray()
        }

        val periodDefs = dbi.periods.toMutableMap().apply { putAll(arrayRowsToDict(byId["periods"])) }
        val subjectsMap = dbi.subjects.toMutableMap().apply {
            arrayRowsToDict(byId["subjects"]).forEach { (id, s) ->
                val name = cleanString(s.optString("name").ifBlank { s.optString("p_meno") })
                val short = cleanString(s.optString("short").ifBlank { s.optString("p_skratka") }.ifBlank { name })
                put(id, SubjectEntry(name = name, short = short))
            }
        }
        val teachersMap = dbi.teachers.toMutableMap().apply { putAll(arrayRowsToDict(byId["teachers"])) }
        val roomsMap = dbi.classrooms.toMutableMap().apply { putAll(arrayRowsToDict(byId["classrooms"])) }
        val lessonsDict = arrayRowsToDict(byId["lessons"])
        val cards = byId["cards"] ?: JSONArray()

        val rawTargetId = if (session.typ == "Rodic" && !session.loggedChild.isNullOrBlank()) {
            session.loggedChild
        } else {
            session.userid
        }
        val myNumId = extractNumericId(rawTargetId)
        val myClassId = dbi.students[myNumId]?.let { cleanString(it.optString("classid")) }.orEmpty()

        val daysMap = Array(6) { ArrayList<TimetableHour>() }
        var minH = 24
        var maxH = 0
        var anyLessons = false

        for (i in 0 until cards.length()) {
            val card = cards.optJSONObject(i) ?: continue
            val lesson = lessonsDict[card.optString("lessonid")] ?: continue
            val lStudents = stringList(lesson.optJSONArray("studentids"))
            val lClasses = stringList(lesson.optJSONArray("classids"))
            val matches = if (lStudents.isNotEmpty() && myNumId.isNotBlank()) {
                lStudents.contains(myNumId)
            } else if (myClassId.isNotBlank()) {
                lClasses.contains(myClassId)
            } else {
                true
            }
            if (!matches) continue

            val daysBits = card.optString("days")
            val startPeriod = card.optInt("period", 0)
            val duration = lesson.optInt("durationperiods", 1).coerceAtLeast(1)
            val sub = subjectsMap[cleanString(lesson.optString("subjectid"))]
            val (tShort, tFull) = formatTeachers(stringList(lesson.optJSONArray("teacherids")), teachersMap)
            val room = stringList(card.optJSONArray("classroomids"))
                .mapNotNull { id -> formatClassroom(roomsMap[id]) }
                .filter { it.isNotBlank() }
                .joinToString(", ")
            val group = formatGroupNames(lesson.opt("groupnames") ?: card.opt("groupnames"))

            for (dIdx in 0 until minOf(5, daysBits.length)) {
                if (daysBits[dIdx] != '1') continue
                val dow = dIdx + 1
                for (off in 0 until duration) {
                    val hourNum = startPeriod + off
                    val pDef = periodDefs[hourNum.toString()]
                    anyLessons = true
                    if (hourNum < minH) minH = hourNum
                    if (hourNum > maxH) maxH = hourNum
                    daysMap[dow].add(
                        TimetableHour(
                            hour = hourNum,
                            caption = cleanString(
                                pDef?.optString("short").orEmpty()
                                    .ifBlank { pDef?.optString("name").orEmpty() }
                                    .ifBlank { hourNum.toString() }
                            ),
                            beginTime = cleanString(pDef?.optString("starttime").orEmpty()),
                            endTime = cleanString(pDef?.optString("endtime").orEmpty()),
                            subject = sub?.short?.ifBlank { sub.name }.orEmpty(),
                            subjectName = sub?.name?.ifBlank { sub.short }.orEmpty(),
                            room = room,
                            group = group,
                            teacher = tShort,
                            teacherName = tFull,
                            isEmpty = false,
                            recorded = false
                        )
                    )
                }
            }
        }

        if (!anyLessons) return null
        val names = arrayOf("", "Pondělí", "Úterý", "Středa", "Čtvrtek", "Pátek")
        return (1..5).map { dow ->
            val atoms = daysMap[dow].sortedBy { it.hour }
            if (atoms.isEmpty()) {
                TimetableDay(date = null, dayName = names[dow], isHoliday = true, description = "Volno")
            } else {
                val used = atoms.map { it.hour }.toSet()
                val hours = ArrayList<TimetableHour>()
                for (h in minH..maxH) {
                    val slot = atoms.filter { it.hour == h }
                    val pDef = periodDefs[h.toString()]
                    if (slot.isNotEmpty()) {
                        hours.addAll(slot)
                    } else if (used.contains(h) || pDef != null) {
                        hours.add(
                            TimetableHour(
                                hour = h,
                                caption = cleanString(
                                    pDef?.optString("short").orEmpty()
                                        .ifBlank { pDef?.optString("name").orEmpty() }
                                        .ifBlank { h.toString() }
                                ),
                                beginTime = cleanString(pDef?.optString("starttime").orEmpty()),
                                endTime = cleanString(pDef?.optString("endtime").orEmpty()),
                                isEmpty = true
                            )
                        )
                    }
                }
                TimetableDay(date = null, dayName = names[dow], isHoliday = false, hours = hours)
            }
        }
    }

    private fun extractTableMap(tbl: JSONObject?): Map<String, JSONObject> {
        if (tbl == null) return emptyMap()
        val dataObj = tbl.optJSONObject("data")
        val out = LinkedHashMap<String, JSONObject>()
        if (dataObj != null) {
            val keys = dataObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = dataObj.optJSONObject(k)
                if (v != null) out[k] = v
            }
        }
        return out
    }

    private fun parseTableObject(tbl: JSONObject?): JSONObject {
        if (tbl == null) return JSONObject()
        val rows = tbl.optJSONArray("data_rows")
        var d = if (rows != null && rows.length() > 0) rows.optJSONObject(0) else tbl.optJSONObject("data")
        val nested = d?.optJSONObject("")
        if (nested != null) d = nested
        return d ?: JSONObject()
    }

    private fun normalizeDict(src: Any?): Map<String, JSONObject> {
        val res = LinkedHashMap<String, JSONObject>()
        when (src) {
            is JSONArray -> {
                for (i in 0 until src.length()) {
                    val obj = src.optJSONObject(i) ?: continue
                    val id = obj.opt("id")?.toString()?.trim().orEmpty()
                    if (id.isNotEmpty() && id != "null") res[id] = obj
                }
            }
            is JSONObject -> {
                val keys = src.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val obj = src.optJSONObject(k)
                    if (obj != null) res[k] = obj
                }
            }
        }
        return res
    }

    private fun arrayRowsToDict(rows: JSONArray?): Map<String, JSONObject> {
        if (rows == null) return emptyMap()
        val res = LinkedHashMap<String, JSONObject>()
        for (i in 0 until rows.length()) {
            val r = rows.optJSONObject(i) ?: continue
            val id = r.opt("id")?.toString()?.trim().orEmpty()
            if (id.isNotEmpty() && id != "null") res[id] = r
        }
        return res
    }

    private fun formatTeachers(ids: List<String>, dict: Map<String, JSONObject>): Pair<String, String> {
        val shorts = ArrayList<String>()
        val fulls = ArrayList<String>()
        for (id in ids) {
            val t = dict[id] ?: continue
            val first = cleanString(t.optString("firstname"))
            val last = cleanString(t.optString("lastname"))
            val short = cleanString(t.optString("short"))
            val full = "$first $last".trim().ifBlank { short }
            if (full.isNotBlank()) fulls.add(full)
            val s = short.ifBlank { full }
            if (s.isNotBlank()) shorts.add(s)
        }
        return shorts.joinToString(", ") to fulls.joinToString(", ")
    }

    private fun formatClassroom(roomObj: JSONObject?): String? {
        if (roomObj == null) return null
        val raw = cleanString(roomObj.optString("name").ifBlank { roomObj.optString("short") })
        return raw.replace(BRACKET_TAG_RE, "").trim().ifBlank { null }
    }

    private fun formatGroupNames(raw: Any?): String {
        val cleaned = ArrayList<String>()
        fun add(value: String) {
            val s = cleanString(value)
            if (s.isBlank() || WHOLE_CLASS_RE.matches(s)) return
            if (!cleaned.contains(s)) cleaned.add(s)
        }
        when (raw) {
            is JSONArray -> for (i in 0 until raw.length()) add(raw.optString(i))
            is String -> add(raw)
        }
        return cleaned.joinToString(", ")
    }

    private fun extractTeachingTheme(lesson: JSONObject): String {
        val infos = lesson.optJSONArray("infos") ?: JSONArray()
        for (i in 0 until infos.length()) {
            val info = infos.optJSONObject(i) ?: continue
            val isWd = info.optString("type") == "wd"
            val texts = info.optJSONArray("texts") ?: continue
            for (j in 0 until texts.length()) {
                val raw = cleanString(texts.optJSONObject(j)?.optString("text").orEmpty())
                if (raw.isBlank()) continue
                if (isWd || THEME_PREFIX_RE.containsMatchIn(raw)) {
                    val cleaned = raw.replace(THEME_PREFIX_RE, "").trim()
                    if (HIDDEN_THEME_RE.containsMatchIn(cleaned)) return ""
                    if (cleaned.isNotBlank()) return cleaned
                }
            }
        }
        val direct = cleanString(lesson.optString("theme"))
        return if (direct.isNotBlank() && !HIDDEN_THEME_RE.containsMatchIn(direct)) direct else ""
    }

    private fun extractLessonNotice(lesson: JSONObject, theme: String): String {
        val entries = ArrayList<String>()
        fun add(raw: String) {
            val cleaned = cleanString(raw)
            if (cleaned.isBlank() || HIDDEN_THEME_RE.containsMatchIn(cleaned)) return
            if (theme.isNotBlank() && cleaned == theme) return
            if (!entries.contains(cleaned)) entries.add(cleaned)
        }
        val fields = lesson.optJSONArray("fields") ?: JSONArray()
        for (i in 0 until fields.length()) {
            val f = fields.optJSONObject(i) ?: continue
            add(f.optString("text"))
        }
        val infos = lesson.optJSONArray("infos") ?: JSONArray()
        for (i in 0 until infos.length()) {
            val info = infos.optJSONObject(i) ?: continue
            val isNote = info.optString("type") == "note"
            val texts = info.optJSONArray("texts") ?: continue
            for (j in 0 until texts.length()) {
                val raw = cleanString(texts.optJSONObject(j)?.optString("text").orEmpty())
                if (raw.isBlank()) continue
                if (isNote || NOTE_PREFIX_RE.containsMatchIn(raw)) {
                    add(raw.replace(NOTE_PREFIX_RE, ""))
                }
            }
        }
        add(lesson.optString("note"))
        add(lesson.optString("notice"))
        return entries.joinToString("\n")
    }

    private fun stringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val v = cleanString(arr.optString(i))
            if (v.isNotBlank()) out.add(v)
        }
        return out
    }

    private val LEADING_INT_RE = Regex("^(?:p_)?(-?\\d+)", RegexOption.IGNORE_CASE)
    private val TIME_RE = Regex("^(\\d{1,2}):(\\d{2})")

    private fun extractLeadingInt(raw: String): Int? =
        LEADING_INT_RE.find(raw.trim())?.groupValues?.getOrNull(1)?.toIntOrNull()

    private fun parseTimeMinutes(raw: String): Int? {
        val m = TIME_RE.find(raw.trim()) ?: return null
        val h = m.groupValues[1].toIntOrNull() ?: return null
        val min = m.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || min !in 0..59) return null
        return h * 60 + min
    }

    private fun periodCaption(p: JSONObject): String =
        cleanString(p.optString("short").ifBlank { p.optString("name") })

    private fun periodOrder(p: JSONObject): Int {
        val id = p.optInt("id", Int.MIN_VALUE)
        if (id != Int.MIN_VALUE) return id
        return p.optInt("_oind", 0)
    }

    private fun extractNumericId(raw: String): String {
        val s = raw.trim()
        val match = NUMERIC_ID_RE.matchEntire(s)
        return match?.groupValues?.getOrNull(1) ?: s.replace(Regex("^(Student|Rodic|Ucitel)", RegexOption.IGNORE_CASE), "")
    }

    private fun cleanString(raw: String?): String {
        val s = raw?.trim().orEmpty()
        return if (s == "null" || s == "undefined") "" else s
    }
}
