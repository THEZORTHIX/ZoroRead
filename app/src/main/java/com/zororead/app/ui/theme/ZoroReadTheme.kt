package com.zororead.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.zororead.app.data.prefs.ReaderTheme

data class AppThemePreset(
    val id: String,
    val label: String,
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val cardAlt: Color,
    val border: Color,
    val accent: Color,
    val accentSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val danger: Color = Color(0xFFFF6B6B),
    val success: Color = Color(0xFF3ED598)
)

val ZoroReadThemePresets = listOf(
    AppThemePreset(
        id = "obsidian_amber",
        label = "Obsidian",
        isDark = true,
        bg = Color(0xFF0E1117),
        card = Color(0xFF171C26),
        cardAlt = Color(0xFF1F2633),
        border = Color(0x28FFFFFF),
        accent = Color(0xFFF2B66D),
        accentSoft = Color(0x33F2B66D),
        textPrimary = Color(0xFFF4F1EA),
        textSecondary = Color(0xFFA9B1C1),
        textMuted = Color(0xFF6F7787)
    ),
    AppThemePreset(
        id = "midnight_glass",
        label = "Midnight",
        isDark = true,
        bg = Color(0xFF0B0E1A),
        card = Color(0xFF14192B),
        cardAlt = Color(0xFF1E2540),
        border = Color(0x2E8C7BFF),
        accent = Color(0xFF8C7BFF),
        accentSoft = Color(0x338C7BFF),
        textPrimary = Color(0xFFF3F4FF),
        textSecondary = Color(0xFFA4ADD0),
        textMuted = Color(0xFF6D769A)
    ),
    AppThemePreset(
        id = "emerald_forest",
        label = "Forest",
        isDark = true,
        bg = Color(0xFF0B1411),
        card = Color(0xFF13221D),
        cardAlt = Color(0xFF1B3029),
        border = Color(0x283ED598),
        accent = Color(0xFF3ED598),
        accentSoft = Color(0x333ED598),
        textPrimary = Color(0xFFEDF7F3),
        textSecondary = Color(0xFF9AC2B3),
        textMuted = Color(0xFF628678)
    ),
    AppThemePreset(
        id = "crimson_dusk",
        label = "Dusk",
        isDark = true,
        bg = Color(0xFF140C12),
        card = Color(0xFF21141E),
        cardAlt = Color(0xFF2E1C29),
        border = Color(0x28FF6B9D),
        accent = Color(0xFFFF6B9D),
        accentSoft = Color(0x33FF6B9D),
        textPrimary = Color(0xFFFBF1F5),
        textSecondary = Color(0xFFC9A6B5),
        textMuted = Color(0xFF8A6878)
    ),
    AppThemePreset(
        id = "amoled",
        label = "AMOLED",
        isDark = true,
        bg = Color(0xFF000000),
        card = Color(0xFF101012),
        cardAlt = Color(0xFF1A1A1E),
        border = Color(0x24FFFFFF),
        accent = Color(0xFFF2B66D),
        accentSoft = Color(0x33F2B66D),
        textPrimary = Color(0xFFEEEEEE),
        textSecondary = Color(0xFF9E9EA4),
        textMuted = Color(0xFF68686F)
    ),
    AppThemePreset(
        id = "paper_light",
        label = "Paper",
        isDark = false,
        bg = Color(0xFFF6F3EC),
        card = Color(0xFFFFFFFF),
        cardAlt = Color(0xFFEBE6DA),
        border = Color(0x1E000000),
        accent = Color(0xFF9A5B25),
        accentSoft = Color(0x249A5B25),
        textPrimary = Color(0xFF231F1A),
        textSecondary = Color(0xFF635A4E),
        textMuted = Color(0xFF938A7C)
    )
)

fun findThemePreset(id: String): AppThemePreset =
    ZoroReadThemePresets.firstOrNull { it.id == id } ?: ZoroReadThemePresets.first()

val LocalAppPalette = compositionLocalOf { ZoroReadThemePresets.first() }

object ZoroReadColors {
    val Bg: Color @Composable get() = LocalAppPalette.current.bg
    val Card: Color @Composable get() = LocalAppPalette.current.card
    val CardAlt: Color @Composable get() = LocalAppPalette.current.cardAlt
    val Border: Color @Composable get() = LocalAppPalette.current.border
    val Accent: Color @Composable get() = LocalAppPalette.current.accent
    val AccentSoft: Color @Composable get() = LocalAppPalette.current.accentSoft
    val TextPrimary: Color @Composable get() = LocalAppPalette.current.textPrimary
    val TextSecondary: Color @Composable get() = LocalAppPalette.current.textSecondary
    val TextMuted: Color @Composable get() = LocalAppPalette.current.textMuted
    val Danger: Color @Composable get() = LocalAppPalette.current.danger
    val Success: Color @Composable get() = LocalAppPalette.current.success
}

data class ReaderPalette(
    val background: Color,
    val surface: Color,
    val text: Color,
    val textMuted: Color,
    val accent: Color
)

fun ReaderTheme.palette(): ReaderPalette = when (this) {
    ReaderTheme.OBSIDIAN -> ReaderPalette(
        background = Color(0xFF12151D),
        surface = Color(0xFF1B202C),
        text = Color(0xFFEAE6DD),
        textMuted = Color(0xFF9098A8),
        accent = Color(0xFFF2B66D)
    )
    ReaderTheme.SEPIA -> ReaderPalette(
        background = Color(0xFFF4ECD8),
        surface = Color(0xFFEAE0C8),
        text = Color(0xFF3B2F23),
        textMuted = Color(0xFF7A6855),
        accent = Color(0xFF9A5B25)
    )
    ReaderTheme.PAPER -> ReaderPalette(
        background = Color(0xFFFAFAFA),
        surface = Color(0xFFEFEFEF),
        text = Color(0xFF1D1D1F),
        textMuted = Color(0xFF66666B),
        accent = Color(0xFF2563EB)
    )
    ReaderTheme.AMOLED -> ReaderPalette(
        background = Color(0xFF000000),
        surface = Color(0xFF111111),
        text = Color(0xFFE2E2E2),
        textMuted = Color(0xFF777777),
        accent = Color(0xFFF2B66D)
    )
}

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun ZoroReadTheme(
    presetId: String = "obsidian_amber",
    content: @Composable () -> Unit
) {
    val preset = findThemePreset(presetId)
    val scheme = if (preset.isDark) {
        darkColorScheme(
            primary = preset.accent,
            onPrimary = Color(0xFF161310),
            background = preset.bg,
            onBackground = preset.textPrimary,
            surface = preset.card,
            onSurface = preset.textPrimary,
            secondary = preset.accent
        )
    } else {
        lightColorScheme(
            primary = preset.accent,
            onPrimary = Color.White,
            background = preset.bg,
            onBackground = preset.textPrimary,
            surface = preset.card,
            onSurface = preset.textPrimary,
            secondary = preset.accent
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !preset.isDark
            controller.isAppearanceLightNavigationBars = !preset.isDark
        }
    }
    CompositionLocalProvider(LocalAppPalette provides preset) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            content = content
        )
    }
}

@Composable
fun InkSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    color: Color = ZoroReadColors.Card,
    borderColor: Color = ZoroReadColors.Border,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        shape = shape,
        color = color,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box { content() }
    }
}
