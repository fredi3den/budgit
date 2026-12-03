package app.budgit

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

class BudgetViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(app)
    private val saveLock = Mutex()

    private val _state = MutableStateFlow(repo.load())
    val state: StateFlow<AppData> = _state.asStateFlow()

    init {
        refreshMonth()
    }

    /** Called on start and whenever the app comes back to the foreground. */
    fun refreshMonth() {
        val before = _state.value
        val after = applyMonthlyContributions(before, YearMonth.now())
        if (after != before) update { after }
    }

    private fun update(change: (AppData) -> AppData) {
        _state.update(change)
        viewModelScope.launch(Dispatchers.IO) {
            saveLock.withLock { repo.save(_state.value) }
        }
    }

    fun setIncome(cents: Long) = update { it.copy(incomeCents = cents) }

    fun setCurrency(currency: String) = update { it.copy(currency = currency.trim().take(5)) }

    // ---- Budgets ----

    fun saveBudget(budget: Budget) = update { data ->
        if (budget.id.isBlank()) {
            data.copy(budgets = data.budgets + budget.copy(id = UUID.randomUUID().toString()))
        } else {
            data.copy(budgets = data.budgets.map { if (it.id == budget.id) budget else it })
        }
    }

    /** Returns the position the budget had, for undo. */
    fun deleteBudget(id: String): Int {
        val index = _state.value.budgets.indexOfFirst { it.id == id }
        update { data -> data.copy(budgets = data.budgets.filterNot { it.id == id }) }
        return index
    }

    fun restoreBudget(budget: Budget, index: Int) = update { data ->
        val list = data.budgets.toMutableList()
        list.add(index.coerceIn(0, list.size), budget)
        data.copy(budgets = list)
    }

    /** Adds the chosen templates as budgets, with the amounts the user entered. */
    fun addTemplates(chosen: List<Pair<Template, Long>>) = update { data ->
        data.copy(
            budgets = data.budgets + chosen.map { (t, cents) ->
                Budget(
                    id = UUID.randomUUID().toString(),
                    name = t.name,
                    amountCents = cents,
                    icon = t.icon,
                    color = t.color,
                    category = t.category.key,
                    frequency = t.frequency,
                )
            }
        )
    }

    // ---- Saving goals ----

    fun saveGoal(goal: SavingGoal) = update { data ->
        if (goal.id.isBlank()) {
            data.copy(goals = data.goals + goal.copy(id = UUID.randomUUID().toString()))
        } else {
            data.copy(goals = data.goals.map { if (it.id == goal.id) goal else it })
        }
    }

    fun deleteGoal(id: String): Int {
        val index = _state.value.goals.indexOfFirst { it.id == id }
        update { data -> data.copy(goals = data.goals.filterNot { it.id == id }) }
        return index
    }

    fun restoreGoal(goal: SavingGoal, index: Int) = update { data ->
        val list = data.goals.toMutableList()
        list.add(index.coerceIn(0, list.size), goal)
        data.copy(goals = list)
    }

    /** Positive cents add money, negative cents withdraw. */
    fun deposit(goalId: String, cents: Long) = update { data ->
        val today = LocalDate.now().toString()
        data.copy(goals = data.goals.map { if (it.id == goalId) it.withDeposit(today, cents) else it })
    }

    // ---- Backup ----

    suspend fun exportTo(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use {
                Repository.export(_state.value, it)
            }
        }.isSuccess
    }

    suspend fun importFrom(uri: Uri): Boolean {
        val imported = withContext(Dispatchers.IO) {
            runCatching {
                getApplication<Application>().contentResolver.openInputStream(uri)!!.use { Repository.import(it) }
            }.getOrNull()
        } ?: return false
        update { applyMonthlyContributions(imported, YearMonth.now()) }
        return true
    }
}
