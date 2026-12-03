package app.budgit

import kotlinx.serialization.Serializable
import java.time.YearMonth

/** All amounts are stored in cents to avoid rounding errors. */
@Serializable
data class AppData(
    val version: Int = 1,
    val incomeCents: Long = 0,
    val currency: String = "CHF",
    val budgets: List<Budget> = emptyList(),
    val goals: List<SavingGoal> = emptyList(),
    /** Last month (yyyy-MM) for which automatic goal contributions were booked. */
    val lastProcessedMonth: String? = null,
)

@Serializable
data class Budget(
    val id: String,
    val name: String,
    val amountCents: Long,
    val icon: String,
    val color: Long,
)

@Serializable
data class SavingGoal(
    val id: String,
    val name: String,
    val targetCents: Long,
    val savedCents: Long,
    /** Planned monthly contribution. Counts as "Savings" in the budget overview. */
    val monthlyCents: Long = 0,
    /** If true, the monthly contribution is added automatically at the start of each month. */
    val autoMonthly: Boolean = false,
    val icon: String,
    val color: Long,
    val history: List<Deposit> = emptyList(),
) {
    val progress: Float
        get() = if (targetCents <= 0) 0f else (savedCents.toFloat() / targetCents).coerceIn(0f, 1f)
    val reached: Boolean get() = targetCents in 1..savedCents

    /** Month in which the goal is reached at the current monthly rate, or null if unknown. */
    fun estimatedCompletion(now: YearMonth = YearMonth.now()): YearMonth? {
        if (reached || monthlyCents <= 0) return null
        val remaining = targetCents - savedCents
        val months = (remaining + monthlyCents - 1) / monthlyCents
        return now.plusMonths(months)
    }
}

@Serializable
data class Deposit(
    /** ISO date, yyyy-MM-dd. */
    val date: String,
    val amountCents: Long,
    val auto: Boolean = false,
)

const val MAX_HISTORY = 120

fun SavingGoal.withDeposit(date: String, cents: Long, auto: Boolean = false): SavingGoal =
    copy(
        savedCents = (savedCents + cents).coerceAtLeast(0),
        history = (history + Deposit(date, cents, auto)).takeLast(MAX_HISTORY),
    )

/**
 * Books the automatic monthly contributions for every month that started since the
 * app last ran. Goals stop receiving money once their target is reached.
 */
fun applyMonthlyContributions(data: AppData, now: YearMonth): AppData {
    val last = data.lastProcessedMonth?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
        ?: return data.copy(lastProcessedMonth = now.toString())
    if (!now.isAfter(last)) return data

    var goals = data.goals
    var month = last.plusMonths(1)
    while (!month.isAfter(now)) {
        val date = month.atDay(1).toString()
        goals = goals.map { g ->
            if (g.autoMonthly && g.monthlyCents > 0 && g.savedCents < g.targetCents) {
                g.withDeposit(date, minOf(g.monthlyCents, g.targetCents - g.savedCents), auto = true)
            } else g
        }
        month = month.plusMonths(1)
    }
    return data.copy(goals = goals, lastProcessedMonth = now.toString())
}
