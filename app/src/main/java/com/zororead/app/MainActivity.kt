package com.zororead.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zororead.app.data.db.BookEntity
import com.zororead.app.ui.MainViewModel
import com.zororead.app.ui.components.AuthDialog
import com.zororead.app.ui.components.ReadingAudioSheet
import com.zororead.app.ui.components.UpdateAvailableDialog
import com.zororead.app.ui.screens.ChatRoomScreen
import com.zororead.app.ui.screens.DiscoverScreen
import com.zororead.app.ui.screens.EpubReaderScreen
import com.zororead.app.ui.screens.LibraryScreen
import com.zororead.app.ui.screens.PdfReaderScreen
import com.zororead.app.ui.screens.RoomsScreen
import com.zororead.app.ui.screens.SavedTimelineScreen
import com.zororead.app.ui.screens.SettingsScreen
import com.zororead.app.ui.screens.SocialScreen
import com.zororead.app.ui.screens.WelcomeScreen
import com.zororead.app.ui.theme.InkSurface
import com.zororead.app.ui.theme.ZoroReadColors
import com.zororead.app.ui.theme.ZoroReadTheme
import com.zororead.app.ui.util.QuoteCardGenerator

private enum class ReadTab(val label: String, val icon: ImageVector) {
    LIBRARY("Library", Icons.AutoMirrored.Rounded.MenuBook),
    DISCOVER("Free", Icons.Rounded.Explore),
    ROOMS("Rooms", Icons.Rounded.Forum),
    SOCIAL("Social", Icons.Rounded.Group),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = application as ZoroReadApp
            val appPrefs by app.prefs.state.collectAsState()
            ZoroReadTheme(presetId = appPrefs.appThemeId) {
                ZoroReadRoot()
            }
        }
    }
}

