package io.github.redelpedron.bettergovlite.update

import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Markdown
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.guides.MarkdownView

/** The launch prompt for a new version, and the one-time "What's new" after an update. */
@Composable
fun UpdateDialogs(vm: UpdateViewModel) {
    val prompt by vm.prompt.collectAsStateWithLifecycle()
    val check by vm.check.collectAsStateWithLifecycle()
    val whatsNew by vm.whatsNew.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Starts the system's install confirmation from the foreground, where
    // Android allows it; one that arrived in the background waits for this.
    val confirm by PendingInstall.confirm.collectAsStateWithLifecycle()
    LaunchedEffect(confirm) {
        PendingInstall.take()?.let { intent ->
            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                vm.installFailed()
            }
        }
    }

    val available = check as? UpdateViewModel.Check.Available
    if (prompt && available != null) {
        val r = available.release
        AlertDialog(
            onDismissRequest = vm::later,
            title = { Text(stringResource(R.string.update_available, r.version)) },
            text = { Notes(r.body) },
            confirmButton = { TextButton(onClick = vm::install) { Text(stringResource(R.string.update_install)) } },
            dismissButton = { TextButton(onClick = vm::later) { Text(stringResource(R.string.update_later)) } },
        )
    }

    (check as? UpdateViewModel.Check.Downloading)?.let { d ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.update_downloading, d.release.version)) },
            text = {
                val f = d.fraction
                if (f == null) LinearProgressIndicator(Modifier.fillMaxWidth()) else LinearProgressIndicator({ f }, Modifier.fillMaxWidth())
            },
            confirmButton = {},
        )
    }

    (check as? UpdateViewModel.Check.Failed)?.release?.let { r ->
        AlertDialog(
            onDismissRequest = vm::later,
            title = { Text(stringResource(R.string.update_failed)) },
            text = { Text(stringResource(R.string.update_failed_body)) },
            confirmButton = { TextButton(onClick = vm::install) { Text(stringResource(R.string.retry)) } },
            dismissButton = { TextButton(onClick = { context.openUrl(r.htmlUrl); vm.later() }) { Text(stringResource(R.string.update_open_page)) } },
        )
    }

    whatsNew?.let { notes ->
        AlertDialog(
            onDismissRequest = vm::dismissWhatsNew,
            title = { Text(stringResource(R.string.update_whats_new, io.github.redelpedron.bettergovlite.BuildConfig.VERSION_NAME)) },
            text = { Notes(notes) },
            confirmButton = { TextButton(onClick = vm::dismissWhatsNew) { Text(stringResource(R.string.update_ok)) } },
        )
    }
}

@Composable
private fun Notes(markdown: String?) {
    val blocks = remember(markdown) { Markdown.parse(markdown.orEmpty()) }
    Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
        if (blocks.isEmpty()) Text(stringResource(R.string.update_no_notes)) else MarkdownView(blocks)
    }
}
