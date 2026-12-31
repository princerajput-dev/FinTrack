package com.example.fintrack

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fintrack.data.local.database.ExpenseDatabase
import com.example.fintrack.di.DatabaseModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {

    private val testDbName = "migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ExpenseDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate5To6_preservesExpensesAndMigratesRecurringSubscriptions() {
        val dueMillis = LocalDate.of(2026, 5, 31)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        helper.createDatabase(testDbName, 5).apply {
            execSQL(
                """
                INSERT INTO expenses (id, title, merchant, shortDate, fullDate, amount, category, isIncome, paymentMethod, note, timestamp)
                VALUES ('exp_1', 'Groceries', 'Market', 'May 1', 'May 1, 2026', 42.5, 'Food', 0, 'CreditCard', 'Weekly shop', 1777593600000)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO recurring_expenses (id, title, merchant, category, amount, isIncome, paymentMethod, frequency, nextDueDate, lastProcessedDate, isActive)
                VALUES ('rec_active', 'Netflix', 'Netflix', 'Subscriptions', 15.99, 0, 'CreditCard', 'MONTHLY', $dueMillis, 0, 1)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO recurring_expenses (id, title, merchant, category, amount, isIncome, paymentMethod, frequency, nextDueDate, lastProcessedDate, isActive)
                VALUES ('rec_paused', 'Gym', 'Gym', 'Health', 30.0, 0, 'DebitCard', 'MONTHLY', $dueMillis, 0, 0)
                """.trimIndent()
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(testDbName, 6, true, DatabaseModule.MIGRATION_5_6)

        migrated.query("SELECT id, title, amount FROM expenses").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("exp_1", cursor.getString(0))
            assertEquals("Groceries", cursor.getString(1))
            assertEquals(42.5, cursor.getDouble(2), 0.001)
        }

        migrated.query("SELECT id, status, currencyCode, reminderLeadDays, billingAnchorDay, dueDateIso FROM recurring_expenses ORDER BY id").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("rec_active", cursor.getString(0))
            assertEquals("ACTIVE", cursor.getString(1))
            assertEquals("USD", cursor.getString(2))
            assertEquals(1, cursor.getInt(3))
            assertEquals(31, cursor.getInt(4))
            assertEquals("2026-05-31", cursor.getString(5))

            assertTrue(cursor.moveToNext())
            assertEquals("rec_paused", cursor.getString(0))
            assertEquals("PAUSED", cursor.getString(1))
            assertEquals("USD", cursor.getString(2))
            assertTrue(cursor.isNull(3))
        }

        migrated.close()
    }

    @Test
    fun migrate6To7_preservesRowsAndDefaultsFreeTrialColumns() {
        val dueMillis = LocalDate.of(2026, 7, 1)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        helper.createDatabase("migration-test-6-7", 6).apply {
            execSQL(
                """
                INSERT INTO recurring_expenses (id, title, merchant, category, amount, isIncome, paymentMethod, frequency, nextDueDate, lastProcessedDate, isActive, currencyCode, reminderLeadDays, status, notes, billingAnchorDay, dueDateIso, lastPaymentId, lastNotifiedDueDate, snoozedUntil, cancelledDate)
                VALUES ('rec_6', 'Music', 'Music', 'Subscriptions', 10.99, 0, 'CreditCard', 'MONTHLY', $dueMillis, 0, 1, 'USD', 1, 'ACTIVE', '', 1, '2026-07-01', NULL, 0, 0, NULL)
                """.trimIndent()
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate("migration-test-6-7", 7, true, DatabaseModule.MIGRATION_6_7)
        migrated.query("SELECT id, title, isFreeTrial, trialEndsIso FROM recurring_expenses").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("rec_6", cursor.getString(0))
            assertEquals("Music", cursor.getString(1))
            assertEquals(0, cursor.getInt(2))
            assertEquals("", cursor.getString(3))
        }
        migrated.close()
    }
}
