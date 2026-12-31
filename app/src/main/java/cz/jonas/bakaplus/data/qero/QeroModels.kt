package cz.jonas.bakaplus.data.qero

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class QeroStatus(val label: String, val shortLabel: String) {
    ONLINE("Online", "Online"),
    AWAY("Nepřítomný", "Pryč"),
    BUSY("Nerušit", "Nerušit"),
    OFFLINE("Offline", "Offline");

    companion object {
        fun fromRaw(raw: String?): QeroStatus = entries.firstOrNull {
            it.name.equals(raw, ignoreCase = true)
        } ?: OFFLINE
    }
}

@Immutable
@Serializable
data class QeroBadge(
    val icon: String = "",
    val title: String = ""
)

@Immutable
@Serializable
data class QeroUser(
    val id: String = "",
    val name: String = "",
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,
    val badges: List<QeroBadge> = emptyList(),
    val memberSince: String = "",
    val status: QeroStatus = QeroStatus.OFFLINE,
    val statusText: String? = null,
    val deleted: Boolean = false,
    val friendCode: String? = null
)

@Immutable
@Serializable
data class QeroContact(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,
    val badges: List<QeroBadge> = emptyList(),
    val memberSince: String = "",
    val status: QeroStatus = QeroStatus.OFFLINE,
    val statusText: String? = null,
    val blocked: Boolean = false,
    val blockedMe: Boolean = false,
    val removed: Boolean = false,
    val removedMe: Boolean = false,
    val deleted: Boolean = false,
    val lastMessageAt: String? = null
) {
    val isDisabled: Boolean
        get() = blocked || blockedMe || removed || removedMe || deleted

    val lockReason: String
        get() = when {
            deleted -> "Tento uživatel smazal svůj účet."
            blocked -> "Tohoto uživatele jsi zablokoval(a)."
            blockedMe -> "Tento uživatel tě zablokoval."
            removed || removedMe -> "Nejste již přátelé – nelze posílat zprávy."
            else -> ""
        }
}

@Immutable
@Serializable
data class QeroChat(
    val id: String = "",
    val contactId: String = "",
    val name: String = "",
    val global: Boolean = false,
    val unread: Int = 0,
    val icon: String? = null,
    val lastMessageAt: String? = null
)

@Immutable
@Serializable
data class QeroReply(
    val id: String = "",
    val authorId: String? = null,
    val text: String? = null,
    val edited: Boolean = false,
    val deleted: Boolean = false
)

@Immutable
@Serializable
data class QeroReaction(
    val emoji: String = "",
    val count: Int = 0,
    val reactedByMe: Boolean = false,
    val userIds: List<String> = emptyList()
)

@Immutable
@Serializable
data class QeroAttachment(
    val id: String = "",
    val fileName: String = "",
    val contentType: String = "",
    val sizeBytes: Long = 0L,
    val url: String = "",
    val encrypted: Boolean = true,
    val risky: Boolean = false,
    val width: Int? = null,
    val height: Int? = null,
    val thumbnailUrl: String? = null
)

@Immutable
@Serializable
data class QeroMessage(
    val id: String = "",
    val replyTo: QeroReply? = null,
    val authorId: String = "",
    val text: String = "",
    val createdAt: String = "",
    val edited: Boolean = false,
    val reactions: List<QeroReaction> = emptyList(),
    val attachments: List<QeroAttachment> = emptyList()
)

@Immutable
@Serializable
data class QeroReactionToggleResponse(
    val added: Boolean = false,
    val reactions: List<QeroReaction> = emptyList()
)

@Immutable
@Serializable
data class QeroNotification(
    val id: String = "",
    val type: String = "",
    val actorId: String? = null,
    val chatId: String? = null,
    val messageId: String? = null,
    val title: String = "",
    val body: String? = null,
    val read: Boolean = false,
    val createdAt: String = ""
)

@Serializable
data class QeroNotificationsResponse(
    val notifications: List<QeroNotification> = emptyList(),
    val unreadCount: Long = 0L
)

@Immutable
@Serializable
data class QeroNotificationDevice(
    val id: String = "",
    val platform: String = "",
    val deviceName: String? = null,
    val enabled: Boolean = true,
    val createdAt: String = "",
    val lastSeenAt: String = ""
)

@Immutable
@Serializable
data class QeroNotificationPreferences(
    val messagesEnabled: Boolean = true,
    val reactionsEnabled: Boolean = true,
    val friendRequestsEnabled: Boolean = true,
    val includePreview: Boolean = true,
    val mutedUntil: String? = null
)

@Immutable
data class QeroPendingAttachment(
    val localId: String,
    val fileName: String,
    val contentType: String,
    val sizeBytes: Long,
    val wasCompressed: Boolean = false,
    val originalSizeBytes: Long = 0L,
    val originalQuality: Boolean = false,
    val localUri: String? = null,
    val uploading: Boolean = true,
    val uploaded: QeroAttachment? = null,
    val error: String? = null
)

