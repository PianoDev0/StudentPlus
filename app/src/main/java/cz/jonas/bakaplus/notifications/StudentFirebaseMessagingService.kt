package cz.jonas.bakaplus.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import cz.jonas.bakaplus.R
import cz.jonas.bakaplus.ui.MainActivity
import cz.jonas.bakaplus.widget.TimetableWidgetProvider
import java.util.Calendar

class StudentFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        NotificationChannels.ensureCreated(this)

        val prefs = getSharedPreferences("BakaPlusPrefs", Context.MODE_PRIVATE)
        val type = remoteMessage.data["type"]
        val accountId = remoteMessage.data["accountId"]
        val userId = remoteMessage.data["userId"]

        val cfg = NotificationPrefs.getForAccount(prefs, accountId, userId)
        if (type != "qero") {
            if (!cfg.enabled) return
            if (type == "grade" && !cfg.notifMarks) return
            if (type == "homework" && !cfg.notifTasks) return
            if (type == "message" && !cfg.notifMessages) return

            if (cfg.notifQuietHours) {
                val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                if (currentHour >= 22 || currentHour < 6) return
            }
        } else {
            if (QeroNotificationHelper.isAppInForeground) return
            val qeroChatId = remoteMessage.data["chatId"]?.trim().orEmpty()
            if (qeroChatId.isNotBlank() && QeroNotificationHelper.isChatMuted(this, qeroChatId)) return
        }

        if (type == "grade") {
            val weight = remoteMessage.data["weight"]?.toFloatOrNull() ?: 1f
            if (weight < cfg.notifWeightThreshold) return
        }

        val title = (remoteMessage.data["title"] ?: remoteMessage.notification?.title)?.trim().orEmpty()
        val body = (remoteMessage.data["body"] ?: remoteMessage.notification?.body ?: "").trim()
        if (title.isEmpty() && body.isEmpty()) return

        if (type == "timetable") {
            runCatching { TimetableWidgetProvider.updateAllWidgets(this) }
        }

        val dataChannelId = remoteMessage.data["channelId"]?.trim().orEmpty()
        val channelId = dataChannelId.ifEmpty {
            when (type) {
                "homework" -> NotificationChannels.HOMEWORKS
                "timetable" -> NotificationChannels.TIMETABLE
                "message" -> NotificationChannels.MESSAGES
                "qero" -> NotificationChannels.QERO
                else -> NotificationChannels.GRADES
            }
        }

        val rawTab = remoteMessage.data["targetTab"]?.trim()?.lowercase().orEmpty()
        val rawSubject = remoteMessage.data["targetSubject"]?.trim().orEmpty()
        val rawMsgId = remoteMessage.data["messageId"]?.trim().orEmpty()
        val rawChatId = remoteMessage.data["chatId"]?.trim().orEmpty()
        val rawQeroType = remoteMessage.data["qeroType"]?.trim().orEmpty()
        val rawNotifId = remoteMessage.data["notificationId"]?.trim().orEmpty()

        val resolvedTab = if (type == "message" || rawTab == "komens" || rawSubject.startsWith("komens", ignoreCase = true)) {
            "komens"
        } else {
            rawTab.ifBlank {
                when (type) {
                    "grade" -> "marks"
                    "homework" -> "homeworks"
                    "message" -> "komens"
                    "timetable" -> "dashboard"
                    "absence" -> "absence"
                    "chat", "qero" -> "chat"
                    else -> "dashboard"
                }
            }
        }
        val resolvedMsgId = rawMsgId.ifBlank {
            if (rawSubject.startsWith("komens:", ignoreCase = true)) rawSubject.substringAfter(":").trim() else ""
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("targetTab", resolvedTab)
            if (!type.isNullOrBlank()) putExtra("type", type)
            if (rawSubject.isNotBlank() && !rawSubject.startsWith("komens", ignoreCase = true)) {
                putExtra("targetSubject", rawSubject)
            }
            if (resolvedMsgId.isNotBlank()) putExtra("messageId", resolvedMsgId)
            if (rawChatId.isNotBlank()) putExtra("chatId", rawChatId)
            if (rawQeroType.isNotBlank()) putExtra("qeroType", rawQeroType)
            if (!accountId.isNullOrBlank()) putExtra("accountId", accountId)
            val resolvedUserId = userId?.takeIf { it.isNotBlank() }
                ?: if (type == "qero" && rawChatId.isNotBlank()) {
                    QeroNotificationHelper.lookupChatOwnerUserId(this@StudentFirebaseMessagingService, rawChatId)
                } else {
                    null
                }
            if (!resolvedUserId.isNullOrBlank()) putExtra("userId", resolvedUserId)
        }

        val isQeroChatMessage = type == "qero" &&
            rawChatId.isNotBlank() &&
            QeroNotificationHelper.isChatMessageType(rawQeroType)

        val id = when {
            isQeroChatMessage -> QeroNotificationHelper.notificationIdForChat(rawChatId)
            rawNotifId.isNotBlank() -> rawNotifId.hashCode()
            else -> System.currentTimeMillis().toInt()
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            id,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        if (isQeroChatMessage) {
            val ts = remoteMessage.sentTime.takeIf { it > 0L } ?: System.currentTimeMillis()
            QeroNotificationHelper.showChatMessageNotification(
                context = this,
                chatId = rawChatId,
                messageId = rawMsgId,
                rawTitle = title,
                body = body,
                timestampMs = ts,
                pendingIntent = pendingIntent
            )
            return
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_stat_name)
            .setContentTitle(title.ifEmpty { "Student+" })
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(id, notification)
    }

    override fun onNewToken(token: String) {
        getSharedPreferences("BakaPlusPrefs", Context.MODE_PRIVATE)
            .edit()
            .putString("fcmToken", token)
            .apply()
    }
}
