package com.zororead.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.zororead.app.data.prefs.ReaderPrefsState
import com.zororead.app.data.social.FollowRow
import com.zororead.app.data.social.UserProfileRow
import com.zororead.app.data.stats.ReadingStatsState
import com.zororead.app.data.transfer.BookTransferRow
import com.zororead.app.ui.theme.InkSurface
import com.zororead.app.ui.theme.ZoroReadColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialScreen(
    prefs: ReaderPrefsState,
    booksCount: Int,
    currentlyReadingTitle: String?,
    currentlyReadingPct: Int,
    readingStats: ReadingStatsState = ReadingStatsState(),
    incomingRequests: List<FollowRow>,
    incomingTransfers: List<BookTransferRow> = emptyList(),
    downloadingTransferId: String? = null,
    transferProgress: Float = 0f,
    followers: List<FollowRow>,
    following: List<FollowRow>,
    directory: List<UserProfileRow>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onSaveProfile: (name: String, handle: String, bio: String, isPrivate: Boolean) -> Unit,
    onAcceptRequest: (FollowRow) -> Unit,
    onDeclineRequest: (FollowRow) -> Unit,
    onDownloadTransfer: (BookTransferRow) -> Unit = {},
    onFollowTarget: (UserProfileRow) -> Unit,
    onUnfollowTarget: (FollowRow) -> Unit,
    onMessageTarget: (UserProfileRow) -> Unit = {}
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showActivitySheet by remember { mutableStateOf(false) }
    var listModalTitle by remember { mutableStateOf<String?>(null) }
    var listModalRows by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    val badgeCount = incomingRequests.size + incomingTransfers.size

    val followingByTarget = remember(following) { following.associateBy { it.targetId } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 52.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Community", style = MaterialTheme.typography.displaySmall, color = ZoroReadColors.TextPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showActivitySheet = true }) {
                        Box {
                            Icon(Icons.Rounded.Notifications, "Activity", tint = ZoroReadColors.Accent)
                            if (badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(ZoroReadColors.Danger)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, "Refresh", tint = ZoroReadColors.Accent)
                    }
                }
            }
        }

        // My Profile Card (Instagram style)
        item {
            InkSurface(shape = RoundedCornerShape(24.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(ZoroReadColors.AccentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = prefs.chatDisplayName.take(2).uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = ZoroReadColors.Accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatBlock(count = booksCount, label = "Books") {}
                            StatBlock(count = followers.size, label = "Followers") {
                                listModalTitle = "Followers (${followers.size})"
                                listModalRows = followers.map { it.followerName to "@${it.followerHandle}" }
                            }
                            StatBlock(count = following.count { it.status == "accepted" }, label = "Following") {
                                val accepted = following.filter { it.status == "accepted" }
                                listModalTitle = "Following (${accepted.size})"
                                listModalRows = accepted.map { it.targetName to "@${it.targetHandle}" }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(prefs.chatDisplayName, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                                Icon(
                                    if (prefs.isPrivateAccount) Icons.Rounded.Lock else Icons.Rounded.Public,
                                    null,
                                    tint = ZoroReadColors.Accent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text("@${prefs.userHandle}", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Accent)
                            if (prefs.userBio.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(prefs.userBio, style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextSecondary)
                            }
                        }
                        InkSurface(
                            shape = RoundedCornerShape(50),
                            color = ZoroReadColors.CardAlt,
                            onClick = { showEditDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Edit, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Edit", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextPrimary)
                            }
                        }
                    }

                    if (!currentlyReadingTitle.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ZoroReadColors.CardAlt, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Reading: $currentlyReadingTitle • $currentlyReadingPct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZoroReadColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ZoroReadColors.CardAlt, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Streak: ${readingStats.streakDays}d", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Accent, fontWeight = FontWeight.Bold)
                        Text("Today: ${readingStats.todayMinutes}m", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                        Text("Total: ${readingStats.totalMinutes}m", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                        Text("${readingStats.totalPagesRead} pages", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                    }
                }
            }
        }

        // Incoming Shared Books (Temporary Server Drop -> Auto-Delete on Download)
        if (incomingTransfers.isNotEmpty()) {
            item {
                Text(
                    "SHARED BOOKS FOR YOU (${incomingTransfers.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZoroReadColors.Success,
                    fontWeight = FontWeight.Bold
                )
            }
            items(incomingTransfers, key = { "tr_${it.id}" }) { tr ->
                val isDl = downloadingTransferId == tr.id
                InkSurface(shape = RoundedCornerShape(18.dp), borderColor = ZoroReadColors.Success.copy(alpha = 0.45f)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CloudDownload, null, tint = ZoroReadColors.Success)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr.title, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("From @${tr.senderHandle} • ${tr.format} • Deletes from server after download", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                            }
                            Button(
                                onClick = { onDownloadTransfer(tr) },
                                enabled = downloadingTransferId == null,
                                colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Success, contentColor = Color(0xFF0A1610))
                            ) { Text(if (isDl) "..." else "Get", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                        }
                        if (isDl) {
                            LinearProgressIndicator(progress = { transferProgress }, modifier = Modifier.fillMaxWidth(), color = ZoroReadColors.Success)
                        }
                    }
                }
            }
        }

        // Incoming Follow Requests Inbox
        if (incomingRequests.isNotEmpty()) {
            item {
                Text(
                    "FOLLOW REQUESTS (${incomingRequests.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZoroReadColors.Accent,
                    fontWeight = FontWeight.Bold
                )
            }
            items(incomingRequests, key = { "req_${it.id}" }) { req ->
                InkSurface(shape = RoundedCornerShape(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ZoroReadColors.AccentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(req.followerName.take(2).uppercase(), color = ZoroReadColors.Accent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.followerName, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                            Text("@${req.followerHandle} wants to follow you", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                        }
                        IconButton(onClick = { onAcceptRequest(req) }) {
                            Icon(Icons.Rounded.Check, "Accept", tint = ZoroReadColors.Success)
                        }
                        IconButton(onClick = { onDeclineRequest(req) }) {
                            Icon(Icons.Rounded.Close, "Decline", tint = ZoroReadColors.Danger)
                        }
                    }
                }
            }
        }

        // Discover & Search Readers
        item {
            Spacer(Modifier.height(4.dp))
            Text("DISCOVER READERS", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextMuted)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search @handle or name...", color = ZoroReadColors.TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ZoroReadColors.Accent) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ZoroReadColors.Accent,
                    unfocusedBorderColor = ZoroReadColors.Border,
                    focusedTextColor = ZoroReadColors.TextPrimary,
                    unfocusedTextColor = ZoroReadColors.TextPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        val others = directory.filterNot { it.deviceId == prefs.deviceId }
        if (others.isEmpty()) {
            item {
                InkSurface(shape = RoundedCornerShape(16.dp)) {
                    Text(
                        "No other reader profiles found yet. Edit your profile or tap Refresh once friends join!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZoroReadColors.TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(others, key = { "u_${it.deviceId}" }) { user ->
                val relation = followingByTarget[user.deviceId]
                InkSurface(shape = RoundedCornerShape(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ZoroReadColors.CardAlt),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(user.displayName.take(2).uppercase(), color = ZoroReadColors.Accent, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(user.displayName, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (user.isPrivate) {
                                    Icon(Icons.Rounded.Lock, null, tint = ZoroReadColors.TextMuted, modifier = Modifier.size(13.dp))
                                }
                            }
                            Text("@${user.handle}", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Accent)
                            if (!user.currentlyReading.isNullOrBlank()) {
                                Text(
                                    "Reading: ${user.currentlyReading} (${user.readingProgress}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZoroReadColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (user.bio.isNotBlank()) {
                                Text(user.bio, style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        IconButton(onClick = { onMessageTarget(user) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Forum, "Direct message", tint = ZoroReadColors.Accent, modifier = Modifier.size(18.dp))
                        }
                        when (relation?.status) {
                            "accepted" -> TextButton(onClick = { onUnfollowTarget(relation) }) {
                                Text("Following", color = ZoroReadColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                            "pending" -> TextButton(onClick = { onUnfollowTarget(relation) }) {
                                Text("Requested", color = ZoroReadColors.Accent, style = MaterialTheme.typography.labelSmall)
                            }
                            else -> Button(
                                onClick = { onFollowTarget(user) },
                                colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B)),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(if (user.isPrivate) "Request" else "Follow", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showActivitySheet) {
        ModalBottomSheet(onDismissRequest = { showActivitySheet = false }, containerColor = ZoroReadColors.Card) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Activity & Notifications", style = MaterialTheme.typography.headlineSmall, color = ZoroReadColors.TextPrimary)
                if (incomingRequests.isEmpty() && incomingTransfers.isEmpty() && followers.isEmpty()) {
                    Text("All caught up! New follow requests & shared books will appear here.", color = ZoroReadColors.TextSecondary, modifier = Modifier.padding(vertical = 16.dp))
                } else {
                    incomingTransfers.forEach { tr ->
                        InkSurface(shape = RoundedCornerShape(14.dp), color = ZoroReadColors.CardAlt) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CloudDownload, null, tint = ZoroReadColors.Success)
                                Spacer(Modifier.width(8.dp))
                                Text("@${tr.senderHandle} sent \"${tr.title}\"", style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                TextButton(onClick = { showActivitySheet = false; onDownloadTransfer(tr) }) {
                                    Text("Get", color = ZoroReadColors.Success, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    incomingRequests.forEach { req ->
                        InkSurface(shape = RoundedCornerShape(14.dp), color = ZoroReadColors.CardAlt) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("@${req.followerHandle} wants to follow you", style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextPrimary, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onAcceptRequest(req) }) { Icon(Icons.Rounded.Check, "Accept", tint = ZoroReadColors.Success) }
                                IconButton(onClick = { onDeclineRequest(req) }) { Icon(Icons.Rounded.Close, "Decline", tint = ZoroReadColors.Danger) }
                            }
                        }
                    }
                    followers.take(5).forEach { f ->
                        Text("• ${f.followerName} (@${f.followerHandle}) follows you", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(prefs.chatDisplayName) }
        var handle by remember { mutableStateOf(prefs.userHandle) }
        var bio by remember { mutableStateOf(prefs.userBio) }
        var isPrivate by remember { mutableStateOf(prefs.isPrivateAccount) }

        Dialog(onDismissRequest = { showEditDialog = false }) {
            InkSurface(shape = RoundedCornerShape(24.dp), color = ZoroReadColors.Card) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Edit Profile", style = MaterialTheme.typography.headlineSmall, color = ZoroReadColors.TextPrimary)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("@handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio (favorite genres, vibe)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Private Account", style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextPrimary)
                            Text("Require approval for new followers", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                        }
                        Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showEditDialog = false }) { Text("Cancel", color = ZoroReadColors.TextSecondary) }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onSaveProfile(name, handle, bio, isPrivate)
                                showEditDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    listModalTitle?.let { title ->
        Dialog(onDismissRequest = { listModalTitle = null }) {
            InkSurface(shape = RoundedCornerShape(22.dp), color = ZoroReadColors.Card) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, color = ZoroReadColors.TextPrimary)
                    if (listModalRows.isEmpty()) {
                        Text("Nothing here yet.", color = ZoroReadColors.TextSecondary)
                    } else {
                        listModalRows.forEach { (dName, h) ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(dName, color = ZoroReadColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.width(8.dp))
                                Text(h, color = ZoroReadColors.Accent, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { listModalTitle = null }) { Text("Close", color = ZoroReadColors.Accent) }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBlock(count: Int, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("$count", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
    }
}
