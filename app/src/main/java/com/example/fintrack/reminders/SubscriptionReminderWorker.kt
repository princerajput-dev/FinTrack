package com.example.fintrack.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.fintrack.domain.SubscriptionCalculations
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId

class SubscriptionReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            ReminderEntryPoint::class.java
        )
        val recurringDao = entryPoint.recurringDao()
        val preferences = entryPoint.preferences()
        val notificationHelper = entryPoint.notificationHelper()
        val scheduler = entryPoint.reminderScheduler()

        val subscriptionId = inputData.getString(WorkManagerReminderScheduler.KEY_SUBSCRIPTION_ID)
        val now = Instant.now()
        val zoneId = ZoneId.systemDefault()
        val hour = preferences.reminderHour.first()
        val minute = preferences.reminderMinute.first()

        if (subscriptionId.isNullOrBlank()) {
            // Periodic or post-boot/timezone reconciliation pass.
            val all = recurringDao.getAllRecurringOnce()
            for (subscription in all) {
                if (SubscriptionCalculations.isDueForNotification(subscription, now, zoneId, hour, minute)) {
                    val posted = notificationHelper.showReminder(subscription)
                    if (posted) {
                        recurringDao.markNotified(subscription.id, subscription.nextDueDate)
                    }
                }
            }
            scheduler.reconcileAll()
            return Result.success()
        }

        val current = recurringDao.getRecurringByIdOnce(subscriptionId) ?: return Result.success()
        if (!SubscriptionCalculations.isDueForNotification(current, now, zoneId, hour, minute)) {
            // Not due yet (e.g., due date or preferred reminder time changed); reschedule cleanly.
            scheduler.schedule(current)
            return Result.success()
        }

        val posted = notificationHelper.showReminder(current)
        if (posted) {
            recurringDao.markNotified(current.id, current.nextDueDate)
        }
        return Result.success()
    }
}
