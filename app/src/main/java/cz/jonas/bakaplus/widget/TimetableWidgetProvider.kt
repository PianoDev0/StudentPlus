package cz.jonas.bakaplus.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import cz.jonas.bakaplus.R
import cz.jonas.bakaplus.notifications.LessonAlarmScheduler
import cz.jonas.bakaplus.ui.MainActivity
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

class TimetableWidgetProvider : AppWidgetProvider() {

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
        @Suppress("DEPRECATION")
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_list)
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        when (intent.action) {
            ACTION_PREV_DAY -> {
                val currentIdx = getEffectiveDayIndex(prefs)
                prefs.edit()
                    .putInt(KEY_DAY_INDEX, (currentIdx - 1).coerceAtLeast(0))
                    .putString(KEY_DAY_INDEX_FOR_DATE, todayIso())
                    .apply()
                updateAllWidgets(context)
            }
            ACTION_NEXT_DAY -> {
                val totalDays = getTotalDaysCount(prefs)
                val currentIdx = getEffectiveDayIndex(prefs)
                prefs.edit()
                    .putInt(KEY_DAY_INDEX, (currentIdx + 1).coerceAtMost((totalDays - 1).coerceAtLeast(0)))
                    .putString(KEY_DAY_INDEX_FOR_DATE, todayIso())
                    .apply()
                updateAllWidgets(context)
            }
            ACTION_TODAY -> {
                prefs.edit()
                    .remove(KEY_DAY_INDEX)
                    .remove(KEY_DAY_INDEX_FOR_DATE)
                    .apply()
                updateAllWidgets(context)
            }
            AppWidgetManager.ACTION_APPWIDGET_UPDATE -> {
                updateAllWidgets(context)
            }
        }
    }

    companion object {
        const val PREFS_NAME = "BakaPlusWidgetPrefs"
        const val KEY_TIMETABLE_DATA = "timetable_data"
        const val KEY_DAY_INDEX = "selected_day_index"
        const val KEY_DAY_INDEX_FOR_DATE = "selected_day_index_date"

        const val ACTION_PREV_DAY = "cz.jonas.bakaplus.WIDGET_PREV_DAY"
        const val ACTION_NEXT_DAY = "cz.jonas.bakaplus.WIDGET_NEXT_DAY"
        const val ACTION_TODAY = "cz.jonas.bakaplus.WIDGET_TODAY"

        private fun todayIso(): String {
            val cal = Calendar.getInstance()
            return String.format(
                Locale.US,
                "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        // Persist manual prev/next navigation only for the current calendar day so the widget auto-advances on a new day.
        fun getEffectiveDayIndex(prefs: SharedPreferences): Int {
            val totalDays = getTotalDaysCount(prefs)
            val defaultIdx = getDefaultDayIndex(prefs)
            val savedDate = prefs.getString(KEY_DAY_INDEX_FOR_DATE, null)
            val rawIdx = if (savedDate == todayIso() && prefs.contains(KEY_DAY_INDEX)) {
                prefs.getInt(KEY_DAY_INDEX, defaultIdx)
            } else {
                defaultIdx
            }
            return rawIdx.coerceIn(0, (totalDays - 1).coerceAtLeast(0))
        }

        fun syncTimetableData(context: Context, widgetJson: String) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val editor = prefs.edit().putString(KEY_TIMETABLE_DATA, widgetJson)
            if (prefs.getString(KEY_DAY_INDEX_FOR_DATE, null) != todayIso()) {
                editor.remove(KEY_DAY_INDEX).remove(KEY_DAY_INDEX_FOR_DATE)
            }
            editor.apply()
            updateAllWidgets(context)
            LessonAlarmScheduler.scheduleAlarms(context, widgetJson)
        }

        fun getTotalDaysCount(prefs: SharedPreferences): Int {
            val rawData = prefs.getString(KEY_TIMETABLE_DATA, null) ?: return 5
            return runCatching {
                JSONObject(rawData).optJSONArray("days")?.length() ?: 5
            }.getOrDefault(5)
        }

        fun getDefaultDayIndex(prefs: SharedPreferences? = null): Int {
            val rawData = prefs?.getString(KEY_TIMETABLE_DATA, null)
            val cal = Calendar.getInstance()
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
            val hourOfDay = cal.get(Calendar.HOUR_OF_DAY)

            val targetCal = Calendar.getInstance()
            if (hourOfDay >= 16) {
                targetCal.add(Calendar.DAY_OF_YEAR, 1)
            }
            while (
                targetCal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                targetCal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
            ) {
                targetCal.add(Calendar.DAY_OF_YEAR, 1)
            }

            val targetDateStr = String.format(
                Locale.US,
                "%04d-%02d-%02d",
                targetCal.get(Calendar.YEAR),
                targetCal.get(Calendar.MONTH) + 1,
                targetCal.get(Calendar.DAY_OF_MONTH)
            )

            if (rawData != null) {
                val foundIdx = runCatching {
                    val days = JSONObject(rawData).optJSONArray("days")
                    if (days != null && days.length() > 0) {
                        var firstUpcomingIdx = -1
                        var lastDatedIdx = -1
                        for (i in 0 until days.length()) {
                            val dStr = days.getJSONObject(i).optString("date", "").take(10)
                            if (dStr.length == 10) {
                                lastDatedIdx = i
                                if (dStr == targetDateStr) return@runCatching i
                                if (firstUpcomingIdx == -1 && dStr > targetDateStr) {
                                    firstUpcomingIdx = i
                                }
                            }
                        }
                        if (firstUpcomingIdx != -1) return@runCatching firstUpcomingIdx
                        if (lastDatedIdx != -1) return@runCatching lastDatedIdx
                    }
                    -1
                }.getOrDefault(-1)
                if (foundIdx >= 0) return foundIdx
            }

            return when (dayOfWeek) {
                Calendar.MONDAY -> if (hourOfDay >= 16) 1 else 0
                Calendar.TUESDAY -> if (hourOfDay >= 16) 2 else 1
                Calendar.WEDNESDAY -> if (hourOfDay >= 16) 3 else 2
                Calendar.THURSDAY -> if (hourOfDay >= 16) 4 else 3
                Calendar.FRIDAY -> if (hourOfDay >= 16) 0 else 4
                else -> 0
            }
        }

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, TimetableWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            for (appWidgetId in appWidgetIds) {
                updateWidget(context, appWidgetManager, appWidgetId)
            }
            @Suppress("DEPRECATION")
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_list)
        }

        private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_timetable)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val rawData = prefs.getString(KEY_TIMETABLE_DATA, null)
            val totalDays = getTotalDaysCount(prefs)
            val defaultIdx = getDefaultDayIndex(prefs)
            val dayIndex = getEffectiveDayIndex(prefs).coerceIn(0, (totalDays - 1).coerceAtLeast(0))
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 240)
            val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("targetTab", "dashboard")
            }
            val launchPi = PendingIntent.getActivity(
                context, 0, launchIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_empty, launchPi)

            views.setOnClickPendingIntent(
                R.id.btn_widget_prev,
                PendingIntent.getBroadcast(
                    context, 1,
                    Intent(context, TimetableWidgetProvider::class.java).apply { action = ACTION_PREV_DAY },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_widget_next,
                PendingIntent.getBroadcast(
                    context, 2,
                    Intent(context, TimetableWidgetProvider::class.java).apply { action = ACTION_NEXT_DAY },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            // Tapping the day title jumps back to today when browsing another day, or opens the app when already on today.
            views.setOnClickPendingIntent(
                R.id.btn_widget_today,
                if (dayIndex != defaultIdx) {
                    PendingIntent.getBroadcast(
                        context, 3,
                        Intent(context, TimetableWidgetProvider::class.java).apply { action = ACTION_TODAY },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                } else {
                    launchPi
                }
            )
            views.setTextViewText(
                R.id.text_widget_hint,
                if (dayIndex != defaultIdx) "Klepni pro dnes" else "Rozvrh"
            )
            views.setViewVisibility(R.id.text_widget_hint, if (minHeightDp < 90) View.GONE else View.VISIBLE)

            val dayNames = arrayOf("Pondělí", "Úterý", "Středa", "Čtvrtek", "Pátek")
            var currentDayTitle = dayNames[dayIndex % 5]
            var emptyReason = "Žádná výuka"
            var emptySubtitle = "Dnes máš volno nebo prázdniny."

            if (rawData != null) {
                runCatching {
                    val days = JSONObject(rawData).optJSONArray("days")
                    if (days != null && dayIndex < days.length()) {
                        val dayObj = days.getJSONObject(dayIndex)
                        val name = dayObj.optString("dayName", dayNames[dayIndex % 5])
                        val dayNum = dayObj.optString("dayNumber", "")
                        val monthNum = dayObj.optString("date", "").take(10)
                            .split("-").getOrNull(1)?.toIntOrNull()?.toString().orEmpty()
                        val displayDay = if (minWidthDp < 200) shortenDayName(name) else name
                        currentDayTitle = when {
                            dayNum.isNotEmpty() && dayNum != "null" && minWidthDp >= 200 && monthNum.isNotEmpty() ->
                                "$displayDay $dayNum.\u00A0$monthNum."
                            dayNum.isNotEmpty() && dayNum != "null" -> "$displayDay $dayNum."
                            else -> displayDay
                        }

                        val isHoliday = dayObj.optBoolean("isHoliday", false)
                        val desc = dayObj.optString("description", "")
                        val hours = dayObj.optJSONArray("hours")
                        val hasLessons = hours != null && hours.length() > 0 && !isHoliday
                        if (isHoliday || !hasLessons) {
                            val rawReason = desc.ifEmpty { "Bez výuky" }
                            // Keep parenthesized groups together so wrapping doesn't split them mid-phrase.
                            emptyReason = Regex("\\([^)]*\\)").replace(rawReason) { m ->
                                m.value.replace(' ', '\u00A0')
                            }
                            emptySubtitle = "Na tento den není naplánována žádná výuka."
                        }
                    }
                }
            } else {
                emptyReason = "Zatím žádná data"
                emptySubtitle = "Otevři aplikaci Student+ k načtení rozvrhu."
            }

            views.setTextViewText(R.id.text_widget_day, currentDayTitle)

            val serviceIntent = Intent(context, TimetableWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            @Suppress("DEPRECATION")
            views.setRemoteAdapter(R.id.widget_list, serviceIntent)

            val itemClickPi = PendingIntent.getActivity(
                context, 10,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_list, itemClickPi)

            views.setTextViewText(R.id.text_widget_empty_title, emptyReason)
            views.setTextViewText(R.id.text_widget_empty_subtitle, emptySubtitle)
            views.setEmptyView(R.id.widget_list, R.id.widget_empty)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun shortenDayName(name: String): String = when (name.trim().lowercase(Locale.ROOT)) {
            "pondělí" -> "Po"
            "úterý" -> "Út"
            "středa" -> "St"
            "čtvrtek" -> "Čt"
            "pátek" -> "Pá"
            "sobota" -> "So"
            "neděle" -> "Ne"
            else -> name.take(2)
        }
    }
}
