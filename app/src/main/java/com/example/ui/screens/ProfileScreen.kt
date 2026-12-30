package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import coil.compose.AsyncImage
import java.io.File
import com.example.model.AccountBucket
import com.example.model.AccountKind
import com.example.model.ColorSource
import com.example.model.SavingsGoal
import com.example.model.hasDedicatedCardAccount
import com.example.ui.MainUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.TakaCard
import com.example.ui.components.TriSwatchBubble
import com.example.ui.components.accountIcon
import com.example.ui.components.accountTint
import com.example.ui.theme.M3PrimaryLight
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.colorSourceLabel
import com.example.ui.theme.readSystemWallpaperSeedArgb
import com.example.ui.theme.resolveSeedArgbForSource
import com.example.util.formatBDT
import com.example.util.formatPlainAmountInput
import com.example.util.getLocalDateKey
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: MainUiState,
    hasThemeBg: Boolean,
    onUpdateBudgets: (monthlyBudget: Double, savingsTarget: Double, autoDaily: Boolean, manualDaily: Double) -> Unit,
    onUpdateCardLink: (String) -> Unit,
    onUpdateAccountBalance: (accountId: String, balance: Double) -> Unit,
    onAddCustomAccount: (name: String, balance: Double, kind: AccountKind) -> Unit,
    onRenameAccount: (accountId: String, name: String) -> Unit,
    onCountTransactionsForAccount: suspend (String) -> Int,
    onDeleteCustomAccount: (String) -> Unit,
    onAddGoal: (name: String, target: Double, saved: Double) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onOpenTopUpGoal: (SavingsGoal) -> Unit,
    onOpenThemePicker: () -> Unit,
    onUpdatePhotoOpacity: (Float) -> Unit,
    onUpdatePhotoBlur: (Float) -> Unit,
    onUpdateAudioVolume: (Float) -> Unit,
    onToggleSfx: () -> Unit,
    onSavePhoto: (Uri) -> Unit,
    onRemovePhoto: () -> Unit,
    onSaveAudio: (Uri) -> Unit,
    onRemoveAudio: () -> Unit,
    onToggleAudioPlay: () -> Unit,
    onExportBackupToUri: (Uri) -> Unit,
    onImportBackupFromUri: (Uri) -> Unit,
    onOpenDriveBackup: () -> Unit,
    onLoadSampleData: () -> Unit,
    onResetAllData: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val s = state.settings

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) onSavePhoto(uri) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onSaveAudio(uri) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) onExportBackupToUri(uri) }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onImportBackupFromUri(uri) }

    var budgetStr by remember { mutableStateOf(formatPlainAmountInput(s.monthlyBudget)) }
    var savingsStr by remember { mutableStateOf(formatPlainAmountInput(s.monthlySavingsTarget)) }
    var manualDailyStr by remember { mutableStateOf(formatPlainAmountInput(s.manualDailyBudget)) }

    LaunchedEffect(s.monthlyBudget, s.monthlySavingsTarget, s.manualDailyBudget) {
        budgetStr = formatPlainAmountInput(s.monthlyBudget)
        savingsStr = formatPlainAmountInput(s.monthlySavingsTarget)
        manualDailyStr = formatPlainAmountInput(s.manualDailyBudget)
    }

    var newAccName by remember { mutableStateOf("") }
    var newAccBalance by remember { mutableStateOf("") }
    var newAccKind by remember { mutableStateOf(AccountKind.CUSTOM) }

    var newGoalName by remember { mutableStateOf("") }
    var newGoalTarget by remember { mutableStateOf("") }
    var newGoalSaved by remember { mutableStateOf("") }

    var editingBalanceAcc by remember { mutableStateOf<AccountBucket?>(null) }
    var renamingAcc by remember { mutableStateOf<AccountBucket?>(null) }
    var deletingAccInfo by remember { mutableStateOf<Pair<AccountBucket, Int>?>(null) }
    var deletingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var showSampleConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "profile_header") {
            Column {
                Text("Profile & Setup", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "All changes save automatically to private device storage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 1. Budgets & Savings Target
        item(key = "budgets") {
            TakaCard(hasThemeBg = hasThemeBg) {
                Text("Budgets & Savings Target", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = budgetStr,
                        onValueChange = { budgetStr = it },
                        label = { Text("Monthly Budget") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    OutlinedTextField(
                        value = savingsStr,
                        onValueChange = { savingsStr = it },
                        label = { Text("Savings Target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Auto daily budget", style = MaterialTheme.typography.titleSmall) },
                    supportingContent = {
                        Text(
                            if (s.autoDailyBudget) "Calculated live: ${formatBDT(state.effectiveDailyBudget)} / day"
                            else "Using custom daily spend limit",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = s.autoDailyBudget,
                            onCheckedChange = { checked ->
                                onUpdateBudgets(
                                    budgetStr.toDoubleOrNull() ?: s.monthlyBudget,
                                    savingsStr.toDoubleOrNull() ?: s.monthlySavingsTarget,
                                    checked,
                                    manualDailyStr.toDoubleOrNull() ?: state.effectiveDailyBudget,
                                )
                            },
                            modifier = Modifier.testTag("auto_daily_budget_switch"),
                        )
                    },
                )

                if (!s.autoDailyBudget) {
                    OutlinedTextField(
                        value = manualDailyStr,
                        onValueChange = { manualDailyStr = it },
                        label = { Text("Manual daily limit (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Button(
                    onClick = {
                        onUpdateBudgets(
                            (budgetStr.toDoubleOrNull() ?: s.monthlyBudget).coerceAtLeast(0.0),
                            (savingsStr.toDoubleOrNull() ?: s.monthlySavingsTarget).coerceAtLeast(0.0),
                            s.autoDailyBudget,
                            (manualDailyStr.toDoubleOrNull() ?: state.effectiveDailyBudget).coerceAtLeast(0.0),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_budgets_button"),
                    shape = CircleShape,
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Budget Settings")
                }

                if (!hasDedicatedCardAccount(state.accounts) && state.accounts.size > 1) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Quick \"Card\" button deducts from:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.accounts, key = { it.id }) { acc ->
                            FilterChip(
                                selected = acc.id == s.cardLinkedToAccountId,
                                onClick = { onUpdateCardLink(acc.id) },
                                label = { Text(acc.name) },
                            )
                        }
                    }
                }
            }
        }

        // 2. Core Balances
        item(key = "core_balances") {
            TakaCard(hasThemeBg = hasThemeBg, padding = 0.dp) {
                Text(
                    "Core Balances",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 18.dp, top = 16.dp, bottom = 6.dp),
                )
                val coreAccounts = state.accounts.filter { it.isCore }
                coreAccounts.forEachIndexed { idx, acc ->
                    AccountManageListItem(
                        account = acc,
                        onEditBalance = { editingBalanceAcc = acc },
                        onRename = null,
                        onDelete = null,
                    )
                    if (idx < coreAccounts.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // 3. Custom Accounts
        item(key = "custom_accounts") {
            val customAccounts = state.accounts.filter { !it.isCore }
            TakaCard(hasThemeBg = hasThemeBg) {
                Text("Custom Balance Categories", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Add Nagad, Rocket, Savings Card, or extra wallets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (customAccounts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    customAccounts.forEachIndexed { idx, acc ->
                        AccountManageListItem(
                            account = acc,
                            onEditBalance = { editingBalanceAcc = acc },
                            onRename = { renamingAcc = acc },
                            onDelete = {
                                scope.launch {
                                    val count = onCountTransactionsForAccount(acc.id)
                                    deletingAccInfo = acc to count
                                }
                            },
                        )
                        if (idx < customAccounts.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newAccName,
                        onValueChange = { newAccName = it },
                        label = { Text("Account name") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    OutlinedTextField(
                        value = newAccBalance,
                        onValueChange = { newAccBalance = it },
                        label = { Text("Balance (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(listOf(AccountKind.CUSTOM, AccountKind.CARD, AccountKind.BKASH, AccountKind.BANK)) { k ->
                            FilterChip(
                                selected = newAccKind == k,
                                onClick = { newAccKind = k },
                                label = { Text(if (k == AccountKind.CUSTOM) "Wallet" else k.label) },
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = {
                            if (newAccName.isNotBlank()) {
                                onAddCustomAccount(
                                    newAccName.trim(),
                                    newAccBalance.toDoubleOrNull() ?: 0.0,
                                    newAccKind,
                                )
                                newAccName = ""
                                newAccBalance = ""
                            }
                        },
                        enabled = newAccName.isNotBlank(),
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_custom_account_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }

        // 4. Special Purpose Savings Goals
        item(key = "goals_manage") {
            TakaCard(hasThemeBg = hasThemeBg) {
                Text("Special Purpose Savings Goals", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))

                if (state.goals.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.goals.forEach { goal ->
                            val pct = if (goal.targetAmount > 0.0) {
                                (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
                            } else 0f
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(goal.name, style = MaterialTheme.typography.titleSmall)
                                        Spacer(modifier = Modifier.height(5.dp))
                                        LinearProgressIndicator(
                                            progress = { pct },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(CircleShape),
                                            strokeCap = StrokeCap.Round,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "${formatBDT(goal.savedAmount)} / ${formatBDT(goal.targetAmount)}",
                                            style = TabularNumberStyle.copy(
                                                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                        )
                                    }
                                    FilledTonalIconButton(onClick = { onOpenTopUpGoal(goal) }) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Deposit to ${goal.name}")
                                    }
                                    IconButton(onClick = { deletingGoal = goal }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${goal.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = newGoalName,
                    onValueChange = { newGoalName = it },
                    label = { Text("Goal name (e.g. Emergency Fund)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newGoalTarget,
                        onValueChange = { newGoalTarget = it },
                        label = { Text("Target (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    OutlinedTextField(
                        value = newGoalSaved,
                        onValueChange = { newGoalSaved = it },
                        label = { Text("Already saved") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = {
                        val target = newGoalTarget.toDoubleOrNull() ?: 0.0
                        if (newGoalName.isNotBlank() && target > 0.0) {
                            onAddGoal(
                                newGoalName.trim(),
                                target,
                                newGoalSaved.toDoubleOrNull() ?: 0.0,
                            )
                            newGoalName = ""
                            newGoalTarget = ""
                            newGoalSaved = ""
                        }
                    },
                    enabled = newGoalName.isNotBlank() && (newGoalTarget.toDoubleOrNull() ?: 0.0) > 0.0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                ) {
                    Text("Create Savings Goal")
                }
            }
        }

        // 5. Material 3 Appearance, Theme Media & Audio
        item(key = "theme_media") {
            TakaCard(hasThemeBg = hasThemeBg) {
                Text("Appearance, Theme & Music", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))

                val ctx = LocalContext.current
                val activeSeed = when (s.theme.colorSource) {
                    ColorSource.SystemWallpaper -> readSystemWallpaperSeedArgb(ctx) ?: M3PrimaryLight.toArgb()
                    else -> resolveSeedArgbForSource(s.theme.colorSource)
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenThemePicker)
                        .testTag("profile_open_theme_picker"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TriSwatchBubble(seedArgb = activeSeed, selected = false, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Theme & Colours",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "${colorSourceLabel(s.theme.colorSource)} · ${s.theme.brightnessMode.label} · ${s.theme.textScale.label} text",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Customize theme and colors",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 1. Custom Background Photo / Theme Upload
                val photoPreviewFile = s.theme.photoPath?.let { File(it) }?.takeIf { it.exists() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (photoPreviewFile != null) {
                        AsyncImage(
                            model = photoPreviewFile,
                            contentDescription = "Selected background photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Background Photo", style = MaterialTheme.typography.titleSmall)
                        Text(
                            s.theme.photoName ?: "Upload your preferred theme image",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pick_bg_photo_button"),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (s.theme.photoPath != null) "Change" else "Upload")
                        }
                        if (s.theme.photoPath != null) {
                            IconButton(onClick = onRemovePhoto) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove background photo", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                if (s.theme.photoPath != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Photo Opacity (${(s.theme.photoOpacity * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = s.theme.photoOpacity,
                        onValueChange = onUpdatePhotoOpacity,
                        valueRange = 0.05f..0.65f,
                    )
                    Text("Background Blur (${s.theme.photoBlurDp.toInt()} dp)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = s.theme.photoBlurDp,
                        onValueChange = onUpdatePhotoBlur,
                        valueRange = 0f..20f,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                // 2. Background Music (Loop) Upload
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (state.audioPlaying) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AudioFile,
                            contentDescription = null,
                            tint = if (state.audioPlaying) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Background Music (Loop)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            s.theme.audioName ?: "Upload MP3, M4A, or WAV track",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pick_bg_audio_button"),
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (s.theme.audioPath != null) "Change" else "Upload")
                        }
                        if (s.theme.audioPath != null) {
                            IconButton(onClick = onRemoveAudio) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove background music", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                if (s.theme.audioPath != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onToggleAudioPlay,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("toggle_bg_audio_play_button"),
                        ) {
                            Icon(
                                imageVector = if (state.audioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.audioPlaying) "Pause background music" else "Play background music",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (state.audioPlaying) "Pause" else "Play")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Music Volume (${(s.theme.audioVolume * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = s.theme.audioVolume,
                                onValueChange = onUpdateAudioVolume,
                                valueRange = 0f..1f,
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Tactile Sound Effects", style = MaterialTheme.typography.titleSmall) },
                    supportingContent = { Text("Synthesized chimes for taps, expenses & goals", style = MaterialTheme.typography.bodySmall) },
                    trailingContent = {
                        Switch(
                            checked = s.theme.soundEffectsEnabled,
                            onCheckedChange = { onToggleSfx() },
                            modifier = Modifier.testTag("sfx_toggle_switch"),
                        )
                    },
                )
            }
        }

        // 6. Device Storage & Backup
        item(key = "storage_backup") {
            TakaCard(hasThemeBg = hasThemeBg) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("Device Storage & Backup", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Offline Room + DataStore usage: ${state.storageUsageMB} MB · ${state.transactions.size} transactions · ${state.loans.size} loans",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Google Drive Daily Backup Entry Card
                val drive = state.googleDrive
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (drive.isSignedIn) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        1.dp,
                        if (drive.isSignedIn) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenDriveBackup)
                        .testTag("profile_google_drive_backup_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (drive.isSignedIn) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.secondaryContainer
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (drive.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                tint = if (drive.isSignedIn) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Drive Daily Backup",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (drive.isSignedIn) {
                                    "${drive.email ?: "Connected"} · ${if (drive.dailyBackupEnabled) "Daily on" else "Paused"}"
                                } else {
                                    "Sign in with Google to auto-backup daily"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Manage Google Drive backup",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { exportBackupLauncher.launch("takatrack-backup-${getLocalDateKey()}.json") },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_backup_button"),
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_backup_button"),
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import JSON")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showSampleConfirm = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Rounded.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sample Data")
                    }
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reset_data_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset All")
                    }
                }
            }
        }
    }

    editingBalanceAcc?.let { acc ->
        var valStr by remember(acc) { mutableStateOf(formatPlainAmountInput(acc.balance)) }
        AlertDialog(
            onDismissRequest = { editingBalanceAcc = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Update ${acc.name} Balance") },
            text = {
                OutlinedTextField(
                    value = valStr,
                    onValueChange = { valStr = it },
                    label = { Text("Balance (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateAccountBalance(acc.id, valStr.toDoubleOrNull() ?: 0.0)
                    editingBalanceAcc = null
                }) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { editingBalanceAcc = null }) { Text("Cancel") }
            },
        )
    }

    renamingAcc?.let { acc ->
        var nameStr by remember(acc) { mutableStateOf(acc.name) }
        AlertDialog(
            onDismissRequest = { renamingAcc = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Rename Account") },
            text = {
                OutlinedTextField(
                    value = nameStr,
                    onValueChange = { nameStr = it },
                    label = { Text("Account name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameStr.isNotBlank()) onRenameAccount(acc.id, nameStr.trim())
                        renamingAcc = null
                    },
                    enabled = nameStr.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingAcc = null }) { Text("Cancel") }
            },
        )
    }

    deletingAccInfo?.let { (acc, linkedCount) ->
        val warningExtra = if (linkedCount > 0) {
            " $linkedCount transaction(s) reference this account and will display as \"Removed Account\"."
        } else ""
        ConfirmActionDialog(
            title = "Delete ${acc.name}?",
            message = "This removes the custom bucket.${warningExtra}",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                onDeleteCustomAccount(acc.id)
                deletingAccInfo = null
            },
            onDismiss = { deletingAccInfo = null },
        )
    }

    deletingGoal?.let { goal ->
        ConfirmActionDialog(
            title = "Delete ${goal.name}?",
            message = "This removes the savings goal tracker without changing your account balances.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                onDeleteGoal(goal.id)
                deletingGoal = null
            },
            onDismiss = { deletingGoal = null },
        )
    }

    if (showSampleConfirm) {
        ConfirmActionDialog(
            title = "Load sample data?",
            message = "This replaces your current local data with realistic BDT sample transactions, loans, and goals.",
            confirmLabel = "Load Sample",
            onConfirm = {
                onLoadSampleData()
                showSampleConfirm = false
            },
            onDismiss = { showSampleConfirm = false },
        )
    }

    if (showResetConfirm) {
        ConfirmActionDialog(
            title = "Reset all local data?",
            message = "This permanently clears all balances, transactions, loans, goals, and saved theme media from this device.",
            confirmLabel = "Reset Everything",
            destructive = true,
            onConfirm = {
                onResetAllData()
                showResetConfirm = false
            },
            onDismiss = { showResetConfirm = false },
        )
    }
}

@Composable
private fun AccountManageListItem(
    account: AccountBucket,
    onEditBalance: () -> Unit,
    onRename: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val (fg, bg) = accountTint(account.kind)
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(accountIcon(account.kind), contentDescription = account.name, tint = fg, modifier = Modifier.size(19.dp))
            }
        },
        headlineContent = {
            Text(account.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = {
            Text(
                formatBDT(account.balance),
                style = TabularNumberStyle.copy(
                    fontSize = MaterialTheme.typography.bodySmall.fontSize,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onEditBalance) {
                    Text("Edit")
                }
                if (onRename != null) {
                    IconButton(onClick = onRename) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Rename ${account.name}", modifier = Modifier.size(18.dp))
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${account.name}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        },
    )
}
