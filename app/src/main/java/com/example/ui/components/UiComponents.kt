package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AccountKind
import com.example.ui.theme.TakaBkash
import com.example.ui.theme.TakaBkashSoft
import com.example.ui.theme.TakaCardBlue
import com.example.ui.theme.TakaCardSoft

fun accountIcon(kind: AccountKind): ImageVector = when (kind) {
    AccountKind.BANK -> Icons.Rounded.AccountBalance
    AccountKind.CASH -> Icons.Rounded.Payments
    AccountKind.BKASH -> Icons.Rounded.PhoneAndroid
    AccountKind.CARD -> Icons.Rounded.CreditCard
    AccountKind.CUSTOM -> Icons.Rounded.AccountBalanceWallet
}

@Composable
fun accountTint(kind: AccountKind): Pair<Color, Color> = when (kind) {
    AccountKind.BANK -> TakaCardBlue to TakaCardSoft
    AccountKind.CASH -> MaterialTheme.colorScheme.onPrimaryContainer to MaterialTheme.colorScheme.primaryContainer
    AccountKind.BKASH -> TakaBkash to TakaBkashSoft
    AccountKind.CARD -> MaterialTheme.colorScheme.onSecondaryContainer to MaterialTheme.colorScheme.secondaryContainer
    AccountKind.CUSTOM -> MaterialTheme.colorScheme.onTertiaryContainer to MaterialTheme.colorScheme.tertiaryContainer
}

@Composable
fun TakaCard(
    modifier: Modifier = Modifier,
    hasThemeBg: Boolean = false,
    padding: Dp = 18.dp,
    cornerRadius: Dp = 24.dp,
    containerColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val bg = containerColor ?: if (hasThemeBg) {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.elevatedCardColors(
            containerColor = bg,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = if (hasThemeBg) 0.dp else 1.dp,
        ),
    ) {
        Column(
            modifier = Modifier.padding(padding),
            content = content,
        )
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
