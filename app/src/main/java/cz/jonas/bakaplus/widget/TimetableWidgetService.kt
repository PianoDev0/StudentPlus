package cz.jonas.bakaplus.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import cz.jonas.bakaplus.R
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

class TimetableWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        return TimetableRemoteViewsFactory(applicationContext, widgetId)
    }
}

private class TimetableRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int
) : RemoteViewsService.RemoteViewsFactory {

    private companion object {
        // Use stacked compact rows when narrower than ~3 columns so subject names are never squeezed to 0dp (e.g. 2x2 / 1:1).
        const val COMPACT_WIDTH_DP = 220
    }

    private data class Lesson(
        val hour: String,
        val beginTime: String,
        val endTime: String,
        val subject: String,
        val subjectName: String,
        val room: String,
        val teacher: String,
        val isCanceled: Boolean,
        val isChanged: Boolean,
        val changeDesc: String,
        val isCurrent: Boolean,
        val isRecorded: Boolean,
        val theme: String
    )

    private val lessons = ArrayList<Lesson>()

    override fun onCreate() = loadData()
    override fun onDataSetChanged() = loadData()
    override fun onDestroy() = lessons.clear()
    override fun getCount(): Int = lessons.size
    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 2
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true

    private fun loadData() {
        lessons.clear()
        val prefs = context.getSharedPreferences(TimetableWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val rawData = prefs.getString(TimetableWidgetProvider.KEY_TIMETABLE_DATA, null) ?: return
        val totalDays = TimetableWidgetProvider.getTotalDaysCount(prefs)
        val dayIndex = prefs.getInt(
            TimetableWidgetProvider.KEY_DAY_INDEX,
            TimetableWidgetProvider.getDefaultDayIndex(prefs)
        ).coerceIn(0, (totalDays - 1).coerceAtLeast(0))

        runCatching {
            val days = JSONObject(rawData).optJSONArray("days") ?: return
            if (dayIndex >= days.length()) return

            val dayObj = days.getJSONObject(dayIndex)
            if (dayObj.optBoolean("isHoliday", false)) return
            val hoursArray = dayObj.optJSONArray("hours") ?: return

            val cal = Calendar.getInstance()
            val todayStr = String.format(
                Locale.US,
                "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            val dayDateStr = dayObj.optString("date", "")
            val isToday = if (dayDateStr.isNotEmpty()) dayDateStr.startsWith(todayStr) else (dayIndex == 0)
            val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

            for (i in 0 until hoursArray.length()) {
                val h = hoursArray.getJSONObject(i)
                val isCanceled = h.optBoolean("isCanceled", false)
                val subject = h.optString("subject", "").trim()
                val isEmpty = h.optBoolean("isEmpty", false)
                if ((isEmpty || subject.isEmpty()) && !isCanceled) continue

                val rawHour = h.optString("hour", "").trim()
                val begin = h.optString("beginTime", "").trim()
                val end = h.optString("endTime", "").trim()
                val startMin = parseTimeToMinutes(begin)
                val endMin = parseTimeToMinutes(end)
                val isCurrent = isToday && !isCanceled && startMin != -1 && endMin != -1 && nowMinutes in startMin..endMin

                lessons.add(
                    Lesson(
                        hour = getHourNumber(rawHour, begin, i + 1),
                        beginTime = begin,
                        endTime = end,
                        subject = subject,
                        subjectName = h.optString("subjectName", "").trim(),
                        room = h.optString("room", "").trim(),
                        teacher = h.optString("teacher", "").trim(),
                        isCanceled = isCanceled,
                        isChanged = h.optBoolean("isChanged", false),
                        changeDesc = h.optString("changeDesc", "").trim(),
                        isCurrent = isCurrent,
                        isRecorded = h.optBoolean("isRecorded", false),
                        theme = h.optString("theme", "").trim()
                    )
                )
            }
        }
    }

    override fun getViewAt(position: Int): RemoteViews {
        val minWidthDp = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            AppWidgetManager.getInstance(context)
                .getAppWidgetOptions(appWidgetId)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 240)
        } else {
            240
        }
        val isCompact = minWidthDp < COMPACT_WIDTH_DP
        val views = RemoteViews(
            context.packageName,
            if (isCompact) R.layout.widget_timetable_item_compact else R.layout.widget_timetable_item
        )
        val item = lessons.getOrNull(position) ?: return views

        val hourLabel = when {
            item.hour.isEmpty() -> ""
            item.hour.endsWith(".") -> item.hour
            else -> "${item.hour}."
        }
        views.setTextViewText(R.id.text_item_hour, hourLabel)

        val timeLabel = if (item.beginTime.isNotEmpty() && item.endTime.isNotEmpty()) {
            "${item.beginTime}–${item.endTime}"
        } else ""
        views.setTextViewText(R.id.text_item_time, timeLabel)
        views.setViewVisibility(R.id.text_item_time, if (timeLabel.isNotEmpty()) View.VISIBLE else View.GONE)

        val displayName = when {
            item.isCanceled -> "Odpadá"
            item.subjectName.isNotEmpty() && item.subjectName != "Neznámý předmět" && item.subjectName != "?" -> item.subjectName
            item.subject.isNotEmpty() -> item.subject
            else -> "Výuka"
        }
        views.setTextViewText(R.id.text_item_subject, displayName)

        if (!isCompact) {
            val detailText = when {
                item.changeDesc.isNotEmpty() && item.theme.isNotEmpty() -> "${item.changeDesc} • ${item.theme}"
                item.changeDesc.isNotEmpty() -> item.changeDesc
                item.teacher.isNotEmpty() && item.theme.isNotEmpty() -> "${item.teacher} • ${item.theme}"
                item.theme.isNotEmpty() -> item.theme
                item.teacher.isNotEmpty() -> item.teacher
                item.subject.isNotEmpty() && item.subject != displayName -> item.subject
                else -> ""
            }
            views.setTextViewText(R.id.text_item_detail, detailText)
            views.setViewVisibility(R.id.text_item_detail, if (detailText.isNotEmpty()) View.VISIBLE else View.GONE)
        }

        if (item.room.isNotEmpty() && !item.isCanceled) {
            views.setViewVisibility(R.id.text_item_room, View.VISIBLE)
            views.setTextViewText(R.id.text_item_room, item.room)
        } else {
            views.setViewVisibility(R.id.text_item_room, View.GONE)
        }

        when {
            item.isCanceled -> {
                views.setInt(R.id.item_root, "setBackgroundResource", R.drawable.widget_item_bg_canceled)
                views.setViewVisibility(R.id.text_item_status, View.VISIBLE)
                views.setTextViewText(R.id.text_item_status, "Odpadá")
                views.setTextColor(R.id.text_item_status, Color.parseColor("#F87171"))
                views.setTextColor(R.id.text_item_subject, Color.parseColor("#9CA3AF"))
            }
            item.isCurrent -> {
                views.setInt(R.id.item_root, "setBackgroundResource", R.drawable.widget_item_bg_current)
                views.setViewVisibility(R.id.text_item_status, View.VISIBLE)
                views.setTextViewText(R.id.text_item_status, if (isCompact) "Probíhá" else "Právě probíhá")
                views.setTextColor(R.id.text_item_status, Color.parseColor("#818CF8"))
                views.setTextColor(R.id.text_item_subject, Color.parseColor("#FFFFFF"))
            }
            item.isChanged -> {
                views.setInt(R.id.item_root, "setBackgroundResource", R.drawable.widget_item_bg_changed)
                views.setViewVisibility(R.id.text_item_status, View.VISIBLE)
                views.setTextViewText(
                    R.id.text_item_status,
                    if (isCompact) "Změna" else if (item.isRecorded) "Změna • Zapsáno" else "Změna"
                )
                views.setTextColor(R.id.text_item_status, Color.parseColor("#FBBF24"))
                views.setTextColor(R.id.text_item_subject, Color.parseColor("#FFFFFF"))
            }
            item.isRecorded -> {
                views.setInt(R.id.item_root, "setBackgroundResource", R.drawable.widget_item_bg_recorded)
                views.setViewVisibility(R.id.text_item_status, View.VISIBLE)
                views.setTextViewText(R.id.text_item_status, if (isCompact) "✓" else "✓ Zapsáno")
                views.setTextColor(R.id.text_item_status, Color.parseColor("#34D399"))
                views.setTextColor(R.id.text_item_subject, Color.parseColor("#FFFFFF"))
            }
            else -> {
                views.setInt(R.id.item_root, "setBackgroundResource", R.drawable.widget_item_bg)
                views.setViewVisibility(R.id.text_item_status, View.GONE)
                views.setTextColor(R.id.text_item_subject, Color.parseColor("#FFFFFF"))
            }
        }

        views.setOnClickFillInIntent(R.id.item_root, Intent())
        return views
    }

    private fun getHourNumber(rawHour: String, beginTime: String, fallbackIdx: Int): String {
        val minutes = parseTimeToMinutes(beginTime)
        if (minutes != -1) {
            return when {
                minutes < 460 -> "0"
                minutes <= 505 -> "1"
                minutes <= 560 -> "2"
                minutes <= 620 -> "3"
                minutes <= 675 -> "4"
                minutes <= 730 -> "5"
                minutes <= 785 -> "6"
                minutes <= 840 -> "7"
                minutes <= 895 -> "8"
                minutes <= 950 -> "9"
                minutes <= 1005 -> "10"
                else -> rawHour.ifEmpty { fallbackIdx.toString() }
            }
        }
        return rawHour.ifEmpty { fallbackIdx.toString() }
    }

    private fun parseTimeToMinutes(timeStr: String): Int = runCatching {
        val parts = timeStr.trim().split(":")
        if (parts.size >= 2) parts[0].toInt() * 60 + parts[1].toInt() else -1
    }.getOrDefault(-1)
}
