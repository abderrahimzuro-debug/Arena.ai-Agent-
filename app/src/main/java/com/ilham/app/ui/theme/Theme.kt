package com.ilham.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    primaryContainer = GreenLight,
    onPrimaryContainer = GreenDark,
    secondary = Gold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEABD),
    onSecondaryContainer = Color(0xFF4E3608),
    background = Cream,
    onBackground = Ink,
    surface = Color(0xFFFFFFFF),
    onSurface = Ink,
    surfaceVariant = Color(0xFFE8EEE7),
    onSurfaceVariant = Color(0xFF40584D),
    outline = Color(0xFF8B9D90),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF83D4AA),
    onPrimary = GreenDark,
    primaryContainer = Color(0xFF214C3B),
    onPrimaryContainer = Color(0xFFD8F1E1),
    secondary = GoldLight,
    onSecondary = Color(0xFF3D2B05),
    secondaryContainer = Color(0xFF58451C),
    onSecondaryContainer = Color(0xFFFFE5A0),
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = Color(0xFF253D31),
    onSurfaceVariant = Color(0xFFB7CCBD),
    outline = Color(0xFF6E8C78),
)

@Composable
fun IlhamTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = androidx.compose.material3.Typography(),
        content = content,
    )
}
