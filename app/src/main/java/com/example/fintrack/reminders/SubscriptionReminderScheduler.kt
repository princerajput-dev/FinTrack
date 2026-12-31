package com.example.fintrack.reminders

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.fintrack.data.local.dao.RecurringDao
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.data.preferences.FinTrackPreferences
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.widget.RenewalsWidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

interface SubscriptionReminderScheduler {
    suspend fun schedule(subscription: RecurringEntity)
    fun cancel(subscriptionId: String)
    suspend fun reconcileAll()
    fun enqueueReconcileAll()
    fun ensurePeriodicReconciliation()
}

@Singleton
class WorkManagerReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val recurringDao: RecurringDao,
    private val preferences: FinTrackPreferences
) : SubscriptionReminderScheduler {

    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    override suspend fun schedule(subscription: RecurringEntity) {
        val hour = preferences.reminderHour.first()
        val minute = preferences.reminderMinute.first()
        val delay = SubscriptionCalculations.delayUntilReminder(
            subscription = subscription,
            now = Instant.now(),
            zoneId = ZoneId.systemDefault(),
            hourOfDay = hour,
            minute = minute
        )
        if (delay == null) {
            cancel(subscription.id)
            return
        }

        val inputData = Data.Builder()
            .putString(KEY_SUBSCRIPTION_ID, subscription.id)
            .build()

        val request = OneTimeWorkRequestBuilder<SubscriptionReminderWorker>()
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .addTag(TAG_SUBSCRIPTION_REMINDER)
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(subscription.id),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun cancel(subscriptionId: String) {
        workManager.cancelUniqueWork(uniqueWorkName(subscriptionId))
    }

    override suspend fun reconcileAll() {
        val all = recurringDao.getAllRecurringOnce()
        val now = Instant.now()
        val zoneId = ZoneId.systemDefault()
        val hour = preferences.reminderHour.first()
        val minute = preferences.reminderMinute.first()
        all.forEach { subscription ->
            val delay = SubscriptionCalculations.delayUntilReminder(
                subscription = subscription,
                now = now,
                zoneId = zoneId,
                hourOfDay = hour,
                minute = minute
            )
            if (delay == null) {
                cancel(subscription.id)
            } else {
                val inputData = Data.Builder()
                    .putString(KEY_SUBSCRIPTION_ID, subscription.id)
                    .build()
                val request = OneTimeWorkRequestBuilder<SubscriptionReminderWorker>()
                    .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
                    .setInputData(inputData)
                    .addTag(TAG_SUBSCRIPTION_REMINDER)
                    .build()
                workManager.enqueueUniqueWork(
                    uniqueWorkName(subscription.id),
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }
        ensurePeriodicReconciliation()
        RenewalsWidgetUpdater.refreshAll(context)
    }

    override fun enqueueReconcileAll() {
        val request = OneTimeWorkRequestBuilder<SubscriptionReminderWorker>()
            .addTag(TAG_RECONCILE)
            .build()
        workManager.enqueueUniqueWork(
            WORK_NAME_RECONCILE_NOW,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun ensurePeriodicReconciliation() {
        val periodic = PeriodicWorkRequestBuilder<SubscriptionReminderWorker>(24, TimeUnit.HOURS)
            .addTag(TAG_RECONCILE)
            .build()
        workManager.enqueueUniquePeriodicWork(
            WORK_NAME_PERIODIC_RECONCILE,
            ExistingPeriodicWorkPolicy.KEEP,
            periodic
        )
    }

    companion object {
        const val KEY_SUBSCRIPTION_ID = "subscription_id"
        const val TAG_SUBSCRIPTION_REMINDER = "subscription_reminder"
        const val TAG_RECONCILE = "subscription_reconcile"
        const val WORK_NAME_RECONCILE_NOW = "sub_reconcile_now"
        const val WORK_NAME_PERIODIC_RECONCILE = "sub_periodic_reconcile"

        fun uniqueWorkName(subscriptionId: String): String = "sub_reminder_$subscriptionId"
    }
}
