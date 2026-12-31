package com.example.fintrack.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.fintrack.data.local.entity.RecurringEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring_expenses ORDER BY nextDueDate ASC")
    fun getAllRecurring(): Flow<List<RecurringEntity>>

    @Query("SELECT * FROM recurring_expenses ORDER BY nextDueDate ASC")
    suspend fun getAllRecurringOnce(): List<RecurringEntity>

    @Query("SELECT * FROM recurring_expenses WHERE id = :id LIMIT 1")
    suspend fun getRecurringByIdOnce(id: String): RecurringEntity?

    @Query("SELECT * FROM recurring_expenses WHERE status = 'ACTIVE' ORDER BY nextDueDate ASC")
    suspend fun getActiveRecurringOnce(): List<RecurringEntity>

    @Query("SELECT * FROM recurring_expenses WHERE isActive = 1 AND status = 'ACTIVE' AND nextDueDate <= :currentTimestamp")
    suspend fun getDueRecurring(currentTimestamp: Long): List<RecurringEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurring(recurring: RecurringEntity)

    @Update
    suspend fun updateRecurring(recurring: RecurringEntity)

    @Query("DELETE FROM recurring_expenses WHERE id = :id")
    suspend fun deleteRecurringById(id: String)

    @Query("UPDATE recurring_expenses SET lastNotifiedDueDate = :dueDate, snoozedUntil = 0 WHERE id = :id")
    suspend fun markNotified(id: String, dueDate: Long)
}
