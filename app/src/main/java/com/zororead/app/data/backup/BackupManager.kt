package com.zororead.app.data.backup

import com.zororead.app.data.db.BlockedUserEntity
import com.zororead.app.data.db.BookEntity
import com.zororead.app.data.db.BookmarkEntity
import com.zororead.app.data.db.SavedChatArchiveEntity
import com.zororead.app.data.prefs.ReaderPrefsState
import com.zororead.app.data.prefs.ReaderTheme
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
data class ZoroReadBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val displayName: String,
    val handle: String,
    val bio: String,
    val isPrivateAccount: Boolean,
    val readerTheme: String,
    val fontSizeSp: Float,
    val lineHeightMultiplier: Float,
    val useSerifFont: Boolean,
    val books: List<BackupBookProgress> = emptyList(),
    val bookmarks: List<BackupBookmark> = emptyList(),
    val savedArchives: List<BackupArchive> = emptyList(),
    val blockedUsers: List<String> = emptyList()
)

object BackupManager {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    fun encodeBackup(
        prefs: ReaderPrefsState,
        books: List<BookEntity>,
        bookmarks: List<BookmarkEntity>,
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
}
