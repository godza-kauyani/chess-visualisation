package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// --- Dynamic Color Schemes based on Selected Theme ---

private val ElegantDarkColorScheme = darkColorScheme(
    primary = ElegantDarkPrimary,
    onPrimary = ElegantDarkOnPrimary,
    secondary = ElegantDarkSecondary,
    onSecondary = ElegantDarkOnSecondary,
    background = ElegantDarkBackground,
    onBackground = ElegantDarkOnBackground,
    surface = ElegantDarkSurface,
    onSurface = ElegantDarkOnSurface,
    primaryContainer = ElegantDarkPrimaryContainer,
    onPrimaryContainer = ElegantDarkOnPrimaryContainer,
    secondaryContainer = ElegantDarkSecondaryContainer,
    onSecondaryContainer = ElegantDarkOnSecondaryContainer,
    error = ElegantDarkError
)

private val SlateColorScheme = ElegantDarkColorScheme

private val ClassicColorScheme = darkColorScheme(
    primary = ClassicPrimary,
    onPrimary = Color.White,
    secondary = ClassicGreenDark,
    onSecondary = Color.White,
    background = ClassicBackground,
    onBackground = Color.White,
    surface = ClassicSurface,
    onSurface = Color.White,
    primaryContainer = ClassicGreenLight,
    onPrimaryContainer = ClassicBackground
)

private val WoodColorScheme = darkColorScheme(
    primary = WoodPrimary,
    onPrimary = Color.White,
    secondary = WoodWalnutDark,
    onSecondary = Color.White,
    background = WoodBackground,
    onBackground = Color.White,
    surface = WoodSurface,
    onSurface = Color.White,
    primaryContainer = WoodAshLight,
    onPrimaryContainer = WoodBackground
)

private val CosmicColorScheme = darkColorScheme(
    primary = CosmicSpaceLight,
    onPrimary = Color.White,
    secondary = CosmicPrimary,
    onSecondary = Color.White,
    background = CosmicBackground,
    onBackground = Color.White,
    surface = CosmicSurface,
    onSurface = Color.White,
    primaryContainer = CosmicSpaceLight,
    onPrimaryContainer = CosmicBackground
)

@Composable
fun ChessVisionTheme(
    themeName: String = "slate",
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeName.lowercase()) {
        "classic" -> ClassicColorScheme
        "wood" -> WoodColorScheme
        "cosmic" -> CosmicColorScheme
        else -> SlateColorScheme // Default Slate
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
