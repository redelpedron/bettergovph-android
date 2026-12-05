package io.github.redelpedron.bettergovlite.ui.home

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.unit.em
import io.github.redelpedron.bettergovlite.ui.theme.JetBrainsMono
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.DatedHoliday
import io.github.redelpedron.bettergovlite.data.Trending
import io.github.redelpedron.bettergovlite.ui.common.SectionCard
import io.github.redelpedron.bettergovlite.ui.theme.EdInk
import io.github.redelpedron.bettergovlite.ui.theme.EdInk2
import io.github.redelpedron.bettergovlite.ui.theme.EdInk4
import io.github.redelpedron.bettergovlite.ui.theme.EdNavy
import io.github.redelpedron.bettergovlite.ui.theme.EdNavyTint
import io.github.redelpedron.bettergovlite.ui.theme.EdPaper2
import io.github.redelpedron.bettergovlite.ui.theme.EdRed
import io.github.redelpedron.bettergovlite.ui.theme.HeroSubtitle
import io.github.redelpedron.bettergovlite.ui.theme.LocalEd
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.TextWithIcon

/** Small capitals for eyebrows and facts: JetBrains Mono, tracked, as the design guide sets labels (see Eyebrow). */
private fun eyebrow(color: Color, size: Int = 11) = TextStyle(
    fontFamily = JetBrainsMono,
    fontWeight = FontWeight.Medium,
    fontSize = size.sp,
    letterSpacing = 0.14.em,
    color = color,
)

private val asOfFormat = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

/**
 * "Most requested", after bettergov.ph's home section: a featured guide with
 * its picture and facts, two cards, an "also trending" list and a link to
 * every service. Items with a bundled guide open it; the rest open Services.
 */
@Composable
internal fun MostRequested(
    data: Trending.Data,
    servicesCount: Int?,
    openGuide: (String) -> Unit,
    openServices: () -> Unit,
) {
    val open: (String?) -> Unit = { id -> if (id != null) openGuide(id) else openServices() }
    SectionCard(stringResource(R.string.home_trending)) {
        val f = data.featured
        Column(Modifier.fillMaxWidth().clickable { open(f.guide) }.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                f.flag.uppercase(),
                Modifier.background(EdRed).padding(horizontal = 8.dp, vertical = 3.dp),
                style = eyebrow(Color.White, 11),
            )
            Image(
                painterResource(R.drawable.bettergov_passport_guide),
                contentDescription = f.imageAlt,
                modifier = Modifier.fillMaxWidth().aspectRatio(2f),
                contentScale = ContentScale.Crop,
            )
            Text((f.agency + " · " + f.meta).uppercase(), style = eyebrow(EdInk2))
            Text(f.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = EdInk)
            Text(f.lede, style = MaterialTheme.typography.bodyMedium, color = EdInk2)
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                f.facts.forEach { Text(it.uppercase(), style = eyebrow(EdInk2)) }
            }
        }
        data.cards.forEach { c ->
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.fillMaxWidth().clickable { open(c.guide) }.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(c.agency.uppercase(), style = eyebrow(EdInk2))
                Text(c.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = EdInk)
                Text(c.lede, style = MaterialTheme.typography.bodySmall, color = EdInk2)
                val facts = listOfNotNull(c.time, c.cost)
                if (facts.isNotEmpty()) Text(facts.joinToString(" · ").uppercase(), style = eyebrow(EdInk2))
            }
        }
        if (data.also.isNotEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(top = 6.dp).background(EdPaper2).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(stringResource(R.string.home_also_trending).uppercase(), style = eyebrow(EdInk2, 11))
                data.also.forEachIndexed { i, a ->
                    if (i > 0) HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Column(Modifier.fillMaxWidth().clickable { open(a.guide) }.padding(vertical = 7.dp)) {
                        Text(a.agency.uppercase(), style = eyebrow(EdInk2))
                        Text(a.title, style = MaterialTheme.typography.bodyLarge, color = EdInk)
                    }
                }
                TextWithIcon(
                    if (servicesCount != null) stringResource(R.string.home_browse_n_services, servicesCount)
                    else stringResource(R.string.home_all_services),
                    LinkKind.Inside,
                    MaterialTheme.typography.titleSmall.copy(textDecoration = TextDecoration.Underline),
                    Modifier.minimumInteractiveComponentSize().clickable(onClick = openServices).padding(vertical = 8.dp),
                    EdNavy,
                )
            }
        }
        // The site's list is an editorial pick kept in its code, so say whose and when.
        val asOf = runCatching { LocalDate.parse(data.asOf).format(asOfFormat) }.getOrDefault(data.asOf)
        Text(stringResource(R.string.home_trending_note, asOf), style = MaterialTheme.typography.labelSmall, color = EdInk4)
    }
}

private val monthDay = DateTimeFormatter.ofPattern("MMM dd", Locale.US)
private val weekday = DateTimeFormatter.ofPattern("EEE", Locale.US)

/** The next few days off in bettergov.ph's blue calendar panel, with "see all". */
@Composable
internal fun UpcomingHolidays(
    upcoming: List<DatedHoliday>,
    typeLabels: Map<String, String>,
    yearCount: Int,
    year: Int,
    onSeeAll: () -> Unit,
) {
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = MaterialTheme.shapes.medium,
        // The band's blue, not colorScheme.primary: in Dark, primary is a light
        // link blue that white text can't be read on.
        color = LocalEd.current.band,
        contentColor = Color.White,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.home_calendar_eyebrow, year).uppercase(), style = eyebrow(HeroSubtitle, 11))
            Text(
                stringResource(R.string.home_upcoming_holidays),
                Modifier.padding(top = 4.dp, bottom = 10.dp),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            )
            upcoming.forEach { d ->
                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.25f))
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.width(72.dp)) {
                        Text(d.date.format(monthDay), style = MaterialTheme.typography.titleMedium)
                        Text(d.date.format(weekday).uppercase(), style = eyebrow(HeroSubtitle))
                    }
                    Text(
                        d.holiday.name,
                        Modifier.weight(1f).padding(horizontal = 8.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text((typeLabels[d.holiday.type] ?: d.holiday.type).uppercase(), Modifier.padding(top = 3.dp), style = eyebrow(HeroSubtitle))
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.25f))
            TextWithIcon(
                stringResource(R.string.home_see_all_holidays, yearCount),
                LinkKind.Inside,
                MaterialTheme.typography.titleSmall.copy(textDecoration = TextDecoration.Underline),
                Modifier.minimumInteractiveComponentSize().clickable(onClick = onSeeAll).padding(top = 12.dp, bottom = 2.dp),
            )
        }
    }
}

/** One figure in the overview: what it counts and where tapping it leads. */
internal class Figure(val value: String, val label: String, val open: () -> Unit)

/** Key totals from the app's data, two to a row, each opening its section. */
@Composable
internal fun Overview(figures: List<Figure>, note: String) {
    SectionCard(stringResource(R.string.home_overview)) {
        figures.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { f ->
                    Surface(
                        onClick = f.open,
                        shape = MaterialTheme.shapes.small,
                        color = EdNavyTint,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                f.value,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = EdNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(f.label, style = MaterialTheme.typography.labelSmall, color = EdInk2, maxLines = 2)
                        }
                    }
                }
                // Keep a lone last figure half-width, like the rest.
                if (row.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }
        Text(note, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall, color = EdInk4)
    }
}
