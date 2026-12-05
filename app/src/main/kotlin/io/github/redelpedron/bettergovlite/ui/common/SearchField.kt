package io.github.redelpedron.bettergovlite.ui.common

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.redelpedron.bettergovlite.ui.theme.Eyebrow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R

/**
 * A compact filled search field (at least 44dp, 48dp on the band): no outline, one line.
 * [placeholder] shows example queries ("Try: passport renewal, SSS"), as the
 * bettergov.ph design guide asks; [label] says what the field searches and is
 * what TalkBack reads.
 */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    onSearch: ((String) -> Unit)? = null,
) {
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    // On the blue band: a white 48dp box, as on bettergov.ph; the band gives the padding.
    val onHero = LocalOnHero.current
    // The field keeps its own text state; callers still pass a String. Typing
    // goes out through onValueChange, and a new value from outside (like the
    // clear button or a reset) comes back in.
    val state = rememberTextFieldState(value)
    val latest by rememberUpdatedState(onValueChange)
    val current by rememberUpdatedState(value)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { if (it != current) latest(it) }
    }
    LaunchedEffect(value) {
        if (state.text.toString() != value) state.setTextAndPlaceCursorAtEnd(value)
    }
    val text = state.text
    BasicTextField(
        state = state,
        modifier = modifier.fillMaxWidth().then(if (onHero) Modifier else Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = {
            focus.clearFocus()
            onSearch?.invoke(state.text.toString())
        },
        decorator = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (onHero) 48.dp else 44.dp)
                    .then(if (onHero) Modifier.heroFieldEdge(MaterialTheme.shapes.small) else Modifier)
                    .background(
                        if (onHero) HeroFieldColor else colors.surfaceContainerHigh,
                        if (onHero) MaterialTheme.shapes.small else MaterialTheme.shapes.medium,
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (text.isEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
                if (text.isNotEmpty()) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.search_clear),
                        tint = colors.onSurfaceVariant,
                        // A 48dp target around the small icon.
                        modifier = Modifier.minimumInteractiveComponentSize().clickable(role = Role.Button) { state.clearText() }.size(18.dp),
                    )
                }
            }
        },
    )
}

/** Quiet helper text for empty and idle states. */
@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** The site's navy "flag" badge, used for result types. */
@Composable
fun TypeFlag(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.extraSmall,
    ) {
        Text(
            label.uppercase(),
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            style = Eyebrow,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}
