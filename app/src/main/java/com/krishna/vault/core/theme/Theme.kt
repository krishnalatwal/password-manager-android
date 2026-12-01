package com.krishna.vault.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColors = darkColorScheme(
    primary = AccentBlue,
    secondary = AccentTeal,
    tertiary = AccentTeal,
    background = SurfaceDark,
    surface = SurfaceDarkElevated,
    onBackground = androidx.compose.ui.graphics.Color(0xFFF1F5F9),
    onSurface = androidx.compose.ui.graphics.Color(0xFFF1F5F9),
    error = DangerRed,
)
private val LightColors = lightColorScheme(
    primary = DeepBlue,
    secondary = AccentBlue,
    tertiary = AccentTeal,
    background = androidx.compose.ui.graphics.Color(0xFFF8FAFC),
    surface = androidx.compose.ui.graphics.Color.White,
    error = DangerRed,
)

enum class AppTheme { SYSTEM, LIGHT, DARK }

/** Dark-first: SYSTEM follows the device, which most users keep dark. */
@Composable
fun VaultTheme(theme: AppTheme = AppTheme.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (theme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