@Composable
private fun ZoroReadRoot(vm: MainViewModel = viewModel()) {
    val prefs by vm.prefs.collectAsState()
    val books by vm.libraryBooks.collectAsState()
    val discover by vm.discover.collectAsState()
    val activeBook by vm.activeBook.collectAsState()
    val activeBookmarks by vm.activeBookmarks.collectAsState()
    val activeHighlights by vm.activeHighlights.collectAsState()
    val readingStats by vm.readingStats.collectAsState()
    val audioState by vm.audioState.collectAsState()
    val storageStats by vm.storageStats.collectAsState()
    val unreadCounts by vm.unreadCounts.collectAsState()
    val totalUnread = remember(unreadCounts) { unreadCounts.values.sum() }
    val incomingTransfers by vm.incomingTransfers.collectAsState()
    val isUploadingTransfer by vm.isUploadingTransfer.collectAsState()
    val downloadingTransferId by vm.downloadingTransferId.collectAsState()
    val transferProgress by vm.transferProgress.collectAsState()
    val finishedBook by vm.finishedBookCelebration.collectAsState()
    val localRooms by vm.localRooms.collectAsState()
    val publicRemoteRooms by vm.publicRemoteRooms.collectAsState()
    val savedArchives by vm.savedArchives.collectAsState()
    val activeRoom by vm.activeRoom.collectAsState()
    val activeMessages by vm.activeMessages.collectAsState()
    val activeArchive by vm.activeArchive.collectAsState()
    val pendingDestroyRoom by vm.pendingDestroyRoom.collectAsState()
    val blockedUsers by vm.blockedUsers.collectAsState()
    val chatStatus by vm.chatStatus.collectAsState()
    val incomingRequests by vm.incomingRequests.collectAsState()
    val followers by vm.followers.collectAsState()
    val following by vm.following.collectAsState()
    val readerDirectory by vm.readerDirectory.collectAsState()
    val socialSearchQuery by vm.socialSearchQuery.collectAsState()
    val viewedProfile by vm.viewedProfile.collectAsState()
    val authSession by vm.authSession.collectAsState()
    val isAuthBusy by vm.isAuthBusy.collectAsState()
    val authError by vm.authError.collectAsState()
    val availableUpdate by vm.availableUpdate.collectAsState()
    val isCheckingUpdate by vm.isCheckingUpdate.collectAsState()
    val updateStatusText by vm.updateStatusText.collectAsState()
    val isDownloadingUpdate by vm.isDownloadingUpdate.collectAsState()
    val updateDownloadProgress by vm.updateDownloadProgress.collectAsState()
    val downloadedUpdateApk by vm.downloadedUpdateApk.collectAsState()
    val updateDownloadError by vm.updateDownloadError.collectAsState()
    val toast by vm.toast.collectAsState()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var currentTab by remember { mutableStateOf(ReadTab.LIBRARY) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var bookToSend by remember { mutableStateOf<BookEntity?>(null) }
    var showWelcome by remember { mutableStateOf(prefs.showWelcomeScreen) }
    val blockedLower = remember(blockedUsers) { blockedUsers.map { it.usernameLower }.toSet() }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importLocalBook(uri)
    }

    val backupSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) vm.exportBackupToUri(uri)
    }

    val backupPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.restoreBackupFromUri(uri)
    }

    val mp3Picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.playLocalMp3Uri(uri)
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(showWelcome) {
        if (!showWelcome && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    BackHandler(enabled = activeArchive != null || activeRoom != null || activeBook != null || currentTab != ReadTab.LIBRARY) {
        when {
            activeArchive != null -> vm.closeArchive()
            activeRoom != null -> vm.closeChatRoom()
            activeBook != null -> vm.closeBook()
            else -> currentTab = ReadTab.LIBRARY
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZoroReadColors.Bg)
    ) {
        when {
            showWelcome -> {
                WelcomeScreen(
                    prefs = prefs,
                    onSelectAppTheme = vm::setAppThemeId,
                    onComplete = { name, handle, isPrivate, keepShowing ->
                        vm.saveMyProfile(name, handle, prefs.userBio, isPrivate)
                        vm.setShowWelcomeScreen(keepShowing)
                        showWelcome = false
                    }
                )
            }

            activeArchive != null -> {
                val arc = activeArchive!!
                SavedTimelineScreen(
                    archive = arc,
                    exportText = vm.formatArchiveAsText(arc),
                    onBack = vm::closeArchive,
                    onDelete = { vm.deleteArchive(arc.id) }
                )
            }

            activeRoom != null -> {
                val room = activeRoom!!
                ChatRoomScreen(
                    room = room,
                    currentUser = prefs.chatDisplayName,
                    messages = activeMessages,
                    blockedUsersLower = blockedLower,
                    status = chatStatus,
                    onBack = vm::closeChatRoom,
                    onSend = vm::sendChatMessage,
                    onSaveTimeline = { vm.saveRoomTimeline(room) },
                    onRequestDestroy = { vm.requestDestroyRoom(room) },
                    onReport = vm::reportMessage,
                    onBlockUser = vm::blockUser,
                    onViewProfile = vm::inspectProfileByName,
                    onShareReadingSpot = vm::shareMyReadingSpot,
                    onJumpToReadingSpot = vm::jumpToReadingSpot,
                    onBroadcastMusic = vm::broadcastRoomMusic,
                    onPlaySyncedMusic = vm::playAmbientTrack,
                    onReact = vm::toggleMessageReaction,
                    activeAmbient = audioState.activeAmbient,
                    onShowToast = vm::showToast
                )
            }

            activeBook != null -> {
                val book = activeBook!!
                if (book.format.equals("PDF", ignoreCase = true)) {
                    PdfReaderScreen(
                        book = book,
                        layoutMode = prefs.pdfLayoutMode,
                        colorMode = prefs.pdfColorMode,
                        keepScreenOn = prefs.pdfKeepScreenOn,
                        bookmarks = activeBookmarks,
                        highlights = activeHighlights,
                        dimmer = prefs.readerDimmer,
                        warmth = prefs.readerWarmth,
                        onBack = vm::closeBook,
                        onLayoutModeChange = vm::setPdfLayoutMode,
                        onColorModeChange = vm::setPdfColorMode,
                        onKeepScreenOnChange = vm::setPdfKeepScreenOn,
                        onDimmerChange = vm::setReaderDimmer,
                        onWarmthChange = vm::setReaderWarmth,
                        onProgressChanged = { ch, pg, total -> vm.saveBookProgress(book.id, ch, pg, total) },
                        onAddBookmark = { ch, pg, lbl, snip -> vm.addBookmark(book.id, ch, pg, lbl, snip) },
                        onDeleteBookmark = vm::deleteBookmark,
                        onAddHighlight = { ch, pIdx, chTitle, quote, note, color ->
                            vm.addHighlight(book.id, ch, pIdx, chTitle, quote, note, color)
                        },
                        onDeleteHighlight = vm::deleteHighlight,
                        onShareQuoteToChat = { quote, note -> vm.shareQuoteToBookChat(book, quote, note) },
                        onRecordReadingSeconds = vm::recordReadingSeconds,
                        onOpenMusic = { showAudioSheet = true },
                        isMusicPlaying = audioState.isPlaying,
                        onOpenChat = { vm.openChatRoom(book.chatRoomId, book.title, bookId = book.id) }
                    )
                } else {
                    EpubReaderScreen(
                        book = book,
                        prefs = prefs,
                        bookmarks = activeBookmarks,
                        highlights = activeHighlights,
                        onBack = vm::closeBook,
                        onProgressChanged = { ch, pg, total -> vm.saveBookProgress(book.id, ch, pg, total) },
                        onAddBookmark = { ch, pg, lbl, snip -> vm.addBookmark(book.id, ch, pg, lbl, snip) },
                        onDeleteBookmark = vm::deleteBookmark,
                        onAddHighlight = { ch, pIdx, chTitle, quote, note, color ->
                            vm.addHighlight(book.id, ch, pIdx, chTitle, quote, note, color)
                        },
                        onDeleteHighlight = vm::deleteHighlight,
                        onShareQuoteToChat = { quote, note -> vm.shareQuoteToBookChat(book, quote, note) },
                        onRecordReadingSeconds = vm::recordReadingSeconds,
                        onDefineWord = vm::defineWord,
                        onOpenMusic = { showAudioSheet = true },
                        isMusicPlaying = audioState.isPlaying,
                        onOpenChat = { vm.openChatRoom(book.chatRoomId, book.title, bookId = book.id) },
                        onThemeChange = vm::setReaderTheme,
                        onFontSizeChange = vm::setFontSize,
                        onLineHeightChange = vm::setLineHeight,
                        onSerifToggle = vm::setUseSerifFont,
                        onDimmerChange = vm::setReaderDimmer,
                        onWarmthChange = vm::setReaderWarmth,
                        onMarginChange = vm::setEpubMarginDp,
                        onJustifyToggle = vm::setEpubJustifyText,
                        onTtsSpeakingChanged = vm::setAudioDucked
                    )
                }
            }

            else -> {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(140)) togetherWith fadeOut(animationSpec = tween(100))
                    },
                    label = "zoroReadTab"
                ) { activeTab ->
                when (activeTab) {
                    ReadTab.LIBRARY -> LibraryScreen(
                        books = books,
                        readingStats = readingStats,
                        dailyGoalMinutes = prefs.dailyGoalMinutes,
                        isMusicPlaying = audioState.isPlaying,
                        onImportClick = {
                            filePicker.launch(arrayOf("application/pdf", "application/epub+zip", "text/plain", "*/*"))
                        },
                        onOpenMusic = { showAudioSheet = true },
                        onShareWrapped = {
                            val topBook = books.maxByOrNull { it.lastOpenedAt }?.title
                            val finished = books.count { it.progressPercent >= 100 }
                            QuoteCardGenerator.shareWrappedCard(
                                context = context,
                                readerName = prefs.chatDisplayName,
                                userHandle = prefs.userHandle,
                                booksCount = books.size,
                                finishedCount = finished,
                                totalMinutes = readingStats.totalMinutes,
                                streakDays = readingStats.streakDays,
                                bestStreakDays = readingStats.bestStreakDays,
                                totalPages = readingStats.totalPagesRead,
                                topBookTitle = topBook
                            )
                        },
                        onOpenBook = vm::openBook,
                        onOpenBookChat = { b -> vm.openChatRoom(b.chatRoomId, b.title, bookId = b.id) },
                        onSendBookDrop = { b -> bookToSend = b },
                        onToggleFavorite = vm::toggleFavorite,
                        onDeleteBook = vm::deleteBook,
                        onDownloadStarter = { starter -> vm.downloadAndOpenCatalogBook(starter, "EPUB") },
                        onExploreFree = { currentTab = ReadTab.DISCOVER }
                    )

                    ReadTab.DISCOVER -> DiscoverScreen(
                        state = discover,
                        onQueryChange = vm::onDiscoverQueryChange,
                        onTopicChange = vm::onDiscoverTopicChange,
                        onFormatFilterChange = vm::onDiscoverFormatFilterChange,
                        onSortModeChange = vm::onDiscoverSortModeChange,
                        onSearch = { vm.loadDiscover(1, append = false) },
                        onLoadMore = { discover.nextPage?.let { vm.loadDiscover(it, append = true) } },
                        onSelectBook = vm::selectCatalogBook,
                        onDownloadBook = { book, fmt -> vm.downloadAndOpenCatalogBook(book, fmt) },
                        onDiscussBook = { b -> vm.openChatRoom(b.chatRoomId, b.title) }
                    )

                    ReadTab.ROOMS -> RoomsScreen(
                        localRooms = localRooms,
                        publicRemoteRooms = publicRemoteRooms,
                        savedArchives = savedArchives,
                        books = books,
                        unreadCounts = unreadCounts,
                        isSupabaseReady = prefs.isSupabaseReady,
                        onOpenRoom = { id, title -> vm.openChatRoom(id, title) },
                        onOpenRoomEntity = vm::openRoomEntity,
                        onCreateRoom = vm::createAndOpenRoom,
                        onJoinByCode = vm::joinRoomByCode,
                        onOpenArchive = vm::openArchive,
                        onDeleteArchive = vm::deleteArchive
                    )

                    ReadTab.SOCIAL -> {
                        val latest = books.firstOrNull { it.lastOpenedAt > 0L }
                        SocialScreen(
                            prefs = prefs,
                            booksCount = books.size,
                            currentlyReadingTitle = latest?.title,
                            currentlyReadingPct = latest?.progressPercent ?: 0,
                            readingStats = readingStats,
                            incomingRequests = incomingRequests,
                            incomingTransfers = incomingTransfers,
                            downloadingTransferId = downloadingTransferId,
                            transferProgress = transferProgress,
                            followers = followers,
                            following = following,
                            directory = readerDirectory,
                            searchQuery = socialSearchQuery,
                            onSearchChange = vm::onSocialSearchChange,
                            onRefresh = {
                                vm.refreshSocial()
                                vm.refreshIncomingTransfers()
                            },
                            onSaveProfile = vm::saveMyProfile,
                            onAcceptRequest = vm::acceptFollowRequest,
                            onDeclineRequest = vm::removeFollow,
                            onDownloadTransfer = vm::downloadAndDeleteBookDrop,
                            onFollowTarget = vm::followTarget,
                            onUnfollowTarget = vm::removeFollow,
                            onMessageTarget = vm::openDirectMessage
                        )
                    }

                    ReadTab.SETTINGS -> SettingsScreen(
                        prefs = prefs,
                        blockedUsers = blockedUsers,
                        isSignedIn = authSession.isSignedIn,
                        signedInEmail = authSession.email,
                        updateStatusText = updateStatusText,
                        isCheckingUpdate = isCheckingUpdate,
                        booksSizeText = storageStats.first,
                        cacheSizeText = storageStats.second,
                        onClearCache = vm::clearAppCache,
                        onNameChange = vm::setChatDisplayName,
                        onOpenAuth = {
                            vm.clearAuthError()
                            showAuthDialog = true
                        },
                        onSignOut = vm::signOut,
                        onCheckUpdates = { vm.checkForUpdates(manual = true) },
                        onExportDriveBackup = { backupSaver.launch("ZoroRead-backup.json") },
                        onRestoreDriveBackup = { backupPicker.launch(arrayOf("application/json", "*/*")) },
                        onPushCloudBackup = vm::pushCloudBackup,
                        onPullCloudBackup = vm::pullCloudBackupByHandle,
                        onReaderThemeChange = vm::setReaderTheme,
                        onAppThemeChange = vm::setAppThemeId,
                        onDailyGoalChange = vm::setDailyGoalMinutes,
                        onToggleWelcomeScreen = vm::setShowWelcomeScreen,
                        onShareApp = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Check out ZoroRead (made by @I914900HX): https://github.com/THEZORTHIX/ZoroRead/releases/latest"
                                )
                            }
                            context.startActivity(Intent.createChooser(share, "Share ZoroRead"))
                        },
                        onUnblock = vm::unblockUser
                    )
                }
                }

                // Bottom floating pill navigation bar
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    InkSurface(
                        shape = RoundedCornerShape(30.dp),
                        color = ZoroReadColors.Card.copy(alpha = 0.96f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ReadTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) ZoroReadColors.AccentSoft else Color.Transparent)
                                        .clickable {
                                            if (currentTab != tab) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            currentTab = tab
                                            if (tab == ReadTab.SOCIAL) vm.refreshSocial()
                                            if (tab == ReadTab.SETTINGS) vm.refreshStorageStats()
                                        }
                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box {
                                        Icon(
                                            tab.icon,
                                            contentDescription = tab.label,
                                            tint = if (selected) ZoroReadColors.Accent else ZoroReadColors.TextMuted,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        if (tab == ReadTab.ROOMS && totalUnread > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .align(Alignment.TopEnd)
                                                    .clip(CircleShape)
                                                    .background(ZoroReadColors.Danger)
                                            )
                                        }
                                        if (tab == ReadTab.SOCIAL && (incomingRequests.isNotEmpty() || incomingTransfers.isNotEmpty())) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .align(Alignment.TopEnd)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(ZoroReadColors.Danger)
                                            )
                                        }
                                    }
                                    Text(
                                        tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ZoroReadColors.Accent else ZoroReadColors.TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Ephemeral auto-destroy confirmation dialog (save chat & timeline locally first!)
        pendingDestroyRoom?.let { room ->
            AlertDialog(
                onDismissRequest = vm::cancelPendingDestroy,
                containerColor = ZoroReadColors.Card,
                title = {
                    Text("Close ephemeral room?", color = ZoroReadColors.TextPrimary)
                },
                text = {
                    Text(
                        "\"${room.title}\" is set to auto-delete when you finish reading. Would you like to save the chat and timeline locally on your device before destroying the room?",
                        color = ZoroReadColors.TextSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { vm.confirmDestroyRoom(saveLocallyFirst = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                    ) { Text("Save & Close") }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = vm::cancelPendingDestroy) {
                            Text("Keep Open", color = ZoroReadColors.TextSecondary)
                        }
                        Spacer(Modifier.width(4.dp))
                        TextButton(onClick = { vm.confirmDestroyRoom(saveLocallyFirst = false) }) {
                            Text("Delete", color = ZoroReadColors.Danger)
                        }
                    }
                }
            )
        }

        viewedProfile?.let { profile ->
            val relation = following.firstOrNull { it.targetId == profile.deviceId }
            Dialog(onDismissRequest = vm::closeViewedProfile) {
                InkSurface(shape = RoundedCornerShape(24.dp), color = ZoroReadColors.Card) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(ZoroReadColors.AccentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                profile.displayName.take(2).uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = ZoroReadColors.Accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(profile.displayName, style = MaterialTheme.typography.headlineSmall, color = ZoroReadColors.TextPrimary)
                            if (profile.isPrivate) {
                                Icon(Icons.Rounded.Lock, null, tint = ZoroReadColors.TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text("@${profile.handle}", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Accent)
                        if (profile.bio.isNotBlank()) {
                            Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextSecondary)
                        }
                        if (!profile.currentlyReading.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .background(ZoroReadColors.CardAlt, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Reading: ${profile.currentlyReading} (${profile.readingProgress}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZoroReadColors.TextPrimary
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        if (profile.deviceId != prefs.deviceId) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                when (relation?.status) {
                                    "accepted" -> Button(
                                        onClick = { vm.removeFollow(relation) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.CardAlt, contentColor = ZoroReadColors.TextPrimary)
                                    ) { Text("Following") }
                                    "pending" -> Button(
                                        onClick = { vm.removeFollow(relation) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.CardAlt, contentColor = ZoroReadColors.Accent)
                                    ) { Text("Requested") }
                                    else -> Button(
                                        onClick = { vm.followTarget(profile) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                                    ) { Text(if (profile.isPrivate) "Send Request" else "Follow") }
                                }
                                TextButton(onClick = { vm.openDirectMessage(profile) }) {
                                    Text("Message", color = ZoroReadColors.Accent, fontWeight = FontWeight.SemiBold)
                                }
                                TextButton(onClick = {
                                    vm.blockUser(profile.displayName)
                                    vm.closeViewedProfile()
                                }) {
                                    Text("Block", color = ZoroReadColors.Danger)
                                }
                            }
                        }
                        TextButton(onClick = vm::closeViewedProfile) {
                            Text("Close", color = ZoroReadColors.TextSecondary)
                        }
                    }
                }
            }
        }

        if (showAudioSheet) {
            ReadingAudioSheet(
                audioState = audioState,
                onSelectAmbient = vm::playAmbientTrack,
                onPickLocalMp3 = { mp3Picker.launch(arrayOf("audio/*")) },
                onTogglePauseResume = vm::toggleAudioPauseResume,
                onVolumeChange = vm::setAudioVolume,
                onSleepTimerChange = vm::setAudioSleepTimer,
                onStop = vm::stopAudio,
                onDismiss = { showAudioSheet = false }
            )
        }

        bookToSend?.let { book ->
            var recipientHandle by remember(book.id) { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { if (!isUploadingTransfer) bookToSend = null },
                containerColor = ZoroReadColors.Card,
                title = { Text("Send Book to Friend", color = ZoroReadColors.TextPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "\"${book.title}\" (${book.format}) uploads temporarily to the server and is automatically deleted the instant your friend downloads it.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZoroReadColors.TextSecondary
                        )
                        OutlinedTextField(
                            value = recipientHandle,
                            onValueChange = { recipientHandle = it },
                            label = { Text("Friend's @handle") },
                            singleLine = true,
                            enabled = !isUploadingTransfer,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            vm.sendBookDropToFriend(book, recipientHandle) { ok ->
                                if (ok) bookToSend = null
                            }
                        },
                        enabled = !isUploadingTransfer && recipientHandle.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF161310))
                    ) { Text(if (isUploadingTransfer) "Uploading..." else "Send") }
                },
                dismissButton = {
                    TextButton(onClick = { bookToSend = null }, enabled = !isUploadingTransfer) {
                        Text("Cancel", color = ZoroReadColors.TextSecondary)
                    }
                }
            )
        }

        finishedBook?.let { doneBook ->
            AlertDialog(
                onDismissRequest = vm::dismissFinishedCelebration,
                containerColor = ZoroReadColors.Card,
                title = { Text("Book Finished! 🎉", color = ZoroReadColors.Accent) },
                text = {
                    Text(
                        "Awesome work finishing \"${doneBook.title}\"! Want to jump into the book's room to share your thoughts?",
                        color = ZoroReadColors.TextSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            vm.dismissFinishedCelebration()
                            vm.closeBook()
                            vm.openChatRoom(doneBook.chatRoomId, doneBook.title, bookId = doneBook.id)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF161310))
                    ) { Text("Discuss Book") }
                },
                dismissButton = {
                    TextButton(onClick = vm::dismissFinishedCelebration) {
                        Text("Close", color = ZoroReadColors.TextSecondary)
                    }
                }
            )
        }

        if (showAuthDialog) {
            AuthDialog(
                isBusy = isAuthBusy,
                errorText = authError,
                onSignIn = { em, pw -> vm.signInWithEmail(em, pw) { showAuthDialog = false } },
                onSignUp = { em, pw -> vm.signUpWithEmail(em, pw) { showAuthDialog = false } },
                onDismiss = {
                    vm.clearAuthError()
                    showAuthDialog = false
                }
            )
        }

        availableUpdate?.let { info ->
            UpdateAvailableDialog(
                info = info,
                isDownloading = isDownloadingUpdate,
                downloadProgress = updateDownloadProgress,
                downloadedApk = downloadedUpdateApk,
                downloadError = updateDownloadError,
                onStartDownload = vm::startUpdateDownload,
                onInstallApk = vm::installUpdateApk,
                onOpenInBrowser = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl)))
                    }
                },
                onDismiss = vm::dismissUpdateDialog
            )
        }

        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = 20.dp, end = 20.dp)
        ) {
            toast?.let { msg ->
                InkSurface(
                    shape = RoundedCornerShape(50),
                    color = ZoroReadColors.CardAlt,
                    borderColor = ZoroReadColors.Accent.copy(alpha = 0.6f)
                ) {
                    Text(
                        msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZoroReadColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
