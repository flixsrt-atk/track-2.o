package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.model.NavTab
import com.example.ui.TakaTrackViewModel
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.KeypadExpenseSheet
import com.example.ui.components.LaunchSplashScreen
import com.example.ui.components.OnboardingDialog
import com.example.ui.components.RightMenuDrawerSheet
import com.example.ui.components.TakaTrackLogo
import com.example.ui.components.ThemePickerDialog
import com.example.ui.components.TopUpSheet
import com.example.ui.components.TransferSheet
import com.example.ui.screens.GoogleDriveBackupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoansScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.TakaEmeraldBright
import com.example.ui.theme.TakaTrackTheme
import com.example.ui.theme.resolveUseDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TakaTrackViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            val darkTheme = resolveUseDarkTheme(state.settings.theme.brightnessMode)

            TakaTrackTheme(
                darkTheme = darkTheme,
                colorSource = state.settings.theme.colorSource,
                textScale = state.settings.theme.textScale,
            ) {
                TakaTrackAppShell(
                    state = state,
                    darkTheme = darkTheme,
                    viewModel = viewModel,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TakaTrackAppShell(
    state: com.example.ui.MainUiState,
    darkTheme: Boolean,
    viewModel: TakaTrackViewModel,
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showThemePicker by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var splashDone by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(1650L)
        splashDone = true
    }

    val photoPath = state.settings.theme.photoPath
    val photoFile = photoPath?.let { File(it) }?.takeIf { it.exists() }
    val hasThemeBg = photoFile != null

    // Flip layout direction around ModalNavigationDrawer so the drawer slides from the RIGHT edge,
    // then restore LTR inside both the drawer sheet and main app content.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = state.hydrated && splashDone,
            drawerContent = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    RightMenuDrawerSheet(
                        state = state,
                        onCloseDrawer = { scope.launch { drawerState.close() } },
                        onOpenThemePicker = { showThemePicker = true },
                        onUpdateBrightnessMode = viewModel::updateBrightnessMode,
                        onToggleSfx = viewModel::toggleSfx,
                        onOpenDriveBackup = viewModel::openGoogleDriveBackupScreen,
                        onOpenProfileSettings = { viewModel.selectTab(NavTab.PROFILE) },
                        onRequestDeleteAccount = { showDeleteAccountConfirm = true },
                    )
                }
            },
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    if (photoFile != null) {
                        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && state.settings.theme.photoBlurDp > 0f) {
                            Modifier.blur(state.settings.theme.photoBlurDp.dp)
                        } else {
                            Modifier
                        }
                        AsyncImage(
                            model = photoFile,
                            contentDescription = "Custom background theme image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(state.settings.theme.photoOpacity)
                                .then(blurModifier),
                        )
                    }

                    if (!state.hydrated) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val useRail = maxWidth >= 600.dp

                            Row(modifier = Modifier.fillMaxSize()) {
                                if (useRail) {
                                    NavigationRail(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .windowInsetsPadding(WindowInsets.statusBars),
                                        containerColor = if (hasThemeBg) {
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        header = {
                                            TakaTrackLogo(
                                                size = 38.dp,
                                                contentDescription = "Shafin's Expense Tracker",
                                                modifier = Modifier.padding(vertical = 12.dp),
                                            )
                                        },
                                    ) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        NavTab.entries.forEach { tab ->
                                            val selected = state.activeTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = navIcon(tab, selected),
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }

                                Scaffold(
                                    modifier = Modifier.weight(1f),
                                    containerColor = Color.Transparent,
                                    topBar = {
                                        TopAppBar(
                                            colors = TopAppBarDefaults.topAppBarColors(
                                                containerColor = if (hasThemeBg) {
                                                    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f)
                                                } else {
                                                    MaterialTheme.colorScheme.surface
                                                },
                                            ),
                                            title = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (!useRail) {
                                                        TakaTrackLogo(
                                                            size = 34.dp,
                                                            contentDescription = null,
                                                        )
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                    }
                                                    Column {
                                                        Text(
                                                            text = "Shafin's Expense Tracker",
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = "Offline BDT Ledger",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            },
                                            actions = {
                                                FilledTonalIconButton(
                                                    onClick = { scope.launch { drawerState.open() } },
                                                    modifier = Modifier
                                                        .padding(end = 6.dp)
                                                        .testTag("topbar_menu_button"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Menu,
                                                        contentDescription = "Open theme, sound and account menu",
                                                    )
                                                }
                                            },
                                        )
                                    },
                                    bottomBar = {
                                        if (!useRail) {
                                            NavigationBar(
                                                containerColor = if (hasThemeBg) {
                                                    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainer
                                                },
                                            ) {
                                                NavTab.entries.forEach { tab ->
                                                    val selected = state.activeTab == tab
                                                    NavigationBarItem(
                                                        selected = selected,
                                                        onClick = { viewModel.selectTab(tab) },
                                                        icon = {
                                                            Icon(
                                                                imageVector = navIcon(tab, selected),
                                                                contentDescription = tab.label,
                                                            )
                                                        },
                                                        label = { Text(tab.label) },
                                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                                    )
                                                }
                                            }
                                        }
                                    },
                                ) { innerPadding ->
                                    val screenPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = innerPadding.calculateTopPadding() + 12.dp,
                                        bottom = innerPadding.calculateBottomPadding() + 24.dp,
                                    )

                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.TopCenter,
                                    ) {
                                        Crossfade(
                                            targetState = state.activeTab,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .widthIn(max = 720.dp),
                                            label = "tab_crossfade",
                                        ) { tab ->
                                            when (tab) {
                                                NavTab.HOME -> HomeScreen(
                                                    state = state,
                                                    hasThemeBg = hasThemeBg,
                                                    onOpenQuickExpense = viewModel::openKeypad,
                                                    onOpenTopUpAccount = viewModel::openTopUpAccount,
                                                    onOpenTopUpGoal = viewModel::openTopUpGoal,
                                                    onOpenTransfer = viewModel::openTransfer,
                                                    onDeleteTransaction = viewModel::deleteTransaction,
                                                    contentPadding = screenPadding,
                                                )
                                                NavTab.LOANS -> LoansScreen(
                                                    loans = state.loans,
                                                    hasThemeBg = hasThemeBg,
                                                    onAddLoan = viewModel::addLoan,
                                                    onToggleSettled = viewModel::toggleLoanSettled,
                                                    onDeleteLoan = viewModel::deleteLoan,
                                                    contentPadding = screenPadding,
                                                )
                                                NavTab.PROFILE -> ProfileScreen(
                                                    state = state,
                                                    hasThemeBg = hasThemeBg,
                                                    onUpdateBudgets = { budget, target, auto, manual ->
                                                        viewModel.updateBudgetSettings(
                                                            monthlyBudget = budget,
                                                            monthlySavingsTarget = target,
                                                            autoDailyBudget = auto,
                                                            manualDailyBudget = manual,
                                                        )
                                                        viewModel.showToast("Budget settings saved")
                                                    },
                                                    onUpdateCardLink = { id ->
                                                        viewModel.updateBudgetSettings(cardLinkedToAccountId = id)
                                                        viewModel.showToast("Card link updated")
                                                    },
                                                    onUpdateAccountBalance = viewModel::updateAccountBalance,
                                                    onAddCustomAccount = viewModel::addCustomAccount,
                                                    onRenameAccount = viewModel::renameAccount,
                                                    onCountTransactionsForAccount = viewModel::countTransactionsForAccount,
                                                    onDeleteCustomAccount = viewModel::deleteCustomAccount,
                                                    onAddGoal = viewModel::addGoal,
                                                    onDeleteGoal = viewModel::deleteGoal,
                                                    onOpenTopUpGoal = viewModel::openTopUpGoal,
                                                    onOpenThemePicker = { showThemePicker = true },
                                                    onUpdatePhotoOpacity = { viewModel.updateTheme(photoOpacity = it) },
                                                    onUpdatePhotoBlur = { viewModel.updateTheme(photoBlurDp = it) },
                                                    onUpdateAudioVolume = { viewModel.updateTheme(audioVolume = it) },
                                                    onToggleSfx = viewModel::toggleSfx,
                                                    onSavePhoto = viewModel::saveBackgroundPhoto,
                                                    onRemovePhoto = viewModel::removeBackgroundPhoto,
                                                    onSaveAudio = viewModel::saveAmbientAudio,
                                                    onRemoveAudio = viewModel::removeAmbientAudio,
                                                    onToggleAudioPlay = viewModel::toggleAmbientAudio,
                                                    onExportBackupToUri = viewModel::writeBackupToUri,
                                                    onImportBackupFromUri = viewModel::importBackupFromUri,
                                                    onOpenDriveBackup = viewModel::openGoogleDriveBackupScreen,
                                                    onLoadSampleData = viewModel::loadSampleData,
                                                    onResetAllData = viewModel::resetAllData,
                                                    contentPadding = screenPadding,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        state.keypadSource?.let { src ->
                            KeypadExpenseSheet(
                                source = src,
                                accounts = state.accounts,
                                cardLinkedToAccountId = state.settings.cardLinkedToAccountId,
                                onChangeCardLink = { viewModel.updateBudgetSettings(cardLinkedToAccountId = it) },
                                onDismiss = viewModel::closeKeypad,
                                onSubmit = viewModel::submitExpense,
                            )
                        }

                        if (state.topUpAccount != null || state.topUpGoal != null) {
                            TopUpSheet(
                                account = state.topUpAccount,
                                goal = state.topUpGoal,
                                accounts = state.accounts,
                                onDismiss = viewModel::closeTopUp,
                                onSubmitAccountTopUp = viewModel::submitAccountTopUp,
                                onSubmitGoalDeposit = viewModel::submitGoalDeposit,
                            )
                        }

                        if (state.transferOpen) {
                            TransferSheet(
                                accounts = state.accounts,
                                onDismiss = viewModel::closeTransfer,
                                onSubmit = viewModel::submitTransfer,
                            )
                        }

                        if (!state.hasOnboarded && splashDone) {
                            OnboardingDialog(
                                onComplete = viewModel::completeOnboarding,
                                onLoadSample = viewModel::loadSampleData,
                            )
                        }
                    }

                    // Full-screen Google Sign-In & Google Drive Daily Backup page
                    AnimatedVisibility(
                        visible = state.driveBackupScreenOpen,
                        enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(tween(220)),
                        exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut(tween(180)),
                    ) {
                        GoogleDriveBackupScreen(
                            state = state,
                            onBack = viewModel::closeGoogleDriveBackupScreen,
                            onStartSignIn = viewModel::startGoogleSignInAndDriveConnect,
                            onConsentResult = viewModel::onDriveConsentResult,
                            onClearPendingConsent = viewModel::clearPendingDriveConsent,
                            onToggleDailyBackup = viewModel::setDailyDriveBackupEnabled,
                            onBackupNow = viewModel::backupNowToDrive,
                            onCheckRestore = viewModel::checkDriveBackupForRestore,
                            onConfirmRestore = viewModel::confirmRestoreFromDrive,
                            onDismissRestoreDialog = viewModel::dismissDriveRestoreDialog,
                            onSignOut = viewModel::signOutGoogleDrive,
                        )
                    }

                    // Theme & Colours heavy customization dialog
                    if (showThemePicker) {
                        ThemePickerDialog(
                            theme = state.settings.theme,
                            onUpdateBrightnessMode = viewModel::updateBrightnessMode,
                            onUpdateColorSource = viewModel::updateColorSource,
                            onUpdateTextScale = viewModel::updateTextScale,
                            onUpdateMoreExpanded = viewModel::updateMoreColorOptionsExpanded,
                            onExtractSeedFromPhoto = viewModel::extractThemeSeedFromPhoto,
                            onResetToDefault = viewModel::resetThemeToDefault,
                            onDismiss = { showThemePicker = false },
                        )
                    }

                    // Account & local data deletion confirmation dialog (triggered from right hamburger menu)
                    if (showDeleteAccountConfirm) {
                        ConfirmActionDialog(
                            title = "Delete account & all data?",
                            message = "This permanently deletes your local profile, balances, transactions, loans, goals, theme preferences, and saved media from this device. You will be returned to setup.",
                            confirmLabel = "Delete Everything",
                            destructive = true,
                            onConfirm = {
                                viewModel.resetAllData()
                                viewModel.selectTab(NavTab.HOME)
                                showDeleteAccountConfirm = false
                            },
                            onDismiss = { showDeleteAccountConfirm = false },
                        )
                    }

                    // Launch initialization overlay with transparent animated WebP (no background behind logo)
                    AnimatedVisibility(
                        visible = !splashDone || !state.hydrated,
                        enter = fadeIn(tween(100)),
                        exit = fadeOut(tween(380)),
                    ) {
                        LaunchSplashScreen(darkTheme = darkTheme)
                    }

                    AnimatedVisibility(
                        visible = state.toastMessage != null,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 90.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.inverseSurface,
                            shadowElevation = 6.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = TakaEmeraldBright,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = state.toastMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.inverseOnSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun navIcon(tab: NavTab, selected: Boolean) = when (tab) {
    NavTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    NavTab.LOANS -> if (selected) Icons.Rounded.Handshake else Icons.Outlined.Handshake
    NavTab.PROFILE -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
}
