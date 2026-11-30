package com.samuv.mtcapsule.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.samuv.mtcapsule.model.ThemeMode

data class HigPalette(
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val label: Color,
    val secondary: Color,
    val separator: Color,
    val fill: Color,
    val blue: Color,
    val green: Color,
    val red: Color,
    val orange: Color,
)

private val LightHigPalette = HigPalette(
    isDark = false,
    bg = HigLightBg,
    card = HigLightCard,
    label = HigLightLabel,
    secondary = HigLightSecondary,
    separator = HigLightSeparator,
    fill = HigLightFill,
    blue = HigLightBlue,
    green = HigLightGreen,
    red = HigLightRed,
    orange = HigLightOrange,
)

private val DarkHigPalette = HigPalette(
    isDark = true,
    bg = HigDarkBg,
    card = HigDarkCard,
    label = HigDarkLabel,
    secondary = HigDarkSecondary,
    separator = HigDarkSeparator,
    fill = HigDarkFill,
    blue = HigDarkBlue,
    green = HigDarkGreen,
    red = HigDarkRed,
    orange = HigDarkOrange,
)

val LocalHigPalette = staticCompositionLocalOf { DarkHigPalette }

private val HigDarkScheme = darkColorScheme(
    primary = HigDarkBlue,
    onPrimary = Color.White,
    primaryContainer = HigDarkBlue.copy(alpha = 0.22f),
    onPrimaryContainer = HigDarkBlue,
    background = HigDarkBg,
    onBackground = HigDarkLabel,
    surface = HigDarkCard,
    onSurface = HigDarkLabel,
    surfaceContainerLow = HigDarkCard,
    surfaceContainer = HigDarkCard,
    surfaceContainerHigh = HigDarkFill,
    onSurfaceVariant = HigDarkSecondary,
    outlineVariant = HigDarkSeparator,
    error = HigDarkRed,
)

private val HigLightScheme = lightColorScheme(
    primary = HigLightBlue,
    onPrimary = Color.White,
    primaryContainer = HigLightBlue.copy(alpha = 0.14f),
    onPrimaryContainer = HigLightBlue,
    background = HigLightBg,
    onBackground = HigLightLabel,
    surface = HigLightCard,
    onSurface = HigLightLabel,
    surfaceContainerLow = HigLightCard,
    surfaceContainer = HigLightCard,
    surfaceContainerHigh = HigLightFill,
    onSurfaceVariant = HigLightSecondary,
    outlineVariant = HigLightSeparator,
    error = HigLightRed,
)

@Composable
fun MTCapsuleTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DAY -> false
        ThemeMode.NIGHT, ThemeMode.OLED -> true
    }

    val higPalette = if (darkTheme) DarkHigPalette else LightHigPalette
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> HigDarkScheme
        else -> HigLightScheme
    }

    val colorScheme = if (darkTheme) {
        baseScheme.copy(
            background = Color.Black,
            surface = HigDarkCard,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = HigDarkCard,
            surfaceContainer = HigDarkCard,
            surfaceContainerHigh = HigDarkFill,
        )
    } else {
        baseScheme
    }

    CompositionLocalProvider(LocalHigPalette provides higPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
