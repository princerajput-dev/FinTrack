package com.example.fintrack.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.fintrack.MainActivity
import com.example.fintrack.R
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.domain.BillingCycle
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.ui.model.formatCurrencyAmount
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SubscriptionNotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun ensureChannel() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Subscription Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Upcoming renewal alerts for your local subscriptions and bills"
        }
        manager.createNotificationChannel(channel)
    }

    fun canPostNotifications(): Boolean {
        val managerEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!managerEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Posts a calm renewal notification with Mark paid, Snooze, and Mark cancelled actions.
     * Returns true if posted, false if notifications are disabled/denied.
     */
    fun showReminder(subscription: RecurringEntity): Boolean {
        ensureChannel()
        if (!canPostNotifications()) return false

        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val dueDate = SubscriptionCalculations.dueDateOf(subscription, zoneId)
        val cycle = BillingCycle.fromString(subscription.frequency)
        val formattedAmount = formatCurrencyAmount(subscription.amount, subscription.currencyCode)

        val title = if (subscription.isFreeTrial) {
            val trialDate = SubscriptionCalculations.trialEndDateOf(subscription, zoneId) ?: dueDate
            val daysLeft = SubscriptionCalculations.daysUntilDue(trialDate, today)
            "${subscription.title} ${SubscriptionCalculations.trialPhrase(daysLeft)}"
        } else {
            val daysUntil = SubscriptionCalculations.daysUntilDue(dueDate, today)
            "${subscription.title} ${SubscriptionCalculations.renewalPhrase(daysUntil)}"
        }
        val contentText = if (subscription.isFreeTrial) {
            "Cancel before trial ends to avoid $formattedAmount ${cycle.shortInterval}"
        } else {
            "$formattedAmount · ${cycle.label} · ${subscription.paymentMethod.label}"
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SUBSCRIPTIONS, true)
            putExtra(EXTRA_SUBSCRIPTION_ID, subscription.id)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationIdFor(subscription.id),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markPaidPendingIntent = actionPendingIntent(
            action = SubscriptionActionReceiver.ACTION_MARK_PAID,
            subscription = subscription,
            requestCodeSalt = 1
        )
        val snoozePendingIntent = actionPendingIntent(
            action = SubscriptionActionReceiver.ACTION_SNOOZE,
            subscription = subscription,
            requestCodeSalt = 2
        )
        val cancelPendingIntent = actionPendingIntent(
            action = SubscriptionActionReceiver.ACTION_CANCEL,
            subscription = subscription,
            requestCodeSalt = 3
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_subscription)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "Mark paid", markPaidPendingIntent)
            .addAction(0, "Snooze", snoozePendingIntent)
            .addAction(0, "Mark cancelled", cancelPendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        return try {
            NotificationManagerCompat.from(context).notify(
                notificationIdFor(subscription.id),
                notification
            )
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun dismissReminder(subscriptionId: String) {
        NotificationManagerCompat.from(context).cancel(notificationIdFor(subscriptionId))
    }

    private fun actionPendingIntent(
        action: String,
        subscription: RecurringEntity,
        requestCodeSalt: Int
    ): PendingIntent {
        val intent = Intent(context, SubscriptionActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_SUBSCRIPTION_ID, subscription.id)
            putExtra(EXTRA_EXPECTED_DUE_DATE, subscription.nextDueDate)
        }
        val requestCode = (notificationIdFor(subscription.id) * 31) + requestCodeSalt
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_ID = "subscription_reminders"
        const val EXTRA_OPEN_SUBSCRIPTIONS = "extra_open_subscriptions"
        const val EXTRA_SUBSCRIPTION_ID = "extra_subscription_id"
        const val EXTRA_EXPECTED_DUE_DATE = "extra_expected_due_date"

        fun notificationIdFor(subscriptionId: String): Int {
            val raw = subscriptionId.hashCode()
            return if (raw == Int.MIN_VALUE) 1 else kotlin.math.abs(raw).coerceAtLeast(1)
        }
    }
}
