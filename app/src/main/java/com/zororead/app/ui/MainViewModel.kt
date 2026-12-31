package com.zororead.app.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zororead.app.ZoroReadApp
import com.zororead.app.data.audio.AmbientTrack
import com.zororead.app.data.audio.AudioPlayerState
import com.zororead.app.data.auth.AuthSessionState
import com.zororead.app.data.backup.BackupCrypto
import com.zororead.app.data.backup.BackupManager
import com.zororead.app.data.books.BookDownloadManager
import com.zororead.app.data.books.LocalBookImporter
import com.zororead.app.data.chat.ChatConnectionStatus
import com.zororead.app.data.db.BlockedUserEntity
import com.zororead.app.data.db.BookEntity
import com.zororead.app.data.db.BookmarkEntity
import com.zororead.app.data.db.ChatMessageEntity
import com.zororead.app.data.db.ChatRoomEntity
import com.zororead.app.data.db.ChatRoomSummary
import com.zororead.app.data.db.HighlightEntity
import com.zororead.app.data.db.SavedChatArchiveEntity
import com.zororead.app.data.dictionary.DictionaryEntry
import com.zororead.app.data.notify.ZoroReadNotifier
import com.zororead.app.data.prefs.PdfColorMode
import com.zororead.app.data.prefs.PdfLayoutMode
import com.zororead.app.data.prefs.ReaderPrefsState
import com.zororead.app.data.prefs.ReaderTheme
import com.zororead.app.data.social.CloudBackupRow
import com.zororead.app.data.social.FollowRow
import com.zororead.app.data.social.UserProfileRow
import com.zororead.app.data.stats.ReadingStatsState
import com.zororead.app.data.transfer.BookTransferRow
import com.zororead.app.data.update.ApkUpdateInstaller
import com.zororead.app.data.update.AppUpdateChecker
import com.zororead.app.data.update.UpdateCheckResult
import com.zororead.app.data.update.UpdateInfo
import com.zororead.catalog.CatalogBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class BookFormatFilter(val label: String) {
    ALL("All Formats"),
    FREE_ONLY("Free Only"),
    EPUB("EPUB"),
    PDF("PDF")
}

enum class BookSortMode(val label: String) {
    RELEVANCE("Relevance"),
    POPULAR("Popular"),
    ALPHA("A–Z"),
    NEWEST("Newest"),
    OLDEST("Oldest")
}

