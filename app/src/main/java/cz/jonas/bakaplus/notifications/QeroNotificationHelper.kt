package cz.jonas.bakaplus.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import cz.jonas.bakaplus.R
import cz.jonas.bakaplus.ui.MainActivity

/**
 * Builds and updates stacked MessagingStyle conversation notifications for Qero Chat,
 * reading prior messages directly from active notifications so history survives process death.
 */
object QeroNotificationHelper {

    const val ACTION_REPLY = "cz.jonas.bakaplus.QERO_ACTION_REPLY"
    const val ACTION_MARK_READ = "cz.jonas.bakaplus.QERO_ACTION_MARK_READ"
    const val KEY_REPLY_TEXT = "key_qero_reply_text"
    const val EXTRA_CHAT_ID = "chatId"
    const val EXTRA_RAW_TITLE = "qero_raw_title"

    private const val MAX_MESSAGES_PER_CHAT = 8
    private const val EXTRA_MSG_IDS = "qero_msg_ids"
    private const val EXTRA_IS_QERO_CHAT = "qero_is_chat_msg"
    private const val QERO_ACCENT_COLOR = 0xFF2563EB.toInt()
    const val PREF_MUTED_CONTACTS = "qero_muted_contact_ids"
    const val PREF_MUTED_CHATS = "qero_muted_chat_ids"

    fun notificationIdForChat(chatId: String): Int = ("qero_chat_$chatId").hashCode()

    fun isChatMuted(context: Context, chatId: String): Boolean {
        if (chatId.isBlank()) return false
        val prefs = context.applicationContext.getSharedPreferences("BakaPlusPrefs", Context.MODE_PRIVATE)
        val muted = prefs.getStringSet(PREF_MUTED_CHATS, null) ?: return false
        return muted.contains(chatId)
    }

    fun getMutedContactIds(prefs: android.content.SharedPreferences): Set<String> =
        prefs.getStringSet(PREF_MUTED_CONTACTS, null)?.toSet() ?: emptySet()

    fun saveMutedContactsAndChats(
        prefs: android.content.SharedPreferences,
        contactIds: Set<String>,
        chatIds: Set<String>
    ) {
        prefs.edit()
            .putStringSet(PREF_MUTED_CONTACTS, HashSet(contactIds))
            .putStringSet(PREF_MUTED_CHATS, HashSet(chatIds))
            .apply()
    }

    fun isChatMessageType(qeroType: String): Boolean {
        val norm = qeroType.trim().uppercase()
        return norm.isEmpty() || norm == "MESSAGE"
    }

    private fun parseConversationTitle(rawTitle: String): Pair<String, String> {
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
        return senderName to conversationTitle
    }

