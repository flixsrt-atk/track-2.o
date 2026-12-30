package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LoanDirection
import com.example.model.LoanEntry
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.TakaCard
import com.example.ui.theme.TabularNumberStyle
import com.example.util.SoundEffect
import com.example.util.SoundEngine
import com.example.util.formatBDT
import com.example.util.formatDisplayDate
import com.example.util.getLocalDateKey

private enum class LoanFilter(val label: String) {
    ALL("All"),
    LENT("Lent"),
    BORROWED("Borrowed"),
    SETTLED("Settled"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoansScreen(
    loans: List<LoanEntry>,
    hasThemeBg: Boolean,
    onAddLoan: (personName: String, direction: LoanDirection, amount: Double, dateKey: String, note: String, settled: Boolean) -> Unit,
    onToggleSettled: (LoanEntry) -> Unit,
    onDeleteLoan: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var filter by remember { mutableStateOf(LoanFilter.ALL) }
    var showForm by remember { mutableStateOf(false) }

    var personName by remember { mutableStateOf("") }
    var direction by remember { mutableStateOf(LoanDirection.LENT) }
    var amountStr by remember { mutableStateOf("") }
    var dateKey by remember { mutableStateOf(getLocalDateKey()) }
    var note by remember { mutableStateOf("") }
    var settled by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var pendingDeleteLoan by remember { mutableStateOf<LoanEntry?>(null) }

    val openLent = remember(loans) { loans.filter { !it.settled && it.direction == LoanDirection.LENT } }
    val openBorrowed = remember(loans) { loans.filter { !it.settled && it.direction == LoanDirection.BORROWED } }
    val settledCount = remember(loans) { loans.count { it.settled } }
    val receivable = remember(openLent) { openLent.sumOf { it.amount } }
    val payable = remember(openBorrowed) { openBorrowed.sumOf { it.amount } }
    val net = receivable - payable

    val filteredLoans = remember(loans, filter) {
        when (filter) {
            LoanFilter.ALL -> loans
            LoanFilter.LENT -> loans.filter { it.direction == LoanDirection.LENT && !it.settled }
            LoanFilter.BORROWED -> loans.filter { it.direction == LoanDirection.BORROWED && !it.settled }
            LoanFilter.SETTLED -> loans.filter { it.settled }
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // M3 ElevatedCard Summary Row
        item(key = "loan_summary") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LoanSummaryCard(
                    label = "To Receive",
                    amount = formatBDT(receivable, compact = true),
                    sub = "${openLent.size} open",
                    accent = MaterialTheme.colorScheme.primary,
                    hasThemeBg = hasThemeBg,
                    modifier = Modifier.weight(1f),
                )
                LoanSummaryCard(
                    label = "To Pay",
                    amount = formatBDT(payable, compact = true),
                    sub = "${openBorrowed.size} open",
                    accent = MaterialTheme.colorScheme.error,
                    hasThemeBg = hasThemeBg,
                    modifier = Modifier.weight(1f),
                )
                LoanSummaryCard(
                    label = "Net",
                    amount = formatBDT(net, showSign = true, compact = true),
                    sub = if (net >= 0) "In favor" else "You owe",
                    accent = if (net >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    hasThemeBg = hasThemeBg,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Toolbar: Filter chips + Add button
        item(key = "loan_toolbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val entries = listOf(
                        LoanFilter.ALL to loans.size,
                        LoanFilter.LENT to openLent.size,
                        LoanFilter.BORROWED to openBorrowed.size,
                        LoanFilter.SETTLED to settledCount,
                    )
                    items(entries) { (f, count) ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text("${f.label} ($count)") },
                            modifier = Modifier.testTag("loan_filter_${f.name.lowercase()}"),
                        )
                    }
                }
                FilledTonalButton(
                    onClick = {
                        showForm = !showForm
                        error = null
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("toggle_loan_form_button"),
                ) {
                    Icon(
                        imageVector = if (showForm) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = if (showForm) "Close form" else "Add loan",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showForm) "Close" else "Add")
                }
            }
        }

        // Inline M3 Add Loan Form
        item(key = "loan_form") {
            AnimatedVisibility(visible = showForm) {
                TakaCard(hasThemeBg = hasThemeBg) {
                    Text("New Loan Entry", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf(LoanDirection.LENT to "I Lent", LoanDirection.BORROWED to "I Borrowed").forEachIndexed { idx, (dir, lbl) ->
                            SegmentedButton(
                                selected = direction == dir,
                                onClick = { direction = dir },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                            ) {
                                Text(lbl)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = personName,
                        onValueChange = { personName = it; error = null },
                        label = { Text("Person's name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("loan_person_input"),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it; error = null },
                            label = { Text("Amount (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("loan_amount_input"),
                            shape = RoundedCornerShape(14.dp),
                        )
                        OutlinedTextField(
                            value = dateKey,
                            onValueChange = { dateKey = it },
                            label = { Text("Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Optional note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = settled, onCheckedChange = { settled = it })
                        Text("Already settled", style = MaterialTheme.typography.bodyMedium)
                    }
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { showForm = false; error = null }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val amt = amountStr.toDoubleOrNull() ?: 0.0
                                when {
                                    personName.isBlank() -> {
                                        SoundEngine.play(SoundEffect.ERROR)
                                        error = "Enter the person's name."
                                    }
                                    amt <= 0.0 -> {
                                        SoundEngine.play(SoundEffect.ERROR)
                                        error = "Enter an amount greater than ৳0."
                                    }
                                    else -> {
                                        onAddLoan(personName, direction, amt, dateKey, note, settled)
                                        personName = ""
                                        amountStr = ""
                                        note = ""
                                        settled = false
                                        dateKey = getLocalDateKey()
                                        error = null
                                        showForm = false
                                    }
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("save_loan_button"),
                        ) {
                            Text("Save Entry")
                        }
                    }
                }
            }
        }

        // Loan entries list using M3 ListItem
        if (filteredLoans.isEmpty()) {
            item(key = "loans_empty") {
                TakaCard(hasThemeBg = hasThemeBg) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Handshake,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No entries in ${filter.label}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Track money you lend to friends or borrow from others.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(filteredLoans, key = { it.id }) { loan ->
                val isLent = loan.direction == LoanDirection.LENT
                val accent = if (isLent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                val softBg = if (isLent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer

                TakaCard(hasThemeBg = hasThemeBg, padding = 4.dp, cornerRadius = 20.dp) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onToggleSettled(loan) },
                                    modifier = Modifier.testTag("toggle_loan_settled_${loan.id}"),
                                ) {
                                    Icon(
                                        imageVector = if (loan.settled) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (loan.settled) "Mark as open" else "Mark as settled",
                                        tint = if (loan.settled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(softBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isLent) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                        contentDescription = if (isLent) "Lent" else "Borrowed",
                                        tint = accent,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        },
                        headlineContent = {
                            Text(
                                text = loan.personName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    textDecoration = if (loan.settled) TextDecoration.LineThrough else TextDecoration.None,
                                ),
                                color = if (loan.settled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        supportingContent = {
                            val sub = listOfNotNull(
                                if (isLent) "Lent" else "Borrowed",
                                formatDisplayDate(loan.dateKey),
                                loan.note.takeIf { it.isNotBlank() },
                            ).joinToString(" • ")
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatBDT(loan.amount),
                                        style = TabularNumberStyle.copy(
                                            fontSize = MaterialTheme.typography.titleSmall.fontSize,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (loan.settled) MaterialTheme.colorScheme.onSurfaceVariant else accent,
                                        ),
                                    )
                                    if (loan.settled) {
                                        Text(
                                            text = "Settled",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { pendingDeleteLoan = loan },
                                    modifier = Modifier.testTag("delete_loan_${loan.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete loan entry",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    pendingDeleteLoan?.let { loan ->
        ConfirmActionDialog(
            title = "Remove loan entry?",
            message = "Remove the ${formatBDT(loan.amount)} record with ${loan.personName}?",
            confirmLabel = "Remove",
            destructive = true,
            onConfirm = {
                onDeleteLoan(loan.id)
                pendingDeleteLoan = null
            },
            onDismiss = { pendingDeleteLoan = null },
        )
    }
}

@Composable
private fun LoanSummaryCard(
    label: String,
    amount: String,
    sub: String,
    accent: Color,
    hasThemeBg: Boolean,
    modifier: Modifier = Modifier,
) {
    TakaCard(
        modifier = modifier,
        hasThemeBg = hasThemeBg,
        padding = 14.dp,
        cornerRadius = 20.dp,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = amount,
            style = TabularNumberStyle.copy(
                fontSize = MaterialTheme.typography.titleMedium.fontSize,
                fontWeight = FontWeight.Bold,
                color = accent,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
