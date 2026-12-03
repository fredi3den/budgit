package app.budgit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.budgit.Budget
import app.budgit.Category
import app.budgit.Frequency
import app.budgit.SavingGoal
import app.budgit.SwissTemplates
import app.budgit.Template
import app.budgit.centsToInput
import app.budgit.formatMoney
import app.budgit.parseCents
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FieldShape = RoundedCornerShape(16.dp)

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Coral,
    focusedLabelColor = Coral,
    cursorColor = Coral,
    unfocusedBorderColor = Line,
    unfocusedContainerColor = Cream,
    focusedContainerColor = Color.White,
)

@Composable
private fun NameField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text("Name") },
        singleLine = true,
        shape = FieldShape,
        colors = fieldColors(),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun MoneyField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    currency: String,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    supporting: String? = null,
) {
    val invalid = value.isNotBlank() && parseCents(value) == null
    val supportText = if (invalid) "Enter a number, e.g. 1250.50" else supporting
    val support: (@Composable () -> Unit)? = if (supportText != null) {
        { Text(supportText) }
    } else null
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        prefix = { if (currency.isNotBlank()) Text("$currency ") },
        isError = invalid || (required && value.isBlank()),
        supportingText = support,
        singleLine = true,
        shape = FieldShape,
        colors = fieldColors(),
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
            val bg by animateColorAsState(if (isSel) color else Cream, label = "iconBg")
            val tint by animateColorAsState(if (isSel) contentOn(color) else InkSoft, label = "iconTint")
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
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(c))
                    .clickable { onSelect(c) },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(visible = isSel, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = contentOn(Color(c)))
                }
            }
        }
    }
}

/** Row of pill chips to pick one option. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceChips(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o -> PillChip(label(o), o == selected, { onSelect(o) }) }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = InkSoft,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
    )
}

@Composable
private fun SheetTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 16.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            content()
            Spacer(Modifier.size(20.dp))
        }
    }
}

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
    var category by remember { mutableStateOf(Category.of(initial.category)) }
    var frequency by remember { mutableStateOf(initial.frequency) }
    val cents = parseCents(amount)
    val valid = name.isNotBlank() && cents != null

    EditorSheet(onDismiss) {
        SheetTitle(if (initial.id.isBlank()) "New budget" else "Edit budget")
        NameField(name) { name = it }
        SectionLabel("How often do you pay it?")
        ChoiceChips(Frequency.entries, frequency, { it.label }) { frequency = it }
        Spacer(Modifier.size(12.dp))
        val monthlyHint = if (frequency != Frequency.MONTHLY && cents != null && cents > 0) {
            "≈ ${formatMoney(Math.round(cents.toDouble() / frequency.months), currency)} per month"
        } else null
        MoneyField("Amount per ${frequency.perLabel}", amount, { amount = it }, currency, supporting = monthlyHint)
        SectionLabel("Category")
        ChoiceChips(Category.entries, category, { it.label }) { category = it }
        SectionLabel("Icon")
        IconPicker(icon, Color(color)) { icon = it }
        SectionLabel("Color")
        ColorPicker(color) { color = it }
        Spacer(Modifier.size(24.dp))
        EditorButtons(
            valid = valid,
            onDelete = onDelete,
            onSave = {
                onSave(
                    initial.copy(
                        name = name.trim(),
                        amountCents = cents!!,
                        icon = icon,
                        color = color,
                        category = category.key,
                        frequency = frequency,
                    )
                )
            },
        )
    }
}

private val MonthYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

/** "‹‹  ‹  June 2028  ›  ››" — month and year steppers. */
@Composable
private fun MonthStepper(value: YearMonth, onChange: (YearMonth) -> Unit) {
    val min = YearMonth.now().plusMonths(1)
    Row(
        Modifier.fillMaxWidth().clip(FieldShape).background(Cream).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = { onChange(maxOf(min, value.minusYears(1))) }) { Text("−1y", color = Coral) }
        IconButton(onClick = { onChange(maxOf(min, value.minusMonths(1))) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month", tint = Coral)
        }
        Text(
            value.format(MonthYear),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        IconButton(onClick = { onChange(value.plusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month", tint = Coral)
        }
        TextButton(onClick = { onChange(value.plusYears(1)) }) { Text("+1y", color = Coral) }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(FieldShape)
            .clickable { onChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSoft)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Coral, uncheckedBorderColor = Line, uncheckedTrackColor = Cream),
        )
    }
}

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
    var hasDeadline by remember { mutableStateOf(initial.deadlineMonth != null) }
    var deadline by remember { mutableStateOf(initial.deadlineMonth ?: YearMonth.now().plusYears(1)) }

    val targetCents = parseCents(target)
    val savedCents = if (saved.isBlank()) 0L else parseCents(saved)
    val monthlyCents = if (monthly.isBlank()) 0L else parseCents(monthly)
    val valid = name.isNotBlank() && targetCents != null && targetCents > 0 && savedCents != null && monthlyCents != null

    // Live suggestion for the deadline, based on what is typed right now.
    val needed = if (hasDeadline && targetCents != null && savedCents != null) {
        initial.copy(targetCents = targetCents, savedCents = savedCents, deadline = deadline.toString()).neededMonthly()
    } else null

    EditorSheet(onDismiss) {
        SheetTitle(if (initial.id.isBlank()) "New saving goal" else "Edit saving goal")
        NameField(name) { name = it }
        Spacer(Modifier.size(8.dp))
        MoneyField("Target amount", target, { target = it }, currency)
        Spacer(Modifier.size(8.dp))
        MoneyField("Already saved", saved, { saved = it }, currency, required = false)

        SectionLabel("Deadline")
        SwitchRow("Reach it by a date", "Budgit works out how much to save per month.", hasDeadline) { hasDeadline = it }
        AnimatedVisibility(hasDeadline, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                MonthStepper(deadline) { deadline = it }
                if (needed != null && needed > 0) {
                    Row(
                        Modifier
                            .padding(top = 10.dp)
                            .fillMaxWidth()
                            .clip(FieldShape)
                            .background(SunnySoft)
                            .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Save ${formatMoney(needed, currency)} a month",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { monthly = centsToInput(needed) }) { Text("Use it", color = Coral) }
                    }
                }
            }
        }

        SectionLabel("Monthly plan")
        MoneyField("Monthly contribution", monthly, { monthly = it }, currency, required = false)
        SwitchRow("Add automatically each month", "On the 1st, the monthly amount is added to the saved amount.", auto) { auto = it }

        SectionLabel("Icon")
        IconPicker(icon, Color(color)) { icon = it }
        SectionLabel("Color")
        ColorPicker(color) { color = it }

        Spacer(Modifier.size(24.dp))
        EditorButtons(
            valid = valid,
            onDelete = onDelete,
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
                        deadline = if (hasDeadline) deadline.toString() else null,
                    )
                )
            },
        )
    }
}

