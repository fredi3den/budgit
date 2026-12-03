package app.budgit.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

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

private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val shortMonth = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: BudgetViewModel) {
    val data by vm.state.collectAsStateWithLifecycle()
    val pager = rememberPagerState { 2 }
    val budgetList = rememberLazyListState()
    val goalList = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    var editBudget by remember { mutableStateOf<Budget?>(null) }
    var editGoal by remember { mutableStateOf<SavingGoal?>(null) }
    var depositGoal by remember { mutableStateOf<SavingGoal?>(null) }
    var editIncome by remember { mutableStateOf(false) }
    var editCurrency by remember { mutableStateOf(false) }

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

    // The add button shows its label only while the current list is scrolled to the top.
    val fabExpanded by remember {
        derivedStateOf {
            val list = if (pager.currentPage == 0) budgetList else goalList
            list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset < 40
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                expanded = fabExpanded,
                onClick = {
                    if (pager.currentPage == 0) {
                        editBudget = Budget("", "", 0, "other", nextColor(data.budgets.map { it.color }))
                    } else {
                        editGoal = SavingGoal("", "", 0, 0, icon = "savings", color = nextColor(data.goals.map { it.color }))
                    }
                },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = {
                    AnimatedContent(pager.currentPage, label = "fabText") { page ->
                        Text(if (page == 0) "Add budget" else "Add goal")
                    }
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Header(
                onCurrency = { editCurrency = true },
                onExport = { exportLauncher.launch("budgit-backup-${LocalDate.now()}.json") },
                onImport = { importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
            )
            IncomeCard(data, onEdit = { editIncome = true })
            PillTabs(
                titles = listOf("Budgets", "Saving Goals"),
                pager = pager,
                onSelect = { scope.launch { pager.animateScrollToPage(it) } },
            )
            HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
                if (page == 0) {
                    BudgetsPage(data, budgetList, onEdit = { editBudget = it }, onDelete = ::deleteBudget, onSetIncome = { editIncome = true })
                } else {
                    GoalsPage(data, goalList, onEdit = { editGoal = it }, onDelete = ::deleteGoal, onDeposit = { depositGoal = it })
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
private fun Header(onCurrency: () -> Unit, onExport: () -> Unit, onImport: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                YearMonth.now().format(monthYear),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text("Budgit", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        Box {
            IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, "Menu") }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, shape = RoundedCornerShape(16.dp)) {
                DropdownMenuItem(
                    text = { Text("Currency") },
                    leadingIcon = { Icon(Icons.Outlined.Paid, null) },
                    onClick = { menuOpen = false; onCurrency() },
                )
                DropdownMenuItem(
                    text = { Text("Export backup") },
                    leadingIcon = { Icon(Icons.Outlined.FileUpload, null) },
                    onClick = { menuOpen = false; onExport() },
                )
                DropdownMenuItem(
                    text = { Text("Import backup") },
                    leadingIcon = { Icon(Icons.Outlined.FileDownload, null) },
                    onClick = { menuOpen = false; onImport() },
                )
            }
        }
    }
}

@Composable
private fun IncomeCard(data: AppData, onEdit: () -> Unit) {
    val t = data.totals()
    val colors = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    Card(
        onClick = onEdit,
        interactionSource = source,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .pressScale(source),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(colors.primaryContainer, colors.tertiaryContainer)))
                .padding(24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Monthly income", style = MaterialTheme.typography.labelLarge, color = colors.onPrimaryContainer)
                    AnimatedMoney(
                        data.incomeCents,
                        data.currency,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer,
                    )
                }
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(colors.onPrimaryContainer.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit income", tint = colors.onPrimaryContainer)
                }
            }
            Spacer(Modifier.height(16.dp))
            // Share of income: budgets, savings, rest
            AllocationBar(t)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat("Budgets", t.budgets, data.currency, colors.primary)
                Stat("Savings", t.savings, data.currency, SavingsColor)
                val over = t.left < 0
                val leftColor by animateColorAsState(if (over) colors.error else NotBudgetedColor, label = "leftColor")
                Stat(if (over) "Over" else "Left", abs(t.left), data.currency, leftColor, alignEnd = true)
            }
        }
    }
}

