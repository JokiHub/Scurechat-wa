package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.utils.ChatThemePreset
import com.example.utils.SettingsPrefs

private val DarkColorScheme = darkColorScheme(
    primary = WhatsAppGreen,
    onPrimary = DarkBackground,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = EmeraldPrimary,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutline
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = LightSurface,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = WhatsAppTealLight,
    onSecondary = LightSurface,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutline
)

@Composable
fun SecureChatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themePreset: ChatThemePreset = SettingsPrefs.getPreset("emerald"),
    content: @Composable () -> Unit,
) {
    val useDark = darkTheme || themePreset.isDark
    val presetPrimary = Color(themePreset.primaryHex)
    val onPrimaryContrast = if (presetPrimary.luminance() > 0.5f) DarkBackground else Color.White

    val colorScheme = if (useDark) {
        val presetContainer = if (themePreset.isDark) Color(themePreset.primaryContainerHex) else presetPrimary.copy(alpha = 0.24f)
        val presetOnContainer = if (themePreset.isDark) Color(themePreset.onPrimaryContainerHex) else DarkTextPrimary
        DarkColorScheme.copy(
            primary = presetPrimary,
            onPrimary = onPrimaryContrast,
            secondary = presetPrimary,
            onSecondary = onPrimaryContrast,
            primaryContainer = presetContainer,
            onPrimaryContainer = presetOnContainer,
            background = if (themePreset.isDark) Color(themePreset.backgroundHex) else DarkBackground,
            surface = if (themePreset.isDark) Color(themePreset.surfaceHex) else DarkSurface
        )
    } else {
        LightColorScheme.copy(
            primary = presetPrimary,
            onPrimary = onPrimaryContrast,
            secondary = presetPrimary,
            onSecondary = onPrimaryContrast,
            primaryContainer = Color(themePreset.primaryContainerHex),
            onPrimaryContainer = Color(themePreset.onPrimaryContainerHex),
            background = Color(themePreset.backgroundHex),
            surface = Color(themePreset.surfaceHex)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

// Alias for backwards compatibility with template
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    SecureChatTheme(darkTheme = darkTheme, content = content)
}
