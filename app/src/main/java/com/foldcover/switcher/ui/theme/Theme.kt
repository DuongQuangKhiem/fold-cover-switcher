package com.foldcover.switcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF090D16)
val SlateSurface = Color(0xFF111827)
val SlateCard = Color(0xFF182234)
val SlateBorder = Color(0xFF28354D)
val CyanAccent = Color(0xFF38BDF8)
val CyanContainer = Color(0xFF0C4A6E)
val EmeraldOk = Color(0xFF10B981)
val AmberWarn = Color(0xFFF59E0B)
val RoseError = Color(0xFFF43F5E)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)

private val FoldDarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = Color(0xFF042F40),
    primaryContainer = CyanContainer,
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = EmeraldOk,
    onSecondary = Color(0xFF022C22),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder,
    error = RoseError,
    onError = Color.White,
)

@Composable
fun FoldCoverTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FoldDarkColorScheme,
        content = content,
    )
}
