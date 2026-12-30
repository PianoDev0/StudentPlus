package cz.jonas.bakaplus.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationChannels {
    const val GRADES = "baka_grades"
    const val HOMEWORKS = "baka_homeworks"
    const val TIMETABLE = "baka_timetable"
    const val MESSAGES = "baka_messages"
    const val QERO = "baka_qero"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.deleteNotificationChannel("baka_notifications")

        nm.createNotificationChannels(
            listOf(
                NotificationChannel(GRADES, "Známky", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Notifikace na nové známky"
                },
                NotificationChannel(HOMEWORKS, "Domácí úkoly", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Upozornění na nové domácí úkoly"
                },
                NotificationChannel(TIMETABLE, "Suplování a rozvrh", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Změny v rozvrhu a připomínky hodin"
                },
                NotificationChannel(MESSAGES, "Komens", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Zprávy v Komens"
                },
                NotificationChannel(QERO, "Qero Chat", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Zprávy, reakce a žádosti v Qero Chat"
                }
            )
        )
    }
}
