package io.github.redelpedron.bettergovlite.ui.common

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.PointF
import android.media.FaceDetector
import android.util.LruCache
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.redelpedron.bettergovlite.data.CommonsPhotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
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
import androidx.compose.ui.unit.Dp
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

/** Wikimedia Commons lookups for people bettergov.ph has no portrait of; null in previews and tests. */
val LocalCommonsPhotos = staticCompositionLocalOf<CommonsPhotos?> { null }

/** A Commons photo ready to show: the face-framed thumbnail, the whole image, and its credit. */
private class LoadedPhoto(val framed: ImageBitmap, val whole: ImageBitmap, val photo: CommonsPhotos.Photo)

// Decoded photos, so scrolling back does not decode again.
private val decoded = LruCache<String, LoadedPhoto>(48)

/**
 * Frames a photo on the face, 4:5, using Android's built-in face finder (no
 * extra library, works offline). Full-body shots then still show the face.
 * When no face is found the whole photo is used and shown fitted, uncropped.
 */
private fun faceFrame(src: Bitmap): Bitmap? {
    val w = src.width and 1.inv() // FaceDetector needs an even width
    val h = src.height
    if (w < 8 || h < 8) return null
    val rgb = Bitmap.createBitmap(src, 0, 0, w, h).copy(Bitmap.Config.RGB_565, false) ?: return null
    val faces = arrayOfNulls<FaceDetector.Face>(1)
    val found = runCatching { FaceDetector(w, h, 1).findFaces(rgb, faces) }.getOrDefault(0)
    rgb.recycle()
    val face = faces[0]
    if (found == 0 || face == null) return null
    val mid = PointF().also(face::getMidPoint)
    var cw = face.eyesDistance() * 4.5f
    var ch = cw * 1.25f
    if (cw > w) { cw = w.toFloat(); ch = cw * 1.25f }
    if (ch > h) { ch = h.toFloat(); cw = ch / 1.25f }
    val left = (mid.x - cw / 2).coerceIn(0f, w - cw)
    val top = (mid.y - ch * 0.42f).coerceIn(0f, h - ch)
    return Bitmap.createBitmap(src, left.toInt(), top.toInt(), cw.toInt().coerceAtLeast(1), ch.toInt().coerceAtLeast(1))
}

private suspend fun loadPhoto(photos: CommonsPhotos, name: String): LoadedPhoto? {
    val photo = photos.find(name) ?: return null
    decoded.get(photo.thumbUrl)?.let { return it }
    return withContext(Dispatchers.IO) {
        runCatching {
            val bytes = photos.client.newCall(Request.Builder().url(photo.thumbUrl).build()).execute().use { r ->
                if (!r.isSuccessful) return@runCatching null
                r.body.bytes()
            }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
            val framed = faceFrame(bmp)
            LoadedPhoto((framed ?: bmp).asImageBitmap(), bmp.asImageBitmap(), photo).also { decoded.put(photo.thumbUrl, it) }
        }.getOrNull()
    }
}

/**
 * A person's picture in a 4:5 frame beside their name: bettergov.ph's own
 * portrait where it has one; else a Wikimedia Commons photo when a sure
 * match exists (framed on the face, or fitted whole); else their initials.
 * Tapping a photo shows it whole with its credit and source.
 */
@Composable
fun PersonAvatar(name: String, role: String?, modifier: Modifier = Modifier, width: Dp = 40.dp) {
    val portrait = remember(name, role) { Portraits.find(name, role) }
    val shape = MaterialTheme.shapes.small
    val frame = modifier.size(width = width, height = width * 1.25f).clip(shape)
    var open by remember { mutableStateOf(false) }
    val context = LocalContext.current
    if (portrait != null) {
        Image(
            painterResource(portrait.thumb),
            contentDescription = portrait.alt,
            modifier = frame.background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClickLabel = stringResource(R.string.a11y_view_photo)) { open = true },
            contentScale = ContentScale.Fit,
        )
        if (open) PhotoDialog(
            image = { m -> Image(painterResource(portrait.full), portrait.alt, m, contentScale = ContentScale.Fit) },
            name = name,
            credit = portrait.credit + ". " + portrait.license + ".",
            onSource = { context.openUrl(portrait.sourceUrl) },
            onDismiss = { open = false },
        )
        return
    }
    val photos = LocalCommonsPhotos.current
    val loaded by produceState<LoadedPhoto?>(null, name, photos) {
        value = photos?.let { loadPhoto(it, name) }
    }
    val l = loaded
    if (l == null) {
        // Read as the name, not as the letters.
        Box(frame.background(MaterialTheme.colorScheme.primaryContainer).clearAndSetSemantics { contentDescription = name }, contentAlignment = Alignment.Center) {
            Text(
                remember(name) { Portraits.initials(name) },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        return
    }
    Image(
        l.framed,
        contentDescription = name,
        modifier = frame.background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClickLabel = stringResource(R.string.a11y_view_photo)) { open = true },
        contentScale = ContentScale.Fit,
    )
    if (open) PhotoDialog(
        image = { m -> Image(l.whole, name, m, contentScale = ContentScale.Fit) },
        name = name,
        credit = stringResource(
            R.string.portrait_commons_credit,
            l.photo.artist ?: stringResource(R.string.portrait_unknown_author),
            l.photo.license ?: "",
        ),
        onSource = { context.openUrl(l.photo.pageUrl) },
        onDismiss = { open = false },
    )
}

@Composable
private fun PhotoDialog(
    image: @Composable (Modifier) -> Unit,
    name: String,
    credit: String,
    onSource: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                image(Modifier.fillMaxWidth().aspectRatio(0.8f).clip(MaterialTheme.shapes.small))
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(credit, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
        dismissButton = { TextButton(onClick = onSource) { Text(stringResource(R.string.portrait_source)) } },
    )
}
