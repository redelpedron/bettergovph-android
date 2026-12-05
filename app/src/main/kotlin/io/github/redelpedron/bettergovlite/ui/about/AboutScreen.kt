package io.github.redelpedron.bettergovlite.ui.about

import androidx.compose.foundation.Image
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.TextWithIcon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.Color
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.theme.HeroSubtitle
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import io.github.redelpedron.bettergovlite.ui.common.SubPageBack
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.BuildConfig
import io.github.redelpedron.bettergovlite.update.UpdateViewModel
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.ApiError
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.AppName
import io.github.redelpedron.bettergovlite.ui.common.GlassCard
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.openUrl

private data class Credit(val title: String, val body: String, val url: String)

// Kept in code rather than strings.xml: these are legal notices and should
// not be altered by translation.
private val credits = listOf(
    Credit(
        "AI disclosure",
        "This app was built with help from AI: Claude, an AI model by Anthropic, wrote much of " +
            "the code, documentation and design under the maintainer's direction. The maintainer " +
            "decides what is built and reviews each change, and every change is built and tested " +
            "automatically before it ships. The government data in the app is not written by AI: " +
            "it comes from BetterGov.PH and the sources it names, shown as published.",
        "https://github.com/redelpedron/bettergovph-android#ai-disclosure",
    ),
    Credit(
        "Source code and downloads",
        "This app is open source (MIT). Download the APK only from the project's " +
            "GitHub Releases page; copies from anywhere else may be altered. Official releases " +
            "are signed with the certificate whose SHA-256 fingerprint is " +
            "C9:08:94:E9:72:33:44:78:ED:EF:38:48:9C:43:86:D6:65:88:56:FE:D5:25:5E:F9:6D:94:5E:80:0C:DF:74:6D.",
        "https://github.com/redelpedron/bettergovph-android/releases",
    ),
    Credit(
        "Project on GitHub",
        "Code, issues and release notes for this app.",
        "https://github.com/redelpedron/bettergovph-android",
    ),
    Credit(
        "BetterGov.PH",
        "Services, hotlines, the government directory, flood control projects, search, exchange " +
            "rates and weather all come from BetterGov.PH. The hotlines list is a copy built " +
            "into the app. BetterGov.PH content is " +
            "licensed CC BY-NC-ND 4.0 and is shown here unchanged, for non-commercial use. " +
            "The BetterGov.PH name and logo belong to BetterGov.PH. This is a community " +
            "app, not an official BetterGov.PH app.",
        "https://bettergov.ph",
    ),
    Credit(
        "Public audits",
        "Audit opinions, findings and financial statements of local governments and national " +
            "departments come from the Commission on Audit's annual financial reports, with " +
            "Philippine Statistics Authority codes and populations, as compiled by BetterGov.PH " +
            "Public Audits. Amounts are shown as published.",
        "https://audits.bettergov.ph/sources",
    ),
    Credit(
        "CC BY-NC-ND 4.0",
        "License of the BetterGov.PH content shown in this app.",
        "https://creativecommons.org/licenses/by-nc-nd/4.0/",
    ),
    Credit(
        "BetterGov.PH source code (MIT)",
        "The color palette and search-result link rules are adapted from the BetterGov.PH " +
            "source code. Copyright (c) 2025-2026 BetterGov.ph contributors.",
        "https://github.com/bettergovph/bettergov",
    ),
    Credit(
        "Figtree and Inter fonts (SIL OFL 1.1)",
        "Copyright 2022 The Figtree Project Authors; copyright 2020 The Inter Project Authors.",
        "https://openfontlicense.org",
    ),
    Credit(
        "Open-source libraries (Apache 2.0)",
        "AndroidX, Jetpack Compose, Material icons, Kotlin, kotlinx.coroutines, " +
            "kotlinx.serialization and OkHttp.",
        "https://www.apache.org/licenses/LICENSE-2.0",
    ),
    Credit(
        "Exchange rates and weather",
        "Exchange rates are published by Bangko Sentral ng Pilipinas, weather is from " +
            "OpenWeather, and flood control project data is from DPWH.",
        "https://www.bsp.gov.ph/SitePages/Statistics/ExchangeRate.aspx",
    ),
)

/**
 * A new issue on this app's GitHub, from the bug form with the app and
 * Android versions filled in (issue forms take field values by their id).
 */
