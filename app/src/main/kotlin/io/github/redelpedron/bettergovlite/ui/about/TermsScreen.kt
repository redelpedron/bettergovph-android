package io.github.redelpedron.bettergovlite.ui.about

import androidx.compose.foundation.layout.Arrangement
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.LinkText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.openUrl

private class Term(val title: String, val body: String, val link: Pair<String, String>? = null)

// Kept in code, like the credits: a notice that translation should not alter.
private val terms = listOf(
    Term(
        "What this app is",
        "BetterGov.PH Lite is an unofficial community app. It is not made, run or endorsed by " +
            "BetterGov.PH or by any government office. It shows public information that " +
            "BetterGov.PH and the sources it names publish.",
    ),
    Term(
        "Your privacy",
        "The app collects no personal data. It has no account, no analytics, no ads and no " +
            "tracking. Your searches, saved items and settings stay on your phone, and uninstalling " +
            "the app removes them. To load data, the app connects only to bettergov.ph and its " +
            "budget and audit sites, the government news feed bettergov.ph uses (ws.e.gov.ph), Wikidata " +
            "and Wikimedia Commons for officials' photos, and GitHub for updates; like any " +
            "website, they see your network address. Calls, texts and links open in your " +
            "phone's own apps.",
    ),
    Term(
        "The data and its licenses",
        "Content from BetterGov.PH is licensed CC BY-NC-ND 4.0 and shown unchanged, for " +
            "non-commercial use. People's Budget data is CC BY 4.0. Public audits shows the Commission " +
            "on Audit's public reports as compiled by BetterGov.PH. Each source is credited in " +
            "About. The BetterGov.PH Terms of Use cover that content.",
        "BetterGov.PH Terms of Use" to "https://bettergov.ph/terms-of-service",
    ),
    Term(
        "No warranty",
        "The app is provided as is, without warranty of any kind. Information can be out of date " +
            "or wrong: check with the government office before you rely on it, and in an " +
            "emergency call 911. The app's code is open source under the MIT License, which " +
            "says the same.",
        "MIT License" to "https://github.com/redelpedron/bettergovph-android/blob/main/LICENSE",
    ),
)

/** Terms & privacy: plain-language notes on what the app is, what it collects and its data's terms. */
@Composable
fun TermsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    HeroList(
        title = stringResource(R.string.about_terms),
        subtitle = stringResource(R.string.terms_intro),
        modifier = modifier,
    ) {
        items(terms, key = { it.title }) { t ->
            SectionHeader(t.title)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(t.body, style = MaterialTheme.typography.bodyMedium)
                t.link?.let { (label, url) ->
                    LinkText(label, LinkKind.External, { context.openUrl(url) })
                }
            }
        }
    }
}
