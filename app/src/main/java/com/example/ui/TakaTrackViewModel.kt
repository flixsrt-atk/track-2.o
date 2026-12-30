package com.example.ui

import android.app.Application
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FinanceRepository
import com.example.data.local.SettingsStore
import com.example.data.local.TakaTrackDatabase
import com.example.model.AccountBucket
import com.example.model.AccountKind
import com.example.model.FinanceSettings
import com.example.model.LoanDirection
import com.example.model.LoanEntry
import com.example.model.NavTab
import com.example.model.QuickSource
import android.app.PendingIntent
import com.example.cloud.DailyDriveBackupScheduler
import com.example.cloud.DriveAuthExpiredException
import com.example.cloud.DriveAuthResult
import com.example.cloud.DriveBackupMetadata
import com.example.cloud.GoogleAuthManager
import com.example.cloud.GoogleDriveBackupClient
import com.example.cloud.GoogleUserProfile
import com.example.model.AppTextScale
import com.example.model.ColorSource
import com.example.model.GoogleDriveBackupState
import com.example.model.SavingsGoal
import com.example.model.ThemeBrightnessMode
import com.example.model.TransactionItem
import com.example.model.TransactionType
import com.example.ui.theme.extractSeedFromPhotoUri
import com.example.ui.theme.formatHexRgb
import com.example.util.getCurrentIsoTimestamp
import com.example.util.MediaStorage
import com.example.util.SoundEffect
import com.example.util.SoundEngine
import com.example.util.computeAutoDailyBudget
import com.example.util.formatBDT
import com.example.util.getDaysInCurrentMonth
import com.example.util.getLocalDateKey
import com.example.util.getMonthPrefix
import com.example.util.getTodayDayOfMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.max

data class DailyPacePoint(
    val day: Int,
    val actualDaily: Double?,
    val safeDailyPace: Double,
    val actualCumulative: Double?,
    val safeCumulativePace: Double,
)

data class PaceAnalysis(
    val monthExpenses: Double,
    val spendablePool: Double,
    val safeDailyPace: Double,
    val expectedToDate: Double,
    val varianceToDate: Double,
    val projectedMonthSpend: Double,
    val projectedSavings: Double,
    val isOnTrack: Boolean,
    val isWarning: Boolean,
    val todayDay: Int,
    val daysInMonth: Int,
    val points: List<DailyPacePoint>,
)

data class MainUiState(
    val hydrated: Boolean = false,
    val hasOnboarded: Boolean = false,
    val activeTab: NavTab = NavTab.HOME,
    val accounts: List<AccountBucket> = emptyList(),
    val transactions: List<TransactionItem> = emptyList(),
    val loans: List<LoanEntry> = emptyList(),
    val goals: List<SavingsGoal> = emptyList(),
    val settings: FinanceSettings = FinanceSettings(),
    val effectiveDailyBudget: Double = 900.0,
    val totalBalance: Double = 0.0,
    val todaySpent: Double = 0.0,
    val paceAnalysis: PaceAnalysis = PaceAnalysis(
        0.0, 27000.0, 900.0, 900.0, -900.0, 0.0, 35000.0, true, false, 1, 30, emptyList()
    ),
    val audioPlaying: Boolean = false,
    val storageUsageMB: Double = 0.0,
    val toastMessage: String? = null,
    val keypadSource: QuickSource? = null,
    val topUpAccount: AccountBucket? = null,
    val topUpGoal: SavingsGoal? = null,
    val transferOpen: Boolean = false,
    val googleDrive: GoogleDriveBackupState = GoogleDriveBackupState(),
    val driveBusy: Boolean = false,
    val driveBusyLabel: String? = null,
    val driveBackupScreenOpen: Boolean = false,
    val pendingDriveConsent: PendingIntent? = null,
    val pendingDriveActionAfterConsent: String? = null,
    val availableDriveRestoreMeta: DriveBackupMetadata? = null,
)

private data class LocalTransientState(
    val activeTab: NavTab = NavTab.HOME,
    val audioPlaying: Boolean = false,
    val storageUsageMB: Double = 0.0,
    val toastMessage: String? = null,
    val keypadSource: QuickSource? = null,
    val topUpAccount: AccountBucket? = null,
    val topUpGoal: SavingsGoal? = null,
    val transferOpen: Boolean = false,
    val driveBusy: Boolean = false,
    val driveBusyLabel: String? = null,
    val driveBackupScreenOpen: Boolean = false,
    val pendingDriveConsent: PendingIntent? = null,
    val pendingDriveActionAfterConsent: String? = null,
    val pendingProfileAfterConsent: GoogleUserProfile? = null,
    val availableDriveRestoreMeta: DriveBackupMetadata? = null,
)

class TakaTrackViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TakaTrackDatabase.getInstance(application)
    private val settingsStore = SettingsStore(application)
    private val repository = FinanceRepository(application, db.financeDao(), settingsStore)

    private val transient = MutableStateFlow(LocalTransientState())
    private var mediaPlayer: MediaPlayer? = null
    private var loadedAudioPath: String? = null
    private var toastSeq: Long = 0L

    init {
        viewModelScope.launch {
            repository.ensureCoreAccountsExist()
            refreshStorageUsage()
        }
    }

    val uiState: StateFlow<MainUiState> = combine(
        repository.accountsFlow,
        repository.transactionsFlow,
        repository.loansFlow,
        repository.goalsFlow,
        combine(repository.settingsSnapshotFlow, transient) { snap, ui -> snap to ui },
    ) { accounts, transactions, loans, goals, (snap, ui) ->
        val settings = snap.settings
        // Keep unified SoundEngine flag synced with DataStore (single source of truth)
        SoundEngine.enabled = settings.theme.soundEffectsEnabled

        // Keep active MediaPlayer volume in sync
        mediaPlayer?.setVolume(settings.theme.audioVolume, settings.theme.audioVolume)

        // Always compute live daily budget when auto mode is enabled (fixes drift bug)
        val effectiveDaily = if (settings.autoDailyBudget) {
            computeAutoDailyBudget(settings.monthlyBudget, settings.monthlySavingsTarget)
        } else {
            settings.manualDailyBudget
        }

        val todayKey = getLocalDateKey()
        val totalBalance = accounts.sumOf { it.balance }
        val todaySpent = transactions
            .filter { it.type == TransactionType.EXPENSE && it.dateKey == todayKey }
            .sumOf { it.amount }

        val pace = computePaceAnalysis(transactions, settings)

        MainUiState(
            hydrated = true,
            hasOnboarded = snap.hasOnboarded,
            activeTab = ui.activeTab,
            accounts = accounts,
            transactions = transactions,
            loans = loans,
            goals = goals,
            settings = settings,
            effectiveDailyBudget = effectiveDaily,
            totalBalance = totalBalance,
            todaySpent = todaySpent,
            paceAnalysis = pace,
            audioPlaying = ui.audioPlaying,
            storageUsageMB = ui.storageUsageMB,
            toastMessage = ui.toastMessage,
            keypadSource = ui.keypadSource,
            topUpAccount = ui.topUpAccount,
            topUpGoal = ui.topUpGoal,
            transferOpen = ui.transferOpen,
            googleDrive = snap.googleDrive,
            driveBusy = ui.driveBusy,
            driveBusyLabel = ui.driveBusyLabel,
            driveBackupScreenOpen = ui.driveBackupScreenOpen,
            pendingDriveConsent = ui.pendingDriveConsent,
            pendingDriveActionAfterConsent = ui.pendingDriveActionAfterConsent,
            availableDriveRestoreMeta = ui.availableDriveRestoreMeta,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(),
    )

    private fun computePaceAnalysis(
        transactions: List<TransactionItem>,
        settings: FinanceSettings,
    ): PaceAnalysis {
        val todayDay = getTodayDayOfMonth()
        val daysInMonth = getDaysInCurrentMonth().coerceAtLeast(1)
        val monthPrefix = getMonthPrefix()
        val spendablePool = max(0.0, settings.monthlyBudget - settings.monthlySavingsTarget)
        val safeDailyPace = spendablePool / daysInMonth

        val dailyTotals = mutableMapOf<Int, Double>()
        var monthExpenses = 0.0
        for (tx in transactions) {
            if (tx.type != TransactionType.EXPENSE) continue
            if (!tx.dateKey.startsWith(monthPrefix) || tx.dateKey.length < 10) continue
            val day = tx.dateKey.substring(8, 10).toIntOrNull() ?: continue
            if (day in 1..daysInMonth) {
                dailyTotals[day] = (dailyTotals[day] ?: 0.0) + tx.amount
                monthExpenses += tx.amount
            }
        }

        val expectedToDate = safeDailyPace * todayDay
        val varianceToDate = monthExpenses - expectedToDate
        val projectedMonthSpend = if (todayDay > 0) (monthExpenses / todayDay) * daysInMonth else 0.0
        val projectedSavings = settings.monthlyBudget - projectedMonthSpend
        val isOnTrack = varianceToDate <= max(50.0, safeDailyPace * 0.05)
        val isWarning = !isOnTrack && varianceToDate <= safeDailyPace * 1.5

        var runningActual = 0.0
        val points = (1..daysInMonth).map { day ->
            val actualDaily = if (day <= todayDay) dailyTotals[day] ?: 0.0 else null
            if (actualDaily != null) runningActual += actualDaily
            DailyPacePoint(
                day = day,
                actualDaily = actualDaily,
                safeDailyPace = safeDailyPace,
                actualCumulative = if (day <= todayDay) runningActual else null,
                safeCumulativePace = safeDailyPace * day,
            )
        }

        return PaceAnalysis(
            monthExpenses = monthExpenses,
            spendablePool = spendablePool,
            safeDailyPace = safeDailyPace,
            expectedToDate = expectedToDate,
            varianceToDate = varianceToDate,
            projectedMonthSpend = projectedMonthSpend,
            projectedSavings = projectedSavings,
            isOnTrack = isOnTrack,
            isWarning = isWarning,
            todayDay = todayDay,
            daysInMonth = daysInMonth,
            points = points,
        )
    }

    fun showToast(message: String) {
        val currentSeq = ++toastSeq
        transient.value = transient.value.copy(toastMessage = message)
        viewModelScope.launch {
            kotlinx.coroutines.delay(2500)
            if (toastSeq == currentSeq) {
                transient.value = transient.value.copy(toastMessage = null)
            }
        }
    }

    fun selectTab(tab: NavTab) {
        if (transient.value.activeTab != tab) {
            SoundEngine.play(SoundEffect.TAP)
            transient.value = transient.value.copy(activeTab = tab)
        }
    }

    fun openKeypad(source: QuickSource) {
        SoundEngine.play(SoundEffect.TAP)
        transient.value = transient.value.copy(keypadSource = source)
    }

    fun closeKeypad() {
        transient.value = transient.value.copy(keypadSource = null)
    }

    fun openTopUpAccount(account: AccountBucket) {
        SoundEngine.play(SoundEffect.TAP)
        transient.value = transient.value.copy(topUpAccount = account, topUpGoal = null)
    }

    fun openTopUpGoal(goal: SavingsGoal) {
        SoundEngine.play(SoundEffect.TAP)
        transient.value = transient.value.copy(topUpGoal = goal, topUpAccount = null)
    }

    fun closeTopUp() {
        transient.value = transient.value.copy(topUpAccount = null, topUpGoal = null)
    }

    fun openTransfer() {
        SoundEngine.play(SoundEffect.TAP)
        transient.value = transient.value.copy(transferOpen = true)
    }

    fun closeTransfer() {
        transient.value = transient.value.copy(transferOpen = false)
    }

    fun completeOnboarding(
        bankBalance: Double,
        cashBalance: Double,
        bkashBalance: Double,
        monthlyBudget: Double,
        monthlySavingsTarget: Double,
    ) = viewModelScope.launch {
        val autoDaily = computeAutoDailyBudget(monthlyBudget, monthlySavingsTarget)
        repository.completeOnboarding(
            bankBalance = bankBalance,
            cashBalance = cashBalance,
            bkashBalance = bkashBalance,
            monthlyBudget = monthlyBudget,
            monthlySavingsTarget = monthlySavingsTarget,
            autoDailyBudget = true,
            manualDailyBudget = autoDaily,
        )
        SoundEngine.play(SoundEffect.DEPOSIT)
        showToast("Setup saved offline")
        refreshStorageUsage()
    }

    fun loadSampleData() = viewModelScope.launch {
        repository.loadSampleData()
        SoundEngine.play(SoundEffect.DEPOSIT)
        showToast("Sample data loaded")
        refreshStorageUsage()
    }

    fun submitExpense(
        accountId: String,
        viaLabel: String?,
        amount: Double,
        category: String,
        note: String,
    ) = viewModelScope.launch {
        repository.recordExpense(accountId, viaLabel, amount, category, note)
        transient.value = transient.value.copy(keypadSource = null)
        SoundEngine.play(SoundEffect.EXPENSE)
        showToast("Expense logged · −${formatBDT(amount)}")
        refreshStorageUsage()
    }

    fun submitAccountTopUp(accountId: String, amount: Double, note: String) = viewModelScope.launch {
        repository.recordAccountTopUp(accountId, amount, note)
        closeTopUp()
        SoundEngine.play(SoundEffect.DEPOSIT)
        showToast("Added ${formatBDT(amount)}")
        refreshStorageUsage()
    }

    fun submitGoalDeposit(
        goal: SavingsGoal,
        amount: Double,
        sourceAccountId: String?,
        note: String,
    ) = viewModelScope.launch {
        repository.depositToGoal(goal.id, goal.name, amount, sourceAccountId, note)
        closeTopUp()
        val reached = (goal.savedAmount + amount) >= goal.targetAmount && goal.targetAmount > 0
        SoundEngine.play(if (reached) SoundEffect.GOAL else SoundEffect.DEPOSIT)
        showToast(if (reached) "Goal reached! ${goal.name}" else "Saved ${formatBDT(amount)} to ${goal.name}")
        refreshStorageUsage()
    }

    fun submitTransfer(fromId: String, toId: String, amount: Double, note: String) = viewModelScope.launch {
        repository.recordTransfer(fromId, toId, amount, note)
        closeTransfer()
        SoundEngine.play(SoundEffect.TRANSFER)
        showToast("Transferred ${formatBDT(amount)}")
        refreshStorageUsage()
    }

    fun deleteTransaction(txId: String) = viewModelScope.launch {
        val removed = repository.deleteTransaction(txId)
        if (removed) {
            SoundEngine.play(SoundEffect.TAP)
            showToast("Entry deleted & balance updated")
            refreshStorageUsage()
        }
    }

    fun addLoan(
        personName: String,
        direction: LoanDirection,
        amount: Double,
        dateKey: String,
        note: String,
        settled: Boolean,
    ) = viewModelScope.launch {
        repository.addLoan(personName, direction, amount, dateKey, note, settled)
        SoundEngine.play(if (settled) SoundEffect.SETTLE else SoundEffect.DEPOSIT)
        showToast("Loan entry saved")
        refreshStorageUsage()
    }

    fun toggleLoanSettled(loan: LoanEntry) = viewModelScope.launch {
        repository.toggleLoanSettled(loan)
        SoundEngine.play(if (!loan.settled) SoundEffect.SETTLE else SoundEffect.TAP)
        showToast(if (!loan.settled) "Marked as settled" else "Marked as open")
    }

    fun deleteLoan(loanId: String) = viewModelScope.launch {
        repository.deleteLoan(loanId)
        SoundEngine.play(SoundEffect.TAP)
        showToast("Loan entry removed")
        refreshStorageUsage()
    }

    fun updateAccountBalance(accountId: String, balance: Double) = viewModelScope.launch {
        repository.updateAccountBalance(accountId, balance)
        showToast("Balance updated")
    }

    fun addCustomAccount(name: String, balance: Double, kind: AccountKind) = viewModelScope.launch {
        repository.addCustomAccount(name, balance, kind)
        SoundEngine.play(SoundEffect.DEPOSIT)
        showToast("Added $name")
        refreshStorageUsage()
    }

    fun renameAccount(accountId: String, name: String) = viewModelScope.launch {
        repository.renameAccount(accountId, name)
        showToast("Renamed to $name")
    }

    suspend fun countTransactionsForAccount(accountId: String): Int =
        repository.countTransactionsForAccount(accountId)

    fun deleteCustomAccount(accountId: String) = viewModelScope.launch {
        repository.deleteCustomAccount(accountId)
        SoundEngine.play(SoundEffect.TAP)
        showToast("Account removed")
        refreshStorageUsage()
    }

    fun addGoal(name: String, targetAmount: Double, savedAmount: Double) = viewModelScope.launch {
        repository.addGoal(name, targetAmount, savedAmount)
        SoundEngine.play(SoundEffect.DEPOSIT)
        showToast("Savings goal created")
        refreshStorageUsage()
    }

    fun deleteGoal(goalId: String) = viewModelScope.launch {
        repository.deleteGoal(goalId)
        SoundEngine.play(SoundEffect.TAP)
        showToast("Goal deleted")
        refreshStorageUsage()
    }

    fun updateBudgetSettings(
        monthlyBudget: Double? = null,
        monthlySavingsTarget: Double? = null,
        manualDailyBudget: Double? = null,
        autoDailyBudget: Boolean? = null,
        cardLinkedToAccountId: String? = null,
    ) = viewModelScope.launch {
        repository.updateBudgetSettings(
            monthlyBudget = monthlyBudget,
            monthlySavingsTarget = monthlySavingsTarget,
            manualDailyBudget = manualDailyBudget,
            autoDailyBudget = autoDailyBudget,
            cardLinkedToAccountId = cardLinkedToAccountId,
        )
    }

    fun updateTheme(
        photoOpacity: Float? = null,
        photoBlurDp: Float? = null,
        audioVolume: Float? = null,
        audioAutoResume: Boolean? = null,
        soundEffectsEnabled: Boolean? = null,
        brightnessMode: ThemeBrightnessMode? = null,
        colorSource: ColorSource? = null,
        textScale: AppTextScale? = null,
        moreColorOptionsExpanded: Boolean? = null,
    ) = viewModelScope.launch {
        repository.updateTheme(
            photoOpacity = photoOpacity,
            photoBlurDp = photoBlurDp,
            audioVolume = audioVolume,
            audioAutoResume = audioAutoResume,
            soundEffectsEnabled = soundEffectsEnabled,
            brightnessMode = brightnessMode,
            colorSource = colorSource,
            textScale = textScale,
            moreColorOptionsExpanded = moreColorOptionsExpanded,
        )
    }

    fun updateBrightnessMode(mode: ThemeBrightnessMode) {
        SoundEngine.play(SoundEffect.TAP)
        updateTheme(brightnessMode = mode)
    }

    fun updateColorSource(source: ColorSource) {
        SoundEngine.play(SoundEffect.TAP)
        updateTheme(colorSource = source)
    }

    fun updateTextScale(scale: AppTextScale) {
        SoundEngine.play(SoundEffect.TAP)
        updateTheme(textScale = scale)
    }

    fun updateMoreColorOptionsExpanded(expanded: Boolean) {
        updateTheme(moreColorOptionsExpanded = expanded)
    }

    fun extractThemeSeedFromPhoto(uri: Uri) = viewModelScope.launch {
        val seed = extractSeedFromPhotoUri(getApplication(), uri)
        if (seed != null) {
            SoundEngine.play(SoundEffect.DEPOSIT)
            updateTheme(colorSource = ColorSource.Photo(seed))
            showToast("Applied palette ${formatHexRgb(seed)} from photo")
        } else {
            SoundEngine.play(SoundEffect.ERROR)
            showToast("Could not extract color from photo")
        }
    }

    fun resetThemeToDefault() {
        SoundEngine.play(SoundEffect.TAP)
        updateTheme(
            brightnessMode = ThemeBrightnessMode.FOLLOW_SYSTEM,
            colorSource = ColorSource.Default,
            textScale = AppTextScale.NORMAL,
        )
        showToast("Theme reset to default")
    }

    fun toggleSfx() {
        val next = !uiState.value.settings.theme.soundEffectsEnabled
        SoundEngine.enabled = next
        if (next) SoundEngine.play(SoundEffect.TAP)
        updateTheme(soundEffectsEnabled = next)
    }

    fun saveBackgroundPhoto(uri: Uri) = viewModelScope.launch {
        val saved = MediaStorage.copyPhotoToPrivateStorage(getApplication(), uri)
        if (saved != null) {
            repository.setPhotoMedia(saved.path, saved.displayName)
            SoundEngine.play(SoundEffect.DEPOSIT)
            showToast("Background photo saved offline")
            refreshStorageUsage()
        } else {
            SoundEngine.play(SoundEffect.ERROR)
            showToast("Could not save selected image")
        }
    }

    fun removeBackgroundPhoto() = viewModelScope.launch {
        repository.setPhotoMedia(null, null)
        SoundEngine.play(SoundEffect.TAP)
        showToast("Background photo removed")
        refreshStorageUsage()
    }

    fun saveAmbientAudio(uri: Uri) = viewModelScope.launch {
        stopAndReleaseAudio()
        val saved = MediaStorage.copyAudioToPrivateStorage(getApplication(), uri)
        if (saved != null) {
            repository.setAudioMedia(saved.path, saved.displayName)
            SoundEngine.play(SoundEffect.DEPOSIT)
            showToast("Ambient audio saved — tap Play")
            refreshStorageUsage()
        } else {
            SoundEngine.play(SoundEffect.ERROR)
            showToast("Could not save selected audio")
        }
    }

    fun removeAmbientAudio() = viewModelScope.launch {
        stopAndReleaseAudio()
        repository.setAudioMedia(null, null)
        SoundEngine.play(SoundEffect.TAP)
        showToast("Ambient audio removed")
        refreshStorageUsage()
    }

    fun toggleAmbientAudio() {
        val path = uiState.value.settings.theme.audioPath ?: return
        val file = File(path)
        if (!file.exists()) {
            showToast("Audio file missing — please re-select")
            return
        }
        SoundEngine.play(SoundEffect.TAP)
        try {
            if (mediaPlayer != null && loadedAudioPath == path) {
                val mp = mediaPlayer!!
                if (mp.isPlaying) {
                    mp.pause()
                    transient.value = transient.value.copy(audioPlaying = false)
                } else {
                    mp.start()
                    transient.value = transient.value.copy(audioPlaying = true)
                }
            } else {
                stopAndReleaseAudio()
                val vol = uiState.value.settings.theme.audioVolume
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(path)
                    isLooping = true
                    setVolume(vol, vol)
                    prepare()
                    start()
                }
                loadedAudioPath = path
                transient.value = transient.value.copy(audioPlaying = true)
            }
        } catch (_: Exception) {
            stopAndReleaseAudio()
            SoundEngine.play(SoundEffect.ERROR)
            showToast("Could not play this audio format")
        }
    }

    private fun stopAndReleaseAudio() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        loadedAudioPath = null
        transient.value = transient.value.copy(audioPlaying = false)
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupFromUri(uri: Uri) = viewModelScope.launch {
        try {
            val content = getApplication<Application>().contentResolver
                .openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalArgumentException("Unable to read selected file.")
            val result = repository.importBackupJson(content)
            if (result.isSuccess) {
                SoundEngine.play(SoundEffect.GOAL)
                showToast("Backup restored successfully")
                refreshStorageUsage()
            } else {
                SoundEngine.play(SoundEffect.ERROR)
                showToast(result.exceptionOrNull()?.message ?: "Invalid backup file")
            }
        } catch (e: Exception) {
            SoundEngine.play(SoundEffect.ERROR)
            showToast("Import failed: ${e.message ?: "invalid file"}")
        }
    }

    fun writeBackupToUri(uri: Uri) = viewModelScope.launch {
        try {
            val json = repository.exportBackupJson()
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("Cannot open file for writing")
            SoundEngine.play(SoundEffect.DEPOSIT)
            showToast("Backup exported cleanly")
        } catch (_: Exception) {
            SoundEngine.play(SoundEffect.ERROR)
            showToast("Could not export backup")
        }
    }

    fun openGoogleDriveBackupScreen() {
        SoundEngine.play(SoundEffect.TAP)
        transient.value = transient.value.copy(driveBackupScreenOpen = true)
    }

    fun closeGoogleDriveBackupScreen() {
        transient.value = transient.value.copy(
            driveBackupScreenOpen = false,
            availableDriveRestoreMeta = null,
        )
    }

    fun clearPendingDriveConsent() {
        transient.value = transient.value.copy(pendingDriveConsent = null)
    }

    fun dismissDriveRestoreDialog() {
        transient.value = transient.value.copy(availableDriveRestoreMeta = null)
    }

    fun startGoogleSignInAndDriveConnect(initialProfile: GoogleUserProfile?) = viewModelScope.launch {
        transient.value = transient.value.copy(
            driveBusy = true,
            driveBusyLabel = "Connecting Google Drive…",
            pendingProfileAfterConsent = initialProfile,
        )
        when (val auth = GoogleAuthManager.authorizeDriveAccess(getApplication())) {
            is DriveAuthResult.Authorized -> {
                finalizeDriveSignIn(auth.accessToken, initialProfile)
            }
            is DriveAuthResult.NeedsConsent -> {
                transient.value = transient.value.copy(
                    driveBusy = false,
                    driveBusyLabel = null,
                    pendingDriveConsent = auth.pendingIntent,
                    pendingDriveActionAfterConsent = "signin",
                )
            }
            is DriveAuthResult.Error -> {
                repository.setDriveLastError(auth.message)
                transient.value = transient.value.copy(driveBusy = false, driveBusyLabel = null)
                SoundEngine.play(SoundEffect.ERROR)
                showToast(auth.message)
            }
        }
    }

    fun onDriveConsentResult(accessToken: String?, errorMessage: String?) = viewModelScope.launch {
        val action = transient.value.pendingDriveActionAfterConsent
        val profile = transient.value.pendingProfileAfterConsent
        transient.value = transient.value.copy(
            pendingDriveConsent = null,
            pendingDriveActionAfterConsent = null,
            pendingProfileAfterConsent = null,
        )
        if (accessToken.isNullOrBlank()) {
            val msg = errorMessage ?: "Google Drive access was cancelled."
            repository.setDriveLastError(msg)
            showToast(msg)
            return@launch
        }
        when (action) {
            "backup" -> performUploadWithToken(accessToken)
            "restore_check" -> performRestoreLookupWithToken(accessToken)
            "restore_apply" -> performRestoreDownloadWithToken(accessToken)
            else -> finalizeDriveSignIn(accessToken, profile)
        }
    }

    private suspend fun finalizeDriveSignIn(
        accessToken: String,
        initialProfile: GoogleUserProfile?,
    ) {
        transient.value = transient.value.copy(
            driveBusy = true,
            driveBusyLabel = "Saving account & syncing…",
        )
        val fetchedProfile = GoogleAuthManager.fetchUserProfile(accessToken)
        val email = initialProfile?.email ?: fetchedProfile?.email
        val name = initialProfile?.displayName ?: fetchedProfile?.displayName
        val photo = initialProfile?.photoUrl ?: fetchedProfile?.photoUrl

        repository.saveGoogleAccount(email, name, photo)
        repository.setDailyBackupEnabled(true)
        DailyDriveBackupScheduler.schedule(getApplication())

        // Perform an immediate initial backup so Drive is populated right after connecting
        performUploadWithToken(accessToken)
    }

    fun setDailyDriveBackupEnabled(enabled: Boolean) = viewModelScope.launch {
        SoundEngine.play(SoundEffect.TAP)
        repository.setDailyBackupEnabled(enabled)
        if (enabled && uiState.value.googleDrive.isSignedIn) {
            DailyDriveBackupScheduler.schedule(getApplication())
            showToast("Daily Google Drive backup enabled")
        } else {
            DailyDriveBackupScheduler.cancel(getApplication())
            showToast("Daily auto-backup paused")
        }
    }

    fun backupNowToDrive() = viewModelScope.launch {
        if (!uiState.value.googleDrive.isSignedIn) {
            startGoogleSignInAndDriveConnect(null)
            return@launch
        }
        transient.value = transient.value.copy(
            driveBusy = true,
            driveBusyLabel = "Backing up to Google Drive…",
        )
        when (val auth = GoogleAuthManager.authorizeDriveAccess(getApplication())) {
            is DriveAuthResult.Authorized -> performUploadWithToken(auth.accessToken)
            is DriveAuthResult.NeedsConsent -> {
                transient.value = transient.value.copy(
                    driveBusy = false,
                    driveBusyLabel = null,
                    pendingDriveConsent = auth.pendingIntent,
                    pendingDriveActionAfterConsent = "backup",
                )
            }
            is DriveAuthResult.Error -> {
                repository.setDriveLastError(auth.message)
                transient.value = transient.value.copy(driveBusy = false, driveBusyLabel = null)
                SoundEngine.play(SoundEffect.ERROR)
                showToast(auth.message)
            }
        }
    }

    private suspend fun performUploadWithToken(accessToken: String) {
        val drive = uiState.value.googleDrive
        val json = repository.exportBackupJson()
        val result = GoogleDriveBackupClient.uploadOrUpdateDailyBackup(
            accessToken = accessToken,
            jsonContent = json,
            existingFolderId = drive.driveFolderId,
            existingFileId = drive.driveFileId,
        )
        transient.value = transient.value.copy(driveBusy = false, driveBusyLabel = null)
        if (result.isSuccess) {
            val meta = result.getOrThrow()
            repository.saveDriveBackupResult(
                folderId = meta.folderId,
                fileId = meta.fileId,
                epochMs = System.currentTimeMillis(),
                iso = meta.modifiedTimeIso.ifBlank { getCurrentIsoTimestamp() },
                sizeBytes = meta.sizeBytes,
            )
            SoundEngine.play(SoundEffect.DEPOSIT)
            showToast("Backed up to Google Drive")
        } else {
            val err = result.exceptionOrNull()
            val msg = err?.message ?: "Backup upload failed."
            repository.setDriveLastError(msg)
            SoundEngine.play(SoundEffect.ERROR)
            showToast(msg)
        }
    }

    fun checkDriveBackupForRestore() = viewModelScope.launch {
        transient.value = transient.value.copy(
            driveBusy = true,
            driveBusyLabel = "Checking Google Drive…",
        )
        when (val auth = GoogleAuthManager.authorizeDriveAccess(getApplication())) {
            is DriveAuthResult.Authorized -> performRestoreLookupWithToken(auth.accessToken)
            is DriveAuthResult.NeedsConsent -> {
                transient.value = transient.value.copy(
                    driveBusy = false,
                    driveBusyLabel = null,
                    pendingDriveConsent = auth.pendingIntent,
                    pendingDriveActionAfterConsent = "restore_check",
                )
            }
            is DriveAuthResult.Error -> {
                repository.setDriveLastError(auth.message)
                transient.value = transient.value.copy(driveBusy = false, driveBusyLabel = null)
                showToast(auth.message)
            }
        }
    }

    private suspend fun performRestoreLookupWithToken(accessToken: String) {
        val drive = uiState.value.googleDrive
        val result = GoogleDriveBackupClient.findLatestBackup(
            accessToken = accessToken,
            existingFolderId = drive.driveFolderId,
            existingFileId = drive.driveFileId,
        )
        transient.value = transient.value.copy(driveBusy = false, driveBusyLabel = null)
        if (result.isSuccess) {
            val meta = result.getOrNull()
            if (meta != null) {
                transient.value = transient.value.copy(availableDriveRestoreMeta = meta)
            } else {
                showToast("No backup found in Google Drive yet")
            }
        } else {
            val msg = result.exceptionOrNull()?.message ?: "Could not check Drive backups."
            repository.setDriveLastError(msg)
            SoundEngine.play(SoundEffect.ERROR)
            showToast(msg)
        }
    }

    fun confirmRestoreFromDrive() = viewModelScope.launch {
        val meta = transient.value.availableDriveRestoreMeta ?: return@launch
        transient.value = transient.value.copy(
            availableDriveRestoreMeta = null,
            driveBusy = true,
            driveBusyLabel = "Restoring from Google Drive…",
        )
        when (val auth = GoogleAuthManager.authorizeDriveAccess(getApplication())) {
            is DriveAuthResult.Authorized -> performRestoreDownloadWithToken(auth.accessToken, meta.fileId)
            is DriveAuthResult.NeedsConsent -> {
                transient.value = transient.value.copy(
                    driveBusy = false,
                    driveBusyLabel = null,
                    pendingDriveConsent = auth.pendingIntent,
                    pendingDriveActionAfterConsent = "restore_apply",
                )
            }
            is DriveAuthResult.Error -> {
                repository.setDriveLastError(auth.message)
                transient.value = transient.value.copy(driveBusy = false, driveBusyLabel = null)
                showToast(auth.message)
            }
        }
    }

    private suspend fun performRestoreDownloadWithToken(
        accessToken: String,
        fileIdOverride: String? = null,
    ) {
        val fileId = fileIdOverride ?: uiState.value.googleDrive.driveFileId
        if (fileId.isNullOrBlank()) {
            transient.value = transient.value.copy(driveBusy = false, driveBusyLabel = null)
            showToast("No backup file selected.")
            return
        }
        val download = GoogleDriveBackupClient.downloadBackupJson(accessToken, fileId)
        if (download.isSuccess) {
            val importRes = repository.importBackupJson(download.getOrThrow())
            transient.value = transient.value.copy(driveBusy = false, driveBusyLabel = null)
            if (importRes.isSuccess) {
                SoundEngine.play(SoundEffect.GOAL)
                showToast("Backup restored from Google Drive")
                refreshStorageUsage()
            } else {
                SoundEngine.play(SoundEffect.ERROR)
                showToast(importRes.exceptionOrNull()?.message ?: "Invalid Drive backup file")
            }
        } else {
            val msg = download.exceptionOrNull()?.message ?: "Failed to download backup."
            if (download.exceptionOrNull() is DriveAuthExpiredException) {
                repository.setDriveLastError(msg)
            }
            transient.value = transient.value.copy(driveBusy = false, driveBusyLabel = null)
            SoundEngine.play(SoundEffect.ERROR)
            showToast(msg)
        }
    }

    fun signOutGoogleDrive() = viewModelScope.launch {
        DailyDriveBackupScheduler.cancel(getApplication())
        GoogleAuthManager.clearCredentialState(getApplication())
        repository.clearGoogleDriveAccount()
        SoundEngine.play(SoundEffect.TAP)
        showToast("Signed out of Google Drive")
    }

    fun resetAllData() = viewModelScope.launch {
        stopAndReleaseAudio()
        DailyDriveBackupScheduler.cancel(getApplication())
        GoogleAuthManager.clearCredentialState(getApplication())
        repository.resetAllData()
        SoundEngine.play(SoundEffect.TAP)
        showToast("All local data reset")
        refreshStorageUsage()
    }

    fun refreshStorageUsage() {
        val mb = MediaStorage.computeAppStorageMB(getApplication())
        transient.value = transient.value.copy(storageUsageMB = mb)
    }

    override fun onCleared() {
        stopAndReleaseAudio()
        super.onCleared()
    }
}
