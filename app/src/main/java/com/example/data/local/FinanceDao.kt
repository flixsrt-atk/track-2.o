package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.model.TransactionType
import com.example.model.roundMoney
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {

    @Query("SELECT * FROM accounts ORDER BY isCore DESC, sortOrder ASC, name ASC")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY isCore DESC, sortOrder ASC, name ASC")
    suspend fun getAccountsSnapshot(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccounts(accounts: List<AccountEntity>)

    @Query("UPDATE accounts SET balance = :balance WHERE id = :id")
    suspend fun updateAccountBalance(id: String, balance: Double)

    @Query("UPDATE accounts SET name = :name WHERE id = :id")
    suspend fun renameAccount(id: String, name: String)

    @Query("DELETE FROM accounts WHERE id = :id AND isCore = 0")
    suspend fun deleteCustomAccount(id: String)

    @Query("DELETE FROM accounts")
    suspend fun clearAccounts()

    // Transactions
    @Query("SELECT * FROM transactions ORDER BY dateKey DESC, epochMillis DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateKey DESC, epochMillis DESC")
    suspend fun getTransactionsSnapshot(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: String): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId")
    suspend fun countTransactionsForAccount(accountId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(tx: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(txs: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: String)

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    // Loans
    @Query("SELECT * FROM loans ORDER BY settled ASC, dateKey DESC, epochMillis DESC")
    fun observeLoans(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans ORDER BY settled ASC, dateKey DESC, epochMillis DESC")
    suspend fun getLoansSnapshot(): List<LoanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoan(loan: LoanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoans(loans: List<LoanEntity>)

    @Query("UPDATE loans SET settled = :settled, settledAtIso = :settledAtIso WHERE id = :id")
    suspend fun updateLoanSettled(id: String, settled: Boolean, settledAtIso: String?)

    @Query("DELETE FROM loans WHERE id = :id")
    suspend fun deleteLoanById(id: String)

    @Query("DELETE FROM loans")
    suspend fun clearLoans()

    // Savings Goals
    @Query("SELECT * FROM savings_goals ORDER BY epochMillis ASC")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY epochMillis ASC")
    suspend fun getGoalsSnapshot(): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
    suspend fun getGoalById(id: String): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: SavingsGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoals(goals: List<SavingsGoalEntity>)

    @Query("UPDATE savings_goals SET savedAmount = :savedAmount WHERE id = :id")
    suspend fun updateGoalSavedAmount(id: String, savedAmount: Double)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteGoalById(id: String)

    @Query("DELETE FROM savings_goals")
    suspend fun clearGoals()

    // Atomic ledger transactions so balances never drift from entries
    @Transaction
    suspend fun recordExpense(tx: TransactionEntity) {
        val acc = getAccountById(tx.accountId) ?: return
        upsertTransaction(tx)
        updateAccountBalance(acc.id, roundMoney(acc.balance - tx.amount))
    }

    @Transaction
    suspend fun recordIncome(tx: TransactionEntity) {
        val acc = getAccountById(tx.accountId) ?: return
        upsertTransaction(tx)
        updateAccountBalance(acc.id, roundMoney(acc.balance + tx.amount))
    }

    @Transaction
    suspend fun recordTransfer(tx: TransactionEntity) {
        val from = getAccountById(tx.accountId) ?: return
        val toId = tx.toAccountId ?: return
        val to = getAccountById(toId) ?: return
        upsertTransaction(tx)
        updateAccountBalance(from.id, roundMoney(from.balance - tx.amount))
        updateAccountBalance(to.id, roundMoney(to.balance + tx.amount))
    }

    @Transaction
    suspend fun deleteTransactionAndRevert(txId: String): Boolean {
        val target = getTransactionById(txId) ?: return false
        when (TransactionType.fromKey(target.type)) {
            TransactionType.EXPENSE -> {
                getAccountById(target.accountId)?.let {
                    updateAccountBalance(it.id, roundMoney(it.balance + target.amount))
                }
            }
            TransactionType.INCOME -> {
                getAccountById(target.accountId)?.let {
                    updateAccountBalance(it.id, roundMoney(it.balance - target.amount))
                }
            }
            TransactionType.TRANSFER -> {
                getAccountById(target.accountId)?.let {
                    updateAccountBalance(it.id, roundMoney(it.balance + target.amount))
                }
                target.toAccountId?.let { toId ->
                    getAccountById(toId)?.let {
                        updateAccountBalance(it.id, roundMoney(it.balance - target.amount))
                    }
                }
            }
        }
        deleteTransactionById(txId)
        return true
    }

    @Transaction
    suspend fun depositToGoal(goalId: String, amount: Double, sourceAccountId: String?, tx: TransactionEntity?) {
        val goal = getGoalById(goalId) ?: return
        updateGoalSavedAmount(goalId, roundMoney(goal.savedAmount + amount))
        if (sourceAccountId != null && tx != null) {
            getAccountById(sourceAccountId)?.let { acc ->
                updateAccountBalance(acc.id, roundMoney(acc.balance - amount))
                upsertTransaction(tx)
            }
        }
    }

    @Transaction
    suspend fun replaceAllData(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        loans: List<LoanEntity>,
        goals: List<SavingsGoalEntity>,
    ) {
        clearTransactions()
        clearLoans()
        clearGoals()
        clearAccounts()
        upsertAccounts(accounts)
        upsertTransactions(transactions)
        upsertLoans(loans)
        upsertGoals(goals)
    }
}
