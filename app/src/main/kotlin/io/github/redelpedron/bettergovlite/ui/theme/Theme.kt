package io.github.redelpedron.bettergovlite.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = EdNavy,
    onPrimary = EdPaper,
    primaryContainer = EdNavyTint,
    onPrimaryContainer = EdNavyInk,
    secondary = EdRed,
    onSecondary = EdPaper,
    secondaryContainer = Color(0xFFFDE7EA),
    onSecondaryContainer = EdRedInk,
    tertiary = EdGold,
    onTertiary = EdPaper,
    background = EdPaper,
    onBackground = EdInk,
    surface = EdPaper,
    onSurface = EdInk,
    surfaceVariant = EdPaper2,
    onSurfaceVariant = EdInk2,
    surfaceContainerLowest = EdPaper,
    surfaceContainerLow = EdPaper2,
    surfaceContainer = EdPaper2,
    surfaceContainerHigh = EdPaper3,
    surfaceContainerHighest = EdPaper3,
    outline = EdRuleStrong,
    outlineVariant = EdRule,
    error = EdRed,
    onError = EdPaper,
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = EdNavyInk,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = EdNavyTint,
    secondary = DarkRed,
    onSecondary = EdRedInk,
    tertiary = DarkGold,
    background = DarkSurface,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceHigh,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHigh,
    secondaryContainer = DarkPrimaryContainer,
    onSecondaryContainer = EdNavyTint,
    outline = EdInk4,
    outlineVariant = EdInk2,
    error = DarkRed,
)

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
 * app keeps the site's look on every phone.
 */
@Composable
fun BetterGovLiteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
