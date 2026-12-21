package cz.jonas.bakaplus.ui.screens.chat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.jonas.bakaplus.data.qero.QeroChat
import cz.jonas.bakaplus.data.qero.QeroContact
import cz.jonas.bakaplus.data.qero.QeroManager
import cz.jonas.bakaplus.data.qero.QeroMessage
import cz.jonas.bakaplus.data.qero.QeroStatus
import cz.jonas.bakaplus.data.qero.QeroUiState
import cz.jonas.bakaplus.data.qero.QeroWsState
import cz.jonas.bakaplus.ui.components.FastCard
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import cz.jonas.bakaplus.ui.viewmodel.AppViewModel
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val qeroTimeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm").withZone(ZoneId.systemDefault())
private val qeroDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("d. M. yyyy").withZone(ZoneId.systemDefault())

private fun formatQeroTime(raw: String): String = runCatching { qeroTimeFmt.format(Instant.parse(raw)) }.getOrDefault("")
private fun formatQeroDate(raw: String): String = runCatching { qeroDateFmt.format(Instant.parse(raw)) }.getOrDefault("")

private fun statusColor(status: QeroStatus): Color = when (status) {
    QeroStatus.ONLINE -> Color(0xFF22C55E)
    QeroStatus.AWAY -> Color(0xFFF59E0B)
    QeroStatus.BUSY -> Color(0xFFEF4444)
    QeroStatus.OFFLINE -> Color(0xFF64748B)
}

private fun qeroInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.isEmpty()) return "Q"
    if (parts.size == 1) return parts[0].take(2).uppercase()
    return "${parts[0].first()}${parts[1].first()}".uppercase()
}

@Composable
fun QeroChatScreen(
    viewModel: AppViewModel,
    bottomPadding: PaddingValues
) {
    val qero by viewModel.qeroState.collectAsStateWithLifecycle()
    val manager = viewModel.qeroManager

    BackHandler(enabled = qero.activeChatId != null) {
        manager.closeChat()
    }

    var showProfileSheet by remember { mutableStateOf(false) }
    var showChannelSheet by remember { mutableStateOf(false) }
    var editingChannel by remember { mutableStateOf<QeroChat?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!qero.isAuthenticated) {
            QeroAuthView(
                qero = qero,
                manager = manager,
                bottomPadding = bottomPadding
            )
        } else if (qero.activeChatId != null) {
            QeroThreadView(
                qero = qero,
                manager = manager,
                bottomPadding = bottomPadding,
                onNotify = viewModel::notifyToast,
                onEditChannel = { ch ->
                    editingChannel = ch
                    showChannelSheet = true
                }
            )
        } else {
            QeroHubView(
                qero = qero,
                manager = manager,
                bottomPadding = bottomPadding,
                onOpenFriends = { manager.setShowFriendsPanel(true) },
                onOpenProfile = {
                    manager.loadSessions()
                    showProfileSheet = true
                },
                onCreateChannel = {
                    editingChannel = null
                    showChannelSheet = true
                }
            )
        }
    }

    QeroFriendsSheet(
        show = qero.showFriendsPanel,
        qero = qero,
        manager = manager,
        onNotify = viewModel::notifyToast,
        onDismiss = { manager.setShowFriendsPanel(false) }
    )

    QeroChannelSheet(
        show = showChannelSheet,
        qero = qero,
        editing = editingChannel,
        manager = manager,
        onDismiss = { showChannelSheet = false }
    )

    QeroProfileSheet(
        show = showProfileSheet,
        qero = qero,
        manager = manager,
        onNotify = viewModel::notifyToast,
        onDismiss = { showProfileSheet = false }
    )
}

