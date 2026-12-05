package io.github.redelpedron.bettergovlite.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R

/**
 * Where a link leads, shown as a small icon after its text: another page in
 * the app, a page outside it, or a part that opens or closes in place. Icons,
 * not text arrows, so every screen draws them the same and TalkBack doesn't
 * read them out.
 */
enum class LinkKind(@param:DrawableRes val icon: Int) {
    Inside(R.drawable.ic_chevron_right),
    External(R.drawable.ic_open_in_new),
    Expand(R.drawable.ic_expand_more),
    Collapse(R.drawable.ic_expand_less),
}

/** [text] then the [kind]'s icon, in the text's color. */
@Composable
fun TextWithIcon(
    text: String,
    kind: LinkKind,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    val tint = if (color != Color.Unspecified) color else style.color.takeIf { it != Color.Unspecified } ?: LocalContentColor.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text, Modifier.weight(1f, fill = false), style = style, color = tint)
        Icon(painterResource(kind.icon), contentDescription = null, Modifier.size(16.dp), tint = tint)
    }
}

/** A tappable [TextWithIcon] with a full-size touch target, in the link color by default. */
@Composable
fun LinkText(
    text: String,
    kind: LinkKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    TextWithIcon(
        text,
        kind,
        style,
        modifier.minimumInteractiveComponentSize().clickable(role = Role.Button, onClick = onClick).padding(vertical = 4.dp),
        color,
    )
}
