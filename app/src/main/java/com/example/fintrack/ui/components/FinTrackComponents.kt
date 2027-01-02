package com.example.fintrack.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsTransit
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.domain.BillingCycle
import com.example.fintrack.domain.ReminderLeadTime
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.domain.SubscriptionStatus
import com.example.fintrack.ui.model.SupportedCurrency
import com.example.fintrack.ui.model.TransactionCategory
import com.example.fintrack.ui.model.TransactionItem
import com.example.fintrack.ui.model.formatCurrencyAmount
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun FinTrackCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clip(shape).clickable(onClick = onClick) else it },
        shape = shape,
        color = palette.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun FinTrackTopHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {}
) {
    val palette = FinTrackTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            ),
            color = palette.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(modifier = Modifier.width(8.dp))
        trailing()
    }
}

@Composable
fun OnDeviceBadge(
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = palette.mutedTrack,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Stored offline on device",
                tint = palette.secondaryText,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "Offline",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = palette.secondaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CurrencyPill(
    currencyCode: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    val currency = SupportedCurrency.fromCode(currencyCode)
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Currency ${currency.currencyName}" },
        shape = RoundedCornerShape(50),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = currency.symbol.trim(),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryText,
                maxLines = 1
            )
            Text(
                text = currency.code,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = palette.secondaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DateRangePill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") onDarkSurface: Boolean = false
) {
    val palette = FinTrackTheme.palette
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(50),
        color = palette.mutedTrack,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GradientPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 50.dp,
    enabled: Boolean = true
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = height)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = shape,
        color = if (enabled) palette.primaryText else palette.mutedTrack,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) palette.onPrimaryCta else palette.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) palette.onPrimaryCta else palette.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SecondaryOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 50.dp
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = height)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DestructiveOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 50.dp
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = height)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = palette.accentRedTint,
        border = BorderStroke(1.dp, palette.accentRed.copy(alpha = 0.35f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accentRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = palette.accentRed,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun IncomeExpensesRow(
    incomeText: String,
    expensesText: String,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FinTrackCard(modifier = Modifier.weight(1f), cornerRadius = 20.dp) {
            Text(
                text = "Income",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = incomeText,
                style = MaterialTheme.typography.titleLarge.withTabularNumerals(),
                color = palette.accentGreen,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        FinTrackCard(modifier = Modifier.weight(1f), cornerRadius = 20.dp) {
            Text(
                text = "Expenses",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = expensesText,
                style = MaterialTheme.typography.titleLarge.withTabularNumerals(),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CategoryIconTile(
    category: TransactionCategory,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    val icon = when (category) {
        TransactionCategory.Food -> Icons.Rounded.LocalCafe
        TransactionCategory.Health -> Icons.Rounded.FitnessCenter
        TransactionCategory.Transportation -> Icons.Outlined.DirectionsTransit
        TransactionCategory.Shopping, TransactionCategory.Retail -> Icons.Outlined.ShoppingBag
        TransactionCategory.Digital, TransactionCategory.Entertainment -> Icons.Outlined.PlayArrow
        TransactionCategory.Subscriptions -> Icons.Outlined.EventRepeat
        TransactionCategory.Bills, TransactionCategory.Housing -> Icons.Outlined.CreditCard
        TransactionCategory.Income -> Icons.Rounded.ArrowDownward
        else -> Icons.Outlined.Layers
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (category == TransactionCategory.Income) palette.accentGreenTint else palette.mutedTrack
            )
            .border(1.dp, palette.border, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = category.label,
            tint = if (category == TransactionCategory.Income) palette.accentGreen else palette.primaryText,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
fun SubscriptionInitialAvatar(
    name: String,
    isActive: Boolean = true,
    isUrgent: Boolean = false,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    val initials = SubscriptionCalculations.initialsFor(name)
    val bgColor = when {
        !isActive -> palette.mutedTrack
        isUrgent -> palette.accentRedTint
        else -> palette.mutedTrack
    }
    val textColor = when {
        !isActive -> palette.secondaryText
        isUrgent -> palette.accentRed
        else -> palette.primaryText
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, if (isUrgent && isActive) palette.accentRed.copy(alpha = 0.25f) else palette.border, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun SubscriptionRenewalRow(
    subscription: RecurringEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showStatusMetadata: Boolean = true
) {
    val palette = FinTrackTheme.palette
    val today = LocalDate.now()
    val dueDate = SubscriptionCalculations.dueDateOf(subscription)
    val daysUntil = SubscriptionCalculations.daysUntilDue(dueDate, today)
    val trialEndDate = SubscriptionCalculations.trialEndDateOf(subscription)
    val status = SubscriptionStatus.fromString(subscription.status)
    val cycle = BillingCycle.fromString(subscription.frequency)
    val leadTime = ReminderLeadTime.fromDays(subscription.reminderLeadDays)
    val isActive = status == SubscriptionStatus.ACTIVE
    val isTrialActive = isActive && subscription.isFreeTrial && trialEndDate != null
    val trialDaysLeft = trialEndDate?.let { SubscriptionCalculations.daysUntilDue(it, today) } ?: daysUntil
    val isUrgent = if (isTrialActive) {
        SubscriptionCalculations.isTrialUrgent(trialDaysLeft)
    } else {
        isActive && SubscriptionCalculations.isUrgent(daysUntil)
    }
    val amountText = formatCurrencyAmount(subscription.amount, subscription.currencyCode)
    val referenceDate = if (isTrialActive && trialEndDate != null) trialEndDate else dueDate
    val formattedDueDate = referenceDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))

    val timingText = when {
        isTrialActive -> SubscriptionCalculations.trialTimingLabel(trialDaysLeft)
        status == SubscriptionStatus.ACTIVE -> SubscriptionCalculations.renewalTimingLabel(daysUntil)
        status == SubscriptionStatus.PAUSED -> "Paused"
        else -> "Cancelled"
    }

    val timingColor = when {
        isActive && isUrgent -> palette.accentRed
        isActive -> palette.accentGreen
        else -> palette.secondaryText
    }

    val hasRecordedPayment = subscription.lastPaymentId != null
    val description = buildString {
        append(subscription.title)
        append(", ")
        append(amountText)
        append(" ")
        append(cycle.label.lowercase(Locale.getDefault()))
        append(", ")
        append(timingText)
        if (hasRecordedPayment) append(", last payment recorded")
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SubscriptionInitialAvatar(
            name = subscription.title,
            isActive = isActive,
            isUrgent = isUrgent
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = subscription.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (status == SubscriptionStatus.CANCELLED) palette.secondaryText else palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(timingColor)
                    )
                }
                Text(
                    text = if (isActive) "$timingText · $formattedDueDate" else timingText,
                    style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                    color = if (isUrgent) palette.accentRed else palette.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showStatusMetadata && isActive && leadTime == ReminderLeadTime.OFF) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsOff,
                        contentDescription = "Reminders off",
                        tint = palette.secondaryText,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        if (hasRecordedPayment) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = "Last payment recorded",
                tint = palette.accentGreen,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ).withTabularNumerals(),
                color = if (status == SubscriptionStatus.CANCELLED) palette.secondaryText else palette.primaryText,
                maxLines = 1
            )
            Text(
                text = cycle.shortInterval,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = palette.secondaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SubscriptionGroupedCard(
    subscriptions: List<RecurringEntity>,
    onSubscriptionClick: (RecurringEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column {
            subscriptions.forEachIndexed { index, item ->
                SubscriptionRenewalRow(
                    subscription = item,
                    onClick = { onSubscriptionClick(item) }
                )
                if (index < subscriptions.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = palette.border
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionRow(
    item: TransactionItem,
    onClick: () -> Unit,
    showChevron: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconTile(category = item.category, size = 40.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${item.shortDate} · ${item.category.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Box(modifier = Modifier.widthIn(min = 76.dp)) {
            Text(
                text = item.formattedSignedAmount,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ).withTabularNumerals(),
                color = if (item.isIncome) palette.accentGreen else palette.primaryText,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (showChevron) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun TransactionsGroupedCard(
    transactions: List<TransactionItem>,
    onTransactionClick: (TransactionItem) -> Unit,
    showFirstChevron: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column {
            transactions.forEachIndexed { index, item ->
                TransactionRow(
                    item = item,
                    onClick = { onTransactionClick(item) },
                    showChevron = showFirstChevron && index == 0
                )
                if (index < transactions.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = palette.border
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationPermissionBanner(
    onEnableClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    FinTrackCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.mutedTrack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsOff,
                    contentDescription = null,
                    tint = palette.primaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Reminders are muted",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = palette.primaryText
                )
                Text(
                    text = "Enable notifications for renewal alerts. Your upcoming list still works offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText
                )
            }
            Surface(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onEnableClick),
                shape = RoundedCornerShape(10.dp),
                color = palette.primaryText
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Enable",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.onPrimaryCta
                    )
                }
            }
        }
    }
}

@Composable
fun LogExpenseMiniPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GradientPrimaryButton(
        text = "Add",
        icon = Icons.Rounded.Add,
        onClick = onClick,
        height = 40.dp,
        modifier = modifier
    )
}

enum class FinTrackTab(
    val label: String,
    val icon: ImageVector
) {
    Home("Home", Icons.Outlined.Home),
    Subscriptions("Subscriptions", Icons.Outlined.EventRepeat),
    Activity("Activity", Icons.AutoMirrored.Outlined.ReceiptLong)
}

@Composable
fun FinTrackBottomNavBar(
    selectedTab: FinTrackTab,
    onSelectTab: (FinTrackTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column {
            HorizontalDivider(thickness = 1.dp, color = palette.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FinTrackTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Tab) { onSelectTab(tab) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(48.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) palette.mutedTrack else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) palette.primaryText else palette.secondaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) palette.primaryText else palette.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
