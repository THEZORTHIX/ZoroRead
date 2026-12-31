package com.zororead.app.data.backup

import com.zororead.app.data.db.BlockedUserEntity
import com.zororead.app.data.db.BookEntity
import com.zororead.app.data.db.BookmarkEntity
import com.zororead.app.data.db.HighlightEntity
import com.zororead.app.data.db.SavedChatArchiveEntity
import com.zororead.app.data.prefs.PdfColorMode
import com.zororead.app.data.prefs.PdfLayoutMode
import com.zororead.app.data.prefs.ReaderPrefsState
import com.zororead.app.data.prefs.ReaderTheme
import com.zororead.app.data.stats.ReadingStatsState
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupBookProgress(
    val id: String,
    val title: String,
    val author: String,
    val format: String,
    val currentChapter: Int,
    val currentPage: Int,
    val totalPages: Int,
    val progressPercent: Int,
    val isFavorite: Boolean
)

@Serializable
data class BackupBookmark(
    val bookId: String,
    val chapterIndex: Int,
    val pageIndex: Int,
    val label: String,
    val snippet: String? = null,
    val createdAt: Long
)

@Serializable
data class BackupArchive(
    val roomId: String,
    val roomTitle: String,
    val isPrivate: Boolean,
    val wasEphemeral: Boolean,
    val messageCount: Int,
    val startedAt: Long,
    val savedAt: Long,
    val transcriptJson: String
)

@Serializable
data class BackupHighlight(
    val bookId: String,
    val chapterIndex: Int = 0,
    val paragraphIndex: Int = 0,
    val chapterTitle: String = "",
    val quoteText: String,
    val note: String? = null,
    val colorKey: String = "AMBER",
    val createdAt: Long
)

@Serializable
data class BackupStats(
    val streakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val totalMinutes: Int = 0,
    val totalPagesRead: Int = 0,
    val lastReadDate: String = ""
)

@Serializable
data class ZoroReadBackupPayload(
    val schemaVersion: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val displayName: String,
    val handle: String,
    val bio: String,
    val isPrivateAccount: Boolean,
    val readerTheme: String,
    val fontSizeSp: Float,
    val lineHeightMultiplier: Float,
    val useSerifFont: Boolean,
    val appThemeId: String = "obsidian_amber",
    val readerDimmer: Float = 0f,
    val readerWarmth: Float = 0f,
    val epubMarginDp: Float = 22f,
    val epubJustifyText: Boolean = false,
    val pdfLayoutMode: String = PdfLayoutMode.SINGLE.name,
    val pdfColorMode: String = PdfColorMode.ORIGINAL.name,
    val pdfKeepScreenOn: Boolean = true,
    val dailyGoalMinutes: Int = 15,
    val books: List<BackupBookProgress> = emptyList(),
    val bookmarks: List<BackupBookmark> = emptyList(),
    val highlights: List<BackupHighlight> = emptyList(),
    val stats: BackupStats? = null,
    val savedArchives: List<BackupArchive> = emptyList(),
    val blockedUsers: List<String> = emptyList()
)

object BackupManager {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    fun encodeBackup(
        prefs: ReaderPrefsState,
        books: List<BookEntity>,
        bookmarks: List<BookmarkEntity>,
        highlights: List<HighlightEntity> = emptyList(),
        stats: ReadingStatsState? = null,
        archives: List<SavedChatArchiveEntity>,
        blocked: List<BlockedUserEntity>
    ): String {
        val payload = ZoroReadBackupPayload(
            displayName = prefs.chatDisplayName,
            handle = prefs.userHandle,
            bio = prefs.userBio,
            isPrivateAccount = prefs.isPrivateAccount,
            readerTheme = prefs.readerTheme.name,
            fontSizeSp = prefs.fontSizeSp,
            lineHeightMultiplier = prefs.lineHeightMultiplier,
            useSerifFont = prefs.useSerifFont,
            appThemeId = prefs.appThemeId,
            readerDimmer = prefs.readerDimmer,
            readerWarmth = prefs.readerWarmth,
            epubMarginDp = prefs.epubMarginDp,
            epubJustifyText = prefs.epubJustifyText,
            pdfLayoutMode = prefs.pdfLayoutMode.name,
            pdfColorMode = prefs.pdfColorMode.name,
            pdfKeepScreenOn = prefs.pdfKeepScreenOn,
            dailyGoalMinutes = prefs.dailyGoalMinutes,
            books = books.map {
                BackupBookProgress(
                    id = it.id,
                    title = it.title,
                    author = it.author,
                    format = it.format,
                    currentChapter = it.currentChapter,
                    currentPage = it.currentPage,
                    totalPages = it.totalPages,
                    progressPercent = it.progressPercent,
                    isFavorite = it.isFavorite
                )
            },
            bookmarks = bookmarks.map {
                BackupBookmark(
                    bookId = it.bookId,
                    chapterIndex = it.chapterIndex,
                    pageIndex = it.pageIndex,
                    label = it.label,
                    snippet = it.snippet,
                    createdAt = it.createdAt
                )
            },
            highlights = highlights.map {
                BackupHighlight(
                    bookId = it.bookId,
                    chapterIndex = it.chapterIndex,
                    paragraphIndex = it.paragraphIndex,
                    chapterTitle = it.chapterTitle,
                    quoteText = it.quoteText,
                    note = it.note,
                    colorKey = it.colorKey,
                    createdAt = it.createdAt
                )
            },
            stats = stats?.let {
                BackupStats(
                    streakDays = it.streakDays,
                    bestStreakDays = it.bestStreakDays,
                    totalMinutes = it.totalMinutes,
                    totalPagesRead = it.totalPagesRead,
                    lastReadDate = it.lastReadDate
                )
            },
            savedArchives = archives.map {
                BackupArchive(
                    roomId = it.roomId,
                    roomTitle = it.roomTitle,
                    isPrivate = it.isPrivate,
                    wasEphemeral = it.wasEphemeral,
                    messageCount = it.messageCount,
                    startedAt = it.startedAt,
                    savedAt = it.savedAt,
                    transcriptJson = it.transcriptJson
                )
            },
            blockedUsers = blocked.map { it.displayName }
        )
        return json.encodeToString(payload)
    }

    fun decodeBackup(rawJson: String): Result<ZoroReadBackupPayload> = runCatching {
        json.decodeFromString<ZoroReadBackupPayload>(rawJson)
    }

    fun parseThemeOrDefault(name: String): ReaderTheme =
        ReaderTheme.entries.firstOrNull { it.name == name } ?: ReaderTheme.SEPIA

    fun parsePdfLayoutOrDefault(name: String): PdfLayoutMode =
        PdfLayoutMode.entries.firstOrNull { it.name == name } ?: PdfLayoutMode.SINGLE

    fun parsePdfColorOrDefault(name: String): PdfColorMode =
        PdfColorMode.entries.firstOrNull { it.name == name } ?: PdfColorMode.ORIGINAL
}
