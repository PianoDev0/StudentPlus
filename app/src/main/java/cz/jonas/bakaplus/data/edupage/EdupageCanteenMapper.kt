package cz.jonas.bakaplus.data.edupage

import cz.jonas.bakaplus.data.model.StravaDayGroup
import cz.jonas.bakaplus.data.model.StravaMealItem
import cz.jonas.bakaplus.data.model.StravaParsedData
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure stateless parser for EduPage /menu/ canteen pages -> clean StravaParsedData models.
 */
object EdupageCanteenMapper {

    private val STR_USER_RE = Regex("""var\s+stravnikUser\s*=\s*["']([^"']+)["']""")
    private val STR_ID_RE = Regex("""stravnikid\s*:\s*['"]?(\d+)['"]?""")
    private val ALLERGEN_LINE_RE = Regex("""^\s*(\d+)\.\s*(.+)$""")
    private val DATE_KEY_RE = Regex("""^\d{4}-\d{2}-\d{2}$""")
    private val DIGITS_RE = Regex("""\d+""")
    private val SOUP_RE = Regex("poliev|polév", RegexOption.IGNORE_CASE)
    private val MENU_PREFIX_RE = Regex("^Menu\\s*", RegexOption.IGNORE_CASE)
    private val JID_LABELS = mapOf("1" to "Snídaně", "2" to "Oběd", "3" to "Svačina", "4" to "Večeře")
    private val DAY_FORMAT = DateTimeFormatter.ofPattern("EEEE d. M.", Locale.forLanguageTag("cs-CZ"))

