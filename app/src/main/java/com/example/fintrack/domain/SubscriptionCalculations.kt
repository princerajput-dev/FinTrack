package com.example.fintrack.domain

import com.example.fintrack.data.local.entity.RecurringEntity
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

enum class BillingCycle(val label: String, val shortInterval: String) {
    WEEKLY("Weekly", "/wk"),
    MONTHLY("Monthly", "/mo"),
    YEARLY("Yearly", "/yr");

    companion object {
        fun fromString(raw: String): BillingCycle =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: MONTHLY
    }
}

enum class SubscriptionStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    CANCELLED("Cancelled");

    companion object {
        fun fromString(raw: String): SubscriptionStatus =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: ACTIVE
    }
}

enum class ReminderLeadTime(val daysBefore: Int?, val label: String) {
    OFF(null, "Off"),
    SAME_DAY(0, "Same day"),
    ONE_DAY(1, "1 day before"),
    THREE_DAYS(3, "3 days before"),
    SEVEN_DAYS(7, "7 days before");

    companion object {
        fun fromDays(days: Int?): ReminderLeadTime =
            entries.firstOrNull { it.daysBefore == days } ?: ONE_DAY
    }
}

object SubscriptionCalculations {
    const val DEFAULT_REMINDER_HOUR = 9
    const val DEFAULT_REMINDER_MINUTE = 0
    private val ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE

    fun localDateToIso(date: LocalDate): String = date.format(ISO_DATE)

    fun parseIsoDate(iso: String): LocalDate? =
        if (iso.isBlank()) null else runCatching { LocalDate.parse(iso.trim(), ISO_DATE) }.getOrNull()