    fun buildContentPendingIntent(context: Context, chatId: String, notifId: Int = notificationIdForChat(chatId)): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("targetTab", "chat")
            putExtra("type", "qero")
            putExtra("qeroType", "MESSAGE")
            putExtra(EXTRA_CHAT_ID, chatId)
        }
        return PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun buildReplyAction(
        context: Context,
        chatId: String,
        rawTitle: String
    ): NotificationCompat.Action {
        val remoteInput = RemoteInput.Builder(KEY_REPLY_TEXT)
            .setLabel("Odpovědět…")
            .build()
        val intent = Intent(context, QeroNotificationActionReceiver::class.java).apply {
            action = ACTION_REPLY
            putExtra(EXTRA_CHAT_ID, chatId)
            putExtra(EXTRA_RAW_TITLE, rawTitle)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ("qero_reply_$chatId").hashCode(),
            intent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Action.Builder(R.drawable.ic_stat_name, "Odpovědět", pendingIntent)
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .setShowsUserInterface(false)
            .build()
    }

    private fun buildMarkReadAction(
        context: Context,
        chatId: String
    ): NotificationCompat.Action {
        val intent = Intent(context, QeroNotificationActionReceiver::class.java).apply {
            action = ACTION_MARK_READ
            putExtra(EXTRA_CHAT_ID, chatId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ("qero_read_$chatId").hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Action.Builder(0, "Přečteno", pendingIntent)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .setShowsUserInterface(false)
            .build()
    }

    private fun postConversationNotification(
        context: Context,
        nm: NotificationManager,
        chatId: String,
        rawTitle: String,
        style: NotificationCompat.MessagingStyle,
        latestText: String,
        timestampMs: Long,
        seenIds: List<String>,
        pendingIntent: PendingIntent,
        onlyAlertOnce: Boolean
    ) {
        val notifId = notificationIdForChat(chatId)
        val (_, conversationTitle) = parseConversationTitle(rawTitle)
        val extras = Bundle().apply {
            putBoolean(EXTRA_IS_QERO_CHAT, true)
            putString(EXTRA_RAW_TITLE, rawTitle)
            if (seenIds.isNotEmpty()) {
                putStringArrayList(EXTRA_MSG_IDS, ArrayList(seenIds))
            }
        }
        val notification = NotificationCompat.Builder(context, NotificationChannels.QERO)
            .setSmallIcon(R.drawable.ic_stat_name)
            .setColor(QERO_ACCENT_COLOR)
            .setContentTitle(conversationTitle)
            .setContentText(latestText)
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setWhen(timestampMs)
            .setShowWhen(true)
            .setNumber(style.messages.size)
            .setAutoCancel(true)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setContentIntent(pendingIntent)
            .addAction(buildReplyAction(context, chatId, rawTitle))
            .addAction(buildMarkReadAction(context, chatId))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setExtras(extras)
            .build()

        nm.notify(notifId, notification)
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
        if (chatId.isNotBlank() && isChatMuted(context, chatId)) return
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

        val (senderName, conversationTitle) = parseConversationTitle(rawTitle)
        val selfPerson = Person.Builder().setName("Já").build()
        val senderPerson = Person.Builder().setName(senderName).setKey(senderName).build()

        val previousStyle = existingNotif?.let {
            runCatching { NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(it) }.getOrNull()
        }
        val priorMessages = previousStyle?.messages.orEmpty()
            .takeLast(MAX_MESSAGES_PER_CHAT - 1)

        val style = NotificationCompat.MessagingStyle(selfPerson)
            .setConversationTitle(conversationTitle)
            .setGroupConversation(false)

        priorMessages.forEach { style.addMessage(it) }
        val newText = body.ifBlank { "Nová zpráva" }
        style.addMessage(NotificationCompat.MessagingStyle.Message(newText, timestampMs, senderPerson))

        if (messageId.isNotBlank()) {
            seenIds.add(messageId)
            while (seenIds.size > MAX_MESSAGES_PER_CHAT) {
                seenIds.removeAt(0)
            }
        }

        postConversationNotification(
            context = context,
            nm = nm,
            chatId = chatId,
            rawTitle = rawTitle,
            style = style,
            latestText = newText,
            timestampMs = timestampMs,
            seenIds = seenIds,
            pendingIntent = pendingIntent,
            onlyAlertOnce = false
        )
    }

    /**
     * Appends the user's own quick reply to the active notification and stops the RemoteInput spinner.
     */
    fun appendOutgoingReply(
        context: Context,
        chatId: String,
        fallbackRawTitle: String,
        replyText: String,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notifId = notificationIdForChat(chatId)
        val existingNotif = nm.activeNotifications
            .firstOrNull { it.id == notifId }
            ?.notification
        val rawTitle = existingNotif?.extras?.getString(EXTRA_RAW_TITLE)?.takeIf { it.isNotBlank() }
            ?: fallbackRawTitle.ifBlank { "Qero Chat" }
        val seenIds = existingNotif?.extras?.getStringArrayList(EXTRA_MSG_IDS).orEmpty()
        val (_, conversationTitle) = parseConversationTitle(rawTitle)

        val selfPerson = Person.Builder().setName("Já").build()
        val previousStyle = existingNotif?.let {
            runCatching { NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(it) }.getOrNull()
        }
        val priorMessages = previousStyle?.messages.orEmpty()
            .takeLast(MAX_MESSAGES_PER_CHAT - 1)

        val style = NotificationCompat.MessagingStyle(selfPerson)
            .setConversationTitle(conversationTitle)
            .setGroupConversation(false)
        priorMessages.forEach { style.addMessage(it) }
        // Null person marks the message as sent by the current user ("me") in MessagingStyle
        style.addMessage(NotificationCompat.MessagingStyle.Message(replyText, timestampMs, null as Person?))

        postConversationNotification(
            context = context,
            nm = nm,
            chatId = chatId,
            rawTitle = rawTitle,
            style = style,
            latestText = "Já: $replyText",
            timestampMs = timestampMs,
            seenIds = seenIds,
            pendingIntent = buildContentPendingIntent(context, chatId, notifId),
            onlyAlertOnce = true
        )
    }

    /**
     * Re-posts the existing notification quietly so Android clears the RemoteInput spinner on failure.
     */
    fun resetReplySpinner(
        context: Context,
        chatId: String,
        fallbackRawTitle: String
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notifId = notificationIdForChat(chatId)
        val existingNotif = nm.activeNotifications
            .firstOrNull { it.id == notifId }
            ?.notification ?: return
        val style = runCatching {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(existingNotif)
        }.getOrNull() ?: return
        val rawTitle = existingNotif.extras?.getString(EXTRA_RAW_TITLE)?.takeIf { it.isNotBlank() }
            ?: fallbackRawTitle.ifBlank { "Qero Chat" }
        val seenIds = existingNotif.extras?.getStringArrayList(EXTRA_MSG_IDS).orEmpty()
        val latest = style.messages.lastOrNull()
        val latestText = latest?.text?.toString().orEmpty()
        val latestTs = latest?.timestamp ?: System.currentTimeMillis()

        postConversationNotification(
            context = context,
            nm = nm,
            chatId = chatId,
            rawTitle = rawTitle,
            style = style,
            latestText = latestText,
            timestampMs = latestTs,
            seenIds = seenIds,
            pendingIntent = buildContentPendingIntent(context, chatId, notifId),
            onlyAlertOnce = true
        )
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
