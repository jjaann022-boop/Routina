package com.routina.app.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.routina.app.core.Prefs
import com.routina.app.core.ThemeMode

data class Palette(
    val dark: Boolean,
    val bg: Color,
    val card: Color,
    val cardHigh: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val warningBg: Color,
    val warning: Color,
    val success: Color
)

private val DarkPalette = Palette(
    true, Color(0xFF0B0D17), Color(0xFF151827), Color(0xFF1E2235), Color(0xFFF2F3FA),
    Color(0xFF9CA2BC), Color(0xFF8B6CFF), Color(0xFF3A2A12), Color(0xFFFFC857), Color(0xFF35D69B)
)

private val LightPalette = Palette(
    false, Color(0xFFF5F6FB), Color(0xFFFFFFFF), Color(0xFFE9EBF5), Color(0xFF151827),
    Color(0xFF5C627C), Color(0xFF6A47F0), Color(0xFFFFF0CF), Color(0xFF8A5A00), Color(0xFF0E8A5F)
)

private val LocalPalette = staticCompositionLocalOf { DarkPalette }

val Bg: Color @Composable get() = LocalPalette.current.bg
val Card: Color @Composable get() = LocalPalette.current.card
val CardHigh: Color @Composable get() = LocalPalette.current.cardHigh
val Ink: Color @Composable get() = LocalPalette.current.text
val Muted: Color @Composable get() = LocalPalette.current.muted
val Accent: Color @Composable get() = LocalPalette.current.accent
val WarningBg: Color @Composable get() = LocalPalette.current.warningBg
val Warning: Color @Composable get() = LocalPalette.current.warning
val Success: Color @Composable get() = LocalPalette.current.success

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
    val dark = when (Prefs.theme) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val p = if (dark) DarkPalette else LightPalette
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val colors = base.copy(
        primary = p.accent, onPrimary = Color.White,
        secondaryContainer = if (dark) Color(0xFF332C5C) else Color(0xFFE5DEFF),
        onSecondaryContainer = p.text,
        background = p.bg, onBackground = p.text,
        surface = p.bg, onSurface = p.text,
        surfaceVariant = p.cardHigh, onSurfaceVariant = p.muted,
        surfaceContainer = p.card, surfaceContainerLow = p.card,
        surfaceContainerHigh = p.card, surfaceContainerHighest = p.cardHigh
    )
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    // Direction follows the in-app language, not the device language.
    val direction = if (Prefs.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalPalette provides p, LocalLayoutDirection provides direction) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
