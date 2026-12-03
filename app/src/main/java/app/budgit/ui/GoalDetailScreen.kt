package app.budgit.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.budgit.SavingGoal
import app.budgit.formatMoney
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

private val LongMonth = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val DayFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

@Composable
fun GoalDetailScreen(
    goal: SavingGoal,
    currency: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeposit: () -> Unit,
    onSetMonthly: (Long) -> Unit,
) {
    val color = Color(goal.color)
    Box(Modifier.fillMaxSize().background(Cream)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            // Hero
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .background(Color.White)
                    .stripes(color, fillAlpha = 0.28f, stripeAlpha = 0.2f),
                contentAlignment = Alignment.Center,
            ) {
                IconTile(iconFor(goal.icon), color, size = 96.dp, iconSize = 52.dp, corner = 30.dp)
            }
            // Content sheet overlapping the hero
            Column(
                Modifier
                    .offset(y = (-28).dp)
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(Cream)
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HeaderBlock(goal, currency, color)
                DeadlineCard(goal, currency, onSetMonthly)
                if (!goal.reached) WhatIfCard(goal, currency, onSetMonthly)
                HistoryCard(goal, currency)
                Spacer(Modifier.height(80.dp))
            }
        }

        // Top buttons over the hero
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RoundButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            RoundButton(onEdit) { Icon(Icons.Outlined.Edit, "Edit goal") }
        }

        // Bottom call to action
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Cream.copy(alpha = 0f), Cream, Cream)))
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp),
        ) {
            if (goal.reached) {
                CoralButton("Goal reached 🎉", onDeposit, Modifier.fillMaxWidth(), color = Mint)
            } else {
                CoralButton("Add money", onDeposit, Modifier.fillMaxWidth(), icon = Icons.Filled.Add)
            }
        }
    }
}

@Composable
private fun RoundButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White, contentColor = Ink),
        modifier = Modifier.size(44.dp).softShadow(CircleShape, 6.dp),
    ) { content() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeaderBlock(goal: SavingGoal, currency: String, color: Color) {
    val progress by animateFloatAsState(
        goal.progress,
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessVeryLow),
        label = "detailProgress",
    )
    Column {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(goal.name, style = MaterialTheme.typography.headlineMedium)
                GoalInfoLine(goal, currency)
            }
            Spacer(Modifier.width(8.dp))
            when {
                goal.reached -> ScoreBadge("🎉", "DONE", Mint)
                goal.behindPlan() -> ScoreBadge("${(goal.progress * 100).toInt()}%", "BEHIND", Coral)
                else -> ScoreBadge("${(goal.progress * 100).toInt()}%", "SAVED", Mint)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            AnimatedMoney(goal.savedCents, currency, style = MaterialTheme.typography.headlineLarge, color = Coral)
            Text(
                "  / ${formatMoney(goal.targetCents, currency)}",
                style = MaterialTheme.typography.bodyMedium,
                color = InkSoft,
                modifier = Modifier.padding(bottom = 5.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = color.copy(alpha = 0.18f),
            drawStopIndicator = {},
            gapSize = 0.dp,
            modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
        )
        Spacer(Modifier.height(12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (goal.monthlyCents > 0) InfoChip("+${formatMoney(goal.monthlyCents, currency)}/mo", Mint)
            if (goal.autoMonthly && goal.monthlyCents > 0) InfoChip("Auto on the 1st", Lavender)
            if (!goal.reached) InfoChip("${formatMoney(goal.remainingCents, currency)} to go", Coral)
        }
    }
}

@Composable
private fun DeadlineCard(goal: SavingGoal, currency: String, onSetMonthly: (Long) -> Unit) {
    val deadline = goal.deadlineMonth ?: return
    val needed = goal.neededMonthly() ?: return
    val onTrack = !goal.behindPlan()
    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Icons.Outlined.Event, if (onTrack || goal.reached) Mint else Coral, size = 40.dp, iconSize = 22.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Deadline: ${deadline.format(LongMonth)}", style = MaterialTheme.typography.titleMedium)
                    val months = ChronoUnit.MONTHS.between(YearMonth.now(), deadline)
                    Text(
                        when {
                            goal.reached -> "Done ahead of time!"
                            months <= 0 -> "This month"
                            months == 1L -> "1 month left"
                            else -> "$months months left"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft,
                    )
                }
            }
            if (!goal.reached) {
                Spacer(Modifier.height(12.dp))
                Text(
                    buildString {
                        append("Save ${formatMoney(needed, currency)} a month to make it. ")
                        append(
                            if (onTrack) "You're on track with ${formatMoney(goal.monthlyCents, currency)} 💪"
                            else if (goal.monthlyCents > 0) "You plan ${formatMoney(goal.monthlyCents, currency)}, that's ${formatMoney(needed - goal.monthlyCents, currency)} short."
                            else "You have no monthly plan yet."
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!onTrack) {
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = { onSetMonthly(needed) }) {
                        Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save ${formatMoney(needed, currency)}/month")
                    }
                }
            }
        }
    }
}

