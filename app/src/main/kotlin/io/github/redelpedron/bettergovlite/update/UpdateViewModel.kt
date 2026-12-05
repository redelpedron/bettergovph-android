package io.github.redelpedron.bettergovlite.update

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.BuildConfig
import io.github.redelpedron.bettergovlite.data.ApiError
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.Updates
import io.github.redelpedron.bettergovlite.data.apiCall
import io.github.redelpedron.bettergovlite.data.apiError
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Checks GitHub Releases for a newer version (on launch, at most every
 * [Updates.CHECK_INTERVAL_MS], or when asked), downloads and installs it, and
 * shows "What's new" once after the app was updated.
 */
class UpdateViewModel(app: Application, private val api: BetterGovApi) : AndroidViewModel(app) {

    sealed interface Check {
        data object Idle : Check
        data object Checking : Check
        data object UpToDate : Check
        data class Available(val release: Updates.Release) : Check
        data class Downloading(val release: Updates.Release, val fraction: Float?) : Check
        /** [error] says why a check (no [release]) failed. */
        data class Failed(val release: Updates.Release?, val error: ApiError? = null) : Check
    }

    private val prefs = app.getSharedPreferences("updates", Context.MODE_PRIVATE)

    private val _check = MutableStateFlow<Check>(Check.Idle)
    val check: StateFlow<Check> = _check.asStateFlow()

    /** True while the launch prompt for an available update should show. */
    private val _prompt = MutableStateFlow(false)
    val prompt: StateFlow<Boolean> = _prompt.asStateFlow()

    /** Release notes to show once, after an update. */
    private val _whatsNew = MutableStateFlow<String?>(null)
    val whatsNew: StateFlow<String?> = _whatsNew.asStateFlow()

    init {
        loadWhatsNew()
        val last = prefs.getLong(KEY_LAST_CHECK, 0)
        // Debug builds have their own package name, so a release APK can't update them.
        if (!BuildConfig.DEBUG && System.currentTimeMillis() - last > Updates.CHECK_INTERVAL_MS) {
            checkForUpdate(fromLaunch = true)
        }
    }

    fun checkForUpdate(fromLaunch: Boolean = false) {
        if (_check.value is Check.Checking || _check.value is Check.Downloading) return
        _check.value = Check.Checking
        viewModelScope.launch {
            val result = apiCall { api.latestRelease() }
            prefs.edit { putLong(KEY_LAST_CHECK, System.currentTimeMillis()) }
            val offer = result.getOrNull()?.let { Updates.offer(it, BuildConfig.VERSION_NAME) }
            _check.value = when {
                offer != null -> Check.Available(offer)
                result.isSuccess -> Check.UpToDate
                // A failed background check stays quiet.
                fromLaunch -> Check.Idle
                else -> Check.Failed(null, result.exceptionOrNull()?.apiError)
            }
            if (offer != null && (!fromLaunch || prefs.getString(KEY_DISMISSED, null) != offer.version)) {
                _prompt.value = true
            }
        }
    }

    /** Closes the prompt or the failure dialog; the update stays offered in About. */
    fun later() {
        when (val c = _check.value) {
            is Check.Available -> prefs.edit { putString(KEY_DISMISSED, c.release.version) }
            is Check.Failed -> _check.value = c.release?.let { Check.Available(it) } ?: Check.Idle
            else -> Unit
        }
        _prompt.value = false
    }

    fun install() {
        val release = when (val c = _check.value) {
            is Check.Available -> c.release
            is Check.Failed -> c.release
            else -> null
        } ?: return
        val asset = release.apk ?: return
        _prompt.value = false
        _check.value = Check.Downloading(release, null)
        viewModelScope.launch {
            val app = getApplication<Application>()
            val dir = File(app.cacheDir, "updates")
            val file = File(dir, "BetterGovPH-lite-${release.version}.apk")
            var shown = -1
            _check.value = try {
                // Earlier downloads are never needed again.
                withContext(Dispatchers.IO) { dir.deleteRecursively() }
                api.download(asset.url, file) { done, total ->
                    // Update the bar per whole percent, not per chunk.
                    val percent = if (total > 0) (done * 100 / total).toInt() else -1
                    if (percent != shown) {
                        shown = percent
                        _check.value = Check.Downloading(release, if (percent >= 0) percent / 100f else null)
                    }
                }
                if (asset.size > 0 && file.length() != asset.size) throw IllegalStateException("Incomplete download")
                withContext(Dispatchers.IO) { ApkInstaller.install(app, file) }
                Check.Available(release)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Network, storage or installer errors all leave the same way out: retry or the release page.
                Check.Failed(release)
            } finally {
                // The installer session holds its own copy once written.
                withContext(NonCancellable + Dispatchers.IO) { file.delete() }
            }
        }
    }

    /** The system installer couldn't be shown. */
    fun installFailed() {
        val release = (_check.value as? Check.Available)?.release ?: return
        _check.value = Check.Failed(release)
    }

    fun dismissWhatsNew() {
        _whatsNew.value = null
    }

    private fun loadWhatsNew() {
        val current = BuildConfig.VERSION_NAME
        val seen = prefs.getString(KEY_SEEN_VERSION, null)
        prefs.edit { putString(KEY_SEEN_VERSION, current) }
        // Nothing on a fresh install, only when this version replaced another.
        if (seen == null || seen == current) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            _whatsNew.value = withContext(Dispatchers.IO) {
                runCatching {
                    app.assets.open(Updates.CHANGELOG_ASSET).bufferedReader().use { it.readText() }
                }.getOrNull()?.let { Updates.section(it, current) }
            }
        }
    }

    private companion object {
        const val KEY_LAST_CHECK = "last_check"
        const val KEY_DISMISSED = "dismissed_version"
        const val KEY_SEEN_VERSION = "seen_version"
    }
}
