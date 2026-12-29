package com.zororead.app.data.prefs

import android.content.Context
import com.zororead.app.data.chat.SupabaseConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class ReaderTheme(val label: String) {
    OBSIDIAN("Night"),
    SEPIA("Sepia"),
    PAPER("Paper"),
    AMOLED("AMOLED")
}

enum class PdfLayoutMode(val label: String) {
    SINGLE("Single Page"),
    TWO_PAGE("Two Pages"),
    VERTICAL("Scroll")
}

enum class PdfColorMode(val label: String) {
    ORIGINAL("Original"),
    NIGHT("Night"),
    SEPIA("Sepia")
}

data class ReaderPrefsState(
    val appThemeId: String = "obsidian_amber",
    val readerTheme: ReaderTheme = ReaderTheme.SEPIA,
    val fontSizeSp: Float = 18f,
    val lineHeightMultiplier: Float = 1.55f,
    val useSerifFont: Boolean = true,
    val readerDimmer: Float = 0f,
    val readerWarmth: Float = 0f,
    val epubMarginDp: Float = 22f,
    val epubJustifyText: Boolean = false,
    val pdfNightFilter: Boolean = false,
    val pdfLayoutMode: PdfLayoutMode = PdfLayoutMode.SINGLE,
    val pdfColorMode: PdfColorMode = PdfColorMode.ORIGINAL,
    val pdfKeepScreenOn: Boolean = true,
    val chatDisplayName: String = "Reader",
    val userHandle: String = "reader",
    val userBio: String = "",
    val isPrivateAccount: Boolean = true,
    val showWelcomeScreen: Boolean = true,
    val dailyGoalMinutes: Int = 15,
    val lastBackupAt: Long = 0L,
    val deviceId: String = "",
    val supabaseUrlOverride: String = "",
    val supabaseAnonKeyOverride: String = ""
) {
    val activeSupabaseUrl: String
        get() = supabaseUrlOverride.trim().ifBlank { SupabaseConfig.SUPABASE_URL.trim() }.trimEnd('/')

    val activeSupabaseKey: String
        get() = supabaseAnonKeyOverride.trim().ifBlank { SupabaseConfig.SUPABASE_ANON_KEY.trim() }

    val isSupabaseReady: Boolean
        get() = activeSupabaseUrl.startsWith("http") && activeSupabaseKey.length > 20
}

class ReaderPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("zororead_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<ReaderPrefsState> = _state.asStateFlow()

    private fun load(): ReaderPrefsState {
        val themeName = prefs.getString("reader_theme", ReaderTheme.SEPIA.name)
        val theme = ReaderTheme.entries.firstOrNull { it.name == themeName } ?: ReaderTheme.SEPIA
        val savedName = prefs.getString("chat_name", null) ?: "Reader${(100..999).random()}".also {
            prefs.edit().putString("chat_name", it).apply()
        }
        val defaultHandle = savedName.lowercase().replace(Regex("[^a-z0-9_]+"), "")
            .ifBlank { "reader" }.take(20)
        val savedHandle = prefs.getString("user_handle", null) ?: defaultHandle.also {
            prefs.edit().putString("user_handle", it).apply()
        }
        val savedDevice = prefs.getString("device_id", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("device_id", it).apply()
        }
        val pdfNight = prefs.getBoolean("pdf_night", false)
        val layoutName = prefs.getString("pdf_layout", PdfLayoutMode.SINGLE.name)
        val pdfLayout = PdfLayoutMode.entries.firstOrNull { it.name == layoutName } ?: PdfLayoutMode.SINGLE
        val colorName = prefs.getString("pdf_color", if (pdfNight) PdfColorMode.NIGHT.name else PdfColorMode.ORIGINAL.name)
        val pdfColor = PdfColorMode.entries.firstOrNull { it.name == colorName } ?: PdfColorMode.ORIGINAL
        return ReaderPrefsState(
            appThemeId = prefs.getString("app_theme_id", "obsidian_amber") ?: "obsidian_amber",
            readerTheme = theme,
            fontSizeSp = prefs.getFloat("font_size_sp", 18f),
            lineHeightMultiplier = prefs.getFloat("line_height", 1.55f),
            useSerifFont = prefs.getBoolean("use_serif", true),
            readerDimmer = prefs.getFloat("reader_dimmer", 0f).coerceIn(0f, 0.7f),
            readerWarmth = prefs.getFloat("reader_warmth", 0f).coerceIn(0f, 0.45f),
            epubMarginDp = prefs.getFloat("epub_margin_dp", 22f).coerceIn(12f, 40f),
            epubJustifyText = prefs.getBoolean("epub_justify", false),
            pdfNightFilter = pdfColor == PdfColorMode.NIGHT,
            pdfLayoutMode = pdfLayout,
            pdfColorMode = pdfColor,
            pdfKeepScreenOn = prefs.getBoolean("pdf_keep_screen_on", true),
            chatDisplayName = savedName,
            userHandle = savedHandle,
            userBio = prefs.getString("user_bio", "").orEmpty(),
            isPrivateAccount = prefs.getBoolean("is_private_account", true),
            showWelcomeScreen = prefs.getBoolean("show_welcome", true),
            dailyGoalMinutes = prefs.getInt("daily_goal_min", 15),
            lastBackupAt = prefs.getLong("last_backup_at", 0L),
            deviceId = savedDevice,
            supabaseUrlOverride = prefs.getString("sb_url", "").orEmpty(),
            supabaseAnonKeyOverride = prefs.getString("sb_key", "").orEmpty()
        )
    }

    fun setAppThemeId(id: String) {
        prefs.edit().putString("app_theme_id", id).apply()
        _state.value = _state.value.copy(appThemeId = id)
    }

    fun setReaderTheme(theme: ReaderTheme) {
        prefs.edit().putString("reader_theme", theme.name).apply()
        _state.value = _state.value.copy(readerTheme = theme)
    }

    fun setFontSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(14f, 28f)
        prefs.edit().putFloat("font_size_sp", clamped).apply()
        _state.value = _state.value.copy(fontSizeSp = clamped)
    }

    fun setLineHeight(mult: Float) {
        val clamped = mult.coerceIn(1.25f, 2.0f)
        prefs.edit().putFloat("line_height", clamped).apply()
        _state.value = _state.value.copy(lineHeightMultiplier = clamped)
    }

    fun setUseSerifFont(enabled: Boolean) {
        prefs.edit().putBoolean("use_serif", enabled).apply()
        _state.value = _state.value.copy(useSerifFont = enabled)
    }

    fun setReaderDimmer(dimmer: Float) {
        val clamped = dimmer.coerceIn(0f, 0.7f)
        prefs.edit().putFloat("reader_dimmer", clamped).apply()
        _state.value = _state.value.copy(readerDimmer = clamped)
    }

    fun setReaderWarmth(warmth: Float) {
        val clamped = warmth.coerceIn(0f, 0.45f)
        prefs.edit().putFloat("reader_warmth", clamped).apply()
        _state.value = _state.value.copy(readerWarmth = clamped)
    }

    fun setEpubMarginDp(dp: Float) {
        val clamped = dp.coerceIn(12f, 40f)
        prefs.edit().putFloat("epub_margin_dp", clamped).apply()
        _state.value = _state.value.copy(epubMarginDp = clamped)
    }

    fun setEpubJustifyText(enabled: Boolean) {
        prefs.edit().putBoolean("epub_justify", enabled).apply()
        _state.value = _state.value.copy(epubJustifyText = enabled)
    }

    fun setPdfNightFilter(enabled: Boolean) {
        val mode = if (enabled) PdfColorMode.NIGHT else PdfColorMode.ORIGINAL
        setPdfColorMode(mode)
    }

    fun setPdfLayoutMode(mode: PdfLayoutMode) {
        prefs.edit().putString("pdf_layout", mode.name).apply()
        _state.value = _state.value.copy(pdfLayoutMode = mode)
    }

    fun setPdfColorMode(mode: PdfColorMode) {
        prefs.edit()
            .putString("pdf_color", mode.name)
            .putBoolean("pdf_night", mode == PdfColorMode.NIGHT)
            .apply()
        _state.value = _state.value.copy(
            pdfColorMode = mode,
            pdfNightFilter = mode == PdfColorMode.NIGHT
        )
    }

    fun setPdfKeepScreenOn(enabled: Boolean) {
        prefs.edit().putBoolean("pdf_keep_screen_on", enabled).apply()
        _state.value = _state.value.copy(pdfKeepScreenOn = enabled)
    }

    fun setChatDisplayName(name: String) {
        val clean = name.trim().take(24).ifBlank { "Reader" }
        prefs.edit().putString("chat_name", clean).apply()
        _state.value = _state.value.copy(chatDisplayName = clean)
    }

    fun setProfileDetails(displayName: String, handle: String, bio: String, isPrivate: Boolean) {
        val cleanName = displayName.trim().take(24).ifBlank { "Reader" }
        val cleanHandle = handle.trim().lowercase().removePrefix("@")
            .replace(Regex("[^a-z0-9_]+"), "")
            .take(24)
            .ifBlank { "reader_${(100..999).random()}" }
        val cleanBio = bio.trim().take(160)
        prefs.edit()
            .putString("chat_name", cleanName)
            .putString("user_handle", cleanHandle)
            .putString("user_bio", cleanBio)
            .putBoolean("is_private_account", isPrivate)
            .apply()
        _state.value = _state.value.copy(
            chatDisplayName = cleanName,
            userHandle = cleanHandle,
            userBio = cleanBio,
            isPrivateAccount = isPrivate
        )
    }

    fun setLastBackupAt(ts: Long) {
        prefs.edit().putLong("last_backup_at", ts).apply()
        _state.value = _state.value.copy(lastBackupAt = ts)
    }

    fun setShowWelcomeScreen(enabled: Boolean) {
        prefs.edit().putBoolean("show_welcome", enabled).apply()
        _state.value = _state.value.copy(showWelcomeScreen = enabled)
    }

    fun setDailyGoalMinutes(minutes: Int) {
        val safe = minutes.coerceIn(5, 240)
        prefs.edit().putInt("daily_goal_min", safe).apply()
        _state.value = _state.value.copy(dailyGoalMinutes = safe)
    }

    fun setSupabaseCredentials(url: String, anonKey: String) {
        prefs.edit()
            .putString("sb_url", url.trim())
            .putString("sb_key", anonKey.trim())
            .apply()
        _state.value = _state.value.copy(
            supabaseUrlOverride = url.trim(),
            supabaseAnonKeyOverride = anonKey.trim()
        )
    }
}
