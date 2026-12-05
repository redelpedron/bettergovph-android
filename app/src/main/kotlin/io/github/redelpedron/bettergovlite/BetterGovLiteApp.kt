package io.github.redelpedron.bettergovlite

import android.app.Application
import io.github.redelpedron.bettergovlite.data.BetterGovApi

/** Holds the one API client the screens share. */
class BetterGovLiteApp : Application() {
    val api: BetterGovApi by lazy { BetterGovApi(cacheDir) }
}