@Immutable
@Serializable
data class QeroFriendRequest(
    val id: Long = 0L,
    val name: String = "",
    val avatar: String? = null,
    val note: String? = null
)

@Serializable
data class QeroMessagesPage(
    val messages: List<QeroMessage> = emptyList(),
    val hasMore: Boolean = false
)

@Serializable
data class QeroFriendRequestsResponse(
    val incoming: List<QeroFriendRequest> = emptyList(),
    val outgoing: List<QeroFriendRequest> = emptyList()
)

@Immutable
@Serializable
data class QeroSession(
    val id: String = "",
    val userAgent: String? = null,
    val createdAt: String = "",
    val lastUsedAt: String = "",
    val current: Boolean = false
)

@Serializable
data class QeroAuthResponse(
    val token: String = "",
    val user: QeroUser? = null,
    val message: String? = null
)

@Serializable
data class QeroUserWrapper(
    val user: QeroUser? = null
)

@Serializable
data class QeroStudentSessionResponse(
    val linked: Boolean = false,
    val token: String? = null,
    val apiHost: String? = null,
    val qeroUserId: String? = null,
    val qeroName: String? = null,
    val expired: Boolean = false,
    val message: String? = null
)

enum class QeroWsState { DISCONNECTED, CONNECTING, CONNECTED, RECONNECTING }

@Immutable
data class QeroUiState(
    val apiHost: String = DEFAULT_QERO_HOST,
    val initializing: Boolean = false,
    val sessionChecked: Boolean = false,
    val refreshing: Boolean = false,
    val isOffline: Boolean = false,
    val connectionError: Boolean = false,
    val hasSavedSession: Boolean = false,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val captchaRequired: Boolean = false,
    val accountLinked: Boolean = false,
    val wsState: QeroWsState = QeroWsState.DISCONNECTED,
    val wsError: String? = null,
    val user: QeroUser? = null,
    val contacts: List<QeroContact> = emptyList(),
    val chats: List<QeroChat> = emptyList(),
    val incomingRequests: List<QeroFriendRequest> = emptyList(),
    val outgoingRequests: List<QeroFriendRequest> = emptyList(),
    val selectedContactId: String? = null,
    val activeChatId: String? = null,
    val messagesByChat: Map<String, List<QeroMessage>> = emptyMap(),
    val lastMessageTsByChat: Map<String, Long> = emptyMap(),
    val hasMoreByChat: Map<String, Boolean> = emptyMap(),
    val loadingMessagesByChat: Map<String, Boolean> = emptyMap(),
    val loadingOlderByChat: Map<String, Boolean> = emptyMap(),
    val typingUsersByChat: Map<String, List<String>> = emptyMap(),
    val sendingMessage: Boolean = false,
    val showFriendsPanel: Boolean = false,
    val sessions: List<QeroSession> = emptyList(),
    val sessionsLoading: Boolean = false,
    val pendingAttachmentsByChat: Map<String, List<QeroPendingAttachment>> = emptyMap(),
    val notifications: List<QeroNotification> = emptyList(),
    val unreadNotificationsCount: Long = 0L,
    val notificationsLoading: Boolean = false,
    val notificationPreferences: QeroNotificationPreferences = QeroNotificationPreferences(),
    val notificationDevices: List<QeroNotificationDevice> = emptyList(),
    val notificationsSupported: Boolean = true,
    val mutedContactIds: Set<String> = emptySet()
) {
    val isAuthenticated: Boolean get() = user != null
    val unreadTotal: Int get() = chats.sumOf { it.unread.coerceAtLeast(0) }
    val incomingCount: Int get() = incomingRequests.size
    val activeChat: QeroChat? get() = activeChatId?.let { id -> chats.firstOrNull { it.id == id } }
    val activeContact: QeroContact? get() = activeChat?.let { ch -> contacts.firstOrNull { it.id == ch.contactId } }

    /** Contacts ordered by newest message timestamp across their chats/server field, then unread/active status. */
    val sortedContacts: List<QeroContact>
        get() {
            if (contacts.size <= 1) return contacts
            val chatsByContact = chats.groupBy { it.contactId }
            val origIndex = contacts.withIndex().associate { it.value.id to it.index }
            return contacts.sortedWith(
                compareByDescending<QeroContact> { c ->
                    val serverContactTs = QeroManager.parseQeroTimestampMs(c.lastMessageAt)
                    val chatMaxTs = chatsByContact[c.id].orEmpty().maxOfOrNull { ch ->
                        maxOf(lastMessageTsByChat[ch.id] ?: 0L, QeroManager.parseQeroTimestampMs(ch.lastMessageAt))
                    } ?: 0L
                    maxOf(serverContactTs, chatMaxTs)
                }
                    .thenByDescending { c -> chatsByContact[c.id].orEmpty().sumOf { it.unread.coerceAtLeast(0) } }
                    .thenBy { it.isDisabled }
                    .thenBy { origIndex[it.id] ?: Int.MAX_VALUE }
            )
        }
}

const val DEFAULT_QERO_HOST = "https://api.qero.chat"
const val QERO_TERMS_VERSION = "2026-13-12.2"
