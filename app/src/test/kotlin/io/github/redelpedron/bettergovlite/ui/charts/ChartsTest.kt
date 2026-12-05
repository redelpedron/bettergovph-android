package io.github.redelpedron.bettergovlite.ui.charts

import io.github.redelpedron.bettergovlite.data.Budget
import org.junit.Assert.assertEquals
import org.junit.Test

class ChartsTest {
    private fun dept(name: String, amount: Long, delta: Long, code: String? = null) =
        Budget.NepRow(id = name, code = code, description = name, amount = amount, baseAmount = amount - delta, delta = delta)

    @Test fun gaaYearsOldestFirstAndSkipsEmptyYears() {
        val p = Charts.gaaYears(listOf(Budget.GaaYearTotal(2026, 1, 6_000_000_000_000L), Budget.GaaYearTotal(2024, 1, 5_000_000_000_000L), Budget.GaaYearTotal(2025, 0, 0)))
        assertEquals(listOf("2024", "2026"), p.map { it.label })
    }

    @Test fun gaaYearsShortLabelsWhenMany() {
        val p = Charts.gaaYears((2015..2026).map { Budget.GaaYearTotal(it, 1, 1_000L) })
        assertEquals("'15", p.first().label)
    }

    @Test fun biggestChangesIncreasesThenCutsWithoutRemainders() {
        val rows = listOf(
            dept("A", 10, 5), dept("B", 10, 9), dept("C", 10, -3), dept("D", 10, -8), dept("E", 10, 0),
            dept("Other", 10, 100, code = "__other__"),
        )
        val p = Charts.biggestChanges(rows, n = 2)
        assertEquals(listOf("B", "A", "D", "C"), p.map { it.label })
        assertEquals(listOf(9.0, 5.0, -8.0, -3.0), p.map { it.value })
    }

    @Test fun largestTakesTopByAmount() {
        val p = Charts.largest(listOf(dept("A", 5, 0), dept("B", 9, 0), dept("C", 0, 0)), n = 5)
        assertEquals(listOf("B", "A"), p.map { it.label })
    }

    @Test fun signedAddsPlusOnlyToIncreases() {
        assertEquals("+", Charts.signed(2_000_000_000L).take(1))
        assertEquals("−", Charts.signed(-2_000_000_000L).take(1))
    }
}