    fun parseCanteenHtmlWeeks(htmlList: List<String>, fallbackSubdomain: String): StravaParsedData {
        val mergedDays = LinkedHashMap<String, JSONObject>()
        var primaryData: JSONObject? = null
        var subdomain = fallbackSubdomain
        var stravnikUser = ""
        var stravnikId = ""

        for (html in htmlList) {
            if (html.isBlank()) continue
            val parsed = extractJsonObjectAfter(html, "edupageData") ?: continue
            val sub = parsed.keys().asSequence().firstOrNull() ?: continue
            val subData = parsed.optJSONObject(sub) ?: continue
            if (primaryData == null) {
                primaryData = subData
                subdomain = sub
            }
            if (stravnikUser.isBlank()) stravnikUser = STR_USER_RE.find(html)?.groupValues?.getOrNull(1).orEmpty()
            if (stravnikId.isBlank()) stravnikId = STR_ID_RE.find(html)?.groupValues?.getOrNull(1).orEmpty()
            val listok = subData.optJSONObject("novyListok") ?: continue
            val keys = listok.keys()
            while (keys.hasNext()) {
                val dk = keys.next()
                if (DATE_KEY_RE.matches(dk)) {
                    listok.optJSONObject(dk)?.let { mergedDays[dk] = it }
                }
            }
        }

        val sortedDates = mergedDays.keys.sorted()
        if (primaryData == null || sortedDates.isEmpty()) {
            return StravaParsedData(
                source = "edupage",
                linked = false,
                available = false,
                credit = 0.0,
                hasKonto = false,
                days = emptyList()
            )
        }

        val alergenMap = HashMap<String, String>()
        val rawAlergeny = primaryData.optJSONArray("alergeny")?.optJSONObject(0)?.optString("hodnota").orEmpty()
        rawAlergeny.split(Regex("\\r?\\n")).forEach { line ->
            ALLERGEN_LINE_RE.matchEntire(line)?.let { m ->
                alergenMap[m.groupValues[1]] = m.groupValues[2].trim()
            }
        }

        val nowMs = System.currentTimeMillis()
        val days = ArrayList<StravaDayGroup>()

        for (mysqlDate in sortedDates) {
            val parts = mysqlDate.split("-")
            val datum = "${parts[2]}.${parts[1]}.${parts[0]}"
            val jidsObj = mergedDays[mysqlDate] ?: continue
            val meals = ArrayList<StravaMealItem>()
            val sortedJids = jidsObj.keys().asSequence().filter { it.all(Char::isDigit) }.sortedBy { it.toInt() }.toList()

            for (jid in sortedJids) {
                val entry = jidsObj.optJSONObject(jid) ?: continue
                val jidLabel = JID_LABELS[jid] ?: "Chod $jid"
                val evidencia = entry.optJSONObject("evidencia") ?: JSONObject()
                val stav = evidencia.optString("stav").trim()
                val obj = evidencia.optString("obj").trim()
                val isPickedUp = stav == "V"
                val isCancelled = stav.endsWith("X") || stav == "N"
                val isOrdered = obj.isNotBlank() && !isCancelled && stav in setOf("O", "V", "P", "A", "")

                val prihlasDeadline = parseDeadlineMs(entry.optString("prihlas_do"))
                val odhlasDeadline = parseDeadlineMs(entry.optString("odhlas_do"))
                val zmenDeadline = parseDeadlineMs(entry.optString("zmen_do"))

                val choosable = entry.optBoolean("isChoosable", true)
                val canOrder = !isPickedUp && choosable && (prihlasDeadline == null || nowMs < prihlasDeadline)
                val canCancelOrChange = !isPickedUp && choosable && (odhlasDeadline == null || nowMs < odhlasDeadline)
                val switchDeadline = zmenDeadline ?: prihlasDeadline
                val canSwitch = !isPickedUp && choosable && (switchDeadline == null || nowMs < switchDeadline)

                val visibleSet = entry.optJSONObject("visibleMenus")
                val menuEntries = ArrayList<Pair<String, JSONObject>>()
                val menusObj = entry.optJSONObject("menus")
                if (menusObj != null) {
                    val keys = menusObj.keys()
                    while (keys.hasNext()) {
                        val mk = keys.next()
                        val mv = menusObj.optJSONObject(mk) ?: continue
                        if (visibleSet == null || visibleSet.optBoolean(mk, false)) {
                            menuEntries.add(mk to mv)
                        }
                    }
                }
                if (menuEntries.isEmpty() && ((entry.optJSONArray("rows")?.length() ?: 0) > 0 || entry.optString("nazov").isNotBlank())) {
                    menuEntries.add(
                        "1" to JSONObject()
                            .put("skratkaMenu", "A")
                            .put("nazovMenu", "Menu A")
                            .put("rows", entry.optJSONArray("rows"))
                            .put("nazov", entry.optString("nazov"))
                            .put("alergenyStr", entry.optString("alergenyStr"))
                    )
                }

                val vydajOd = entry.optString("vydaj_od").trim()
                val vydajDo = entry.optString("vydaj_do").trim()
                val vydajStr = if (vydajOd.isNotBlank() && vydajDo.isNotBlank()) "Výdej $vydajOd–$vydajDo" else ""

                for ((mKey, menuObj) in menuEntries) {
                    val menuLetter = menuObj.optString("skratkaMenu").trim()
                        .ifBlank { menuObj.optString("nazovMenu").replace(MENU_PREFIX_RE, "").trim() }
                        .ifBlank { (('A'.code) + (mKey.toIntOrNull() ?: 1) - 1).toChar().toString() }

                    val courseNames = ArrayList<String>()
                    val rows = menuObj.optJSONArray("rows")
                    if (rows != null && rows.length() > 0) {
                        for (r in 0 until rows.length()) {
                            val n = rows.optJSONObject(r)?.optString("nazov")?.trim().orEmpty()
                            if (n.isNotBlank()) courseNames.add(n)
                        }
                    } else {
                        menuObj.optString("nazov").split(Regex("\\r?\\n")).forEach { line ->
                            val n = line.trim()
                            if (n.isNotBlank()) courseNames.add(n)
                        }
                    }
                    if (courseNames.isEmpty() && !entry.optBoolean("isCooking", false)) continue

                    var nazev = courseNames.firstOrNull()
                        ?: if (menuEntries.size > 1) "Menu $menuLetter · jídelníček nezveřejněn" else "Jídelníček zatím nebyl zveřejněn"
                    val subParts = ArrayList<String>()
                    if (courseNames.size >= 2 && SOUP_RE.containsMatchIn(courseNames[0])) {
                        nazev = courseNames[1]
                        subParts.add(courseNames[0])
                        subParts.addAll(courseNames.drop(2))
                    } else if (courseNames.size > 1) {
                        subParts.addAll(courseNames.drop(1))
                    }
                    if (vydajStr.isNotBlank()) subParts.add(vydajStr)

                    val rawAlg = menuObj.optString("alergenyStr").ifBlank { entry.optString("alergenyStr") }
                    val seenAlg = LinkedHashSet<String>()
                    DIGITS_RE.findAll(rawAlg).forEach { seenAlg.add(it.value) }
                    val algDetails = seenAlg.map { code -> code to alergenMap[code].orEmpty() }

                    val isThisOrdered = isOrdered && (obj.isBlank() || obj.equals(menuLetter, ignoreCase = true))
                    val allowOrderFlag = if (isOrdered) canSwitch else canOrder
                    val metaJson = JSONObject()
                        .put("mysqlDate", mysqlDate)
                        .put("jid", jid)
                        .put("menuLetter", menuLetter)
                        .put("stav", stav)
                        .put("obj", obj)
                        .put("edupage", subdomain)
                        .put("stravnikUser", stravnikUser)
                        .apply { if (stravnikId.isNotBlank()) put("stravnikid", stravnikId) }
                        .toString()

                    meals.add(
                        StravaMealItem(
                            veta = "$mysqlDate:$jid:$menuLetter",
                            datum = datum,
                            kind = if (menuEntries.size > 1) "$jidLabel · Menu $menuLetter" else jidLabel,
                            name = nazev,
                            description = subParts.joinToString(" • "),
                            allergens = seenAlg.joinToString(", "),
                            allergenDetails = algDetails,
                            price = 0.0,
                            orderedCount = if (isThisOrdered) 1 else 0,
                            nelzeObj = if (allowOrderFlag) "" else "I",
                            nelzeZm = if (canCancelOrChange) "" else "I",
                            edupageMetaJson = metaJson,
                            edupageStav = stav,
                            isEdupage = true
                        )
                    )
                }
            }

            if (meals.isNotEmpty()) {
                val displayTitle = runCatching {
                    LocalDate.parse(mysqlDate).format(DAY_FORMAT).replaceFirstChar { it.uppercase() }
                }.getOrDefault(datum)
                days.add(StravaDayGroup(datum = datum, displayTitle = displayTitle, meals = meals))
            }
        }

        return StravaParsedData(
            source = "edupage",
            linked = false,
            available = days.isNotEmpty(),
            credit = 0.0,
            canteenName = "EduPage jídelna",
            hasKonto = false,
            days = days
        )
    }

    fun nextMondayIso(today: LocalDate = LocalDate.now()): String =
        today.with(DayOfWeek.MONDAY).plusWeeks(1).toString()

    private fun extractJsonObjectAfter(html: String, marker: String): JSONObject? {
        val idx = html.indexOf(marker)
        if (idx < 0) return null
        val start = html.indexOf('{', idx)
        if (start < 0) return null
        var depth = 0
        var inStr = false
        var escape = false
        for (i in start until html.length) {
            val c = html[i]
            if (escape) {
                escape = false
                continue
            }
            if (c == '\\' && inStr) {
                escape = true
                continue
            }
            if (c == '"') {
                inStr = !inStr
                continue
            }
            if (inStr) continue
            if (c == '{') depth++
            else if (c == '}') {
                depth--
                if (depth == 0) {
                    return runCatching { JSONObject(html.substring(start, i + 1)) }.getOrNull()
                }
            }
        }
        return null
    }

    private fun parseDeadlineMs(raw: String): Long? {
        val s = raw.trim()
        if (s.isEmpty() || s == "null") return null
        return runCatching { Instant.parse(s.replace(" ", "T") + "Z").toEpochMilli() }.getOrNull()
    }
}
