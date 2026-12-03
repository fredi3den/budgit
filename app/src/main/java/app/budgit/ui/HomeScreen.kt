package app.budgit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.budgit.AppData
import app.budgit.SavingGoal
import app.budgit.Totals
import app.budgit.computeHealth
import app.budgit.formatMoney
import app.budgit.formatPercent
import app.budgit.totals
import kotlin.math.abs
import kotlin.math.roundToInt

data class MenuActions(
    val onCurrency: () -> Unit,
    val onTemplates: () -> Unit,
    val onExport: () -> Unit,
    val onImport: () -> Unit,
)

@Composable
fun HomeScreen(
    data: AppData,
    listState: LazyListState,
    menu: MenuActions,
    onEditIncome: () -> Unit,
    onOpenGoal: (SavingGoal) -> Unit,
    onSeeGoals: () -> Unit,
    onAddGoal: () -> Unit,
) {
    val t = data.totals()
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "income") { IncomeCard(data, t, menu, onEditIncome) }
        if (t.income > 0) {
            item(key = "health") { HealthCard(t, data.currency, Modifier.animateItem()) }
        }
        item(key = "overview") { OverviewCard(data, t, onEditIncome, Modifier.animateItem()) }
        item(key = "goalsHeader") {
            SectionHeader("Your goals", Modifier.animateItem(), action = if (data.goals.isNotEmpty()) "See all" else null, onAction = onSeeGoals)
        }
        item(key = "goals") {
            if (data.goals.isEmpty()) {
                SoftCard(Modifier.fillMaxWidth().animateItem(), onClick = onAddGoal) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Outlined.Savings, Mint)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Start a saving goal", style = MaterialTheme.typography.titleMedium)
                            Text("A car, a holiday, a safety cushion…", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                        }
                        Icon(Icons.Filled.Add, null, tint = Coral)
                    }
                }
            } else {
                // Goals that are behind plan first, then the closest to completion.
                val sorted = data.goals.sortedWith(compareByDescending<SavingGoal> { it.behindPlan() }.thenByDescending { !it.reached }.thenByDescending { it.progress })
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier.bleed(20.dp).animateItem(),
                ) {
                    items(sorted, key = { it.id }) { g -> MiniGoalCard(g, data.currency) { onOpenGoal(g) } }
                }
            }
        }
    }
}

@Composable
private fun IncomeCard(data: AppData, t: Totals, menu: MenuActions, onEdit: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val shape = MaterialTheme.shapes.extraLarge
    SoftCard(Modifier.fillMaxWidth(), onClick = onEdit, shape = shape, color = Coral) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(0xFFFF8A80), Coral, Color(0xFFFF5A5F))))
                .stripesOverlay(),
        ) {
            Column(Modifier.padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Monthly income", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.9f))
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Outlined.Edit, "Edit income", Modifier.size(14.dp), tint = Color.White.copy(alpha = 0.9f))
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, "Menu", tint = Color.White) }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = Color.White,
                        ) {
                            DropdownMenuItem(text = { Text("Quick start templates") }, onClick = { menuOpen = false; menu.onTemplates() })
                            DropdownMenuItem(text = { Text("Currency") }, onClick = { menuOpen = false; menu.onCurrency() })
                            DropdownMenuItem(text = { Text("Export backup") }, onClick = { menuOpen = false; menu.onExport() })
                            DropdownMenuItem(text = { Text("Import backup") }, onClick = { menuOpen = false; menu.onImport() })
                        }
                    }
                }
                AnimatedMoney(
                    data.incomeCents,
                    data.currency,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                )
                Spacer(Modifier.height(16.dp))
                AllocationBar(t, Modifier.padding(end = 12.dp))
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().padding(end = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat("Budgets", t.budgets, data.currency, Color.White)
                    Stat("Savings", t.savings, data.currency, Mint)
                    val over = t.left < 0
                    val dot by animateColorAsState(if (over) Ink else Sunny, label = "leftDot")
                    Stat(if (over) "Over" else "Left", abs(t.left), data.currency, dot)
                }
            }
        }
    }
}

/** Faint white stripes on the coral card. */
private fun Modifier.stripesOverlay(): Modifier = stripes(Color.White, fillAlpha = 0f, stripeAlpha = 0.08f)

@Composable
private fun AllocationBar(t: Totals, modifier: Modifier = Modifier) {
    val base = t.base.coerceAtLeast(1).toFloat()
    val budgets by animateFloatAsState(t.budgets / base, spring(stiffness = Spring.StiffnessLow), label = "barBudgets")
    val savings by animateFloatAsState(t.savings / base, spring(stiffness = Spring.StiffnessLow), label = "barSavings")
    val over = t.left < 0
    Row(
        modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(CircleShape)
            .background(if (over) Ink else Sunny),
    ) {
        if (budgets > 0.001f) Box(Modifier.weight(budgets).fillMaxHeight().background(Color.White))
        if (savings > 0.001f) Box(Modifier.weight(savings).fillMaxHeight().background(Mint))
        val rest = 1f - budgets - savings
        if (rest > 0.001f) Spacer(Modifier.weight(rest))
    }
}