    fun epochMillisToLocalDate(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()

    fun localDateToEpochMillis(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zoneId).toInstant().toEpochMilli()

    /**
     * Resolves a subscription's calendar due date safely across timezone changes.
     * Prefers the stored ISO local date string; falls back to epoch millis in [zoneId].
     */
    fun dueDateOf(subscription: RecurringEntity, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        parseIsoDate(subscription.dueDateIso) ?: epochMillisToLocalDate(subscription.nextDueDate, zoneId)

    /**
     * Resolves the effective trial end date when [RecurringEntity.isFreeTrial] is true.
     * Falls back to [dueDateOf] if no separate trial end date was set.
     */
    fun trialEndDateOf(subscription: RecurringEntity, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate? {
        if (!subscription.isFreeTrial) return null
        return parseIsoDate(subscription.trialEndsIso) ?: dueDateOf(subscription, zoneId)
    }

    /**
     * Date used for reminder scheduling: the trial end date during a free trial,
     * otherwise the next expected charge date.
     */
    fun reminderReferenceDate(subscription: RecurringEntity, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        trialEndDateOf(subscription, zoneId) ?: dueDateOf(subscription, zoneId)

    fun effectiveAnchorDay(subscription: RecurringEntity, zoneId: ZoneId = ZoneId.systemDefault()): Int {
        val raw = subscription.billingAnchorDay
        return if (raw in 1..31) raw else dueDateOf(subscription, zoneId).dayOfMonth
    }

    /**
     * Advances a billing date by one cycle while preserving the original anchor day of month
     * (e.g., Jan 31 -> Feb 28/29 -> Mar 31 -> Apr 30).
     */
    fun advanceDueDate(
        currentDate: LocalDate,
        cycle: BillingCycle,
        anchorDay: Int = currentDate.dayOfMonth
    ): LocalDate {
        val safeAnchor = anchorDay.coerceIn(1, 31)
        return when (cycle) {
            BillingCycle.WEEKLY -> currentDate.plusWeeks(1)
            BillingCycle.MONTHLY -> {
                val nextMonth = YearMonth.from(currentDate).plusMonths(1)
                nextMonth.atDay(safeAnchor.coerceIn(1, nextMonth.lengthOfMonth()))
            }
            BillingCycle.YEARLY -> {
                val nextMonth = YearMonth.of(currentDate.year + 1, currentDate.month)
                nextMonth.atDay(safeAnchor.coerceIn(1, nextMonth.lengthOfMonth()))
            }
        }
    }

    fun monthlyEquivalent(amount: Double, cycle: BillingCycle): Double {
        if (!amount.isFinite() || amount <= 0.0) return 0.0
        return when (cycle) {
            BillingCycle.WEEKLY -> amount * 52.0 / 12.0
            BillingCycle.MONTHLY -> amount
            BillingCycle.YEARLY -> amount / 12.0
        }
    }

    /**
     * Groups expected monthly recurring expense spend by currency code so currencies are never
     * silently added together as if they had a 1:1 exchange rate.
     */
    fun expectedMonthlySpendByCurrency(items: List<RecurringEntity>): Map<String, Double> {
        return items
            .asSequence()
            .filter { SubscriptionStatus.fromString(it.status) == SubscriptionStatus.ACTIVE && !it.isIncome }
            .groupBy { it.currencyCode.uppercase() }
            .mapValues { (_, group) ->
                group.sumOf { item ->
                    monthlyEquivalent(item.amount, BillingCycle.fromString(item.frequency))
                }
            }
    }

    /**
     * Sums active expense charges whose due date falls within [0, days] days from [today],
     * grouped by currency code. Excludes paused, cancelled, and overdue items already past due.
     */
    fun expectedDueWithinDaysByCurrency(
        items: List<RecurringEntity>,
        days: Long = 7L,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Map<String, Double> {
        val windowEnd = today.plusDays(days.coerceAtLeast(0L))
        return items
            .asSequence()
            .filter { SubscriptionStatus.fromString(it.status) == SubscriptionStatus.ACTIVE && !it.isIncome }
            .filter { item ->
                val due = dueDateOf(item, zoneId)
                !due.isBefore(today) && !due.isAfter(windowEnd)
            }
            .groupBy { it.currencyCode.uppercase() }
            .mapValues { (_, group) -> group.sumOf { it.amount } }
    }

    fun daysUntilDue(
        dueDate: LocalDate,
        today: LocalDate = LocalDate.now()
    ): Long = ChronoUnit.DAYS.between(today, dueDate)

    fun renewalTimingLabel(daysUntil: Long): String = when {
        daysUntil < -1L -> "Overdue ${-daysUntil}d"
        daysUntil == -1L -> "Overdue 1d"
        daysUntil == 0L -> "Due today"
        daysUntil == 1L -> "Due tomorrow"
        else -> "In ${daysUntil}d"
    }

    fun trialTimingLabel(daysUntilTrialEnd: Long): String = when {
        daysUntilTrialEnd < 0L -> "Trial ended"
        daysUntilTrialEnd == 0L -> "Trial ends today"
        daysUntilTrialEnd == 1L -> "Trial ends tomorrow"
        else -> "Trial · ${daysUntilTrialEnd}d left"
    }

    fun isTrialUrgent(daysUntilTrialEnd: Long): Boolean = daysUntilTrialEnd <= 3L

    fun renewalPhrase(daysUntil: Long): String = when {
        daysUntil < -1L -> "was due ${-daysUntil} days ago"
        daysUntil == -1L -> "was due yesterday"
        daysUntil == 0L -> "renews today"
        daysUntil == 1L -> "renews tomorrow"
        else -> "renews in $daysUntil days"
    }

    fun trialPhrase(daysUntil: Long): String = when {
        daysUntil < -1L -> "trial ended ${-daysUntil} days ago"
        daysUntil == -1L -> "trial ended yesterday"
        daysUntil == 0L -> "trial ends today"
        daysUntil == 1L -> "trial ends tomorrow"
        else -> "trial ends in $daysUntil days"
    }

    fun isUrgent(daysUntil: Long): Boolean = daysUntil <= 1L

    fun formatReminderTime(hour: Int, minute: Int): String {
        val time = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        return time.format(DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.US))
    }

    /**
     * Computes the local reminder timestamp for a billing due date and lead time.
     * Returns null when reminders are turned off.
     */
    fun reminderTriggerInstant(
        dueDate: LocalDate,
        leadTime: ReminderLeadTime,
        zoneId: ZoneId = ZoneId.systemDefault(),
        hourOfDay: Int = DEFAULT_REMINDER_HOUR,
        minute: Int = DEFAULT_REMINDER_MINUTE
    ): Instant? {
        val daysBefore = leadTime.daysBefore ?: return null
        val reminderDate = dueDate.minusDays(daysBefore.toLong())
        return ZonedDateTime.of(
            reminderDate,
            LocalTime.of(hourOfDay.coerceIn(0, 23), minute.coerceIn(0, 59)),
            zoneId
        ).toInstant()
    }

    /**
     * Returns the next instant when a reminder should fire, honoring any active snooze.
     * Returns null if the subscription is not active, reminders are off, or this cycle
     * has already been notified (and is not currently snoozed).
     */
    fun nextReminderInstant(
        subscription: RecurringEntity,
        zoneId: ZoneId = ZoneId.systemDefault(),
        hourOfDay: Int = DEFAULT_REMINDER_HOUR,
        minute: Int = DEFAULT_REMINDER_MINUTE
    ): Instant? {
        if (SubscriptionStatus.fromString(subscription.status) != SubscriptionStatus.ACTIVE) {
            return null
        }
        val leadTime = ReminderLeadTime.fromDays(subscription.reminderLeadDays)
        if (leadTime == ReminderLeadTime.OFF) {
            return null
        }
        if (subscription.snoozedUntil > 0L) {
            return Instant.ofEpochMilli(subscription.snoozedUntil)
        }
        if (subscription.lastNotifiedDueDate == subscription.nextDueDate && subscription.lastNotifiedDueDate > 0L) {
            return null
        }
        val referenceDate = reminderReferenceDate(subscription, zoneId)
        return reminderTriggerInstant(referenceDate, leadTime, zoneId, hourOfDay, minute)
    }

    fun isDueForNotification(
        subscription: RecurringEntity,
        now: Instant,
        zoneId: ZoneId = ZoneId.systemDefault(),
        hourOfDay: Int = DEFAULT_REMINDER_HOUR,
        minute: Int = DEFAULT_REMINDER_MINUTE
    ): Boolean {
        val trigger = nextReminderInstant(subscription, zoneId, hourOfDay, minute) ?: return false
        return !now.isBefore(trigger)
    }

    fun delayUntilReminder(
        subscription: RecurringEntity,
        now: Instant,
        zoneId: ZoneId = ZoneId.systemDefault(),
        hourOfDay: Int = DEFAULT_REMINDER_HOUR,
        minute: Int = DEFAULT_REMINDER_MINUTE
    ): Duration? {
        val trigger = nextReminderInstant(subscription, zoneId, hourOfDay, minute) ?: return null
        val millis = Duration.between(now, trigger).toMillis().coerceAtLeast(0L)
        return Duration.ofMillis(millis)
    }

    /**
     * Calculates a snooze target without altering the subscription's billing due date.
     * If due today or overdue, snoozes 4 hours forward. If due in the future, snoozes
     * until tomorrow at the user's preferred reminder time.
     */
    fun calculateSnoozeUntil(
        dueDate: LocalDate,
        now: Instant,
        zoneId: ZoneId = ZoneId.systemDefault(),
        hourOfDay: Int = DEFAULT_REMINDER_HOUR,
        minute: Int = DEFAULT_REMINDER_MINUTE
    ): Instant {
        val today = now.atZone(zoneId).toLocalDate()
        return if (!dueDate.isAfter(today)) {
            now.plus(Duration.ofHours(4))
        } else {
            val tomorrowTarget = ZonedDateTime.of(
                today.plusDays(1),
                LocalTime.of(hourOfDay.coerceIn(0, 23), minute.coerceIn(0, 59)),
                zoneId
            ).toInstant()
            if (tomorrowTarget.isAfter(now)) tomorrowTarget else now.plus(Duration.ofHours(4))
        }
    }

    /**
     * Deterministic payment transaction ID so repeated Mark Paid taps or worker retries
     * cannot produce duplicate expense rows for the same billing cycle.
     */
    fun paymentTransactionId(subscriptionId: String, dueDateIso: String, dueDateMillis: Long): String {
        val cycleKey = dueDateIso.ifBlank { dueDateMillis.toString() }
        return "subpay_${subscriptionId}_$cycleKey"
    }

    fun initialsFor(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
        }
    }
}
