package io.github.redelpedron.bettergovlite.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R

/**
 * Official portraits that bettergov.ph publishes (only the President and the
 * Vice President so far, src/data/directory/executive-heads.ts), bundled
 * unchanged with the site's credit and license. The site also makes the
 * head-and-shoulders thumbnail, so the app never crops a photo itself: the
 * thumbnail and the full portrait are both shown whole in a 4:5 frame.
 */
object Portraits {
    class Portrait(
        @param:DrawableRes val thumb: Int,
        @param:DrawableRes val full: Int,
        val alt: String,
        val credit: String,
        val license: String,
        val sourceUrl: String,
    )

    private class Entry(val role: String, val surname: String, val portrait: Portrait)

    private val entries = listOf(
        Entry(
            "president", "MARCOS",
            Portrait(
                R.drawable.official_president_thumb, R.drawable.official_president,
                "Official portrait of President Ferdinand R. Marcos Jr., standing before the Philippine flag and the Seal of the President",
                "Official portrait, Office of the President", "Public domain, via Wikimedia Commons",
                "https://commons.wikimedia.org/wiki/File:Ferdinand_R._Marcos_Jr.jpg",
            ),
        ),
        Entry(
            "vice president", "DUTERTE",
            Portrait(
                R.drawable.official_vice_president_thumb, R.drawable.official_vice_president,
                "Official portrait of Vice President Sara Z. Duterte, standing before the Philippine flag and the Seal of the Vice President",
                "Official portrait, Office of the Vice President", "Public domain, via Wikimedia Commons",
                "https://commons.wikimedia.org/wiki/File:VPSD_Official_Photo.jpg",
            ),
        ),
    )

    /** A portrait only when both the role and the surname match, so no one gets someone else's photo. */
    fun find(name: String?, role: String?): Portrait? {
        if (name == null || role == null) return null
        val r = role.trim().lowercase()
        return entries.firstOrNull { r == it.role && name.uppercase().contains(it.surname) }?.portrait
    }

    private val honorifics = setOf("H.E.", "HON.", "DR.", "ATTY.", "ENGR.", "SEC.", "USEC.", "ASEC.", "GEN.", "MR.", "MS.", "MRS.", "REV.", "FR.", "ARCH.")
    private val suffixes = setOf("JR.", "JR", "SR.", "SR", "II", "III", "IV", "V")

    /** Two initials from a directory name ("ABANTE, BIENVENIDO M., JR." → "BA", "H.E. SARA Z. DUTERTE" → "SD"). */
    fun initials(name: String): String {
        val (first, last) = if (',' in name) {
            val parts = name.split(',').map { it.trim() }.filter { it.isNotEmpty() && it.uppercase() !in suffixes }
            (parts.getOrNull(1) ?: "") to (parts.getOrNull(0) ?: "")
        } else {
            val words = name.split(' ').map { it.trim() }
                .filter { it.isNotEmpty() && it.uppercase() !in honorifics && it.uppercase() !in suffixes && !(it.length <= 2 && it.endsWith('.')) }
            (words.firstOrNull() ?: "") to (words.lastOrNull() ?: "")
        }
        return listOf(first, last).mapNotNull { w -> w.firstOrNull { it.isLetter() }?.uppercaseChar() }.joinToString("").ifEmpty { "?" }
    }
}

/**
 * A person's picture in a 4:5 frame: their portrait shown whole (tap for the
 * full photo and its credit), or their initials when there is none.
 */
@Composable
fun PersonAvatar(name: String, role: String?, modifier: Modifier = Modifier) {
    val portrait = remember(name, role) { Portraits.find(name, role) }
    val shape = MaterialTheme.shapes.small
    val frame = modifier.size(width = 40.dp, height = 50.dp).clip(shape)
    if (portrait == null) {
        Box(frame.background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Text(
                remember(name) { Portraits.initials(name) },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        return
    }
    var open by remember { mutableStateOf(false) }
    Image(
        painterResource(portrait.thumb),
        contentDescription = portrait.alt,
        modifier = frame.background(MaterialTheme.colorScheme.surfaceVariant).clickable { open = true },
        contentScale = ContentScale.Fit,
    )
    if (open) {
        val context = LocalContext.current
        AlertDialog(
            onDismissRequest = { open = false },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        painterResource(portrait.full),
                        contentDescription = portrait.alt,
                        modifier = Modifier.fillMaxWidth().aspectRatio(0.8f).clip(shape),
                        contentScale = ContentScale.Fit,
                    )
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    Text(portrait.credit + ". " + portrait.license + ".", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.update_ok)) } },
            dismissButton = { TextButton(onClick = { context.openUrl(portrait.sourceUrl) }) { Text(stringResource(R.string.portrait_source)) } },
        )
    }
}