@Composable
private fun EditorButtons(valid: Boolean, onDelete: (() -> Unit)?, onSave: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onDelete != null) {
            TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        }
        CoralButton("Save", onSave, Modifier.weight(1f), enabled = valid)
    }
}

/** First-start helper: pick typical Swiss costs and adjust the amounts. */
@Composable
fun TemplatesSheet(
    currency: String,
    existingNames: Set<String>,
    onAdd: (List<Pair<Template, Long>>) -> Unit,
    onDismiss: () -> Unit,
) {
    val checked = remember { mutableStateListOf<Boolean>().apply { addAll(SwissTemplates.map { false }) } }
    val amounts = remember { mutableStateListOf<String>().apply { addAll(SwissTemplates.map { centsToInput(it.amountCents) }) } }
    val chosen = SwissTemplates.indices.filter { checked[it] }.mapNotNull { i ->
        parseCents(amounts[i])?.takeIf { it > 0 }?.let { SwissTemplates[i] to it }
    }

    EditorSheet(onDismiss) {
        Text("Quick start", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Typical Swiss costs. Tick what applies to you and adjust the amounts — yearly bills are spread over the months.",
            style = MaterialTheme.typography.bodyMedium,
            color = InkSoft,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
        SwissTemplates.forEachIndexed { i, t ->
            val already = t.name.lowercase() in existingNames
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(FieldShape)
                    .clickable { checked[i] = !checked[i] }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = checked[i],
                    onCheckedChange = { checked[i] = it },
                    colors = CheckboxDefaults.colors(checkedColor = Coral, uncheckedColor = Line),
                )
                IconTile(iconFor(t.icon), Color(t.color), size = 36.dp, iconSize = 20.dp, corner = 11.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (already) "${t.hint} · already added" else t.hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = amounts[i],
                    onValueChange = { amounts[i] = it; checked[i] = true },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors(),
                    isError = amounts[i].isNotBlank() && parseCents(amounts[i]) == null,
                    suffix = { Text("/${t.frequency.perLabel.take(2)}") },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.width(124.dp),
                )
            }
        }
        Spacer(Modifier.size(16.dp))
        CoralButton(
            if (chosen.isEmpty()) "Tick what you pay" else "Add ${chosen.size} budget${if (chosen.size == 1) "" else "s"}",
            onClick = { onAdd(chosen) },
            enabled = chosen.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        )
        if (currency.isNotBlank() && currency != "CHF") {
            Text(
                "Amounts are typical CHF values.",
                style = MaterialTheme.typography.labelSmall,
                color = InkSoft,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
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
        containerColor = Color.White,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title) },
        text = { MoneyField("Amount", text, { text = it }, currency) },
        confirmButton = { TextButton(onClick = { onConfirm(cents!!) }, enabled = cents != null) { Text("Save", color = Coral) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = InkSoft) } },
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
        containerColor = Color.White,
        shape = RoundedCornerShape(28.dp),
        title = { Text(goal.name) },
        text = {
            Column {
                Row(Modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Saved so far ", style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                    PriceTag(formatMoney(goal.savedCents, currency))
                }
                MoneyField("Amount", text, { text = it }, currency)
            }
        },
        confirmButton = {
            CoralButton("Add", { onConfirm(cents!!) }, enabled = ok)
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onConfirm(-cents!!) }, enabled = ok) { Text("Withdraw", color = Coral) }
                TextButton(onClick = onDismiss) { Text("Cancel", color = InkSoft) }
            }
        },
    )
}

@Composable
fun CurrencyDialog(current: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Currency") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(5) },
                label = { Text("Shown before amounts, e.g. CHF, EUR") },
                singleLine = true,
                shape = FieldShape,
                colors = fieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text) }) { Text("Save", color = Coral) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = InkSoft) } },
    )
}
