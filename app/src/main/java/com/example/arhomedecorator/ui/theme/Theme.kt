package com.example.arhomedecorator.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaLight,
    onPrimary = CharcoalInk,
    secondary = ForestLight,
    onSecondary = CreamInk,
    tertiary = OchreTertiary,
    background = DeepSlateBg,
    onBackground = CreamInk,
    surface = CharcoalSurface,
    onSurface = CreamInk,
    surfaceVariant = Color(0xFF2B3134),
    onSurfaceVariant = Color(0xFFC8C2B8)
)

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    secondary = ForestSecondary,
    onSecondary = Color.White,
    tertiary = OchreTertiary,
    background = AlabasterBg,
    onBackground = CharcoalInk,
    surface = WarmSandSurface,
    onSurface = CharcoalInk,
    surfaceVariant = Color(0xFFE5DDD1),
    onSurfaceVariant = Color(0xFF4C4A45)
)

@Composable
fun ARHomeDecoratorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}