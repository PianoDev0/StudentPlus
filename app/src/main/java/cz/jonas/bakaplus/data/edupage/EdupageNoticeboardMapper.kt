package cz.jonas.bakaplus.data.edupage

import android.util.Base64
import cz.jonas.bakaplus.data.model.KomensMessage
import cz.jonas.bakaplus.data.model.MessageAttachment
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.time.Instant

/**
 * Pure stateless mapper converting EduPage Timeline + /news/ HTML into clean KomensMessage models.
 */
object EdupageNoticeboardMapper {

    private val NOVINKA_PREFIX_RE = Regex("^Novinka na (webstránke|webové stránce):\\s*", RegexOption.IGNORE_CASE)
    private val NEWS_BLOCK_SPLIT_RE = Regex("data-sgid=\"news_ListItem_1-")
    private val LIST_ITEM_ID_RE = Regex("data-listItemId=\"(\\d+)\"")
    private val HEADING_RE = Regex("news_DFHeading_1[^>]*>([\\s\\S]*?)</h2>", RegexOption.IGNORE_CASE)
    private val TEXT_DIV_START_RE = Regex("<div[^>]*class=\"[^\"]*news_DFText_1[^\"]*\"[^>]*>", RegexOption.IGNORE_CASE)
    private val TAG_RE = Regex("<[^>]+>")
    private val DIV_TAG_RE = Regex("</?div\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val SCRIPT_RE = Regex("<script\\b[\\s\\S]*?</script>", RegexOption.IGNORE_CASE)
    private val STYLE_RE = Regex("<style\\b[\\s\\S]*?</style>", RegexOption.IGNORE_CASE)
    private val PROTO_REL_RE = Regex("\\b(src|href)\\s*=\\s*([\"'])//", RegexOption.IGNORE_CASE)
    private val ROOT_REL_RE = Regex("\\b(src|href)\\s*=\\s*([\"'])/(?!/)", RegexOption.IGNORE_CASE)
    private val ARCHIVE_HREF_RE = Regex("href=\"([^\"]*?/news/\\?eqa=([^\"&]+))\"", RegexOption.IGNORE_CASE)
    private val ARCHIVE_MONTH_RE = Regex("newsarchivef=(\\d{4}-\\d{2})")
    private val IMG_TAG_RE = Regex("<img\\b", RegexOption.IGNORE_CASE)

    data class ParsedNewsPage(
        val byId: Map<String, String>,
        val byTitle: Map<String, String>,
        val archiveUrlsByMonth: Map<String, String>
    )

    fun extractNoticeItems(tablesRoot: JSONObject): List<JSONObject> {
        val timelineTbl = tablesRoot.optJSONObject("Timeline") ?: return emptyList()
        val rawItems = extractTimelineItems(timelineTbl)
        return rawItems.filter { item ->
            val typ = item.optString("typ")
            typ == "news" || typ == "nastenka"
        }
    }

    fun parseNewsPageHtml(html: String?, baseUrl: String): ParsedNewsPage {
        val byId = HashMap<String, String>()
        val byTitle = HashMap<String, String>()
        val archiveUrls = HashMap<String, String>()
        if (html.isNullOrBlank()) return ParsedNewsPage(byId, byTitle, archiveUrls)

        ARCHIVE_HREF_RE.findAll(html).forEach { m ->
            runCatching {
                val decoded = String(
                    Base64.decode(URLDecoder.decode(m.groupValues[2], "UTF-8"), Base64.DEFAULT),
                    Charsets.UTF_8
                )
                val ym = ARCHIVE_MONTH_RE.find(decoded)?.groupValues?.getOrNull(1)
                if (!ym.isNullOrBlank() && !archiveUrls.containsKey(ym)) {
                    val href = m.groupValues[1]
                    archiveUrls[ym] = if (href.startsWith("http")) href else "${baseUrl.trimEnd('/')}$href"
                }
            }
        }

        val blocks = NEWS_BLOCK_SPLIT_RE.split(html)
        for (i in 1 until blocks.size) {
            val block = blocks[i]
            val id = LIST_ITEM_ID_RE.find(block)?.groupValues?.getOrNull(1).orEmpty()
            val rawTitle = HEADING_RE.find(block)?.groupValues?.getOrNull(1).orEmpty()
            val title = decodeEntities(rawTitle.replace(TAG_RE, "")).trim()
            val rawBody = extractNewsBodyHtml(block)
            val cleanHtml = normalizeNewsHtml(rawBody, baseUrl)
            val hasContent = cleanHtml.isNotBlank() && (
                IMG_TAG_RE.containsMatchIn(cleanHtml) ||
                    cleanHtml.replace(TAG_RE, "").replace("&nbsp;", " ").trim().isNotEmpty()
                )
            if (!hasContent) continue
            if (id.isNotBlank()) byId[id] = cleanHtml
            if (title.isNotBlank()) byTitle[title.lowercase()] = cleanHtml
        }
        return ParsedNewsPage(byId, byTitle, archiveUrls)
    }

    fun findMissingArchiveUrls(
        noticeItems: List<JSONObject>,
        parsed: ParsedNewsPage,
        maxUrls: Int = 3
    ): List<String> {
        val urls = LinkedHashSet<String>()
        for (m in noticeItems) {
            val nData = parseJsonField(m.opt("data"))
            val newId = cleanString(nData.optString("newid").ifBlank { m.optString("ineid") })
            val title = cleanString(nData.optString("title").ifBlank { m.optString("title") }).lowercase()
            val hasId = newId.isNotBlank() && parsed.byId.containsKey(newId)
            val hasTitle = title.isNotBlank() && parsed.byTitle.containsKey(title)
            if (!hasId && !hasTitle) {
                val ym = cleanString(m.optString("cas_pridania").ifBlank { m.optString("timestamp") }).take(7)
                val url = parsed.archiveUrlsByMonth[ym]
                if (!url.isNullOrBlank()) urls.add(url)
                if (urls.size >= maxUrls) break
            }
        }
        return urls.toList()
    }

    fun mapNoticeboard(
        noticeItems: List<JSONObject>,
        byId: Map<String, String>,
        byTitle: Map<String, String>
    ): List<KomensMessage> {
        return noticeItems.map { m ->
            val nData = parseJsonField(m.opt("data"))
            val newId = cleanString(nData.optString("newid").ifBlank { m.optString("ineid") })
            val rawTitle = cleanString(
                nData.optString("title")
                    .ifBlank { m.optString("title") }
                    .ifBlank { m.optString("text") }
                    .ifBlank { "Oznámení" }
            )
            val cleanTitle = rawTitle.replace(NOVINKA_PREFIX_RE, "").trim().ifBlank { "Oznámení" }
            val strippedTimelineText = cleanString(m.optString("text")).replace(NOVINKA_PREFIX_RE, "").trim()
            val richHtml = (if (newId.isNotBlank()) byId[newId] else null)
                ?: byTitle[cleanTitle.lowercase()]
                ?: ""
            val fallbackText = cleanString(nData.optString("text").ifBlank { nData.optString("body") }).ifBlank {
                if (strippedTimelineText.isNotBlank() && strippedTimelineText != cleanTitle) {
                    strippedTimelineText
                } else {
                    "$cleanTitle\n\n(Obsah příspěvku už není na školním webu EduPage dostupný — pravděpodobně byl archivován nebo odstraněn.)"
                }
            }
            val date = cleanString(
                m.optString("cas_pridania")
                    .ifBlank { m.optString("timestamp") }
                    .ifBlank { Instant.now().toString() }
            )
            val sender = cleanString(
                m.optString("vlastnik_meno")
                    .ifBlank { m.optString("user_meno") }
                    .ifBlank { "Škola" }
            )
            KomensMessage(
                id = cleanString(m.optString("timelineid").ifBlank { m.optString("ineid") })
                    .ifBlank { "${date}_${cleanTitle.hashCode()}" },
                subject = cleanTitle,
                text = richHtml.ifBlank { decodeEntities(fallbackText).replace("\n", "<br>") },
                date = date,
                sender = sender,
                unread = false,
                canConfirm = false,
                confirmed = false,
                attachments = extractAttachments(m)
            )
        }.sortedByDescending { it.date.orEmpty() }
    }

    private fun extractTimelineItems(tbl: JSONObject): List<JSONObject> {
        val src = tbl.opt("data") ?: tbl.opt("data_rows") ?: tbl
        val out = ArrayList<JSONObject>()
        when (src) {
            is JSONArray -> {
                for (i in 0 until src.length()) {
                    src.optJSONObject(i)?.let { out.add(it) }
                }
            }
            is JSONObject -> {
                val items = src.optJSONArray("items")
                if (items != null) {
                    for (i in 0 until items.length()) {
                        items.optJSONObject(i)?.let { out.add(it) }
                    }
                } else {
                    val keys = src.keys()
                    while (keys.hasNext()) {
                        src.optJSONObject(keys.next())?.let { out.add(it) }
                    }
                }
            }
        }
        return out
    }

    private fun extractNewsBodyHtml(block: String): String {
        val start = TEXT_DIV_START_RE.find(block) ?: return ""
        val idx = start.range.last + 1
        var depth = 1
        var m = DIV_TAG_RE.find(block, idx)
        while (m != null) {
            val tag = m.value
            if (tag.startsWith("</")) {
                depth--
                if (depth == 0) return block.substring(idx, m.range.first).trim()
            } else if (!tag.endsWith("/>")) {
                depth++
            }
            m = DIV_TAG_RE.find(block, m.range.last + 1)
        }
        return ""
    }

    private fun normalizeNewsHtml(rawHtml: String, baseUrl: String): String {
        if (rawHtml.isBlank()) return ""
        val cleanBase = baseUrl.trimEnd('/')
        return rawHtml
            .replace(SCRIPT_RE, "")
            .replace(STYLE_RE, "")
            .replace(PROTO_REL_RE, "$1=$2https://")
            .replace(ROOT_REL_RE, "$1=$2$cleanBase/")
            .trim()
    }

    private fun extractAttachments(msg: JSONObject): List<MessageAttachment> {
        val data = parseJsonField(msg.opt("data"))
        val atts = data.opt("attachements") ?: data.opt("attachments") ?: return emptyList()
        val out = ArrayList<MessageAttachment>()
        when (atts) {
            is JSONArray -> {
                for (i in 0 until atts.length()) {
                    val a = atts.optJSONObject(i) ?: continue
                    val rawId = cleanString(a.optString("src").ifBlank { a.optString("url") }).ifBlank { i.toString() }
                    val name = cleanString(a.optString("name").ifBlank { a.optString("title") }).ifBlank { "Příloha ${i + 1}" }
                    out.add(MessageAttachment(id = encodeBase64Url(rawId), name = name))
                }
            }
            is JSONObject -> {
                val keys = atts.keys()
                while (keys.hasNext()) {
                    val pathKey = keys.next()
                    val v = atts.opt(pathKey)
                    val name = when (v) {
                        is String -> cleanString(v)
                        is JSONObject -> cleanString(v.optString("name"))
                        else -> ""
                    }.ifBlank { pathKey.substringAfterLast('/') }.ifBlank { "Příloha" }
                    out.add(MessageAttachment(id = encodeBase64Url(pathKey), name = name))
                }
            }
        }
        return out
    }

    private fun encodeBase64Url(raw: String): String =
        Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private fun parseJsonField(raw: Any?): JSONObject = when (raw) {
        is JSONObject -> raw
        is String -> if (raw.trim().startsWith("{")) runCatching { JSONObject(raw) }.getOrDefault(JSONObject()) else JSONObject()
        else -> JSONObject()
    }

    private fun decodeEntities(s: String): String = s
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")

    private fun cleanString(raw: String?): String {
        val s = raw?.trim().orEmpty()
        return if (s == "null" || s == "undefined") "" else s
    }
}
