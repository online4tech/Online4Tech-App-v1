package com.online4tech.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF0F0F12)
val SurfaceDark = Color(0xFF1A1A1F)
val CardDark = Color(0xFF23232A)
val GoldPrimary = Color(0xFFF0B429)
val GoldMuted = Color(0xFFC9931E)
val TextLight = Color(0xFFECECEC)
val TextMuted = Color(0xFF9A9AA6)
val GreenOk = Color(0xFF2ECC71)
val RedErr = Color(0xFFE74C3C)

private val Online4TechColors = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = Color.Black,
    secondary = GoldMuted,
    background = BgDark,
    onBackground = TextLight,
    surface = SurfaceDark,
    onSurface = TextLight,
    surfaceVariant = CardDark,
    onSurfaceVariant = TextMuted
)

@Composable
fun Online4TechTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Online4TechColors,
        content = content
    )
}
