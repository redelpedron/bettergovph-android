package io.github.redelpedron.bettergovlite.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Special
import io.github.redelpedron.bettergovlite.ui.theme.JetBrainsMono
import java.text.DateFormat
import java.util.Date
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle

/*
 * Building blocks for time-bound special sections (docs/DESIGN.md): an entry
 * point that only shows while there is something to open, and a note that
 * says when a kept copy is shown instead of live data.
 */

/** A campaign's entry point, checked once per composition of its host. Hidden until the check says otherwise. */
@Composable
fun rememberAvailability(key: Any, check: suspend () -> Special.Availability): Special.Availability {
    val state by produceState(Special.Availability.Hidden, key) { value = check() }
    return state
}

/**
 * A full-width campaign strip, like the red one atop budget.bettergov.ph.
 * Draws nothing while [availability] is Hidden, so a campaign the site has
 * taken down simply disappears.
 */
@Composable
fun CampaignStrip(
    text: String,
    availability: Special.Availability,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = Color(0xFFD62828),
) {
    if (availability == Special.Availability.Hidden) return
    Box(
        modifier.fillMaxWidth().heightIn(min = 48.dp).background(background).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        TextWithIcon(
            text.uppercase(),
            LinkKind.Inside,
            TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.9.sp, textAlign = TextAlign.Center),
            color = Color.White,
        )
    }
}

/**
 * How fresh a kept copy is, right under the band: "Updated 9:40 AM" (with
 * the date when not today) for live data, else [SpecialStatusNote].
 */
@Composable
fun FreshnessNote(status: Special.Status, fetchedAt: Long) {
    if (status == Special.Status.Archived) {
        SpecialStatusNote(status, fetchedAt)
        return
    }
    // A live or kept copy reads the same, quietly: "Updated 2 hours ago". The
    // offline banner already says when the phone is offline.
    val ago = android.text.format.DateUtils.getRelativeTimeSpanString(
        fetchedAt,
        System.currentTimeMillis(),
        android.text.format.DateUtils.MINUTE_IN_MILLIS,
    ).toString()
    Hint(stringResource(R.string.kept_updated, ago))
}

/** "Archived as of …" or "Offline copy from …" over a kept copy; nothing for live data. */
@Composable
fun SpecialStatusNote(status: Special.Status, fetchedAt: Long, modifier: Modifier = Modifier, asOf: String? = null) {
    if (status == Special.Status.Live) return
    val date = asOf ?: DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(fetchedAt))
    val text = when (status) {
        Special.Status.Archived -> stringResource(R.string.special_archived, date)
        else -> stringResource(R.string.special_offline, date)
    }
    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}
