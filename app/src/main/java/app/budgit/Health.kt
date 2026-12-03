package app.budgit

import kotlin.math.roundToInt

data class Health(val score: Int, val label: String, val tips: List<String>)

/**
 * A 0–100 score for the monthly plan:
 * - up to 40 points for the savings rate (full points at 20 % of income),
 * - up to 30 points for planning the money (full points if at most 10 % is left unplanned),
 * - up to 30 points for fixed costs (full points up to 50 % of income, none at 80 %).
 * Planning more than you earn caps the score at 35.
 * Returns null without an income.
 */
fun computeHealth(t: Totals, currency: String): Health? {
    if (t.income <= 0) return null
    val income = t.income.toDouble()
    val savingsRate = t.savings / income
    val leftRate = t.left / income
    val fixedRate = t.fixed / income

    val savingsPts = (savingsRate / 0.20).coerceIn(0.0, 1.0) * 40
    val planPts = when {
        leftRate < 0 -> 0.0
        leftRate <= 0.10 -> 30.0
        else -> 30 * (1 - ((leftRate - 0.10) / 0.40).coerceIn(0.0, 1.0))
    }
    val fixedPts = 30 * (1 - ((fixedRate - 0.50) / 0.30).coerceIn(0.0, 1.0))

    var score = (savingsPts + planPts + fixedPts).roundToInt()
    if (t.left < 0) score = minOf(score, 35)
    score = score.coerceIn(0, 100)

    val tips = buildList {
        if (t.left < 0) add("You plan ${formatMoney(-t.left, currency)} more than you earn. Trim a budget or a saving goal.")
        if (savingsRate < 0.10) {
            add("Try to save at least 10 % — that's ${formatMoney(Math.round(income * 0.10), currency)} a month.")
        } else if (savingsRate < 0.20) {
            add("You save ${(savingsRate * 100).roundToInt()} %. Reaching 20 % would make your plan excellent.")
        }
        if (fixedRate > 0.50) add("Fixed costs take ${(fixedRate * 100).roundToInt()} % of your income. Under 50 % gives you more room.")
        if (leftRate > 0.10) add("${formatMoney(t.left, currency)} has no plan yet. Give it a job, e.g. a saving goal.")
        if (isEmpty()) add("Great balance — keep it up!")
    }
    val label = when {
        score >= 80 -> "Excellent"
        score >= 60 -> "Good"
        score >= 40 -> "Okay"
        else -> "Needs work"
    }
    return Health(score, label, tips)
}
