package com.example.campusfix.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Orange,
    onPrimary = Color.White,
    primaryContainer = OrangeLight,
    onPrimaryContainer = Color(0xFF3A1000),
    secondary = Maroon,
    onSecondary = Color.White,
    secondaryContainer = MaroonLight,
    onSecondaryContainer = Color(0xFF3F000B),
    background = Neutral99,
    onBackground = Neutral10,
    surface = Neutral99,
    onSurface = Neutral10,
    error = PriorityCritical
)

private val DarkColors = darkColorScheme(
    primary = OrangeDark,
    onPrimary = Color(0xFF5A1D00),
    primaryContainer = Color(0xFF822C00),
    onPrimaryContainer = OrangeLight,
    secondary = MaroonDark,
    onSecondary = Color(0xFF5F1220),
    secondaryContainer = Color(0xFF7A2B37),
    onSecondaryContainer = MaroonLight,
    background = SurfaceDark,
    onBackground = Color(0xFFEDE0DC),
    surface = SurfaceDark,
    onSurface = Color(0xFFEDE0DC),
    error = Color(0xFFFFB4AB)
)

@Composable
fun CampusFixTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}