@Composable
private fun QeroAuthView(
    qero: QeroUiState,
    manager: QeroManager,
    bottomPadding: PaddingValues
) {
    val sem = LocalStudentColors.current
    var mode by remember { mutableIntStateOf(0) } // 0=Login, 1=Register, 2=Token, 3=Obnova
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var tokenInput by remember { mutableStateOf("") }
    var infoMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = 12.dp,
                bottom = bottomPadding.calculateBottomPadding() + 20.dp
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FastCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text("Qero Chat", fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text(
                        "Přihlas se do Qero Chat pro zprávy se spolužáky a přáteli.",
                        fontSize = 12.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }

                // Segmented tabs
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("Přihlásit", "Registrace", "Token", "Obnova").forEachIndexed { idx, label ->
                        val sel = mode == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (sel) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh,
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable {
                                    mode = idx
                                    infoMsg = null
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) Color.White else MiuixTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }

                when (mode) {
                    0 -> {
                        QeroInput(email, { email = it }, "E-mail")
                        QeroInput(password, { password = it }, "Heslo", isPassword = true)
                    }
                    1 -> {
                        QeroInput(name, { name = it }, "Zobrazované jméno")
                        QeroInput(email, { email = it }, "E-mail")
                        QeroInput(password, { password = it }, "Heslo (min. 8 znaků)", isPassword = true)
                    }
                    2 -> {
                        QeroInput(tokenInput, { tokenInput = it }, "JWT token")
                    }
                    else -> {
                        QeroInput(email, { email = it }, "E-mail účtu")
                    }
                }

                if (!qero.authError.isNullOrBlank()) {
                    Text(qero.authError, fontSize = 12.sp, color = sem.danger)
                }
                if (!infoMsg.isNullOrBlank()) {
                    Text(infoMsg!!, fontSize = 12.sp, color = sem.positive)
                }

                Button(
                    onClick = {
                        when (mode) {
                            0 -> manager.loginWithPassword(email, password)
                            1 -> manager.register(name, email, password, agreeTerms = true, ageConfirmed = true)
                            2 -> manager.loginWithToken(tokenInput)
                            else -> manager.forgotPassword(email) { _, msg -> infoMsg = msg }
                        }
                    },
                    enabled = !qero.authLoading,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (qero.authLoading) "Pracuji…" else when (mode) {
                            0 -> "Přihlásit se"
                            1 -> "Vytvořit účet"
                            2 -> "Připojit tokenem"
                            else -> "Poslat odkaz na obnovu"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun QeroHubView(
    qero: QeroUiState,
    manager: QeroManager,
    bottomPadding: PaddingValues,
    onOpenFriends: () -> Unit,
    onOpenProfile: () -> Unit,
    onCreateChannel: () -> Unit
) {
    val sem = LocalStudentColors.current
    val me = qero.user ?: return
    val live = qero.wsState == QeroWsState.CONNECTED
    val activeContacts = remember(qero.contacts) { qero.contacts.filter { !it.isDisabled } }
    val selectedContact = remember(qero.contacts, qero.selectedContactId) {
        qero.selectedContactId?.let { id -> qero.contacts.firstOrNull { it.id == id } } ?: qero.contacts.firstOrNull()
    }
    val visibleChats = remember(qero.chats, selectedContact) {
        if (selectedContact == null) qero.chats
        else qero.chats.filter { it.contactId == selectedContact.id || it.global }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .overScrollVertical(),
        overscrollEffect = null,
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Own profile & live status header
        item(key = "qero_me") {
            FastCard(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.size(40.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(sem.accentBlue.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(qeroInitials(me.name), fontWeight = FontWeight.Black, fontSize = 14.sp, color = sem.accentBlue)
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(11.dp)
                                .background(statusColor(me.status), CircleShape)
                                .border(2.dp, MiuixTheme.colorScheme.surfaceContainer, CircleShape)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(me.name.ifBlank { "Qero" }, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, maxLines = 1)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(if (live) Color(0xFF22C55E) else Color(0xFFF59E0B), CircleShape)
                            )
                            Text(
                                text = if (live) "Live" else "Offline",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (live) Color(0xFF22C55E) else Color(0xFFF59E0B)
                            )
                            if (!me.statusText.isNullOrBlank()) {
                                Text("• ${me.statusText}", fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenFriends),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Group, contentDescription = "Přátelé", modifier = Modifier.size(18.dp))
                        if (qero.incomingCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(14.dp)
                                    .background(sem.danger, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(qero.incomingCount.toString(), fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                            .clickable { manager.refreshAll() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Obnovit", modifier = Modifier.size(17.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenProfile),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Profil", modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        // Contacts dock
        if (activeContacts.isNotEmpty()) {
            item(key = "qero_contacts_dock") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeContacts, key = { it.id }) { contact ->
                        val sel = selectedContact?.id == contact.id
                        Column(
                            modifier = Modifier
                                .background(
                                    if (sel) sem.accentBlue.copy(alpha = 0.16f) else MiuixTheme.colorScheme.surfaceContainer,
                                    RoundedCornerShape(12.dp)
                                )
                                .border(
                                    1.dp,
                                    if (sel) sem.accentBlue.copy(alpha = 0.5f) else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { manager.selectContact(contact.id) }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(modifier = Modifier.size(34.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(Color(0xFF8B5CF6).copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(qeroInitials(contact.name), fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFF8B5CF6))
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(9.dp)
                                        .background(statusColor(contact.status), CircleShape)
                                        .border(1.5.dp, MiuixTheme.colorScheme.surfaceContainer, CircleShape)
                                )
                            }
                            Text(contact.name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Channels header
        item(key = "qero_channels_header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedContact?.let { "Kanály • ${it.name}" } ?: "Konverzace a kanály",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                if (selectedContact != null && !selectedContact.isDisabled) {
                    Surface(
                        modifier = Modifier.clickable(onClick = onCreateChannel),
                        shape = RoundedCornerShape(8.dp),
                        color = sem.accentBlue.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = sem.accentBlue, modifier = Modifier.size(14.dp))
                            Text("Kanál", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = sem.accentBlue)
                        }
                    }
                }
            }
        }

        if (visibleChats.isEmpty()) {
            item {
                FastCard(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Group, contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.6f), modifier = Modifier.size(30.dp))
                        Text(
                            text = if (qero.contacts.isEmpty()) "Zatím nemáš žádné přátele" else "Žádné kanály",
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                        Button(onClick = onOpenFriends, colors = ButtonDefaults.buttonColorsPrimary()) {
                            Text("Přidat přítele", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(visibleChats, key = { it.id }) { chat ->
                val contact = qero.contacts.firstOrNull { it.id == chat.contactId }
                FastCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { manager.openChat(chat.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(13.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    (if (chat.global) Color(0xFF06B6D4) else sem.accentBlue).copy(alpha = 0.16f),
                                    RoundedCornerShape(11.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val ico = chat.icon
                            if (!ico.isNullOrBlank()) {
                                Text(ico.take(2), fontSize = 16.sp)
                            } else {
                                Icon(Icons.Rounded.Tag, contentDescription = null, tint = if (chat.global) Color(0xFF06B6D4) else sem.accentBlue, modifier = Modifier.size(19.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(chat.name.ifBlank { contact?.name ?: "Chat" }, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                            if (contact != null) {
                                Text(contact.name, fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
                            }
                        }
                        if (chat.unread > 0) {
                            Box(
                                modifier = Modifier
                                    .background(sem.accentBlue, CircleShape)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(chat.unread.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QeroThreadView(
    qero: QeroUiState,
    manager: QeroManager,
    bottomPadding: PaddingValues,
    onNotify: (String, Boolean) -> Unit,
    onEditChannel: (QeroChat) -> Unit
) {
    val sem = LocalStudentColors.current
    val clipboard = LocalClipboardManager.current
    val chat = qero.activeChat ?: return
    val chatId = chat.id
    val messages = qero.messagesByChat[chatId].orEmpty()
    val hasMore = qero.hasMoreByChat[chatId] == true
    val typingUsers = qero.typingUsersByChat[chatId].orEmpty()
    val myId = qero.user?.id.orEmpty()
    val contact = qero.activeContact

    var draft by remember(chatId) { mutableStateOf("") }
    var replyTarget by remember(chatId) { mutableStateOf<QeroMessage?>(null) }
    var editTarget by remember(chatId) { mutableStateOf<QeroMessage?>(null) }
    var actionMessage by remember(chatId) { mutableStateOf<QeroMessage?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = bottomPadding.calculateBottomPadding())
    ) {
        // Thread header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MiuixTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                    .clickable { manager.closeChat() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zpět", modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("#${chat.name}", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (contact != null) {
                    Text(contact.name, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
            }
            if (!chat.global) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                        .clickable { onEditChannel(chat) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Kanál", modifier = Modifier.size(17.dp))
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                    .clickable { manager.openChat(chatId) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Obnovit", modifier = Modifier.size(17.dp))
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .overScrollVertical(),
            overscrollEffect = null,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasMore) {
                item(key = "load_older") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { manager.loadOlderMessages(chatId) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (qero.loadingOlderByChat[chatId] == true) "Načítám…" else "Načíst starší zprávy",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = sem.accentBlue
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isMine = msg.authorId == myId
                val authorName = if (isMine) "Já" else contact?.name ?: "Uživatel"
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                if (isMine) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainer,
                                RoundedCornerShape(14.dp)
                            )
                            .combinedClickable(
                                onClick = {},
                                onLongClick = { actionMessage = msg }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (msg.replyTo != null && !msg.replyTo.deleted) {
                                Box(
                                    modifier = Modifier
                                        .background(Color.Black.copy(alpha = 0.16f), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = msg.replyTo.text.orEmpty().take(80),
                                        fontSize = 11.sp,
                                        color = if (isMine) Color.White.copy(alpha = 0.85f) else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (!isMine) {
                                Text(authorName, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = sem.accentBlue)
                            }
                            Text(
                                text = msg.text,
                                fontSize = 13.5.sp,
                                color = if (isMine) Color.White else MiuixTheme.colorScheme.onSurface
                            )
                            Text(
                                text = buildString {
                                    append(formatQeroTime(msg.createdAt))
                                    if (msg.edited) append(" • upraveno")
                                },
                                fontSize = 9.5.sp,
                                color = if (isMine) Color.White.copy(alpha = 0.72f) else MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                }
            }
        }

        if (typingUsers.isNotEmpty()) {
            Text(
                text = "Píše…",
                fontSize = 11.5.sp,
                color = sem.accentBlue,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
            )
        }

        // Reply / Edit preview
        val previewMsg = editTarget ?: replyTarget
        if (previewMsg != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = (if (editTarget != null) "Úprava: " else "Odpověď: ") + previewMsg.text.take(60),
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Zrušit",
                    modifier = Modifier.size(16.dp).clickable {
                        replyTarget = null
                        editTarget = null
                    }
                )
            }
        }

        // Composer
        if (contact?.isDisabled == true) {
            Box(
                modifier = Modifier.fillMaxWidth().background(MiuixTheme.colorScheme.surfaceContainer).padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(contact.lockReason, fontSize = 12.sp, color = sem.danger)
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MiuixTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (sem.isDark) Color(0xFF0A0A0D) else Color.White, RoundedCornerShape(12.dp))
                        .border(1.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    if (draft.isEmpty()) Text("Napsat zprávu…", fontSize = 13.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f))
                    BasicTextField(
                        value = draft,
                        onValueChange = {
                            draft = it
                            if (it.isNotBlank()) manager.notifyTyping(chatId)
                        },
                        maxLines = 4,
                        textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 13.5.sp),
                        cursorBrush = SolidColor(sem.accentBlue),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(if (draft.isNotBlank()) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp))
                        .clickable(enabled = draft.isNotBlank() && !qero.sendingMessage) {
                            val textToSend = draft.trim()
                            val editing = editTarget
                            if (editing != null) {
                                manager.editMessage(chatId, editing.id, textToSend) { ok ->
                                    if (ok) {
                                        draft = ""
                                        editTarget = null
                                    }
                                }
                            } else {
                                manager.sendMessage(chatId, textToSend, replyTarget?.id) {
                                    draft = ""
                                    replyTarget = null
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (editTarget != null) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Odeslat",
                        tint = if (draft.isNotBlank()) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    // Message action sheet
    OverlayBottomSheet(
        show = actionMessage != null,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = { actionMessage = null }
    ) {
        val m = actionMessage ?: return@OverlayBottomSheet
        val isMine = m.authorId == myId
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(m.text.take(80), fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 2)
            SheetActionRow(Icons.AutoMirrored.Rounded.Reply, "Odpovědět") {
                replyTarget = m
                editTarget = null
                actionMessage = null
            }
            SheetActionRow(Icons.Rounded.ContentCopy, "Kopírovat text") {
                clipboard.setText(AnnotatedString(m.text))
                onNotify("Text zkopírován", false)
                actionMessage = null
            }
            if (isMine) {
                SheetActionRow(Icons.Rounded.Edit, "Upravit") {
                    editTarget = m
                    replyTarget = null
                    draft = m.text
                    actionMessage = null
                }
                SheetActionRow(Icons.Rounded.Delete, "Smazat", tint = sem.danger) {
                    manager.deleteMessage(chatId, m.id)
                    actionMessage = null
                }
            }
        }
    }
}

@Composable
private fun QeroFriendsSheet(
    show: Boolean,
    qero: QeroUiState,
    manager: QeroManager,
    onNotify: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    val clipboard = LocalClipboardManager.current
    var friendCodeInput by remember { mutableStateOf("") }

    OverlayBottomSheet(show = show, backgroundColor = sem.sheetBackground, onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Přátelé", fontSize = 18.sp, fontWeight = FontWeight.Black)

            val myCode = qero.user?.friendCode.orEmpty()
            if (myCode.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (sem.isDark) Color(0xFF121216) else Color(0xFFF4F6FA), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Tvůj kód přítele", fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        Text(myCode, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                .clickable {
                                    clipboard.setText(AnnotatedString(myCode))
                                    onNotify("Kód zkopírován", false)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Kopírovat", modifier = Modifier.size(16.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                                .clickable { manager.regenerateFriendCode() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Nový kód", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { QeroInput(friendCodeInput, { friendCodeInput = it }, "Kód přítele") }
                Button(
                    onClick = {
                        manager.sendFriendRequest(friendCodeInput) { ok -> if (ok) friendCodeInput = "" }
                    },
                    enabled = friendCodeInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColorsPrimary()
                ) {
                    Text("Přidat", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            if (qero.incomingRequests.isNotEmpty()) {
                Text("Příchozí žádosti", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                qero.incomingRequests.forEach { req ->
                    Row(
                        modifier = Modifier.fillMaxWidth().background(if (sem.isDark) Color(0xFF121216) else Color(0xFFF4F6FA), RoundedCornerShape(10.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(req.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Box(Modifier.size(30.dp).background(sem.positive.copy(alpha = 0.2f), RoundedCornerShape(8.dp)).clickable { manager.respondFriendRequest(req.id, true) }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Check, contentDescription = "Přijmout", tint = sem.positive, modifier = Modifier.size(16.dp))
                        }
                        Box(Modifier.size(30.dp).background(sem.danger.copy(alpha = 0.2f), RoundedCornerShape(8.dp)).clickable { manager.respondFriendRequest(req.id, false) }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Odmítnout", tint = sem.danger, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (qero.outgoingRequests.isNotEmpty()) {
                Text("Odeslané žádosti", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                qero.outgoingRequests.forEach { req ->
                    Row(
                        modifier = Modifier.fillMaxWidth().background(if (sem.isDark) Color(0xFF121216) else Color(0xFFF4F6FA), RoundedCornerShape(10.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(req.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("Zrušit", fontSize = 12.sp, color = sem.danger, modifier = Modifier.clickable { manager.cancelFriendRequest(req.id) })
                    }
                }
            }

            if (qero.contacts.isNotEmpty()) {
                Text("Seznam přátel", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                qero.contacts.forEach { c ->
                    Row(
                        modifier = Modifier.fillMaxWidth().background(if (sem.isDark) Color(0xFF121216) else Color(0xFFF4F6FA), RoundedCornerShape(10.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(c.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text(if (c.blocked) "Blokován" else c.status.label, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        }
                        Box(Modifier.size(30.dp).clickable { manager.setContactBlocked(c.id, !c.blocked) }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Block, contentDescription = "Blokovat", tint = if (c.blocked) sem.warning else MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.size(16.dp))
                        }
                        Box(Modifier.size(30.dp).clickable { manager.removeFriend(c.id) }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Odebrat", tint = sem.danger, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QeroChannelSheet(
    show: Boolean,
    qero: QeroUiState,
    editing: QeroChat?,
    manager: QeroManager,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    var name by remember(editing, show) { mutableStateOf(editing?.name.orEmpty()) }
    var icon by remember(editing, show) { mutableStateOf(editing?.icon.orEmpty()) }
    val targetContactId = editing?.contactId ?: qero.selectedContactId ?: qero.contacts.firstOrNull()?.id.orEmpty()

    OverlayBottomSheet(show = show, backgroundColor = sem.sheetBackground, onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (editing != null) "Upravit kanál" else "Nový kanál", fontSize = 18.sp, fontWeight = FontWeight.Black)
            QeroInput(name, { name = it }, "Název kanálu")
            QeroInput(icon, { icon = it }, "Emoji ikona (volitelné)")
            Button(
                onClick = {
                    val cleanIcon = icon.trim().ifBlank { null }
                    if (editing != null) {
                        manager.updateChat(editing.id, name.trim(), cleanIcon) { ok -> if (ok) onDismiss() }
                    } else if (targetContactId.isNotBlank()) {
                        manager.createChat(targetContactId, name.trim(), cleanIcon) { ok -> if (ok) onDismiss() }
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (editing != null) "Uložit" else "Vytvořit", color = Color.White, fontWeight = FontWeight.Bold)
            }
            if (editing != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(sem.danger.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .clickable {
                            manager.deleteChat(editing.id) { onDismiss() }
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Smazat kanál", color = sem.danger, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun QeroProfileSheet(
    show: Boolean,
    qero: QeroUiState,
    manager: QeroManager,
    onNotify: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sem = LocalStudentColors.current
    val me = qero.user ?: return
    var displayName by remember(me.name, show) { mutableStateOf(me.name) }
    var status by remember(me.status, show) { mutableStateOf(me.status) }
    var statusText by remember(me.statusText, show) { mutableStateOf(me.statusText.orEmpty()) }
    var oldPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }

    OverlayBottomSheet(show = show, backgroundColor = sem.sheetBackground, onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Profil Qero", fontSize = 18.sp, fontWeight = FontWeight.Black)
            QeroInput(displayName, { displayName = it }, "Zobrazované jméno")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QeroStatus.entries.forEach { st ->
                    val sel = status == st
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (sel) statusColor(st).copy(alpha = 0.25f) else MiuixTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(9.dp))
                            .border(1.dp, if (sel) statusColor(st) else Color.Transparent, RoundedCornerShape(9.dp))
                            .clickable { status = st }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(st.shortLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            QeroInput(statusText, { statusText = it }, "Vlastní status (volitelné)")
            Button(
                onClick = {
                    manager.updateProfile(displayName.trim(), status, statusText.trim().ifBlank { null }) { ok ->
                        if (ok) onNotify("Profil Qero uložen", false)
                    }
                },
                colors = ButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Uložit profil", color = Color.White, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(4.dp))
            Text("Změna hesla", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            QeroInput(oldPw, { oldPw = it }, "Aktuální heslo", isPassword = true)
            QeroInput(newPw, { newPw = it }, "Nové heslo (min. 8 znaků)", isPassword = true)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = oldPw.isNotBlank() && newPw.length >= 8) {
                        manager.changePassword(oldPw, newPw) { ok, msg ->
                            if (ok) {
                                oldPw = ""
                                newPw = ""
                            }
                            onNotify(msg ?: if (ok) "Heslo změněno" else "Změna hesla selhala", !ok)
                        }
                    },
                shape = RoundedCornerShape(10.dp),
                color = MiuixTheme.colorScheme.surfaceContainerHigh
            ) {
                Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text("Změnit heslo", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            if (qero.sessions.isNotEmpty()) {
                Text("Aktivní relace", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                qero.sessions.forEach { s ->
                    Row(
                        modifier = Modifier.fillMaxWidth().background(if (sem.isDark) Color(0xFF121216) else Color(0xFFF4F6FA), RoundedCornerShape(10.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(if (s.current) "Toto zařízení" else s.userAgent?.take(36).orEmpty().ifBlank { "Relace" }, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(formatQeroDate(s.lastUsedAt.ifBlank { s.createdAt }), fontSize = 10.5.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        }
                        if (!s.current) {
                            Text("Odhlásit", fontSize = 11.5.sp, color = sem.danger, modifier = Modifier.clickable { manager.revokeSession(s.id) })
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(sem.danger.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                    .clickable {
                        onDismiss()
                        manager.logout()
                    }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = sem.danger, modifier = Modifier.size(16.dp))
                    Text("Odhlásit z Qero", color = sem.danger, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun QeroInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false
) {
    val sem = LocalStudentColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (sem.isDark) Color(0xFF0A0A0D) else Color.White, RoundedCornerShape(10.dp))
            .border(1.dp, if (sem.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (value.isEmpty()) Text(placeholder, fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 13.sp),
            cursorBrush = SolidColor(sem.accentBlue),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MiuixTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    val sem = LocalStudentColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (sem.isDark) Color(0xFF121216) else Color(0xFFF4F6FA), RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tint)
    }
}