fun bugReportUrl(appVersion: String, androidVersion: String, device: String): String =
    "https://github.com/redelpedron/bettergovph-android/issues/new?template=bug_report.yml" +
        "&app-version=" + android.net.Uri.encode(appVersion) +
        "&android-version=" + android.net.Uri.encode(androidVersion) +
        "&device=" + android.net.Uri.encode(device)

@Composable
fun AboutScreen(updates: UpdateViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var terms by rememberSaveable { mutableStateOf(false) }
    if (terms) {
        SubPageBack { terms = false }
        TermsScreen(modifier)
        return
    }
    val bugUrl = bugReportUrl(
        BuildConfig.VERSION_NAME,
        "Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})",
        "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
    )
    HeroList(
        modifier = modifier,
        hero = {
            // Title with the update check beside it, so it is part of the band, not a loose row.
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppName(MaterialTheme.typography.titleLarge, Color.White, Modifier.weight(1f))
                UpdatePill(updates)
            }
            Text(
                stringResource(R.string.unofficial_tagline) + " · v" + BuildConfig.VERSION_NAME,
                style = MaterialTheme.typography.bodyMedium,
                color = HeroSubtitle,
            )
            UpdateFailure(updates)
            GlassCard(Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(R.drawable.bettergov_emblem),
                    contentDescription = null,
                    modifier = Modifier.size(72.dp).align(Alignment.CenterHorizontally),
                )
            }
        },
    ) {
        item(key = "__app__") {
            SectionHeader(stringResource(R.string.about_app))
            AboutLink(stringResource(R.string.about_report_bug), stringResource(R.string.about_report_bug_sub)) { context.openUrl(bugUrl) }
            AboutLink(stringResource(R.string.about_terms), stringResource(R.string.about_terms_sub), LinkKind.Inside) { terms = true }
            AboutLink(stringResource(R.string.about_contact), stringResource(R.string.about_contact_sub)) {
                context.openUrl("https://github.com/redelpedron/bettergovph-android/issues")
            }
            AboutLink(stringResource(R.string.about_bettergov), stringResource(R.string.about_bettergov_sub)) {
                context.openUrl("https://about.bettergov.ph")
            }
        }
        item(key = "__section__") { SectionHeader(stringResource(R.string.about_credits)) }
        items(credits) { credit ->
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(credit.title, style = MaterialTheme.typography.titleSmall)
                Text(credit.body, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { context.openUrl(credit.url) }) {
                    Text(credit.url.removePrefix("https://"))
                }
            }
        }
    }
}

/** A row in About's App section: title and one line, the whole row tappable. */
@Composable
private fun AboutLink(title: String, sub: String, kind: LinkKind = LinkKind.External, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        TextWithIcon(title, kind, MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

/** Why the last update check failed, on the band under the version; nothing otherwise. */
@Composable
private fun UpdateFailure(vm: UpdateViewModel) {
    val check by vm.check.collectAsStateWithLifecycle()
    val failed = check as? UpdateViewModel.Check.Failed ?: return
    if (failed.release != null) return
    val text = when (val e = failed.error) {
        ApiError.Network -> stringResource(R.string.update_why_network)
        ApiError.RateLimited -> stringResource(R.string.update_why_limit)
        is ApiError.Http -> stringResource(R.string.update_why_http, e.code)
        else -> stringResource(R.string.update_why_other)
    }
    Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White)
}

/** The update check as one pill on the band; its label shows where the check is. */
@Composable
private fun UpdatePill(vm: UpdateViewModel) {
    val check by vm.check.collectAsStateWithLifecycle()
    when (val c = check) {
        UpdateViewModel.Check.Checking -> Pill(stringResource(R.string.update_pill_checking)) {}
        is UpdateViewModel.Check.Downloading -> Pill(stringResource(R.string.update_pill_downloading)) {}
        is UpdateViewModel.Check.Available -> Pill(stringResource(R.string.update_get, c.release.version), selected = true, onClick = vm::install)
        UpdateViewModel.Check.UpToDate -> Pill(stringResource(R.string.update_pill_latest) + "  ✓") { vm.checkForUpdate() }
        is UpdateViewModel.Check.Failed -> {
            val release = c.release
            if (release != null) Pill(stringResource(R.string.update_get, release.version), selected = true, onClick = vm::install)
            else Pill(stringResource(R.string.update_pill_retry)) { vm.checkForUpdate() }
        }
        else -> Pill(stringResource(R.string.update_pill_check)) { vm.checkForUpdate() }
    }
}
