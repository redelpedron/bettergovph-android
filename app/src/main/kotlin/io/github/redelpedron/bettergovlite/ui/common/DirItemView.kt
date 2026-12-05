package io.github.redelpedron.bettergovlite.ui.common

import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.ui.theme.Eyebrow
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.data.DirField
import io.github.redelpedron.bettergovlite.data.DirItem

/** Portrait widths (4:5 frames): an office's head, and everyone else in a list. */
val LeadPortrait = 96.dp
val ListPortrait = 64.dp

/** Fields, then groups of child items; big nested groups start collapsed. */
@Composable
fun DirItemBody(item: DirItem, depth: Int = 0) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item.fields.forEach { FieldView(it) }
        item.groups.forEachIndexed { gi, g ->
            var open by rememberSaveable(g.label, g.items.size) { mutableStateOf(depth == 0 && g.items.size <= 12) }
            // A full-width row with an open/close icon, so the group reads as a control.
            TextWithIcon(
                g.label.uppercase() + " · " + g.items.size,
                if (open) LinkKind.Collapse else LinkKind.Expand,
                MaterialTheme.typography.labelLarge,
                Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    .clickable(onClickLabel = stringResource(if (open) R.string.a11y_collapse else R.string.a11y_expand)) { open = !open }
                    .padding(top = 8.dp, bottom = 4.dp),
                MaterialTheme.colorScheme.primary,
            )
            if (open) {
                g.items.forEachIndexed { ci, child ->
                    // People (items with a role) get their portrait or initials beside them.
                    val role = child.fields.firstOrNull { it.kind == DirField.Kind.Role }?.value
                    val name = child.title
                    Row(
                        Modifier.padding(start = if (depth == 0) 0.dp else 8.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // The office's head (its first person) gets a large portrait, the rest a medium one.
                        val lead = depth == 0 && gi == 0 && ci == 0
                        if (role != null && name != null) PersonAvatar(name, role, width = if (lead) LeadPortrait else ListPortrait)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            name?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
                            if (depth < 3) DirItemBody(child, depth + 1)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldView(f: DirField) {
    val context = LocalContext.current
    when (f.kind) {
        DirField.Kind.Role -> Text(f.value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        DirField.Kind.Phone -> {
            val dial = f.dialable
            if (dial.isEmpty()) {
                LabeledText(f)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dial.forEach { (text, digits) ->
                        ContactChip(text, ContactKind.Call, { context.openUrl("tel:$digits") })
                    }
                }
                val rest = f.value.split(';', ',').map { it.trim() }.filter { p -> p.isNotEmpty() && dial.none { it.first == p } }
                if (rest.isNotEmpty()) LabeledText(f.copy(value = rest.joinToString("; ")))
            }
        }
        DirField.Kind.Email -> ContactChip(f.value, ContactKind.Email, { context.openUrl("mailto:${f.value}") })
        DirField.Kind.Web -> ContactChip(
            f.value.removePrefix("https://").removePrefix("http://"),
            ContactKind.Web,
            { context.openUrl(if (f.value.startsWith("http")) f.value else "https://${f.value}") },
        )
        DirField.Kind.Text -> LabeledText(f)
        DirField.Kind.Bullets -> {
            val lines = f.value.split('\n')
            Column {
                Text(f.label.uppercase(), style = Eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
                // Long lists (like 157 countries) read better as one paragraph.
                if (lines.size > 12) {
                    Text(lines.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                } else {
                    lines.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

@Composable
private fun LabeledText(f: DirField) {
    Column {
        Text(f.label.uppercase(), style = Eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(f.value, style = MaterialTheme.typography.bodyMedium)
    }
}
