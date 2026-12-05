package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Hotlines ship inside the APK so they work with no connection. The file is
 * BetterGov.ph's src/data/philippines_hotlines.json, copied unchanged
 * (CC BY-NC-ND 4.0) from bettergovph/bettergov at [SNAPSHOT].
 */
object Hotlines {
    const val ASSET = "bettergov/philippines_hotlines.json"
    const val SNAPSHOT = "6e32b76 (2026-12-01)"

    /** Same groups and order as bettergov.ph/philippines/hotlines. */
    enum class Group(val key: String, val label: String, val critical: Boolean) {
        Emergency("emergencyHotlines", "Emergency", true),
        Disaster("disasterHotlines", "Disaster", true),
        Security("securityHotlines", "Security", true),
        Transport("transportHotlines", "Transport", false),
        Weather("weatherHotlines", "Weather", false),
        Utility("utilityHotlines", "Utilities", false),
        Social("socialServicesHotlines", "Social Services", false),
    }

    data class Entry(val group: Group, val hotline: Hotline)

    private val json = Json { ignoreUnknownKeys = true }

    fun load(context: Context): List<Entry> =
        parse(context.assets.open(ASSET).bufferedReader().use { it.readText() })

    fun parse(text: String): List<Entry> {
        val file = json.decodeFromString<Map<String, List<Hotline>>>(text)
        return Group.entries.flatMap { g -> file[g.key].orEmpty().map { Entry(g, it) } }
    }

    /** A short list for Home: the national emergency number, then police and fire, then disaster response. */
    fun essentials(all: List<Entry>): List<Entry> =
        all.filter { it.group == Group.Emergency } +
            all.filter { it.group == Group.Security }.take(2) +
            all.filter { it.group == Group.Disaster }.take(2)

    /** What tapping a listed number does: open the dialer, or a text message. */
    data class Action(val uri: String, val isText: Boolean)

    private val keywordSms = Regex("^text\\s+(\\S+)\\s+to\\s+(\\d+)", RegexOption.IGNORE_CASE)

    /**
     * "Text LTOHELP to 2600" opens a text with that keyword, "(Text Hotline)"
     * numbers open a text to the number, everything else opens the dialer.
     */
    fun action(number: String): Action? {
        keywordSms.find(number.trim())?.let { m ->
            return Action("sms:${m.groupValues[2]}?body=${m.groupValues[1]}", isText = true)
        }
        val digits = dialable(number)
        if (digits.length < 3) return null
        val isText = number.contains("text", ignoreCase = true)
        return Action((if (isText) "sms:" else "tel:") + digits, isText)
    }

    /**
     * The part of a listed number a phone can dial: "(02) 8911-5061 to 65
     * local 100" dials 0289115061, "117 (Emergency Hotline)" dials 117.
     */
    fun dialable(number: String): String {
        val head = number
            .split(Regex("\\s+(to|local|loc\\.?|ext\\.?)\\s+", RegexOption.IGNORE_CASE)).first()
            .replace(Regex("\\s*\\([^0-9)]*\\)\\s*$"), "")
        return head.filter { it.isDigit() || it == '+' }
    }
}

@Serializable
data class Hotline(
    val name: String,
    val category: String = "",
    val numbers: List<String> = emptyList(),
    val description: String? = null,
)
