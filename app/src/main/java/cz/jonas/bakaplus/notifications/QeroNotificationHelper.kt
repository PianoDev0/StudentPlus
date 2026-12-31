package cz.jonas.bakaplus.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.graphics.drawable.IconCompat
import cz.jonas.bakaplus.R
import cz.jonas.bakaplus.StudentNativeApp
import cz.jonas.bakaplus.data.qero.DEFAULT_QERO_HOST
import cz.jonas.bakaplus.ui.MainActivity
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.math.abs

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
    const val PREF_CHAT_AVATARS = "qero_chat_avatars"
    const val PREF_CHAT_OWNERS = "qero_chat_owners"
    private const val AVATAR_SIZE_PX = 128

    @Volatile
    var isAppInForeground: Boolean = false

    private val FALLBACK_AVATAR_COLORS = intArrayOf(
        0xFF2563EB.toInt(),
        0xFF7C3AED.toInt(),
        0xFF0EA5E9.toInt(),
        0xFF10B981.toInt(),
        0xFFF59E0B.toInt(),
        0xFFEC4899.toInt()
    )

    fun saveChatAvatarMap(prefs: android.content.SharedPreferences, map: Map<String, String>) {
        val obj = runCatching {
            JSONObject(prefs.getString(PREF_CHAT_AVATARS, null).orEmpty().ifBlank { "{}" })
        }.getOrDefault(JSONObject())
        for ((k, v) in map) {
            if (k.isNotBlank() && v.isNotBlank()) obj.put(k, v)
        }
        prefs.edit().putString(PREF_CHAT_AVATARS, obj.toString()).apply()
    }

    /**
     * Records which central Student+ userId owns each Qero chatId so tapping a Qero notification
     * can switch to the right Student+ account even when the push payload omits userId.
     */
    fun saveChatOwners(prefs: android.content.SharedPreferences, userId: String?, chatIds: List<String>) {
        val cleanUid = userId?.trim().orEmpty()
        if (cleanUid.isEmpty() || chatIds.isEmpty()) return
        val obj = runCatching {
            JSONObject(prefs.getString(PREF_CHAT_OWNERS, null).orEmpty().ifBlank { "{}" })
        }.getOrDefault(JSONObject())
        for (cid in chatIds) {
            if (cid.isNotBlank()) obj.put(cid, cleanUid)
        }
        prefs.edit().putString(PREF_CHAT_OWNERS, obj.toString()).apply()
    }

    fun lookupChatOwnerUserId(context: Context, chatId: String): String? {
        if (chatId.isBlank()) return null
        val prefs = context.applicationContext.getSharedPreferences("BakaPlusPrefs", Context.MODE_PRIVATE)
        val raw = prefs.getString(PREF_CHAT_OWNERS, null)?.takeIf { it.isNotBlank() } ?: return null
        return runCatching { JSONObject(raw).optString(chatId).trim() }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun lookupChatAvatarUrl(context: Context, chatId: String): String? {
        if (chatId.isBlank()) return null
        val prefs = context.applicationContext.getSharedPreferences("BakaPlusPrefs", Context.MODE_PRIVATE)
        val raw = prefs.getString(PREF_CHAT_AVATARS, null)?.takeIf { it.isNotBlank() } ?: return null
        val url = runCatching { JSONObject(raw).optString(chatId).trim() }.getOrNull().orEmpty()
        if (url.isBlank()) return null
        if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
            return url
        }
        val uid = prefs.getString("activeUserId", "").orEmpty().trim()
        val host = (if (uid.isNotEmpty()) prefs.getString("qero_host_$uid", null) else null)
            ?: prefs.getString("qero_host", null)
            ?: DEFAULT_QERO_HOST
        val cleanHost = host.trim().trimEnd('/').removeSuffix("/v1").trimEnd('/')
        return if (url.startsWith("/")) "$cleanHost$url" else "$cleanHost/$url"
    }

    private fun avatarCacheFile(context: Context, url: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
        val hash = digest.take(16).joinToString("") { "%02x".format(it) }
        val dir = File(context.cacheDir, "qero_notif_avatars").apply { mkdirs() }
        return File(dir, "$hash.png")
    }

    private fun cropToCircle(src: Bitmap, sizePx: Int = AVATAR_SIZE_PX): Bitmap {
        val side = minOf(src.width, src.height).coerceAtLeast(1)
        val left = (src.width - side) / 2
        val top = (src.height - side) / 2
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = sizePx / 2f
        canvas.drawARGB(0, 0, 0, 0)
        canvas.drawCircle(r, r, r, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(src, Rect(left, top, left + side, top + side), Rect(0, 0, sizePx, sizePx), paint)
        return out
    }

    private fun buildInitialAvatar(senderName: String): Bitmap {
        val size = AVATAR_SIZE_PX
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val bgColor = FALLBACK_AVATAR_COLORS[abs(senderName.hashCode()) % FALLBACK_AVATAR_COLORS.size]
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bgPaint)

        val initial = senderName.trim().firstOrNull()?.uppercase() ?: "Q"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = size * 0.46f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        val baseline = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(initial, size / 2f, baseline, textPaint)
        return out
    }

    private fun resolveAvatarBitmap(
        context: Context,
        chatId: String,
        senderName: String,
        allowNetwork: Boolean
    ): Bitmap {
        val url = lookupChatAvatarUrl(context, chatId)
        if (!url.isNullOrBlank()) {
            val file = avatarCacheFile(context, url)
            if (file.exists() && file.length() > 0L) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()?.let { return it }
            }
            if (allowNetwork) {
                val downloaded = runCatching {
                    val base = (context.applicationContext as? StudentNativeApp)?.httpClient ?: OkHttpClient()
                    val client = base.newBuilder()
                        .connectTimeout(3, TimeUnit.SECONDS)
                        .readTimeout(4, TimeUnit.SECONDS)
                        .callTimeout(5, TimeUnit.SECONDS)
                        .build()
                    val req = Request.Builder().url(url).get().build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        val bytes = resp.body.bytes()
                        if (bytes.isEmpty()) return@use null
                        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                        val circled = cropToCircle(raw, AVATAR_SIZE_PX)
                        if (circled !== raw) raw.recycle()
                        FileOutputStream(file).use { it.write(circled.let { bmp ->
                            val stream = java.io.ByteArrayOutputStream()
                            bmp.compress(Bitmap.CompressFormat.PNG, 95, stream)
                            stream.toByteArray()
                        }) }
                        circled
                    }
                }.getOrNull()
                if (downloaded != null) return downloaded
            }
        }
        return buildInitialAvatar(senderName)
    }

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

    fun buildContentPendingIntent(
        context: Context,
        chatId: String,
        notifId: Int = notificationIdForChat(chatId),
        messageId: String? = null,
        userId: String? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("targetTab", "chat")
            putExtra("type", "qero")
            putExtra("qeroType", "MESSAGE")
            putExtra(EXTRA_CHAT_ID, chatId)
            val cleanMsgId = messageId?.trim().orEmpty()
            if (cleanMsgId.isNotEmpty()) {
                putExtra("messageId", cleanMsgId)
            }
            val cleanUid = userId?.trim().orEmpty()
            if (cleanUid.isNotEmpty()) {
                putExtra("userId", cleanUid)
            }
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
        onlyAlertOnce: Boolean,
        largeIcon: Bitmap? = null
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
        val builder = NotificationCompat.Builder(context, NotificationChannels.QERO)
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
        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon)
        }
        nm.notify(notifId, builder.build())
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
        val avatarBitmap = resolveAvatarBitmap(context, chatId, senderName, allowNetwork = true)
        val selfPerson = Person.Builder().setName("Já").build()
        val senderPerson = Person.Builder()
            .setName(senderName)
            .setKey(senderName)
            .setIcon(IconCompat.createWithBitmap(avatarBitmap))
            .build()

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
            onlyAlertOnce = false,
            largeIcon = avatarBitmap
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
        val (senderName, conversationTitle) = parseConversationTitle(rawTitle)
        val avatarBitmap = resolveAvatarBitmap(context, chatId, senderName, allowNetwork = false)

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
            onlyAlertOnce = true,
            largeIcon = avatarBitmap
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
        val (senderName, _) = parseConversationTitle(rawTitle)
        val avatarBitmap = resolveAvatarBitmap(context, chatId, senderName, allowNetwork = false)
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
            onlyAlertOnce = true,
            largeIcon = avatarBitmap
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
