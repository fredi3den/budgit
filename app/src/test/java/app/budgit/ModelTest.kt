package app.budgit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class ModelTest {
    private fun goal(saved: Long, monthly: Long, auto: Boolean = true) = SavingGoal(
        id = "g", name = "car", targetCents = 2_500_000, savedCents = saved,
        monthlyCents = monthly, autoMonthly = auto, icon = "car", color = 0,
    )

    @Test fun firstRunOnlyRemembersMonth() {
        val data = AppData(goals = listOf(goal(0, 50_000)))
        val result = applyMonthlyContributions(data, YearMonth.of(2026, 12))
        assertEquals("2026-12", result.lastProcessedMonth)
        assertEquals(0, result.goals[0].savedCents)
    }

    @Test fun addsOneContributionPerMissedMonth() {
        val data = AppData(goals = listOf(goal(0, 50_000)), lastProcessedMonth = "2026-10")
        val result = applyMonthlyContributions(data, YearMonth.of(2026, 12))
        assertEquals(100_000, result.goals[0].savedCents)
        assertEquals(listOf("2026-11-01", "2026-12-01"), result.goals[0].history.map { it.date })
    }

    @Test fun sameMonthDoesNothing() {
        val data = AppData(goals = listOf(goal(0, 50_000)), lastProcessedMonth = "2026-12")
        assertEquals(data, applyMonthlyContributions(data, YearMonth.of(2026, 12)))
    }

    @Test fun manualGoalsAreNotTouched() {
        val data = AppData(goals = listOf(goal(0, 50_000, auto = false)), lastProcessedMonth = "2026-10")
        assertEquals(0, applyMonthlyContributions(data, YearMonth.of(2026, 12)).goals[0].savedCents)
    }

    @Test fun stopsAtTarget() {
        val data = AppData(goals = listOf(goal(2_480_000, 50_000)), lastProcessedMonth = "2026-10")
        assertEquals(2_500_000, applyMonthlyContributions(data, YearMonth.of(2026, 12)).goals[0].savedCents)
    }

    @Test fun completionEstimate() {
        assertEquals(YearMonth.of(2027, 8), goal(2_100_000, 50_000).estimatedCompletion(YearMonth.of(2026, 12)))
        assertNull(goal(2_100_000, 0).estimatedCompletion())
    }

    @Test fun parsesAmounts() {
        assertEquals(600_000L, parseCents("6000"))
        assertEquals(600_050L, parseCents("6'000.50"))
        assertEquals(125_050L, parseCents("1 250,5"))
        assertNull(parseCents("abc"))
        assertNull(parseCents("-5"))
    }

    @Test fun formatsAmounts() {
        assertEquals("CHF 6'000.00", formatMoney(600_000, "CHF"))
        assertEquals("12.50", centsToInput(1250))
        assertEquals("6000", centsToInput(600_000))
    }
}
