package com.zororead.app

import android.app.Application
import androidx.room.Room
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.zororead.app.data.audio.ReadingAudioEngine
import com.zororead.app.data.auth.SupabaseAuthClient
import com.zororead.app.data.chat.SupabaseChatClient
import com.zororead.app.data.db.ZoroReadDatabase
import com.zororead.app.data.dictionary.DictionaryClient
import com.zororead.app.data.notify.ChatReadStateStore
import com.zororead.app.data.notify.ZoroReadNotifier
import com.zororead.app.data.notify.ZoroReadSyncJobService
import com.zororead.app.data.prefs.ReaderPreferences
import com.zororead.app.data.social.SupabaseSocialClient
import com.zororead.app.data.stats.ReadingStatsStore
import com.zororead.app.data.transfer.BookTransferClient
import com.zororead.app.data.update.AppUpdateChecker
import com.zororead.catalog.GutendexClient
import com.zororead.catalog.OpenLibraryClient
import okio.Path.Companion.toOkioPath

class ZoroReadApp : Application(), SingletonImageLoader.Factory {
    lateinit var database: ZoroReadDatabase
        private set
    lateinit var prefs: ReaderPreferences
        private set
    lateinit var gutendex: GutendexClient
        private set
    lateinit var openLibrary: OpenLibraryClient
        private set
    lateinit var supabase: SupabaseChatClient
        private set
    lateinit var social: SupabaseSocialClient
        private set
    lateinit var auth: SupabaseAuthClient
        private set
    lateinit var updateChecker: AppUpdateChecker
        private set
    lateinit var readingStats: ReadingStatsStore
        private set
    lateinit var audioEngine: ReadingAudioEngine
        private set
    lateinit var dictionary: DictionaryClient
        private set
    lateinit var bookTransfer: BookTransferClient
        private set
    lateinit var readState: ChatReadStateStore
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            this,
            ZoroReadDatabase::class.java,
            "zororead.db"
        ).fallbackToDestructiveMigration().build()

        prefs = ReaderPreferences(this)
        gutendex = GutendexClient()
        openLibrary = OpenLibraryClient()
        supabase = SupabaseChatClient()
        social = SupabaseSocialClient()
        auth = SupabaseAuthClient(this)
        updateChecker = AppUpdateChecker()
        readingStats = ReadingStatsStore(this)
        audioEngine = ReadingAudioEngine()
        dictionary = DictionaryClient()
        bookTransfer = BookTransferClient()
        readState = ChatReadStateStore(this)
        ZoroReadNotifier.ensureChannels(this)
        ZoroReadSyncJobService.schedule(this)
    }

    // Fast memory + disk cache for book covers so scrolling feels instantaneous
    override fun newImageLoader(context: android.content.Context): ImageLoader {
        return ImageLoader.Builder(context)
            .crossfade(true)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("cover_cache").toOkioPath())
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .build()
    }
}
