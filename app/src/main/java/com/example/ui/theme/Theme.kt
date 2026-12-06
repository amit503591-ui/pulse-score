package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class PulseExtendedColors(
    val liveBadge: Color,
    val liveBadgeBg: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val winHighlight: Color,
    val goldAccent: Color,
    val scrimBottom: Color
)

private val DarkExtendedColors = PulseExtendedColors(
    liveBadge = LiveCrimson,
    liveBadgeBg = LiveCrimsonContainerDark,
    cardSurface = CardSlateDark,
    cardElevated = ElevatedSlateDark,
    cardBorder = BorderSlateDark,
    winHighlight = ElectricEmerald,
    goldAccent = ChampionshipGold,
    scrimBottom = ObsidianArena
)

private val LightExtendedColors = PulseExtendedColors(
    liveBadge = LiveCrimsonLight,
    liveBadgeBg = LiveCrimsonContainerLight,
    cardSurface = DaylightSurface,
    cardElevated = DaylightSurfaceVariant,
    cardBorder = DaylightCardBorder,
    winHighlight = TurfEmeraldLight,
    goldAccent = GoldAccentLight,
    scrimBottom = Color(0xFF0B0E14)
)

val LocalPulseColors = staticCompositionLocalOf { LightExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = ElectricEmerald,
    onPrimary = OnEmeraldDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = OnEmeraldContainerDark,
    secondary = BroadcastCyan,
    onSecondary = OnCyanDark,
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = OnCyanContainerDark,
    tertiary = ChampionshipGold,
    onTertiary = OnGoldDark,
    tertiaryContainer = GoldContainerDark,
    onTertiaryContainer = OnGoldContainerDark,
    background = ObsidianArena,
    onBackground = ChalkWhite,
    surface = DeepStadiumSlate,
    onSurface = ChalkWhite,
    surfaceVariant = CardSlateDark,
    onSurfaceVariant = MutedSteel,
    surfaceContainerLow = DeepStadiumSlate,
    surfaceContainer = CardSlateDark,
    surfaceContainerHigh = ElevatedSlateDark,
    outline = BorderSlateDark,
    outlineVariant = SubtleBorderDark,
    error = LiveCrimson,
    onError = OnLiveCrimson,
    errorContainer = LiveCrimsonContainerDark,
    onErrorContainer = OnLiveCrimsonContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = TurfEmeraldLight,
    onPrimary = OnEmeraldLight,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = OnEmeraldContainerLight,
    secondary = BroadcastBlueLight,
    onSecondary = OnBlueLight,
    secondaryContainer = BlueContainerLight,
    onSecondaryContainer = OnBlueContainerLight,
    tertiary = GoldAccentLight,
    background = DaylightBackground,
    onBackground = InkDark,
    surface = DaylightSurface,
    onSurface = InkDark,
    surfaceVariant = DaylightSurfaceVariant,
    onSurfaceVariant = SlateSecondaryLight,
    surfaceContainerLow = DaylightSurface,
    surfaceContainer = DaylightSurface,
    surfaceContainerHigh = DaylightSurfaceVariant,
    outline = DaylightCardBorder,
    outlineVariant = DaylightSurfaceVariant,
    error = LiveCrimsonLight,
    onError = Color.White,
    errorContainer = LiveCrimsonContainerLight,
    onErrorContainer = OnLiveCrimsonContainerLight
)

enum class ThemePreference {
    DARK, LIGHT, SYSTEM
}

@Composable
fun PulseScoreTheme(
    themePreference: ThemePreference = ThemePreference.LIGHT,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDarkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalPulseColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
