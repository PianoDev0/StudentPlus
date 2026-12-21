package cz.jonas.bakaplus.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import cz.jonas.bakaplus.widget.TimetableWidgetProvider
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object LessonAlarmScheduler {
    const val ACTION_LESSON_ALARM = "cz.jonas.bakaplus.ACTION_LESSON_ALARM"

    fun scheduleFromPrefs(context: Context) {
        val widgetPrefs = context.getSharedPreferences(TimetableWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val timetableData = widgetPrefs.getString(TimetableWidgetProvider.KEY_TIMETABLE_DATA, null)
        scheduleAlarms(context, timetableData)
    }

    fun scheduleAlarms(context: Context, timetableJsonStr: String?) {
        val prefs = context.getSharedPreferences("BakaPlusPrefs", Context.MODE_PRIVATE)
        val cfg = NotificationPrefs.getForActiveAccount(prefs)
        cancelAllAlarms(context)
        if (!cfg.enabled || !cfg.notifNextLesson || timetableJsonStr.isNullOrEmpty()) return

        val leadMinutes = cfg.notifNextLessonMinutes
        runCatching {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val days = JSONObject(timetableJsonStr).optJSONArray("days") ?: return
            val now = System.currentTimeMillis()
            val cal = Calendar.getInstance()
            val dateParser = SimpleDateFormat("yyyy-MM-dd", Locale.US)

            for (d in 0 until days.length()) {
                val dayObj = days.optJSONObject(d) ?: continue
                val dateStr = dayObj.optString("date")
                if (dateStr.isEmpty()) continue

                val hours = dayObj.optJSONArray("hours") ?: continue
                for (h in 0 until hours.length()) {
                    val hourObj = hours.optJSONObject(h) ?: continue
                    if (hourObj.optBoolean("isCanceled", false)) continue

                    val beginTime = hourObj.optString("beginTime")
                    val endTime = hourObj.optString("endTime")
                    val subject = hourObj.optString("subject")
                    if (beginTime.isEmpty() || subject.isEmpty()) continue

                    val timeParts = beginTime.split(":")
                    if (timeParts.size < 2) continue
                    val bh = timeParts[0].toIntOrNull() ?: continue
                    val bm = timeParts[1].toIntOrNull() ?: continue

                    val parsedDate = dateParser.parse(dateStr) ?: continue
                    cal.time = parsedDate
                    cal.set(Calendar.HOUR_OF_DAY, bh)
                    cal.set(Calendar.MINUTE, bm)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)

                    val triggerMillis = cal.timeInMillis - leadMinutes * 60_000L
                    if (triggerMillis <= now || triggerMillis - now >= 7 * 24 * 60 * 60 * 1000L) continue

                    val room = hourObj.optString("room")
                    val teacher = hourObj.optString("teacher")
                    val changeDesc = hourObj.optString("changeDesc")

                    val roomInfo = if (room.isNotEmpty()) " (učebna $room)" else ""
                    val teacherInfo = if (teacher.isNotEmpty()) " • $teacher" else ""
                    val changeInfo = if (changeDesc.isNotEmpty()) " • $changeDesc" else ""

                    val title = "Další hodina: $subject$roomInfo"
                    val body = "$beginTime – $endTime$teacherInfo$changeInfo"
                    val requestCode = "${dateStr}_${beginTime}_$subject".hashCode()

                    val intent = Intent(context, LessonAlarmReceiver::class.java).apply {
                        action = ACTION_LESSON_ALARM
                        putExtra("title", title)
                        putExtra("body", body)
                        putExtra("notificationId", requestCode)
                    }
                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        requestCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                    } else {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                    }
                }
            }
        }
    }

    fun cancelAllAlarms(context: Context) {
        runCatching {
            val widgetPrefs = context.getSharedPreferences(TimetableWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
            val timetableData = widgetPrefs.getString(TimetableWidgetProvider.KEY_TIMETABLE_DATA, null) ?: return
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val days = JSONObject(timetableData).optJSONArray("days") ?: return

            for (d in 0 until days.length()) {
                val dayObj = days.optJSONObject(d) ?: continue
                val dateStr = dayObj.optString("date")
                val hours = dayObj.optJSONArray("hours") ?: continue
                for (h in 0 until hours.length()) {
                    val hourObj = hours.optJSONObject(h) ?: continue
                    val requestCode = "${dateStr}_${hourObj.optString("beginTime")}_${hourObj.optString("subject")}".hashCode()
                    val pi = PendingIntent.getBroadcast(
                        context,
                        requestCode,
                        Intent(context, LessonAlarmReceiver::class.java).apply { action = ACTION_LESSON_ALARM },
                        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                    ) ?: continue
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            }
        }
    }
}
