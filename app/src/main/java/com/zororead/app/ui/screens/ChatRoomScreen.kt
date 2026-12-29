package com.zororead.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zororead.app.data.audio.AmbientTrack
import com.zororead.app.data.chat.ChatConnectionStatus
import com.zororead.app.data.db.ChatMessageEntity
import com.zororead.app.data.db.ChatRoomEntity
import com.zororead.app.ui.theme.InkSurface
import com.zororead.app.ui.theme.ZoroReadColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatRoomScreen(
    room: ChatRoomEntity,
    currentUser: String,
    messages: List<ChatMessageEntity>,
    blockedUsersLower: Set<String>,
    status: ChatConnectionStatus,
    onBack: () -> Unit,
    onSend: (text: String, isSpoiler: Boolean, replyTo: ChatMessageEntity?) -> Unit,
    onSaveTimeline: () -> Unit,
    onRequestDestroy: () -> Unit,
    onReport: (ChatMessageEntity) -> Unit,
    onBlockUser: (String) -> Unit,
    onViewProfile: (String) -> Unit = {},
    onShareReadingSpot: () -> Unit = {},
    onJumpToReadingSpot: (bookId: String?, pageOrChapter: Int) -> Unit = { _, _ -> },
    onBroadcastMusic: (AmbientTrack?) -> Unit = {},
    onPlaySyncedMusic: (AmbientTrack) -> Unit = {},
    onReact: (messageId: String, emoji: String, add: Boolean) -> Unit = { _, _, _ -> },
    activeAmbient: AmbientTrack? = null,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var draft by remember { mutableStateOf("") }
    var isSpoiler by remember { mutableStateOf(false) }
    var replyTo by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var musicMenuOpen by remember { mutableStateOf(false) }
    val visibleMessages = remember(messages, blockedUsersLower) {
        messages.filterNot {
            (!it.isSystemEvent && blockedUsersLower.contains(it.author.lowercase())) ||
                it.text.startsWith("[ZMUSIC:") || it.text.startsWith("[ZSYNC:") || it.text.startsWith("[ZREACT:")
        }
    }
    // Fold append-only [ZREACT:<msgId>|<emoji>|<1|0>] events into messageId -> (emoji -> set of authors)
    val reactionsByMsg = remember(messages) {
        val state = mutableMapOf<String, MutableMap<String, MutableSet<String>>>()
        messages.asSequence()
            .filter { it.isSystemEvent && it.text.startsWith("[ZREACT:") && it.text.endsWith("]") }
            .forEach { ev ->
                val parts = ev.text.removePrefix("[ZREACT:").removeSuffix("]").split("|")
                if (parts.size >= 2) {
                    val targetId = parts[0]
                    val emoji = parts[1]
                    val add = parts.getOrNull(2) != "0"
                    val perEmoji = state.getOrPut(targetId) { mutableMapOf() }
                    val users = perEmoji.getOrPut(emoji) { mutableSetOf() }
                    if (add) users.add(ev.author) else users.remove(ev.author)
                    if (users.isEmpty()) perEmoji.remove(emoji)
                }
            }
        state.mapValues { entry -> entry.value.mapValues { it.value.toSet() } }
    }
    // Extract latest buddy reading position & latest synced ambient track from room events
    val latestBuddySync = remember(messages) {
        messages.lastOrNull { it.isSystemEvent && it.text.startsWith("[ZSYNC:") }
    }
    val latestMusicEvent = remember(messages) {
        messages.lastOrNull { it.isSystemEvent && it.text.startsWith("[ZMUSIC:") }
    }
    val syncedTrack = remember(latestMusicEvent) {
        val id = latestMusicEvent?.text?.removePrefix("[ZMUSIC:")?.removeSuffix("]")?.trim()
        if (id == null || id == "STOP") null
        else AmbientTrack.entries.firstOrNull { it.id == id }
    }
    val listState = rememberLazyListState()
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZoroReadColors.Bg)
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ZoroReadColors.Card)
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = ZoroReadColors.TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (room.isPrivate) {
                        Icon(Icons.Rounded.Lock, "Private", tint = ZoroReadColors.Accent, modifier = Modifier.size(14.dp))
                    }
                    Text(
                        room.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ZoroReadColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                when {
                                    status.connected -> ZoroReadColors.Success
                                    status.isLiveMode -> ZoroReadColors.Accent
                                    else -> ZoroReadColors.TextMuted
                                }
                            )
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        status.statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZoroReadColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box {
                IconButton(onClick = { musicMenuOpen = true }) {
                    Icon(
                        Icons.Rounded.MusicNote,
                        "Sync Reading Music",
                        tint = if (activeAmbient != null || syncedTrack != null) ZoroReadColors.Accent else ZoroReadColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = musicMenuOpen,
                    onDismissRequest = { musicMenuOpen = false },
                    modifier = Modifier.background(ZoroReadColors.CardAlt)
                ) {
                    AmbientTrack.entries.forEach { tr ->
                        DropdownMenuItem(
                            text = { Text("Sync: ${tr.label}", color = ZoroReadColors.TextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.MusicNote, null, tint = ZoroReadColors.Accent) },
                            onClick = {
                                musicMenuOpen = false
                                onBroadcastMusic(tr)
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Stop synced music", color = ZoroReadColors.Danger) },
                        onClick = {
                            musicMenuOpen = false
                            onBroadcastMusic(null)
                        }
                    )
                }
            }
            IconButton(onClick = onShareReadingSpot) {
                Icon(Icons.AutoMirrored.Rounded.MenuBook, "Share my reading spot", tint = ZoroReadColors.Accent, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onSaveTimeline) {
                Icon(Icons.Rounded.BookmarkAdd, "Save Timeline", tint = ZoroReadColors.Accent, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = {
                val inviteText = buildString {
                    append("Join my ZoroRead book chat room: \"${room.title}\"")
                    room.inviteCode?.let { append("\nPrivate invite code: $it") }
                    if (room.isEphemeral) append("\n(Auto-deletes when the host finishes reading)")
                }
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, inviteText)
                }
                context.startActivity(Intent.createChooser(share, "Share room invite"))
            }) {
                Icon(Icons.Rounded.Share, "Share Invite", tint = ZoroReadColors.Accent, modifier = Modifier.size(20.dp))
            }
            if (room.isHost && room.isEphemeral) {
                IconButton(onClick = onRequestDestroy) {
                    Icon(Icons.Rounded.DeleteForever, "Close & Delete Room", tint = ZoroReadColors.Danger, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Room meta / invite code strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ZoroReadColors.CardAlt)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                buildString {
                    append(if (room.isPrivate) "Private room" else "Public room")
                    if (room.isEphemeral) append(" • Auto-deletes when reading ends")
                },
                style = MaterialTheme.typography.labelSmall,
                color = ZoroReadColors.TextSecondary
            )
            room.inviteCode?.let { code ->
                Text(
                    "CODE: $code (tap to copy)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ZoroReadColors.Accent,
                    modifier = Modifier.clickable {
                        clipboard.setText(AnnotatedString(code))
                        onShowToast("Copied invite code: $code")
                    }
                )
            }
        }

        // Buddy Read-Along Sync / Synced Music Strip
        if (latestBuddySync != null || syncedTrack != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ZoroReadColors.AccentSoft)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                latestBuddySync?.let { syncMsg ->
                    // Format: [ZSYNC:<author>|<pageOrChapter>|<label>]
                    val parts = syncMsg.text.removePrefix("[ZSYNC:").removeSuffix("]").split("|")
                    val syncAuthor = parts.getOrNull(0).orEmpty()
                    val syncIndex = parts.getOrNull(1)?.toIntOrNull() ?: 0
                    val syncLabel = parts.getOrNull(2).orEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onJumpToReadingSpot(room.bookId, syncIndex) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "📖 $syncAuthor is at $syncLabel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ZoroReadColors.TextPrimary
                        )
                        Text(
                            "Jump →",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ZoroReadColors.Accent
                        )
                    }
                }
                syncedTrack?.let { tr ->
                    val alreadyPlaying = activeAmbient == tr
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlaySyncedMusic(tr) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "🎵 Room vibe: ${tr.label}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ZoroReadColors.TextPrimary
                        )
                        Text(
                            if (alreadyPlaying) "Playing" else "Listen Together →",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (alreadyPlaying) ZoroReadColors.Success else ZoroReadColors.Accent
                        )
                    }
                }
            }
        }

        // Messages & timeline events
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (visibleMessages.isEmpty()) {
                item {
                    InkSurface(shape = RoundedCornerShape(16.dp)) {
                        Text(
                            "No messages in this room yet. Start discussing \"${room.title}\"!",
                            color = ZoroReadColors.TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            items(visibleMessages, key = { it.id }) { msg ->
                if (msg.isSystemEvent) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "${timeFmt.format(Date(msg.createdAt))} • ${msg.text}",
                            style = MaterialTheme.typography.labelSmall,
                            fontStyle = FontStyle.Italic,
                            color = ZoroReadColors.TextMuted
                        )
                    }
                    return@items
                }

                val isMine = msg.author.equals(currentUser, ignoreCase = true)
                var revealed by remember(msg.id) { mutableStateOf(!msg.isSpoiler) }
                var menuOpen by remember(msg.id) { mutableStateOf(false) }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                    Box {
                        InkSurface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isMine) ZoroReadColors.AccentSoft else ZoroReadColors.Card,
                            borderColor = if (isMine) ZoroReadColors.Accent.copy(alpha = 0.45f) else ZoroReadColors.Border,
                            onClick = {
                                if (!revealed) revealed = true else menuOpen = true
                            }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = msg.author,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMine) ZoroReadColors.Accent else Color(0xFF7CC4FA),
                                        modifier = if (!isMine) Modifier.clickable { onViewProfile(msg.author) } else Modifier
                                    )
                                    Text(
                                        text = timeFmt.format(Date(msg.createdAt)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZoroReadColors.TextMuted
                                    )
                                    if (msg.isLocalOnly) {
                                        Text(
                                            text = "local",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ZoroReadColors.TextMuted,
                                            fontStyle = FontStyle.Italic
                                        )
                                    }
                                }
                                if (!msg.replyPreview.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = msg.replyPreview,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ZoroReadColors.TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                if (!revealed) {
                                    Row(
                                        modifier = Modifier
                                            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Visibility, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Spoiler — tap to reveal", color = ZoroReadColors.Accent, style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ZoroReadColors.TextPrimary
                                    )
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            modifier = Modifier.background(ZoroReadColors.CardAlt)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("❤️", "😂", "🔥", "😮", "👍", "😢").forEach { em ->
                                    val mine = reactionsByMsg[msg.id]?.get(em)?.contains(currentUser) == true
                                    Text(
                                        text = em,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (mine) ZoroReadColors.AccentSoft else Color.Transparent)
                                            .clickable {
                                                menuOpen = false
                                                onReact(msg.id, em, !mine)
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            DropdownMenuItem(
                                text = { Text("Reply", color = ZoroReadColors.TextPrimary) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Reply, null, tint = ZoroReadColors.Accent) },
                                onClick = {
                                    menuOpen = false
                                    replyTo = msg
                                }
                            )
                            if (!isMine) {
                                DropdownMenuItem(
                                    text = { Text("View profile", color = ZoroReadColors.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.Person, null, tint = ZoroReadColors.Accent) },
                                    onClick = {
                                        menuOpen = false
                                        onViewProfile(msg.author)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Report spam/abuse", color = ZoroReadColors.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.Flag, null, tint = ZoroReadColors.Accent) },
                                    onClick = {
                                        menuOpen = false
                                        onReport(msg)
                                    }
                                )
                                    DropdownMenuItem(
                                    text = { Text("Block ${msg.author}", color = ZoroReadColors.Danger) },
                                    leadingIcon = { Icon(Icons.Rounded.Block, null, tint = ZoroReadColors.Danger) },
                                    onClick = {
                                        menuOpen = false
                                        onBlockUser(msg.author)
                                    }
                                )
                            }
                        }
                    }

                    val msgReactions = reactionsByMsg[msg.id].orEmpty()
                    if (msgReactions.isNotEmpty()) {
                        Spacer(Modifier.height(3.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            msgReactions.forEach { (emoji, authors) ->
                                val mine = authors.contains(currentUser)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (mine) ZoroReadColors.AccentSoft else ZoroReadColors.CardAlt)
                                        .clickable { onReact(msg.id, emoji, !mine) }
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(emoji, style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        "${authors.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (mine) ZoroReadColors.Accent else ZoroReadColors.TextSecondary,
                                        fontWeight = if (mine) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ZoroReadColors.Card)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            replyTo?.let { target ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .background(ZoroReadColors.CardAlt, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Replying to ${target.author}: ${target.text.take(40)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZoroReadColors.TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Rounded.Close,
                        "Cancel reply",
                        tint = ZoroReadColors.TextMuted,
                        modifier = Modifier.size(16.dp).clickable { replyTo = null }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { isSpoiler = !isSpoiler }) {
                    Icon(
                        if (isSpoiler) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        "Toggle spoiler tag",
                        tint = if (isSpoiler) ZoroReadColors.Accent else ZoroReadColors.TextMuted
                    )
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(
                            if (isSpoiler) "Write spoiler message..." else "Share your thoughts...",
                            color = ZoroReadColors.TextMuted
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZoroReadColors.Accent.copy(alpha = 0.5f),
                        unfocusedBorderColor = ZoroReadColors.Border,
                        focusedTextColor = ZoroReadColors.TextPrimary,
                        unfocusedTextColor = ZoroReadColors.TextPrimary
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        onSend(draft, isSpoiler, replyTo)
                        draft = ""
                        isSpoiler = false
                        replyTo = null
                    },
                    enabled = draft.isNotBlank()
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        "Send",
                        tint = if (draft.isNotBlank()) ZoroReadColors.Accent else ZoroReadColors.TextMuted
                    )
                }
            }
        }
    }
}
