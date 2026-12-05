package io.github.redelpedron.bettergovlite

import android.app.Application
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.CommonsPhotos
import io.github.redelpedron.bettergovlite.data.OfflineData
import io.github.redelpedron.bettergovlite.data.SavedItems
import io.github.redelpedron.bettergovlite.ui.theme.ThemePrefs

/** Holds the app-wide singletons: the API client and the bundled data. */
class BetterGovLiteApp : Application() {
    val api: BetterGovApi by lazy { BetterGovApi(cacheDir) }
    val offline: OfflineData by lazy { OfflineData(this) }
    val themePrefs: ThemePrefs by lazy { ThemePrefs(this) }
    val photos: CommonsPhotos by lazy { CommonsPhotos(cacheDir) }
    val saved: SavedItems by lazy { SavedItems(this) }

    override fun onCreate() {
        super.onCreate()
        // Launcher shortcuts follow the starred hotlines.
        saved.onChange = { Shortcuts.update(this, it) }
        Shortcuts.update(this, saved.items.value)
    }
}
