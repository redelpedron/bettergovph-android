package io.github.redelpedron.bettergovlite.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.ui.theme.LocalEd

/*
 * Small native charts drawn with plain layouts: no chart library. One series
 * each, in the band's blue (diverging adds the site's red for cuts), with
 * 4dp rounded data ends, a 2dp gap between marks, and values in text colors.
 * Numbers are always written beside or under the marks, so the charts never
 * carry information by color or length alone.
 */

data class ChartPoint(val label: String, val value: Double, val valueLabel: String)

/**
 * Columns over time. The last column (or the one tapped) shows its value
 * above it; every column's value is also read out by TalkBack.
 */
@Composable
fun ColumnChart(points: List<ChartPoint>, modifier: Modifier = Modifier, height: Dp = 150.dp) {
    if (points.isEmpty()) return
    var selected by rememberSaveable(points.size) { mutableIntStateOf(points.lastIndex) }
    val max = points.maxOf { it.value }.takeIf { it > 0 } ?: 1.0
    val blue = LocalEd.current.navy
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            points.forEachIndexed { i, p ->
                val on = i == selected
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .selectable(selected = on, onClick = { selected = i })
                        .semantics { contentDescription = "${p.label}: ${p.valueLabel}" },
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (on) {
                        Text(
                            p.valueLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Box(
                        Modifier.fillMaxWidth(0.72f)
                            .fillMaxHeight((p.value / max).toFloat().coerceIn(0.01f, if (on) 0.85f else 1f))
                            .background(if (on) blue else blue.copy(alpha = 0.55f), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(track))
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            points.forEachIndexed { i, p ->
                Text(
                    p.label,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (i == selected) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

/** Horizontal bars, largest first: label and value over a thin bar scaled to the largest. */
@Composable
fun BarList(points: List<ChartPoint>, modifier: Modifier = Modifier) {
    if (points.isEmpty()) return
    val max = points.maxOf { it.value }.takeIf { it > 0 } ?: 1.0
    val blue = LocalEd.current.navy
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        points.forEach { p ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(p.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(p.valueLabel, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelMedium)
                }
                Box(Modifier.fillMaxWidth().height(6.dp).background(track, RoundedCornerShape(4.dp))) {
                    Box(
                        Modifier.fillMaxWidth((p.value / max).toFloat().coerceIn(0.01f, 1f)).height(6.dp)
                            .background(blue, RoundedCornerShape(4.dp)),
                    )
                }
            }
        }
    }
}

/**
 * Increases and cuts around a center line: increases in blue to the right,
 * cuts in red to the left, each with its signed amount written out.
 */
@Composable
fun DivergingBars(points: List<ChartPoint>, modifier: Modifier = Modifier) {
    if (points.isEmpty()) return
    val max = points.maxOf { kotlin.math.abs(it.value) }.takeIf { it > 0 } ?: 1.0
    val up = LocalEd.current.navy
    val down = LocalEd.current.red
    val rule = MaterialTheme.colorScheme.outline
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        points.forEach { p ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(p.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(p.valueLabel, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                val f = (kotlin.math.abs(p.value) / max).toFloat().coerceIn(0.01f, 1f)
                Row(Modifier.fillMaxWidth().height(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                        if (p.value < 0) {
                            Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(down, RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)))
                        }
                    }
                    Box(Modifier.width(1.dp).height(12.dp).background(rule))
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                        if (p.value >= 0) {
                            Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(up, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)))
                        }
                    }
                }
            }
        }
    }
}
