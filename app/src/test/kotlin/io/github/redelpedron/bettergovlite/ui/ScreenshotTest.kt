package io.github.redelpedron.bettergovlite.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import io.github.redelpedron.bettergovlite.BetterGovLiteApp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.ui.common.LocalCommonsPhotos
import io.github.redelpedron.bettergovlite.ui.common.LocalOfflineData
import io.github.redelpedron.bettergovlite.ui.theme.BetterGovLiteTheme
import io.github.redelpedron.bettergovlite.ui.theme.LocalThemePrefs
import io.github.redelpedron.bettergovlite.ui.theme.ThemeMode
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The README and download page screenshots, rendered from the real app.
 *
 * Runs only when asked (`./gradlew testDebugUnitTest -Pscreenshots=<dir>`,
 * see .github/workflows/screenshots.yml); a normal test run skips it. The
 * app loads live data from bettergov.ph as on a phone, so a screen whose
 * request fails is still captured, showing its retry message.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// A common phone: 360 x 800 dp at 2x, 720 x 1600 pixels.
@Config(sdk = [36], qualifiers = "w360dp-h800dp-xhdpi")
class ScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val outDir: String? = System.getProperty("screenshots")?.takeIf { it.isNotBlank() }

    @Before
    fun onlyWhenAsked() = assumeTrue("Screenshots are taken only with -Pscreenshots=<dir>", outDir != null)

    private fun string(id: Int) = rule.activity.getString(id)

    private fun show(mode: ThemeMode) {
        val app = rule.activity.application as BetterGovLiteApp
        rule.setContent {
            BetterGovLiteTheme(mode) {
                CompositionLocalProvider(
                    LocalOfflineData provides app.offline,
                    LocalThemePrefs provides app.themePrefs,
                    LocalCommonsPhotos provides app.photos,
                ) { BetterGovLiteAppUi(app.api) }
            }
        }
    }

    /** Waits up to [ms] for [text] (live data); captures either way. */
    private fun settle(text: String? = null, ms: Long = 20_000) {
        if (text != null) {
            try {
                rule.waitUntil(ms) { rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }
            } catch (_: Throwable) {
                // Not there in time: capture what the screen shows.
            }
        }
        // Let images and the last results draw.
        Thread.sleep(1_500)
        rule.waitForIdle()
    }

    private fun capture(name: String) {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val file = File(outDir!!, "$name.png")
        file.parentFile?.mkdirs()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tab(label: Int) {
        val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        rule.onNode(hasText(string(label)) and isTab).performClick()
    }

    @Test
    fun light() {
        show(ThemeMode.Light)
        settle(string(R.string.home_trending))
        settle("Business")
        capture("home")

        tab(R.string.tab_hotlines)
        settle("911")
        capture("hotlines")

        // The Office of the President, with the official portrait, as in the gallery.
        tab(R.string.tab_government)
        settle("Executive")
        try {
            rule.onAllNodes(hasText("Executive")).onFirst().performClick()
            settle("Office of the President")
            rule.onAllNodes(hasText("Office of the President", ignoreCase = true)).onFirst().performClick()
            settle("President")
        } catch (_: Throwable) {
            // The directory changed: capture the Government tab instead.
        }
        capture("government")

        tab(R.string.tab_projects)
        settle("Contract cost")
        capture("projects")

        rule.onNode(hasContentDescription(string(R.string.menu_more))).performClick()
        rule.waitForIdle()
        rule.onNode(hasText(string(R.string.menu_budget))).performClick()
        settle("2027")
        capture("peoples-budget")
    }

    @Test
    fun dark() {
        show(ThemeMode.Dark)
        settle(string(R.string.home_trending))
        settle("Business")
        capture("home-dark")
    }
}
