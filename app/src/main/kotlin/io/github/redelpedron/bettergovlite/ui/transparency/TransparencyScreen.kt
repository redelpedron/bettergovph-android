package io.github.redelpedron.bettergovlite.ui.transparency

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.TextWithIcon

private data class Portal(val label: String, val url: String, val blurb: String)

/** The Transparency menu of bettergov.ph (src/data/navigation.ts, MIT): every entry is an outside portal. */
private val portals = listOf(
    Portal("People's Budget Portal", "https://budget.bettergov.ph", "The national budget by department, program, and region."),
    Portal("Budget Transparency", "https://compass.dbm.gov.ph", "DBM Compass — national budget allocations and releases."),
    Portal("DPWH Transparency", "https://transparency.dpwh.gov.ph", "Infrastructure projects, contracts, and status."),
    Portal("Freedom of Information", "https://www.foi.gov.ph", "Request records from any national government agency."),
)

/** Opens in the app's People's Budget screen rather than the browser. */
private const val BUDGET_PORTAL = "https://budget.bettergov.ph"

@Composable
fun TransparencyScreen(
    modifier: Modifier = Modifier,
    onPeoplesBudget: () -> Unit = {},
    onMore: () -> Unit = {},
    onAudits: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    HeroList(subtitle = stringResource(R.string.transparency_intro), modifier = modifier) {
        item(key = "__section__") { SectionHeader(stringResource(R.string.transparency_portals)) }
        // BetterGov's own charts first; they open in the More from BetterGov list.
        item(key = "__more__") {
            Column(
                Modifier.fillMaxWidth().clickable(onClick = onMore).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TextWithIcon(stringResource(R.string.transparency_more), LinkKind.Inside, MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.transparency_more_blurb), style = MaterialTheme.typography.bodyMedium)
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
        // Public audits, native in the app; absent while its site is gone and nothing is kept.
        if (onAudits != null) item(key = "__audits__") {
            Column(
                Modifier.fillMaxWidth().clickable(onClick = onAudits).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TextWithIcon(stringResource(R.string.menu_audits), LinkKind.Inside, MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.transparency_audits_blurb), style = MaterialTheme.typography.bodyMedium)
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
        items(portals, key = { it.url }) { p ->
            Column(
                Modifier.fillMaxWidth().clickable { if (p.url == BUDGET_PORTAL) onPeoplesBudget() else context.openUrl(p.url) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TextWithIcon(p.label, if (p.url == BUDGET_PORTAL) LinkKind.Inside else LinkKind.External, MaterialTheme.typography.titleSmall)
                Text(p.blurb, style = MaterialTheme.typography.bodyMedium)
                Text(p.url.removePrefix("https://"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
