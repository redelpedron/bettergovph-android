package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The bettergov.ph files bundled in the APK. Each is read once, off the main
 * thread, on first use and then kept for the life of the process, so screens
 * don't read and parse assets while they draw.
 */
class OfflineData(context: Context) {
    private val app = context.applicationContext

    private val hotlines = Cached { Hotlines.load(app) }
    private val holidays = Cached { Holidays.load(app) }
    private val floodSummary = Cached { Flood.loadSummary(app) }
    private val floodLookups = Cached { Flood.loadLookups(app) }
    private val directory = Cached { OfflineDirectory.loadAssets(app) }
    private val guides = Cached { Guides.manifest(app) }
    private val visa = Cached { Visa.load(app) }
    private val philippines = Cached { Philippines.load(app) }
    private val budgetStages = Cached { Budget.loadStages(app) }
    private val trending = Cached { Trending.load(app) }
    private val govGuide = Cached { GovGuide.load(app) }
    private val websites = Cached { Websites.load(app) }
    private val phrases = Cached { Phrases.load(app) }

    suspend fun hotlines(): List<Hotlines.Entry> = hotlines.get()
    suspend fun holidays(): HolidayFile = holidays.get()
    suspend fun floodSummary(): Flood.Summary = floodSummary.get()
    suspend fun floodLookups(): Flood.Lookups = floodLookups.get()
    suspend fun directory(): List<OfflineDirectory.Section> = directory.get()
    suspend fun guides(): List<Guide> = guides.get()
    suspend fun visa(): Visa.Data = visa.get()
    suspend fun philippines(): Philippines.Data = philippines.get()
    suspend fun budgetStages(): Budget.Stages = budgetStages.get()
    suspend fun trending(): Trending.Data = trending.get()
    suspend fun govGuide(): GovGuide.Data = govGuide.get()
    suspend fun websites(): List<Websites.Site> = websites.get()
    suspend fun phrases(): List<Phrases.Category> = phrases.get()

    /**
     * Reads the data the first pages show (hotlines, holidays, guides, the
     * directory, Home's lists) ahead of time, so they open without a spinner.
     * A file that fails to read is left for its page to retry.
     */
    suspend fun warm() {
        quietly { hotlines() }
        quietly { holidays() }
        quietly { guides() }
        quietly { trending() }
        quietly { floodSummary() }
        quietly { directory() }
    }

    private suspend fun quietly(load: suspend () -> Unit) {
        try {
            load()
        } catch (_: Exception) {
        }
    }

    /** One guide's article; not kept, since each is read only while open. */
    suspend fun guide(id: String): List<Markdown.Block> = withContext(Dispatchers.IO) { Guides.article(app, id) }

    private class Cached<T : Any>(private val load: () -> T) {
        private val mutex = Mutex()

        @Volatile
        private var value: T? = null

        suspend fun get(): T = value ?: mutex.withLock {
            value ?: withContext(Dispatchers.IO) { load() }.also { value = it }
        }
    }
}
