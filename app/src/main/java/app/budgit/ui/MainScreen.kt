package app.budgit.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.budgit.AppData
import app.budgit.Budget
import app.budgit.BudgetViewModel
import app.budgit.SavingGoal
import app.budgit.formatMoney
import app.budgit.formatPercent
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Monthly totals derived from the stored data. */
private data class Totals(
    val income: Long,
    val budgets: Long,
    val savings: Long,
) {
    val allocated get() = budgets + savings
    val left get() = income - allocated
    /** Base for percentages: the income, or everything allocated if that is more. */
    val base get() = maxOf(income, allocated)
}

private fun AppData.totals() = Totals(
    income = incomeCents,
    budgets = budgets.sumOf { it.amountCents },
    savings = goals.filter { !it.reached }.sumOf { it.monthlyCents },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: BudgetViewModel) {
    val data by vm.state.collectAsStateWithLifecycle()
    val pager = rememberPagerState { 2 }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    var editBudget by remember { mutableStateOf<Budget?>(null) }
    var editGoal by remember { mutableStateOf<SavingGoal?>(null) }
    var depositGoal by remember { mutableStateOf<SavingGoal?>(null) }
    var editIncome by remember { mutableStateOf(false) }
    var editCurrency by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = vm.exportTo(uri)
            Toast.makeText(context, if (ok) "Backup saved" else "Backup failed", Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val ok = vm.importFrom(uri)
            Toast.makeText(context, if (ok) "Backup restored" else "This file is not a Budgit backup", Toast.LENGTH_LONG).show()
        }
    }

    fun deleteBudget(b: Budget) {
        val index = vm.deleteBudget(b.id)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar("\"${b.name}\" deleted", "Undo", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) vm.restoreBudget(b, index)
        }
    }

    fun deleteGoal(g: SavingGoal) {
        val index = vm.deleteGoal(g.id)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar("\"${g.name}\" deleted", "Undo", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) vm.restoreGoal(g, index)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Budgit", fontWeight = FontWeight.SemiBold) },
                actions = {
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, "Menu") }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(text = { Text("Currency") }, onClick = { menuOpen = false; editCurrency = true })
                            DropdownMenuItem(text = { Text("Export backup") }, onClick = {
                                menuOpen = false
                                exportLauncher.launch("budgit-backup-${LocalDate.now()}.json")
                            })
                            DropdownMenuItem(text = { Text("Import backup") }, onClick = {
                                menuOpen = false
                                importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
                            })
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (pager.currentPage == 0) {
                    editBudget = Budget("", "", 0, "other", nextColor(data.budgets.map { it.color }))
                } else {
                    editGoal = SavingGoal("", "", 0, 0, icon = "savings", color = nextColor(data.goals.map { it.color }))
                }
            }) {
                Icon(Icons.Filled.Add, contentDescription = if (pager.currentPage == 0) "Add budget" else "Add saving goal")
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            IncomeCard(data, onEdit = { editIncome = true })
            TabRow(selectedTabIndex = pager.currentPage, containerColor = Color.Transparent) {
                listOf("Budgets", "Saving Goals").forEachIndexed { i, title ->
                    Tab(
                        selected = pager.currentPage == i,
                        onClick = { scope.launch { pager.animateScrollToPage(i) } },
                        text = { Text(title, style = MaterialTheme.typography.titleSmall) },
                    )
                }
            }
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                if (page == 0) {
                    BudgetsPage(data, onEdit = { editBudget = it }, onDelete = ::deleteBudget, onSetIncome = { editIncome = true })
                } else {
                    GoalsPage(data, onEdit = { editGoal = it }, onDelete = ::deleteGoal, onDeposit = { depositGoal = it })
                }
            }
        }
    }

    editBudget?.let { b ->
        BudgetEditor(
            initial = b,
            currency = data.currency,
            onSave = { vm.saveBudget(it); editBudget = null },
            onDelete = if (b.id.isBlank()) null else ({ editBudget = null; deleteBudget(b) }),
            onDismiss = { editBudget = null },
        )
    }
    editGoal?.let { g ->
        GoalEditor(
            initial = g,
            currency = data.currency,
            onSave = { vm.saveGoal(it); editGoal = null },
            onDelete = if (g.id.isBlank()) null else ({ editGoal = null; deleteGoal(g) }),
            onDismiss = { editGoal = null },
        )
    }
    depositGoal?.let { g ->
        DepositDialog(
            goal = g,
            currency = data.currency,
            onConfirm = { vm.deposit(g.id, it); depositGoal = null },
            onDismiss = { depositGoal = null },
        )
    }
    if (editIncome) {
        AmountDialog(
            title = "Monthly income",
            initialCents = data.incomeCents,
            currency = data.currency,
            onConfirm = { vm.setIncome(it); editIncome = false },
            onDismiss = { editIncome = false },
        )
    }
    if (editCurrency) {
        CurrencyDialog(data.currency, onConfirm = { vm.setCurrency(it); editCurrency = false }, onDismiss = { editCurrency = false })
    }
}

