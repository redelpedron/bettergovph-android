package io.github.redelpedron.govinfo

import android.app.Application
import io.github.redelpedron.govinfo.data.BetterGovApi

/** Holds the one API client the screens share. */
class GovInfoApp : Application() {
    val api: BetterGovApi by lazy { BetterGovApi(cacheDir) }
}
