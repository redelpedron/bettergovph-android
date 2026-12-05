package io.github.redelpedron.bettergovlite.data

/**
 * Other BetterGov.ph sites, listed in the app and opened in the browser.
 *
 * Nothing from these sites is copied into the app: the visualizations repo
 * (github.com/bettergovph/open-data-visualization) has no license, so the
 * app only links to its pages, with descriptions written for the app. If its
 * maintainers allow reuse, topics can become native screens one by one.
 * Add a site here to list it; screens need no change.
 */
object MoreSites {

    data class Topic(val title: String, val path: String, val blurb: String)

    data class Site(
        val id: String,
        val title: String,
        val base: String,
        val blurb: String,
        val topics: List<Topic>,
    ) {
        fun url(topic: Topic) = base.trimEnd('/') + topic.path
    }

    val VISUALIZATIONS = Site(
        id = "visualizations",
        title = "Visualizations",
        base = "https://visualizations.bettergov.ph",
        blurb = "Charts and maps from BetterGov.ph's open data team on public works, budgets and procurement.",
        topics = listOf(
            Topic("Multi-purpose buildings", "/", "Where multi-purpose building funds went, by district and barangay."),
            Topic("Roads and bridges", "/roads-bridges", "DPWH road and bridge projects: coverage, allocations and progress."),
            Topic("Farm-to-market roads", "/fmr", "How FY2027 farm-to-market road proposals compare in cost."),
            Topic("Flood control", "/flood-control", "Contractors, contract costs and outliers in DPWH flood control projects."),
            Topic("Connectivity", "/connectivity", "Road, bridge and farm-to-market projects by municipality."),
            Topic("PhilGEPS FY2027", "/philgeps/fy2027", "Early procurement notices for FY2027 matched against the budget."),
            Topic("Archive", "/archive", "Earlier visualizations and research pages."),
            Topic("Sources", "/sources", "Where each dataset comes from."),
        ),
    )

    val ALL: List<Site> = listOf(VISUALIZATIONS)
}
