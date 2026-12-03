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

class PlanningTest {
    private fun goal(saved: Long, monthly: Long, deadline: String?) = SavingGoal(
        id = "g", name = "car", targetCents = 2_500_000, savedCents = saved,
        monthlyCents = monthly, icon = "car", color = 0, deadline = deadline,
    )

    @Test fun yearlyBudgetIsSpreadOverTwelveMonths() {
        val b = Budget("b", "car insurance", 90_000, "car", 0, frequency = Frequency.YEARLY)
        assertEquals(7_500L, b.monthlyCents)
        assertEquals(3_000L, Budget("b", "power", 9_000, "power", 0, frequency = Frequency.QUARTERLY).monthlyCents)
    }

    @Test fun neededMonthlyForDeadline() {
        // CHF 4'000 left, 18 months from Dec 2026 to Jun 2028
        val g = goal(2_100_000, 10_000, "2028-06")
        assertEquals(22_223L, g.neededMonthly(YearMonth.of(2026, 12)))
        assertEquals(true, g.behindPlan(YearMonth.of(2026, 12)))
        assertEquals(false, goal(2_100_000, 25_000, "2028-06").behindPlan(YearMonth.of(2026, 12)))
        assertNull(goal(0, 0, null).neededMonthly())
    }

    @Test fun pastDeadlineNeedsEverythingNow() {
        assertEquals(400_000L, goal(2_100_000, 0, "2026-01").neededMonthly(YearMonth.of(2026, 12)))
    }

    @Test fun totalsUseMonthlyAmountsAndFixedCategory() {
        val data = AppData(
            incomeCents = 600_000,
            budgets = listOf(
                Budget("a", "rent", 150_000, "home", 0, category = "fixed"),
                Budget("b", "taxes", 600_000, "tax", 0, category = "fixed", frequency = Frequency.YEARLY),
                Budget("c", "food", 60_000, "cart", 0, category = "living"),
            ),
            goals = listOf(goal(0, 50_000, null)),
        )
        val t = data.totals()
        assertEquals(260_000L, t.budgets)
        assertEquals(200_000L, t.fixed)
        assertEquals(50_000L, t.savings)
        assertEquals(290_000L, t.left)
    }

    @Test fun healthScore() {
        // Saves 20 %, fixed 40 %, 5 % left -> perfect
        assertEquals(100, computeHealth(Totals(1_000, 750, 200, 400), "CHF")!!.score)
        // Over budget is capped
        assertEquals(true, computeHealth(Totals(1_000, 1_000, 200, 400), "CHF")!!.score <= 35)
        // No income -> no score
        assertNull(computeHealth(Totals(0, 0, 0, 0), "CHF"))
        // Nothing saved, nothing planned: only fixed points
        assertEquals(30, computeHealth(Totals(1_000, 0, 0, 0), "CHF")!!.score)
    }

    @Test fun oldBackupsStillLoad() {
        val json = """{"incomeCents":600000,"budgets":[{"id":"a","name":"rent","amountCents":50000,"icon":"home","color":1}]}"""
        val data = AppJson.decodeFromString(AppData.serializer(), json)
        assertEquals(Frequency.MONTHLY, data.budgets[0].frequency)
        assertEquals("other", data.budgets[0].category)
    }
}
