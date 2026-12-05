package io.github.redelpedron.bettergovlite.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * App updates come from this repository's GitHub Releases: each v* tag's
 * workflow run publishes the signed APK there. Release notes are the matching
 * section of CHANGELOG.md, which the app also bundles for "What's new".
 */
object Updates {
    const val REPO = "redelpedron/bettergovph-android"
    const val LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"

    /**
     * The same answer without the API: github.com redirects this page to the
     * latest release's tag. It is not under the API's limit of 60 calls an
     * hour per IP address, which phones behind a shared mobile address can
     * run out of.
     */
    const val LATEST_PAGE = "https://github.com/$REPO/releases/latest"

    /** Release APKs are named like this; see the release workflow. */
    fun apkName(version: String) = "BetterGovPH-lite-$version.apk"
    const val CHANGELOG_ASSET = "CHANGELOG.md"

    /** Unauthenticated GitHub API calls are limited per hour, so check at most this often. */
    const val CHECK_INTERVAL_MS = 12L * 60 * 60 * 1000

    @Serializable
    data class Asset(
        val name: String,
        @SerialName("browser_download_url") val url: String,
        val size: Long = 0,
    )

    @Serializable
    data class Release(
        @SerialName("tag_name") val tag: String,
        val name: String? = null,
        val body: String? = null,
        @SerialName("html_url") val htmlUrl: String,
        val draft: Boolean = false,
        val prerelease: Boolean = false,
        val assets: List<Asset> = emptyList(),
    ) {
        val version: String get() = tag.removePrefix("v")

        /** The versioned APK when present, else any APK. */
        val apk: Asset?
            get() = assets.filter { it.name.endsWith(".apk") }.let { apks ->
                apks.firstOrNull { it.name.contains(version) } ?: apks.firstOrNull()
            }
    }

    private val json = lenientJson

    fun parseRelease(text: String): Release = json.decodeFromString(text)

    /** The tag in the latest page's redirect, such as ".../releases/tag/v1.3.1"; null for anything else. */
    fun tagFromRedirect(location: String?): String? =
        location?.let { Regex("""/releases/tag/(v?\d+(?:\.\d+){0,2}[^/?#]*)$""").find(it.trim())?.groupValues?.get(1) }

    /**
     * A release known only by its tag, from the latest page. Its size is
     * unknown (0, so the download isn't size-checked) and it has no notes;
     * the APK is the versioned one the release workflow uploads.
     */
    fun releaseFromTag(tag: String): Release {
        val version = tag.removePrefix("v")
        return Release(
            tag = tag,
            htmlUrl = "https://github.com/$REPO/releases/tag/$tag",
            assets = listOf(Asset(apkName(version), "https://github.com/$REPO/releases/download/$tag/${apkName(version)}")),
        )
    }

    /** Major, minor, patch of "1.2.3", "v1.2" or "0.1.0-abc"; anything after the numbers is ignored. */
    fun parts(version: String): List<Int> =
        Regex("""^v?(\d+)(?:\.(\d+))?(?:\.(\d+))?""").find(version.trim())
            ?.groupValues?.drop(1)?.map { it.toIntOrNull() ?: 0 } ?: listOf(0, 0, 0)

    /**
     * True when [candidate] has a higher major.minor.patch than [current].
     * Builds between releases are named like 1.0.0-3-gabc1234 (after 1.0.0),
     * so equal numbers never count as newer.
     */
    fun isNewer(candidate: String, current: String): Boolean {
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until 3) if (a[i] != b[i]) return a[i] > b[i]
        return false
    }

    /** An update worth offering: published, not a pre-release, newer, with an APK. */
    fun offer(release: Release, current: String): Release? =
        release.takeIf { !it.draft && !it.prerelease && it.apk != null && isNewer(it.version, current) }

    /**
     * The section of [changelog] for [version]: from its "## <version>" heading
     * to the next "## " heading, without the heading itself.
     */
    fun section(changelog: String, version: String): String? {
        val lines = changelog.lines()
        val start = lines.indexOfFirst { line ->
            line.startsWith("## ") && parts(line.removePrefix("## ").trim().removePrefix("[")) == parts(version) &&
                Regex("""^##\s*\[?v?\d""").containsMatchIn(line)
        }
        if (start < 0) return null
        val end = (start + 1 until lines.size).firstOrNull { lines[it].startsWith("## ") } ?: lines.size
        return lines.subList(start + 1, end).joinToString("\n").trim().ifEmpty { null }
    }
}
