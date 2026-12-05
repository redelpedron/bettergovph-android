package io.github.redelpedron.bettergovlite.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import io.github.redelpedron.bettergovlite.data.OfflineData
import io.github.redelpedron.bettergovlite.ui.common.LocalOfflineData
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.compose.ui.unit.Density
import io.github.redelpedron.bettergovlite.ui.common.AppBottomBar
import io.github.redelpedron.bettergovlite.ui.common.AppHeader
import io.github.redelpedron.bettergovlite.ui.common.BottomItem
import io.github.redelpedron.bettergovlite.ui.common.HeroBand
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.PersonAvatar
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.holidays.HolidaysScreen
import io.github.redelpedron.bettergovlite.ui.hotlines.HotlinesScreen
import io.github.redelpedron.bettergovlite.ui.philippines.PhilippinesScreen
import io.github.redelpedron.bettergovlite.ui.theme.BetterGovLiteTheme
import io.github.redelpedron.bettergovlite.ui.theme.ThemeMode
import io.github.redelpedron.bettergovlite.ui.transparency.TransparencyScreen
import io.github.redelpedron.bettergovlite.ui.more.MoreScreen
import io.github.redelpedron.bettergovlite.ui.about.TermsScreen
import io.github.redelpedron.bettergovlite.ui.government.GlanceScreen
import io.github.redelpedron.bettergovlite.ui.government.SalaryScreen
import io.github.redelpedron.bettergovlite.ui.government.WebsitesScreen
import io.github.redelpedron.bettergovlite.data.Websites
import io.github.redelpedron.bettergovlite.data.GovGuide
import io.github.redelpedron.bettergovlite.ui.charts.ChartsContent
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.data.Budget
import io.github.redelpedron.bettergovlite.R
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders real screens and the shared pieces, in both themes and at double
 * text size, and runs Android's accessibility checks (Accessibility Test
 * Framework: labels, touch targets, contrast) plus our own: everything
 * tappable has something for TalkBack to read, and every screen has headings.
 * Screens that need the network are left out; they are built from the same
 * shared pieces.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class AccessibilityTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun check(mode: ThemeMode, fontScale: Float = 2f, waitFor: SemanticsMatcher? = null, content: @Composable () -> Unit) {
        rule.setContent {
            val d = LocalDensity.current
            val offline = remember { OfflineData(rule.activity.applicationContext) }
            CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale), LocalOfflineData provides offline) {
                BetterGovLiteTheme(mode) { content() }
            }
        }
        if (waitFor != null) rule.waitUntil(10_000) { rule.onAllNodes(waitFor).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()

        val unlabeled = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { n ->
            val c = n.config
            val text = c.getOrNull(SemanticsProperties.Text).orEmpty().joinToString("").isNotBlank() ||
                c.getOrNull(SemanticsProperties.EditableText)?.text?.isNotBlank() == true
            val desc = c.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString("").isNotBlank()
            val label = c.getOrNull(SemanticsActions.OnClick)?.label?.isNotBlank() == true
            !text && !desc && !label
        }
        assertTrue("Tappable without a label: ${unlabeled.map { it.config }}", unlabeled.isEmpty())
        assertTrue("No headings", rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).fetchSemanticsNodes().isNotEmpty())

        rule.enableAccessibilityChecks()
        rule.onRoot().tryPerformAccessibilityChecks()
    }


    @Composable
    private fun Pieces() {
        Column {
            AppHeader(title = "Office of the Vice President", onBack = {}, actions = {})
            HeroBand(title = "Hotlines", subtitle = "Emergency numbers") {
                SearchField("police", {}, "Search hotlines")
                PillRow {
                    Pill("All", selected = true) {}
                    Pill("Police") {}
                }
            }
            SectionHeader("Officials", action = "See all", onAction = {})
            PersonAvatar("Juan Dela Cruz", role = "Director")
            AppBottomBar(
                listOf(BottomItem("Home", R.drawable.ic_search), BottomItem("Hotlines", R.drawable.ic_call)),
                selected = 0,
                onSelect = {},
            )
        }
    }

    @Test fun piecesLight() = check(ThemeMode.Light) { Pieces() }
    @Test fun piecesDark() = check(ThemeMode.Dark) { Pieces() }

    /** A screen under the app's header, as in the app (the header's title is the page heading). */
    @Composable
    private fun Page(title: String, screen: @Composable () -> Unit) {
        Column {
            AppHeader(title = title, onBack = {}, actions = {})
            screen()
        }
    }

    // Bundled data loads off the main thread; the list appears once it has.
    private val loaded = hasScrollAction()

    @Test fun hotlinesLight() = check(ThemeMode.Light, waitFor = loaded) { Page("Hotlines") { HotlinesScreen() } }
    @Test fun hotlinesDark() = check(ThemeMode.Dark, waitFor = loaded) { Page("Hotlines") { HotlinesScreen() } }
    @Test fun holidays() = check(ThemeMode.Light, waitFor = loaded) { Page("Holidays") { HolidaysScreen() } }
    @Test fun philippines() = check(ThemeMode.Dark, waitFor = loaded) { Page("The Philippines") { PhilippinesScreen() } }
    @Test fun moreFromBetterGov() = check(ThemeMode.Dark) { Page("More from BetterGov") { MoreScreen() } }
    @Test fun transparency() = check(ThemeMode.Light, fontScale = 1f) { Page("Transparency") { TransparencyScreen() } }

    // Charts need the network, so they render here from fixed People's Budget rows.
    private val gaa = UiState.Success((2020..2026).map { Budget.GaaYearTotal(it, 1000, 4_100_000_000_000L + it * 10_000_000_000L) })
    private val nep = UiState.Success(
        Budget.NepOverview(
            national = Budget.NepRow(description = "National", amount = 6_793_000_000_000L),
            departments = listOf(
                Budget.NepRow(id = "a", description = "Department of Education", amount = 1_000_000_000_000L, baseAmount = 900_000_000_000L, delta = 100_000_000_000L),
                Budget.NepRow(id = "b", description = "Department of Public Works and Highways", amount = 800_000_000_000L, baseAmount = 1_000_000_000_000L, delta = -200_000_000_000L),
                Budget.NepRow(id = "c", description = "Department of Health", amount = 300_000_000_000L, baseAmount = 280_000_000_000L, delta = 20_000_000_000L),
            ),
        ),
    )

    @Test fun chartsLight() = check(ThemeMode.Light) { Page("Charts") { ChartsContent(gaa, nep, {}, {}, {}, {}) } }
    @Test fun chartsDark() = check(ThemeMode.Dark) { Page("Charts") { ChartsContent(gaa, UiState.Loading, {}, {}, {}, {}) } }

    @Test fun terms() = check(ThemeMode.Light) { Page("Terms and privacy") { TermsScreen() } }

    @Test fun bugReportUrlFillsTheForm() {
        val url = io.github.redelpedron.bettergovlite.ui.about.bugReportUrl("1.4.1", "Android 16 (API 36)", "Pixel 9")
        assertTrue(url, url.startsWith("https://github.com/redelpedron/bettergovph-android/issues/new?template=bug_report.yml&app-version=1.4.1&android-version=Android%2016%20(API%2036)"))
    }

    private val govGuide by lazy {
        fun read(n: String) = java.io.File("src/main/assets/${GovGuide.DIR}/$n").readText()
        GovGuide.parse(read("overview.json"), read("salary-schedule.json"), read("plantilla-positions.json"))
    }

    @Test fun glance() = check(ThemeMode.Dark) { Page("Government at a glance") { GlanceScreen(govGuide.overview, {}) } }
    @Test fun salary() = check(ThemeMode.Light) { Page("Salary grades") { SalaryScreen(govGuide) } }

    @Test fun websites() = check(ThemeMode.Dark) {
        Page("Government websites") { WebsitesScreen(Websites.parse(java.io.File("src/main/assets/${Websites.ASSET}").readText())) }
    }
}
