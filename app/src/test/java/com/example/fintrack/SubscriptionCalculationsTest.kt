package com.example.fintrack

import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.domain.BillingCycle
import com.example.fintrack.domain.ReminderLeadTime
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.domain.SubscriptionStatus
import com.example.fintrack.ui.model.TransactionCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class SubscriptionCalculationsTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun monthlyAdvancePreservesEndOfMonthAnchorAcrossShortMonths() {
        val jan31 = LocalDate.of(2025, 1, 31)
        val feb28 = SubscriptionCalculations.advanceDueDate(jan31, BillingCycle.MONTHLY, anchorDay = 31)
        val mar31 = SubscriptionCalculations.advanceDueDate(feb28, BillingCycle.MONTHLY, anchorDay = 31)
        val apr30 = SubscriptionCalculations.advanceDueDate(mar31, BillingCycle.MONTHLY, anchorDay = 31)
        val may31 = SubscriptionCalculations.advanceDueDate(apr30, BillingCycle.MONTHLY, anchorDay = 31)

        assertEquals(LocalDate.of(2025, 2, 28), feb28)
        assertEquals(LocalDate.of(2025, 3, 31), mar31)
        assertEquals(LocalDate.of(2025, 4, 30), apr30)
        assertEquals(LocalDate.of(2025, 5, 31), may31)
    }

    @Test
    fun monthlyAdvanceHandlesLeapYearFebruary() {
        val jan31 = LocalDate.of(2024, 1, 31)
        val feb29 = SubscriptionCalculations.advanceDueDate(jan31, BillingCycle.MONTHLY, anchorDay = 31)
        val mar31 = SubscriptionCalculations.advanceDueDate(feb29, BillingCycle.MONTHLY, anchorDay = 31)

        assertEquals(LocalDate.of(2024, 2, 29), feb29)
        assertEquals(LocalDate.of(2024, 3, 31), mar31)
    }

    @Test
    fun monthlyAdvancePreserves29thAnd30thAnchor() {
        val jan30 = LocalDate.of(2025, 1, 30)
        val feb28 = SubscriptionCalculations.advanceDueDate(jan30, BillingCycle.MONTHLY, anchorDay = 30)
        val mar30 = SubscriptionCalculations.advanceDueDate(feb28, BillingCycle.MONTHLY, anchorDay = 30)
        assertEquals(LocalDate.of(2025, 2, 28), feb28)
        assertEquals(LocalDate.of(2025, 3, 30), mar30)

        val jan29 = LocalDate.of(2025, 1, 29)
        val feb28For29 = SubscriptionCalculations.advanceDueDate(jan29, BillingCycle.MONTHLY, anchorDay = 29)
        val mar29 = SubscriptionCalculations.advanceDueDate(feb28For29, BillingCycle.MONTHLY, anchorDay = 29)
        assertEquals(LocalDate.of(2025, 2, 28), feb28For29)
        assertEquals(LocalDate.of(2025, 3, 29), mar29)
    }

    @Test
    fun yearlyAdvanceHandlesLeapDay() {
        val leapDay = LocalDate.of(2024, 2, 29)
        val nextYear = SubscriptionCalculations.advanceDueDate(leapDay, BillingCycle.YEARLY, anchorDay = 29)
        assertEquals(LocalDate.of(2025, 2, 28), nextYear)
    }

    @Test
    fun weeklyAdvanceMovesSevenDaysForward() {
        val date = LocalDate.of(2025, 12, 29)
        val next = SubscriptionCalculations.advanceDueDate(date, BillingCycle.WEEKLY, anchorDay = 29)
        assertEquals(LocalDate.of(2026, 1, 5), next)
    }

    @Test
    fun monthlyEquivalentCalculatesCorrectlyByFrequency() {
        assertEquals(12.0, SubscriptionCalculations.monthlyEquivalent(12.0, BillingCycle.MONTHLY), 0.001)
        assertEquals(10.0, SubscriptionCalculations.monthlyEquivalent(120.0, BillingCycle.YEARLY), 0.001)
        assertEquals(52.0 / 12.0 * 10.0, SubscriptionCalculations.monthlyEquivalent(10.0, BillingCycle.WEEKLY), 0.001)
    }

    @Test
    fun expectedMonthlySpendExcludesPausedCancelledAndSeparatesCurrencies() {
        val items = listOf(
            sub("1", 10.0, "USD", "MONTHLY", SubscriptionStatus.ACTIVE),
            sub("2", 120.0, "USD", "YEARLY", SubscriptionStatus.ACTIVE),
            sub("3", 500.0, "INR", "MONTHLY", SubscriptionStatus.ACTIVE),
            sub("4", 99.0, "USD", "MONTHLY", SubscriptionStatus.PAUSED),
            sub("5", 50.0, "USD", "MONTHLY", SubscriptionStatus.CANCELLED),
            sub("6", 1000.0, "USD", "MONTHLY", SubscriptionStatus.ACTIVE, isIncome = true)
        )

        val spendByCurrency = SubscriptionCalculations.expectedMonthlySpendByCurrency(items)
        assertEquals(2, spendByCurrency.size)
        assertEquals(20.0, spendByCurrency["USD"]!!, 0.001)
        assertEquals(500.0, spendByCurrency["INR"]!!, 0.001)
    }

    @Test
    fun reminderLeadTimesProduceExpectedTriggerDates() {
        val dueDate = LocalDate.of(2026, 6, 15)
        assertNull(SubscriptionCalculations.reminderTriggerInstant(dueDate, ReminderLeadTime.OFF, utc))
        assertEquals(
            ZonedDateTime.of(2026, 6, 15, 9, 0, 0, 0, utc).toInstant(),
            SubscriptionCalculations.reminderTriggerInstant(dueDate, ReminderLeadTime.SAME_DAY, utc)
        )
        assertEquals(
            ZonedDateTime.of(2026, 6, 14, 9, 0, 0, 0, utc).toInstant(),
            SubscriptionCalculations.reminderTriggerInstant(dueDate, ReminderLeadTime.ONE_DAY, utc)
        )
        assertEquals(
            ZonedDateTime.of(2026, 6, 12, 9, 0, 0, 0, utc).toInstant(),
            SubscriptionCalculations.reminderTriggerInstant(dueDate, ReminderLeadTime.THREE_DAYS, utc)
        )
        assertEquals(
            ZonedDateTime.of(2026, 6, 8, 9, 0, 0, 0, utc).toInstant(),
            SubscriptionCalculations.reminderTriggerInstant(dueDate, ReminderLeadTime.SEVEN_DAYS, utc)
        )
    }

    @Test
    fun notificationDueCheckPreventsDuplicateNotificationAndHonorsSnooze() {
        val due = LocalDate.of(2026, 6, 15)
        val dueMillis = SubscriptionCalculations.localDateToEpochMillis(due, utc)
        val base = sub("n1", 15.0, "USD", "MONTHLY", SubscriptionStatus.ACTIVE).copy(
            nextDueDate = dueMillis,
            dueDateIso = "2026-06-15",
            reminderLeadDays = 1
        )
        val beforeReminder = ZonedDateTime.of(2026, 6, 14, 8, 59, 0, 0, utc).toInstant()
        val atReminder = ZonedDateTime.of(2026, 6, 14, 9, 0, 0, 0, utc).toInstant()

        assertFalse(SubscriptionCalculations.isDueForNotification(base, beforeReminder, utc))
        assertTrue(SubscriptionCalculations.isDueForNotification(base, atReminder, utc))

        val alreadyNotified = base.copy(lastNotifiedDueDate = dueMillis)
        assertFalse(SubscriptionCalculations.isDueForNotification(alreadyNotified, atReminder, utc))

        val snoozedFuture = atReminder.plusSeconds(3600).toEpochMilli()
        val snoozed = alreadyNotified.copy(snoozedUntil = snoozedFuture)
        assertFalse(SubscriptionCalculations.isDueForNotification(snoozed, atReminder, utc))
        assertTrue(SubscriptionCalculations.isDueForNotification(snoozed, Instant.ofEpochMilli(snoozedFuture), utc))
    }

    @Test
    fun dueDateOfPrefersIsoDateForTimezoneSafety() {
        val item = sub("tz", 10.0, "USD", "MONTHLY", SubscriptionStatus.ACTIVE).copy(
            nextDueDate = 0L, // epoch 1970 should be ignored because ISO is present
            dueDateIso = "2026-10-25"
        )
        assertEquals(LocalDate.of(2026, 10, 25), SubscriptionCalculations.dueDateOf(item, ZoneId.of("America/New_York")))
        assertEquals(LocalDate.of(2026, 10, 25), SubscriptionCalculations.dueDateOf(item, ZoneId.of("Asia/Kolkata")))
    }

    @Test
    fun renewalTimingLabelsAndUrgencyMatchExpectedSemantics() {
        assertEquals("Overdue 3d", SubscriptionCalculations.renewalTimingLabel(-3))
        assertEquals("Overdue 1d", SubscriptionCalculations.renewalTimingLabel(-1))
        assertEquals("Due today", SubscriptionCalculations.renewalTimingLabel(0))
        assertEquals("Due tomorrow", SubscriptionCalculations.renewalTimingLabel(1))
        assertEquals("In 5d", SubscriptionCalculations.renewalTimingLabel(5))
        assertTrue(SubscriptionCalculations.isUrgent(-1))
        assertTrue(SubscriptionCalculations.isUrgent(0))
        assertTrue(SubscriptionCalculations.isUrgent(1))
        assertFalse(SubscriptionCalculations.isUrgent(2))
    }

    @Test
    fun initialsAndDeterministicPaymentIdWork() {
        assertEquals("NE", SubscriptionCalculations.initialsFor("Netflix"))
        assertEquals("CC", SubscriptionCalculations.initialsFor("Creative Cloud"))
        assertEquals("?", SubscriptionCalculations.initialsFor("   "))

        val id1 = SubscriptionCalculations.paymentTransactionId("sub_1", "2026-06-15", 100L)
        val id2 = SubscriptionCalculations.paymentTransactionId("sub_1", "2026-06-15", 100L)
        assertEquals(id1, id2)
        assertNotNull(id1)
    }

    @Test
    fun expectedDueWithin7DaysIncludesOnlyActiveUpcomingWindowAndSplitsCurrencies() {
        val today = LocalDate.of(2026, 6, 10)
        val items = listOf(
            sub("today", 10.0, "USD", "MONTHLY", SubscriptionStatus.ACTIVE).copy(dueDateIso = "2026-06-10"),
            sub("day7", 15.0, "USD", "MONTHLY", SubscriptionStatus.ACTIVE).copy(dueDateIso = "2026-06-17"),
            sub("day8", 99.0, "USD", "MONTHLY", SubscriptionStatus.ACTIVE).copy(dueDateIso = "2026-06-18"),
            sub("overdue", 40.0, "USD", "MONTHLY", SubscriptionStatus.ACTIVE).copy(dueDateIso = "2026-06-09"),
            sub("paused", 20.0, "USD", "MONTHLY", SubscriptionStatus.PAUSED).copy(dueDateIso = "2026-06-12"),
            sub("inr", 200.0, "INR", "MONTHLY", SubscriptionStatus.ACTIVE).copy(dueDateIso = "2026-06-14")
        )

        val result = SubscriptionCalculations.expectedDueWithinDaysByCurrency(items, 7L, today, utc)
        assertEquals(25.0, result["USD"]!!, 0.001)
        assertEquals(200.0, result["INR"]!!, 0.001)
    }

    @Test
    fun freeTrialUsesTrialEndDateForRemindersAndLabels() {
        val trial = sub("t1", 12.0, "USD", "MONTHLY", SubscriptionStatus.ACTIVE).copy(
            dueDateIso = "2026-06-20",
            isFreeTrial = true,
            trialEndsIso = "2026-06-18",
            reminderLeadDays = 1
        )

        assertEquals(LocalDate.of(2026, 6, 18), SubscriptionCalculations.trialEndDateOf(trial, utc))
        assertEquals(LocalDate.of(2026, 6, 18), SubscriptionCalculations.reminderReferenceDate(trial, utc))
        assertEquals(
            ZonedDateTime.of(2026, 6, 17, 19, 30, 0, 0, utc).toInstant(),
            SubscriptionCalculations.nextReminderInstant(trial, utc, hourOfDay = 19, minute = 30)
        )
        assertEquals("Trial ends today", SubscriptionCalculations.trialTimingLabel(0))
        assertEquals("Trial ends tomorrow", SubscriptionCalculations.trialTimingLabel(1))
        assertEquals("Trial · 4d left", SubscriptionCalculations.trialTimingLabel(4))
        assertTrue(SubscriptionCalculations.isTrialUrgent(3))
        assertFalse(SubscriptionCalculations.isTrialUrgent(4))
    }

    @Test
    fun customReminderTimeIsRespectedAndFormatted() {
        val due = LocalDate.of(2026, 7, 10)
        val trigger = SubscriptionCalculations.reminderTriggerInstant(
            dueDate = due,
            leadTime = ReminderLeadTime.ONE_DAY,
            zoneId = utc,
            hourOfDay = 18,
            minute = 45
        )
        assertEquals(
            ZonedDateTime.of(2026, 7, 9, 18, 45, 0, 0, utc).toInstant(),
            trigger
        )
        assertEquals("6:45 PM", SubscriptionCalculations.formatReminderTime(18, 45))
        assertEquals("9:00 AM", SubscriptionCalculations.formatReminderTime(9, 0))
    }

    private fun sub(
        id: String,
        amount: Double,
        currency: String,
        frequency: String,
        status: SubscriptionStatus,
        isIncome: Boolean = false
    ) = RecurringEntity(
        id = id,
        title = "Sub $id",
        merchant = "Sub $id",
        category = TransactionCategory.Subscriptions,
        amount = amount,
        isIncome = isIncome,
        frequency = frequency,
        nextDueDate = 1000L,
        isActive = status == SubscriptionStatus.ACTIVE,
        currencyCode = currency,
        status = status.name
    )
}
