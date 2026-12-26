package com.zororead.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zororead.app.data.prefs.ReaderTheme

object ZoroReadColors {
    val Bg = Color(0xFF0E1117)
    val Card = Color(0xFF171C26)
    val CardAlt = Color(0xFF1F2633)
    val Border = Color(0x28FFFFFF)
    val Accent = Color(0xFFF2B66D) // Warm literary amber
    val AccentSoft = Color(0x33F2B66D)
    val TextPrimary = Color(0xFFF4F1EA)
    val TextSecondary = Color(0xFFA9B1C1)
    val TextMuted = Color(0xFF6F7787)
    val Danger = Color(0xFFFF6B6B)
    val Success = Color(0xFF3ED598)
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
        accent = ZoroReadColors.Accent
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
        accent = ZoroReadColors.Accent
    )
}

private val AppColorScheme = darkColorScheme(
    primary = ZoroReadColors.Accent,
    onPrimary = Color(0xFF1D160B),
    background = ZoroReadColors.Bg,
    onBackground = ZoroReadColors.TextPrimary,
    surface = ZoroReadColors.Card,
    onSurface = ZoroReadColors.TextPrimary,
    secondary = Color(0xFF6EC1E4)
)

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
fun ZoroReadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = AppTypography,
        content = content
    )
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
