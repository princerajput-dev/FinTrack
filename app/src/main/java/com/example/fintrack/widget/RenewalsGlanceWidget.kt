package com.example.fintrack.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.fintrack.MainActivity
import com.example.fintrack.R
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.domain.SubscriptionStatus
import com.example.fintrack.reminders.ReminderEntryPoint
import com.example.fintrack.reminders.SubscriptionNotificationHelper
import com.example.fintrack.ui.model.formatCurrencyAmount
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

private val KEY_REVISION = intPreferencesKey("widget_revision")
private val KEY_SNAPSHOT = stringPreferencesKey("widget_snapshot_json")

private val SurfaceColor = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF181A1E))
private val PrimaryTextColor = ColorProvider(day = Color(0xFF111111), night = Color(0xFFFFFFFF))
private val SecondaryTextColor = ColorProvider(day = Color(0xFF6E7681), night = Color(0xFF8E95A2))
private val MutedSurfaceColor = ColorProvider(day = Color(0xFFF1F3F5), night = Color(0xFF22252B))
private val AccentGreenColor = ColorProvider(day = Color(0xFF10B981), night = Color(0xFF10B981))
private val AccentRedColor = ColorProvider(day = Color(0xFFEF4444), night = Color(0xFFEF4444))

@Serializable
internal data class WidgetSnapshot(
    val currencyCode: String = "USD",
    val monthlyExpected: Double = 0.0,
    val dueWithin7Days: Double = 0.0,
    val upcoming: List<WidgetRenewalItem> = emptyList()
)

@Serializable
internal data class WidgetRenewalItem(
    val title: String,
    val amount: Double,
    val currencyCode: String,
    val dueDateIso: String,
    val isFreeTrial: Boolean = false,
    val trialEndsIso: String = ""
)

class RenewalsGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            COMPACT_SIZE,
            WIDE_SIZE
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialSnapshot = runCatching { buildSnapshot(context) }.getOrDefault(WidgetSnapshot())

        provideContent {
            val prefs = currentState<Preferences>()
            val rawSnapshot = prefs[KEY_SNAPSHOT]
            val snapshot = if (!rawSnapshot.isNullOrBlank()) {
                runCatching { widgetJson.decodeFromString<WidgetSnapshot>(rawSnapshot) }
                    .getOrDefault(initialSnapshot)
            } else {
                initialSnapshot
            }

            WidgetContent(
                context = context,
                snapshot = snapshot
            )
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        val fallback = RemoteViews(context.packageName, R.layout.widget_error_fallback)
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    companion object {
        val COMPACT_SIZE = DpSize(140.dp, 110.dp)
        val WIDE_SIZE = DpSize(250.dp, 110.dp)
        private val widgetJson = Json { ignoreUnknownKeys = true }

        internal suspend fun buildSnapshot(context: Context): WidgetSnapshot {
            val entryPoint = EntryPointAccessors.fromApplication(
                context.applicationContext,
                ReminderEntryPoint::class.java
            )
            val all = entryPoint.recurringDao().getAllRecurringOnce()
            val defaultCurrency = entryPoint.preferences().currencyCode.first()
            return snapshotFromEntities(all, defaultCurrency)
        }

        private fun snapshotFromEntities(
            all: List<RecurringEntity>,
            defaultCurrency: String,
            today: LocalDate = LocalDate.now()
        ): WidgetSnapshot {
            val active = all
                .filter { SubscriptionStatus.fromString(it.status) == SubscriptionStatus.ACTIVE && !it.isIncome }
                .sortedBy { SubscriptionCalculations.dueDateOf(it) }

            val monthlyByCurrency = SubscriptionCalculations.expectedMonthlySpendByCurrency(all)
            val primaryCurrency = if (
                monthlyByCurrency.containsKey(defaultCurrency.uppercase()) || monthlyByCurrency.isEmpty()
            ) {
                defaultCurrency.uppercase()
            } else {
                monthlyByCurrency.keys.first()
            }
            val monthlyTotal = monthlyByCurrency[primaryCurrency] ?: 0.0
            val due7Total = SubscriptionCalculations.expectedDueWithinDaysByCurrency(all, 7L, today)[primaryCurrency] ?: 0.0

            val upcoming = active.take(3).map { item ->
                val dueIso = SubscriptionCalculations.localDateToIso(SubscriptionCalculations.dueDateOf(item))
                WidgetRenewalItem(
                    title = item.title,
                    amount = item.amount,
                    currencyCode = item.currencyCode,
                    dueDateIso = dueIso,
                    isFreeTrial = item.isFreeTrial,
                    trialEndsIso = item.trialEndsIso
                )
            }
            return WidgetSnapshot(
                currencyCode = primaryCurrency,
                monthlyExpected = monthlyTotal,
                dueWithin7Days = due7Total,
                upcoming = upcoming
            )
        }
    }
}

