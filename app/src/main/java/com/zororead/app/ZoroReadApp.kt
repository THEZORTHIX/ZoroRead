package com.zororead.app

import android.app.Application
import androidx.room.Room
import com.zororead.app.data.auth.SupabaseAuthClient
import com.zororead.app.data.chat.SupabaseChatClient
import com.zororead.app.data.db.ZoroReadDatabase
import com.zororead.app.data.prefs.ReaderPreferences
import com.zororead.app.data.social.SupabaseSocialClient
import com.zororead.app.data.stats.ReadingStatsStore
import com.zororead.app.data.update.AppUpdateChecker
import com.zororead.catalog.GutendexClient
import com.zororead.catalog.OpenLibraryClient

class ZoroReadApp : Application() {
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
    }
}
