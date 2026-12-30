package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AccountBucket
import com.example.model.QuickSource
import com.example.model.SavingsGoal
import com.example.model.TransactionItem
import com.example.model.TransactionType
import com.example.model.resolveCardAccount
import com.example.ui.MainUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PaceChartCard
import com.example.ui.components.TakaCard
import com.example.ui.components.accountIcon
import com.example.ui.components.accountTint
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.TakaBkash
import com.example.ui.theme.TakaBkashSoft
import com.example.ui.theme.TakaCardBlue
import com.example.ui.theme.TakaCardSoft
import com.example.ui.theme.TakaEmerald
import com.example.ui.theme.TakaEmeraldSoft
import com.example.util.formatBDT
import com.example.util.formatDisplayDate
import com.example.util.formatShortTime
import kotlin.math.abs

@Composable
fun HomeScreen(
    state: MainUiState,
    hasThemeBg: Boolean,
    onOpenQuickExpense: (QuickSource) -> Unit,
    onOpenTopUpAccount: (AccountBucket) -> Unit,
    onOpenTopUpGoal: (SavingsGoal) -> Unit,
    onOpenTransfer: () -> Unit,
    onDeleteTransaction: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val cardTarget = remember(state.accounts, state.settings.cardLinkedToAccountId) {
        resolveCardAccount(state.accounts, state.settings.cardLinkedToAccountId)
    }
    var pendingDeleteTx by remember { mutableStateOf<TransactionItem?>(null) }

    val dailyRemaining = state.effectiveDailyBudget - state.todaySpent
    val isOverDaily = dailyRemaining < -0.004
    val dailyRatio = if (state.effectiveDailyBudget > 0.0) {
        (state.todaySpent / state.effectiveDailyBudget).toFloat().coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Hero Balance & Daily Cap M3 ElevatedCard
        item(key = "hero_balances") {
            TakaCard(hasThemeBg = hasThemeBg, padding = 18.dp, cornerRadius = 28.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column {
                        Text(
                            text = "Total Balance",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatBDT(state.totalBalance),
                            style = TabularNumberStyle.copy(
                                fontSize = MaterialTheme.typography.displaySmall.fontSize,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isOverDaily) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = if (isOverDaily) "−${formatBDT(abs(dailyRemaining))} over" else "${formatBDT(dailyRemaining)} left",
                            style = TabularNumberStyle.copy(
                                fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isOverDaily) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LinearProgressIndicator(
                    progress = { dailyRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape),
                    color = if (isOverDaily) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Spent today: ${formatBDT(state.todaySpent)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${if (state.settings.autoDailyBudget) "Auto" else "Manual"} cap: ${formatBDT(state.effectiveDailyBudget)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.accounts, key = { it.id }) { acc ->
                        val (fg, bg) = accountTint(acc.kind)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.width(164.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(bg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = accountIcon(acc.kind),
                                        contentDescription = acc.name,
                                        tint = fg,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = formatBDT(acc.balance),
                                        style = TabularNumberStyle.copy(
                                            fontSize = MaterialTheme.typography.titleSmall.fontSize,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = { onOpenTopUpAccount(acc) },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    modifier = Modifier.testTag("topup_account_${acc.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add money to ${acc.name}",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Material 3 Quick Expense Action Tiles + Internal Transfer
        item(key = "quick_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickExpenseTile(
                        title = "Cash",
                        subtitle = "Log spend",
                        icon = Icons.Rounded.Payments,
                        accent = TakaEmerald,
                        container = TakaEmeraldSoft,
                        onClick = { onOpenQuickExpense(QuickSource.CASH) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_expense_cash"),
                    )
                    QuickExpenseTile(
                        title = "bKash",
                        subtitle = "Log spend",
                        icon = Icons.Rounded.PhoneAndroid,
                        accent = TakaBkash,
                        container = TakaBkashSoft,
                        onClick = { onOpenQuickExpense(QuickSource.BKASH) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_expense_bkash"),
                    )
                    QuickExpenseTile(
                        title = "Card",
                        subtitle = cardTarget?.name ?: "Bank",
                        icon = Icons.Rounded.CreditCard,
                        accent = TakaCardBlue,
                        container = TakaCardSoft,
                        onClick = { onOpenQuickExpense(QuickSource.CARD) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_expense_card"),
                    )
                }

                FilledTonalButton(
                    onClick = onOpenTransfer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_transfer_button"),
                    shape = CircleShape,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Internal Transfer Between Accounts",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        // 3. M3 Savings & Spending Pace Chart
        item(key = "pace_chart") {
            PaceChartCard(
                analysis = state.paceAnalysis,
                monthlyBudget = state.settings.monthlyBudget,
                monthlySavingsTarget = state.settings.monthlySavingsTarget,
                hasThemeBg = hasThemeBg,
            )
        }

        // 4. Savings Goals
        if (state.goals.isNotEmpty()) {
            item(key = "savings_goals") {
                TakaCard(hasThemeBg = hasThemeBg) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Savings Goals",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.goals.forEach { goal ->
                            val pct = if (goal.targetAmount > 0.0) {
                                (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
                            } else 0f
                            val reached = goal.savedAmount >= goal.targetAmount && goal.targetAmount > 0.0
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = goal.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${(pct * 100).toInt()}%",
                                                style = TabularNumberStyle.copy(
                                                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { pct },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(CircleShape),
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            strokeCap = StrokeCap.Round,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${formatBDT(goal.savedAmount)} of ${formatBDT(goal.targetAmount)}",
                                            style = TabularNumberStyle.copy(
                                                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    FilledTonalIconButton(
                                        onClick = { onOpenTopUpGoal(goal) },
                                        modifier = Modifier.testTag("deposit_goal_${goal.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Add deposit to ${goal.name}",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Recent Activity with authentic Material 3 ListItem + HorizontalDivider
        item(key = "recent_activity") {
            TakaCard(hasThemeBg = hasThemeBg, padding = 0.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Recent Activity",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "${state.transactions.size} total",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                val recent = state.transactions.take(15)
                if (recent.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No transactions yet", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Tap Cash, bKash, or Card above to log your first expense.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    recent.forEachIndexed { idx, tx ->
                        val fromName = accountMap[tx.accountId]?.name ?: "Removed Account"
                        val toName = tx.toAccountId?.let { accountMap[it]?.name ?: "Removed Account" }
                        TransactionListItem(
                            tx = tx,
                            fromName = fromName,
                            toName = toName,
                            onDeleteClick = { pendingDeleteTx = tx },
                        )
                        if (idx < recent.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }

    pendingDeleteTx?.let { tx ->
        ConfirmActionDialog(
            title = "Delete entry?",
            message = "Deleting this ${tx.type.key} of ${formatBDT(tx.amount)} will automatically restore the linked account balance.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                onDeleteTransaction(tx.id)
                pendingDeleteTx = null
            },
            onDismiss = { pendingDeleteTx = null },
        )
    }
}

@Composable
private fun QuickExpenseTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        onClick = onClick,
        modifier = modifier.height(100.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = container,
            contentColor = accent,
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TransactionListItem(
    tx: TransactionItem,
    fromName: String,
    toName: String?,
    onDeleteClick: () -> Unit,
) {
    val (icon, tint, bg, amountPrefix, amountColor) = when (tx.type) {
        TransactionType.EXPENSE -> RowStyle(
            Icons.Rounded.ArrowUpward,
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.errorContainer,
            "−",
            MaterialTheme.colorScheme.error,
        )
        TransactionType.INCOME -> RowStyle(
            Icons.Rounded.ArrowDownward,
            MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.primaryContainer,
            "+",
            MaterialTheme.colorScheme.primary,
        )
        TransactionType.TRANSFER -> RowStyle(
            Icons.AutoMirrored.Rounded.ArrowForward,
            MaterialTheme.colorScheme.onSecondaryContainer,
            MaterialTheme.colorScheme.secondaryContainer,
            "",
            MaterialTheme.colorScheme.secondary,
        )
    }

    val title = tx.note.ifBlank {
        when (tx.type) {
            TransactionType.TRANSFER -> "Transfer"
            TransactionType.INCOME -> "Added Money"
            TransactionType.EXPENSE -> tx.category
        }
    }
    val accountLabel = when {
        tx.type == TransactionType.TRANSFER -> "$fromName → ${toName ?: "Account"}"
        !tx.viaLabel.isNullOrBlank() -> "${tx.viaLabel} ($fromName)"
        else -> fromName
    }
    val timeLabel = formatShortTime(tx.createdAtIso)
    val subMeta = listOfNotNull(
        accountLabel,
        tx.category.takeIf { tx.note.isNotBlank() && tx.type == TransactionType.EXPENSE },
        formatDisplayDate(tx.dateKey) + if (timeLabel.isNotBlank()) " · $timeLabel" else "",
    ).joinToString(" • ")

    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tx.type.key,
                    tint = tint,
                    modifier = Modifier.size(19.dp),
                )
            }
        },
        headlineContent = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = subMeta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$amountPrefix${formatBDT(tx.amount)}",
                    style = TabularNumberStyle.copy(
                        fontSize = MaterialTheme.typography.titleSmall.fontSize,
                        fontWeight = FontWeight.SemiBold,
                        color = amountColor,
                    ),
                    maxLines = 1,
                )
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_tx_${tx.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete entry",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
    )
}

private data class RowStyle(
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val prefix: String,
    val amountColor: Color,
)
