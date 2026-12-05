package io.github.redelpedron.bettergovlite.ui.more

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.MoreSites
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.openInTab
import io.github.redelpedron.bettergovlite.ui.theme.LocalEd
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.size

/**
 * More from BetterGov: the other BetterGov.ph sites, each topic a row that
 * opens the page in a Custom Tab. The list lives in [MoreSites].
 */
@Composable
fun MoreScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val toolbar = LocalEd.current.bandTop
    val open = stringResource(R.string.more_open)
    // The header already names the page, so the band has no title (docs/DESIGN.md).
    HeroList(
        subtitle = stringResource(R.string.more_intro),
        modifier = modifier,
    ) {
        MoreSites.ALL.forEach { site ->
            item(key = site.id) {
                SectionHeader(site.title)
                Text(
                    site.blurb + " " + site.base.removePrefix("https://"),
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(site.topics, key = { site.id + it.path }) { t ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable(onClickLabel = open) { context.openInTab(site.url(t), toolbar) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(t.title, style = MaterialTheme.typography.titleSmall)
                        Text(t.blurb, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(painterResource(R.drawable.ic_open_in_new), null, Modifier.padding(start = 12.dp).size(18.dp), tint = MaterialTheme.colorScheme.primary)
                }
                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        item(key = "__note__") {
            Text(
                stringResource(R.string.more_note),
                Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
