package com.example.fintrack.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.fintrack.data.local.entity.ExpenseEntity
import androidx.room.ColumnInfo
import kotlinx.coroutines.flow.Flow

data class CategoryTotal(
    val category: com.example.fintrack.ui.model.TransactionCategory,
    @ColumnInfo(name = "total") val total: Double
)

data class DailyTotal(
    @ColumnInfo(name = "day") val day: String,
    @ColumnInfo(name = "total") val total: Double
)

@Dao
interface ExpenseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExpenseIgnore(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: String)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun getAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE id = :id")
    fun getExpenseById(id: String): Flow<ExpenseEntity?>

    @Query("SELECT * FROM expenses WHERE timestamp BETWEEN :startTimestamp AND :endTimestamp ORDER BY timestamp DESC")
    fun getExpensesBetween(startTimestamp: Long, endTimestamp: Long): Flow<List<ExpenseEntity>>

    @Query("""
        SELECT * FROM expenses
        WHERE timestamp BETWEEN :startTimestamp AND :endTimestamp
          AND (:query = '' OR title LIKE '%' || :query || '%' OR merchant LIKE '%' || :query || '%' OR note LIKE '%' || :query || '%')
          AND (:category IS NULL OR category = :category)
          AND (:isIncome IS NULL OR isIncome = :isIncome)
        ORDER BY timestamp DESC
    """)
    fun searchExpenses(
        query: String,
        category: String?,
        isIncome: Boolean?,
        startTimestamp: Long,
        endTimestamp: Long
    ): Flow<List<ExpenseEntity>>

    @Query("""
        SELECT category, COALESCE(SUM(amount), 0.0) AS total FROM expenses
        WHERE isIncome = 0 AND timestamp BETWEEN :startTimestamp AND :endTimestamp
        GROUP BY category ORDER BY total DESC
    """)
    fun getCategoryTotals(startTimestamp: Long, endTimestamp: Long): Flow<List<CategoryTotal>>

    @Query("""
        SELECT date(timestamp / 1000, 'unixepoch', 'localtime') AS day,
               COALESCE(SUM(amount), 0.0) AS total
        FROM expenses
        WHERE isIncome = 0 AND timestamp BETWEEN :startTimestamp AND :endTimestamp
        GROUP BY day ORDER BY day
    """)
    fun getDailyTotals(startTimestamp: Long, endTimestamp: Long): Flow<List<DailyTotal>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE isIncome = 1")
    fun getTotalIncome(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE isIncome = 0")
    fun getTotalExpenses(): Flow<Double>

    @Query("SELECT COUNT(*) FROM expenses")
    suspend fun getCount(): Int

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}