/** Slider that shows when the goal would be reached at a different monthly amount. */
@Composable
private fun WhatIfCard(goal: SavingGoal, currency: String, onSetMonthly: (Long) -> Unit) {
    // Slider in whole currency units, steps of 10 (or 50 for big goals).
    val step = if (goal.remainingCents > 2_000_000) 50 else 10
    val maxUnits = maxOf(goal.remainingCents / 100, goal.monthlyCents / 100 * 2, 100L)
        .let { ceil(it.toDouble() / step).toLong() * step }
        .coerceAtMost(1_000_000L)
    var units by remember(goal.id) {
        mutableFloatStateOf(
            (if (goal.monthlyCents > 0) goal.monthlyCents / 100 else goal.neededMonthly()?.div(100) ?: (maxUnits / 4)).toFloat()
        )
    }
    val snapped = ((units / step).toLong() * step).coerceIn(0L, maxUnits).let { if (it == 0L && units > 0) step.toLong() else it }
    val cents = snapped * 100
    val finish = goal.estimatedCompletion(monthly = cents)
    val months = finish?.let { ChronoUnit.MONTHS.between(YearMonth.now(), it) }

    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Icons.Outlined.Tune, Lavender, size = 40.dp, iconSize = 22.dp)
                Spacer(Modifier.width(12.dp))
                Text("What if I save…", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(formatMoney(cents, currency), style = MaterialTheme.typography.headlineSmall, color = Ink)
                Text(" / month", style = MaterialTheme.typography.bodyMedium, color = InkSoft, modifier = Modifier.padding(bottom = 3.dp))
            }
            Slider(
                value = units.coerceIn(0f, maxUnits.toFloat()),
                onValueChange = { units = it },
                valueRange = 0f..maxUnits.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Coral,
                    activeTrackColor = Coral,
                    inactiveTrackColor = CoralSoft,
                ),
            )
            AnimatedContent(
                targetState = Triple(finish, months, goal.deadlineMonth),
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 3 }).togetherWith(fadeOut() + slideOutVertically { -it / 3 })
                },
                label = "whatIf",
            ) { (f, m, deadline) ->
                val text = when {
                    f == null || m == null -> "Move the slider to see when you'd make it."
                    else -> {
                        val base = "You'd reach it in ${if (m <= 1) "1 month" else "$m months"} — ${f.format(LongMonth)}"
                        when {
                            deadline == null -> "$base."
                            !f.isAfter(deadline) -> "$base ✓ in time"
                            else -> "$base, ${ChronoUnit.MONTHS.between(deadline, f)} months late"
                        }
                    }
                }
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (f != null && deadline != null && f.isAfter(deadline)) Coral else Ink,
                )
            }
            AnimatedVisibility(cents != goal.monthlyCents && cents > 0) {
                FilledTonalButton(onClick = { onSetMonthly(cents) }, modifier = Modifier.padding(top = 12.dp)) {
                    Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use ${formatMoney(cents, currency)}/month")
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(goal: SavingGoal, currency: String) {
    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Text("Deposits", style = MaterialTheme.typography.titleMedium)
            if (goal.history.isEmpty()) {
                Text(
                    "No deposits yet. Tap \"Add money\" when you put something aside.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            val items = goal.history.reversed().take(24)
            items.forEachIndexed { i, d ->
                val withdraw = d.amountCents < 0
                val dotColor = when {
                    withdraw -> Coral
                    d.auto -> Lavender
                    else -> Mint
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Timeline dot and line
                    Box(Modifier.width(20.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(dotColor))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                withdraw -> "Withdrawn"
                                d.auto -> "Monthly (auto)"
                                else -> "Added"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            runCatching { LocalDate.parse(d.date).format(DayFormat) }.getOrDefault(d.date),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSoft,
                        )
                    }
                    Text(
                        (if (withdraw) "−" else "+") + formatMoney(abs(d.amountCents), currency),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (withdraw) Coral else Ink,
                    )
                }
                if (i == items.lastIndex && goal.history.size > items.size) {
                    Text(
                        "+ ${goal.history.size - items.size} older",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSoft,
                        modifier = Modifier.padding(top = 8.dp, start = 30.dp),
                    )
                }
            }
        }
    }
}
