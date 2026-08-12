package com.example.nerugyakusan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightScheme = lightColorScheme(
    primary = NightInk,
    onPrimary = MoonPaper,
    primaryContainer = ColorTokens.LightPrimaryContainer,
    onPrimaryContainer = NightInk,
    secondary = ColorTokens.LightSecondary,
    onSecondary = NightInk,
    secondaryContainer = ColorTokens.LightSecondaryContainer,
    onSecondaryContainer = NightInk,
    tertiary = ColorTokens.LightTertiary,
    onTertiary = NightInk,
    background = DayBackground,
    onBackground = DayInk,
    surface = DaySurface,
    onSurface = DayInk,
    surfaceVariant = ColorTokens.LightSurfaceVariant,
    onSurfaceVariant = DayMuted,
    outline = DayOutline,
    error = ColorTokens.Error,
)

private val DarkScheme = darkColorScheme(
    primary = Dawn,
    onPrimary = NightInk,
    primaryContainer = ColorTokens.DarkPrimaryContainer,
    onPrimaryContainer = MoonPaper,
    secondary = QuietMint,
    onSecondary = NightInk,
    secondaryContainer = ColorTokens.DarkSecondaryContainer,
    onSecondaryContainer = MoonPaper,
    tertiary = Warning,
    onTertiary = NightInk,
    background = NightInk,
    onBackground = MoonPaper,
    surface = NightSurface,
    onSurface = MoonPaper,
    surfaceVariant = NightSurfaceRaised,
    onSurfaceVariant = ColorTokens.DarkMuted,
    outline = Twilight,
    error = ColorTokens.DarkError,
)

@Composable
fun NeruGyakusanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = NeruTypography,
        content = content,
    )
}

private object ColorTokens {
    val LightPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFFFDCC6)
    val LightSecondary = androidx.compose.ui.graphics.Color(0xFF28736C)
    val LightSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFBCECE5)
    val LightTertiary = androidx.compose.ui.graphics.Color(0xFF8A5D00)
    val LightSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFE8E7EC)
    val Error = androidx.compose.ui.graphics.Color(0xFFB3261E)
    val DarkPrimaryContainer = androidx.compose.ui.graphics.Color(0xFF633D24)
    val DarkSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF174F4A)
    val DarkMuted = androidx.compose.ui.graphics.Color(0xFFC8CAD7)
    val DarkError = androidx.compose.ui.graphics.Color(0xFFFFB4AB)
}
