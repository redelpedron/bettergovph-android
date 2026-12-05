package io.github.redelpedron.bettergovlite.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import io.github.redelpedron.bettergovlite.ui.common.HeroGlass
import io.github.redelpedron.bettergovlite.ui.theme.DarkEd
import io.github.redelpedron.bettergovlite.ui.theme.EdPalette
import io.github.redelpedron.bettergovlite.ui.theme.LightEd
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every text color on the background it is used on meets WCAG AA (4.5:1), in both themes. */
class ContrastTest {

    private fun ratio(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return maxOf(la, lb) / minOf(la, lb)
    }

    private fun pairs(p: EdPalette): Map<String, Pair<Color, Color>> {
        val glass = HeroGlass.compositeOver(p.bandTop)
        return mapOf(
            "ink on paper" to (p.ink to p.paper),
            "ink2 on paper" to (p.ink2 to p.paper),
            "ink2 on paper3" to (p.ink2 to p.paper3),
            "ink4 notes on paper" to (p.ink4 to p.paper),
            "ink4 notes on paper2" to (p.ink4 to p.paper2),
            "navy links on paper" to (p.navy to p.paper),
            "navy links on paper2" to (p.navy to p.paper2),
            "onNavy on navy (buttons)" to (p.onNavy to p.navy),
            "LITE badge" to (p.navy to p.navyTint),
            "navyInk on navyTint (flags)" to (p.navyInk to p.navyTint),
            "white on section strips" to (Color.White to p.strip),
            "white on alert strips" to (Color.White to p.stripAlert),
            "white on band top" to (Color.White to p.bandTop),
            "white on band bottom" to (Color.White to p.bandBottom),
            "white on glass cards" to (Color.White to glass),
            "subtitle on band top" to (p.heroSubtitle to p.bandTop),
            "subtitle on band bottom" to (p.heroSubtitle to p.bandBottom),
            "subtitle on glass cards" to (p.heroSubtitle to glass),
            "selected pill on band" to (p.bandTop to Color.White),
            "red on paper" to (p.red to p.paper),
            "white on icon circles" to (Color.White to p.heroIconCircle),
            // Status text (budget rises and cuts, visa badges on their 12% tint).
            "up on paper" to (p.up to p.paper),
            "up on paper2" to (p.up to p.paper2),
            "down on paper" to (p.down to p.paper),
            "down on paper2" to (p.down to p.paper2),
            "warn on paper" to (p.warn to p.paper),
            "up on its tint" to (p.up to p.up.copy(alpha = 0.12f).compositeOver(p.paper)),
            "warn on its tint" to (p.warn to p.warn.copy(alpha = 0.12f).compositeOver(p.paper)),
            "error on its tint" to (p.red to p.red.copy(alpha = 0.12f).compositeOver(p.paper)),
            "past holidays (ink4) on paper" to (p.ink4 to p.paper),
            // Home's calendar panel sits on the band's top blue.
            "white on calendar panel" to (Color.White to p.bandTop),
            "subtitle on calendar panel" to (p.heroSubtitle to p.bandTop),
        )
    }

    @Test
    fun `text colors pass AA in light and dark`() {
        val failures = listOf("light" to LightEd, "dark" to DarkEd).flatMap { (name, p) ->
            pairs(p).mapNotNull { (what, c) ->
                val r = ratio(c.first, c.second)
                if (r < 4.5) "$name: $what is %.2f:1".format(r) else null
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
}
