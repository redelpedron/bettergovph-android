package io.github.redelpedron.bettergovlite

import android.app.Application
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.OfflineData

/** Holds the app-wide singletons: the API client and the bundled data. */
class BetterGovLiteApp : Application() {
    val api: BetterGovApi by lazy { BetterGovApi(cacheDir) }
    val offline: OfflineData by lazy { OfflineData(this) }
}
