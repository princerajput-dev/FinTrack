package com.example.fintrack

import android.app.Application
import com.example.fintrack.reminders.SubscriptionNotificationHelper
import com.example.fintrack.reminders.SubscriptionReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class FinTrackApplication : Application() {
    @Inject
    lateinit var notificationHelper: SubscriptionNotificationHelper

    @Inject
    lateinit var reminderScheduler: SubscriptionReminderScheduler

    override fun onCreate() {
        super.onCreate()
        notificationHelper.ensureChannel()
        reminderScheduler.ensurePeriodicReconciliation()
    }
}
