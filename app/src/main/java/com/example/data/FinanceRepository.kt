package com.example.data

import android.content.Context
import com.example.data.local.AccountEntity
import com.example.data.local.FinanceDao
import com.example.data.local.LoanEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.SettingsStore
import com.example.data.local.StoredSettingsSnapshot
import com.example.data.local.TransactionEntity
import com.example.model.AccountBucket
import com.example.model.AccountKind
import com.example.model.DEFAULT_CORE_ACCOUNTS
import com.example.model.FinanceSettings
import com.example.model.LoanDirection
import com.example.model.LoanEntry
import com.example.model.AppTextScale
import com.example.model.ColorSource
import com.example.model.SavingsGoal
import com.example.model.ThemeBrightnessMode
import com.example.model.TransactionItem
import com.example.model.TransactionType
import com.example.model.roundMoney
import com.example.util.MediaStorage
import com.example.util.computeAutoDailyBudget
import com.example.util.daysAgoPair
import com.example.util.generateId
import com.example.util.getCurrentIsoTimestamp
import com.example.util.getLocalDateKey
import com.example.util.getTodayDayOfMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

class FinanceRepository(
    private val context: Context,
    private val dao: FinanceDao,
    private val settingsStore: SettingsStore,
) {
    val accountsFlow: Flow<List<AccountBucket>> =
        dao.observeAccounts().map { list -> list.map { it.toModel() } }

    val transactionsFlow: Flow<List<TransactionItem>> =
        dao.observeTransactions().map { list -> list.map { it.toModel() } }

    val loansFlow: Flow<List<LoanEntry>> =
        dao.observeLoans().map { list -> list.map { it.toModel() } }

    val goalsFlow: Flow<List<SavingsGoal>> =
        dao.observeGoals().map { list -> list.map { it.toModel() } }

    val settingsSnapshotFlow: Flow<StoredSettingsSnapshot> =
        settingsStore.snapshotFlow

    suspend fun ensureCoreAccountsExist() = withContext(Dispatchers.IO) {
        val current = dao.getAccountsSnapshot()
        if (current.isEmpty()) {
            dao.upsertAccounts(
                DEFAULT_CORE_ACCOUNTS.mapIndexed { idx, acc ->
                    AccountEntity.fromModel(acc, sortOrder = idx)
                }
            )
        }
    }

    suspend fun completeOnboarding(
        bankBalance: Double,
        cashBalance: Double,
        bkashBalance: Double,
        monthlyBudget: Double,
        monthlySavingsTarget: Double,
        autoDailyBudget: Boolean,
        manualDailyBudget: Double,
    ) = withContext(Dispatchers.IO) {
        ensureCoreAccountsExist()
        dao.updateAccountBalance("bank", roundMoney(bankBalance))
        dao.updateAccountBalance("cash", roundMoney(cashBalance))
        dao.updateAccountBalance("bkash", roundMoney(bkashBalance))
        settingsStore.updateBudgetSettings(
            monthlyBudget = monthlyBudget,
            monthlySavingsTarget = monthlySavingsTarget,
            autoDailyBudget = autoDailyBudget,
            manualDailyBudget = manualDailyBudget,
        )
        settingsStore.setHasOnboarded(true)
    }

    suspend fun recordExpense(
        accountId: String,
        viaLabel: String?,
        amount: Double,
        category: String,
        note: String,
    ) = withContext(Dispatchers.IO) {
        val nowIso = getCurrentIsoTimestamp()
        val tx = TransactionItem(
            id = generateId("tx"),
            type = TransactionType.EXPENSE,
            amount = roundMoney(amount),
            accountId = accountId,
            viaLabel = viaLabel,
            category = category.ifBlank { "Other" },
            note = note.trim(),
            createdAtIso = nowIso,
            dateKey = getLocalDateKey(),
        )
        dao.recordExpense(TransactionEntity.fromModel(tx))
    }

    suspend fun recordAccountTopUp(
        accountId: String,
        amount: Double,
        note: String,
    ) = withContext(Dispatchers.IO) {
        val nowIso = getCurrentIsoTimestamp()
        val tx = TransactionItem(
            id = generateId("tx"),
            type = TransactionType.INCOME,
            amount = roundMoney(amount),
            accountId = accountId,
            category = "Top-Up",
            note = note.trim().ifBlank { "Balance top-up" },
            createdAtIso = nowIso,
            dateKey = getLocalDateKey(),
        )
        dao.recordIncome(TransactionEntity.fromModel(tx))
    }

    suspend fun recordTransfer(
        fromAccountId: String,
        toAccountId: String,
        amount: Double,
        note: String,
    ) = withContext(Dispatchers.IO) {
        if (fromAccountId == toAccountId) return@withContext
        val nowIso = getCurrentIsoTimestamp()
        val tx = TransactionItem(
            id = generateId("tx"),
            type = TransactionType.TRANSFER,
            amount = roundMoney(amount),
            accountId = fromAccountId,
            toAccountId = toAccountId,
            category = "Transfer",
            note = note.trim(),
            createdAtIso = nowIso,
            dateKey = getLocalDateKey(),
        )
        dao.recordTransfer(TransactionEntity.fromModel(tx))
    }

    suspend fun deleteTransaction(txId: String): Boolean = withContext(Dispatchers.IO) {
        dao.deleteTransactionAndRevert(txId)
    }

    suspend fun depositToGoal(
        goalId: String,
        goalName: String,
        amount: Double,
        sourceAccountId: String?,
        note: String,
    ) = withContext(Dispatchers.IO) {
        val cleanAmount = roundMoney(amount)
        val txEntity = if (sourceAccountId != null) {
            val nowIso = getCurrentIsoTimestamp()
            TransactionEntity.fromModel(
                TransactionItem(
                    id = generateId("tx"),
                    type = TransactionType.EXPENSE,
                    amount = cleanAmount,
                    accountId = sourceAccountId,
                    category = "Savings Goal",
                    note = note.trim().ifBlank { "Saved for $goalName" },
                    createdAtIso = nowIso,
                    dateKey = getLocalDateKey(),
                )
            )
        } else null
        dao.depositToGoal(goalId, cleanAmount, sourceAccountId, txEntity)
    }

    suspend fun addLoan(
        personName: String,
        direction: LoanDirection,
        amount: Double,
        dateKey: String,
        note: String,
        settled: Boolean,
    ) = withContext(Dispatchers.IO) {
        val nowIso = getCurrentIsoTimestamp()
        val entry = LoanEntry(
            id = generateId("loan"),
            personName = personName.trim(),
            direction = direction,
            amount = roundMoney(amount),
            note = note.trim(),
            dateKey = dateKey.ifBlank { getLocalDateKey() },
            settled = settled,
            settledAtIso = if (settled) nowIso else null,
            createdAtIso = nowIso,
        )
        dao.upsertLoan(LoanEntity.fromModel(entry))
    }

    suspend fun toggleLoanSettled(loan: LoanEntry) = withContext(Dispatchers.IO) {
        val next = !loan.settled
        dao.updateLoanSettled(
            id = loan.id,
            settled = next,
            settledAtIso = if (next) getCurrentIsoTimestamp() else null,
        )
    }

    suspend fun deleteLoan(loanId: String) = withContext(Dispatchers.IO) {
        dao.deleteLoanById(loanId)
    }

    suspend fun updateAccountBalance(accountId: String, balance: Double) = withContext(Dispatchers.IO) {
        dao.updateAccountBalance(accountId, roundMoney(balance))
    }

    suspend fun addCustomAccount(name: String, balance: Double, kind: AccountKind) = withContext(Dispatchers.IO) {
        val existing = dao.getAccountsSnapshot()
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: 2) + 1
        val acc = AccountBucket(
            id = generateId("acc"),
            name = name.trim(),
            balance = roundMoney(balance),
            isCore = false,
            kind = kind,
        )
        dao.upsertAccount(AccountEntity.fromModel(acc, sortOrder = nextOrder))
    }

    suspend fun renameAccount(accountId: String, name: String) = withContext(Dispatchers.IO) {
        if (name.isNotBlank()) dao.renameAccount(accountId, name.trim())
    }

    suspend fun countTransactionsForAccount(accountId: String): Int = withContext(Dispatchers.IO) {
        dao.countTransactionsForAccount(accountId)
    }

    suspend fun deleteCustomAccount(accountId: String) = withContext(Dispatchers.IO) {
        dao.deleteCustomAccount(accountId)
        val snap = settingsStore.snapshotFlow.first()
        if (snap.settings.cardLinkedToAccountId == accountId) {
            settingsStore.updateBudgetSettings(cardLinkedToAccountId = "bank")
        }
    }

    suspend fun addGoal(name: String, targetAmount: Double, savedAmount: Double) = withContext(Dispatchers.IO) {
        val goal = SavingsGoal(
            id = generateId("goal"),
            name = name.trim(),
            targetAmount = roundMoney(targetAmount.coerceAtLeast(1.0)),
            savedAmount = roundMoney(savedAmount.coerceAtLeast(0.0)),
            createdAtIso = getCurrentIsoTimestamp(),
        )
        dao.upsertGoal(SavingsGoalEntity.fromModel(goal))
    }

    suspend fun deleteGoal(goalId: String) = withContext(Dispatchers.IO) {
        dao.deleteGoalById(goalId)
    }

    suspend fun updateBudgetSettings(
        monthlyBudget: Double? = null,
        monthlySavingsTarget: Double? = null,
        manualDailyBudget: Double? = null,
        autoDailyBudget: Boolean? = null,
        cardLinkedToAccountId: String? = null,
    ) {
        settingsStore.updateBudgetSettings(
            monthlyBudget = monthlyBudget,
            monthlySavingsTarget = monthlySavingsTarget,
            manualDailyBudget = manualDailyBudget,
            autoDailyBudget = autoDailyBudget,
            cardLinkedToAccountId = cardLinkedToAccountId,
        )
    }

    suspend fun updateTheme(
        photoOpacity: Float? = null,
        photoBlurDp: Float? = null,
        audioVolume: Float? = null,
        audioAutoResume: Boolean? = null,
        soundEffectsEnabled: Boolean? = null,
        brightnessMode: ThemeBrightnessMode? = null,
        colorSource: ColorSource? = null,
        textScale: AppTextScale? = null,
        moreColorOptionsExpanded: Boolean? = null,
    ) {
        settingsStore.updateTheme(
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

    suspend fun setPhotoMedia(path: String?, name: String?) {
        if (path == null) {
            val prev = settingsStore.snapshotFlow.first().settings.theme.photoPath
            MediaStorage.deleteFileIfExists(prev)
        }
        settingsStore.setPhotoMedia(path, name)
    }

    suspend fun setAudioMedia(path: String?, name: String?) {
        if (path == null) {
            val prev = settingsStore.snapshotFlow.first().settings.theme.audioPath
            MediaStorage.deleteFileIfExists(prev)
        }
        settingsStore.setAudioMedia(path, name)
    }

    suspend fun saveGoogleAccount(email: String?, displayName: String?, photoUrl: String?) {
        settingsStore.saveGoogleAccount(email, displayName, photoUrl)
    }

    suspend fun setDailyBackupEnabled(enabled: Boolean) {
        settingsStore.setDailyBackupEnabled(enabled)
    }

    suspend fun saveDriveBackupResult(
        folderId: String,
        fileId: String,
        epochMs: Long,
        iso: String,
        sizeBytes: Long,
    ) {
        settingsStore.saveDriveBackupResult(folderId, fileId, epochMs, iso, sizeBytes)
    }

    suspend fun setDriveLastError(message: String?) {
        settingsStore.setDriveLastError(message)
    }

    suspend fun clearGoogleDriveAccount() {
        settingsStore.clearGoogleDriveAccount()
    }

    suspend fun loadSampleData() = withContext(Dispatchers.IO) {
        val monthlyBudget = 42000.0
        val monthlySavingsTarget = 12000.0
        val dailyBudget = computeAutoDailyBudget(monthlyBudget, monthlySavingsTarget)
        val todayDay = getTodayDayOfMonth()

        val accounts = listOf(
            AccountEntity.fromModel(AccountBucket("bank", "Bank", 48500.0, true, AccountKind.BANK), 0),
            AccountEntity.fromModel(AccountBucket("cash", "Cash", 6250.0, true, AccountKind.CASH), 1),
            AccountEntity.fromModel(AccountBucket("bkash", "bKash", 9400.0, true, AccountKind.BKASH), 2),
        )

        data class TxSeed(
            val daysAgo: Int,
            val hour: Int,
            val minute: Int,
            val type: TransactionType,
            val amount: Double,
            val accountId: String,
            val toAccountId: String? = null,
            val viaLabel: String? = null,
            val category: String,
            val note: String,
        )

        val seeds = listOf(
            TxSeed(0, 9, 20, TransactionType.EXPENSE, 140.0, "cash", category = "Food & Tea", note = "Morning paratha & cha"),
            TxSeed(0, 13, 15, TransactionType.EXPENSE, 320.0, "bkash", category = "Food & Tea", note = "Office lunch"),
            TxSeed(0, 17, 5, TransactionType.EXPENSE, 180.0, "cash", category = "Transport", note = "CNG ride home"),
            TxSeed(1, 11, 10, TransactionType.EXPENSE, 1150.0, "bank", viaLabel = "Card", category = "Groceries", note = "Weekly bazaar at Shwapno"),
            TxSeed(1, 18, 30, TransactionType.TRANSFER, 3000.0, "bank", toAccountId = "bkash", category = "Transfer", note = "bKash reload"),
            TxSeed(2, 14, 0, TransactionType.EXPENSE, 640.0, "bkash", category = "Bills & Recharge", note = "Internet & mobile pack"),
            TxSeed(3, 19, 45, TransactionType.EXPENSE, 920.0, "bank", viaLabel = "Card", category = "Shopping", note = "Pharmacy & essentials"),
            TxSeed(4, 12, 30, TransactionType.INCOME, 5500.0, "bank", category = "Top-Up", note = "Freelance milestone"),
            TxSeed(5, 10, 15, TransactionType.EXPENSE, 480.0, "cash", category = "Transport", note = "Weekly commute"),
            TxSeed(6, 20, 0, TransactionType.EXPENSE, 1450.0, "bank", viaLabel = "Card", category = "Family", note = "Family dinner"),
            TxSeed(7, 16, 10, TransactionType.EXPENSE, 560.0, "bkash", category = "Health", note = "Vitamins & checkup"),
            TxSeed(8, 11, 20, TransactionType.EXPENSE, 780.0, "cash", category = "Groceries", note = "Fresh fruits & vegetables"),
        ).filter { it.daysAgo < todayDay || it.daysAgo <= 2 }

        val txs = seeds.mapIndexed { idx, s ->
            val (dk, iso) = daysAgoPair(s.daysAgo, s.hour, s.minute)
            val epoch = parseIsoMillis(iso, System.currentTimeMillis() - idx * 60_000L)
            TransactionEntity.fromModel(
                TransactionItem(
                    id = "tx_sample_$idx",
                    type = s.type,
                    amount = s.amount,
                    accountId = s.accountId,
                    toAccountId = s.toAccountId,
                    viaLabel = s.viaLabel,
                    category = s.category,
                    note = s.note,
                    createdAtIso = iso,
                    dateKey = dk,
                ),
                epochMillis = epoch,
            )
        }

        val (l1d, l1i) = daysAgoPair(3, 14, 0)
        val (l2d, l2i) = daysAgoPair(6, 11, 0)
        val (l3d, l3i) = daysAgoPair(10, 18, 0)
        val loans = listOf(
            LoanEntity.fromModel(
                LoanEntry("loan_sample_1", "Tanvir Ahmed", LoanDirection.LENT, 2500.0, "Shared dinner & ride", l1d, false, null, l1i),
                parseIsoMillis(l1i, System.currentTimeMillis()),
            ),
            LoanEntity.fromModel(
                LoanEntry("loan_sample_2", "Nusrat Jahan", LoanDirection.BORROWED, 1200.0, "Book purchase split", l2d, false, null, l2i),
                parseIsoMillis(l2i, System.currentTimeMillis() - 10_000L),
            ),
            LoanEntity.fromModel(
                LoanEntry("loan_sample_3", "Rafiq Hasan", LoanDirection.LENT, 800.0, "Movie tickets", l3d, true, l1i, l3i),
                parseIsoMillis(l3i, System.currentTimeMillis() - 20_000L),
            ),
        )

        val nowIso = getCurrentIsoTimestamp()
        val goals = listOf(
            SavingsGoalEntity.fromModel(SavingsGoal("goal_sample_1", "Emergency Fund", 100000.0, 32500.0, nowIso)),
            SavingsGoalEntity.fromModel(SavingsGoal("goal_sample_2", "Laptop Upgrade", 75000.0, 18000.0, nowIso), System.currentTimeMillis() + 1L),
        )

        dao.replaceAllData(accounts, txs, loans, goals)
        settingsStore.updateBudgetSettings(
            monthlyBudget = monthlyBudget,
            monthlySavingsTarget = monthlySavingsTarget,
            manualDailyBudget = dailyBudget,
            autoDailyBudget = true,
            cardLinkedToAccountId = "bank",
        )
        settingsStore.setHasOnboarded(true)
    }

    suspend fun resetAllData() = withContext(Dispatchers.IO) {
        MediaStorage.clearAllMedia(context)
        dao.replaceAllData(
            accounts = DEFAULT_CORE_ACCOUNTS.mapIndexed { idx, acc ->
                AccountEntity.fromModel(acc, sortOrder = idx)
            },
            transactions = emptyList(),
            loans = emptyList(),
            goals = emptyList(),
        )
        settingsStore.resetAll()
    }

    /**
     * Exports a clean, unified TakaTrack JSON backup compatible with both Android
     * and legacy web JSON exports.
     */
    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val accounts = dao.getAccountsSnapshot()
        val transactions = dao.getTransactionsSnapshot()
        val loans = dao.getLoansSnapshot()
        val goals = dao.getGoalsSnapshot()
        val settingsSnap = settingsStore.snapshotFlow.first()
        val s = settingsSnap.settings

        val accountsArr = JSONArray()
        accounts.forEach { a ->
            accountsArr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("balance", a.balance)
                    put("isCore", a.isCore)
                    put("kind", a.kind)
                }
            )
        }

        val txArr = JSONArray()
        transactions.forEach { t ->
            txArr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("type", t.type)
                    put("amount", t.amount)
                    put("accountId", t.accountId)
                    t.toAccountId?.let { put("toAccountId", it) }
                    t.viaLabel?.let { put("viaLabel", it) }
                    put("category", t.category)
                    put("note", t.note)
                    put("createdAt", t.createdAtIso)
                    put("dateKey", t.dateKey)
                }
            )
        }

        val loanArr = JSONArray()
        loans.forEach { l ->
            loanArr.put(
                JSONObject().apply {
                    put("id", l.id)
                    put("personName", l.personName)
                    put("direction", l.direction)
                    put("amount", l.amount)
                    put("note", l.note)
                    put("dateKey", l.dateKey)
                    put("settled", l.settled)
                    l.settledAtIso?.let { put("settledAt", it) }
                    put("createdAt", l.createdAtIso)
                }
            )
        }

        val goalArr = JSONArray()
        goals.forEach { g ->
            goalArr.put(
                JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("targetAmount", g.targetAmount)
                    put("savedAmount", g.savedAmount)
                    put("createdAt", g.createdAtIso)
                }
            )
        }

        val themeObj = JSONObject().apply {
            put("photoOpacity", s.theme.photoOpacity.toDouble())
            put("photoBlur", s.theme.photoBlurDp.toDouble())
            put("audioVolume", s.theme.audioVolume.toDouble())
            put("audioAutoResume", s.theme.audioAutoResume)
            put("soundEffectsEnabled", s.theme.soundEffectsEnabled)
            put("themeMode", s.theme.brightnessMode.key)
            put("brightnessMode", s.theme.brightnessMode.key)
            put("colorSource", s.theme.colorSource.serialize())
            put("textScale", s.theme.textScale.key)
            put("moreColorOptionsExpanded", s.theme.moreColorOptionsExpanded)
        }

        val settingsObj = JSONObject().apply {
            put("monthlyBudget", s.monthlyBudget)
            put("monthlySavingsTarget", s.monthlySavingsTarget)
            put("dailyBudget", s.manualDailyBudget)
            put("autoDailyBudget", s.autoDailyBudget)
            put("cardLinkedToAccountId", s.cardLinkedToAccountId)
            put("theme", themeObj)
        }

        val dataObj = JSONObject().apply {
            put("version", 2)
            put("hasOnboarded", true)
            put("accounts", accountsArr)
            put("transactions", txArr)
            put("loans", loanArr)
            put("goals", goalArr)
            put("settings", settingsObj)
            put("updatedAt", getCurrentIsoTimestamp())
        }

        JSONObject().apply {
            put("app", "TakaTrack")
            put("version", 2)
            put("exportedAt", getCurrentIsoTimestamp())
            put("data", dataObj)
        }.toString(2)
    }

    /**
     * Imports either a TakaTrack v2 JSON backup or a legacy web TakaTrack JSON backup.
     */
    suspend fun importBackupJson(rawJson: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(rawJson)
            val data = if (root.has("data") && root.optJSONObject("data") != null) {
                root.getJSONObject("data")
            } else {
                root
            }
            val accArr = data.optJSONArray("accounts")
                ?: return@withContext Result.failure(IllegalArgumentException("Not a valid TakaTrack backup file."))

            val accounts = mutableListOf<AccountEntity>()
            for (i in 0 until accArr.length()) {
                val o = accArr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                accounts.add(
                    AccountEntity(
                        id = id,
                        name = o.optString("name", id),
                        balance = o.optDouble("balance", 0.0).let { if (it.isFinite()) roundMoney(it) else 0.0 },
                        isCore = o.optBoolean("isCore", id in listOf("bank", "cash", "bkash")),
                        kind = AccountKind.fromKey(o.optString("kind", "custom")).key,
                        sortOrder = i,
                    )
                )
            }
            if (accounts.isEmpty()) {
                accounts.addAll(
                    DEFAULT_CORE_ACCOUNTS.mapIndexed { idx, a -> AccountEntity.fromModel(a, idx) }
                )
            }

            val txs = mutableListOf<TransactionEntity>()
            val txArr = data.optJSONArray("transactions")
            if (txArr != null) {
                for (i in 0 until txArr.length()) {
                    val o = txArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { generateId("tx") }
                    val iso = o.optString("createdAt", getCurrentIsoTimestamp())
                    txs.add(
                        TransactionEntity(
                            id = id,
                            type = TransactionType.fromKey(o.optString("type")).key,
                            amount = o.optDouble("amount", 0.0).let { if (it.isFinite()) roundMoney(it) else 0.0 },
                            accountId = o.optString("accountId", "cash"),
                            toAccountId = o.optString("toAccountId").takeIf { it.isNotBlank() && it != "null" },
                            viaLabel = o.optString("viaLabel").takeIf { it.isNotBlank() && it != "null" },
                            category = o.optString("category", "Other"),
                            note = o.optString("note", ""),
                            createdAtIso = iso,
                            dateKey = o.optString("dateKey", getLocalDateKey()),
                            epochMillis = parseIsoMillis(iso, System.currentTimeMillis() - i * 1000L),
                        )
                    )
                }
            }

            val loans = mutableListOf<LoanEntity>()
            val loanArr = data.optJSONArray("loans")
            if (loanArr != null) {
                for (i in 0 until loanArr.length()) {
                    val o = loanArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { generateId("loan") }
                    val iso = o.optString("createdAt", getCurrentIsoTimestamp())
                    loans.add(
                        LoanEntity(
                            id = id,
                            personName = o.optString("personName", "Unknown"),
                            direction = LoanDirection.fromKey(o.optString("direction")).key,
                            amount = o.optDouble("amount", 0.0).let { if (it.isFinite()) roundMoney(it) else 0.0 },
                            note = o.optString("note", ""),
                            dateKey = o.optString("dateKey", getLocalDateKey()),
                            settled = o.optBoolean("settled", false),
                            settledAtIso = o.optString("settledAt").takeIf { it.isNotBlank() && it != "null" },
                            createdAtIso = iso,
                            epochMillis = parseIsoMillis(iso, System.currentTimeMillis() - i * 1000L),
                        )
                    )
                }
            }

            val goals = mutableListOf<SavingsGoalEntity>()
            val goalArr = data.optJSONArray("goals")
            if (goalArr != null) {
                for (i in 0 until goalArr.length()) {
                    val o = goalArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { generateId("goal") }
                    val iso = o.optString("createdAt", getCurrentIsoTimestamp())
                    goals.add(
                        SavingsGoalEntity(
                            id = id,
                            name = o.optString("name", "Goal"),
                            targetAmount = o.optDouble("targetAmount", 0.0).coerceAtLeast(1.0),
                            savedAmount = o.optDouble("savedAmount", 0.0).coerceAtLeast(0.0),
                            createdAtIso = iso,
                            epochMillis = parseIsoMillis(iso, System.currentTimeMillis() + i),
                        )
                    )
                }
            }

            dao.replaceAllData(accounts, txs, loans, goals)

            val settingsObj = data.optJSONObject("settings")
            if (settingsObj != null) {
                val linkedCandidate = settingsObj.optString("cardLinkedToAccountId", "bank")
                val safeLink = if (accounts.any { it.id == linkedCandidate }) linkedCandidate else accounts.first().id
                settingsStore.updateBudgetSettings(
                    monthlyBudget = settingsObj.optDouble("monthlyBudget", 35000.0),
                    monthlySavingsTarget = settingsObj.optDouble("monthlySavingsTarget", 8000.0),
                    manualDailyBudget = settingsObj.optDouble("dailyBudget", 900.0),
                    autoDailyBudget = settingsObj.optBoolean("autoDailyBudget", true),
                    cardLinkedToAccountId = safeLink,
                )
                val themeObj = settingsObj.optJSONObject("theme")
                if (themeObj != null) {
                    settingsStore.updateTheme(
                        photoOpacity = themeObj.optDouble("photoOpacity", 0.22).toFloat(),
                        photoBlurDp = themeObj.optDouble("photoBlur", 4.0).toFloat(),
                        audioVolume = themeObj.optDouble("audioVolume", 0.45).toFloat(),
                        audioAutoResume = themeObj.optBoolean("audioAutoResume", true),
                        soundEffectsEnabled = themeObj.optBoolean("soundEffectsEnabled", true),
                        brightnessMode = ThemeBrightnessMode.fromKey(
                            themeObj.optString("brightnessMode").ifBlank { themeObj.optString("themeMode", "system") }
                        ),
                        colorSource = ColorSource.deserialize(themeObj.optString("colorSource", "default")),
                        textScale = AppTextScale.fromKey(themeObj.optString("textScale", "normal")),
                        moreColorOptionsExpanded = themeObj.optBoolean("moreColorOptionsExpanded", false),
                    )
                }
            }
            settingsStore.setHasOnboarded(true)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseIsoMillis(iso: String, fallback: Long): Long {
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        )
        for (p in patterns) {
            try {
                val parsed = SimpleDateFormat(p, Locale.US).parse(iso)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return fallback
    }
}
