package io.github.redelpedron.bettergovlite.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.redelpedron.bettergovlite.data.OfflineData
import io.github.redelpedron.bettergovlite.ui.common.LocalOfflineData
import io.github.redelpedron.bettergovlite.ui.common.LocalOnline
import io.github.redelpedron.bettergovlite.ui.common.OfflineBanner
import io.github.redelpedron.bettergovlite.ui.hotlines.HotlinesScreen
import io.github.redelpedron.bettergovlite.ui.theme.BetterGovLiteTheme
import io.github.redelpedron.bettergovlite.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The offline rules in docs/DESIGN.md: one strip, only while offline, and no permanent labels. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineUxTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val banner = "You're offline. Showing saved info."

    @Test
    fun `strip shows only while offline and goes when back online`() {
        val online = mutableStateOf(true)
        rule.setContent {
            CompositionLocalProvider(LocalOnline provides online.value) {
                BetterGovLiteTheme(ThemeMode.Light) { OfflineBanner() }
            }
        }
        rule.onNodeWithText(banner).assertDoesNotExist()
        online.value = false
        rule.waitForIdle()
        rule.onNodeWithText(banner).assertExists()
        online.value = true
        rule.waitForIdle()
        rule.onNodeWithText(banner).assertDoesNotExist()
    }

    @Test
    fun `built-in pages carry no works-offline label`() {
        rule.setContent {
            val offline = remember { OfflineData(rule.activity.applicationContext) }
            CompositionLocalProvider(LocalOfflineData provides offline) {
                BetterGovLiteTheme(ThemeMode.Light) { HotlinesScreen() }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("911", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        val labels = rule.onAllNodes(hasText("works offline", substring = true, ignoreCase = true)).fetchSemanticsNodes()
        assertTrue("found a \"Works offline\" label", labels.isEmpty())
        assertTrue(rule.onAllNodes(hasScrollAction()).fetchSemanticsNodes().isNotEmpty())
    }
}
