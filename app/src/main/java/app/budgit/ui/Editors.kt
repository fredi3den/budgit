package app.budgit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.budgit.Budget
import app.budgit.SavingGoal
import app.budgit.centsToInput
import app.budgit.formatMoney
import app.budgit.parseCents

@Composable
private fun MoneyField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    currency: String,
    modifier: Modifier = Modifier,
    required: Boolean = true,
) {
    val invalid = value.isNotBlank() && parseCents(value) == null
    val support: (@Composable () -> Unit)? = if (invalid) {
        { Text("Enter a number, e.g. 1250.50") }
    } else null
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        prefix = { if (currency.isNotBlank()) Text("$currency ") },
        isError = invalid || (required && value.isBlank()),
        supportingText = support,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconPicker(selected: String, color: Color, onSelect: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PickableIcons.forEach { (key, icon) ->
            val isSel = key == selected
            val bg by animateColorAsState(
                if (isSel) color.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                label = "iconBg",
            )
            val tint by animateColorAsState(
                if (isSel) color else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "iconTint",
            )
            val scale by animateFloatAsState(
                if (isSel) 1.12f else 1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "iconScale",
            )
            Box(
                Modifier
                    .size(44.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = key, tint = tint)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPicker(selected: Long, onSelect: (Long) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PickableColors.forEach { c ->
            val isSel = c == selected
            val scale by animateFloatAsState(
                if (isSel) 1.15f else 1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "colorScale",
            )
            Box(
                Modifier
                    .size(36.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(CircleShape)
                    .background(Color(c))
                    .clickable { onSelect(c) },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(visible = isSel, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetEditor(
    initial: Budget,
    currency: String,
    onSave: (Budget) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var amount by remember { mutableStateOf(centsToInput(initial.amountCents)) }
    var icon by remember { mutableStateOf(initial.icon) }
    var color by remember { mutableLongStateOf(initial.color) }
    val cents = parseCents(amount)
    val valid = name.isNotBlank() && cents != null

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Text(if (initial.id.isBlank()) "New budget" else "Edit budget", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.size(16.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.size(8.dp))
            MoneyField("Amount per month", amount, { amount = it }, currency)
            SectionLabel("Icon")
            IconPicker(icon, Color(color)) { icon = it }
            SectionLabel("Color")
            ColorPicker(color) { color = it }
            Spacer(Modifier.size(24.dp))
            EditorButtons(
                valid = valid,
                onDelete = onDelete,
                onCancel = onDismiss,
                onSave = { onSave(initial.copy(name = name.trim(), amountCents = cents!!, icon = icon, color = color)) },
            )
            Spacer(Modifier.size(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalEditor(
    initial: SavingGoal,
    currency: String,
    onSave: (SavingGoal) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var target by remember { mutableStateOf(centsToInput(initial.targetCents)) }
    var saved by remember { mutableStateOf(centsToInput(initial.savedCents)) }
    var monthly by remember { mutableStateOf(centsToInput(initial.monthlyCents)) }
    var auto by remember { mutableStateOf(initial.autoMonthly) }
    var icon by remember { mutableStateOf(initial.icon) }
    var color by remember { mutableLongStateOf(initial.color) }

    val targetCents = parseCents(target)
    val savedCents = if (saved.isBlank()) 0L else parseCents(saved)
    val monthlyCents = if (monthly.isBlank()) 0L else parseCents(monthly)
    val valid = name.isNotBlank() && targetCents != null && targetCents > 0 && savedCents != null && monthlyCents != null

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Text(if (initial.id.isBlank()) "New saving goal" else "Edit saving goal", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.size(16.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.size(8.dp))
            MoneyField("Target amount", target, { target = it }, currency)
            Spacer(Modifier.size(8.dp))
            MoneyField("Already saved", saved, { saved = it }, currency, required = false)
            Spacer(Modifier.size(8.dp))
            MoneyField("Monthly contribution", monthly, { monthly = it }, currency, required = false)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { auto = !auto }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Add automatically each month", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "On the 1st, the monthly contribution is added to the saved amount.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(checked = auto, onCheckedChange = { auto = it })
            }
            SectionLabel("Icon")
            IconPicker(icon, Color(color)) { icon = it }
            SectionLabel("Color")
            ColorPicker(color) { color = it }

            if (initial.history.isNotEmpty()) {
                SectionLabel("Recent deposits")
                initial.history.takeLast(8).reversed().forEach { d ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(d.date + if (d.auto) "  (auto)" else "", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            (if (d.amountCents < 0) "− " else "+ ") + formatMoney(kotlin.math.abs(d.amountCents), currency),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (d.amountCents < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    HorizontalDivider()
                }
            }

            Spacer(Modifier.size(24.dp))
            EditorButtons(
                valid = valid,
                onDelete = onDelete,
                onCancel = onDismiss,
                onSave = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            targetCents = targetCents!!,
                            savedCents = savedCents!!,
                            monthlyCents = monthlyCents!!,
                            autoMonthly = auto,
                            icon = icon,
                            color = color,
                        )
                    )
                },
            )
            Spacer(Modifier.size(16.dp))
        }
    }
}

@Composable
private fun EditorButtons(valid: Boolean, onDelete: (() -> Unit)?, onCancel: () -> Unit, onSave: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onDelete != null) {
            TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = onCancel) { Text("Cancel") }
        Button(onClick = onSave, enabled = valid) { Text("Save") }
    }
}

/** Simple dialog asking for one amount (used for income). */
@Composable
fun AmountDialog(
    title: String,
    initialCents: Long,
    currency: String,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(centsToInput(initialCents)) }
    val cents = parseCents(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { MoneyField("Amount", text, { text = it }, currency) },
        confirmButton = { TextButton(onClick = { onConfirm(cents!!) }, enabled = cents != null) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Add money to (or withdraw from) a saving goal. */
@Composable
fun DepositDialog(
    goal: SavingGoal,
    currency: String,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(centsToInput(goal.monthlyCents)) }
    val cents = parseCents(text)
    val ok = cents != null && cents > 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(goal.name) },
        text = {
            Column {
                Text(
                    "Saved so far: ${formatMoney(goal.savedCents, currency)}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                MoneyField("Amount", text, { text = it }, currency)
            }
        },
        confirmButton = { Button(onClick = { onConfirm(cents!!) }, enabled = ok) { Text("Add") } },
        dismissButton = {
            Row {
                TextButton(onClick = { onConfirm(-cents!!) }, enabled = ok) { Text("Withdraw") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
fun CurrencyDialog(current: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Currency") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(5) },
                label = { Text("Shown before amounts, e.g. CHF, EUR") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
