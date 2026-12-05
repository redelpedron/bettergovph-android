package io.github.redelpedron.bettergovlite.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** The user's choice in the menu: follow the phone, or always light or dark. */
enum class ThemeMode { System, Light, Dark }

private fun EdPalette.scheme(): ColorScheme {
    val onNavy = Color.White
    return if (isDark) {
        darkColorScheme(
            primary = navy, onPrimary = onNavy, primaryContainer = navyTint, onPrimaryContainer = navyInk,
            secondary = red, onSecondary = paper, secondaryContainer = redTint, onSecondaryContainer = redInk,
            tertiary = gold, onTertiary = paper,
            background = paper, onBackground = ink, surface = paper, onSurface = ink,
            surfaceVariant = paper2, onSurfaceVariant = ink2,
            surfaceContainerLowest = paper, surfaceContainerLow = paper2, surfaceContainer = paper2,
            surfaceContainerHigh = paper3, surfaceContainerHighest = paper3,
            outline = ruleStrong, outlineVariant = rule, error = red, onError = paper,
        )
    } else {
        lightColorScheme(
            primary = navy, onPrimary = onNavy, primaryContainer = navyTint, onPrimaryContainer = navyInk,
            secondary = red, onSecondary = paper, secondaryContainer = redTint, onSecondaryContainer = redInk,
            tertiary = gold, onTertiary = paper,
            background = paper, onBackground = ink, surface = paper, onSurface = ink,
            surfaceVariant = paper2, onSurfaceVariant = ink2,
            surfaceContainerLowest = paper, surfaceContainerLow = paper2, surfaceContainer = paper2,
            surfaceContainerHigh = paper3, surfaceContainerHighest = paper3,
            outline = ruleStrong, outlineVariant = rule, error = red, onError = paper,
        )
    }
}

// Small radii keep the UI sharp, like the site's square-ish cards.
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp),
)

/**
 * Fixed BetterGov palette on purpose: no dynamic (wallpaper) color, so the
 * app keeps the site's look on every phone. Light is the site's; Dark is
 * derived from its blues (see [DarkEd]).
 */
@Composable
fun BetterGovLiteTheme(mode: ThemeMode = ThemeMode.System, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val palette = if (dark) DarkEd else LightEd
    CompositionLocalProvider(LocalEd provides palette) {
        MaterialTheme(
            colorScheme = palette.scheme(),
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