@Composable
private fun AllocationBar(t: Totals) {
    val base = t.base.coerceAtLeast(1).toFloat()
    val budgets by animateFloatAsState(t.budgets / base, spring(stiffness = Spring.StiffnessLow), label = "barBudgets")
    val savings by animateFloatAsState(t.savings / base, spring(stiffness = Spring.StiffnessLow), label = "barSavings")
    val primary = MaterialTheme.colorScheme.primary
    val over = t.left < 0
    Row(
        Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
            .background(if (over) MaterialTheme.colorScheme.error else NotBudgetedColor),
    ) {
        if (budgets > 0.001f) Box(Modifier.weight(budgets).fillMaxHeight().background(primary))
        if (savings > 0.001f) Box(Modifier.weight(savings).fillMaxHeight().background(SavingsColor))
        val rest = 1f - budgets - savings
        if (rest > 0.001f) Spacer(Modifier.weight(rest))
    }
}

@Composable
private fun Stat(label: String, cents: Long, currency: String, dot: Color, alignEnd: Boolean = false) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f))
        }
        AnimatedMoney(
            cents,
            currency,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

/** Pill-shaped tabs whose highlight follows the pager while swiping. */
@Composable
private fun PillTabs(titles: List<String>, pager: PagerState, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(
        Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh),
    ) {
        val tabWidth = maxWidth / titles.size
        val position = pager.currentPage + pager.currentPageOffsetFraction
        Box(
            Modifier
                .offset(x = tabWidth * position)
                .width(tabWidth)
                .fillMaxHeight()
                .padding(4.dp)
                .clip(CircleShape)
                .background(colors.primary),
        )
        Row(Modifier.fillMaxSize()) {
            titles.forEachIndexed { i, title ->
                val closeness = (1f - abs(position - i)).coerceIn(0f, 1f)
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        color = lerp(colors.onSurfaceVariant, colors.onPrimary, closeness),
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetsPage(
    data: AppData,
    listState: LazyListState,
    onEdit: (Budget) -> Unit,
    onDelete: (Budget) -> Unit,
    onSetIncome: () -> Unit,
) {
    val t = data.totals()
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "overview") { OverviewCard(data, t, onSetIncome) }
        item(key = "warning") {
            AnimatedVisibility(
                visible = t.left < 0,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.WarningAmber, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "You planned ${formatMoney(abs(t.left), data.currency)} more than you earn.",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        }
        item(key = "title") {
            SectionTitle("Budgets", if (data.budgets.isNotEmpty()) "Swipe left to delete" else null, Modifier.animateItem())
        }
        if (data.budgets.isEmpty()) {
            item(key = "empty") {
                EmptyState(Icons.Outlined.AccountBalanceWallet, "No budgets yet", "Add rent, insurance, groceries… with the button below.", Modifier.animateItem())
            }
        }
        items(data.budgets, key = { it.id }) { b ->
            SwipeToDelete(onDelete = { onDelete(b) }, modifier = Modifier.animateItem()) {
                BudgetRow(b, t, data.currency, onClick = { onEdit(b) })
            }
        }
    }
}

@Composable
private fun BudgetRow(b: Budget, t: Totals, currency: String, onClick: () -> Unit) {
    val color = Color(b.color)
    val share by animateFloatAsState(
        if (t.income > 0) (b.amountCents.toFloat() / t.income).coerceIn(0f, 1f) else 0f,
        spring(stiffness = Spring.StiffnessLow),
        label = "share",
    )
    ItemCard(onClick = onClick) {
        IconBubble(b.icon, color)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(b.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (t.income > 0) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { share },
                        color = color,
                        trackColor = color.copy(alpha = 0.18f),
                        drawStopIndicator = {},
                        gapSize = 0.dp,
                        modifier = Modifier.width(64.dp).height(4.dp).clip(CircleShape),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        formatPercent(b.amountCents, t.income),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        AnimatedMoney(b.amountCents, currency, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun OverviewCard(data: AppData, t: Totals, onSetIncome: () -> Unit) {
    val slices = buildList {
        data.budgets.filter { it.amountCents > 0 }.forEach { add(Slice(it.id, it.name, it.amountCents, Color(it.color))) }
        if (t.savings > 0) add(Slice("_savings", "Savings", t.savings, SavingsColor))
        if (t.left > 0) add(Slice("_left", "Not budgeted", t.left, NotBudgetedColor))
    }
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (slices.isEmpty()) {
            EmptyState(Icons.Outlined.Paid, "Let's get started", "Enter your monthly income to see where your money goes.") {
                FilledTonalButton(onClick = onSetIncome) { Text("Set income") }
            }
            return@Card
        }
        Column(Modifier.padding(20.dp)) {
            Text("Overview", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "Tap a slice for details",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
            slices.forEach { s ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(s.color))
                    Spacer(Modifier.width(12.dp))
                    Text(s.label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        formatPercent(s.value, t.base),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AnimatedMoney(
                        s.value,
                        data.currency,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(120.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalsPage(
    data: AppData,
    listState: LazyListState,
    onEdit: (SavingGoal) -> Unit,
    onDelete: (SavingGoal) -> Unit,
    onDeposit: (SavingGoal) -> Unit,
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (data.goals.isEmpty()) {
            item(key = "empty") {
                EmptyState(Icons.Outlined.Savings, "No saving goals yet", "Save towards a car, a holiday or a safety cushion.", Modifier.animateItem())
            }
        } else {
            item(key = "summary") {
                val saved = data.goals.sumOf { it.savedCents }
                val target = data.goals.sumOf { it.targetCents }
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth().animateItem(),
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text("Saved in total", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Row(verticalAlignment = Alignment.Bottom) {
                            AnimatedMoney(
                                saved, data.currency,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                "  of ${formatMoney(target, data.currency)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                                modifier = Modifier.padding(bottom = 3.dp),
                            )
                        }
                    }
                }
            }
            item(key = "title") { SectionTitle("Goals", "Swipe left to delete", Modifier.animateItem()) }
        }
        items(data.goals, key = { it.id }) { g ->
            SwipeToDelete(onDelete = { onDelete(g) }, modifier = Modifier.animateItem()) {
                GoalCard(g, data.currency, onClick = { onEdit(g) }, onDeposit = { onDeposit(g) })
            }
        }
    }
}

@Composable
private fun GoalCard(g: SavingGoal, currency: String, onClick: () -> Unit, onDeposit: () -> Unit) {
    val color = Color(g.color)
    val progress by animateFloatAsState(
        g.progress,
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessVeryLow),
        label = "goalProgress",
    )
    val source = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        interactionSource = source,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().pressScale(source),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(g.icon, color)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(g.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val info = when {
                        g.reached -> "Goal reached 🎉"
                        g.monthlyCents > 0 -> buildString {
                            append("+${formatMoney(g.monthlyCents, currency)}/month")
                            if (g.autoMonthly) append(" · auto")
                            g.estimatedCompletion()?.let { append(" · ~${it.format(shortMonth)}") }
                        }
                        else -> "${formatMoney(g.targetCents - g.savedCents, currency)} to go"
                    }
                    Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box(
                    Modifier.clip(CircleShape).background(color.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        "${(progress * 100).toInt()} %",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = color,
                trackColor = color.copy(alpha = 0.18f),
                drawStopIndicator = {},
                gapSize = 0.dp,
                modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                    AnimatedMoney(g.savedCents, currency, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        " / ${formatMoney(g.targetCents, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                AnimatedVisibility(!g.reached, enter = fadeIn(), exit = fadeOut()) {
                    FilledTonalButton(onClick = onDeposit, contentPadding = PaddingValues(horizontal = 14.dp)) {
                        Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }
    }
}

/** Swipe from right to left to delete; shows a red background with a trash icon. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDelete(onDelete: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (it == SwipeToDismissBoxValue.EndToStart) {
                onDelete(); true
            } else false
        },
        positionalThreshold = { it * 0.4f },
    )
    val active = state.targetValue == SwipeToDismissBoxValue.EndToStart
    val bg by animateColorAsState(
        if (active) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.errorContainer,
        label = "swipeBg",
    )
    val iconScale by animateFloatAsState(if (active) 1.25f else 0.9f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "swipeIcon")
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        modifier = modifier,
        backgroundContent = {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.large)
                    .background(bg)
                    .padding(end = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "Delete",
                    tint = if (active) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                )
            }
        },
    ) { content() }
}

@Composable
private fun SectionTitle(text: String, hint: String?, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 12.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.Bottom) {
        Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (hint != null) {
            Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

@Composable
private fun IconBubble(icon: String, color: Color) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(iconFor(icon), contentDescription = null, tint = color)
    }
}

@Composable
private fun ItemCard(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        interactionSource = source,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().pressScale(source),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
