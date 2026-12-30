package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AccountBucket
import com.example.model.AccountKind
import com.example.model.LoanDirection
import com.example.model.LoanEntry
import com.example.model.SavingsGoal
import com.example.model.TransactionItem
import com.example.model.TransactionType

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val balance: Double,
    val isCore: Boolean,
    val kind: String,
    val sortOrder: Int = 0,
) {
    fun toModel(): AccountBucket = AccountBucket(
        id = id,
        name = name,
        balance = balance,
        isCore = isCore,
        kind = AccountKind.fromKey(kind),
    )

    companion object {
        fun fromModel(model: AccountBucket, sortOrder: Int = 0): AccountEntity = AccountEntity(
            id = model.id,
            name = model.name,
            balance = model.balance,
            isCore = model.isCore,
            kind = model.kind.key,
            sortOrder = sortOrder,
        )
    }
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String,
    val amount: Double,
    val accountId: String,
    val toAccountId: String?,
    val viaLabel: String?,
    val category: String,
    val note: String,
    val createdAtIso: String,
    val dateKey: String,
    val epochMillis: Long,
) {
    fun toModel(): TransactionItem = TransactionItem(
        id = id,
        type = TransactionType.fromKey(type),
        amount = amount,
        accountId = accountId,
        toAccountId = toAccountId,
        viaLabel = viaLabel,
        category = category,
        note = note,
        createdAtIso = createdAtIso,
        dateKey = dateKey,
    )

    companion object {
        fun fromModel(model: TransactionItem, epochMillis: Long = System.currentTimeMillis()): TransactionEntity =
            TransactionEntity(
                id = model.id,
                type = model.type.key,
                amount = model.amount,
                accountId = model.accountId,
                toAccountId = model.toAccountId,
                viaLabel = model.viaLabel,
                category = model.category,
                note = model.note,
                createdAtIso = model.createdAtIso,
                dateKey = model.dateKey,
                epochMillis = epochMillis,
            )
    }
}

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey val id: String,
    val personName: String,
    val direction: String,
    val amount: Double,
    val note: String,
    val dateKey: String,
    val settled: Boolean,
    val settledAtIso: String?,
    val createdAtIso: String,
    val epochMillis: Long,
) {
    fun toModel(): LoanEntry = LoanEntry(
        id = id,
        personName = personName,
        direction = LoanDirection.fromKey(direction),
        amount = amount,
        note = note,
        dateKey = dateKey,
        settled = settled,
        settledAtIso = settledAtIso,
        createdAtIso = createdAtIso,
    )

    companion object {
        fun fromModel(model: LoanEntry, epochMillis: Long = System.currentTimeMillis()): LoanEntity =
            LoanEntity(
                id = model.id,
                personName = model.personName,
                direction = model.direction.key,
                amount = model.amount,
                note = model.note,
                dateKey = model.dateKey,
                settled = model.settled,
                settledAtIso = model.settledAtIso,
                createdAtIso = model.createdAtIso,
                epochMillis = epochMillis,
            )
    }
}

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double,
    val createdAtIso: String,
    val epochMillis: Long,
) {
    fun toModel(): SavingsGoal = SavingsGoal(
        id = id,
        name = name,
        targetAmount = targetAmount,
        savedAmount = savedAmount,
        createdAtIso = createdAtIso,
    )

    companion object {
        fun fromModel(model: SavingsGoal, epochMillis: Long = System.currentTimeMillis()): SavingsGoalEntity =
            SavingsGoalEntity(
                id = model.id,
                name = model.name,
                targetAmount = model.targetAmount,
                savedAmount = model.savedAmount,
                createdAtIso = model.createdAtIso,
                epochMillis = epochMillis,
            )
    }
}
