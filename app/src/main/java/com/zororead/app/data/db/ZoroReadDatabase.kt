package com.zororead.app.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val description: String? = null,
    val coverPathOrUrl: String? = null,
    val filePath: String,
    val format: String, // "PDF", "EPUB", "TXT"
    val source: String, // "LOCAL", "GUTENDEX", "OPEN_LIBRARY"
    val chatRoomId: String,
    val currentChapter: Int = 0,
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val progressPercent: Int = 0,
    val isFavorite: Boolean = false,
    val lastOpenedAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val chapterIndex: Int = 0,
    val pageIndex: Int = 0,
    val label: String,
    val snippet: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "highlights")
data class HighlightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val chapterIndex: Int = 0,
    val paragraphIndex: Int = 0,
    val chapterTitle: String = "",
    val quoteText: String,
    val note: String? = null,
    val colorKey: String = "AMBER", // AMBER, MINT, ROSE, BLUE
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_rooms")
data class ChatRoomEntity(
    @PrimaryKey val roomId: String,
    val title: String,
    val isPrivate: Boolean = false,
    val inviteCode: String? = null,
    val isEphemeral: Boolean = false,
    val isHost: Boolean = false,
    val hostName: String = "Reader",
    val hostDeviceId: String = "",
    val bookId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val closedAt: Long? = null
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val roomTitle: String,
    val author: String,
    val text: String,
    val isSpoiler: Boolean = false,
    val isSystemEvent: Boolean = false,
    val replyToId: String? = null,
    val replyPreview: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isLocalOnly: Boolean = false
)

@Entity(tableName = "saved_chat_archives")
data class SavedChatArchiveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomId: String,
    val roomTitle: String,
    val isPrivate: Boolean = false,
    val wasEphemeral: Boolean = false,
    val messageCount: Int = 0,
    val startedAt: Long = System.currentTimeMillis(),
    val savedAt: Long = System.currentTimeMillis(),
    val transcriptJson: String
)

@Entity(tableName = "blocked_users")
data class BlockedUserEntity(
    @PrimaryKey val usernameLower: String,
    val displayName: String,
    val blockedAt: Long = System.currentTimeMillis()
)

data class ChatRoomSummary(
    val roomId: String,
    val roomTitle: String,
    val lastMessage: String,
    val lastAt: Long,
    val messageCount: Int
)

data class MessageMeta(
    val roomId: String,
    val author: String,
    val createdAt: Long,
    val isSystemEvent: Boolean,
    val text: String
)

@Dao
interface BookDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBook(book: BookEntity)

    @Query("SELECT * FROM books WHERE id = :id LIMIT 1")
    suspend fun getBook(id: String): BookEntity?

    @Query("SELECT * FROM books ORDER BY CASE WHEN lastOpenedAt > 0 THEN lastOpenedAt ELSE addedAt END DESC")
    fun observeBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books")
    suspend fun getAllBooksOnce(): List<BookEntity>

    @Query("SELECT * FROM bookmarks")
    suspend fun getAllBookmarksOnce(): List<BookmarkEntity>

    @Query("SELECT * FROM highlights")
    suspend fun getAllHighlightsOnce(): List<HighlightEntity>

    @Query("SELECT * FROM saved_chat_archives")
    suspend fun getAllArchivesOnce(): List<SavedChatArchiveEntity>

    @Query("SELECT * FROM blocked_users")
    suspend fun getAllBlockedOnce(): List<BlockedUserEntity>

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteBook(id: String)

    @Query("UPDATE books SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query(
        """
        UPDATE books
        SET currentChapter = :chapter, currentPage = :page, totalPages = :totalPages,
            progressPercent = :progressPercent, lastOpenedAt = :openedAt
        WHERE id = :id
        """
    )
    suspend fun updateProgress(
        id: String,
        chapter: Int,
        page: Int,
        totalPages: Int,
        progressPercent: Int,
        openedAt: Long = System.currentTimeMillis()
    )

    // Bookmarks
    @Insert
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId ORDER BY createdAt DESC")
    fun observeBookmarks(bookId: String): Flow<List<BookmarkEntity>>

    // Highlights & Notes
    @Insert
    suspend fun insertHighlight(highlight: HighlightEntity): Long

    @Query("DELETE FROM highlights WHERE id = :id")
    suspend fun deleteHighlight(id: Long)

    @Query("SELECT * FROM highlights WHERE bookId = :bookId ORDER BY createdAt DESC")
    fun observeHighlights(bookId: String): Flow<List<HighlightEntity>>

    // Rooms
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoom(room: ChatRoomEntity)

    @Query("SELECT * FROM chat_rooms WHERE roomId = :roomId LIMIT 1")
    suspend fun getRoom(roomId: String): ChatRoomEntity?

    @Query("SELECT * FROM chat_rooms WHERE closedAt IS NULL ORDER BY createdAt DESC")
    fun observeRooms(): Flow<List<ChatRoomEntity>>

    @Query("SELECT * FROM chat_rooms WHERE inviteCode = :code AND closedAt IS NULL LIMIT 1")
    suspend fun getRoomByInviteCode(code: String): ChatRoomEntity?

    @Query("DELETE FROM chat_rooms WHERE roomId = :roomId")
    suspend fun deleteRoom(roomId: String)

    @Query("DELETE FROM chat_messages WHERE roomId = :roomId")
    suspend fun deleteRoomMessages(roomId: String)

    @Query("SELECT * FROM chat_rooms WHERE bookId = :bookId AND isEphemeral = 1 AND isHost = 1 AND closedAt IS NULL LIMIT 1")
    suspend fun findActiveEphemeralRoomForBook(bookId: String): ChatRoomEntity?

    // Chat messages
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(messages: List<ChatMessageEntity>)

    @Query("SELECT * FROM chat_messages WHERE roomId = :roomId ORDER BY createdAt ASC")
    fun observeRoomMessages(roomId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE roomId = :roomId ORDER BY createdAt ASC")
    suspend fun getRoomMessagesOnce(roomId: String): List<ChatMessageEntity>

    @Query("SELECT roomId, author, createdAt, isSystemEvent, text FROM chat_messages")
    fun observeAllMessagesMeta(): Flow<List<MessageMeta>>

    @Query(
        """
        SELECT roomId, roomTitle, text AS lastMessage, MAX(createdAt) AS lastAt, COUNT(*) AS messageCount
        FROM chat_messages
        GROUP BY roomId
        ORDER BY lastAt DESC
        """
    )
    fun observeRoomSummaries(): Flow<List<ChatRoomSummary>>

    // Saved local chat & timeline archives
    @Insert
    suspend fun insertArchive(archive: SavedChatArchiveEntity): Long

    @Query("DELETE FROM saved_chat_archives WHERE id = :id")
    suspend fun deleteArchive(id: Long)

    @Query("SELECT * FROM saved_chat_archives ORDER BY savedAt DESC")
    fun observeArchives(): Flow<List<SavedChatArchiveEntity>>

    // Block list
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun blockUser(user: BlockedUserEntity)

    @Query("DELETE FROM blocked_users WHERE usernameLower = :usernameLower")
    suspend fun unblockUser(usernameLower: String)

    @Query("SELECT * FROM blocked_users ORDER BY blockedAt DESC")
    fun observeBlockedUsers(): Flow<List<BlockedUserEntity>>
}

@Database(
    entities = [
        BookEntity::class,
        BookmarkEntity::class,
        HighlightEntity::class,
        ChatRoomEntity::class,
        ChatMessageEntity::class,
        SavedChatArchiveEntity::class,
        BlockedUserEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class ZoroReadDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
}
