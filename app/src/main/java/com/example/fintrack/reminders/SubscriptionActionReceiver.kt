package com.example.fintrack.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SubscriptionActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val subscriptionId = intent.getStringExtra(SubscriptionNotificationHelper.EXTRA_SUBSCRIPTION_ID)
            ?: return
        val expectedDueDate = intent.getLongExtra(SubscriptionNotificationHelper.EXTRA_EXPECTED_DUE_DATE, -1L)
            .takeIf { it > 0L }

        val pendingResult = goAsync()
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ReminderEntryPoint::class.java
        )

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repository = entryPoint.expenseRepository()
                val scheduler = entryPoint.reminderScheduler()
                val notificationHelper = entryPoint.notificationHelper()

                when (action) {
                    ACTION_MARK_PAID -> {
                        val recorded = repository.markSubscriptionPaid(
                            id = subscriptionId,
                            expectedDueDateMillis = expectedDueDate
                        )
                        notificationHelper.dismissReminder(subscriptionId)
                        if (recorded) {
                            repository.getRecurringById(subscriptionId)?.let { scheduler.schedule(it) }
                        }
                    }

                    ACTION_SNOOZE -> {
                        val updated = repository.snoozeSubscription(subscriptionId)
                        notificationHelper.dismissReminder(subscriptionId)
                        if (updated != null) {
                            scheduler.schedule(updated)
                        }
                    }

                    ACTION_CANCEL -> {
                        repository.cancelSubscription(subscriptionId)
                        notificationHelper.dismissReminder(subscriptionId)
                        scheduler.cancel(subscriptionId)
                    }
                }
                com.example.fintrack.widget.RenewalsWidgetUpdater.refreshAll(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_PAID = "com.example.fintrack.action.MARK_PAID"
        const val ACTION_SNOOZE = "com.example.fintrack.action.SNOOZE"
        const val ACTION_CANCEL = "com.example.fintrack.action.CANCEL"
    }
}
