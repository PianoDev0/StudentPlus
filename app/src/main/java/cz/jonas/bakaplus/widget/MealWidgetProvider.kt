package cz.jonas.bakaplus.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import cz.jonas.bakaplus.R
import cz.jonas.bakaplus.data.model.StravaParsedData
import cz.jonas.bakaplus.ui.MainActivity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class MealWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateWidget(context, appWidgetManager, appWidgetId)
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences(TimetableWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        when (intent.action) {
            ACTION_PREV_DAY -> {
                val cur = prefs.getInt(KEY_DAY_OFFSET, 0)
                prefs.edit().putInt(KEY_DAY_OFFSET, (cur - 1).coerceAtLeast(0)).apply()
                updateAllWidgets(context)
            }
            ACTION_NEXT_DAY -> {
                val total = getDaysCount(prefs)
                val cur = prefs.getInt(KEY_DAY_OFFSET, 0)
                val maxIdx = (total - 1).coerceAtLeast(0)
                prefs.edit().putInt(KEY_DAY_OFFSET, (cur + 1).coerceAtMost(maxIdx)).apply()
                updateAllWidgets(context)
            }
            ACTION_TODAY -> {
                prefs.edit().putInt(KEY_DAY_OFFSET, 0).apply()
                updateAllWidgets(context)
            }
            AppWidgetManager.ACTION_APPWIDGET_UPDATE -> {
                updateAllWidgets(context)
            }
        }
    }

    companion object {
        const val KEY_MEAL_DATA = "meal_data"
        const val KEY_DAY_OFFSET = "meal_day_offset"

        const val ACTION_PREV_DAY = "cz.jonas.bakaplus.MEAL_WIDGET_PREV_DAY"
        const val ACTION_NEXT_DAY = "cz.jonas.bakaplus.MEAL_WIDGET_NEXT_DAY"
        const val ACTION_TODAY = "cz.jonas.bakaplus.MEAL_WIDGET_TODAY"

        private val ORDERED_TEXT_COLOR = Color.parseColor("#34D399")
        private val UNORDERED_TEXT_COLOR = Color.parseColor("#CCFFFFFF")

        fun hasPinnedWidget(context: Context): Boolean {
            val mgr = AppWidgetManager.getInstance(context)
            return mgr.getAppWidgetIds(ComponentName(context, MealWidgetProvider::class.java)).isNotEmpty()
        }

        fun syncMealData(context: Context, data: StravaParsedData?) {
            val prefs = context.getSharedPreferences(TimetableWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
            if (data == null || !data.linked) {
                prefs.edit().remove(KEY_MEAL_DATA).putInt(KEY_DAY_OFFSET, 0).apply()
                updateAllWidgets(context)
                return
            }
            val daysArr = JSONArray()
            for (d in data.days) {
                val mealsArr = JSONArray()
                for (m in d.meals) {
                    mealsArr.put(
                        JSONObject().apply {
                            put("kind", m.kind)
                            put("name", m.name)
                            put("description", m.description)
                            put("orderedCount", m.orderedCount)
                        }
                    )
                }
                daysArr.put(
                    JSONObject().apply {
                        put("date", d.datum)
                        put("meals", mealsArr)
                    }
                )
            }
            val payload = JSONObject().apply {
                put("hasKonto", data.hasKonto)
                put("credit", data.credit)
                put("days", daysArr)
            }
            prefs.edit().putString(KEY_MEAL_DATA, payload.toString()).apply()
            updateAllWidgets(context)
        }

        fun clearMealData(context: Context) {
            val prefs = context.getSharedPreferences(TimetableWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().remove(KEY_MEAL_DATA).putInt(KEY_DAY_OFFSET, 0).apply()
            updateAllWidgets(context)
        }

        private fun parseMealDate(raw: String): LocalDate? {
            val s = raw.trim()
            if (s.isEmpty()) return null
            if (s.length >= 10 && s[4] == '-' && s[7] == '-') {
                runCatching { return LocalDate.parse(s.take(10)) }
            }
            val compact = s.replace(" ", "")
            val parts = compact.split(".")
            if (parts.size >= 3) {
                val d = parts[0].toIntOrNull()
                val m = parts[1].toIntOrNull()
                val y = parts[2].take(4).toIntOrNull()
                if (d != null && m != null && y != null) {
                    runCatching { return LocalDate.of(y, m, d) }
                }
            }
            return null
        }

        private fun getDaysCount(prefs: SharedPreferences): Int {
            val raw = prefs.getString(KEY_MEAL_DATA, null) ?: return 0
            return runCatching {
                val today = LocalDate.now()
                val arr = JSONObject(raw).optJSONArray("days") ?: return 0
                var count = 0
                for (i in 0 until arr.length()) {
                    val date = parseMealDate(arr.getJSONObject(i).optString("date", "")) ?: continue
                    if (!date.isBefore(today)) count++
                }
                count
            }.getOrDefault(0)
        }

        // Remove parenthesized ingredient/allergen details before splitting on commas so "(paprika, cibule)" never splits mid-phrase.
        private fun cleanShortMealTitle(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            val withoutParens = trimmed
                .replace(Regex("\\s*\\([^)]*\\)"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
            val cleaned = withoutParens
                .split(",", ";")
                .firstOrNull { it.isNotBlank() }
                ?.trim()
                .orEmpty()
                .ifBlank { withoutParens.ifBlank { trimmed } }
            return cleaned.substringBefore(" (").trim().ifBlank { cleaned }
        }

        fun updateAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, MealWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, mgr, id)
            }
        }

        private fun updateWidget(context: Context, mgr: AppWidgetManager, appWidgetId: Int) {
            val options = mgr.getAppWidgetOptions(appWidgetId)
            val minWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 140)
            val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 60)
            val isExpanded = minWidthDp >= 200 && minHeightDp >= 90

            val views = RemoteViews(
                context.packageName,
                if (isExpanded) R.layout.widget_meal else R.layout.widget_meal_compact
            )

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("targetTab", "strava")
            }
            val launchPi = PendingIntent.getActivity(
                context,
                100,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.meal_widget_root, launchPi)

            val prefs = context.getSharedPreferences(TimetableWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_MEAL_DATA, null)
            val dayOffset = prefs.getInt(KEY_DAY_OFFSET, 0).coerceAtLeast(0)

            var dayLabel = "Dnes"
            var isOrdered = false
            var primaryShort = "Jídelna"
            var primaryFull = "Otevři aplikaci pro načtení jídelníčku."
            var extraText = ""
            var footerText = "Klepni pro jídelníček"

            if (raw != null) {
                runCatching {
                    val root = JSONObject(raw)
                    val hasKonto = root.optBoolean("hasKonto", false)
                    val credit = root.optDouble("credit", 0.0)
                    val arr = root.optJSONArray("days")
                    val today = LocalDate.now()
                    val upcoming = mutableListOf<Pair<LocalDate, JSONObject>>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            val date = parseMealDate(obj.optString("date", "")) ?: continue
                            if (!date.isBefore(today)) upcoming.add(date to obj)
                        }
                    }
                    upcoming.sortBy { it.first }
                    val picked = upcoming.getOrNull(dayOffset.coerceAtMost((upcoming.size - 1).coerceAtLeast(0)))
                    if (picked != null) {
                        val (date, obj) = picked
                        dayLabel = when (date) {
                            today -> "Dnes"
                            today.plusDays(1) -> "Zítra"
                            else -> "${date.dayOfMonth}.\u00A0${date.monthValue}."
                        }
                        val mealsArr = obj.optJSONArray("meals")
                        val ordered = mutableListOf<JSONObject>()
                        var fallback: JSONObject? = null
                        if (mealsArr != null) {
                            for (i in 0 until mealsArr.length()) {
                                val m = mealsArr.getJSONObject(i)
                                val kind = m.optString("kind", "").lowercase()
                                if (m.optInt("orderedCount", 0) > 0) ordered.add(m)
                                if (fallback == null && !kind.contains("polévk")) fallback = m
                            }
                            if (fallback == null && mealsArr.length() > 0) fallback = mealsArr.getJSONObject(0)
                        }
                        val primary = ordered.firstOrNull { !it.optString("kind", "").lowercase().contains("polévk") }
                            ?: ordered.firstOrNull()
                        if (primary != null) {
                            isOrdered = true
                            val rawDesc = primary.optString("description", "").ifBlank { primary.optString("name", "Objednáno") }
                            primaryFull = rawDesc
                            primaryShort = cleanShortMealTitle(rawDesc).ifBlank { "Objednáno" }
                            val extra = ordered.firstOrNull { it != primary }
                            if (extra != null) {
                                val extraDesc = extra.optString("description", "").ifBlank { extra.optString("name", "") }
                                if (extraDesc.isNotBlank()) extraText = "+ $extraDesc"
                            }
                        } else if (fallback != null) {
                            isOrdered = false
                            val rawDesc = fallback.optString("description", "").ifBlank { fallback.optString("name", "") }
                            primaryShort = "Neobj."
                            primaryFull = if (rawDesc.isNotBlank()) rawDesc else "Nic neobjednáno"
                        } else {
                            isOrdered = false
                            primaryShort = "Bez jídla"
                            primaryFull = "Pro tento den není jídelníček."
                        }
                        footerText = if (hasKonto) "Kredit: ${Math.round(credit)} Kč" else "Klepni pro jídelníček"
                    } else {
                        primaryShort = "Bez dat"
                        primaryFull = "Žádné nadcházející dny v jídelníčku."
                    }
                }
            } else {
                primaryShort = "Jídelna"
                primaryFull = "Otevři aplikaci pro načtení jídelníčku."
            }

            if (isExpanded) {
                views.setTextViewText(R.id.text_meal_day, "Jídelna · $dayLabel")
                views.setTextViewText(R.id.text_meal_status, if (isOrdered) "Objednáno" else "Neobjednáno")
                views.setTextColor(R.id.text_meal_status, if (isOrdered) ORDERED_TEXT_COLOR else UNORDERED_TEXT_COLOR)
                views.setInt(
                    R.id.text_meal_status,
                    "setBackgroundResource",
                    if (isOrdered) R.drawable.widget_pill_ordered else R.drawable.widget_pill_unordered
                )
                views.setTextViewText(R.id.text_meal_title, primaryFull)
                views.setTextViewText(R.id.text_meal_extra, extraText)
                views.setViewVisibility(R.id.text_meal_extra, if (extraText.isNotBlank()) View.VISIBLE else View.GONE)
                views.setTextViewText(R.id.text_meal_footer, footerText)
                views.setOnClickPendingIntent(R.id.meal_body, launchPi)
                views.setOnClickPendingIntent(
                    R.id.btn_meal_today,
                    if (dayOffset > 0) {
                        PendingIntent.getBroadcast(
                            context, 103,
                            Intent(context, MealWidgetProvider::class.java).apply { action = ACTION_TODAY },
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                    } else {
                        launchPi
                    }
                )
                views.setOnClickPendingIntent(
                    R.id.btn_meal_prev,
                    PendingIntent.getBroadcast(
                        context, 101,
                        Intent(context, MealWidgetProvider::class.java).apply { action = ACTION_PREV_DAY },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
                views.setOnClickPendingIntent(
                    R.id.btn_meal_next,
                    PendingIntent.getBroadcast(
                        context, 102,
                        Intent(context, MealWidgetProvider::class.java).apply { action = ACTION_NEXT_DAY },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            } else {
                val showLongStatus = minWidthDp >= 165
                views.setTextViewText(R.id.text_meal_day, dayLabel)
                views.setTextViewText(
                    R.id.text_meal_status,
                    when {
                        isOrdered && showLongStatus -> "Objednáno"
                        isOrdered -> "Obj."
                        showLongStatus -> "Neobjednáno"
                        else -> "Neobj."
                    }
                )
                views.setTextColor(R.id.text_meal_status, if (isOrdered) ORDERED_TEXT_COLOR else UNORDERED_TEXT_COLOR)
                views.setInt(
                    R.id.text_meal_status,
                    "setBackgroundResource",
                    if (isOrdered) R.drawable.widget_pill_ordered else R.drawable.widget_pill_unordered
                )
                views.setTextViewText(R.id.text_meal_title, primaryShort)
            }

            mgr.updateAppWidget(appWidgetId, views)
        }
    }
}
