package io.github.redelpedron.bettergovlite.ui.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.ui.common.openUrl

private data class Credit(val title: String, val body: String, val url: String)

// Kept in code rather than strings.xml: these are legal notices and should
// not be altered by translation.
private val credits = listOf(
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
fun AboutScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.bettergov_emblem),
            contentDescription = null,
            modifier = Modifier.size(96.dp).align(Alignment.CenterHorizontally),
        )
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(R.string.unofficial_tagline) + " · v" + BuildConfig.VERSION_NAME,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        credits.forEach { credit ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(credit.title, style = MaterialTheme.typography.titleSmall)
                Text(credit.body, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { context.openUrl(credit.url) }) {
                    Text(credit.url.removePrefix("https://"))
                }
            }
        }
    }
}
