package io.github.redelpedron.bettergovlite.ui.common

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.ui.theme.EdInk
import io.github.redelpedron.bettergovlite.ui.theme.EdNavy
import io.github.redelpedron.bettergovlite.ui.theme.EdNavyTint
import io.github.redelpedron.bettergovlite.ui.theme.EdPaper
import io.github.redelpedron.bettergovlite.ui.theme.LocalEd
import io.github.redelpedron.bettergovlite.ui.theme.Figtree

/**
 * Slim white header with a hairline rule, like bettergov.ph's masthead,
 * under the status bar (52dp). Shows the BetterGov.PH wordmark (36dp) with a small LITE
 * badge, or a back arrow and [title] on a minor screen.
 */
@Composable
fun AppHeader(
    title: String?,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
) {
    Surface(color = EdPaper, contentColor = EdInk) {
        Column {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 52.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            if (title == null) {
                Image(
                    // The site's white wordmark on the dark header.
                    painter = painterResource(if (LocalEd.current.isDark) R.drawable.bettergov_wordmark_inverse else R.drawable.bettergov_wordmark),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.height(36.dp),
                )
                Spacer(Modifier.width(8.dp))
                LiteBadge()
                Spacer(Modifier.weight(1f))
            } else {
                // The title takes all the free width itself. A second weighted
                // spacer beside it (with fill = false here) left part of the width
                // unclaimed at the end, so the actions sat one icon in from the edge.
                Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = EdInk, maxLines = 2)
            }
            actions()
        }
        // The site's masthead ends in a dark rule.
        HorizontalDivider(thickness = 2.dp, color = EdInk)
        }
    }
}

/**
 * The LITE badge, the one way "Lite" is written in the app: navy capitals on a
 * pale navy tag. [scale] sizes it to the text beside it (1 = the header's).
 */
@Composable
fun LiteBadge(scale: Float = 1f) {
    val dark = LocalEd.current.isDark
    Text(
        stringResource(R.string.lite_suffix).uppercase(),
        // Read as part of the name beside it (the wordmark's or AppName's label), not on its own.
        modifier = Modifier
            .clearAndSetSemantics {}
            .background(EdNavyTint, RoundedCornerShape((3 * scale).dp))
            .border(1.dp, EdNavy.copy(alpha = if (dark) 0.7f else 0.35f), RoundedCornerShape((3 * scale).dp))
            .padding(horizontal = (5 * scale).dp, vertical = (1 * scale).dp),
        // Dark: pale capitals on the deep tag, for more contrast than blue on navy.
        color = if (dark) LocalEd.current.navyInk else EdNavy,
        fontFamily = Figtree,
        fontWeight = FontWeight.Bold,
        fontSize = (9 * scale).sp,
        lineHeight = (12 * scale).sp,
        letterSpacing = (1.2 * scale).sp,
        maxLines = 1,
    )
}

/** The app's name as shown in text: "BetterGov.PH" then the [LiteBadge]. */
@Composable
fun AppName(style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val name = stringResource(R.string.app_name)
    Row(
        modifier.clearAndSetSemantics { contentDescription = name; heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(stringResource(R.string.app_name_site), style = style, color = color, maxLines = 1)
        LiteBadge(scale = (style.fontSize.value / 16f).coerceIn(1f, 1.6f))
    }
}

data class BottomItem(val label: String, @DrawableRes val icon: Int)

/**
 * Slim 56dp bottom bar: small icon over a small label, the selected item in
 * the brand color on a pale pill, one hairline on top.
 */
@Composable
fun AppBottomBar(items: List<BottomItem>, selected: Int, onSelect: (Int) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().navigationBarsPadding().heightIn(min = 56.dp).height(IntrinsicSize.Min)) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selected
                    val color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) }),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        // A pale pill behind the selected icon, so the tab isn't marked by color alone.
                        Box(
                            Modifier.background(if (isSelected) EdNavyTint else Color.Transparent, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 3.dp),
                        ) {
                            Icon(painterResource(item.icon), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            item.label,
                            color = color,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                letterSpacing = 0.2.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                        )
                    }
                }
            }
        }
    }
}