data class DiscoverUiState(
    val query: String = "",
    val topic: String = "All",
    val formatFilter: BookFormatFilter = BookFormatFilter.ALL,
    val sortMode: BookSortMode = BookSortMode.RELEVANCE,
    val books: List<CatalogBook> = emptyList(),
    val isLoading: Boolean = false,
    val nextPage: Int? = null,
    val error: String? = null,
    val downloadingBookId: String? = null,
    val downloadProgress: Float = 0f,
    val selectedBook: CatalogBook? = null
) {
    val visibleBooks: List<CatalogBook>
        get() {
            val filtered = when (formatFilter) {
                BookFormatFilter.ALL -> books
                BookFormatFilter.FREE_ONLY -> books.filter { it.bestDownloadUrl != null }
                BookFormatFilter.EPUB -> books.filter { it.hasEpub }
                BookFormatFilter.PDF -> books.filter { it.hasPdf }
            }
            return when (sortMode) {
                BookSortMode.RELEVANCE -> filtered
                BookSortMode.POPULAR -> filtered.sortedByDescending { it.downloadCount }
                BookSortMode.ALPHA -> filtered.sortedBy { it.title.lowercase() }
                BookSortMode.NEWEST -> filtered.sortedByDescending { it.publishYear ?: 0 }
                BookSortMode.OLDEST -> filtered.sortedBy { it.publishYear ?: Int.MAX_VALUE }
            }
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ZoroReadApp
    private val dao = app.database.bookDao()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val prefs: StateFlow<ReaderPrefsState> = app.prefs.state

    val libraryBooks: StateFlow<List<BookEntity>> = dao.observeBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val localRooms: StateFlow<List<ChatRoomEntity>> = dao.observeRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val roomSummaries: StateFlow<List<ChatRoomSummary>> = dao.observeRoomSummaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedArchives: StateFlow<List<SavedChatArchiveEntity>> = dao.observeArchives()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val blockedUsers: StateFlow<List<BlockedUserEntity>> = dao.observeBlockedUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val chatStatus: StateFlow<ChatConnectionStatus> = app.supabase.status
    val authSession: StateFlow<AuthSessionState> = app.auth.session
    val readingStats: StateFlow<ReadingStatsState> = app.readingStats.state
    val audioState: StateFlow<AudioPlayerState> = app.audioEngine.state

    val unreadCounts: StateFlow<Map<String, Int>> = combine(
        dao.observeAllMessagesMeta(),
        app.readState.lastReadByRoom,
        app.prefs.state
    ) { metas, lastReadMap, p ->
        val myName = p.chatDisplayName
        val counts = mutableMapOf<String, Int>()
        metas.forEach { m ->
            if (m.isSystemEvent) return@forEach
            if (m.text.startsWith("[ZSYNC:") || m.text.startsWith("[ZMUSIC:") || m.text.startsWith("[ZREACT:")) return@forEach
            if (m.author.equals(myName, ignoreCase = true)) return@forEach
            val lastSeen = lastReadMap[m.roomId] ?: 0L
            if (m.createdAt > lastSeen) {
                counts[m.roomId] = (counts[m.roomId] ?: 0) + 1
            }
        }
        counts
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _storageStats = MutableStateFlow("Calculating..." to "Calculating...")
    val storageStats: StateFlow<Pair<String, String>> = _storageStats.asStateFlow()

    private val _incomingTransfers = MutableStateFlow<List<BookTransferRow>>(emptyList())
    val incomingTransfers: StateFlow<List<BookTransferRow>> = _incomingTransfers.asStateFlow()
    private val _isUploadingTransfer = MutableStateFlow(false)
    val isUploadingTransfer: StateFlow<Boolean> = _isUploadingTransfer.asStateFlow()
    private val _downloadingTransferId = MutableStateFlow<String?>(null)
    val downloadingTransferId: StateFlow<String?> = _downloadingTransferId.asStateFlow()
    private val _transferProgress = MutableStateFlow(0f)
    val transferProgress: StateFlow<Float> = _transferProgress.asStateFlow()
    private val _finishedBookCelebration = MutableStateFlow<BookEntity?>(null)
    val finishedBookCelebration: StateFlow<BookEntity?> = _finishedBookCelebration.asStateFlow()
    private val celebratedBookIds = mutableSetOf<String>()

    private val _isAuthBusy = MutableStateFlow(false)
    val isAuthBusy: StateFlow<Boolean> = _isAuthBusy.asStateFlow()
    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _availableUpdate = MutableStateFlow<UpdateInfo?>(null)
    val availableUpdate: StateFlow<UpdateInfo?> = _availableUpdate.asStateFlow()
    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()
    private val _updateStatusText = MutableStateFlow("ZoroRead v${AppUpdateChecker.CURRENT_VERSION} • Tap to check GitHub")
    val updateStatusText: StateFlow<String> = _updateStatusText.asStateFlow()
    private val _isDownloadingUpdate = MutableStateFlow(false)
    val isDownloadingUpdate: StateFlow<Boolean> = _isDownloadingUpdate.asStateFlow()
    private val _updateDownloadProgress = MutableStateFlow(0f)
    val updateDownloadProgress: StateFlow<Float> = _updateDownloadProgress.asStateFlow()
    private val _downloadedUpdateApk = MutableStateFlow<File?>(null)
    val downloadedUpdateApk: StateFlow<File?> = _downloadedUpdateApk.asStateFlow()
    private val _updateDownloadError = MutableStateFlow<String?>(null)
    val updateDownloadError: StateFlow<String?> = _updateDownloadError.asStateFlow()

    private val _discover = MutableStateFlow(DiscoverUiState())
    val discover: StateFlow<DiscoverUiState> = _discover.asStateFlow()

    private val _activeBook = MutableStateFlow<BookEntity?>(null)
    val activeBook: StateFlow<BookEntity?> = _activeBook.asStateFlow()

    private val _activeBookmarks = MutableStateFlow<List<BookmarkEntity>>(emptyList())
    val activeBookmarks: StateFlow<List<BookmarkEntity>> = _activeBookmarks.asStateFlow()

    private val _activeHighlights = MutableStateFlow<List<HighlightEntity>>(emptyList())
    val activeHighlights: StateFlow<List<HighlightEntity>> = _activeHighlights.asStateFlow()

    private val _activeRoom = MutableStateFlow<ChatRoomEntity?>(null)
    val activeRoom: StateFlow<ChatRoomEntity?> = _activeRoom.asStateFlow()

    private val _activeMessages = MutableStateFlow<List<ChatMessageEntity>>(emptyList())
    val activeMessages: StateFlow<List<ChatMessageEntity>> = _activeMessages.asStateFlow()

    private val _activeArchive = MutableStateFlow<SavedChatArchiveEntity?>(null)
    val activeArchive: StateFlow<SavedChatArchiveEntity?> = _activeArchive.asStateFlow()

    private val _pendingDestroyRoom = MutableStateFlow<ChatRoomEntity?>(null)
    val pendingDestroyRoom: StateFlow<ChatRoomEntity?> = _pendingDestroyRoom.asStateFlow()

    private val _publicRemoteRooms = MutableStateFlow<List<ChatRoomEntity>>(emptyList())
    val publicRemoteRooms: StateFlow<List<ChatRoomEntity>> = _publicRemoteRooms.asStateFlow()

    private val _incomingRequests = MutableStateFlow<List<FollowRow>>(emptyList())
    val incomingRequests: StateFlow<List<FollowRow>> = _incomingRequests.asStateFlow()

    private val _followers = MutableStateFlow<List<FollowRow>>(emptyList())
    val followers: StateFlow<List<FollowRow>> = _followers.asStateFlow()

    private val _following = MutableStateFlow<List<FollowRow>>(emptyList())
    val following: StateFlow<List<FollowRow>> = _following.asStateFlow()

    private val _readerDirectory = MutableStateFlow<List<UserProfileRow>>(emptyList())
    val readerDirectory: StateFlow<List<UserProfileRow>> = _readerDirectory.asStateFlow()

    private val _socialSearchQuery = MutableStateFlow("")
    val socialSearchQuery: StateFlow<String> = _socialSearchQuery.asStateFlow()

    private val _viewedProfile = MutableStateFlow<UserProfileRow?>(null)
    val viewedProfile: StateFlow<UserProfileRow?> = _viewedProfile.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    private var discoverSearchJob: Job? = null
    private var bookmarksJob: Job? = null
    private var highlightsJob: Job? = null
    private var roomMessagesJob: Job? = null
    private var roomPollJob: Job? = null
    private val topicCache = mutableMapOf<String, List<CatalogBook>>()
    private val searchCache = mutableMapOf<String, List<CatalogBook>>()

    init {
        loadDiscover(page = 1, append = false)
        seedDefaultRoomsIfEmpty()
        refreshPublicRooms()
        syncMyProfile()
        refreshSocial()
        refreshIncomingTransfers()
        checkForUpdates(manual = false)
    }

    private fun seedDefaultRoomsIfEmpty() {
        viewModelScope.launch(Dispatchers.IO) {
            if (dao.getRoom(GENERAL_ROOM_ID) == null) {
                dao.upsertRoom(
                    ChatRoomEntity(
                        roomId = GENERAL_ROOM_ID,
                        title = "General Book Lounge",
                        isPrivate = false,
                        isEphemeral = false,
                        isHost = false,
                        hostName = "ZoroRead",
                        createdAt = 1_700_000_000_000L
                    )
                )
            }
            dao.upsertMessage(
                ChatMessageEntity(
                    id = "welcome-general-lounge",
                    roomId = GENERAL_ROOM_ID,
                    roomTitle = "General Book Lounge",
                    author = "ZoroRead",
                    text = "Welcome to the General Book Lounge! Discuss plots, hot takes, and recommendations openly. Use the Spoiler toggle for plot twists, and tap any message to reply, report, or block spam.",
                    isSpoiler = false,
                    isSystemEvent = false,
                    createdAt = 1_700_000_000_000L,
                    isLocalOnly = true
                )
            )
        }
    }

    fun showToast(msg: String) {
        _toast.value = msg
        viewModelScope.launch {
            delay(2800L)
            if (_toast.value == msg) _toast.value = null
        }
    }

    // ---- Instant Book Search (OpenLibrary ~1.8s + parallel Gutendex merge) ----
    fun onDiscoverQueryChange(query: String) {
        _discover.update { it.copy(query = query) }
        discoverSearchJob?.cancel()
        discoverSearchJob = viewModelScope.launch {
            delay(160L)
            runDiscoverFetch(page = 1, append = false)
        }
    }

    fun onDiscoverTopicChange(topic: String) {
        _discover.update { it.copy(topic = topic) }
        discoverSearchJob?.cancel()
        discoverSearchJob = viewModelScope.launch {
            runDiscoverFetch(page = 1, append = false)
        }
    }

    fun onDiscoverFormatFilterChange(filter: BookFormatFilter) {
        _discover.update { it.copy(formatFilter = filter) }
    }

    fun onDiscoverSortModeChange(mode: BookSortMode) {
        _discover.update { it.copy(sortMode = mode) }
    }

    fun loadDiscover(page: Int = 1, append: Boolean = false) {
        discoverSearchJob?.cancel()
        discoverSearchJob = viewModelScope.launch {
            runDiscoverFetch(page = page, append = append)
        }
    }

    private suspend fun runDiscoverFetch(page: Int, append: Boolean) {
        val snapshot = _discover.value
        val query = snapshot.query.trim()
        val topic = snapshot.topic

        if (query.isEmpty()) {
            // Serve cached topic instantly if already loaded
            if (!append && page == 1) {
                topicCache[topic]?.let { cached ->
                    _discover.update { it.copy(books = cached, isLoading = false, error = null) }
                    return
                }
            }
            _discover.update { it.copy(isLoading = true, error = null) }
            val offset = (page - 1) * 24
            val result = withContext(Dispatchers.IO) {
                app.openLibrary.browseSubject(topic = topic, limit = 24, offset = offset)
            }
            if (_discover.value.query.trim() != query || _discover.value.topic != topic) return
            if (!append && page == 1 && result.books.isNotEmpty()) {
                topicCache[topic] = result.books
            }
            _discover.update { state ->
                val combined = if (append) (state.books + result.books).distinctBy { it.id } else result.books
                state.copy(
                    books = combined,
                    nextPage = result.nextPage,
                    isLoading = false,
                    error = if (combined.isEmpty()) result.error else null
                )
            }
            return
        }

        // Instant cached search hit (e.g. while backspacing)
        val cacheKey = query.lowercase()
        searchCache[cacheKey]?.let { cached ->
            _discover.update { it.copy(books = cached, nextPage = null, isLoading = false, error = null) }
            return
        }

        _discover.update { it.copy(isLoading = true, error = null) }
        val olPage = withContext(Dispatchers.IO) {
            app.openLibrary.search(query, limit = 24)
        }
        if (_discover.value.query.trim() != query) return
        if (olPage.books.isNotEmpty()) {
            searchCache[cacheKey] = olPage.books
        }
        _discover.update { state ->
            state.copy(
                books = olPage.books,
                nextPage = null,
                isLoading = false,
                error = if (olPage.books.isEmpty()) (olPage.error ?: "No books found for \"$query\".") else null
            )
        }
    }

    fun selectCatalogBook(book: CatalogBook?) {
        _discover.update { it.copy(selectedBook = book) }
    }

    fun downloadAndOpenCatalogBook(book: CatalogBook, preferredFormat: String? = null) {
        viewModelScope.launch {
            val existing = dao.getBook(book.id)
            if (existing != null && File(existing.filePath).exists() &&
                (preferredFormat == null || existing.format.equals(preferredFormat, true))
            ) {
                _discover.update { it.copy(selectedBook = null) }
                openBook(existing)
                return@launch
            }
            if (book.bestDownloadUrl == null) {
                showToast("This edition isn't free to download yet — try another result or upload a PDF.")
                return@launch
            }
            _discover.update { it.copy(downloadingBookId = book.id, downloadProgress = 0f) }
            val res = BookDownloadManager.download(app, book, preferredFormat = preferredFormat) { p ->
                _discover.update { it.copy(downloadProgress = p) }
            }
            _discover.update { it.copy(downloadingBookId = null, downloadProgress = 0f) }
            res.onSuccess { entity ->
                dao.upsertBook(entity)
                _discover.update { it.copy(selectedBook = null) }
                showToast("Added \"${entity.title}\" to Library")
                openBook(entity)
            }.onFailure { err ->
                showToast("Download failed: ${err.message}")
            }
        }
    }

    // ---- Local Upload & Library ----
    fun importLocalBook(uri: Uri) {
        viewModelScope.launch {
            showToast("Importing book...")
            val res = LocalBookImporter.importUri(app, uri)
            res.onSuccess { entity ->
                dao.upsertBook(entity)
                showToast("Imported \"${entity.title}\"")
                openBook(entity)
            }.onFailure { err ->
                showToast("Import failed: ${err.message}")
            }
        }
    }

    fun toggleFavorite(book: BookEntity) {
        viewModelScope.launch {
            dao.setFavorite(book.id, !book.isFavorite)
            if (_activeBook.value?.id == book.id) {
                _activeBook.value = _activeBook.value?.copy(isFavorite = !book.isFavorite)
            }
        }
    }

    fun deleteBook(book: BookEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { File(book.filePath).delete() }
            }
            dao.deleteBook(book.id)
            showToast("Removed \"${book.title}\"")
        }
    }

    // ---- Reader & Bookmarks ----
    fun openBook(book: BookEntity) {
        _activeBook.value = book
        bookmarksJob?.cancel()
        highlightsJob?.cancel()
        bookmarksJob = viewModelScope.launch {
            dao.observeBookmarks(book.id).collect { list ->
                _activeBookmarks.value = list
            }
        }
        highlightsJob = viewModelScope.launch {
            dao.observeHighlights(book.id).collect { list ->
                _activeHighlights.value = list
            }
        }
        viewModelScope.launch {
            dao.updateProgress(
                id = book.id,
                chapter = book.currentChapter,
                page = book.currentPage,
                totalPages = book.totalPages,
                progressPercent = book.progressPercent
            )
        }
    }

    fun closeBook() {
        val current = _activeBook.value
        bookmarksJob?.cancel()
        highlightsJob?.cancel()
        _activeBook.value = null
        if (current != null) {
            viewModelScope.launch {
                val ephemeral = dao.findActiveEphemeralRoomForBook(current.id)
                if (ephemeral != null) {
                    _pendingDestroyRoom.value = ephemeral
                }
            }
        }
    }

    fun recordReadingSeconds(seconds: Int) {
        app.readingStats.recordReadingSeconds(seconds)
    }

    fun addHighlight(
        bookId: String,
        chapterIndex: Int,
        paragraphIndex: Int,
        chapterTitle: String,
        quoteText: String,
        note: String?,
        colorKey: String
    ) {
        viewModelScope.launch {
            dao.insertHighlight(
                HighlightEntity(
                    bookId = bookId,
                    chapterIndex = chapterIndex,
                    paragraphIndex = paragraphIndex,
                    chapterTitle = chapterTitle,
                    quoteText = quoteText,
                    note = note,
                    colorKey = colorKey
                )
            )
            showToast("Quote highlighted!")
        }
    }

    fun deleteHighlight(id: Long) {
        viewModelScope.launch {
            dao.deleteHighlight(id)
        }
    }

    fun shareQuoteToBookChat(book: BookEntity, quote: String, note: String?) {
        val formatted = buildString {
            append("\"$quote\"")
            if (!note.isNullOrBlank()) append("\n\n— $note")
        }
        openChatRoom(book.chatRoomId, book.title, bookId = book.id)
        viewModelScope.launch {
            delay(250L)
            sendChatMessage(formatted, isSpoiler = false, replyTo = null)
            showToast("Shared quote to ${book.title} chat!")
        }
    }

    fun saveBookProgress(bookId: String, chapter: Int, page: Int, totalPages: Int) {
        val safeTotal = totalPages.coerceAtLeast(1)
        val pct = (((page + 1).toFloat() / safeTotal.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val prevBook = _activeBook.value
        val prevPage = prevBook?.currentPage ?: page
        val prevPct = prevBook?.progressPercent ?: pct
        if (page != prevPage) {
            app.readingStats.incrementPageTurn()
        }
        if (pct == 100 && prevPct < 100 && safeTotal >= 2 && celebratedBookIds.add(bookId)) {
            _finishedBookCelebration.value = prevBook?.copy(progressPercent = 100)
        }
        viewModelScope.launch {
            dao.updateProgress(
                id = bookId,
                chapter = chapter,
                page = page,
                totalPages = safeTotal,
                progressPercent = pct
            )
        }
        _activeBook.update { cur ->
            if (cur?.id == bookId) cur.copy(
                currentChapter = chapter,
                currentPage = page,
                totalPages = safeTotal,
                progressPercent = pct
            ) else cur
        }
    }

    fun addBookmark(bookId: String, chapterIndex: Int, pageIndex: Int, label: String, snippet: String? = null) {
        viewModelScope.launch {
            dao.insertBookmark(
                BookmarkEntity(
                    bookId = bookId,
                    chapterIndex = chapterIndex,
                    pageIndex = pageIndex,
                    label = label,
                    snippet = snippet
                )
            )
            showToast("Bookmark saved")
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            dao.deleteBookmark(id)
        }
    }

    // ---- Supabase Inbuilt Rooms + Private + Ephemeral + Local Timelines ----
    fun refreshPublicRooms() {
        val p = app.prefs.state.value
        if (!p.isSupabaseReady) return
        viewModelScope.launch {
            val remote = withContext(Dispatchers.IO) {
                app.supabase.fetchPublicRooms(p.activeSupabaseUrl, p.activeSupabaseKey)
            }
            _publicRemoteRooms.value = remote
        }
    }

    fun createAndOpenRoom(
        title: String,
        isPrivate: Boolean,
        isEphemeral: Boolean,
        linkedBookId: String? = null
    ) {
        val cleanTitle = title.trim().ifBlank { "Book Discussion" }
        val p = app.prefs.state.value
        val inviteCode = if (isPrivate) generateInviteCode() else null
        val slug = cleanTitle.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(28)
        val roomId = if (isPrivate || isEphemeral) {
            "${slug.ifBlank { "room" }}-${UUID.randomUUID().toString().take(6)}"
        } else {
            slug.ifBlank { "room-${UUID.randomUUID().toString().take(6)}" }
        }
        val room = ChatRoomEntity(
            roomId = roomId,
            title = cleanTitle,
            isPrivate = isPrivate,
            inviteCode = inviteCode,
            isEphemeral = isEphemeral,
            isHost = true,
            hostName = p.chatDisplayName,
            hostDeviceId = p.deviceId,
            bookId = linkedBookId,
            createdAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            dao.upsertRoom(room)
            val createdEvent = ChatMessageEntity(
                id = UUID.randomUUID().toString(),
                roomId = room.roomId,
                roomTitle = room.title,
                author = "Timeline",
                text = buildString {
                    append("${p.chatDisplayName} created this ")
                    if (isPrivate) append("private ") else append("public ")
                    if (isEphemeral) append("ephemeral ")
                    append("room")
                    if (inviteCode != null) append(" (code: $inviteCode)")
                },
                isSystemEvent = true,
                createdAt = room.createdAt,
                isLocalOnly = !p.isSupabaseReady
            )
            dao.upsertMessage(createdEvent)
            if (p.isSupabaseReady) {
                withContext(Dispatchers.IO) {
                    app.supabase.upsertRoom(p.activeSupabaseUrl, p.activeSupabaseKey, room)
                    app.supabase.sendMessage(p.activeSupabaseUrl, p.activeSupabaseKey, createdEvent)
                }
            }
            openRoomEntity(room)
        }
    }

    fun joinRoomByCode(code: String) {
        val clean = code.trim().uppercase()
        if (clean.length < 4) {
            showToast("Enter a valid invite code")
            return
        }
        val p = app.prefs.state.value
        viewModelScope.launch {
            val foundLocal = dao.getRoomByInviteCode(clean)
            val foundRemote = if (p.isSupabaseReady) {
                withContext(Dispatchers.IO) {
                    app.supabase.findRoomByInviteCode(p.activeSupabaseUrl, p.activeSupabaseKey, clean)
                }
            } else null

            val target = foundRemote ?: foundLocal
            if (target == null) {
                showToast(
                    if (p.isSupabaseReady) "No active room found for code $clean"
                    else "Not found locally — connect Supabase in Settings to join online rooms"
                )
                return@launch
            }
            dao.upsertRoom(target)
            openRoomEntity(target)
        }
    }

    fun openChatRoom(roomId: String, roomTitle: String, bookId: String? = null) {
        val cleanId = roomId.lowercase().replace(Regex("[^a-z0-9_-]+"), "-").trim('-').ifBlank { GENERAL_ROOM_ID }
        viewModelScope.launch {
            val existing = dao.getRoom(cleanId)
            val room = existing ?: ChatRoomEntity(
                roomId = cleanId,
                title = roomTitle.ifBlank { cleanId },
                isPrivate = false,
                isEphemeral = false,
                isHost = false,
                hostName = app.prefs.state.value.chatDisplayName,
                hostDeviceId = app.prefs.state.value.deviceId,
                bookId = bookId,
                createdAt = System.currentTimeMillis()
            ).also {
                dao.upsertRoom(it)
                val p = app.prefs.state.value
                if (p.isSupabaseReady) {
                    withContext(Dispatchers.IO) {
                        app.supabase.upsertRoom(p.activeSupabaseUrl, p.activeSupabaseKey, it)
                    }
                }
            }
            openRoomEntity(room)
        }
    }

    fun openRoomEntity(room: ChatRoomEntity) {
        _activeRoom.value = room
        app.readState.markRoomRead(room.roomId, System.currentTimeMillis())
        roomMessagesJob?.cancel()
        roomPollJob?.cancel()

        roomMessagesJob = viewModelScope.launch {
            dao.observeRoomMessages(room.roomId).collect { list ->
                _activeMessages.value = list
                val latestTs = list.maxOfOrNull { it.createdAt } ?: System.currentTimeMillis()
                app.readState.markRoomRead(room.roomId, maxOf(latestTs, System.currentTimeMillis()))
            }
        }

        val p = app.prefs.state.value
        if (!p.isSupabaseReady) {
            app.supabase.setLocalStatus(room.roomId)
            return
        }

        app.supabase.setLiveStatus(room.roomId, false, "Connecting to Supabase...")
        roomPollJob = viewModelScope.launch {
            while (isActive) {
                val res = withContext(Dispatchers.IO) {
                    app.supabase.fetchMessages(p.activeSupabaseUrl, p.activeSupabaseKey, room.roomId)
                }
                res.onSuccess { remoteMsgs ->
                    if (remoteMsgs.isNotEmpty()) {
                        dao.upsertMessages(remoteMsgs)
                    }
                    app.supabase.setLiveStatus(room.roomId, true, "Live • Monitored via Supabase")
                }.onFailure { err ->
                    app.supabase.setLiveStatus(
                        room.roomId,
                        false,
                        "Offline (${err.message ?: "sync error"}) — saved locally"
                    )
                }
                delay(2_500L)
            }
        }
    }

    fun closeChatRoom() {
        val current = _activeRoom.value
        roomPollJob?.cancel()
        roomMessagesJob?.cancel()
        _activeRoom.value = null
        if (current != null && current.isEphemeral && current.isHost) {
            _pendingDestroyRoom.value = current
        }
    }

    fun requestDestroyRoom(room: ChatRoomEntity) {
        _pendingDestroyRoom.value = room
    }

    fun cancelPendingDestroy() {
        _pendingDestroyRoom.value = null
    }

    fun confirmDestroyRoom(saveLocallyFirst: Boolean) {
        val room = _pendingDestroyRoom.value ?: return
        _pendingDestroyRoom.value = null
        if (_activeRoom.value?.roomId == room.roomId) {
            roomPollJob?.cancel()
            roomMessagesJob?.cancel()
            _activeRoom.value = null
        }
        viewModelScope.launch {
            if (saveLocallyFirst) {
                saveRoomTimelineInternal(room, closingNote = "Room closed & archived locally")
            }
            val p = app.prefs.state.value
            if (p.isSupabaseReady) {
                withContext(Dispatchers.IO) {
                    app.supabase.deleteEphemeralRoom(p.activeSupabaseUrl, p.activeSupabaseKey, room.roomId)
                }
            }
            dao.deleteRoomMessages(room.roomId)
            dao.deleteRoom(room.roomId)
            refreshPublicRooms()
            showToast(
                if (saveLocallyFirst) "Saved timeline locally & closed room"
                else "Room deleted"
            )
        }
    }

    fun saveRoomTimeline(room: ChatRoomEntity) {
        viewModelScope.launch {
            saveRoomTimelineInternal(room, closingNote = "Timeline snapshot saved")
            showToast("Saved chat & timeline locally!")
        }
    }

    private suspend fun saveRoomTimelineInternal(room: ChatRoomEntity, closingNote: String) {
        val msgs = dao.getRoomMessagesOnce(room.roomId).toMutableList()
        msgs.add(
            ChatMessageEntity(
                id = UUID.randomUUID().toString(),
                roomId = room.roomId,
                roomTitle = room.title,
                author = "Timeline",
                text = closingNote,
                isSystemEvent = true,
                createdAt = System.currentTimeMillis(),
                isLocalOnly = true
            )
        )
        val wireList = msgs.map {
            ArchivedChatLine(
                author = it.author,
                text = it.text,
                isSpoiler = it.isSpoiler,
                isSystemEvent = it.isSystemEvent,
                replyPreview = it.replyPreview,
                createdAt = it.createdAt
            )
        }
        dao.insertArchive(
            SavedChatArchiveEntity(
                roomId = room.roomId,
                roomTitle = room.title,
                isPrivate = room.isPrivate,
                wasEphemeral = room.isEphemeral,
                messageCount = msgs.count { !it.isSystemEvent },
                startedAt = room.createdAt,
                savedAt = System.currentTimeMillis(),
                transcriptJson = json.encodeToString(wireList)
            )
        )
    }

    fun openArchive(archive: SavedChatArchiveEntity) {
        _activeArchive.value = archive
    }

    fun closeArchive() {
        _activeArchive.value = null
    }

    fun deleteArchive(id: Long) {
        viewModelScope.launch {
            dao.deleteArchive(id)
            if (_activeArchive.value?.id == id) _activeArchive.value = null
            showToast("Deleted saved timeline")
        }
    }

    fun formatArchiveAsText(archive: SavedChatArchiveEntity): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val lines = runCatching { json.decodeFromString<List<ArchivedChatLine>>(archive.transcriptJson) }.getOrDefault(emptyList())
        return buildString {
            appendLine("=== ${archive.roomTitle} ===")
            appendLine("Saved by ZoroRead • ${archive.messageCount} messages")
            appendLine()
            for (l in lines) {
                val ts = fmt.format(Date(l.createdAt))
                if (l.isSystemEvent) {
                    appendLine("[$ts] • ${l.text}")
                } else {
                    val sp = if (l.isSpoiler) "[SPOILER] " else ""
                    appendLine("[$ts] ${l.author}: $sp${l.text}")
                }
            }
        }
    }

    fun sendChatMessage(text: String, isSpoiler: Boolean, replyTo: ChatMessageEntity?) {
        val room = _activeRoom.value ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return
        val p = app.prefs.state.value
        val msg = ChatMessageEntity(
            id = UUID.randomUUID().toString(),
            roomId = room.roomId,
            roomTitle = room.title,
            author = p.chatDisplayName,
            text = clean,
            isSpoiler = isSpoiler,
            isSystemEvent = false,
            replyToId = replyTo?.id,
            replyPreview = replyTo?.let { "${it.author}: ${it.text.take(60)}" },
            createdAt = System.currentTimeMillis(),
            isLocalOnly = !p.isSupabaseReady
        )
        viewModelScope.launch {
            dao.upsertMessage(msg)
            if (p.isSupabaseReady) {
                val res = withContext(Dispatchers.IO) {
                    val banned = app.supabase.isBanned(p.activeSupabaseUrl, p.activeSupabaseKey, p.deviceId)
                    if (banned) {
                        return@withContext Result.failure<Unit>(IllegalStateException("This device has been restricted from posting."))
                    }
                    app.supabase.upsertRoom(p.activeSupabaseUrl, p.activeSupabaseKey, room)
                    app.supabase.sendMessage(p.activeSupabaseUrl, p.activeSupabaseKey, msg)
                }
                res.onSuccess {
                    dao.upsertMessage(msg.copy(isLocalOnly = false))
                }.onFailure { err ->
                    showToast("Chat send failed: ${err.message}")
                }
            } else {
                showToast("Saved locally (Supabase not configured)")
            }
        }
    }

    fun reportMessage(message: ChatMessageEntity) {
        val p = app.prefs.state.value
        viewModelScope.launch {
            if (p.isSupabaseReady) {
                withContext(Dispatchers.IO) {
                    app.supabase.reportMessage(
                        p.activeSupabaseUrl,
                        p.activeSupabaseKey,
                        message.roomId,
                        message.id,
                        "user_report",
                        p.chatDisplayName
                    )
                }
            }
            showToast("Message flagged for review")
        }
    }

    fun blockUser(username: String) {
        val clean = username.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            dao.blockUser(BlockedUserEntity(usernameLower = clean.lowercase(), displayName = clean))
            showToast("Blocked $clean locally")
        }
    }

    fun unblockUser(usernameLower: String) {
        viewModelScope.launch {
            dao.unblockUser(usernameLower)
            showToast("Unblocked user")
        }
    }

    // ---- Preferences ----
    fun setAppThemeId(id: String) = app.prefs.setAppThemeId(id)
    fun setShowWelcomeScreen(enabled: Boolean) = app.prefs.setShowWelcomeScreen(enabled)
    fun setDailyGoalMinutes(minutes: Int) = app.prefs.setDailyGoalMinutes(minutes)
    fun dismissFinishedCelebration() { _finishedBookCelebration.value = null }

    // ---- Reading Music & Local MP3 ----
    fun playAmbientTrack(track: AmbientTrack) = app.audioEngine.playAmbient(track)
    fun toggleAudioPauseResume() = app.audioEngine.togglePauseResume()
    fun setAudioVolume(volume: Float) = app.audioEngine.setVolume(volume)
    fun setAudioSleepTimer(minutes: Int?) = app.audioEngine.setSleepTimer(minutes)
    fun setAudioDucked(ducked: Boolean) = app.audioEngine.setDucked(ducked)
    fun stopAudio() = app.audioEngine.stop()

    // ---- Chat Emoji Reactions (append-only [ZREACT:<msgId>|<emoji>|<1|0>] system event) ----
    fun toggleMessageReaction(messageId: String, emoji: String, add: Boolean) {
        val room = _activeRoom.value ?: return
        val p = app.prefs.state.value
        val flag = if (add) "1" else "0"
        val msg = ChatMessageEntity(
            id = UUID.randomUUID().toString(),
            roomId = room.roomId,
            roomTitle = room.title,
            author = p.chatDisplayName,
            text = "[ZREACT:$messageId|$emoji|$flag]",
            isSystemEvent = true,
            createdAt = System.currentTimeMillis(),
            isLocalOnly = !p.isSupabaseReady
        )
        viewModelScope.launch {
            dao.upsertMessage(msg)
            if (p.isSupabaseReady) {
                withContext(Dispatchers.IO) {
                    app.supabase.upsertRoom(p.activeSupabaseUrl, p.activeSupabaseKey, room)
                    app.supabase.sendMessage(p.activeSupabaseUrl, p.activeSupabaseKey, msg)
                }
            }
        }
    }

    // ---- Local Storage Manager ----
    private fun dirSizeBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { dirSizeBytes(it) } ?: 0L
    }

    private fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val stats = withContext(Dispatchers.IO) {
                val booksBytes = dirSizeBytes(File(app.filesDir, "books"))
                val cacheBytes = dirSizeBytes(app.cacheDir)
                formatBytes(booksBytes) to formatBytes(cacheBytes)
            }
            _storageStats.value = stats
        }
    }

    fun clearAppCache() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) {
                val before = dirSizeBytes(app.cacheDir)
                app.cacheDir.listFiles()?.forEach { runCatching { it.deleteRecursively() } }
                val after = dirSizeBytes(app.cacheDir)
                (before - after).coerceAtLeast(0L)
            }
            refreshStorageStats()
            showToast("Cleared ${formatBytes(freed)} of cache")
        }
    }

    // ---- Read-Along Buddy Sync & Synced Room Reading Music (zero new SQL!) ----
    fun shareMyReadingSpot() {
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            val allBooks = dao.getAllBooksOnce()
            val book = (room.bookId?.let { id -> allBooks.firstOrNull { it.id == id } })
                ?: allBooks.firstOrNull { it.chatRoomId == room.roomId }
                ?: allBooks.maxByOrNull { it.lastOpenedAt }
            if (book == null) {
                showToast("Open a book first to share your spot!")
                return@launch
            }
            val isPdf = book.format.equals("PDF", true)
            val idx = if (isPdf) book.currentPage else book.currentChapter
            val label = if (isPdf) "Page ${idx + 1}" else "Ch ${idx + 1}"
            val p = app.prefs.state.value
            val msg = ChatMessageEntity(
                id = UUID.randomUUID().toString(),
                roomId = room.roomId,
                roomTitle = room.title,
                author = p.chatDisplayName,
                text = "[ZSYNC:${p.chatDisplayName}|$idx|$label (${book.progressPercent}%)]",
                isSystemEvent = true,
                createdAt = System.currentTimeMillis(),
                isLocalOnly = !p.isSupabaseReady
            )
            dao.upsertMessage(msg)
            if (p.isSupabaseReady) {
                withContext(Dispatchers.IO) {
                    app.supabase.upsertRoom(p.activeSupabaseUrl, p.activeSupabaseKey, room)
                    app.supabase.sendMessage(p.activeSupabaseUrl, p.activeSupabaseKey, msg)
                }
            }
            showToast("Shared reading spot: $label")
        }
    }

    fun jumpToReadingSpot(bookId: String?, pageOrChapter: Int) {
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            val allBooks = dao.getAllBooksOnce()
            val book = (bookId?.let { id -> allBooks.firstOrNull { it.id == id } })
                ?: allBooks.firstOrNull { it.chatRoomId == room.roomId }
            if (book == null) {
                showToast("Download or upload \"${room.title}\" to jump to their page!")
                return@launch
            }
            val updated = if (book.format.equals("PDF", true)) {
                book.copy(currentPage = pageOrChapter)
            } else {
                book.copy(currentChapter = pageOrChapter)
            }
            closeChatRoom()
            openBook(updated)
        }
    }

    fun broadcastRoomMusic(track: AmbientTrack?) {
        val room = _activeRoom.value ?: return
        if (track == null) {
            app.audioEngine.stop()
        } else {
            app.audioEngine.playAmbient(track)
        }
        val p = app.prefs.state.value
        viewModelScope.launch {
            val code = track?.id ?: "STOP"
            val msg = ChatMessageEntity(
                id = UUID.randomUUID().toString(),
                roomId = room.roomId,
                roomTitle = room.title,
                author = p.chatDisplayName,
                text = "[ZMUSIC:$code]",
                isSystemEvent = true,
                createdAt = System.currentTimeMillis(),
                isLocalOnly = !p.isSupabaseReady
            )
            dao.upsertMessage(msg)
            if (p.isSupabaseReady) {
                withContext(Dispatchers.IO) {
                    app.supabase.upsertRoom(p.activeSupabaseUrl, p.activeSupabaseKey, room)
                    app.supabase.sendMessage(p.activeSupabaseUrl, p.activeSupabaseKey, msg)
                }
            }
            showToast(if (track != null) "Synced vibe: ${track.label}" else "Stopped synced room music")
        }
    }
    fun playLocalMp3Uri(uri: Uri) {
        val name = runCatching {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull() ?: "Local Audio"
        app.audioEngine.playLocalMp3(app, uri, name)
        showToast("Playing: $name")
    }

    // ---- Tap-to-Define Dictionary ----
    fun defineWord(word: String, onResult: (Result<DictionaryEntry>) -> Unit) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                app.dictionary.define(word)
            }
            onResult(res)
        }
    }

    // ---- Temporary Book Drop (Send PDF/EPUB -> Friend Downloads -> Auto-Delete from Server) ----
    fun refreshIncomingTransfers() {
        val p = app.prefs.state.value
        if (!p.isSupabaseReady) return
        viewModelScope.launch {
            val list = app.bookTransfer.fetchIncoming(p.activeSupabaseUrl, p.activeSupabaseKey, p.userHandle)
            list.forEach { drop ->
                if (!app.readState.wasDropNotified(drop.id)) {
                    app.readState.markDropNotified(drop.id)
                    ZoroReadNotifier.notifyBookDrop(app, drop.id, drop.senderName, drop.title, drop.format)
                }
            }
            _incomingTransfers.value = list
        }
    }

    fun sendBookDropToFriend(book: BookEntity, recipientHandle: String, onDone: (Boolean) -> Unit) {
        val p = app.prefs.state.value
        if (!p.isSupabaseReady || _isUploadingTransfer.value) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            _isUploadingTransfer.value = true
            showToast("Uploading \"${book.title}\" temporarily...")
            val res = app.bookTransfer.uploadBookDrop(
                baseUrl = p.activeSupabaseUrl,
                anonKey = p.activeSupabaseKey,
                book = book,
                senderId = p.deviceId,
                senderHandle = p.userHandle,
                senderName = p.chatDisplayName,
                recipientHandle = recipientHandle
            )
            _isUploadingTransfer.value = false
            res.onSuccess { row ->
                showToast("Sent to @${row.recipientHandle}! Deletes automatically once downloaded.")
                onDone(true)
            }.onFailure { err ->
                showToast("Send failed: ${err.message}")
                onDone(false)
            }
        }
    }

    fun downloadAndDeleteBookDrop(transfer: BookTransferRow) {
        val p = app.prefs.state.value
        if (_downloadingTransferId.value != null) return
        viewModelScope.launch {
            _downloadingTransferId.value = transfer.id
            _transferProgress.value = 0f
            val res = app.bookTransfer.downloadAndAutoDelete(
                context = app,
                baseUrl = p.activeSupabaseUrl,
                anonKey = p.activeSupabaseKey,
                transfer = transfer
            ) { prog ->
                _transferProgress.value = prog
            }
            _downloadingTransferId.value = null
            _transferProgress.value = 0f
            res.onSuccess { entity ->
                dao.upsertBook(entity)
                _incomingTransfers.value = _incomingTransfers.value.filterNot { it.id == transfer.id }
                showToast("Saved offline & deleted from server!")
                openBook(entity)
            }.onFailure { err ->
                showToast("Transfer failed: ${err.message}")
            }
        }
    }

    fun openDirectMessage(target: UserProfileRow) {
        val p = app.prefs.state.value
        val pair = listOf(p.deviceId.take(12), target.deviceId.take(12)).sorted()
        val roomId = "dm-${pair[0]}-${pair[1]}"
        val roomTitle = "${p.chatDisplayName} & ${target.displayName}"
        viewModelScope.launch {
            val existing = dao.getRoom(roomId)
            val room = existing ?: ChatRoomEntity(
                roomId = roomId,
                title = roomTitle,
                isPrivate = true,
                inviteCode = "DM${roomId.takeLast(6).uppercase()}",
                isEphemeral = false,
                isHost = true,
                hostName = p.chatDisplayName,
                hostDeviceId = p.deviceId,
                createdAt = System.currentTimeMillis()
            ).also {
                dao.upsertRoom(it)
                if (p.isSupabaseReady) {
                    withContext(Dispatchers.IO) {
                        app.supabase.upsertRoom(p.activeSupabaseUrl, p.activeSupabaseKey, it)
                    }
                }
            }
            _viewedProfile.value = null
            openRoomEntity(room)
        }
    }
    fun setReaderTheme(theme: ReaderTheme) = app.prefs.setReaderTheme(theme)
    fun setFontSize(sizeSp: Float) = app.prefs.setFontSize(sizeSp)
    fun setLineHeight(mult: Float) = app.prefs.setLineHeight(mult)
    fun setUseSerifFont(enabled: Boolean) = app.prefs.setUseSerifFont(enabled)
    fun setReaderDimmer(dimmer: Float) = app.prefs.setReaderDimmer(dimmer)
    fun setReaderWarmth(warmth: Float) = app.prefs.setReaderWarmth(warmth)
    fun setEpubMarginDp(dp: Float) = app.prefs.setEpubMarginDp(dp)
    fun setEpubJustifyText(enabled: Boolean) = app.prefs.setEpubJustifyText(enabled)
    fun setPdfNightFilter(enabled: Boolean) = app.prefs.setPdfNightFilter(enabled)
    fun setPdfLayoutMode(mode: PdfLayoutMode) = app.prefs.setPdfLayoutMode(mode)
    fun setPdfColorMode(mode: PdfColorMode) = app.prefs.setPdfColorMode(mode)
    fun setPdfKeepScreenOn(enabled: Boolean) = app.prefs.setPdfKeepScreenOn(enabled)

    fun inspectProfileByName(displayName: String) {
        val clean = displayName.trim()
        if (clean.isEmpty() || clean.equals("ZoroRead", true) || clean.equals("Timeline", true)) return
        val p = app.prefs.state.value
        if (!p.isSupabaseReady) {
            showToast("Connect online to view @$clean")
            return
        }
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) {
                app.social.getProfileByName(p.activeSupabaseUrl, p.activeSupabaseKey, clean)
            }
            if (found != null) {
                _viewedProfile.value = found
            } else {
                showToast("No profile found for \"$clean\" yet")
            }
        }
    }

    fun closeViewedProfile() {
        _viewedProfile.value = null
    }
    fun setChatDisplayName(name: String) = app.prefs.setChatDisplayName(name)
    fun setSupabaseCredentials(url: String, key: String) {
        app.prefs.setSupabaseCredentials(url, key)
        refreshPublicRooms()
        syncMyProfile()
        refreshSocial()
    }

    // ---- Supabase Auth ----
    fun clearAuthError() {
        _authError.value = null
    }

    fun signInWithEmail(email: String, password: String, onSuccess: () -> Unit) {
        val p = app.prefs.state.value
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            val res = withContext(Dispatchers.IO) {
                app.auth.signIn(p.activeSupabaseUrl, p.activeSupabaseKey, email, password)
            }
            _isAuthBusy.value = false
            res.onSuccess {
                showToast("Signed in as $email")
                syncMyProfile()
                refreshSocial()
                onSuccess()
            }.onFailure { err ->
                _authError.value = err.message ?: "Sign in failed"
            }
        }
    }

    fun signUpWithEmail(email: String, password: String, onSuccess: () -> Unit) {
        val p = app.prefs.state.value
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            val res = withContext(Dispatchers.IO) {
                app.auth.signUp(p.activeSupabaseUrl, p.activeSupabaseKey, email, password)
            }
            _isAuthBusy.value = false
            res.onSuccess { msg ->
                showToast(msg)
                if (app.auth.session.value.isSignedIn) {
                    syncMyProfile()
                    refreshSocial()
                    onSuccess()
                }
            }.onFailure { err ->
                _authError.value = err.message ?: "Sign up failed"
            }
        }
    }

    fun signOut() {
        app.auth.signOut()
        showToast("Signed out")
    }

    // ---- In-App Updater (GitHub Releases) ----
    fun checkForUpdates(manual: Boolean = true) {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            _updateStatusText.value = "Checking GitHub for updates..."
            val result = withContext(Dispatchers.IO) {
                app.updateChecker.checkForUpdate()
            }
            _isCheckingUpdate.value = false
            when (result) {
                is UpdateCheckResult.Available -> {
                    _updateStatusText.value = "Update available: ${result.info.latestVersion}"
                    _downloadedUpdateApk.value = null
                    _updateDownloadError.value = null
                    _updateDownloadProgress.value = 0f
                    _availableUpdate.value = result.info
                }
                is UpdateCheckResult.UpToDate -> {
                    _updateStatusText.value = "You're up to date (v${result.currentVersion})"
                }
                is UpdateCheckResult.Error -> {
                    _updateStatusText.value = if (manual) "Couldn't check: ${result.message}"
                    else "ZoroRead v${AppUpdateChecker.CURRENT_VERSION} • Tap to check GitHub"
                }
            }
        }
    }

    fun startUpdateDownload() {
        val info = _availableUpdate.value ?: return
        if (_isDownloadingUpdate.value) return
        viewModelScope.launch {
            _isDownloadingUpdate.value = true
            _updateDownloadError.value = null
            _updateDownloadProgress.value = 0f
            val res = ApkUpdateInstaller.downloadApk(app, info.downloadUrl) { prog ->
                _updateDownloadProgress.value = prog
            }
            _isDownloadingUpdate.value = false
            res.onSuccess { file ->
                _downloadedUpdateApk.value = file
                ApkUpdateInstaller.launchInstaller(app, file)
            }.onFailure { err ->
                _updateDownloadError.value = err.message ?: "Download failed"
            }
        }
    }

    fun installUpdateApk(file: File) {
        ApkUpdateInstaller.launchInstaller(app, file)
    }

    fun dismissUpdateDialog() {
        _availableUpdate.value = null
    }

    // ---- Social Profiles, Follow Requests & Instagram-style Graph ----
    private suspend fun buildMyProfileRow(): UserProfileRow {
        val p = app.prefs.state.value
        val latestBook = dao.getAllBooksOnce()
            .filter { it.lastOpenedAt > 0L }
            .maxByOrNull { it.lastOpenedAt }
        return UserProfileRow(
            deviceId = p.deviceId,
            handle = p.userHandle,
            displayName = p.chatDisplayName,
            bio = p.userBio,
            isPrivate = p.isPrivateAccount,
            currentlyReading = latestBook?.title,
            readingProgress = latestBook?.progressPercent ?: 0,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun syncMyProfile() {
        val p = app.prefs.state.value
        if (!p.isSupabaseReady) return
        viewModelScope.launch(Dispatchers.IO) {
            val row = buildMyProfileRow()
            app.social.upsertProfile(p.activeSupabaseUrl, p.activeSupabaseKey, row)
        }
    }

    fun saveMyProfile(displayName: String, handle: String, bio: String, isPrivate: Boolean) {
        app.prefs.setProfileDetails(displayName, handle, bio, isPrivate)
        val p = app.prefs.state.value
        if (!p.isSupabaseReady) {
            showToast("Profile saved locally")
            return
        }
        viewModelScope.launch {
            val row = withContext(Dispatchers.IO) { buildMyProfileRow() }
            val res = withContext(Dispatchers.IO) {
                app.social.upsertProfile(p.activeSupabaseUrl, p.activeSupabaseKey, row)
            }
            res.onSuccess {
                showToast("Profile synced!")
                refreshSocial()
            }.onFailure { err ->
                showToast("Profile sync failed: ${err.message}")
            }
        }
    }

    fun onSocialSearchChange(query: String) {
        _socialSearchQuery.value = query
        refreshDirectory(query)
    }

    private fun refreshDirectory(query: String = _socialSearchQuery.value) {
        val p = app.prefs.state.value
        if (!p.isSupabaseReady) return
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                app.social.searchProfiles(p.activeSupabaseUrl, p.activeSupabaseKey, query)
            }
            _readerDirectory.value = list
        }
    }

    fun refreshSocial() {
        val p = app.prefs.state.value
        if (!p.isSupabaseReady) return
        viewModelScope.launch {
            val (reqs, flwrs, flwng, dir) = withContext(Dispatchers.IO) {
                app.social.upsertProfile(p.activeSupabaseUrl, p.activeSupabaseKey, buildMyProfileRow())
                Quad(
                    app.social.fetchIncomingRequests(p.activeSupabaseUrl, p.activeSupabaseKey, p.deviceId),
                    app.social.fetchFollowers(p.activeSupabaseUrl, p.activeSupabaseKey, p.deviceId),
                    app.social.fetchFollowing(p.activeSupabaseUrl, p.activeSupabaseKey, p.deviceId),
                    app.social.searchProfiles(p.activeSupabaseUrl, p.activeSupabaseKey, _socialSearchQuery.value)
                )
            }
            _incomingRequests.value = reqs
            reqs.forEach { req ->
                if (!app.readState.wasFollowNotified(req.id)) {
                    app.readState.markFollowNotified(req.id)
                    ZoroReadNotifier.notifyFollowRequest(app, req.id, req.followerName, req.followerHandle)
                }
            }
            _followers.value = flwrs
            _following.value = flwng
            _readerDirectory.value = dir
        }
    }

    fun followTarget(target: UserProfileRow) {
        val p = app.prefs.state.value
        if (!p.isSupabaseReady) return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                val me = buildMyProfileRow()
                app.social.upsertProfile(p.activeSupabaseUrl, p.activeSupabaseKey, me)
                app.social.sendFollow(p.activeSupabaseUrl, p.activeSupabaseKey, me, target)
            }
            res.onSuccess { status ->
                showToast(
                    if (status == "pending") "Follow request sent to @${target.handle}"
                    else "Now following @${target.handle}"
                )
                refreshSocial()
            }.onFailure { err ->
                showToast("Follow failed: ${err.message}")
            }
        }
    }

    fun acceptFollowRequest(req: FollowRow) {
        val p = app.prefs.state.value
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                app.social.acceptRequest(p.activeSupabaseUrl, p.activeSupabaseKey, req.id)
            }
            res.onSuccess {
                showToast("Accepted @${req.followerHandle}")
                refreshSocial()
            }
        }
    }

    fun removeFollow(row: FollowRow) {
        val p = app.prefs.state.value
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                app.social.removeFollow(p.activeSupabaseUrl, p.activeSupabaseKey, row.id)
            }
            res.onSuccess {
                refreshSocial()
            }
        }
    }

    // ---- Google Drive / Local File Backup & Supabase Cloud Status Backup ----
    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val jsonText = BackupManager.encodeBackup(
                        prefs = app.prefs.state.value,
                        books = dao.getAllBooksOnce(),
                        bookmarks = dao.getAllBookmarksOnce(),
                        highlights = dao.getAllHighlightsOnce(),
                        stats = app.readingStats.state.value,
                        archives = dao.getAllArchivesOnce(),
                        blocked = dao.getAllBlockedOnce()
                    )
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonText.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not write backup file")
                    jsonText
                }
            }
            res.onSuccess {
                app.prefs.setLastBackupAt(System.currentTimeMillis())
                showToast("Backup saved! (Pick Google Drive to keep it in cloud)")
            }.onFailure { err ->
                showToast("Backup failed: ${err.message}")
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read backup file")
                    applyBackupJson(raw)
                }
            }
            res.onSuccess { count ->
                showToast("Restored $count item(s) from backup!")
                syncMyProfile()
            }.onFailure { err ->
                showToast("Restore failed: ${err.message}")
            }
        }
    }

    fun pushCloudBackup(password: String) {
        val p = app.prefs.state.value
        if (!p.isSupabaseReady) {
            showToast("Supabase not configured")
            return
        }
        if (password.length < 6) {
            showToast("Password must be at least 6 characters")
            return
        }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                val jsonText = BackupManager.encodeBackup(
                    prefs = p,
                    books = dao.getAllBooksOnce(),
                    bookmarks = dao.getAllBookmarksOnce(),
                    highlights = dao.getAllHighlightsOnce(),
                    stats = app.readingStats.state.value,
                    archives = dao.getAllArchivesOnce(),
                    blocked = dao.getAllBlockedOnce()
                )
                val encrypted = BackupCrypto.encrypt(jsonText, password)
                app.social.pushCloudBackup(
                    p.activeSupabaseUrl,
                    p.activeSupabaseKey,
                    CloudBackupRow(
                        deviceId = p.deviceId,
                        handle = p.userHandle,
                        backupJson = encrypted,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            res.onSuccess {
                app.prefs.setLastBackupAt(System.currentTimeMillis())
                showToast("Encrypted backup saved for @${p.userHandle}!")
            }.onFailure { err ->
                showToast("Cloud backup failed: ${err.message}")
            }
        }
    }

    fun pullCloudBackupByHandle(handle: String, password: String) {
        val p = app.prefs.state.value
        if (!p.isSupabaseReady) return
        if (password.isBlank()) {
            showToast("Enter your backup password")
            return
        }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                app.social.pullCloudBackupByHandle(p.activeSupabaseUrl, p.activeSupabaseKey, handle)
            }
            res.onSuccess { row ->
                if (row == null) {
                    showToast("No cloud backup found for @${handle.trim().removePrefix("@")}")
                } else {
                    val dec = withContext(Dispatchers.IO) {
                        BackupCrypto.decrypt(row.backupJson, password)
                    }
                    dec.onSuccess { plainJson ->
                        val count = withContext(Dispatchers.IO) { applyBackupJson(plainJson) }
                        showToast("Unlocked & restored $count item(s) from @${row.handle}!")
                    }.onFailure { err ->
                        showToast(err.message ?: "Wrong backup password")
                    }
                }
            }.onFailure { err ->
                showToast("Cloud restore failed: ${err.message}")
            }
        }
    }

    private suspend fun applyBackupJson(rawJson: String): Int {
        val payload = BackupManager.decodeBackup(rawJson).getOrThrow()
        app.prefs.setProfileDetails(
            displayName = payload.displayName,
            handle = payload.handle,
            bio = payload.bio,
            isPrivate = payload.isPrivateAccount
        )
        app.prefs.setReaderTheme(BackupManager.parseThemeOrDefault(payload.readerTheme))
        app.prefs.setFontSize(payload.fontSizeSp)
        app.prefs.setLineHeight(payload.lineHeightMultiplier)
        app.prefs.setUseSerifFont(payload.useSerifFont)
        app.prefs.setAppThemeId(payload.appThemeId)
        app.prefs.setReaderDimmer(payload.readerDimmer)
        app.prefs.setReaderWarmth(payload.readerWarmth)
        app.prefs.setEpubMarginDp(payload.epubMarginDp)
        app.prefs.setEpubJustifyText(payload.epubJustifyText)
        app.prefs.setPdfLayoutMode(BackupManager.parsePdfLayoutOrDefault(payload.pdfLayoutMode))
        app.prefs.setPdfColorMode(BackupManager.parsePdfColorOrDefault(payload.pdfColorMode))
        app.prefs.setPdfKeepScreenOn(payload.pdfKeepScreenOn)
        app.prefs.setDailyGoalMinutes(payload.dailyGoalMinutes)

        payload.stats?.let { s ->
            app.readingStats.restoreStats(
                streakDays = s.streakDays,
                bestStreakDays = s.bestStreakDays,
                totalMinutes = s.totalMinutes,
                totalPagesRead = s.totalPagesRead,
                lastReadDate = s.lastReadDate
            )
        }

        var restored = 0
        payload.books.forEach { b ->
            val existing = dao.getBook(b.id)
            if (existing != null) {
                dao.updateProgress(
                    id = b.id,
                    chapter = b.currentChapter,
                    page = b.currentPage,
                    totalPages = b.totalPages,
                    progressPercent = b.progressPercent
                )
                dao.setFavorite(b.id, b.isFavorite)
                restored++
            }
        }
        val existingBmKeys = dao.getAllBookmarksOnce()
            .map { "${it.bookId}|${it.chapterIndex}|${it.pageIndex}|${it.label}" }.toSet()
        payload.bookmarks.forEach { bm ->
            val key = "${bm.bookId}|${bm.chapterIndex}|${bm.pageIndex}|${bm.label}"
            if (key !in existingBmKeys) {
                dao.insertBookmark(
                    BookmarkEntity(
                        bookId = bm.bookId,
                        chapterIndex = bm.chapterIndex,
                        pageIndex = bm.pageIndex,
                        label = bm.label,
                        snippet = bm.snippet,
                        createdAt = bm.createdAt
                    )
                )
                restored++
            }
        }
        val existingHlKeys = dao.getAllHighlightsOnce()
            .map { "${it.bookId}|${it.chapterIndex}|${it.paragraphIndex}|${it.quoteText}" }.toSet()
        payload.highlights.forEach { hl ->
            val key = "${hl.bookId}|${hl.chapterIndex}|${hl.paragraphIndex}|${hl.quoteText}"
            if (key !in existingHlKeys) {
                dao.insertHighlight(
                    HighlightEntity(
                        bookId = hl.bookId,
                        chapterIndex = hl.chapterIndex,
                        paragraphIndex = hl.paragraphIndex,
                        chapterTitle = hl.chapterTitle,
                        quoteText = hl.quoteText,
                        note = hl.note,
                        colorKey = hl.colorKey,
                        createdAt = hl.createdAt
                    )
                )
                restored++
            }
        }
        payload.savedArchives.forEach { a ->
            dao.insertArchive(
                SavedChatArchiveEntity(
                    roomId = a.roomId,
                    roomTitle = a.roomTitle,
                    isPrivate = a.isPrivate,
                    wasEphemeral = a.wasEphemeral,
                    messageCount = a.messageCount,
                    startedAt = a.startedAt,
                    savedAt = a.savedAt,
                    transcriptJson = a.transcriptJson
                )
            )
            restored++
        }
        payload.blockedUsers.forEach { name ->
            dao.blockUser(BlockedUserEntity(usernameLower = name.lowercase(), displayName = name))
        }
        return restored
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }

    override fun onCleared() {
        roomPollJob?.cancel()
        app.audioEngine.stop()
        super.onCleared()
    }

    companion object {
        const val GENERAL_ROOM_ID = "general-book-lounge"
    }
}

@kotlinx.serialization.Serializable
data class ArchivedChatLine(
    val author: String,
    val text: String,
    val isSpoiler: Boolean = false,
    val isSystemEvent: Boolean = false,
    val replyPreview: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
