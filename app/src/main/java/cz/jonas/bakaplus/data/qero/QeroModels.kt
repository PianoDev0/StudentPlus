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
    val deleted: Boolean = false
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
data class QeroMessage(
    val id: String = "",
    val replyTo: QeroReply? = null,
    val authorId: String = "",
    val text: String = "",
    val createdAt: String = "",
    val edited: Boolean = false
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
    val sessionsLoading: Boolean = false
) {
    val isAuthenticated: Boolean get() = user != null
    val unreadTotal: Int get() = chats.sumOf { it.unread.coerceAtLeast(0) }
    val incomingCount: Int get() = incomingRequests.size
    val activeChat: QeroChat? get() = activeChatId?.let { id -> chats.firstOrNull { it.id == id } }
    val activeContact: QeroContact? get() = activeChat?.let { ch -> contacts.firstOrNull { it.id == ch.contactId } }

    /** Contacts ordered by newest message timestamp across their chats, then unread/active status. */
    val sortedContacts: List<QeroContact>
        get() {
            if (contacts.size <= 1) return contacts
            val chatsByContact = chats.groupBy { it.contactId }
            val origIndex = contacts.withIndex().associate { it.value.id to it.index }
            return contacts.sortedWith(
                compareByDescending<QeroContact> { c ->
                    chatsByContact[c.id].orEmpty().maxOfOrNull { ch ->
                        lastMessageTsByChat[ch.id] ?: 0L
                    } ?: 0L
                }
                    .thenByDescending { c -> chatsByContact[c.id].orEmpty().sumOf { it.unread.coerceAtLeast(0) } }
                    .thenBy { it.isDisabled }
                    .thenBy { origIndex[it.id] ?: Int.MAX_VALUE }
            )
        }
}

const val DEFAULT_QERO_HOST = "https://api.qero.chat"
const val QERO_TERMS_VERSION = "2026-13-12.2"
