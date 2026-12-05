package io.github.redelpedron.bettergovlite.data

/**
 * Time-bound special sections (campaign pages, stage notices): data the
 * sites publish for a while and may later stop serving. See
 * docs/DESIGN.md, "Special sections degrade, never break".
 */
object Special {

    /** How current a [Snapshot] is. */
    enum class Status {
        /** Just fetched, or a copy younger than the refresh interval. */
        Live,

        /** The network failed; this is the last copy the app kept. */
        Offline,

        /** The site no longer serves it (404 or 410); this is the last copy the app kept. */
        Archived,
    }

    /** A value with when it was fetched (epoch ms) and how current it is. */
    data class Snapshot<T>(val value: T, val fetchedAt: Long, val status: Status)

    /** Whether an entry point should show, from a cheap check of its data's URL. */
    enum class Availability {
        /** The site serves it. */
        Live,

        /** Gone from the site, but a kept copy can still be read. */
        Archived,

        /** Offline, with a kept copy. */
        Offline,

        /** Gone (or never reached) and nothing kept: hide the entry point. */
        Hidden,
    }

    /** HTTP codes that mean "this page is gone", as opposed to a passing failure. */
    fun isGone(code: Int) = code == 404 || code == 410

    /**
     * The entry point's state from the check's outcome: [served] is true for
     * 2xx, false for gone, null when the check could not reach the site.
     */
    fun availability(served: Boolean?, hasCopy: Boolean): Availability = when {
        served == true -> Availability.Live
        served == false -> if (hasCopy) Availability.Archived else Availability.Hidden
        hasCopy -> Availability.Offline
        else -> Availability.Hidden
    }

    /** The status a fetch ends in: [error] null when the fetch worked. */
    fun statusAfter(error: ApiError?): Status? = when (error) {
        null -> Status.Live
        ApiError.Network, ApiError.RateLimited -> Status.Offline
        is ApiError.Http -> if (isGone(error.code)) Status.Archived else Status.Offline
        else -> null
    }
}
