package app.budgit.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.budgit.AppData
import app.budgit.Budget
import app.budgit.Category
import app.budgit.Frequency
import app.budgit.formatMoney
import app.budgit.totals

@Composable
fun BudgetsScreen(
    data: AppData,
    listState: LazyListState,
    onEdit: (Budget) -> Unit,
    onDelete: (Budget) -> Unit,
    onTemplates: () -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    val t = data.totals()
    val shown = data.budgets.filter { filter == null || it.category == filter }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "title") {
            ScreenTitle(
                "Budgets",
                if (data.budgets.isEmpty()) "Plan what each month costs you"
                else "${formatMoney(t.budgets, data.currency)} planned per month",
            )
        }
        if (data.budgets.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    Icons.Outlined.AccountBalanceWallet, Coral,
                    "No budgets yet",
                    "Start with typical Swiss costs like rent, Krankenkasse and Serafe — or add your own with +.",
                    Modifier.animateItem(),
                ) {
                    CoralButton("Quick start", onTemplates, icon = Icons.Outlined.AutoAwesome)
                }
            }
        } else {
            item(key = "categories") {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Category.entries.forEach { c ->
                        val total = data.budgets.filter { it.category == c.key }.sumOf { it.monthlyCents }
                        CategoryTile(
                            category = c,
                            total = formatMoney(total, ""),
                            selected = filter == c.key,
                            onClick = { filter = if (filter == c.key) null else c.key },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            item(key = "listHeader") {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        filter?.let { Category.of(it).label } ?: "All budgets",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    if (filter != null) {
                        Text(
                            "Show all",
                            style = MaterialTheme.typography.labelLarge,
                            color = Coral,
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { filter = null }.padding(8.dp),
                        )
                    } else {
                        Text("Swipe left to delete", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                    }
                }
            }
            items(shown, key = { it.id }) { b ->
                SwipeToDelete(onDelete = { onDelete(b) }, modifier = Modifier.animateItem()) {
                    BudgetCard(b, data.currency, t.income, onClick = { onEdit(b) })
                }
            }
            if (shown.isEmpty()) {
                item(key = "noneInCategory") {
                    Text(
                        "Nothing in this category yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSoft,
                        modifier = Modifier.padding(16.dp).animateItem(),
                    )
                }
            }
            item(key = "templates") {
                TextButton(onClick = onTemplates, modifier = Modifier.animateItem()) {
                    Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(18.dp), tint = Coral)
                    Spacer(Modifier.width(6.dp))
                    Text("Add from Swiss templates", color = Coral, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(category: Category, total: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = categoryColor(category)
    val scale by animateFloatAsState(if (selected) 1.05f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "tileScale")
    val border by animateColorAsState(if (selected) color else Color.Transparent, label = "tileBorder")
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(color.copy(alpha = 0.16f))
            .border(BorderStroke(2.dp, border), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconTile(categoryIcon(category), color, size = 36.dp, iconSize = 20.dp, corner = 11.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            category.label.substringBefore(" "),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
        Text(total, style = MaterialTheme.typography.labelSmall, color = InkSoft, maxLines = 1)
    }
}

@Composable
private fun BudgetCard(b: Budget, currency: String, income: Long, onClick: () -> Unit) {
    val color = Color(b.color)
    val category = Category.of(b.category)
    SoftCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(iconFor(b.icon), color, size = 48.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(b.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoChip(category.label.substringBefore(" "), categoryColor(category))
                    if (b.frequency != Frequency.MONTHLY) {
                        InfoChip(b.frequency.label, Lavender, icon = Icons.Outlined.Event)
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                AnimatedMoney(b.amountCents, currency, style = MaterialTheme.typography.titleMedium, color = Coral, fontWeight = FontWeight.Black)
                val sub = if (b.frequency == Frequency.MONTHLY) {
                    if (income > 0) "/month · ${(b.monthlyCents * 100 / income)}%" else "/month"
                } else {
                    "/${b.frequency.perLabel} · ${formatMoney(b.monthlyCents, "")}/mo"
                }
                Text(sub, style = MaterialTheme.typography.labelSmall, color = InkSoft)
            }
        }
    }
}

/** Swipe from right to left to delete; shows a coral background with a trash icon. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToDelete(onDelete: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (it == SwipeToDismissBoxValue.EndToStart) {
                onDelete(); true
            } else false
        },
        positionalThreshold = { it * 0.4f },
    )
    val active = state.targetValue == SwipeToDismissBoxValue.EndToStart
    val bg by animateColorAsState(if (active) Coral else CoralSoft, label = "swipeBg")
    val iconScale by animateFloatAsState(
        if (active) 1.3f else 0.9f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "swipeIcon",
    )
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
                    tint = if (active) Color.White else Coral,
                    modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                )
            }
        },
    ) { content() }
}
