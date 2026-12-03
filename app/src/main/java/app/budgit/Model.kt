package app.budgit

import kotlinx.serialization.Serializable
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** All amounts are stored in cents to avoid rounding errors. */
@Serializable
data class AppData(
    val version: Int = 2,
    val incomeCents: Long = 0,
    val currency: String = "CHF",
    val budgets: List<Budget> = emptyList(),
    val goals: List<SavingGoal> = emptyList(),
    /** Last month (yyyy-MM) for which automatic goal contributions were booked. */
    val lastProcessedMonth: String? = null,
)

@Serializable
enum class Frequency(val label: String, val perLabel: String, val months: Int) {
    MONTHLY("Monthly", "month", 1),
    QUARTERLY("Quarterly", "quarter", 3),
    YEARLY("Yearly", "year", 12),
}

/** Budget groups, stored by key. */
enum class Category(val key: String, val label: String) {
    FIXED("fixed", "Fixed costs"),
    LIVING("living", "Living"),
    FUN("fun", "Fun"),
    OTHER("other", "Other");

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key } ?: OTHER
    }
}

@Serializable
data class Budget(
    val id: String,
    val name: String,
    /** Amount per [frequency] period, e.g. 90000 for CHF 900 per year. */
    val amountCents: Long,
    val icon: String,
    val color: Long,
    val category: String = Category.OTHER.key,
    val frequency: Frequency = Frequency.MONTHLY,
) {
    /** What this budget costs per month (yearly costs are spread over 12 months). */
    val monthlyCents: Long get() = Math.round(amountCents.toDouble() / frequency.months)
}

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
    /** Optional target month, yyyy-MM. */
    val deadline: String? = null,
) {
    val progress: Float
        get() = if (targetCents <= 0) 0f else (savedCents.toFloat() / targetCents).coerceIn(0f, 1f)
    val reached: Boolean get() = targetCents in 1..savedCents
    val remainingCents: Long get() = (targetCents - savedCents).coerceAtLeast(0)
    val deadlineMonth: YearMonth? get() = deadline?.let { runCatching { YearMonth.parse(it) }.getOrNull() }

    /** Month in which the goal is reached at [monthly] per month, or null if never. */
    fun estimatedCompletion(now: YearMonth = YearMonth.now(), monthly: Long = monthlyCents): YearMonth? {
        if (reached || monthly <= 0) return null
        val months = (remainingCents + monthly - 1) / monthly
        return now.plusMonths(months)
    }

    /**
     * Monthly amount needed to reach the target by the deadline, assuming one contribution
     * per month from next month up to and including the deadline month. Null without deadline.
     */
    fun neededMonthly(now: YearMonth = YearMonth.now()): Long? {
        val d = deadlineMonth ?: return null
        if (reached) return 0
        val months = ChronoUnit.MONTHS.between(now, d).coerceAtLeast(1)
        return (remainingCents + months - 1) / months
    }

    /** True if a deadline is set and the planned monthly amount is not enough to meet it. */
    fun behindPlan(now: YearMonth = YearMonth.now()): Boolean {
        val needed = neededMonthly(now) ?: return false
        return !reached && monthlyCents < needed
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

/** Monthly totals derived from the stored data. */
data class Totals(
    val income: Long,
    val budgets: Long,
    val savings: Long,
    val fixed: Long,
) {
    val allocated get() = budgets + savings
    val left get() = income - allocated
    /** Base for percentages: the income, or everything allocated if that is more. */
    val base get() = maxOf(income, allocated)
}

fun AppData.totals() = Totals(
    income = incomeCents,
    budgets = budgets.sumOf { it.monthlyCents },
    savings = goals.filter { !it.reached }.sumOf { it.monthlyCents },
    fixed = budgets.filter { it.category == Category.FIXED.key }.sumOf { it.monthlyCents },
)
