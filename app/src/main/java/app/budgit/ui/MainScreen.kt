package app.budgit.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.budgit.Budget
import app.budgit.BudgetViewModel
import app.budgit.Category
import app.budgit.SavingGoal
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class Tab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    HOME("Home", Icons.Outlined.Home, Icons.Filled.Home),
    BUDGETS("Budgets", Icons.Outlined.AccountBalanceWallet, Icons.Filled.AccountBalanceWallet),
    GOALS("Goals", Icons.Outlined.Savings, Icons.Filled.Savings),
}

@Composable
fun MainScreen(vm: BudgetViewModel) {
    val data by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    val homeList = rememberLazyListState()
    val budgetList = rememberLazyListState()
    val goalList = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    var editBudget by remember { mutableStateOf<Budget?>(null) }
    var editGoal by remember { mutableStateOf<SavingGoal?>(null) }
    var depositGoalId by remember { mutableStateOf<String?>(null) }
    var openGoalId by rememberSaveable { mutableStateOf<String?>(null) }
    var editIncome by remember { mutableStateOf(false) }
    var editCurrency by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }

    // Confetti when a goal becomes reached (not for goals that already were, or brand-new ones).
    var confetti by remember { mutableIntStateOf(0) }
    var lastReached by remember { mutableStateOf<Map<String, Boolean>?>(null) }
    LaunchedEffect(data.goals) {
        val now = data.goals.associate { it.id to it.reached }
        val before = lastReached
        if (before != null) {
            val newlyReached = data.goals.filter { it.reached && before[it.id] == false }
            if (newlyReached.isNotEmpty()) {
                confetti++
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar("🎉 You reached \"${newlyReached.first().name}\"!", duration = SnackbarDuration.Short)
                }
            }
        }
        lastReached = now
    }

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
        if (openGoalId == g.id) openGoalId = null
        val index = vm.deleteGoal(g.id)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar("\"${g.name}\" deleted", "Undo", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) vm.restoreGoal(g, index)
        }
    }

    fun newBudget() {
        editBudget = Budget("", "", 0, "other", nextColor(data.budgets.map { it.color }), category = Category.LIVING.key)
    }

    fun newGoal() {
        editGoal = SavingGoal("", "", 0, 0, icon = "savings", color = nextColor(data.goals.map { it.color }))
    }

    val menu = MenuActions(
        onCurrency = { editCurrency = true },
        onTemplates = { showTemplates = true },
        onExport = { exportLauncher.launch("budgit-backup-${LocalDate.now()}.json") },
        onImport = { importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
    )

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Cream,
            bottomBar = {
                NavigationBar(containerColor = Color.White, tonalElevation = 0.dp, modifier = Modifier.softShadow(RoundedCornerShape(0.dp), 16.dp)) {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = { Icon(if (tab == t) t.selectedIcon else t.icon, contentDescription = null) },
                            label = { Text(t.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Coral,
                                selectedTextColor = Coral,
                                indicatorColor = CoralSoft,
                                unselectedIconColor = InkSoft,
                                unselectedTextColor = InkSoft,
                            ),
                        )
                    }
                }
            },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = tab != Tab.HOME,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                ) {
                    FloatingActionButton(
                        onClick = { if (tab == Tab.BUDGETS) newBudget() else newGoal() },
                        containerColor = Coral,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(20.dp),
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = if (tab == Tab.BUDGETS) "Add budget" else "Add goal")
                    }
                }
            },
        ) { padding ->
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    (slideInHorizontally(tween(300)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(300)))
                        .togetherWith(slideOutHorizontally(tween(300)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(200)))
                },
                label = "tabs",
                modifier = Modifier.padding(padding),
            ) { current ->
                when (current) {
                    Tab.HOME -> HomeScreen(
                        data = data,
                        listState = homeList,
                        menu = menu,
                        onEditIncome = { editIncome = true },
                        onOpenGoal = { openGoalId = it.id },
                        onSeeGoals = { tab = Tab.GOALS },
                        onAddGoal = ::newGoal,
                    )
                    Tab.BUDGETS -> BudgetsScreen(
                        data = data,
                        listState = budgetList,
                        onEdit = { editBudget = it },
                        onDelete = ::deleteBudget,
                        onTemplates = { showTemplates = true },
                    )
                    Tab.GOALS -> GoalsScreen(
                        data = data,
                        listState = goalList,
                        onOpen = { openGoalId = it.id },
                        onDelete = ::deleteGoal,
                        onAdd = ::newGoal,
                    )
                }
            }
        }

        // Goal detail slides in over everything.
        val openGoal = data.goals.firstOrNull { it.id == openGoalId }
        AnimatedVisibility(
            visible = openGoal != null,
            enter = slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
            exit = slideOutHorizontally(tween(250)) { it } + fadeOut(tween(250)),
        ) {
            // Keep showing the last goal while the exit animation runs.
            var shown by remember { mutableStateOf(openGoal) }
            if (openGoal != null) shown = openGoal
            shown?.let { g ->
                GoalDetailScreen(
                    goal = g,
                    currency = data.currency,
                    onBack = { openGoalId = null },
                    onEdit = { editGoal = g },
                    onDeposit = { depositGoalId = g.id },
                    onSetMonthly = { cents -> vm.saveGoal(g.copy(monthlyCents = cents)) },
                )
            }
        }
        BackHandler(enabled = openGoal != null) { openGoalId = null }

        Confetti(confetti)
        // One snackbar host above the bottom bar (or above the detail screen's button).
        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (openGoal != null) 84.dp else 88.dp),
        )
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
    data.goals.firstOrNull { it.id == depositGoalId }?.let { g ->
        DepositDialog(
            goal = g,
            currency = data.currency,
            onConfirm = { vm.deposit(g.id, it); depositGoalId = null },
            onDismiss = { depositGoalId = null },
        )
    }
    if (showTemplates) {
        TemplatesSheet(
            currency = data.currency,
            existingNames = data.budgets.map { it.name.lowercase() }.toSet(),
            onAdd = { vm.addTemplates(it); showTemplates = false; tab = Tab.BUDGETS },
            onDismiss = { showTemplates = false },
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
