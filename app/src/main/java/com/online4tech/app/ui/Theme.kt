package com.online4tech.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Online4Tech v2.0 palette — Telnet-7 inspired:
 * very dark navy background, dark-slate cards, warm yellow accent,
 * cyan/teal for terminal output.
 */

// --- Base palette (dark navy) ---
val NavyBg = Color(0xFF0A0F1A)
val NavyBgDeep = Color(0xFF070B13)
val NavySurface = Color(0xFF121A2B)
val NavyCard = Color(0xFF1A2233)
val NavyCard2 = Color(0xFF232E45)
val NavyBorder = Color(0xFF2A3648)
val AccentYellow = Color(0xFFF5C518)
val AccentCyan = Color(0xFF00E5C0)
val TerminalGreen = Color(0xFF2ECC71)
val TextLight = Color(0xFFECECEC)
val TextMuted = Color(0xFF9A9AA6)
val GreenOk = Color(0xFF2ECC71)
val RedErr = Color(0xFFE74C3C)
val RedRec = Color(0xFFE53935)

// Backwards-compatible aliases used by older screens.
val BgDark = NavyBg
val SurfaceDark = NavySurface
val CardDark = NavyCard
val GoldPrimary = AccentYellow
val GoldMuted = Color(0xFFC9931E)

enum class AppAccent { YELLOW, CYAN, GREEN }

fun AppAccent.color(): Color = when (this) {
    AppAccent.YELLOW -> AccentYellow
    AppAccent.CYAN -> AccentCyan
    AppAccent.GREEN -> TerminalGreen
}

data class AppPalette(
    val background: Color,
    val backgroundDeep: Color,
    val surface: Color,
    val card: Color,
    val card2: Color,
    val border: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val cyan: Color,
    val green: Color,
    val red: Color,
    val isDark: Boolean
)

fun darkPalette(accent: AppAccent): AppPalette = AppPalette(
    background = NavyBg,
    backgroundDeep = NavyBgDeep,
    surface = NavySurface,
    card = NavyCard,
    card2 = NavyCard2,
    border = NavyBorder,
    text = TextLight,
    muted = TextMuted,
    accent = accent.color(),
    cyan = AccentCyan,
    green = GreenOk,
    red = RedErr,
    isDark = true
)

fun lightPalette(accent: AppAccent): AppPalette = AppPalette(
    background = Color(0xFFF2F4F8),
    backgroundDeep = Color(0xFFE8ECF2),
    surface = Color.White,
    card = Color(0xFFE9EDF3),
    card2 = Color(0xFFDDE3EC),
    border = Color(0xFFC9D2DE),
    text = Color(0xFF141A26),
    muted = Color(0xFF5A6474),
    accent = accent.color(),
    cyan = Color(0xFF00897B),
    green = Color(0xFF1E8E4D),
    red = Color(0xFFC62828),
    isDark = false
)

val LocalPalette = staticCompositionLocalOf { darkPalette(AppAccent.YELLOW) }

@Composable
fun Online4TechTheme(
    dark: Boolean = true,
    accent: AppAccent = AppAccent.YELLOW,
    content: @Composable () -> Unit
) {
    val palette = if (dark) darkPalette(accent) else lightPalette(accent)
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color.Black,
            secondary = palette.cyan,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.card,
            onSurfaceVariant = palette.muted
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.Black,
            secondary = palette.cyan,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.card,
            onSurfaceVariant = palette.muted
        )
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
