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
    /** Text and icons on [navy], such as a filled button's label. */
    val onNavy: Color,
    /** Background of the blue section strips, which carry white text. */
    val strip: Color,
    /** Background of a red strip for an urgent section (emergency hotlines), under white text. */
    val stripAlert: Color,
    val red: Color,
    val redInk: Color,
    val redTint: Color,
    val gold: Color,
    /** Text for a rise (budget increases, visa-free): green that passes AA on paper in both themes. */
    val up: Color,
    /** Text for a fall or a cut: red that passes AA on paper in both themes. */
    val down: Color,
    /** Text for a caution (special visa conditions): amber that passes AA on paper in both themes. */
    val warn: Color,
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
    // Darker than the site's #8A95AA (3:1), so small notes pass WCAG AA (4.5:1) on paper and paper2.
    ink4 = Color(0xFF5F6B82),
    rule = Color(0xFFDBE3EF),
    ruleStrong = Color(0xFF9FB2CC),
    paper = Color(0xFFFFFFFF),
    paper2 = Color(0xFFF4F7FC),
    paper3 = Color(0xFFE6ECF5),
    navy = Color(0xFF0B4FD9),
    navy2 = Color(0xFF0A44BD),
    navyInk = Color(0xFF08286E),
    navyTint = Color(0xFFE8EFFF),
    onNavy = Color.White,
    strip = Color(0xFF0B4FD9),
    stripAlert = Color(0xFFB3121F),
    red = Color(0xFFC8102E),
    redInk = Color(0xFF8C0A20),
    redTint = Color(0xFFFDE7EA),
    gold = Color(0xFFB8893A),
    up = Color(0xFF146C2E),
    down = Color(0xFFB3121F),
    warn = Color(0xFF8A5300),
    bandTop = Color(0xFF0B4FD9),
    bandBottom = Color(0xFF0A44BD),
    // Home hero, after bettergov.ph's: icon circles in primary-500. The subtitle is a
    // paler blue than the site's blue-200, so it passes AA on the glass cards too.
    heroSubtitle = Color(0xFFE3EEFF),
    heroIconCircle = Color(0xFF0066EB),
    noticeBg = Color(0xFFFFF8E1),
    isDark = false,
)

// WCAG contrast (AA needs 4.5:1 for text), checked by ContrastTest for both
// palettes. Dark: ink 15:1, ink2 10:1, ink4 6:1 on paper; navy is a light blue
// for links and figures on the dark page (7:1), with dark text on it, while the
// strips keep a deeper blue under white text (5.8:1).
val DarkEd = EdPalette(
    ink = Color(0xFFE6ECF5),
    ink2 = Color(0xFFB4C2DA),
    ink4 = Color(0xFF8391AD),
    rule = Color(0xFF1F2F4F),
    ruleStrong = Color(0xFF3A5280),
    paper = Color(0xFF08111F),
    paper2 = Color(0xFF0F1B33),
    paper3 = Color(0xFF16264A),
    navy = Color(0xFF6E9BFF),
    navy2 = Color(0xFF2A5FCF),
    navyInk = Color(0xFFD6E3FF),
    navyTint = Color(0xFF14284F),
    onNavy = Color(0xFF08111F),
    strip = Color(0xFF2A5FCF),
    stripAlert = Color(0xFFB3121F),
    red = Color(0xFFFF5C6E),
    redInk = Color(0xFFFFD9DE),
    redTint = Color(0xFF4A1020),
    gold = Color(0xFFD9AE62),
    up = Color(0xFF5FD08A),
    down = Color(0xFFFF8A94),
    warn = Color(0xFFF2B84B),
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
val EdUp: Color @Composable @ReadOnlyComposable get() = LocalEd.current.up
val EdDown: Color @Composable @ReadOnlyComposable get() = LocalEd.current.down
val EdWarn: Color @Composable @ReadOnlyComposable get() = LocalEd.current.warn
val HeroSubtitle: Color @Composable @ReadOnlyComposable get() = LocalEd.current.heroSubtitle
val HeroIconCircle: Color @Composable @ReadOnlyComposable get() = LocalEd.current.heroIconCircle
