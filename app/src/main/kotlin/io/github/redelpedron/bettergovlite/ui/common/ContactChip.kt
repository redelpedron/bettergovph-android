package io.github.redelpedron.bettergovlite.ui.common

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.redelpedron.bettergovlite.R

/** What a contact chip does, with its icon and what TalkBack says ("Call 911"). */
enum class ContactKind(@param:DrawableRes val icon: Int, @param:StringRes val verb: Int) {
    Call(R.drawable.ic_call, R.string.a11y_call_number),
    Text(R.drawable.ic_sms, R.string.a11y_text_number),
    Email(R.drawable.ic_mail, R.string.a11y_email),
    Web(R.drawable.ic_open_in_new, R.string.a11y_open_site),
}

/**
 * A number, address or site to act on, the same in Hotlines and the
 * directory: an icon for what it does, the text as written, and a spoken
 * label that names the action. [onClick] null shows it disabled.
 */
@Composable
fun ContactChip(text: String, kind: ContactKind, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val label = stringResource(kind.verb, text)
    AssistChip(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        modifier = modifier.semantics { contentDescription = label },
        label = { Text(text, style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = { Icon(painterResource(kind.icon), contentDescription = null, Modifier.size(AssistChipDefaults.IconSize)) },
    )
}
