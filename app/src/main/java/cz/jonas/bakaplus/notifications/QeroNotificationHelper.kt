package cz.jonas.bakaplus.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import cz.jonas.bakaplus.R

/**
 * Builds and updates stacked MessagingStyle conversation notifications for Qero Chat,
 * reading prior messages directly from active notifications so history survives process death.
 */
object QeroNotificationHelper {

    private const val MAX_MESSAGES_PER_CHAT = 8
    private const val EXTRA_MSG_IDS = "qero_msg_ids"
    private const val EXTRA_IS_QERO_CHAT = "qero_is_chat_msg"
    private const val QERO_ACCENT_COLOR = 0xFF2563EB.toInt()

    fun notificationIdForChat(chatId: String): Int = ("qero_chat_$chatId").hashCode()

    fun isChatMessageType(qeroType: String): Boolean {
        val norm = qeroType.trim().uppercase()
        return norm.isEmpty() || norm == "MESSAGE"
    }

    fun showChatMessageNotification(
        context: Context,
        chatId: String,
        messageId: String,
        rawTitle: String,
        body: String,
        timestampMs: Long,
        pendingIntent: PendingIntent
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notifId = notificationIdForChat(chatId)

        val existingNotif = nm.activeNotifications
            .firstOrNull { it.id == notifId }
            ?.notification
        val seenIds = existingNotif?.extras?.getStringArrayList(EXTRA_MSG_IDS)?.toMutableList()
            ?: mutableListOf()
        if (messageId.isNotBlank() && seenIds.contains(messageId)) {
            return
        }

        val senderName = rawTitle.substringBefore(" · #").trim().ifBlank { "Qero Chat" }
        val channelPart = if (rawTitle.contains(" · #")) {
            "#" + rawTitle.substringAfter(" · #").trim()
        } else {
            null
        }
        val conversationTitle = if (!channelPart.isNullOrBlank()) {
            "$senderName · $channelPart"
        } else {
            senderName
        }

        val selfPerson = Person.Builder()
            .setName("Já")
            .build()
        val senderPerson = Person.Builder()
            .setName(senderName)
            .setKey(senderName)
            .build()

        val previousStyle = existingNotif?.let {
            runCatching { NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(it) }.getOrNull()
        }
        val priorMessages = previousStyle?.messages.orEmpty()
            .takeLast(MAX_MESSAGES_PER_CHAT - 1)

        val style = NotificationCompat.MessagingStyle(selfPerson)
            .setConversationTitle(conversationTitle)
            .setGroupConversation(false)

        priorMessages.forEach { msg ->
            style.addMessage(msg)
        }
        val newText = body.ifBlank { "Nová zpráva" }
        style.addMessage(NotificationCompat.MessagingStyle.Message(newText, timestampMs, senderPerson))

        if (messageId.isNotBlank()) {
            seenIds.add(messageId)
            while (seenIds.size > MAX_MESSAGES_PER_CHAT) {
                seenIds.removeAt(0)
            }
        }

        val extras = Bundle().apply {
            putBoolean(EXTRA_IS_QERO_CHAT, true)
            if (seenIds.isNotEmpty()) {
                putStringArrayList(EXTRA_MSG_IDS, ArrayList(seenIds))
            }
        }

        val notification = NotificationCompat.Builder(context, NotificationChannels.QERO)
            .setSmallIcon(R.drawable.ic_stat_name)
            .setColor(QERO_ACCENT_COLOR)
            .setContentTitle(conversationTitle)
            .setContentText(newText)
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setWhen(timestampMs)
            .setShowWhen(true)
            .setNumber(style.messages.size)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setExtras(extras)
            .build()

        nm.notify(notifId, notification)
    }

    fun cancelForChat(context: Context, chatId: String) {
        if (chatId.isBlank()) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.cancel(notificationIdForChat(chatId)) }
    }

    fun cancelAll(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching {
            nm.activeNotifications
                .filter { it.notification.extras?.getBoolean(EXTRA_IS_QERO_CHAT) == true }
                .forEach { nm.cancel(it.id) }
        }
    }
}
