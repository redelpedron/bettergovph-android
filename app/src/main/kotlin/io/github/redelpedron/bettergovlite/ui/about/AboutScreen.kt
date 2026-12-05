package io.github.redelpedron.bettergovlite.ui.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.GlassCard
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.openUrl

private data class Credit(val title: String, val body: String, val url: String)

// Kept in code rather than strings.xml: these are legal notices and should
// not be altered by translation.
private val credits = listOf(
    Credit(
        "Source code and downloads",
        "BetterGovPH lite is open source (MIT). Download the APK only from the project's " +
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
        "BetterGov.ph",
        "Services, hotlines, the government directory, flood control projects, search, exchange " +
            "rates and weather all come from BetterGov.ph. The hotlines list is a copy built " +
            "into the app so it works offline. BetterGov.ph content is " +
            "licensed CC BY-NC-ND 4.0 and is shown here unchanged, for non-commercial use. " +
            "The BetterGov.ph name and logo belong to BetterGov.ph. This is a community " +
            "app, not an official BetterGov.ph app.",
        "https://bettergov.ph",
    ),
    Credit(
        "CC BY-NC-ND 4.0",
        "License of the BetterGov.ph content shown in this app.",
        "https://creativecommons.org/licenses/by-nc-nd/4.0/",
    ),
    Credit(
        "BetterGov.ph source code (MIT)",
        "The color palette and search-result link rules are adapted from the BetterGov.ph " +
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

@Composable
fun AboutScreen(updates: UpdateViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    HeroList(
        stringResource(R.string.app_name),
        stringResource(R.string.unofficial_tagline) + " · v" + BuildConfig.VERSION_NAME,
        modifier,
        hero = {
            GlassCard(Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(R.drawable.bettergov_emblem),
                    contentDescription = null,
                    modifier = Modifier.size(72.dp).align(Alignment.CenterHorizontally),
                )
            }
        },
    ) {
        item { Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) { UpdateRow(updates) } }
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

@Composable
private fun UpdateRow(vm: UpdateViewModel) {
    val check by vm.check.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when (val c = check) {
            UpdateViewModel.Check.Checking -> Text(stringResource(R.string.update_checking), style = MaterialTheme.typography.bodySmall)
            UpdateViewModel.Check.UpToDate -> Text(stringResource(R.string.update_up_to_date), style = MaterialTheme.typography.bodySmall)
            is UpdateViewModel.Check.Failed -> if (c.release == null) {
                Text(stringResource(R.string.update_check_failed), style = MaterialTheme.typography.bodySmall)
            }
            else -> Unit
        }
        val available = check as? UpdateViewModel.Check.Available
        if (available != null) {
            TextButton(onClick = vm::install) { Text(stringResource(R.string.update_get, available.release.version)) }
        } else if (check !is UpdateViewModel.Check.Checking && check !is UpdateViewModel.Check.Downloading) {
            TextButton(onClick = { vm.checkForUpdate() }) { Text(stringResource(R.string.update_check)) }
        }
    }
}
