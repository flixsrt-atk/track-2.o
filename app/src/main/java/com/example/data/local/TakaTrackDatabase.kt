package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        TransactionEntity::class,
        LoanEntity::class,
        SavingsGoalEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class TakaTrackDatabase : RoomDatabase() {
    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: TakaTrackDatabase? = null

        fun getInstance(context: Context): TakaTrackDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TakaTrackDatabase::class.java,
                    "takatrack.db",
                ).build().also { INSTANCE = it }
            }
    }
}
