package io.github.redelpedron.bettergovlite.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * BetterGov.ph's editorial palette. Light is taken from the site's
 * src/index.css (MIT License, see licenses/MIT-BetterGov.ph.txt). The site
 * has no dark scheme, so Dark is derived from the same blues: a deep navy
 * page instead of white, the band and section strips kept blue, text in
 * pale blue-greys. Screens read the colors below, which follow the theme.
 */
@Immutable
class EdPalette(
    val ink: Color,
    val ink2: Color,
    val ink4: Color,
    val rule: Color,
    val ruleStrong: Color,
    val paper: Color,
    val paper2: Color,
    val paper3: Color,
    val navy: Color,
    val navy2: Color,
    val navyInk: Color,
    val navyTint: Color,
    val red: Color,
    val redInk: Color,
    val redTint: Color,
    val gold: Color,
    val bandTop: Color,
    val bandBottom: Color,
    val heroSubtitle: Color,
    val heroIconCircle: Color,
    val noticeBg: Color,
    val isDark: Boolean,
)

val LightEd = EdPalette(
    ink = Color(0xFF0C1B33),
    ink2 = Color(0xFF2B3A55),
    ink4 = Color(0xFF8A95AA),
    rule = Color(0xFFDBE3EF),
    ruleStrong = Color(0xFF9FB2CC),
    paper = Color(0xFFFFFFFF),
    paper2 = Color(0xFFF4F7FC),
    paper3 = Color(0xFFE6ECF5),
    navy = Color(0xFF0B4FD9),
    navy2 = Color(0xFF0A44BD),
    navyInk = Color(0xFF08286E),
    navyTint = Color(0xFFE8EFFF),
    red = Color(0xFFC8102E),
    redInk = Color(0xFF8C0A20),
    redTint = Color(0xFFFDE7EA),
    gold = Color(0xFFB8893A),
    bandTop = Color(0xFF0B4FD9),
    bandBottom = Color(0xFF0A44BD),
    // Home hero, after bettergov.ph's: subtitle in Tailwind blue-200, icon circles in primary-500.
    heroSubtitle = Color(0xFFBEDBFF),
    heroIconCircle = Color(0xFF0066EB),
    noticeBg = Color(0xFFFFF8E1),
    isDark = false,
)

// Contrast checked against paper: ink 15:1, ink2 10:1, ink4 5.7:1, navy with
// white text 4.5:1, navy text on paper 4.2:1.
val DarkEd = EdPalette(
    ink = Color(0xFFE6ECF5),
    ink2 = Color(0xFFB4C2DA),
    ink4 = Color(0xFF8391AD),
    rule = Color(0xFF1F2F4F),
    ruleStrong = Color(0xFF3A5280),
    paper = Color(0xFF08111F),
    paper2 = Color(0xFF0F1B33),
    paper3 = Color(0xFF16264A),
    navy = Color(0xFF3570E8),
    navy2 = Color(0xFF2A5FCF),
    navyInk = Color(0xFFD6E3FF),
    navyTint = Color(0xFF14284F),
    red = Color(0xFFFF5C6E),
    redInk = Color(0xFFFFD9DE),
    redTint = Color(0xFF4A1020),
    gold = Color(0xFFD9AE62),
    bandTop = Color(0xFF0B3FAE),
    bandBottom = Color(0xFF082E80),
    heroSubtitle = Color(0xFFBEDBFF),
    heroIconCircle = Color(0xFF2A6FE0),
    noticeBg = Color(0xFF2E2508),
    isDark = true,
)

val LocalEd = staticCompositionLocalOf { LightEd }

val EdInk: Color @Composable @ReadOnlyComposable get() = LocalEd.current.ink
val EdInk2: Color @Composable @ReadOnlyComposable get() = LocalEd.current.ink2
val EdInk4: Color @Composable @ReadOnlyComposable get() = LocalEd.current.ink4
val EdRule: Color @Composable @ReadOnlyComposable get() = LocalEd.current.rule
val EdPaper: Color @Composable @ReadOnlyComposable get() = LocalEd.current.paper
val EdPaper2: Color @Composable @ReadOnlyComposable get() = LocalEd.current.paper2
val EdNavy: Color @Composable @ReadOnlyComposable get() = LocalEd.current.navy
val EdNavy2: Color @Composable @ReadOnlyComposable get() = LocalEd.current.navy2
val EdNavyTint: Color @Composable @ReadOnlyComposable get() = LocalEd.current.navyTint
val EdRed: Color @Composable @ReadOnlyComposable get() = LocalEd.current.red
val HeroSubtitle: Color @Composable @ReadOnlyComposable get() = LocalEd.current.heroSubtitle
val HeroIconCircle: Color @Composable @ReadOnlyComposable get() = LocalEd.current.heroIconCircle
