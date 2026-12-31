package com.example.fintrack.reminders

import com.example.fintrack.data.local.dao.RecurringDao
import com.example.fintrack.data.preferences.FinTrackPreferences
import com.example.fintrack.data.repository.ExpenseRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReminderEntryPoint {
    fun recurringDao(): RecurringDao
    fun expenseRepository(): ExpenseRepository
    fun preferences(): FinTrackPreferences
    fun notificationHelper(): SubscriptionNotificationHelper
    fun reminderScheduler(): SubscriptionReminderScheduler
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ReminderModule {
    @Binds
    @Singleton
    abstract fun bindSubscriptionReminderScheduler(
        impl: WorkManagerReminderScheduler
    ): SubscriptionReminderScheduler
}