@Composable
private fun Stat(label: String, cents: Long, currency: String, dot: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
        }
        AnimatedMoney(cents, currency, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}

private fun scoreColor(score: Int): Color = when {
    score >= 70 -> Mint
    score >= 40 -> Color(0xFFFFC93C)
    else -> Coral
}

@Composable
private fun HealthCard(t: Totals, currency: String, modifier: Modifier = Modifier) {
    val health = computeHealth(t, currency) ?: return
    var expanded by remember { mutableStateOf(false) }
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    SoftCard(modifier.fillMaxWidth(), onClick = { expanded = !expanded }) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HealthRing(health.score)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("${health.label} plan", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Budget health score",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft,
                    )
                }
                val savingsRate = (t.savings * 100.0 / t.income).roundToInt()
                val fixedRate = (t.fixed * 100.0 / t.income).roundToInt()
                MiniStat("$savingsRate%", "SAVED", Mint)
                Spacer(Modifier.width(12.dp))
                MiniStat("$fixedRate%", "FIXED", Coral)
            }
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.Lightbulb, null, Modifier.size(18.dp).padding(top = 1.dp), tint = Color(0xFFFFC93C))
                Spacer(Modifier.width(8.dp))
                Text(health.tips.first(), style = MaterialTheme.typography.bodySmall, color = Ink, modifier = Modifier.weight(1f))
                if (health.tips.size > 1) {
                    Icon(Icons.Filled.KeyboardArrowDown, "More tips", Modifier.rotate(arrow), tint = InkSoft)
                }
            }
            AnimatedVisibility(expanded && health.tips.size > 1, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column {
                    health.tips.drop(1).forEach { tip ->
                        Row(Modifier.padding(top = 8.dp)) {
                            Icon(Icons.Outlined.Lightbulb, null, Modifier.size(18.dp).padding(top = 1.dp), tint = Color(0xFFFFC93C))
                            Spacer(Modifier.width(8.dp))
                            Text(tip, style = MaterialTheme.typography.bodySmall, color = Ink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkSoft)
    }
}

@Composable
private fun HealthRing(score: Int) {
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(score) {
        sweep.animateTo(score / 100f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessVeryLow))
    }
    val color by animateColorAsState(scoreColor(score), label = "ringColor")
    val shown = (sweep.value * 100).roundToInt()
    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 7.dp.toPx()
            drawCircle(Line, radius = size.minDimension / 2 - w / 2, style = Stroke(w))
            drawArc(
                color,
                startAngle = -90f,
                sweepAngle = 360f * sweep.value,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                style = Stroke(w, cap = StrokeCap.Round),
            )
        }
        Text("$shown", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun OverviewCard(data: AppData, t: Totals, onSetIncome: () -> Unit, modifier: Modifier = Modifier) {
    val slices = buildList {
        data.budgets.filter { it.monthlyCents > 0 }.forEach { add(Slice(it.id, it.name, it.monthlyCents, Color(it.color))) }
        if (t.savings > 0) add(Slice("_savings", "Savings", t.savings, SavingsColor))
        if (t.left > 0) add(Slice("_left", "Not budgeted", t.left, NotBudgetedColor))
    }
    SoftCard(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        if (slices.isEmpty()) {
            EmptyState(Icons.Outlined.Paid, Coral, "Let's plan your money", "Enter your monthly income to see where it goes.") {
                CoralButton("Set income", onSetIncome)
            }
            return@SoftCard
        }
        Column(Modifier.padding(20.dp)) {
            Text("Overview", style = MaterialTheme.typography.titleLarge)
            Text("Per month · tap a slice", style = MaterialTheme.typography.bodySmall, color = InkSoft)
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
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            slices.forEach { s ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(s.color))
                    Spacer(Modifier.width(12.dp))
                    Text(s.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatPercent(s.value, t.base), style = MaterialTheme.typography.bodySmall, color = InkSoft)
                    AnimatedMoney(
                        s.value,
                        data.currency,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.width(118.dp),
                        alignEnd = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniGoalCard(g: SavingGoal, currency: String, onClick: () -> Unit) {
    val color = Color(g.color)
    val progress by animateFloatAsState(g.progress, spring(stiffness = Spring.StiffnessVeryLow), label = "miniProgress")
    SoftCard(Modifier.width(190.dp), onClick = onClick) {
        Column {
            Box(Modifier.fillMaxWidth().height(96.dp).stripes(color), contentAlignment = Alignment.Center) {
                IconTile(iconFor(g.icon), color, size = 48.dp, iconSize = 26.dp)
                ScoreBadge(
                    "${(g.progress * 100).toInt()}%",
                    if (g.reached) "DONE" else "SAVED",
                    if (g.behindPlan()) Coral else Mint,
                    Modifier.align(Alignment.TopEnd).padding(8.dp),
                )
            }
            Column(Modifier.padding(14.dp)) {
                Text(g.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = color,
                    trackColor = color.copy(alpha = 0.18f),
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                )
                Spacer(Modifier.height(10.dp))
                PriceTag(formatMoney(g.savedCents, currency))
            }
        }
    }
}
