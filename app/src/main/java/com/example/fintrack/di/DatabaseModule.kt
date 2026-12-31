package com.example.fintrack.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.fintrack.data.local.dao.BudgetDao
import com.example.fintrack.data.local.dao.CategoryDao
import com.example.fintrack.data.local.dao.ExpenseDao
import com.example.fintrack.data.local.dao.RecurringDao
import com.example.fintrack.data.local.database.ExpenseDatabase
import com.example.fintrack.data.repository.TransactionRunner
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideExpenseDatabase(
        @ApplicationContext context: Context
    ): ExpenseDatabase {
        return Room.databaseBuilder(
            context,
            ExpenseDatabase::class.java,
            "fintrack_database"
        )
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7
            )
            .build()
    }

    @Provides
    @Singleton
    fun provideTransactionRunner(database: ExpenseDatabase): TransactionRunner {
        return object : TransactionRunner {
            override suspend fun <T> runInTransaction(block: suspend () -> T): T {
                return database.withTransaction(block)
            }
        }
    }

    @Provides
    fun provideExpenseDao(database: ExpenseDatabase): ExpenseDao {
        return database.expenseDao()
    }

    @Provides
    fun provideBudgetDao(database: ExpenseDatabase): BudgetDao = database.budgetDao()

    @Provides
    fun provideCategoryDao(database: ExpenseDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideRecurringDao(database: ExpenseDatabase): RecurringDao = database.recurringDao()

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS budgets (categoryKey TEXT NOT NULL, amount REAL NOT NULL, PRIMARY KEY(categoryKey))"
            )
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE expenses ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'Cash'"
            )
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS categories (id TEXT NOT NULL, name TEXT NOT NULL, colorHex TEXT NOT NULL, isIncome INTEGER NOT NULL, PRIMARY KEY(id))"
            )
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS recurring_expenses (id TEXT NOT NULL, title TEXT NOT NULL, merchant TEXT NOT NULL, category TEXT NOT NULL, amount REAL NOT NULL, isIncome INTEGER NOT NULL, paymentMethod TEXT NOT NULL, frequency TEXT NOT NULL, nextDueDate INTEGER NOT NULL, lastProcessedDate INTEGER NOT NULL, isActive INTEGER NOT NULL, PRIMARY KEY(id))"
            )
        }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE recurring_expenses ADD COLUMN currencyCode TEXT NOT NULL DEFAULT 'USD'"
            )
            db.execSQL(
                "ALTER TABLE recurring_expenses ADD COLUMN reminderLeadDays INTEGER"
            )
            db.execSQL(
                "ALTER TABLE recurring_expenses ADD COLUMN status TEXT NOT NULL DEFAULT 'ACTIVE'"
            )
            db.execSQL(
                "ALTER TABLE recurring_expenses ADD COLUMN notes TEXT NOT NULL DEFAULT ''"
            )
            db.execSQL(
                "ALTER TABLE recurring_expenses ADD COLUMN billingAnchorDay INTEGER NOT NULL DEFAULT 1"
            )
            db.execSQL(
                "ALTER TABLE recurring_expenses ADD COLUMN dueDateIso TEXT NOT NULL DEFAULT ''"
            )
            db.execSQL(
                "ALTER TABLE recurring_expenses ADD COLUMN lastPaymentId TEXT"
            )
            db.execSQL(
                "ALTER TABLE recurring_expenses ADD COLUMN lastNotifiedDueDate INTEGER NOT NULL DEFAULT 0"
            )
            db.execSQL(
                "ALTER TABLE recurring_expenses ADD COLUMN snoozedUntil INTEGER NOT NULL DEFAULT 0"
            )
            db.execSQL(
                "ALTER TABLE recurring_expenses ADD COLUMN cancelledDate INTEGER"
            )
            db.execSQL(
                "UPDATE recurring_expenses SET status = CASE WHEN isActive = 1 THEN 'ACTIVE' ELSE 'PAUSED' END"
            )
            db.execSQL(
                "UPDATE recurring_expenses SET reminderLeadDays = 1 WHERE isActive = 1"
            )
            db.execSQL(
                "UPDATE recurring_expenses SET dueDateIso = strftime('%Y-%m-%d', nextDueDate / 1000, 'unixepoch', 'localtime'), billingAnchorDay = CAST(strftime('%d', nextDueDate / 1000, 'unixepoch', 'localtime') AS INTEGER)"
            )
        }
    }

    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE recurring_expenses ADD COLUMN isFreeTrial INTEGER NOT NULL DEFAULT 0"
            )
            db.execSQL(
                "ALTER TABLE recurring_expenses ADD COLUMN trialEndsIso TEXT NOT NULL DEFAULT ''"
            )
        }
    }
}
