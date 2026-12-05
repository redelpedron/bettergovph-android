package io.github.redelpedron.bettergovlite.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Shapes mirror the BetterGov.ph Worker responses in
// functions/api/forex.ts and functions/api/weather.ts.

@Serializable
data class ForexResponse(
    val metadata: ForexMetadata,
    val rates: List<ForexRate>,
)

@Serializable
data class ForexMetadata(
    val source: String,
    val fetchedAt: String,
    val url: String,
)

@Serializable
data class ForexRate(
    val country: String,
    val currency: String,
    val symbol: String,
    val euroEquivalent: Double? = null,
    val usdEquivalent: Double? = null,
    val phpEquivalent: Double? = null,
    val countryCode: String = "",
    val publishedDate: String = "",
)

@Serializable
data class CityWeather(
    val city: String,
    val weather: List<WeatherCondition> = emptyList(),
    val main: WeatherMain,
    val wind: Wind = Wind(),
    val timestamp: String = "",
)

@Serializable
data class WeatherCondition(
    val id: Int = 0,
    val main: String = "",
    val description: String = "",
    val icon: String = "",
)

@Serializable
data class WeatherMain(
    val temp: Double,
    @SerialName("feels_like") val feelsLike: Double,
    val humidity: Int,
)

@Serializable
data class Wind(val speed: Double = 0.0)

/** One search hit, already reduced to what the list shows. */
data class SearchResult(
    val id: String,
    val title: String,
    val description: String?,
    val typeLabel: String?,
    val category: String?,
    val url: String,
)

/** A service category with how many services it holds. */
data class ServiceCategory(val name: String, val count: Int)

/** An office, agency or official from the government directory. */
data class DirectoryEntry(
    val id: String,
    val title: String,
    val kind: String?,
    val description: String?,
    val address: String?,
    val phones: List<String>,
    val email: String?,
    val website: String?,
    val pageUrl: String,
)

/** One flood control project from the DPWH data BetterGov.ph publishes. */
data class FloodProject(
    val id: String,
    val description: String,
    val location: String?,
    val contractor: String?,
    val cost: Double?,
    val year: String?,
    val typeOfWork: String?,
)
