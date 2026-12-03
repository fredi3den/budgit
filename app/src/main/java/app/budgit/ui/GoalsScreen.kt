package app.budgit.ui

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.budgit.AppData
import app.budgit.SavingGoal
import app.budgit.formatMoney
import java.time.format.DateTimeFormatter
import java.util.Locale

val ShortMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

@Composable
fun GoalsScreen(
    data: AppData,
    listState: LazyListState,
    onOpen: (SavingGoal) -> Unit,
    onDelete: (SavingGoal) -> Unit,
    onAdd: () -> Unit,
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "title") {
            val saved = data.goals.sumOf { it.savedCents }
            ScreenTitle(
                "Saving goals",
                when (data.goals.size) {
                    0 -> "What are you saving for?"
                    1 -> "1 goal · ${formatMoney(saved, data.currency)} saved 💛"
                    else -> "${data.goals.size} goals · ${formatMoney(saved, data.currency)} saved 💛"
                },
            )
        }
        if (data.goals.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    Icons.Outlined.Savings, Mint,
                    "No saving goals yet",
                    "Save towards a car, a holiday or a safety cushion. Set a deadline and Budgit tells you how much to put aside each month.",
                    Modifier.animateItem(),
                ) {
                    CoralButton("Add a goal", onAdd)
                }
            }
        } else {
            item(key = "hint") {
                Text(
                    "Tap a goal for details · swipe left to delete",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSoft,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
        items(data.goals, key = { it.id }) { g ->
            SwipeToDelete(onDelete = { onDelete(g) }, modifier = Modifier.animateItem()) {
                GoalCard(g, data.currency) { onOpen(g) }
            }
        }
    }
}

@Composable
private fun GoalCard(g: SavingGoal, currency: String, onClick: () -> Unit) {
    val color = Color(g.color)
    val progress by animateFloatAsState(
        g.progress,
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessVeryLow),
        label = "goalProgress",
    )
    SoftCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(96.dp).clip(RoundedCornerShape(18.dp)).stripes(color),
                contentAlignment = Alignment.Center,
            ) {
                IconTile(iconFor(g.icon), color, size = 44.dp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        g.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(top = 2.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    when {
                        g.reached -> ScoreBadge("🎉", "DONE", Mint)
                        g.behindPlan() -> ScoreBadge("${(g.progress * 100).toInt()}%", "BEHIND", Coral)
                        else -> ScoreBadge("${(g.progress * 100).toInt()}%", "SAVED", Mint)
                    }
                }
                GoalInfoLine(g, currency)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = color,
                    trackColor = color.copy(alpha = 0.18f),
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PriceTag(formatMoney(g.savedCents, currency))
                    Text("of ${formatMoney(g.targetCents, "")}", style = MaterialTheme.typography.labelMedium, color = InkSoft, maxLines = 1)
                }
            }
        }
    }
}

/** "by Jun 2028" / "+CHF 500/mo · ~Aug 2027" with a small icon. */
@Composable
fun GoalInfoLine(g: SavingGoal, currency: String) {
    val deadline = g.deadlineMonth
    val (icon, text) = when {
        g.reached -> Icons.Outlined.Savings to "Goal reached!"
        deadline != null -> Icons.Outlined.Event to "by ${deadline.format(ShortMonth)}" +
            (g.neededMonthly()?.let { " · ${formatMoney(it, currency)}/mo needed" } ?: "")
        g.monthlyCents > 0 -> Icons.Outlined.TrendingUp to "+${formatMoney(g.monthlyCents, currency)}/mo" +
            (g.estimatedCompletion()?.let { " · ~${it.format(ShortMonth)}" } ?: "")
        else -> Icons.Outlined.TrendingUp to "No monthly plan yet"
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(13.dp), tint = Coral)
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