@Composable
private fun IncomeCard(data: AppData, onEdit: () -> Unit) {
    val t = data.totals()
    Card(
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Monthly Income", style = MaterialTheme.typography.labelLarge)
                    Text(
                        formatMoney(data.incomeCents, data.currency),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Icon(Icons.Filled.Edit, contentDescription = "Edit income")
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat("Budgets", formatMoney(t.budgets, data.currency))
                Stat("Savings", formatMoney(t.savings, data.currency))
                Stat(
                    if (t.left < 0) "Over" else "Left",
                    formatMoney(kotlin.math.abs(t.left), data.currency),
                    color = if (t.left < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
private fun BudgetsPage(
    data: AppData,
    onEdit: (Budget) -> Unit,
    onDelete: (Budget) -> Unit,
    onSetIncome: () -> Unit,
) {
    val t = data.totals()
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SectionTitle("Overview") }
        item { OverviewCard(data, t, onSetIncome) }
        if (t.left < 0) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.WarningAmber, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "You planned ${formatMoney(-t.left, data.currency)} more than you earn.",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        }
        item { SectionTitle("Budgets") }
        if (data.budgets.isEmpty()) {
            item { EmptyHint("No budgets yet. Tap + to add rent, insurance, groceries…") }
        }
        items(data.budgets, key = { it.id }) { b ->
            ItemCard(onClick = { onEdit(b) }) {
                IconBubble(b.icon, Color(b.color))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(b.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (t.income > 0) {
                        Text(
                            "${formatPercent(b.amountCents, t.income)} of income",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(formatMoney(b.amountCents, data.currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { onDelete(b) }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete ${b.name}") }
            }
        }
    }
}

@Composable
private fun OverviewCard(data: AppData, t: Totals, onSetIncome: () -> Unit) {
    val slices = buildList {
        data.budgets.filter { it.amountCents > 0 }.forEach { add(Slice(it.name, it.amountCents, Color(it.color))) }
        if (t.savings > 0) add(Slice("Savings", t.savings, SavingsColor))
        if (t.left > 0) add(Slice("Not budgeted", t.left, NotBudgetedColor))
    }
    Card(elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        if (slices.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Start by entering your monthly income.", textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = onSetIncome) { Text("Set income") }
            }
            return@Card
        }
        Column(Modifier.padding(16.dp)) {
            DonutChart(
                slices = slices,
                centerText = { s ->
                    when {
                        s != null -> Triple(s.label, formatMoney(s.value, data.currency), formatPercent(s.value, t.base))
                        t.left > 0 -> Triple("Not budgeted", formatMoney(t.left, data.currency), formatPercent(t.left, t.base))
                        t.left < 0 -> Triple("Over budget", formatMoney(-t.left, data.currency), "")
                        else -> Triple("Fully planned", formatMoney(t.income, data.currency), "100 %")
                    }
                },
                modifier = Modifier.padding(8.dp),
            )
            Spacer(Modifier.height(12.dp))
            slices.forEach { s ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(s.color))
                    Spacer(Modifier.width(10.dp))
                    Text(s.label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        formatPercent(s.value, t.base),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        formatMoney(s.value, data.currency),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(120.dp),
                    )
                }
            }
        }
    }
}

private val monthFormat = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

@Composable
private fun GoalsPage(
    data: AppData,
    onEdit: (SavingGoal) -> Unit,
    onDelete: (SavingGoal) -> Unit,
    onDeposit: (SavingGoal) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (data.goals.isNotEmpty()) {
            item {
                val saved = data.goals.sumOf { it.savedCents }
                val target = data.goals.sumOf { it.targetCents }
                Text(
                    "Saved in total: ${formatMoney(saved, data.currency)} of ${formatMoney(target, data.currency)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            item { EmptyHint("No saving goals yet. Tap + to add one, e.g. a car or a holiday.") }
        }
        items(data.goals, key = { it.id }) { g ->
            val color = Color(g.color)
            Card(
                onClick = { onEdit(g) },
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBubble(g.icon, color)
                        Spacer(Modifier.width(16.dp))
                        Text(
                            g.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        IconButton(onClick = { onDelete(g) }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete ${g.name}") }
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.padding(end = 12.dp)) {
                        LinearProgressIndicator(
                            progress = { g.progress },
                            color = color,
                            trackColor = color.copy(alpha = 0.2f),
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${formatMoney(g.savedCents, data.currency)} / ${formatMoney(g.targetCents, data.currency)}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(formatPercent(g.savedCents, g.targetCents), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        val info = when {
                            g.reached -> "🎉 Goal reached!"
                            g.monthlyCents > 0 -> buildString {
                                append("+ ${formatMoney(g.monthlyCents, data.currency)} / month")
                                if (g.autoMonthly) append(" (auto)")
                                g.estimatedCompletion()?.let { append(" · done ~${it.format(monthFormat)}") }
                            }
                            else -> "Still to save: ${formatMoney(g.targetCents - g.savedCents, data.currency)}"
                        }
                        Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!g.reached) {
                            Spacer(Modifier.height(8.dp))
                            FilledTonalButton(onClick = { onDeposit(g) }) {
                                Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add money")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun IconBubble(icon: String, color: Color) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(iconFor(icon), contentDescription = null, tint = color)
    }
}

@Composable
private fun ItemCard(onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
