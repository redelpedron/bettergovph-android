package io.github.redelpedron.bettergovlite.ui.guides

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Guide
import io.github.redelpedron.bettergovlite.data.Guides
import io.github.redelpedron.bettergovlite.ui.common.Attribution

/** One guide in a list: title, agency and reading time, short lede. */
@Composable
fun GuideRow(g: Guide, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            listOf(g.cat, g.agency).filter { it.isNotEmpty() }.joinToString(" · ").uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(g.title, style = MaterialTheme.typography.titleSmall)
        Text(
            g.lede,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A full guide, read from the bundled article. */
@Composable
fun GuideDetail(g: Guide, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val blocks = remember(g.id) { Guides.article(context.applicationContext, g.id) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TextButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp)) { Text("‹ " + stringResource(R.string.back)) }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                listOf(g.agency, g.time, if (g.steps > 0) stringResource(R.string.guides_steps, g.steps) else "")
                    .filter { it.isNotEmpty() }.joinToString(" · ").uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(g.title, style = MaterialTheme.typography.titleLarge)
            MarkdownView(blocks, Modifier.padding(top = 8.dp))
            Text(
                stringResource(R.string.guides_reviewed, g.reviewedAt),
                Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Attribution(source = null)
    }
}
