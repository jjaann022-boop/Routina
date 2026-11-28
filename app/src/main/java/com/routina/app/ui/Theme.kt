package com.routina.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

val Bg = Color(0xFF0B0D17)
val Card = Color(0xFF151827)
val CardHigh = Color(0xFF1E2235)
val Muted = Color(0xFF8D93AD)
val Accent = Color(0xFF8B6CFF)

val Gradients = listOf(
    listOf(Color(0xFF7C5CFF), Color(0xFF22C7E8)),
    listOf(Color(0xFFFF5F8F), Color(0xFFFF9966)),
    listOf(Color(0xFF11B981), Color(0xFF84E05A)),
    listOf(Color(0xFFF59E0B), Color(0xFFFFD84D)),
    listOf(Color(0xFF3B6CFF), Color(0xFFB14DFF))
)

fun gradient(index: Int) = Brush.linearGradient(Gradients[Math.floorMod(index, Gradients.size)])

@Composable
fun RoutinaTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = Accent, onPrimary = Color.White,
        secondaryContainer = Color(0xFF332C5C), onSecondaryContainer = Color.White,
        background = Bg, onBackground = Color.White,
        surface = Bg, onSurface = Color.White,
        surfaceVariant = CardHigh, onSurfaceVariant = Muted,
        surfaceContainer = Card, surfaceContainerLow = Card,
        surfaceContainerHigh = CardHigh, surfaceContainerHighest = CardHigh
    )
    // The interface is Arabic, so lay it out right to left on any device language.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