@Composable
private fun WidgetContent(
    context: Context,
    snapshot: WidgetSnapshot
) {
    val size = LocalSize.current
    val isWide = size.width >= 220.dp
    val today = LocalDate.now()

    val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(SubscriptionNotificationHelper.EXTRA_OPEN_SUBSCRIPTIONS, true)
    }

    val maxRows = if (isWide) 3 else 2

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(SurfaceColor)
            .cornerRadius(20.dp)
            .clickable(actionStartActivity(openIntent))
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "MONTHLY EXPECTED",
                    style = TextStyle(
                        color = SecondaryTextColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = formatCurrencyAmount(snapshot.monthlyExpected, snapshot.currencyCode),
                    style = TextStyle(
                        color = PrimaryTextColor,
                        fontSize = if (isWide) 22.sp else 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            if (isWide) {
                Box(
                    modifier = GlanceModifier
                        .background(MutedSurfaceColor)
                        .cornerRadius(10.dp)
                        .clickable(actionRunCallback<RefreshWidgetAction>())
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (snapshot.dueWithin7Days > 0.0) {
                            "${formatCurrencyAmount(snapshot.dueWithin7Days, snapshot.currencyCode)} / 7d"
                        } else {
                            "0 / 7d"
                        },
                        style = TextStyle(
                            color = if (snapshot.dueWithin7Days > 0.0) PrimaryTextColor else SecondaryTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        if (snapshot.upcoming.isEmpty()) {
            Text(
                text = "No active renewals yet. Tap to add one.",
                style = TextStyle(
                    color = SecondaryTextColor,
                    fontSize = 12.sp
                ),
                maxLines = 2
            )
        } else {
            snapshot.upcoming.take(maxRows).forEachIndexed { index, item ->
                WidgetRenewalRow(item = item, today = today, showAmount = isWide)
                if (index < minOf(snapshot.upcoming.size, maxRows) - 1) {
                    Spacer(modifier = GlanceModifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun WidgetRenewalRow(
    item: WidgetRenewalItem,
    today: LocalDate,
    showAmount: Boolean
) {
    val dueDate = SubscriptionCalculations.parseIsoDate(item.dueDateIso) ?: today
    val daysUntil = SubscriptionCalculations.daysUntilDue(dueDate, today)
    val trialDate = if (item.isFreeTrial) {
        SubscriptionCalculations.parseIsoDate(item.trialEndsIso) ?: dueDate
    } else {
        null
    }
    val isUrgent = if (trialDate != null) {
        SubscriptionCalculations.isTrialUrgent(SubscriptionCalculations.daysUntilDue(trialDate, today))
    } else {
        SubscriptionCalculations.isUrgent(daysUntil)
    }
    val timingLabel = if (trialDate != null) {
        SubscriptionCalculations.trialTimingLabel(SubscriptionCalculations.daysUntilDue(trialDate, today))
    } else {
        SubscriptionCalculations.renewalTimingLabel(daysUntil)
    }

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .size(6.dp)
                .cornerRadius(3.dp)
                .background(if (isUrgent) AccentRedColor else AccentGreenColor)
        ) {}
        Spacer(modifier = GlanceModifier.width(7.dp))
        Text(
            text = item.title,
            style = TextStyle(
                color = PrimaryTextColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
            text = if (showAmount) {
                "$timingLabel · ${formatCurrencyAmount(item.amount, item.currencyCode)}"
            } else {
                timingLabel
            },
            style = TextStyle(
                color = if (isUrgent) AccentRedColor else SecondaryTextColor,
                fontSize = 11.sp,
                fontWeight = if (isUrgent) FontWeight.Bold else FontWeight.Normal
            ),
            maxLines = 1
        )
    }
}

class RenewalsGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RenewalsGlanceWidget()
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        RenewalsWidgetUpdater.refreshAll(context)
    }
}

object RenewalsWidgetUpdater {
    private val json = Json { encodeDefaults = true }

    suspend fun refreshAll(context: Context) {
        runCatching {
            val manager = GlanceAppWidgetManager(context)
            val glanceIds = manager.getGlanceIds(RenewalsGlanceWidget::class.java)
            if (glanceIds.isEmpty()) return
            val snapshotJson = json.encodeToString(RenewalsGlanceWidget.buildSnapshot(context))
            val widget = RenewalsGlanceWidget()
            for (glanceId in glanceIds) {
                updateAppWidgetState(context, glanceId) { prefs ->
                    val current = prefs[KEY_REVISION] ?: 0
                    prefs[KEY_REVISION] = current + 1
                    prefs[KEY_SNAPSHOT] = snapshotJson
                }
                widget.update(context, glanceId)
            }
        }
    }
}
