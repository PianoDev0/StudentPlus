package cz.jonas.bakaplus.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import cz.jonas.bakaplus.R
import cz.jonas.bakaplus.ui.MainActivity
import java.util.Calendar

class LessonAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            LessonAlarmScheduler.scheduleFromPrefs(context)
            return
        }

        if (action == LessonAlarmScheduler.ACTION_LESSON_ALARM) {
            NotificationChannels.ensureCreated(context)
            val prefs = context.getSharedPreferences("BakaPlusPrefs", Context.MODE_PRIVATE)
            val cfg = NotificationPrefs.getForActiveAccount(prefs)
            if (!cfg.enabled || !cfg.notifNextLesson) return

            if (cfg.notifQuietHours) {
                val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                if (currentHour >= 22 || currentHour < 6) return
            }

            val title = intent.getStringExtra("title") ?: "Další vyučovací hodina"
            val body = intent.getStringExtra("body") ?: ""
            val notificationId = intent.getIntExtra("notificationId", System.currentTimeMillis().toInt())

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra("targetTab", "dashboard")
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                launchIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notification = NotificationCompat.Builder(context, NotificationChannels.TIMETABLE)
                .setSmallIcon(R.drawable.ic_stat_name)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build()

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(notificationId, notification)
        }
    }
}
