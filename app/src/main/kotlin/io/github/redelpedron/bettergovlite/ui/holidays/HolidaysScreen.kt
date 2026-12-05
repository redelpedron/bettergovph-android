package io.github.redelpedron.bettergovlite.ui.holidays

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Holiday
import io.github.redelpedron.bettergovlite.data.HolidayFile
import io.github.redelpedron.bettergovlite.data.Holidays
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.OfflineContent
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val manila: ZoneId = ZoneId.of("Asia/Manila")
private val dayFormat = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

/** bettergov.ph/philippines/holidays, from the copy bundled in the app. */
@Composable
fun HolidaysScreen(modifier: Modifier = Modifier) {
    OfflineContent({ holidays() }, modifier) { file -> HolidaysContent(file, modifier) }
}

@Composable
private fun HolidaysContent(file: HolidayFile, modifier: Modifier) {
    val context = LocalContext.current
    val today = remember { LocalDate.now(manila) }
    val years = file.years.map { it.year }
    var year by rememberSaveable { mutableIntStateOf(if (today.year in years) today.year else years.last()) }
    val selected = file.years.first { it.year == year }
    val next = file.years.flatMap { it.holidays }.filter(Holidays::isDayOff)
        .map { it to LocalDate.parse(it.date) }.filter { !it.second.isBefore(today) }.minByOrNull { it.second }

    LazyColumn(modifier.fillMaxSize()) {
        next?.let { (h, date) ->
            item { NextHoliday(h, date, ChronoUnit.DAYS.between(today, date), file.typeLabels[h.type]) }
        }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                years.forEach { y -> FilterChip(selected = y == year, onClick = { year = y }, label = { Text("$y") }) }
            }
        }
        selected.note?.let { item { Text(it, Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall) } }
        items(selected.holidays, key = { it.date + it.name }) { h ->
            HolidayRow(h, file.typeLabels[h.type] ?: h.type, past = LocalDate.parse(h.date).isBefore(today))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.holidays_pay).uppercase(), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                file.pay.forEach { (type, rule) ->
                    Column {
                        Text(file.typeLabels[type] ?: type, style = MaterialTheme.typography.titleSmall)
                        Text(rule, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(stringResource(R.string.holidays_sources).uppercase(), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                selected.sources.forEach { s ->
                    TextButton(onClick = { context.openUrl(s.url) }) { Text(s.label, style = MaterialTheme.typography.bodySmall) }
                }
                Text(stringResource(R.string.holidays_verified, file.verifiedOn), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Attribution(source = null)
        }
    }
}

@Composable
private fun NextHoliday(h: Holiday, date: LocalDate, days: Long, label: String?) {
    OutlinedCard(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.holidays_next).uppercase(), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(h.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(
                date.format(dayFormat) + " · " + when (days) {
                    0L -> stringResource(R.string.holidays_today)
                    1L -> stringResource(R.string.holidays_tomorrow)
                    else -> stringResource(R.string.holidays_in_days, days.toInt())
                } + (label?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun HolidayRow(h: Holiday, typeLabel: String, past: Boolean) {
    val date = LocalDate.parse(h.date)
    val alpha = if (past) 0.55f else 1f
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.width(56.dp), horizontalAlignment = Alignment.Start) {
            Text(date.format(DateTimeFormatter.ofPattern("MMM", Locale.US)).uppercase(),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary.copy(alpha = alpha))
            Text("${date.dayOfMonth}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(h.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                val regular = h.type == "regular"
                Surface(
                    color = if (regular) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.extraSmall,
                ) {
                    Text(typeLabel.uppercase(), Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (regular) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Text(date.format(DateTimeFormatter.ofPattern("EEEE", Locale.US)), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            h.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (h.basis.isNotEmpty()) {
                Text(h.basis, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}
