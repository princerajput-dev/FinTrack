package com.example.fintrack

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fintrack.data.local.database.ExpenseDatabase
import com.example.fintrack.data.local.entity.ExpenseEntity
import com.example.fintrack.ui.model.TransactionCategory
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExpenseDaoTest {
    private lateinit var database: ExpenseDatabase

    @Before
    fun createDatabase() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, ExpenseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun dateSearchAndAggregateQueriesRespectTheRequestedRange() = runBlocking {
        val start = LocalDate.of(2026, 3, 1).atStartOfDay(ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        val end = LocalDate.of(2026, 3, 31).plusDays(1)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
        database.expenseDao().insertExpenses(
            listOf(
                expense("coffee", "Morning coffee", "Corner Cafe", TransactionCategory.Food, 8.0, start),
                expense("book", "Book", "Bookshop", TransactionCategory.Shopping, 20.0, start + 86_400_000),
                expense("old", "Old coffee", "Corner Cafe", TransactionCategory.Food, 40.0, start - 1)
            )
        )

        val results = database.expenseDao()
            .searchExpenses("cafe", null, false, start, end)
            .first()
        val categoryTotals = database.expenseDao().getCategoryTotals(start, end).first()
        val dailyTotals = database.expenseDao().getDailyTotals(start, end).first()

        assertEquals(listOf("coffee"), results.map { it.id })
        assertEquals(2, categoryTotals.size)
        assertEquals(8.0, categoryTotals.first { it.category == TransactionCategory.Food }.total, 0.0)
        assertEquals(2, dailyTotals.size)
    }

    private fun expense(
        id: String,
        title: String,
        merchant: String,
        category: TransactionCategory,
        amount: Double,
        timestamp: Long
    ) = ExpenseEntity(
        id = id,
        title = title,
        merchant = merchant,
        shortDate = "",
        fullDate = "",
        amount = amount,
        category = category,
        isIncome = false,
        timestamp = timestamp
    )
}
