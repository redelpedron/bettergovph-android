package io.github.redelpedron.bettergovlite.ui.guides

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.data.Markdown
import io.github.redelpedron.bettergovlite.data.Markdown.Block

/** Renders parsed guide Markdown with the app's type scale. Links open in the browser. */
@Composable
fun MarkdownView(blocks: List<Block>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEach { b ->
            when (b) {
                is Block.Heading -> Text(
                    spans(b.text),
                    Modifier.padding(top = if (b.level <= 2) 12.dp else 6.dp),
                    style = if (b.level <= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                )
                is Block.Paragraph -> Text(spans(b.text), style = MaterialTheme.typography.bodyMedium)
                is Block.Quote -> Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        b.paragraphs.forEach {
                            Text(spans(it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
                is Block.ListItem -> Row {
                    Text(
                        when (b.marker) {
                            Markdown.Marker.Bullet -> "•"
                            Markdown.Marker.Check -> "☐"
                            Markdown.Marker.Number -> "${b.number}."
                        },
                        Modifier.width(22.dp),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(spans(b.text), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                }
                // Tables read better on a phone as one small card per row.
                is Block.Table -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    b.rows.forEach { row ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.forEachIndexed { i, cell ->
                                    b.header.getOrNull(i)?.let { h ->
                                        Text(
                                            h.joinToString("") { it.text }.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(spans(cell), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun spans(spans: List<Markdown.Span>): AnnotatedString {
    val link = MaterialTheme.colorScheme.primary
    return buildAnnotatedString {
        spans.forEach { s ->
            val style = if (s.bold) SpanStyle(fontWeight = FontWeight.SemiBold) else SpanStyle()
            if (s.url != null) {
                withLink(
                    LinkAnnotation.Url(
                        s.url,
                        TextLinkStyles(style.merge(SpanStyle(color = link, textDecoration = TextDecoration.Underline))),
                    ),
                ) { append(s.text) }
            } else {
                withStyle(style) { append(s.text) }
            }
        }
    }
}

